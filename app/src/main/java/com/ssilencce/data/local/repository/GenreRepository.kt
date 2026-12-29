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

import android.annotation.SuppressLint
import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.BaseColumns
import android.provider.MediaStore
import android.provider.MediaStore.Audio.AudioColumns
import android.provider.MediaStore.Audio.Genres
import com.ssilencce.core.model.TagSplitField
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.TagSplitSettings
import com.ssilencce.core.model.download.LyricsStatus
import com.ssilencce.core.sort.GenreSortMode
import com.ssilencce.core.sort.SongSortMode
import com.ssilencce.data.local.SongDurationFilterPolicy
import com.ssilencce.data.model.Genre
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.utilities.getLongSafe
import com.ssilencce.extensions.utilities.getStringSafe
import com.ssilencce.extensions.utilities.mapIfValid
import com.ssilencce.extensions.utilities.takeOrDefault
import com.ssilencce.util.GhostMode
import com.ssilencce.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface GenreRepository {
    suspend fun genres(query: String): List<Genre>

    suspend fun genres(): List<Genre>

    suspend fun genre(song: Song): Genre

    suspend fun songs(genreId: Long): List<Song>

    suspend fun songs(
        genreId: Long,
        query: String,
    ): List<Song>

    fun song(genreId: Long): Song

    /** Split genre display name for a synthetic genre id, or null for legacy MediaStore ids. */
    suspend fun genreName(genreId: Long): String?

    /** Drops the cached split-genre snapshot; the next query rescans the library. */
    fun invalidateCache()
}

