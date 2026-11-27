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
import java.util.concurrent.ConcurrentHashMap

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
}

@SuppressLint("InlinedApi")
class RealGenreRepository(
    private val contentResolver: ContentResolver,
    private val songRepository: RealSongRepository,
) : GenreRepository {
    private val splitGenreSongCache = ConcurrentHashMap<Long, CachedGenreSongs>()

    override suspend fun genres(query: String): List<Genre> {
        val settings = Preferences.tagSplitSettings
        if (isGenreSplittingEnabled(settings)) {
            val songs =
                songRepository.songs(
                    songRepository.makeSongCursor(
                        selection = "$GENRE_SELECTION AND ${AudioColumns.GENRE} LIKE ?",
                        selectionValues = arrayOf("%$query%"),
                    ),
                )
            val genres =
                splitGenres(songs, settings).filter { genre ->
                    genre.name.contains(query, ignoreCase = true)
                }
            splitGenreSongCache.clear()
            return genres
        }
        return getGenresFromCursor(
            makeGenreCursor(selection = "${Genres.NAME} LIKE ?", selectionValues = arrayOf("%$query%")),
        )
    }

    override suspend fun genres(): List<Genre> {
        val settings = Preferences.tagSplitSettings
        if (isGenreSplittingEnabled(settings)) {
            val songs = songRepository.songs(songRepository.makeSongCursor(GENRE_SELECTION, null))
            val genres = with(GenreSortMode.AllGenres) { splitGenres(songs, settings).sorted() }
            splitGenreSongCache.clear()
            return genres
        }
        return with(GenreSortMode.AllGenres) {
            getGenresFromCursor(makeGenreCursor()).sorted()
        }
    }

    override suspend fun genre(song: Song): Genre {
        val settings = Preferences.tagSplitSettings
        if (isGenreSplittingEnabled(settings)) {
            TagSplitResolver.genreNames(song, settings).firstOrNull()?.let { name ->
                val id = TagSplitPolicy.genreIdForName(name)
                TagSplitPolicy.rememberSplitGenre(id, name)
                return Genre(id, name, splitGenreSongsCached(id, name, settings).size)
            }
        }
        val uri =
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                .buildUpon()
                .appendEncodedPath(song.id.toString())
                .appendEncodedPath("genres")
                .build()

        return makeGenreCursor(uri = uri).use {
            it.takeOrDefault(Genre.EmptyGenre) { getGenreFromCursor(this) }
        }
    }

    override suspend fun songs(genreId: Long): List<Song> {
        val settings = Preferences.tagSplitSettings
        if (TagSplitPolicy.isSplitGenreId(genreId) && isGenreSplittingEnabled(settings)) {
            val name =
                TagSplitPolicy.splitGenreName(genreId)
                    ?: resolveSplitGenreName(genreId, settings)
                    ?: return emptyList()
            TagSplitPolicy.rememberSplitGenre(genreId, name)
            return splitGenreSongsCached(genreId, name, settings)
        }
        // The genres table only stores songs that have a genre specified,
        // so we need to get songs without a genre a different way.
        return if (genreId == -1L) {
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
    ): List<Song> {
        val settings = Preferences.tagSplitSettings
        if (TagSplitPolicy.isSplitGenreId(genreId) && isGenreSplittingEnabled(settings)) {
            val name =
                TagSplitPolicy.splitGenreName(genreId)
                    ?: resolveSplitGenreName(genreId, settings)
                    ?: return emptyList()
            TagSplitPolicy.rememberSplitGenre(genreId, name)
            return splitGenreSongs(name, settings, query)
        }
        // The genres table only stores songs that have a genre specified,
        // so we need to get songs without a genre a different way.
        val pattern = RealSongRepository.generateSearchPattern(query)
        return if (genreId == -1L) {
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
        if (TagSplitPolicy.isSplitGenreId(genreId) && isGenreSplittingEnabled(settings)) {
            val name =
                TagSplitPolicy.splitGenreName(genreId)
                    ?: resolveSplitGenreName(genreId, settings)
                    ?: return Song.emptySong
            TagSplitPolicy.rememberSplitGenre(genreId, name)
            return splitGenreSongsCached(genreId, name, settings).firstOrNull() ?: Song.emptySong
        }
        return songRepository.song(makeGenreSongCursor(genreId, skipDurationFilter = true))
    }

    private fun isGenreSplittingEnabled(settings: TagSplitSettings): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && settings.isEnabled(TagSplitField.Genre)

    private fun splitGenres(
        songs: List<Song>,
        settings: TagSplitSettings,
    ): List<Genre> {
        val groups = LinkedHashMap<String, MutableList<Song>>()
        val names = HashMap<String, String>()
        songs.forEach { song ->
            TagSplitResolver.genreNames(song, settings).forEach { name ->
                val key = TagSplitPolicy.key(name) ?: return@forEach
                names.putIfAbsent(key, TagSplitPolicy.normalizeName(name) ?: name)
                groups.getOrPut(key) { mutableListOf() }.add(song)
            }
        }
        return groups.map { (key, group) ->
            val name = names.getValue(key)
            val id = TagSplitPolicy.genreIdForName(name)
            TagSplitPolicy.rememberSplitGenre(id, name)
            Genre(id, name, group.size)
        }
    }

    private fun splitGenreSongs(
        name: String,
        settings: TagSplitSettings,
        query: String? = null,
    ): List<Song> {
        val targetKey = TagSplitPolicy.key(name) ?: return emptyList()
        val pattern = query?.let(RealSongRepository::generateSearchPattern)
        val selection = pattern?.let { "$GENRE_SELECTION AND (${it.first})" } ?: GENRE_SELECTION
        val songs =
            songRepository.songs(
                songRepository.makeSongCursor(
                    selection = selection,
                    selectionValues = pattern?.second,
                ),
            )
        return with(SongSortMode.GenreSongs) {
            songs
                .filter { song ->
                    TagSplitResolver.genreNames(song, settings).any {
                        TagSplitPolicy.key(it) == targetKey
                    }
                }.sorted()
        }
    }

    /**
     * Split-genre covers ask for the same genre songs repeatedly while the grid scrolls, so keep
     * the resolved subset briefly instead of scanning the library for every bind.
     */
    private fun splitGenreSongsCached(
        genreId: Long,
        name: String,
        settings: TagSplitSettings,
    ): List<Song> {
        val now = SystemClock.elapsedRealtime()
        splitGenreSongCache[genreId]
            ?.takeIf { now - it.timestampMillis <= SPLIT_GENRE_SONGS_CACHE_TTL_MS }
            ?.let { return it.songs }
        val songs = splitGenreSongs(name, settings)
        if (splitGenreSongCache.size >= MAX_SPLIT_GENRE_SONGS_CACHE_ENTRIES) {
            splitGenreSongCache.clear()
        }
        splitGenreSongCache[genreId] = CachedGenreSongs(songs, now)
        return songs
    }

    private fun resolveSplitGenreName(
        genreId: Long,
        settings: TagSplitSettings,
    ): String? =
        songRepository
            .songs(songRepository.makeSongCursor(GENRE_SELECTION, null))
            .firstNotNullOfOrNull { song ->
                val names =
                    if (settings.isEnabled(TagSplitField.Genre)) {
                        TagSplitResolver.genreNames(song, settings)
                    } else {
                        listOfNotNull(TagSplitPolicy.normalizeName(song.genreName))
                    }
                names.firstOrNull { TagSplitPolicy.genreIdForName(it) == genreId }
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
                .filter { genre -> genre.id > -1 && genre.songCount > 0 }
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
        const val SPLIT_GENRE_SONGS_CACHE_TTL_MS = 10_000L
        const val MAX_SPLIT_GENRE_SONGS_CACHE_ENTRIES = 256
    }
}

private data class CachedGenreSongs(
    val songs: List<Song>,
    val timestampMillis: Long,
)
