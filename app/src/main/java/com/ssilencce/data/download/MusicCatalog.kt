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

package com.ssilencce.data.download

import com.ssilencce.core.model.download.DownloadCollection
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.SpotifyAlbumSummary
import com.ssilencce.core.model.download.SpotifyPlaylistSummary
import com.ssilencce.core.model.download.SpotifySearchPage

/**
 * Catalog access for download metadata: public Deezer search/resolve plus
 * song.link (Odesli) cross-links. No key or account is required anywhere.
 *
 * Search is offset-paged with the page size chosen by the implementation.
 * [resolve] accepts Spotify and Deezer track/album/playlist links (including
 * share-intent URLs): Spotify links are mapped through song.link (or ISRC/UPC
 * search) to Deezer, and Spotify playlists through the public embed page.
 * Cross-links populate the `spotifyUrl` (used for WOAS) and `youtubeMusicUrl`
 * (the preferred audio match) fields of `DownloadTrackMetadata` when available.
 */
interface MusicCatalog {
    suspend fun searchTracks(
        query: String,
        offset: Int,
    ): SpotifySearchPage<DownloadTrackMetadata>

    suspend fun searchAlbums(
        query: String,
        offset: Int,
    ): SpotifySearchPage<SpotifyAlbumSummary>

    suspend fun searchPlaylists(
        query: String,
        offset: Int,
    ): SpotifySearchPage<SpotifyPlaylistSummary>

    suspend fun resolve(url: String): DownloadCollection

    suspend fun album(id: String): DownloadCollection

    suspend fun playlist(id: String): DownloadCollection
}
