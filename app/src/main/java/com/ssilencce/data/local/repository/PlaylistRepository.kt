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
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.map
import androidx.room.withTransaction
import com.ssilencce.R
import com.ssilencce.core.SsilencceDatabase
import com.ssilencce.core.sort.PlaylistSortMode
import com.ssilencce.data.local.room.PlaylistDao
import com.ssilencce.data.local.room.PlaylistEntity
import com.ssilencce.data.local.room.PlaylistWithSongs
import com.ssilencce.data.local.room.SongEntity
import com.ssilencce.data.mapper.toSongEntity
import com.ssilencce.data.mapper.toSongs
import com.ssilencce.data.model.Playlist
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.utilities.mapIfValid
import com.ssilencce.extensions.utilities.takeOrDefault
import com.ssilencce.util.GhostMode
import com.ssilencce.util.cursor.SortedCursorUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

interface PlaylistRepository {
    fun devicePlaylists(): List<Playlist>

    fun devicePlaylist(playlistId: Long): Playlist

    fun devicePlaylistSongs(playlistId: Long): List<Song>

    suspend fun createPlaylist(playlistEntity: PlaylistEntity): Long

    suspend fun createPlaylistWithSongsIfNameFree(
        playlist: PlaylistEntity,
        songs: List<Song>,
    ): Long

    suspend fun replacePlaylistContentsIfEligible(
        playlistId: Long,
        expectedName: String,
        favoritesName: String,
        songs: List<Song>,
    ): Boolean

    suspend fun checkPlaylistExists(playlistName: String): List<PlaylistEntity>

    fun checkPlaylistExists(playListId: Long): LiveData<Boolean>

    suspend fun playlists(): List<PlaylistEntity>

    suspend fun playlistsWithSongs(sorted: Boolean = false): List<PlaylistWithSongs>

    suspend fun playlistWithSongs(playlistId: Long): PlaylistWithSongs

    fun playlistWithSongsObservable(playlistId: Long): LiveData<PlaylistWithSongs>

    suspend fun playlistSongs(playlistId: Long): List<SongEntity>

    fun playlistSongsObservable(playListId: Long): LiveData<List<SongEntity>>

    suspend fun searchPlaylists(searchQuery: String): List<PlaylistWithSongs>

    suspend fun searchPlaylistSongs(
        playlistId: Long,
        searchQuery: String,
    ): List<SongEntity>

    suspend fun insertSongs(songs: List<SongEntity>)

    suspend fun renamePlaylistEntity(
        playlistId: Long,
        name: String,
    )

    suspend fun updatePlaylist(playlist: PlaylistEntity)

    suspend fun favoritePlaylist(): PlaylistEntity

    suspend fun checkFavoritePlaylist(): PlaylistEntity?

    suspend fun favoriteSongs(): List<Song>

    fun favoriteSongsFlow(): Flow<List<Song>>

    suspend fun toggleFavorite(song: Song): Boolean

    suspend fun isSongFavorite(songId: Long): Boolean

    suspend fun findSongsInFavorites(songs: List<Song>): List<SongEntity>

    suspend fun findSongInPlaylist(
        playlistId: Long,
        song: Song,
    ): SongEntity?

    suspend fun findSongsInPlaylist(
        playlistId: Long,
        songs: List<Song>,
    ): List<SongEntity>

    suspend fun removeSongFromPlaylist(songEntity: SongEntity)

    suspend fun checkSongExistInPlaylist(
        playlistEntity: PlaylistEntity,
        song: Song,
    ): Boolean

    suspend fun deletePlaylists(playlists: List<PlaylistEntity>)

    suspend fun deleteSongFromAllPlaylists(songId: Long)

    suspend fun deleteSongsFromPlaylist(songs: List<SongEntity>)

    suspend fun deleteSongsFromAllPlaylists(songsIds: List<Long>)

    suspend fun countSongsInAllPlaylists(songsIds: List<Long>): Int
}

