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
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.MediaStore.Audio.AudioColumns
import android.provider.MediaStore.MediaColumns
import android.provider.OpenableColumns
import android.util.Log
import androidx.media3.common.MediaItem
import com.ssilencce.core.sort.SongSortMode
import com.ssilencce.data.local.MediaQueryDispatcher
import com.ssilencce.data.local.SongDurationFilterPolicy
import com.ssilencce.data.local.extra.ExtraFormatLibrary
import com.ssilencce.data.local.room.InclExclDao
import com.ssilencce.data.local.room.InclExclEntity
import com.ssilencce.data.local.tags.ExtraTagsIndex
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.files.getCanonicalPathSafe
import com.ssilencce.extensions.hasQ
import com.ssilencce.extensions.hasR
import com.ssilencce.extensions.utilities.getStringSafe
import com.ssilencce.extensions.utilities.mapIfValid
import com.ssilencce.extensions.utilities.takeOrDefault
import com.ssilencce.util.GhostMode
import com.ssilencce.util.Preferences
import okhttp3.internal.toLongOrDefault

interface SongRepository {
    fun songs(): List<Song>

    fun songs(query: String): List<Song>

    fun songs(cursor: Cursor?): List<Song>

    fun ghostSongs(query: String? = null): List<Song>

    suspend fun songsByUri(uri: Uri): List<Song>

    suspend fun songsByMediaItems(mediaItems: List<MediaItem>): Pair<List<Song>, List<MediaItem>>

    suspend fun songByMediaItem(mediaItem: MediaItem?): Song

    fun songByFilePath(
        filePath: String,
        ignoreBlacklist: Boolean = false,
    ): Song

    fun song(cursor: Cursor?): Song

    fun song(songId: Long): Song

    suspend fun initializeBlacklist()
}

