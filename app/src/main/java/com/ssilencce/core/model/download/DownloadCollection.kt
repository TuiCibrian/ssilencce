/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

package com.ssilencce.core.model.download

import kotlinx.serialization.Serializable

/** Kind of Spotify entity a [DownloadCollection] was resolved from. */
enum class DownloadCollectionKind {
    Track,
    Album,
    Playlist,
}

/**
 * A resolved Spotify track, album or playlist ready to enqueue, with its tracks in
 * Spotify order. For [DownloadCollectionKind.Track], [tracks] holds the single track.
 */
@Serializable
data class DownloadCollection(
    val kind: DownloadCollectionKind,
    val id: String,
    val name: String,
    val subtitle: String? = null,
    val coverUrl: String? = null,
    val spotifyUrl: String? = null,
    val tracks: List<DownloadTrackMetadata> = emptyList(),
)

/** One Spotify search page; pagination is offset-based. */
@Serializable
data class SpotifySearchPage<T>(
    val items: List<T>,
    val offset: Int,
    val total: Int,
) {
    val hasMore: Boolean
        get() = offset + items.size < total
}

/** Lightweight album row returned by Spotify album search. */
@Serializable
data class SpotifyAlbumSummary(
    val id: String,
    val name: String,
    val artists: List<String> = emptyList(),
    val coverUrl: String? = null,
    val spotifyUrl: String? = null,
    val totalTracks: Int? = null,
    val releaseYear: Int? = null,
)

/** Lightweight playlist row returned by Spotify playlist search. */
@Serializable
data class SpotifyPlaylistSummary(
    val id: String,
    val name: String,
    val owner: String? = null,
    val coverUrl: String? = null,
    val spotifyUrl: String? = null,
    val trackCount: Int? = null,
)
