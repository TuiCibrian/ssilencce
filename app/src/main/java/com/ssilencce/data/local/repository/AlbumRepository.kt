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

import android.provider.MediaStore
import android.provider.MediaStore.Audio.AudioColumns
import com.ssilencce.core.sort.AlbumSortMode
import com.ssilencce.core.sort.SongSortMode
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.Song
import com.ssilencce.util.Preferences

interface AlbumRepository {
    fun album(albumId: Long): Album

    fun albums(): List<Album>

    fun albums(query: String): List<Album>

    fun similarAlbums(album: Album): List<Album>

    fun splitIntoAlbums(
        songs: List<Song>,
        sorted: Boolean = true,
        sortMode: AlbumSortMode = AlbumSortMode.AllAlbums,
    ): List<Album>
}

class RealAlbumRepository(
    private val songRepository: RealSongRepository,
) : AlbumRepository {
    override fun album(albumId: Long): Album {
        val strategy = AlbumGroupingStrategy.current()
        if (AlbumGroupingPolicy.isIdentityAlbumId(albumId)) {
            return if (strategy.mergeByName) {
                mergedAlbum(albumId, strategy)
            } else {
                Album(albumId, Artist.UNKNOWN, null, 0, 0, emptyList())
            }
        }
        val songs =
            songRepository.songs(
                songRepository.makeSongCursor(
                    AudioColumns.ALBUM_ID + "=?",
                    arrayOf(albumId.toString()),
                    DEFAULT_SORT_ORDER,
                ),
            )
        val identity = songs.firstOrNull()?.let { AlbumGroupingPolicy.identityKey(it, strategy) }
        if (identity == null) {
            return albumFromSongs(AlbumGroupKey.MediaStoreAlbum(albumId), songs)
        }
        return albumFromSongs(
            AlbumGroupKey.MergedAlbum(identity),
            songsForIdentity(identity, songs, strategy),
        )
    }

    override fun albums(query: String): List<Album> {
        val mediaSongs =
            songRepository.songs(
                songRepository.makeSongCursor(
                    selection = "${AudioColumns.ALBUM} LIKE ? OR ${AudioColumns.ALBUM_ARTIST} LIKE ?",
                    selectionValues = arrayOf("%$query%", "%$query"),
                    sortOrder = DEFAULT_SORT_ORDER,
                ),
            )
        val songs =
            (mediaSongs + songRepository.songsBySortMatch(query))
                .distinctBy { it.id }
        return splitIntoAlbums(
            with(SongSortMode.AlbumSongs) {
                songs.sorted()
            },
        )
    }

    override fun albums(): List<Album> {
        val songs =
            songRepository.songs(
                songRepository.makeSongCursor(null, null, DEFAULT_SORT_ORDER),
            )
        val minSongCount = Preferences.minimumSongCountForAlbum
        return splitIntoAlbums(songs).filter {
            it.songCount >= minSongCount
        }
    }

    override fun similarAlbums(album: Album): List<Album> {
        val songCursor =
            if (!album.albumArtistName.isNullOrEmpty()) {
                songRepository.makeSongCursor(
                    "${AudioColumns.ALBUM_ARTIST} = ? AND ${AudioColumns.ALBUM_ID} != ?",
                    arrayOf(album.albumArtistName, album.id.toString()),
                    DEFAULT_SORT_ORDER,
                )
            } else {
                songRepository.makeSongCursor(
                    "${AudioColumns.ARTIST_ID} = ? AND ${AudioColumns.ALBUM_ID} != ?",
                    arrayOf(album.artistId.toString(), album.id.toString()),
                    DEFAULT_SORT_ORDER,
                )
            }
        val minSongCount = Preferences.minimumSongCountForAlbum
        val strategy = AlbumGroupingStrategy.current()
        val albumIdentity = AlbumGroupingPolicy.identityKey(album.safeGetFirstSong(), strategy)
        val songs = songRepository.songs(songCursor)
        return splitIntoAlbums(songs, sortMode = AlbumSortMode.SimilarAlbums).filter {
            it.songCount >= minSongCount &&
                (albumIdentity == null || AlbumGroupingPolicy.identityKey(it.safeGetFirstSong(), strategy) != albumIdentity)
        }
    }

    override fun splitIntoAlbums(
        songs: List<Song>,
        sorted: Boolean,
        sortMode: AlbumSortMode,
    ): List<Album> {
        val strategy = AlbumGroupingStrategy.current()
        val grouped =
            songs
                .groupBy { AlbumGroupingPolicy.groupKey(it, strategy) }
                .map { (groupKey, groupedSongs) -> albumFromSongs(groupKey, groupedSongs) }
        if (!sorted) return grouped
        return with(sortMode) { grouped.sorted() }
    }

    /**
     * A merged album may span several MediaStore albums or split a single one, so it cannot be
     * resolved by an album-id cursor alone. Prefer the identity cached while grouping; otherwise
     * rebuild the groups once and pick the matching synthetic id.
     */
    private fun mergedAlbum(
        albumId: Long,
        strategy: AlbumGroupingStrategy,
    ): Album {
        val cachedIdentity = AlbumGroupingPolicy.cachedIdentity(albumId)
        if (cachedIdentity != null) {
            val songs = songsForIdentity(cachedIdentity, emptyList(), strategy)
            if (songs.isNotEmpty()) {
                return albumFromSongs(AlbumGroupKey.MergedAlbum(cachedIdentity), songs)
            }
        }
        val allSongs = songRepository.songs(songRepository.makeSongCursor(null, null, DEFAULT_SORT_ORDER))
        allSongs
            .groupBy { AlbumGroupingPolicy.groupKey(it, strategy) }
            .forEach { (groupKey, songs) ->
                if (groupKey is AlbumGroupKey.MergedAlbum &&
                    AlbumGroupingPolicy.identityAlbumId(groupKey.identity) == albumId
                ) {
                    return albumFromSongs(groupKey, songs)
                }
            }
        return Album(albumId, Artist.UNKNOWN, null, 0, 0, emptyList())
    }

    private fun songsForIdentity(
        identity: AlbumIdentity,
        seed: List<Song>,
        strategy: AlbumGroupingStrategy,
    ): List<Song> {
        val candidates =
            songRepository.songs(
                songRepository.makeSongCursor(
                    selection = "${AudioColumns.ALBUM} = ? COLLATE NOCASE",
                    selectionValues = arrayOf(identity.albumName),
                    sortOrder = DEFAULT_SORT_ORDER,
                ),
            )
        val matched = candidates.filter { AlbumGroupingPolicy.identityKey(it, strategy) == identity }
        if (matched.isNotEmpty()) {
            return matched
        }
        // SQLite NOCASE cannot reproduce whitespace/Unicode normalisation; rescan once in that case.
        val allSongs = songRepository.songs(songRepository.makeSongCursor(null, null, DEFAULT_SORT_ORDER))
        return allSongs.filter { AlbumGroupingPolicy.identityKey(it, strategy) == identity }.ifEmpty { seed }
    }

    private fun albumFromSongs(
        groupKey: AlbumGroupKey,
        songs: List<Song>,
    ): Album {
        val albumId =
            when (groupKey) {
                is AlbumGroupKey.MediaStoreAlbum -> groupKey.albumId
                is AlbumGroupKey.MergedAlbum -> AlbumGroupingPolicy.identityAlbumId(groupKey.identity)
            }
        if (songs.isEmpty()) {
            return Album(albumId, Artist.UNKNOWN, null, 0, 0, emptyList())
        }
        val orderedSongs = with(SongSortMode.AlbumSongs) { songs.sorted() }
        var artistName: String? = null
        var albumArtistName: String? = null
        var minYear = Int.MAX_VALUE
        var minDiscNumber = Int.MAX_VALUE
        var minTrackNumber = Int.MAX_VALUE
        var firstSongIndex = 0

        orderedSongs.forEachIndexed { index, song ->
            if (artistName == null) {
                artistName = song.artistName
            }

            if (albumArtistName == null && song.albumArtistName != null) {
                albumArtistName = song.albumArtistName
            }

            if (song.year in 1..<minYear) {
                minYear = song.year
            }

            // The opening song follows disc-then-track order, so multi-disc albums keep the
            // cover/label of the first track of the first disc.
            val discNumber = song.discNumber.coerceAtLeast(0)
            val opensAlbum =
                discNumber < minDiscNumber ||
                    (discNumber == minDiscNumber && song.trackNumber in 0..<minTrackNumber)
            if (song.trackNumber > -1 && opensAlbum) {
                minDiscNumber = discNumber
                minTrackNumber = song.trackNumber
                firstSongIndex = index
            }
        }

        return Album(
            id = albumId,
            artistName = artistName ?: Artist.UNKNOWN,
            albumArtistName = albumArtistName,
            year = if (minYear == Int.MAX_VALUE) 0 else minYear,
            firstSongIndex = firstSongIndex.coerceAtLeast(0),
            songs = orderedSongs,
        )
    }

    companion object {
        const val DEFAULT_SORT_ORDER = "${MediaStore.Audio.Albums.ALBUM}, ${MediaStore.Audio.Media.DEFAULT_SORT_ORDER}"
    }
}