@SuppressLint("InlinedApi")
class RealSongRepository(
    private val context: Context,
    private val inclExclDao: InclExclDao,
    private val extraTagsIndex: ExtraTagsIndex,
) : SongRepository {
    override fun songs(): List<Song> {
        val songs = songs(makeSongCursor(null, null))
        val all =
            if (Preferences.supplementaryLibraryScanEnabled) {
                songs + filterGhostExtraSongs(extraFormatSongs())
            } else {
                songs
            }
        return with(SongSortMode.AllSongs) { all.sorted() }
    }

    override fun songs(query: String): List<Song> {
        val columns =
            buildList {
                add(AudioColumns.TITLE)
                add(AudioColumns.ARTIST)
                add(AudioColumns.ALBUM)
                if (Preferences.useAlbumArtistIfArtistMissing) {
                    add(AudioColumns.ALBUM_ARTIST)
                }
            }
        val snapshot = extraTagsIndex.snapshot()
        val (selection, selectionValues) = searchSelection(columns, query, snapshot)
        val mediaSongs =
            songs(
                makeSongCursor(
                    selection = selection,
                    selectionValues = selectionValues,
                ),
            )
        if (!Preferences.supplementaryLibraryScanEnabled) return mediaSongs
        val extra =
            filterGhostExtraSongs(extraFormatSongs()).filter { song ->
                song.title.contains(query, ignoreCase = true) ||
                    song.artistName.contains(query, ignoreCase = true) ||
                    song.albumName.contains(query, ignoreCase = true) ||
                    (song.albumArtistName?.contains(query, ignoreCase = true) == true) ||
                    snapshot.matchesSortQuery(song.id, query)
            }
        return mediaSongs + extra
    }

    /**
     * Songs whose sort-name tags match [query] case/accent-insensitively via
     * the shared in-memory [ExtraTagsIndex.Snapshot]. Used by album/artist
     * search and never reads audio files per query.
     */
    fun songsBySortMatch(query: String): List<Song> {
        val snapshot = extraTagsIndex.snapshot()
        val ids = snapshot.matchedSongIds(query).filter { it > 0 }
        val mediaSongs =
            if (ids.isEmpty()) {
                emptyList()
            } else {
                val result = mutableListOf<Song>()
                ids.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunk ->
                    val placeholders = chunk.joinToString(",") { "?" }
                    result +=
                        songs(
                            makeSongCursor(
                                selection = "${AudioColumns._ID} IN ($placeholders)",
                                selectionValues = chunk.map { it.toString() }.toTypedArray(),
                            ),
                        )
                }
                result
            }
        if (!Preferences.supplementaryLibraryScanEnabled) return mediaSongs
        val extra =
            filterGhostExtraSongs(extraFormatSongs()).filter { song ->
                snapshot.matchesSortQuery(song.id, query)
            }
        return mediaSongs + extra
    }

    /**
     * MediaStore search selection matching the regular text columns with LIKE
     * plus songs whose sort-name tags (TITLESORT/ARTISTSORT/ALBUMSORT/
     * ALBUMARTISTSORT) match [query] case/accent-insensitively through the
     * shared in-memory [ExtraTagsIndex.Snapshot]. No files are read here.
     */
    private fun searchSelection(
        columns: List<String>,
        query: String,
        snapshot: ExtraTagsIndex.Snapshot,
    ): Pair<String, Array<String>> {
        val likeSelection = columns.joinToString(" OR ") { "$it LIKE ?" }
        val arguments = Array(columns.size) { "%$query%" }
        val matchedIds = snapshot.matchedSongIds(query).filter { it > 0 }
        if (matchedIds.isEmpty()) {
            return likeSelection to arguments
        }
        val idList = matchedIds.joinToString(",")
        return "($likeSelection OR ${AudioColumns._ID} IN ($idList))" to arguments
    }

    override fun songs(cursor: Cursor?): List<Song> =
        cursor.use {
            it.mapIfValid { getSongFromCursorImpl(this) }
        }

    override fun ghostSongs(query: String?): List<Song> {
        if (GhostMode.folderPaths.isEmpty()) return emptyList()
        val searchColumns =
            buildList {
                add(AudioColumns.TITLE)
                add(AudioColumns.ARTIST)
                add(AudioColumns.ALBUM)
                if (Preferences.useAlbumArtistIfArtistMissing) {
                    add(AudioColumns.ALBUM_ARTIST)
                }
            }
        val snapshot = extraTagsIndex.snapshot()
        val searchQuery = query?.takeIf { it.isNotBlank() }
        val searchPattern =
            searchQuery?.let { searchSelection(searchColumns, it, snapshot) }
        val extraGhost =
            if (Preferences.supplementaryLibraryScanEnabled) {
                ghostExtraFormatSongs().filter { song ->
                    searchQuery == null ||
                        song.title.contains(searchQuery, ignoreCase = true) ||
                        song.artistName.contains(searchQuery, ignoreCase = true) ||
                        song.albumName.contains(searchQuery, ignoreCase = true) ||
                        (song.albumArtistName?.contains(searchQuery, ignoreCase = true) == true) ||
                        snapshot.matchesSortQuery(song.id, searchQuery)
                }
            } else {
                emptyList()
            }
        return with(SongSortMode.AllSongs) {
            (
                songs(
                    makeSongCursor(
                        selection = searchPattern?.first,
                        selectionValues = searchPattern?.second,
                        ghostOnly = true,
                    ),
                ) + extraGhost
            ).sorted()
        }
    }

    override fun song(cursor: Cursor?): Song =
        cursor.use {
            it.takeOrDefault(Song.emptySong) { getSongFromCursorImpl(this) }
        }

    override fun song(songId: Long): Song =
        if (songId < 0) {
            ExtraFormatLibrary.songById(context, songId) ?: Song.emptySong
        } else {
            song(
                makeSongCursor(
                    selection = "${AudioColumns._ID}=?",
                    selectionValues = arrayOf(songId.toString()),
                    skipDurationFilter = true,
                    includeGhost = true,
                ),
            )
        }

    override suspend fun songsByUri(uri: Uri): List<Song> {
        var songs: List<Song> = emptyList()
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            val authority = uri.authority ?: ""
            when (authority) {
                MediaStore.AUTHORITY -> {
                    val songId = uri.lastPathSegment?.toLongOrNull()
                    if (songId != null) {
                        songs = listOf(song(songId))
                    }
                }

                else -> {
                    try {
                        if (hasQ()) {
                            val context = context.applicationContext
                            val id =
                                MediaStore
                                    .getMediaUri(context, uri)
                                    ?.lastPathSegment
                                    ?.toLongOrNull()
                            if (id != null) {
                                songs = listOf(song(id))
                            }
                        } else {
                            if (authority == "com.android.providers.media.documents") {
                                val id = getSongIdFromMediaProvider(uri)
                                if (id > -1) {
                                    songs = listOf(song(id))
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to retrieve song info from Uri: $uri", e)
                    }
                }
            }
        } else if (uri.scheme == ContentResolver.SCHEME_FILE) {
            val path = uri.path
            if (path != null) {
                songs = listOf(songByFilePath(path, true))
            }
        }

        if (songs.isEmpty() && uri.scheme == ContentResolver.SCHEME_CONTENT) {
            songs = listOf(findSongFromFileProviderUri(uri))
        }

        if (songs.isEmpty()) {
            Log.e(TAG, "Couldn't resolve songs from Uri: $uri")
        }

        return songs
    }

    override suspend fun songsByMediaItems(mediaItems: List<MediaItem>): Pair<List<Song>, List<MediaItem>> {
        if (mediaItems.isEmpty()) return (emptyList<Song>() to mediaItems)

        // Preload whitelist and blacklist if enabled to avoid redundant Room queries in the loop
        val whitelistedPaths =
            if (Preferences.whitelistEnabled) {
                inclExclDao.whitelistPaths().map { it.path }
            } else {
                null
            }

        val blacklistedPaths =
            if (Preferences.blacklistEnabled) {
                inclExclDao.blackListPaths().map { it.path }
            } else {
                null
            }

        val preResolved = HashMap<String, Song>()
        for (item in mediaItems) {
            val tagged = item.localConfiguration?.tag as? Song
            if (tagged != null) {
                preResolved[item.mediaId] = tagged
                continue
            }
            val numericId = item.mediaId.toLongOrNull()
            if (numericId != null && numericId < 0) {
                ExtraFormatLibrary.songById(context, numericId)?.let { preResolved[item.mediaId] = it }
            }
        }

        val ids =
            mediaItems
                .map { it.mediaId }
                .filter { it !in preResolved }
        val allSongs =
            buildList {
                ids.chunked(900).forEach { chunk ->
                    val selection = "${AudioColumns._ID} IN (${chunk.joinToString(",") { "?" }})"
                    val selectionArgs = chunk.toTypedArray()
                    addAll(
                        songs(
                            makeSongCursor(
                                selection = selection,
                                selectionValues = selectionArgs,
                                whitelistedPaths = whitelistedPaths,
                                blacklistedPaths = blacklistedPaths,
                                skipDurationFilter = true,
                                includeGhost = true,
                            ),
                        ),
                    )
                }
            }

        val songMap = allSongs.associateBy { it.id.toString() }

        val resultSongs = ArrayList<Song>(mediaItems.size)
        val missing = ArrayList<MediaItem>()

        for (item in mediaItems) {
            val song = preResolved[item.mediaId] ?: songMap[item.mediaId]
            if (song != null && song != Song.emptySong) {
                resultSongs.add(song)
            } else {
                missing.add(item)
            }
        }

        return resultSongs to missing
    }

    override suspend fun songByMediaItem(mediaItem: MediaItem?): Song {
        if (mediaItem != null) {
            var song = mediaItem.localConfiguration?.tag
            if (song == null || song !is Song) {
                val songId = mediaItem.mediaId.toLongOrNull()
                song =
                    if (songId != null) {
                        song(songId)
                    } else {
                        song(
                            makeSongCursor(
                                selection = "${AudioColumns._ID}=?",
                                selectionValues = arrayOf(mediaItem.mediaId),
                                skipDurationFilter = true,
                                includeGhost = true,
                            ),
                        )
                    }
            }
            return song
        }
        return Song.emptySong
    }

    override fun songByFilePath(
        filePath: String,
        ignoreBlacklist: Boolean,
    ): Song {
        ExtraFormatLibrary.songByPath(context, filePath)?.let { return it }
        return song(
            makeSongCursor(
                selection = "${AudioColumns.DATA}=?",
                selectionValues = arrayOf(filePath),
                ignoreBlacklist = ignoreBlacklist,
                skipDurationFilter = true,
                includeGhost = true,
            ),
        )
    }

    private fun extraFormatSongs(): List<Song> {
        val minDurationMs = Preferences.minimumSongDuration * 1000L
        val maxDurationMs = Preferences.maximumSongDuration * 1000L
        return ExtraFormatLibrary.songs(context).filter { song ->
            song.duration >= minDurationMs && (maxDurationMs <= 0 || song.duration <= maxDurationMs)
        }
    }

    private fun ghostExtraFormatSongs(): List<Song> = extraFormatSongs().filter(::isGhostExtraPath)

    /**
     * Mirrors the MediaStore ghost selection: folders managed by GhostMode are hidden from the
     * normal library even when the feature toggle is off, and only GhostSearch includes them.
     */
    private fun filterGhostExtraSongs(songs: List<Song>): List<Song> = if (GhostMode.folderPaths.isEmpty()) songs else songs.filterNot(::isGhostExtraPath)

    private fun isGhostExtraPath(song: Song): Boolean {
        val path = song.data.replace('\\', '/')
        return GhostMode.folderPaths.any { folder -> path == folder || path.startsWith("$folder/") }
    }

    override suspend fun initializeBlacklist() {
        val excludedPaths =
            listOf(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_ALARMS),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_NOTIFICATIONS),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_RINGTONES),
            )
        for (path in excludedPaths) {
            inclExclDao.insertPath(InclExclEntity(path.getCanonicalPathSafe(), InclExclDao.BLACKLIST))
        }
    }

    fun makeSongCursor(
        queryDispatcher: MediaQueryDispatcher,
        ignoreBlacklist: Boolean = false,
        whitelistedPaths: List<String>? = null,
        blacklistedPaths: List<String>? = null,
        skipDurationFilter: Boolean = false,
        includeGhost: Boolean = false,
        ghostOnly: Boolean = false,
    ): Cursor? {
        if (!skipDurationFilter) {
            SongDurationFilterPolicy
                .selectionFragments(
                    column = AudioColumns.DURATION,
                    minSeconds = Preferences.minimumSongDuration,
                    maxSeconds = Preferences.maximumSongDuration,
                ).forEach { selection -> queryDispatcher.addSelection(selection) }
        }

        if (!ignoreBlacklist) {
            // Whitelist
            if (Preferences.whitelistEnabled) {
                val whitelisted = whitelistedPaths ?: inclExclDao.whitelistPaths().map { it.path }
                if (whitelisted.isNotEmpty()) {
                    queryDispatcher.addSelection(generateWhitelistSelection(whitelisted.size))
                    queryDispatcher.addArguments(*addLibrarySelectionValues(whitelisted))
                }
            }

            // Blacklist
            if (Preferences.blacklistEnabled) {
                val blacklisted = blacklistedPaths ?: inclExclDao.blackListPaths().map { it.path }
                if (blacklisted.isNotEmpty()) {
                    queryDispatcher.addSelection(generateBlacklistSelection(blacklisted.size))
                    queryDispatcher.addArguments(*addLibrarySelectionValues(blacklisted))
                }
            }
        }

        val ghostSelection =
            when {
                ghostOnly -> GhostMode.inclusionSelection()
                !includeGhost -> GhostMode.exclusionSelection()
                else -> null
            }
        ghostSelection?.let {
            queryDispatcher.addSelection(it.selection)
            queryDispatcher.addArguments(*it.arguments)
        }

        return try {
            queryDispatcher.dispatch()
        } catch (e: SecurityException) {
            Log.e(TAG, "Couldn't load songs", e)
            null
        }
    }

    fun makeSongCursor(
        selection: String?,
        selectionValues: Array<String>?,
        sortOrder: String? = null,
        ignoreBlacklist: Boolean = false,
        whitelistedPaths: List<String>? = null,
        blacklistedPaths: List<String>? = null,
        skipDurationFilter: Boolean = false,
        includeGhost: Boolean = false,
        ghostOnly: Boolean = false,
    ): Cursor? {
        val queryDispatcher =
            MediaQueryDispatcher()
                .setProjection(getBaseProjection())
                .setSelection(BASE_SELECTION)
                .setSelectionArguments(selectionValues)
                .addSelection(selection)
                .setSortOrder(sortOrder ?: MediaStore.Audio.Media.DEFAULT_SORT_ORDER)
        return makeSongCursor(
            queryDispatcher,
            ignoreBlacklist,
            whitelistedPaths,
            blacklistedPaths,
            skipDurationFilter,
            includeGhost,
            ghostOnly,
        )
    }

    private fun generateWhitelistSelection(pathCount: Int): String =
        buildString {
            append("(")
            append((1..pathCount).joinToString(" OR ") { "${AudioColumns.DATA} LIKE ?" })
            append(")")
        }

    private fun generateBlacklistSelection(pathCount: Int): String = (1..pathCount).joinToString(" AND ") { "${AudioColumns.DATA} NOT LIKE ?" }

    private fun addLibrarySelectionValues(paths: List<String>): Array<String> = Array(paths.size) { index -> "${paths[index]}%" }

    private fun getSongIdFromMediaProvider(uri: Uri): Long {
        val docId = DocumentsContract.getDocumentId(uri)
        val parts = docId.split(":")
        return if (parts.size == 2) parts[1].toLongOrDefault(-1) else -1
    }

    private fun getDisplayNameAndSize(uri: Uri): Pair<String, Long>? {
        return MediaQueryDispatcher(uri)
            .withColumns(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
            .dispatch()
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name =
                        cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                    val size = cursor.getLong(cursor.getColumnIndexOrThrow(OpenableColumns.SIZE))
                    return name to size
                } else {
                    null
                }
            }
    }

    private fun findSongFromFileProviderUri(uri: Uri): Song {
        val (name, size) =
            getDisplayNameAndSize(uri)
                ?: return Song.emptySong

        val selection = "${AudioColumns.DISPLAY_NAME} = ? AND ${AudioColumns.SIZE} = ?"
        val selectionArgs = arrayOf(name, size.toString())

        val cursor =
            makeSongCursor(
                selection,
                selectionArgs,
                ignoreBlacklist = true,
                skipDurationFilter = true,
                includeGhost = true,
            )
        return song(cursor)
    }

    private fun getSongFromCursorImpl(cursor: Cursor): Song {
        val id = cursor.getLong(0)
        val data = cursor.getString(cursor.getColumnIndexOrThrow(AudioColumns.DATA))
        val title = cursor.getString(cursor.getColumnIndexOrThrow(AudioColumns.TITLE))
        val trackNumber = cursor.getInt(cursor.getColumnIndexOrThrow(AudioColumns.TRACK))
        val year = cursor.getInt(cursor.getColumnIndexOrThrow(AudioColumns.YEAR))
        val size = cursor.getLong(cursor.getColumnIndexOrThrow(AudioColumns.SIZE))
        val duration = cursor.getLong(cursor.getColumnIndexOrThrow(AudioColumns.DURATION))
        val dateAdded = cursor.getLong(cursor.getColumnIndexOrThrow(AudioColumns.DATE_ADDED))
        val dateModified = cursor.getLong(cursor.getColumnIndexOrThrow(AudioColumns.DATE_MODIFIED))
        val albumId = cursor.getLong(cursor.getColumnIndexOrThrow(AudioColumns.ALBUM_ID))
        val albumName = cursor.getStringSafe(AudioColumns.ALBUM) ?: Album.UNKNOWN_ALBUM_DISPLAY_NAME
        val artistId = cursor.getLong(cursor.getColumnIndexOrThrow(AudioColumns.ARTIST_ID))
        val artistName = cursor.getStringSafe(AudioColumns.ARTIST) ?: ""
        val albumArtistName = cursor.getStringSafe(AudioColumns.ALBUM_ARTIST)
        val genreName = cursor.getStringSafe(AudioColumns.GENRE)
        val volumeName = cursor.getStringSafe(AudioColumns.VOLUME_NAME)
        val composerName =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getStringSafe(MediaColumns.COMPOSER)
            } else {
                null
            }
        val discNumber =
            if (hasR()) {
                cursor.getInt(cursor.getColumnIndexOrThrow(MediaColumns.DISC_NUMBER))
            } else {
                0
            }
        return Song(
            id,
            data,
            title,
            trackNumber,
            year,
            size,
            duration,
            dateAdded,
            dateModified,
            albumId,
            albumName,
            artistId,
            artistName,
            albumArtistName,
            genreName,
            volumeName,
            composerName,
            discNumber,
        )
    }

    companion object {
        private val TAG = RealSongRepository::class.java.simpleName

        const val BASE_SELECTION = "${AudioColumns.TITLE} != '' AND ${AudioColumns.IS_MUSIC} = 1"
        const val SEARCH_SELECTION = "${AudioColumns.TITLE} LIKE ? OR ${AudioColumns.ARTIST} LIKE ? OR ${AudioColumns.ALBUM} LIKE ?"

        @SuppressLint("InlinedApi")
        private val BASE_PROJECTION =
            arrayOf(
                AudioColumns._ID, // 0
                AudioColumns.DATA, // 1
                AudioColumns.TITLE, // 2
                AudioColumns.TRACK, // 3
                AudioColumns.YEAR, // 4
                AudioColumns.SIZE, // 5
                AudioColumns.DURATION, // 6
                AudioColumns.DATE_ADDED, // 7
                AudioColumns.DATE_MODIFIED, // 8
                AudioColumns.ALBUM_ID, // 9
                AudioColumns.ALBUM, // 10
                AudioColumns.ARTIST_ID, // 11
                AudioColumns.ARTIST, // 12
                AudioColumns.ALBUM_ARTIST, // 13
            )

        fun getAudioContentUri(): Uri =
            if (hasQ()) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

        fun getBaseProjection(idColumn: String = AudioColumns._ID): Array<String> {
            var baseProjection = BASE_PROJECTION
            if (hasR()) {
                baseProjection += AudioColumns.GENRE
            }
            if (hasQ()) {
                baseProjection += AudioColumns.VOLUME_NAME
            }
            if (hasR()) {
                baseProjection += MediaColumns.COMPOSER
            }
            if (hasR()) {
                baseProjection += MediaColumns.DISC_NUMBER
            }
            if (idColumn != AudioColumns._ID) {
                return baseProjection.copyOf().apply { set(0, idColumn) }
            }
            return baseProjection
        }

        fun generateSearchPattern(
            term: String,
            selection: String = SEARCH_SELECTION,
        ) = selection to Array(selection.count { it == '?' }) { "%$term%" }
    }
}
