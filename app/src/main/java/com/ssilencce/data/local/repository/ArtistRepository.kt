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

import android.os.Build
import android.provider.MediaStore
import android.provider.MediaStore.Audio.AudioColumns
import android.provider.MediaStore.MediaColumns
import androidx.annotation.RequiresApi
import com.ssilencce.core.model.ArtistNamePolicy
import com.ssilencce.core.model.ComposerNamePolicy
import com.ssilencce.core.model.TagSplitField
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.TagSplitSettings
import com.ssilencce.core.sort.AlbumSortMode
import com.ssilencce.core.sort.ArtistSortMode
import com.ssilencce.core.sort.SortField
import com.ssilencce.data.local.MediaQueryDispatcher
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.Song
import com.ssilencce.util.Preferences
import java.util.concurrent.ConcurrentHashMap

interface ArtistRepository {
    fun artists(): List<Artist>

    fun artists(query: String): List<Artist>

    fun artistsForSongs(songs: List<Song>): List<Artist>

    fun albumArtistsForSongs(songs: List<Song>): List<Artist>

    fun composersForSongs(songs: List<Song>): List<Artist>

    fun artist(artistId: Long): Artist

    fun albumArtists(): List<Artist>

    fun albumArtist(artistName: String): Artist

    fun albumArtists(query: String): List<Artist>

    fun composers(): List<Artist>

    fun composer(composerName: String): Artist

    fun similarAlbumArtists(artist: Artist): List<Artist>
}

