/*
 * Copyright (c) 2024 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.data.local.repository

import android.content.Context
import android.database.Cursor
import android.provider.MediaStore.Audio.AudioColumns
import com.ssilencce.core.model.TagSplitField
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.TagSplitSettings
import com.ssilencce.core.sort.AlbumSortMode
import com.ssilencce.data.local.MediaQueryDispatcher
import com.ssilencce.data.local.room.ArtistEventPlayCount
import com.ssilencce.data.local.room.ArtistIdPlayCount
import com.ssilencce.data.local.room.HistoryDao
import com.ssilencce.data.local.room.HistoryEntity
import com.ssilencce.data.local.room.PlayCountDao
import com.ssilencce.data.local.room.PlayCountEntity
import com.ssilencce.data.local.room.PlayEventDao
import com.ssilencce.data.mapper.toHistoryEntity
import com.ssilencce.data.mapper.toSong
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.ArtistPlayStat
import com.ssilencce.data.model.ContentType
import com.ssilencce.data.model.ListeningPeriod
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.SongPlayStat
import com.ssilencce.util.GhostMode
import com.ssilencce.util.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

interface SmartRepository {
    suspend fun topAlbums(): List<Album>

    suspend fun topAlbumArtists(): List<Artist>

    suspend fun recentSongs(): List<Song>

    suspend fun recentSongs(
        query: String,
        contentType: ContentType,
    ): List<Song>

    suspend fun recentAlbums(): List<Album>

    suspend fun recentAlbumArtists(): List<Artist>

    suspend fun notRecentlyPlayedSongs(): List<Song>

    suspend fun playCountSongs(): List<Song>

    fun playCountSongsFlow(): Flow<List<Song>>

    fun playCountSongsFlow(period: ListeningPeriod): Flow<List<Song>>

    suspend fun playCountSongs(period: ListeningPeriod): List<Song>

    suspend fun songPlayStats(period: ListeningPeriod): List<SongPlayStat>

    suspend fun songPlayStats(
        startMillis: Long,
        endMillis: Long,
    ): List<SongPlayStat>

    suspend fun artistPlayStats(period: ListeningPeriod): List<ArtistPlayStat>

    suspend fun artistPlayStats(
        startMillis: Long,
        endMillis: Long,
    ): List<ArtistPlayStat>

    fun artistPlayStatsFlow(period: ListeningPeriod): Flow<List<ArtistPlayStat>>

    suspend fun findSongsInPlayCount(songs: List<Song>): List<PlayCountEntity>

    suspend fun findSongInPlayCount(songId: Long): PlayCountEntity?

    suspend fun deleteSongInPlayCount(songId: Long)

    suspend fun deleteSongsInPlayCount(songIds: List<Long>)

    suspend fun deleteSongsInPlayEvents(songIds: List<Long>)

    suspend fun countSongsInPlayEvents(songIds: List<Long>): Int

    suspend fun countSongsInHistory(songIds: List<Long>): Int

    suspend fun insetOrIncrementPlayCount(
        song: Song,
        timePlayed: Long,
    )

    suspend fun insetOrIncrementSkipCount(song: Song)

    suspend fun clearPlayCount()

    suspend fun historySongs(): List<Song>

    fun historySongsFlow(): Flow<List<Song>>

    suspend fun upsertSongInHistory(currentSong: Song)

    suspend fun deleteSongInHistory(songId: Long)

    suspend fun deleteSongsInHistory(songIds: List<Long>)

    suspend fun clearSongHistory()
}

class RealSmartRepository(
    private val context: Context,
    private val songRepository: RealSongRepository,
    private val albumRepository: RealAlbumRepository,
    private val artistRepository: RealArtistRepository,
    private val historyDao: HistoryDao,
    private val playCountDao: PlayCountDao,
    private val playEventDao: PlayEventDao,
) : SmartRepository {
    override suspend fun topAlbums(): List<Album> = albumRepository.splitIntoAlbums(playCountSongs(), sorted = false)

    override suspend fun topAlbumArtists(): List<Artist> = artistRepository.splitIntoAlbumArtists(topAlbums())

    override suspend fun recentSongs(): List<Song> = songRepository.songs(makeLastAddedCursor(null, ContentType.RecentSongs))

    override suspend fun recentSongs(
        query: String,
        contentType: ContentType,
    ): List<Song> = songRepository.songs(makeLastAddedCursor(query, contentType))

    override suspend fun recentAlbums(): List<Album> = albumRepository.splitIntoAlbums(recentSongs(), sorted = false)

    override suspend fun recentAlbumArtists(): List<Artist> = artistRepository.splitIntoAlbumArtists(recentAlbums())

    override suspend fun notRecentlyPlayedSongs(): List<Song> =
        buildList {
            addAll(songRepository.songs())

            val playedSongIds = historyDao.playedSongIds()
            removeAll { it.id in playedSongIds }

            val oldSongIds =
                historyDao.notPlayedSongIds(
                    cutoff = Preferences.getNotPlayedCutoff(context).interval,
                )
            val oldSongs =
                songRepository.songs(
                    songRepository.makeSongCursor(
                        selection = "${AudioColumns._ID} IN (${oldSongIds.joinToString(",") { "?" }})",
                        selectionValues = oldSongIds.map { it.toString() }.toTypedArray(),
                    ),
                )
            addAll(oldSongs)
        }

    override suspend fun playCountSongs(): List<Song> =
        playCountDao
            .playCountSongs()
            .fromPlayCountToSongs()

    override fun playCountSongsFlow(): Flow<List<Song>> =
        playCountDao.playCountSongsFlow().map { playCountEntities ->
            playCountEntities.fromPlayCountToSongs()
        }

    override fun playCountSongsFlow(period: ListeningPeriod): Flow<List<Song>> {
        if (period == ListeningPeriod.AllTime) return playCountSongsFlow()
        val cutoff = period.cutoffMillis() ?: return playCountSongsFlow(ListeningPeriod.AllTime)
        return playEventDao
            .topSongsSinceFlow(cutoff, PLAY_STATS_LIMIT)
            .map { playCountEntities -> playCountEntities.fromPlayCountToSongs() }
    }

    override suspend fun playCountSongs(period: ListeningPeriod): List<Song> {
        if (period == ListeningPeriod.AllTime) return playCountSongs()
        val cutoff = period.cutoffMillis() ?: return playCountSongs()
        val topSongs = playEventDao.topSongsSince(cutoff, PLAY_STATS_LIMIT)
        if (topSongs.isEmpty()) return emptyList()
        val entities =
            playCountDao
                .findSongsExistInPlayCount(topSongs.map { it.songId })
                .associateBy { it.id }
        return topSongs
            .mapNotNull { entities[it.songId] }
            .fromPlayCountToSongs()
    }

    override suspend fun songPlayStats(period: ListeningPeriod): List<SongPlayStat> =
        withContext(IO) {
            val cutoff = period.cutoffMillis()
            val pairs =
                if (cutoff == null) {
                    playCountDao
                        .playCountSongs(PLAY_STATS_LIMIT)
                        .map { it to it.playCount.toLong() }
                } else {
                    val topSongs = playEventDao.topSongsSince(cutoff, PLAY_STATS_LIMIT)
                    if (topSongs.isEmpty()) return@withContext emptyList()
                    val entities =
                        playCountDao
                            .findSongsExistInPlayCount(topSongs.map { it.songId })
                            .associateBy { it.id }
                    topSongs.mapNotNull { count ->
                        entities[count.songId]?.let { it to count.playCount }
                    }
                }
            pairs.toSongPlayStats()
        }

    override suspend fun songPlayStats(
        startMillis: Long,
        endMillis: Long,
    ): List<SongPlayStat> =
        withContext(IO) {
            val topSongs = playEventDao.topSongsBetween(startMillis, endMillis, PLAY_STATS_LIMIT)
            if (topSongs.isEmpty()) return@withContext emptyList()
            val entities =
                playCountDao
                    .findSongsExistInPlayCount(topSongs.map { it.songId })
                    .associateBy { it.id }
            topSongs
                .mapNotNull { count ->
                    entities[count.songId]?.let { it to count.playCount }
                }.toSongPlayStats()
        }

    override suspend fun artistPlayStats(period: ListeningPeriod): List<ArtistPlayStat> = artistPlayStatsFlow(period).first()

    override suspend fun artistPlayStats(
        startMillis: Long,
        endMillis: Long,
    ): List<ArtistPlayStat> =
        withContext(IO) {
            playEventDao
                .topArtistsBetween(startMillis, endMillis, RAW_ARTIST_STATS_LIMIT)
                .toRecordedArtistPlayStats()
                .filterVisibleArtists()
        }

    override fun artistPlayStatsFlow(period: ListeningPeriod): Flow<List<ArtistPlayStat>> {
        if (period == ListeningPeriod.AllTime) {
            return playCountDao.topArtistsByPlayCountFlow(RAW_ARTIST_STATS_LIMIT).map { counts ->
                counts.toAggregateArtistPlayStats().filterVisibleArtists()
            }
        }
        val cutoff = period.cutoffMillis() ?: return artistPlayStatsFlow(ListeningPeriod.AllTime)
        return playEventDao.topArtistsSinceFlow(cutoff, RAW_ARTIST_STATS_LIMIT).map { counts ->
            counts.toRecordedArtistPlayStats().filterVisibleArtists()
        }
    }

    override suspend fun findSongsInPlayCount(songs: List<Song>): List<PlayCountEntity> {
        if (songs.isEmpty()) return emptyList()
        return buildList {
            songs.map { it.id }.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunkIds ->
                addAll(playCountDao.findSongsExistInPlayCount(chunkIds))
            }
        }
    }

    override suspend fun findSongInPlayCount(songId: Long): PlayCountEntity? = playCountDao.findSongExistInPlayCount(songId)

    override suspend fun deleteSongInPlayCount(songId: Long) = playCountDao.deleteSongInPlayCount(songId)

    override suspend fun deleteSongsInPlayCount(songIds: List<Long>) {
        if (songIds.isEmpty()) return
        songIds.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunkIds ->
            playCountDao.deleteSongsInPlayCount(chunkIds)
        }
    }

    override suspend fun deleteSongsInPlayEvents(songIds: List<Long>) {
        if (songIds.isEmpty()) return
        songIds.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunkIds ->
            playEventDao.deleteSongsInPlayEvents(chunkIds)
        }
    }

    override suspend fun countSongsInPlayEvents(songIds: List<Long>): Int {
        if (songIds.isEmpty()) return 0
        return songIds.chunked(MAX_ITEMS_PER_CHUNK).sumOf { chunkIds ->
            playEventDao.countSongsInPlayEvents(chunkIds)
        }
    }

    override suspend fun countSongsInHistory(songIds: List<Long>): Int {
        if (songIds.isEmpty()) return 0
        return songIds.chunked(MAX_ITEMS_PER_CHUNK).sumOf { chunkIds ->
            historyDao.countSongsInHistory(chunkIds)
        }
    }

    override suspend fun insetOrIncrementPlayCount(
        song: Song,
        timePlayed: Long,
    ) {
        if (Preferences.pauseListeningHistory) return
        playEventDao.recordPlay(song, timePlayed, playCountDao)
    }

    override suspend fun insetOrIncrementSkipCount(song: Song) {
        if (Preferences.pauseListeningHistory) return
        playCountDao.insertOrIncrementSkipCount(song)
    }

    override suspend fun clearPlayCount() {
        playCountDao.clearPlayCount()
    }

    override suspend fun historySongs(): List<Song> =
        historyDao
            .historySongs(Preferences.getHistoryCutoff(context).interval)
            .fromHistoryToSongs()

    override fun historySongsFlow(): Flow<List<Song>> =
        historyDao
            .historySongsFlow(Preferences.getHistoryCutoff(context).interval)
            .map { historyEntities -> historyEntities.fromHistoryToSongs() }

    override suspend fun upsertSongInHistory(currentSong: Song) {
        if (Preferences.pauseListeningHistory) return
        historyDao.upsertSongInHistory(currentSong.toHistoryEntity(System.currentTimeMillis()))
    }

    override suspend fun deleteSongInHistory(songId: Long) {
        historyDao.deleteSongInHistory(songId)
    }

    override suspend fun deleteSongsInHistory(songIds: List<Long>) {
        if (songIds.isEmpty()) return
        songIds.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunkIds ->
            historyDao.deleteSongsInHistory(chunkIds)
        }
    }

    override suspend fun clearSongHistory() {
        historyDao.clearHistory()
    }

    private fun makeLastAddedCursor(
        query: String?,
        contentType: ContentType,
    ): Cursor? {
        val cutoff = Preferences.getLastAddedCutoff(context).interval
        val queryDispatcher =
            MediaQueryDispatcher()
                .setProjection(RealSongRepository.getBaseProjection())
                .setSelection("${AudioColumns.DATE_ADDED}>?")
                .setSelectionArguments(arrayOf(cutoff.toString()))
                .setSortOrder("${AudioColumns.DATE_ADDED} DESC")
        if (!query.isNullOrEmpty()) {
            when (contentType) {
                ContentType.RecentAlbums -> queryDispatcher.addSelection("${AudioColumns.ALBUM} LIKE ?")
                ContentType.RecentArtists -> queryDispatcher.addSelection("${AudioColumns.ALBUM_ARTIST} LIKE ?")
                ContentType.RecentSongs -> queryDispatcher.addSelection("${AudioColumns.TITLE} LIKE ?")
                else -> error("Content type is not valid: $contentType")
            }
            queryDispatcher.addArguments("%$query%")
        }
        return songRepository.makeSongCursor(queryDispatcher)
    }

    private fun List<ArtistPlayStat>.filterVisibleArtists(): List<ArtistPlayStat> = if (GhostMode.isFilteringActive) filterNot { it.artist == null } else this

    /**
     * Expands the SQL `GROUP BY artist_id` rows over split artist names: a song credited to
     * "A; B" counts once for A and once for B. Untouched single values keep the aggregate
     * artist id; split parts resolve through the synthetic split artist id. Runs on IO, the
     * split itself is cached in [TagSplitPolicy], and resolution is bounded to the top rows.
     */
    private suspend fun List<ArtistIdPlayCount>.toAggregateArtistPlayStats(): List<ArtistPlayStat> =
        withContext(IO) {
            val settings = Preferences.tagSplitSettings
            val merged = LinkedHashMap<String, ExpandedAggregateCount>()
            forEach { count ->
                splitArtistNamesForStats(count.artistName, settings).forEach { part ->
                    val key = TagSplitPolicy.key(part) ?: return@forEach
                    val untouched = TagSplitPolicy.key(count.artistName) == key
                    val resolutionId =
                        if (untouched) {
                            count.artistId
                        } else {
                            TagSplitPolicy.artistIdForName(part)
                        }
                    val existing = merged[key]
                    if (existing == null) {
                        merged[key] =
                            ExpandedAggregateCount(part, resolutionId, count.playCount, count.totalPlayCount)
                    } else {
                        existing.playCount += count.playCount
                        existing.totalPlayCount = maxOf(existing.totalPlayCount, count.totalPlayCount)
                    }
                }
            }
            merged.values
                .sortedWith(compareByDescending<ExpandedAggregateCount> { it.playCount }.thenBy { it.artistName })
                .take(PLAY_STATS_LIMIT)
                .map { expanded ->
                    currentCoroutineContext().ensureActive()
                    if (expanded.resolutionId >= 0 && TagSplitPolicy.isSplitArtistId(expanded.resolutionId)) {
                        TagSplitPolicy.rememberSplitArtist(expanded.resolutionId, expanded.artistName)
                    }
                    val artist =
                        try {
                            artistRepository.artist(expanded.resolutionId).takeIf {
                                it.songs.isNotEmpty() && it.name == expanded.artistName
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null
                        }
                    ArtistPlayStat(
                        key = ArtistPlayStat.Key.Aggregate(expanded.resolutionId),
                        artistName = expanded.artistName,
                        artist = artist,
                        playCount = expanded.playCount,
                        totalPlayCount = expanded.totalPlayCount,
                    )
                }
        }

    /**
     * Expands the SQL `GROUP BY artist_name` rows over split artist names (full play-count credit
     * to each part, merged by normalized key) and resolves current media per split part from one
     * bounded song query keyed by the raw recorded names. Runs on IO; splits are cached.
     */
    private suspend fun List<ArtistEventPlayCount>.toRecordedArtistPlayStats(): List<ArtistPlayStat> =
        withContext(IO) {
            if (isEmpty()) return@withContext emptyList()
            val settings = Preferences.tagSplitSettings
            val splitEnabled = settings.isEnabled(TagSplitField.Artist)
            val useAlbumArtistFallback = Preferences.useAlbumArtistIfArtistMissing
            val merged = LinkedHashMap<String, ArtistEventPlayCount>()
            forEach { count ->
                splitArtistNamesForStats(count.artistName, settings).forEach { part ->
                    val key = TagSplitPolicy.key(part) ?: return@forEach
                    val existing = merged[key]
                    merged[key] =
                        if (existing == null) {
                            count.copy(artistName = part)
                        } else {
                            existing.copy(
                                playCount = existing.playCount + count.playCount,
                                totalPlayCount = maxOf(existing.totalPlayCount, count.totalPlayCount),
                            )
                        }
                }
            }
            val expanded =
                merged.values
                    .sortedWith(compareByDescending<ArtistEventPlayCount> { it.playCount }.thenBy { it.artistName })
                    .take(PLAY_STATS_LIMIT)
            val artistsByKey =
                try {
                    val names = map { it.artistName }.distinct()
                    val songs =
                        songRepository.songs(
                            songRepository.makeSongCursor(
                                selection = "${AudioColumns.ARTIST} IN (${names.joinToString(",") { "?" }})",
                                selectionValues = names.toTypedArray(),
                            ),
                        )
                    val buckets = LinkedHashMap<String, MutableList<Song>>()
                    val partNames = HashMap<String, String>()
                    songs.forEach { song ->
                        val parts =
                            if (splitEnabled) {
                                TagSplitResolver.artistNames(song, settings, useAlbumArtistFallback)
                            } else {
                                listOf(song.artistName)
                            }
                        parts.forEach { part ->
                            val key = TagSplitPolicy.key(part) ?: return@forEach
                            partNames.putIfAbsent(key, part)
                            buckets.getOrPut(key) { mutableListOf() }.add(song)
                        }
                    }
                    buckets
                        .mapNotNull { (key, artistSongs) ->
                            currentCoroutineContext().ensureActive()
                            val displayName = partNames[key] ?: return@mapNotNull null
                            val artistIds = artistSongs.map { it.artistId }.distinct()
                            val untouched =
                                artistIds.singleOrNull() != null &&
                                    artistSongs.all { TagSplitPolicy.key(it.artistName) == key }
                            val id =
                                if (untouched) {
                                    artistIds.single()
                                } else {
                                    TagSplitPolicy.artistIdForName(displayName).also { syntheticId ->
                                        TagSplitPolicy.rememberSplitArtist(syntheticId, displayName)
                                    }
                                }
                            key to
                                Artist(
                                    id = id,
                                    albums = albumRepository.splitIntoAlbums(artistSongs, sortMode = AlbumSortMode.ArtistAlbums),
                                    filterSingles = Preferences.ignoreSingles,
                                    nameOverride = if (untouched) null else displayName,
                                )
                        }.toMap()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    emptyMap()
                }
            // Missing or ambiguous current media must not erase the recorded artist's statistics.
            expanded.map { count ->
                ArtistPlayStat(
                    key = ArtistPlayStat.Key.Recorded(count.artistName),
                    artistName = count.artistName,
                    artist = artistsByKey[TagSplitPolicy.key(count.artistName)],
                    playCount = count.playCount,
                    totalPlayCount = count.totalPlayCount,
                )
            }
        }

    private fun splitArtistNamesForStats(
        rawName: String,
        settings: TagSplitSettings,
    ): List<String> =
        if (settings.isEnabled(TagSplitField.Artist)) {
            TagSplitPolicy.split(rawName, settings).ifEmpty { listOf(rawName) }
        } else {
            listOf(rawName)
        }

    private class ExpandedAggregateCount(
        val artistName: String,
        val resolutionId: Long,
        var playCount: Long,
        var totalPlayCount: Long,
    )

    private suspend fun List<PlayCountEntity>.fromPlayCountToSongs(): List<Song> =
        withContext(IO) {
            filterNot { it.id == -1L || !File(it.data).exists() || GhostMode.isGhostPath(it.data) }
                .map { it.toSong() }
        }

    private fun List<Pair<PlayCountEntity, Long>>.toSongPlayStats(): List<SongPlayStat> =
        filterNot { (entity, _) -> entity.id == -1L || !File(entity.data).exists() || GhostMode.isGhostPath(entity.data) }
            .map { (entity, playCount) -> SongPlayStat(entity.toSong(), playCount) }

    private suspend fun List<HistoryEntity>.fromHistoryToSongs(): List<Song> =
        withContext(IO) {
            filterNot { it.id == -1L || !File(it.data).exists() || GhostMode.isGhostPath(it.data) }
                .map { it.toSong() }
        }

    companion object {
        private const val PLAY_STATS_LIMIT = 100

        /** Raw SQL groups fetched before split expansion, so split rows can still fill the top 100. */
        private const val RAW_ARTIST_STATS_LIMIT = PLAY_STATS_LIMIT * 4
    }
}