class RealPlaylistRepository(
    private val context: Context,
    private val songRepository: SongRepository,
    private val playlistDao: PlaylistDao,
    private val database: SsilencceDatabase,
    private val playlistQueueSync: PlaylistQueueSync,
) : PlaylistRepository {
    override fun devicePlaylists(): List<Playlist> =
        makePlaylistCursor().use {
            it.mapIfValid {
                Playlist(getLong(0), getString(1))
            }
        }

    @Suppress("DEPRECATION")
    override fun devicePlaylist(playlistId: Long): Playlist =
        makePlaylistCursor("${MediaStore.Audio.Playlists._ID}=?", arrayOf(playlistId.toString())).use {
            it.takeOrDefault(Playlist.EmptyPlaylist) {
                Playlist(getLong(0), getString(1))
            }
        }

    override fun devicePlaylistSongs(playlistId: Long): List<Song> {
        val sortedCursor = SortedCursorUtil.makeSortedCursor(makePlaylistSongsCursor(playlistId), 0)
        return songRepository.songs(sortedCursor)
    }

    override suspend fun createPlaylist(playlistEntity: PlaylistEntity): Long = playlistDao.createPlaylist(playlistEntity)

    override suspend fun createPlaylistWithSongsIfNameFree(
        playlist: PlaylistEntity,
        songs: List<Song>,
    ): Long =
        database.withTransaction {
            if (playlistDao.countPlaylistsByName(playlist.playlistName) > 0) {
                return@withTransaction -1L
            }
            val playlistId = playlistDao.createPlaylist(playlist)
            if (playlistId == -1L) {
                return@withTransaction -1L
            }
            if (songs.isNotEmpty()) {
                playlistDao.insertSongsToPlaylist(songs.map { it.toSongEntity(playlistId) })
            }
            playlistId
        }

    override suspend fun replacePlaylistContentsIfEligible(
        playlistId: Long,
        expectedName: String,
        favoritesName: String,
        songs: List<Song>,
    ): Boolean =
        database.withTransaction {
            val target = playlistDao.playlistById(playlistId) ?: return@withTransaction false
            if (target.playlistName != expectedName || expectedName == favoritesName) {
                return@withTransaction false
            }
            if (playlistDao.countPlaylistsByName(expectedName) != 1) {
                return@withTransaction false
            }
            playlistDao.deleteAllSongsFromPlaylists(listOf(playlistId))
            if (songs.isNotEmpty()) {
                playlistDao.insertSongsToPlaylist(songs.map { it.toSongEntity(playlistId) })
            }
            true
        }

    override suspend fun checkPlaylistExists(playlistName: String): List<PlaylistEntity> = playlistDao.playlist(playlistName)

    override fun checkPlaylistExists(playListId: Long): LiveData<Boolean> = playlistDao.checkPlaylistExists(playListId)

    override suspend fun playlists(): List<PlaylistEntity> = playlistDao.playlists()

    override suspend fun playlistsWithSongs(sorted: Boolean): List<PlaylistWithSongs> =
        playlistDao.playlistsWithSongs().let { playlistWithSongs ->
            val visiblePlaylists = playlistWithSongs.map { it.withoutGhostSongs() }
            if (sorted) {
                with(PlaylistSortMode.AllPlaylists) {
                    visiblePlaylists.sorted()
                }
            } else {
                visiblePlaylists
            }
        }

    override suspend fun playlistWithSongs(playlistId: Long): PlaylistWithSongs = playlistDao.playlistWithSongs(playlistId)?.withoutGhostSongs() ?: PlaylistWithSongs.Empty

    override fun playlistWithSongsObservable(playlistId: Long): LiveData<PlaylistWithSongs> =
        playlistDao.playlistWithSongsObservable(playlistId).map { result ->
            result ?: PlaylistWithSongs.Empty
        }

    override suspend fun playlistSongs(playlistId: Long): List<SongEntity> = GhostMode.filterSongEntities(playlistDao.songsFromPlaylist(playlistId))

    override fun playlistSongsObservable(playListId: Long): LiveData<List<SongEntity>> = playlistDao.songsFromPlaylistObservable(playListId)

    override suspend fun searchPlaylists(searchQuery: String): List<PlaylistWithSongs> = playlistDao.searchPlaylists("%$searchQuery%").map { it.withoutGhostSongs() }

    override suspend fun searchPlaylistSongs(
        playlistId: Long,
        searchQuery: String,
    ): List<SongEntity> = GhostMode.filterSongEntities(playlistDao.searchSongs(playlistId, "%$searchQuery%"))

    override suspend fun insertSongs(songs: List<SongEntity>) {
        playlistDao.insertSongsToPlaylist(songs)
    }

    override suspend fun renamePlaylistEntity(
        playlistId: Long,
        name: String,
    ) = playlistDao.renamePlaylist(playlistId, name)

    override suspend fun updatePlaylist(playlist: PlaylistEntity) = playlistDao.updatePlaylist(playlist)

    override suspend fun favoritePlaylist(): PlaylistEntity {
        val favorite = context.getString(R.string.favorites_label)
        val playlist: PlaylistEntity? = playlistDao.playlist(favorite).firstOrNull()
        return if (playlist != null) {
            playlist
        } else {
            createPlaylist(PlaylistEntity(playlistName = favorite))
            playlistDao.playlist(favorite).first()
        }
    }

    override suspend fun checkFavoritePlaylist(): PlaylistEntity? {
        val favorite = context.getString(R.string.favorites_label)
        return playlistDao.playlist(favorite).firstOrNull()
    }

    override suspend fun favoriteSongs(): List<Song> {
        val favorite = context.getString(R.string.favorites_label)
        val favoritesPlaylist = playlistDao.playlist(favorite)
        return if (favoritesPlaylist.isNotEmpty()) {
            GhostMode.filterSongs(playlistDao.favoritesSongs(favoritesPlaylist.single().playListId).toSongs())
        } else {
            emptyList()
        }
    }

    override fun favoriteSongsFlow(): Flow<List<Song>> =
        playlistDao.favoritesSongsFlow(context.getString(R.string.favorites_label)).map {
            withContext(Dispatchers.Default) {
                GhostMode.filterSongs(it.toSongs())
            }
        }

    override suspend fun toggleFavorite(song: Song): Boolean {
        val playlist = favoritePlaylist()
        val songEntity = song.toSongEntity(playlist.playListId)
        val favoriteSong = findSongInPlaylist(playlist.playListId, song)
        return if (favoriteSong != null) {
            removeSongFromPlaylist(songEntity)
            playlistQueueSync.onPlaylistSongsChanged(
                playlistId = playlist.playListId,
                addedSongIds = emptyList(),
                removedSongIds = listOf(song.id),
                includeFavoritesSource = true,
            )
            false
        } else {
            insertSongs(listOf(songEntity))
            playlistQueueSync.onPlaylistSongsChanged(
                playlistId = playlist.playListId,
                addedSongIds = listOf(song.id),
                removedSongIds = emptyList(),
                includeFavoritesSource = true,
            )
            true
        }
    }

    override suspend fun isSongFavorite(songId: Long): Boolean {
        val favorites = playlistDao.playlist(context.getString(R.string.favorites_label)).firstOrNull()
        if (favorites != null) {
            return playlistDao.checkSongExistInPlaylist(favorites.playListId, songId)
        }
        return false
    }

    override suspend fun findSongsInFavorites(songs: List<Song>): List<SongEntity> {
        val favorites = playlistDao.playlist(context.getString(R.string.favorites_label)).firstOrNull()
        if (favorites != null) {
            return buildList {
                songs
                    .map { it.id }
                    .chunked(MAX_ITEMS_PER_CHUNK)
                    .forEach { chunkIds ->
                        addAll(playlistDao.findSongsInPlaylist(favorites.playListId, chunkIds))
                    }
            }
        }
        return emptyList()
    }

    override suspend fun findSongInPlaylist(
        playlistId: Long,
        song: Song,
    ) = playlistDao.findSongInPlaylist(playlistId, song.id)

    override suspend fun findSongsInPlaylist(
        playlistId: Long,
        songs: List<Song>,
    ): List<SongEntity> {
        if (songs.isEmpty()) return emptyList()
        return buildList {
            songs
                .map { it.id }
                .chunked(MAX_ITEMS_PER_CHUNK)
                .forEach { chunkIds ->
                    addAll(playlistDao.findSongsInPlaylist(playlistId, chunkIds))
                }
        }
    }

    override suspend fun removeSongFromPlaylist(songEntity: SongEntity) = playlistDao.deleteSongsFromPlaylist(songEntity.playlistCreatorId, listOf(songEntity.id))

    override suspend fun checkSongExistInPlaylist(
        playlistEntity: PlaylistEntity,
        song: Song,
    ): Boolean = playlistDao.checkSongExistInPlaylist(playlistEntity.playListId, song.id)

    override suspend fun deletePlaylists(playlists: List<PlaylistEntity>) {
        playlists
            .map { it.playListId }
            .chunked(MAX_ITEMS_PER_CHUNK)
            .forEach { chunkPlaylistIds ->
                playlistDao.removeSongsAndDeletePlaylists(chunkPlaylistIds)
            }
    }

    override suspend fun deleteSongFromAllPlaylists(songId: Long) {
        playlistDao.deleteSongsFromAllPlaylists(listOf(songId))
    }

    override suspend fun deleteSongsFromPlaylist(songs: List<SongEntity>) {
        songs
            .groupBy { it.playlistCreatorId }
            .forEach { group ->
                group.value
                    .map { it.id }
                    .chunked(MAX_ITEMS_PER_CHUNK)
                    .forEach {
                        playlistDao.deleteSongsFromPlaylist(group.key, it)
                    }
            }
    }

    override suspend fun deleteSongsFromAllPlaylists(songsIds: List<Long>) {
        if (songsIds.isEmpty()) return
        songsIds.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunkIds ->
            playlistDao.deleteSongsFromAllPlaylists(chunkIds)
        }
    }

    override suspend fun countSongsInAllPlaylists(songsIds: List<Long>): Int {
        if (songsIds.isEmpty()) return 0
        return songsIds.chunked(MAX_ITEMS_PER_CHUNK).sumOf { chunkIds ->
            playlistDao.countSongsInAllPlaylists(chunkIds)
        }
    }

    private fun PlaylistWithSongs.withoutGhostSongs(): PlaylistWithSongs {
        val visibleSongs = GhostMode.filterSongEntities(songs)
        return if (visibleSongs.size == songs.size) this else copy(songs = visibleSongs)
    }

    @Suppress("DEPRECATION")
    private fun makePlaylistCursor(
        selection: String? = null,
        selectionArguments: Array<String>? = null,
    ): Cursor? {
        try {
            val newSelection =
                if (selection.isNullOrEmpty()) {
                    "${MediaStore.Audio.Playlists.NAME} != ''"
                } else {
                    "${MediaStore.Audio.Playlists.NAME} != '' AND $selection"
                }
            return context.contentResolver.query(
                MediaStore.Audio.Playlists.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Audio.Playlists._ID, MediaStore.Audio.Playlists.NAME),
                newSelection,
                selectionArguments,
                "${MediaStore.Audio.Playlists.NAME} ASC",
            )
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun makePlaylistSongsCursor(playlistId: Long): Cursor? {
        try {
            return context.contentResolver.query(
                MediaStore.Audio.Playlists.Members
                    .getContentUri(MediaStore.VOLUME_EXTERNAL, playlistId),
                arrayOf(MediaStore.Audio.Playlists.Members.AUDIO_ID),
                RealSongRepository.BASE_SELECTION,
                null,
                MediaStore.Audio.Playlists.Members.DEFAULT_SORT_ORDER,
            )
        } catch (e: SecurityException) {
            Log.e("DevicePlaylists", "Failed to get songs from playlist with ID $playlistId", e)
        }
        return null
    }
}