class RealArtistRepository(
    private val songRepository: RealSongRepository,
    private val albumRepository: RealAlbumRepository,
) : ArtistRepository {
    private val fallbackArtistNames = ConcurrentHashMap<Long, String>()
    private val splitAlbumArtistNames = ConcurrentHashMap<Long, String>()

    private val filterSingles: Boolean
        get() = Preferences.ignoreSingles

    override fun artists(): List<Artist> {
        val songs =
            songRepository.songs(
                songRepository.makeSongCursor(null, null, DEFAULT_SORT_ORDER),
            )
        val minimumSongCount = Preferences.minimumSongCountForArtist
        val artists =
            splitIntoArtists(albumRepository.splitIntoAlbums(songs)).filter {
                it.songCount >= minimumSongCount
            }
        return sortArtists(artists)
    }

    override fun artist(artistId: Long): Artist {
        if (TagSplitPolicy.isSplitArtistId(artistId)) {
            return splitArtist(artistId)
        }
        splitAlbumArtistNames[artistId]?.let { albumArtistName ->
            return albumArtist(albumArtistName)
        }
        fallbackArtistNames[artistId]?.let { albumArtistName ->
            return albumArtist(albumArtistName)
        }
        if (Artist.isAlbumArtistFallbackId(artistId)) {
            resolveAlbumArtistName(artistId)?.let { albumArtistName ->
                return albumArtist(albumArtistName)
            }
        }
        if (artistId == Artist.VARIOUS_ARTISTS_ID) {
            // Get Various Artists
            val songs =
                songRepository.songs(
                    songRepository.makeSongCursor(null, null, DEFAULT_SORT_ORDER),
                )
            val albums =
                with(AlbumSortMode.ArtistAlbums) {
                    albumRepository
                        .splitIntoAlbums(songs)
                        .filter { Artist.VARIOUS_ARTISTS_DISPLAY_NAME.equals(it.albumArtistName, ignoreCase = true) }
                        .sorted()
                }
            return Artist(Artist.VARIOUS_ARTISTS_ID, albums, filterSingles)
        }

        val songs =
            songRepository.songs(
                songRepository.makeSongCursor(
                    AudioColumns.ARTIST_ID + "=?",
                    arrayOf(artistId.toString()),
                    DEFAULT_SORT_ORDER,
                ),
            )
        return Artist(
            id = artistId,
            albums =
                albumRepository.splitIntoAlbums(
                    songs = songs,
                    sortMode = AlbumSortMode.ArtistAlbums,
                ),
            filterSingles = filterSingles,
        )
    }

    override fun artistsForSongs(songs: List<Song>): List<Artist> {
        val minimumSongCount = Preferences.minimumSongCountForArtist
        val artists = splitIntoArtists(albumRepository.splitIntoAlbums(songs, sorted = false))
        return sortArtists(artists.filter { it.songCount >= minimumSongCount }, SortField.Artist)
    }

    override fun albumArtistsForSongs(songs: List<Song>): List<Artist> {
        val minimumSongCount = Preferences.minimumSongCountForArtist
        val albumArtists = splitIntoAlbumArtists(albumRepository.splitIntoAlbums(songs, sorted = false))
        return sortArtists(albumArtists.filter { it.songCount >= minimumSongCount }, SortField.AlbumArtist)
    }

    override fun composersForSongs(songs: List<Song>): List<Artist> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()
        val minimumSongCount = Preferences.minimumSongCountForArtist
        return sortArtists(
            splitIntoComposers(songs).filter { it.songCount >= minimumSongCount },
            SortField.Composer,
        )
    }

    override fun artists(query: String): List<Artist> {
        val useAlbumArtistFallback = Preferences.useAlbumArtistIfArtistMissing
        val selection =
            if (useAlbumArtistFallback) {
                "(${AudioColumns.ARTIST} LIKE ? OR ${AudioColumns.ALBUM_ARTIST} LIKE ?)"
            } else {
                "${AudioColumns.ARTIST} LIKE ?"
            }
        val selectionValues =
            if (useAlbumArtistFallback) {
                arrayOf("%$query%", "%$query%")
            } else {
                arrayOf("%$query%")
            }
        val mediaSongs =
            songRepository.songs(
                songRepository.makeSongCursor(selection, selectionValues, DEFAULT_SORT_ORDER),
            )
        val sortSongs = songRepository.songsBySortMatch(query)
        val sortMatchedIds = sortSongs.mapTo(HashSet()) { it.id }
        val songs = (mediaSongs + sortSongs).distinctBy { it.id }
        val artists = splitIntoArtists(albumRepository.splitIntoAlbums(songs))
        val filterByQuery =
            useAlbumArtistFallback || Preferences.tagSplitSettings.isEnabled(TagSplitField.Artist)
        val matchingArtists =
            if (filterByQuery) {
                artists.filter { artist ->
                    artist.name.contains(query, ignoreCase = true) ||
                        artist.songs.any { it.id in sortMatchedIds }
                }
            } else {
                artists
            }
        return sortArtists(matchingArtists)
    }

    override fun albumArtists(): List<Artist> {
        val songs =
            songRepository.songs(
                songRepository.makeSongCursor(null, null, "lower(${AudioColumns.ALBUM_ARTIST})"),
            )
        val minimumSongCount = Preferences.minimumSongCountForArtist
        val albumArtists =
            splitIntoAlbumArtists(albumRepository.splitIntoAlbums(songs)).filter {
                it.songCount >= minimumSongCount
            }
        return sortArtists(albumArtists, SortField.AlbumArtist)
    }

    override fun composers(): List<Artist> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()
        val songs =
            songRepository.songs(
                songRepository.makeSongCursor(
                    "${MediaColumns.COMPOSER} IS NOT NULL AND ${MediaColumns.COMPOSER} != ''",
                    null,
                    DEFAULT_SORT_ORDER,
                ),
            )
        val minimumSongCount = Preferences.minimumSongCountForArtist
        return sortArtists(
            splitIntoComposers(songs).filter { it.songCount >= minimumSongCount },
            SortField.Composer,
        )
    }

    override fun composer(composerName: String): Artist {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return Artist.empty
        val targetKey = ComposerNamePolicy.key(composerName) ?: return Artist.empty
        val settings = Preferences.tagSplitSettings
        val splitEnabled = settings.isEnabled(TagSplitField.Composer)
        val songs =
            songRepository
                .songs(
                    songRepository.makeSongCursor(
                        "${MediaColumns.COMPOSER} IS NOT NULL AND ${MediaColumns.COMPOSER} != ''",
                        null,
                        DEFAULT_SORT_ORDER,
                    ),
                ).filter { song ->
                    val candidates =
                        if (splitEnabled) {
                            TagSplitResolver.composerNames(song, settings)
                        } else {
                            listOfNotNull(song.composerName)
                        }
                    candidates.any { ComposerNamePolicy.key(it) == targetKey }
                }
        return composerFromSongs(
            songs,
            if (splitEnabled) ComposerNamePolicy.normalize(composerName) else null,
        ) ?: Artist.empty
    }

    override fun albumArtist(artistName: String): Artist {
        val settings = Preferences.tagSplitSettings
        if (settings.isEnabled(TagSplitField.AlbumArtist)) {
            return splitAlbumArtist(artistName, settings)
        }
        if (Artist.VARIOUS_ARTISTS_DISPLAY_NAME.equals(artistName, ignoreCase = true)) {
            // Get Various Artists
            val songs =
                songRepository.songs(
                    songRepository.makeSongCursor(null, null, DEFAULT_SORT_ORDER),
                )
            val albums =
                with(AlbumSortMode.ArtistAlbums) {
                    albumRepository
                        .splitIntoAlbums(songs)
                        .filter { Artist.VARIOUS_ARTISTS_DISPLAY_NAME.equals(it.albumArtistName, ignoreCase = true) }
                        .sorted()
                }
            return Artist(Artist.VARIOUS_ARTISTS_ID, albums, filterSingles, isAlbumArtist = true)
        }

        val targetKey = TagSplitPolicy.key(artistName) ?: return Artist.empty
        val songs =
            songRepository
                .songs(
                    songRepository.makeSongCursor(
                        "${AudioColumns.ALBUM_ARTIST} IS NOT NULL AND ${AudioColumns.ALBUM_ARTIST} != ''",
                        null,
                        DEFAULT_SORT_ORDER,
                    ),
                ).filter { song -> TagSplitPolicy.key(song.albumArtistName) == targetKey }
        val albums =
            albumRepository.splitIntoAlbums(
                songs = songs,
                sortMode = AlbumSortMode.ArtistAlbums,
            )
        if (albums.isEmpty()) return Artist.empty
        val id =
            Artist.albumArtistFallbackId(artistName).also { syntheticId ->
                splitAlbumArtistNames[syntheticId] = TagSplitPolicy.normalizeName(artistName) ?: artistName
            }
        return Artist(
            id = id,
            albums = albums,
            filterSingles = filterSingles,
            isAlbumArtist = true,
        )
    }

    override fun albumArtists(query: String): List<Artist> {
        val mediaSongs =
            songRepository.songs(
                songRepository.makeSongCursor(
                    "${AudioColumns.ALBUM_ARTIST} LIKE ?",
                    arrayOf("%$query%"),
                    DEFAULT_SORT_ORDER,
                ),
            )
        val sortSongs = songRepository.songsBySortMatch(query)
        val sortMatchedIds = sortSongs.mapTo(HashSet()) { it.id }
        val songs = (mediaSongs + sortSongs).distinctBy { it.id }
        val artists = splitIntoAlbumArtists(albumRepository.splitIntoAlbums(songs))
        return sortArtists(
            if (Preferences.tagSplitSettings.isEnabled(TagSplitField.AlbumArtist)) {
                artists.filter { artist ->
                    artist.name.contains(query, ignoreCase = true) ||
                        artist.songs.any { it.id in sortMatchedIds }
                }
            } else {
                artists
            },
            SortField.AlbumArtist,
        )
    }

    @RequiresApi(Build.VERSION_CODES.R)
    override fun similarAlbumArtists(artist: Artist): List<Artist> {
        val genreNames = artist.songs.mapNotNull { it.genreName }.distinct()
        if (genreNames.isEmpty()) {
            return arrayListOf()
        }
        val selectionBuilder = StringBuilder("${AudioColumns.GENRE} IN(?")
        for (i in 1 until genreNames.size) {
            selectionBuilder.append(",?")
        }
        selectionBuilder.append(")")
        val songs =
            songRepository
                .makeSongCursor(
                    MediaQueryDispatcher()
                        .setProjection(RealSongRepository.getBaseProjection())
                        .setSelection(selectionBuilder.toString())
                        .setSelectionArguments(genreNames.toTypedArray())
                        .addSelection("(${AudioColumns.ALBUM_ARTIST} NOT NULL AND ${AudioColumns.ALBUM_ARTIST} != ?)")
                        .addArguments(artist.name),
                ).let {
                    songRepository.songs(it)
                }
        val artistKey = TagSplitPolicy.key(artist.name)
        val similarArtists = splitIntoAlbumArtists(albumRepository.splitIntoAlbums(songs, sorted = false))
        val filtered =
            if (Preferences.tagSplitSettings.isEnabled(TagSplitField.AlbumArtist)) {
                similarArtists.filter { TagSplitPolicy.key(it.name) != artistKey }
            } else {
                similarArtists
            }
        return filtered.take(MAX_SIMILAR_ARTISTS)
    }

    private fun splitIntoComposers(songs: List<Song>): List<Artist> {
        val settings = Preferences.tagSplitSettings
        if (!settings.isEnabled(TagSplitField.Composer)) {
            return songs
                .filter { !it.composerName.isNullOrBlank() }
                .groupBy { ComposerNamePolicy.key(it.composerName) }
                .mapNotNull { (_, group) -> composerFromSongs(group) }
        }
        val groups = LinkedHashMap<String, MutableList<Song>>()
        val names = HashMap<String, String>()
        songs.forEach { song ->
            TagSplitResolver.composerNames(song, settings).forEach { name ->
                val key = ComposerNamePolicy.key(name) ?: return@forEach
                names.putIfAbsent(key, name)
                groups.getOrPut(key) { mutableListOf() }.add(song)
            }
        }
        return groups.mapNotNull { (key, group) -> composerFromSongs(group, names[key]) }
    }

    private fun composerFromSongs(
        songs: List<Song>,
        resolvedName: String? = null,
    ): Artist? {
        if (songs.isEmpty()) return null
        val name = resolvedName ?: songs.firstNotNullOfOrNull { ComposerNamePolicy.normalize(it.composerName) } ?: return null
        return Artist(
            id = ComposerNamePolicy.stableId(name),
            albums =
                with(AlbumSortMode.ArtistAlbums) {
                    albumRepository.splitIntoAlbums(songs).sorted()
                },
            filterSingles = filterSingles,
            composerName = name,
        )
    }

    private fun splitIntoArtists(albums: List<Album>): List<Artist> {
        val filterSingles = this.filterSingles
        val useAlbumArtistFallback = Preferences.useAlbumArtistIfArtistMissing
        val settings = Preferences.tagSplitSettings
        if (!settings.isEnabled(TagSplitField.Artist)) {
            if (!useAlbumArtistFallback) {
                fallbackArtistNames.clear()
            }
            return albums
                .groupBy { it.artistGroupId(useAlbumArtistFallback) }
                .map { (artistId, groupedAlbums) ->
                    val fallbackName =
                        if (useAlbumArtistFallback) {
                            groupedAlbums.firstNotNullOfOrNull { it.albumArtistFallbackName() }
                        } else {
                            null
                        }
                    if (fallbackName != null) {
                        fallbackArtistNames[artistId] = fallbackName
                    }
                    Artist(
                        id = artistId,
                        albums = with(AlbumSortMode.ArtistAlbums) { groupedAlbums.sorted() },
                        filterSingles = filterSingles,
                        isAlbumArtist = fallbackName != null,
                        nameOverride = fallbackName,
                    )
                }
        }

        fallbackArtistNames.clear()
        val groups = LinkedHashMap<String, SplitArtistGroup>()
        albums.forEach { album ->
            album.songs.forEach { song ->
                TagSplitResolver
                    .artistNames(song, settings, useAlbumArtistFallback)
                    .forEach { name ->
                        val key = TagSplitPolicy.key(name) ?: return@forEach
                        val displayName = TagSplitPolicy.normalizeName(name) ?: return@forEach
                        groups
                            .getOrPut(key) { SplitArtistGroup(displayName) }
                            .songs += song
                    }
            }
        }
        return groups.values.map { group ->
            val artistId = splitArtistId(group, useAlbumArtistFallback)
            TagSplitPolicy.rememberSplitArtist(artistId, group.name)
            Artist(
                id = artistId,
                albums =
                    with(AlbumSortMode.ArtistAlbums) {
                        albumRepository.splitIntoAlbums(group.songs).sorted()
                    },
                filterSingles = filterSingles,
                nameOverride = group.name,
            )
        }
    }

    /**
     * Keeps the MediaStore artist id for the common case of a single untouched value so covers,
     * shortcuts and third-party intents keep working. Values derived from a multi-value tag get a
     * stable synthetic id resolved by [splitArtist].
     */
    private fun splitArtistId(
        group: SplitArtistGroup,
        useAlbumArtistFallback: Boolean,
    ): Long {
        val singleId =
            group.songs
                .map { it.artistId }
                .distinct()
                .singleOrNull()
        if (singleId != null && singleId >= 0) {
            val groupKey = TagSplitPolicy.key(group.name)
            val isUntouchedValue =
                group.songs.all { song ->
                    val rawKey = TagSplitPolicy.key(song.artistName)
                    val resolvedKey =
                        TagSplitPolicy.key(
                            ArtistNamePolicy.resolve(
                                artistName = song.artistName,
                                albumArtistName = song.albumArtistName,
                                useAlbumArtistFallback = useAlbumArtistFallback,
                            ),
                        )
                    // Only a single stored artist value owns the MediaStore id. Names resolved from
                    // the album-artist fallback or split from multi-value tags share the raw
                    // MediaStore artist id and must use their own synthetic id instead.
                    rawKey == groupKey && resolvedKey == groupKey
                }
            if (isUntouchedValue) return singleId
        }
        return TagSplitPolicy.artistIdForName(group.name)
    }

    private fun splitArtist(artistId: Long): Artist {
        val settings = Preferences.tagSplitSettings
        val useAlbumArtistFallback = Preferences.useAlbumArtistIfArtistMissing
        val name =
            TagSplitPolicy.splitArtistName(artistId)
                ?: resolveSplitArtistName(artistId, settings, useAlbumArtistFallback)
                ?: return Artist.empty
        TagSplitPolicy.rememberSplitArtist(artistId, name)
        val nameKey = TagSplitPolicy.key(name) ?: return Artist.empty
        val songs =
            songRepository
                .songs(songRepository.makeSongCursor(null, null, DEFAULT_SORT_ORDER))
                .filter { song ->
                    val names =
                        if (settings.isEnabled(TagSplitField.Artist)) {
                            TagSplitResolver.artistNames(song, settings, useAlbumArtistFallback)
                        } else {
                            listOf(
                                ArtistNamePolicy.resolve(
                                    artistName = song.artistName,
                                    albumArtistName = song.albumArtistName,
                                    useAlbumArtistFallback = useAlbumArtistFallback,
                                ),
                            )
                        }
                    names.any { TagSplitPolicy.key(it) == nameKey }
                }
        return Artist(
            id = artistId,
            albums =
                with(AlbumSortMode.ArtistAlbums) {
                    albumRepository.splitIntoAlbums(songs).sorted()
                },
            filterSingles = filterSingles,
            nameOverride = name,
        )
    }

    private fun resolveSplitArtistName(
        artistId: Long,
        settings: TagSplitSettings,
        useAlbumArtistFallback: Boolean,
    ): String? =
        songRepository.songs().firstNotNullOfOrNull { song ->
            val names =
                if (settings.isEnabled(TagSplitField.Artist)) {
                    TagSplitResolver.artistNames(song, settings, useAlbumArtistFallback)
                } else {
                    listOf(
                        ArtistNamePolicy.resolve(
                            artistName = song.artistName,
                            albumArtistName = song.albumArtistName,
                            useAlbumArtistFallback = useAlbumArtistFallback,
                        ),
                    )
                }
            names.firstOrNull { TagSplitPolicy.artistIdForName(it) == artistId }
        }

    private fun resolveAlbumArtistName(artistId: Long): String? {
        val settings = Preferences.tagSplitSettings
        return songRepository.songs().firstNotNullOfOrNull { song ->
            val names =
                if (settings.isEnabled(TagSplitField.AlbumArtist)) {
                    TagSplitResolver.albumArtistNames(song, settings)
                } else {
                    listOfNotNull(TagSplitPolicy.normalizeName(song.albumArtistName))
                }
            names.firstOrNull { Artist.albumArtistFallbackId(it) == artistId }
        }
    }

    private fun splitAlbumArtist(
        artistName: String,
        settings: TagSplitSettings,
    ): Artist {
        val targetKey = TagSplitPolicy.key(artistName) ?: return Artist.empty
        val songs =
            songRepository
                .songs(
                    songRepository.makeSongCursor(
                        "${AudioColumns.ALBUM_ARTIST} IS NOT NULL AND ${AudioColumns.ALBUM_ARTIST} != ''",
                        null,
                        DEFAULT_SORT_ORDER,
                    ),
                ).filter { song ->
                    TagSplitResolver.albumArtistNames(song, settings).any {
                        TagSplitPolicy.key(it) == targetKey
                    }
                }
        val albums = albumRepository.splitIntoAlbums(songs, sortMode = AlbumSortMode.ArtistAlbums)
        if (albums.isEmpty()) return Artist.empty
        val displayName = TagSplitPolicy.normalizeName(artistName) ?: artistName
        val id =
            if (Artist.VARIOUS_ARTISTS_DISPLAY_NAME.equals(displayName, ignoreCase = true)) {
                Artist.VARIOUS_ARTISTS_ID
            } else {
                Artist.albumArtistFallbackId(displayName).also { syntheticId ->
                    splitAlbumArtistNames[syntheticId] = displayName
                }
            }
        return Artist(
            id = id,
            albums = albums,
            filterSingles = filterSingles,
            isAlbumArtist = true,
            nameOverride = displayName,
        )
    }

    private fun Album.artistGroupId(useAlbumArtistFallback: Boolean): Long {
        val fallbackName = if (useAlbumArtistFallback) albumArtistFallbackName() else null
        return if (fallbackName == null) artistId else Artist.albumArtistFallbackId(fallbackName.lowercase())
    }

    private fun Album.albumArtistFallbackName(): String? {
        val fallbackName = albumArtistName?.trim() ?: return null
        return fallbackName.takeIf {
            ArtistNamePolicy.isMissing(safeGetFirstSong().artistName) &&
                !ArtistNamePolicy.isMissing(it)
        }
    }

    fun splitIntoAlbumArtists(albums: List<Album>): List<Artist> {
        val filterSingles = this.filterSingles
        val settings = Preferences.tagSplitSettings
        if (!settings.isEnabled(TagSplitField.AlbumArtist)) {
            return albums
                .groupBy { TagSplitPolicy.key(it.albumArtistName) }
                .filterNot {
                    it.key.isNullOrEmpty()
                }.mapNotNull { entry ->
                    val currentAlbums = entry.value
                    val artistName = TagSplitPolicy.normalizeName(currentAlbums[0].albumArtistName) ?: return@mapNotNull null
                    val sortedAlbums = with(AlbumSortMode.ArtistAlbums) { currentAlbums.sorted() }
                    val id =
                        if (Artist.VARIOUS_ARTISTS_DISPLAY_NAME.equals(artistName, ignoreCase = true)) {
                            Artist.VARIOUS_ARTISTS_ID
                        } else {
                            Artist.albumArtistFallbackId(artistName).also { syntheticId ->
                                splitAlbumArtistNames[syntheticId] = artistName
                            }
                        }
                    Artist(id, sortedAlbums, filterSingles, isAlbumArtist = true)
                }
        }

        val groups = LinkedHashMap<String, SplitAlbumArtistGroup>()
        albums.forEach { album ->
            album.songs
                .flatMap { song -> TagSplitResolver.albumArtistNames(song, settings) }
                .distinctBy { TagSplitPolicy.key(it) }
                .forEach { name ->
                    val key = TagSplitPolicy.key(name) ?: return@forEach
                    groups
                        .getOrPut(key) {
                            SplitAlbumArtistGroup(TagSplitPolicy.normalizeName(name) ?: name)
                        }.albums
                        .add(album)
                }
        }
        return groups.map { (_, group) ->
            val sortedAlbums = with(AlbumSortMode.ArtistAlbums) { group.albums.sorted() }
            val id =
                if (Artist.VARIOUS_ARTISTS_DISPLAY_NAME.equals(group.name, ignoreCase = true)) {
                    Artist.VARIOUS_ARTISTS_ID
                } else {
                    // Album artist ids must not reuse Album.artistId: that is the track artist's
                    // MediaStore id and collides between different album-artist groups. A
                    // deterministic name-based synthetic id stays unique and stable across reloads.
                    Artist.albumArtistFallbackId(group.name).also { syntheticId ->
                        splitAlbumArtistNames[syntheticId] = group.name
                    }
                }
            Artist(
                id = id,
                albums = sortedAlbums,
                filterSingles = filterSingles,
                isAlbumArtist = true,
                nameOverride = group.name,
            )
        }
    }

    private fun sortArtists(
        artists: List<Artist>,
        field: SortField = SortField.Artist,
    ): List<Artist> = with(ArtistSortMode.AllArtists) { artists.sorted(field) }

    companion object {
        private const val MAX_SIMILAR_ARTISTS = 10
        const val DEFAULT_SORT_ORDER =
            MediaStore.Audio.Artists.ARTIST + ", " + MediaStore.Audio.Albums.ALBUM + ", " + MediaStore.Audio.Media.DEFAULT_SORT_ORDER
    }
}

private class SplitArtistGroup(
    val name: String,
) {
    val songs = mutableListOf<Song>()
}

private class SplitAlbumArtistGroup(
    val name: String,
) {
    val albums = mutableListOf<Album>()
}