@SuppressLint("InlinedApi")
class RealGenreRepository(
    private val contentResolver: ContentResolver,
    private val songRepository: RealSongRepository,
) : GenreRepository {
    private val snapshotLock = Any()

    @Volatile
    private var splitSnapshot: GenreSplitSnapshot? = null

    override fun invalidateCache() {
        splitSnapshot = null
    }

    override suspend fun genres(query: String): List<Genre> =
        withContext(Dispatchers.IO) {
            val settings = Preferences.tagSplitSettings
            if (isGenreSplittingEnabled(settings)) {
                return@withContext splitSnapshot(settings).genres.filter { genre ->
                    genre.name.contains(query, ignoreCase = true)
                }
            }
            getGenresFromCursor(
                makeGenreCursor(selection = "${Genres.NAME} LIKE ?", selectionValues = arrayOf("%$query%")),
            )
        }

    override suspend fun genres(): List<Genre> =
        withContext(Dispatchers.IO) {
            val settings = Preferences.tagSplitSettings
            if (isGenreSplittingEnabled(settings)) {
                val genres = splitSnapshot(settings).genres
                return@withContext with(GenreSortMode.AllGenres) { genres.sorted() }
            }
            with(GenreSortMode.AllGenres) {
                getGenresFromCursor(makeGenreCursor()).sorted()
            }
        }

    override suspend fun genre(song: Song): Genre =
        withContext(Dispatchers.IO) {
            val settings = Preferences.tagSplitSettings
            if (isGenreSplittingEnabled(settings)) {
                TagSplitResolver.genreNames(song, settings).firstOrNull()?.let { name ->
                    val id = TagSplitPolicy.genreIdForName(name)
                    TagSplitPolicy.rememberSplitGenre(id, name)
                    val count = splitSnapshot(settings).songsById[id]?.size ?: 0
                    return@withContext Genre(id, name, count)
                }
            }
            val uri =
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    .buildUpon()
                    .appendEncodedPath(song.id.toString())
                    .appendEncodedPath("genres")
                    .build()

            makeGenreCursor(uri = uri)
                .use {
                    it.takeOrDefault(Genre.EmptyGenre) { getGenreFromCursor(this) }
                }.takeUnless { LyricsStatus.isLyricsStatusMarker(it.name) } ?: Genre.EmptyGenre
        }

    override suspend fun songs(genreId: Long): List<Song> =
        withContext(Dispatchers.IO) {
            val settings = Preferences.tagSplitSettings
            if (isSplitGenreId(genreId, settings)) {
                return@withContext splitSnapshot(settings).songsById[genreId].orEmpty()
            }
            // The genres table only stores songs that have a genre specified,
            // so we need to get songs without a genre a different way.
            if (genreId == -1L) {
                getSongsWithNoGenre()
            } else {
                with(SongSortMode.GenreSongs) {
                    songRepository.songs(makeGenreSongCursor(genreId)).sorted()
                }
            }
        }

    override suspend fun songs(
        genreId: Long,
        query: String,
    ): List<Song> =
        withContext(Dispatchers.IO) {
            val settings = Preferences.tagSplitSettings
            if (isSplitGenreId(genreId, settings)) {
                return@withContext filterByQuery(splitSnapshot(settings).songsById[genreId].orEmpty(), query)
            }
            // The genres table only stores songs that have a genre specified,
            // so we need to get songs without a genre a different way.
            val pattern = RealSongRepository.generateSearchPattern(query)
            if (genreId == -1L) {
                emptyList()
            } else {
                songRepository.songs(
                    makeGenreSongCursor(
                        genreId = genreId,
                        selection = "${RealSongRepository.BASE_SELECTION} AND (${pattern.first})",
                        selectionValues = pattern.second,
                    ),
                )
            }
        }

    override fun song(genreId: Long): Song {
        val settings = Preferences.tagSplitSettings
        if (isSplitGenreId(genreId, settings)) {
            return splitSnapshot(settings).songsById[genreId]?.firstOrNull() ?: Song.emptySong
        }
        return songRepository.song(makeGenreSongCursor(genreId, skipDurationFilter = true))
    }

    override suspend fun genreName(genreId: Long): String? =
        withContext(Dispatchers.IO) {
            val settings = Preferences.tagSplitSettings
            if (isSplitGenreId(genreId, settings)) {
                splitSnapshot(settings).genresById[genreId]?.name
                    ?: TagSplitPolicy.splitGenreName(genreId)
            } else {
                null
            }
        }

    private fun isGenreSplittingEnabled(settings: TagSplitSettings): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && settings.isEnabled(TagSplitField.Genre)

    private fun isSplitGenreId(
        genreId: Long,
        settings: TagSplitSettings,
    ): Boolean = TagSplitPolicy.isSplitGenreId(genreId) && isGenreSplittingEnabled(settings)

    private fun splitSnapshot(settings: TagSplitSettings): GenreSplitSnapshot {
        val signature = settingsSignature(settings)
        val now = SystemClock.elapsedRealtime()
        splitSnapshot?.takeIf { it.matches(signature, now) }?.let { return it }
        return synchronized(snapshotLock) {
            val lockedNow = SystemClock.elapsedRealtime()
            splitSnapshot?.takeIf { it.matches(signature, lockedNow) }
                ?: run {
                    val songs = songRepository.songs(songRepository.makeSongCursor(GENRE_SELECTION, null))
                    GenreSplitIndexBuilder
                        .build(songs, settings, signature, lockedNow)
                        .also { splitSnapshot = it }
                }
        }
    }

    private fun GenreSplitSnapshot.matches(
        signature: String,
        now: Long,
    ): Boolean = this.signature == signature && now - builtAtMillis <= SPLIT_SNAPSHOT_TTL_MS

    private fun settingsSignature(settings: TagSplitSettings): String =
        buildString {
            append(settings.isEnabled(TagSplitField.Genre))
            settings.separators.forEach { separator ->
                append('\u0000')
                append(separator)
            }
            append('\u0001')
            append(Preferences.minimumSongDuration)
            append('\u0001')
            append(Preferences.maximumSongDuration)
            append('\u0001')
            append(GhostMode.isFilteringActive)
            append('\u0001')
            append(Preferences.whitelistEnabled)
            append('\u0001')
            append(Preferences.blacklistEnabled)
        }

    private fun filterByQuery(
        songs: List<Song>,
        query: String,
    ): List<Song> {
        val needle = query.trim()
        if (needle.isEmpty()) return songs
        return songs.filter { song ->
            song.title.contains(needle, ignoreCase = true) ||
                song.artistName.contains(needle, ignoreCase = true) ||
                song.albumName.contains(needle, ignoreCase = true)
        }
    }

    private fun getSongCount(genreId: Long): Int {
        val ghostSelection = GhostMode.exclusionSelection()
        val selection =
            (
                listOf(RealSongRepository.BASE_SELECTION) +
                    durationSelection() +
                    listOfNotNull(ghostSelection?.selection)
            ).joinToString(" AND ")
        contentResolver
            .query(
                Genres.Members.getContentUri(MediaStore.VOLUME_EXTERNAL, genreId),
                arrayOf(BaseColumns._ID),
                selection,
                ghostSelection?.arguments,
                null,
            ).use {
                return it?.count ?: 0
            }
    }

    private fun durationSelection(): List<String> =
        SongDurationFilterPolicy.selectionFragments(
            column = MediaStore.Audio.AudioColumns.DURATION,
            minSeconds = Preferences.minimumSongDuration,
            maxSeconds = Preferences.maximumSongDuration,
        )

    private fun getGenreFromCursor(cursor: Cursor): Genre {
        val id = cursor.getLongSafe(Genres._ID)
        val name = cursor.getStringSafe(Genres.NAME)
        val songCount = getSongCount(id)
        return Genre(id, name ?: "", songCount)
    }

    private fun getSongsWithNoGenre(): List<Song> {
        val selection = "${BaseColumns._ID} NOT IN (SELECT ${Genres.Members.AUDIO_ID} FROM audio_genres_map)"
        return with(SongSortMode.GenreSongs) {
            songRepository
                .songs(songRepository.makeSongCursor(selection, null))
                .sorted()
        }
    }

    private fun getGenresFromCursor(cursor: Cursor?): List<Genre> =
        cursor.use {
            it
                .mapIfValid { getGenreFromCursor(this) }
                // Legacy lyrics-status markers are statuses, never genres (run-12 fw2).
                .filter { genre -> genre.id > -1 && genre.songCount > 0 && !LyricsStatus.isLyricsStatusMarker(genre.name) }
        }

    private fun makeGenreCursor(
        uri: Uri = Genres.EXTERNAL_CONTENT_URI,
        selection: String? = null,
        selectionValues: Array<String>? = null,
    ): Cursor? {
        return try {
            contentResolver.query(
                uri,
                arrayOf(Genres._ID, Genres.NAME),
                selection,
                selectionValues,
                Genres.DEFAULT_SORT_ORDER,
            )
        } catch (e: SecurityException) {
            return null
        }
    }

    private fun makeGenreSongCursor(
        genreId: Long,
        selection: String = RealSongRepository.BASE_SELECTION,
        selectionValues: Array<String>? = null,
        skipDurationFilter: Boolean = false,
    ): Cursor? {
        val ghostSelection = GhostMode.exclusionSelection()
        val fullSelection =
            buildList {
                add(selection)
                if (!skipDurationFilter) {
                    addAll(durationSelection())
                }
                ghostSelection?.let { add(it.selection) }
            }.joinToString(" AND ")
        val fullSelectionValues =
            (selectionValues ?: emptyArray()) + (ghostSelection?.arguments ?: emptyArray())
        return try {
            contentResolver.query(
                Genres.Members.getContentUri(MediaStore.VOLUME_EXTERNAL, genreId),
                RealSongRepository.getBaseProjection(),
                fullSelection,
                fullSelectionValues.ifEmpty { null },
                Genres.Members.DEFAULT_SORT_ORDER,
            )
        } catch (e: SecurityException) {
            return null
        }
    }

    private companion object {
        const val GENRE_SELECTION = "${AudioColumns.GENRE} IS NOT NULL AND ${AudioColumns.GENRE} != ''"
        const val SPLIT_SNAPSHOT_TTL_MS = 10_000L
    }
}
