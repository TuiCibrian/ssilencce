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
import android.os.Build
import android.provider.MediaStore.Audio.AudioColumns
import android.provider.MediaStore.MediaColumns
import com.ssilencce.R
import com.ssilencce.core.model.ArtistNamePolicy
import com.ssilencce.core.model.ComposerNamePolicy
import com.ssilencce.core.model.TagSplitField
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.data.SearchFilter
import com.ssilencce.data.local.search.BasicSearchFilter
import com.ssilencce.data.mapper.toSongs
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.search.SearchQuery
import com.ssilencce.util.Preferences

interface SearchRepository {
    suspend fun searchAll(
        context: Context,
        query: SearchQuery,
        filter: SearchFilter?,
    ): List<Any>

    suspend fun searchGenreSongs(
        genreId: Long,
        query: String,
    ): List<Song>

    suspend fun searchByTag(
        tagType: Int,
        tagValue: String,
        mode: SearchQuery.FilterMode,
        query: String,
    ): List<Song>

    suspend fun searchPlaylistSongs(
        playlistId: Long,
        query: String,
    ): List<Song>

    suspend fun searchYearSongs(
        year: Int,
        query: String,
    ): List<Song>

    suspend fun searchFolderSongs(
        folderPath: String,
        query: String,
    ): List<Song>
}

class RealSearchRepository(
    private val albumRepository: RealAlbumRepository,
    private val songRepository: RealSongRepository,
    private val artistRepository: RealArtistRepository,
    private val playlistRepository: RealPlaylistRepository,
    private val genreRepository: GenreRepository,
    private val specialRepository: SpecialRepository,
) : SearchRepository {
    override suspend fun searchAll(
        context: Context,
        query: SearchQuery,
        filter: SearchFilter?,
    ): List<Any> {
        val results = ArrayList<Any>()
        if (!query.searched.isNullOrEmpty()) {
            if (filter != null) {
                if (query.filterMode != null) {
                    val filteredResults = filter.getResults(query.filterMode, query.searched)
                    if (filteredResults.isNotEmpty()) {
                        results.addAll(filteredResults)
                    }
                }
                // we do nothing if there is a filter but search mode is not valid
            } else {
                val isOnlyAlbumArtists = Preferences.onlyAlbumArtists
                when (query.filterMode) {
                    SearchQuery.FilterMode.Songs -> {
                        results.addAll(getSongs(query.searched))
                    }

                    SearchQuery.FilterMode.Albums -> {
                        results.addAll(getAlbums(query.searched))
                    }

                    SearchQuery.FilterMode.Artists -> {
                        results.addAll(getArtists(query.searched, isOnlyAlbumArtists))
                    }

                    SearchQuery.FilterMode.Genres -> {
                        results.addAll(getGenres(query.searched))
                    }

                    SearchQuery.FilterMode.Playlists -> {
                        results.addAll(getPlaylists(query.searched))
                    }

                    else -> {
                        results.addTitled(getSongs(query.searched), context.getString(R.string.songs_label))
                        results.addTitled(
                            getArtists(query.searched, isOnlyAlbumArtists),
                            if (isOnlyAlbumArtists) {
                                context.getString(R.string.album_artists_label)
                            } else {
                                context.getString(R.string.artists_label)
                            },
                        )
                        results.addTitled(getAlbums(query.searched), context.getString(R.string.albums_label))
                        results.addTitled(getGenres(query.searched), context.getString(R.string.genres_label))
                        results.addTitled(getPlaylists(query.searched), context.getString(R.string.playlists_label))
                    }
                }
            }
        }
        return results
    }

    override suspend fun searchGenreSongs(
        genreId: Long,
        query: String,
    ): List<Song> =
        augmentWithSortMatches(
            query = query,
            existing = genreRepository.songs(genreId, query),
            scope = { genreRepository.songs(genreId) },
        )

    /**
     * Entity-scoped search for a split artist, album artist or composer. The raw tag column is
     * only a SQL prefilter; the actual membership check runs on the split names so synthetic
     * split ids and combined tags ("A; B") match each of their parts.
     */
    override suspend fun searchByTag(
        tagType: Int,
        tagValue: String,
        mode: SearchQuery.FilterMode,
        query: String,
    ): List<Song> {
        val settings = Preferences.tagSplitSettings
        val useAlbumArtistFallback = Preferences.useAlbumArtistIfArtistMissing
        if (tagType == BasicSearchFilter.Argument.COMPOSER && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return emptyList()
        }
        val column =
            when (tagType) {
                BasicSearchFilter.Argument.ARTIST -> AudioColumns.ARTIST
                BasicSearchFilter.Argument.ALBUM_ARTIST -> AudioColumns.ALBUM_ARTIST
                BasicSearchFilter.Argument.COMPOSER -> MediaColumns.COMPOSER
                else -> return emptyList()
            }
        val includeAlbumArtistFallback = tagType == BasicSearchFilter.Argument.ARTIST && useAlbumArtistFallback
        val columns = if (includeAlbumArtistFallback) listOf(AudioColumns.ARTIST, AudioColumns.ALBUM_ARTIST) else listOf(column)
        val selection = columns.joinToString(" OR ") { "$it LIKE ?" }
        val pattern = "%$tagValue%"
        val candidates =
            songRepository.songs(
                songRepository.makeSongCursor(
                    selection = selection,
                    selectionValues = Array(columns.size) { pattern },
                ),
            )
        val artistKey = TagSplitPolicy.key(tagValue)
        val composerKey = ComposerNamePolicy.key(tagValue)
        val queryKey = query.trim()
        return candidates.filter { song ->
            val matchesTag =
                when (tagType) {
                    BasicSearchFilter.Argument.ARTIST -> {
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
                        names.any { TagSplitPolicy.key(it) == artistKey }
                    }

                    BasicSearchFilter.Argument.ALBUM_ARTIST -> {
                        val names =
                            if (settings.isEnabled(TagSplitField.AlbumArtist)) {
                                TagSplitResolver.albumArtistNames(song, settings)
                            } else {
                                listOfNotNull(song.albumArtistName)
                            }
                        names.any { TagSplitPolicy.key(it) == artistKey }
                    }

                    BasicSearchFilter.Argument.COMPOSER -> {
                        val names =
                            if (settings.isEnabled(TagSplitField.Composer)) {
                                TagSplitResolver.composerNames(song, settings)
                            } else {
                                listOfNotNull(ComposerNamePolicy.normalize(song.composerName))
                            }
                        names.any { ComposerNamePolicy.key(it) == composerKey }
                    }

                    else -> {
                        false
                    }
                }
            matchesTag && matchesSearchColumn(song, mode, queryKey)
        }
    }

    private fun matchesSearchColumn(
        song: Song,
        mode: SearchQuery.FilterMode,
        query: String,
    ): Boolean {
        if (query.isEmpty()) return true
        return when (mode) {
            SearchQuery.FilterMode.Songs -> song.title.contains(query, ignoreCase = true)
            SearchQuery.FilterMode.Albums -> song.albumName.contains(query, ignoreCase = true)
            else -> true
        }
    }

    override suspend fun searchPlaylistSongs(
        playlistId: Long,
        query: String,
    ): List<Song> =
        augmentWithSortMatches(
            query = query,
            existing = playlistRepository.searchPlaylistSongs(playlistId, query).toSongs(),
            scope = { playlistRepository.playlistSongs(playlistId).toSongs() },
        )

    override suspend fun searchYearSongs(
        year: Int,
        query: String,
    ): List<Song> =
        augmentWithSortMatches(
            query = query,
            existing = specialRepository.songsByYear(year, query),
            scope = { specialRepository.songsByYear(year, null) },
        )

    override suspend fun searchFolderSongs(
        folderPath: String,
        query: String,
    ): List<Song> =
        augmentWithSortMatches(
            query = query,
            existing = specialRepository.songsByFolder(folderPath, query),
            scope = { specialRepository.songsByFolder(folderPath, includeSubfolders = false) },
        )

    /**
     * Adds songs in [scope] whose sort-name tags match [query] but whose
     * regular search columns did not, using the shared extra-tags index.
     */
    private suspend fun augmentWithSortMatches(
        query: String,
        existing: List<Song>,
        scope: suspend () -> List<Song>,
    ): List<Song> {
        val sortSongs = songRepository.songsBySortMatch(query)
        if (sortSongs.isEmpty()) return existing
        val matchedIds = sortSongs.mapTo(HashSet()) { it.id }
        val existingIds = existing.mapTo(HashSet()) { it.id }
        if (matchedIds.all { it in existingIds }) return existing
        val additional =
            scope().filter { song ->
                song.id in matchedIds && song.id !in existingIds
            }
        return if (additional.isEmpty()) existing else existing + additional
    }

    private fun getSongs(query: String) = songRepository.songs(query)

    private fun getAlbums(query: String) = albumRepository.albums(query)

    private fun getArtists(
        query: String,
        isOnlyAlbumArtists: Boolean,
    ) = if (isOnlyAlbumArtists) {
        artistRepository.albumArtists(query)
    } else {
        artistRepository.artists(query)
    }

    private suspend fun getGenres(query: String) = genreRepository.genres(query)

    private suspend fun getPlaylists(query: String) = playlistRepository.searchPlaylists(query)

    private fun MutableList<Any>.addTitled(
        results: List<Any>,
        header: String,
    ) {
        if (results.isNotEmpty()) {
            this.add(header)
            this.addAll(results)
        }
    }
}
