/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.data.download

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Wire models for the public Deezer API (api.deezer.com), used only by
 * [DeezerMusicCatalog]. One track model covers every track shape: search
 * results (isrc, nested album/artist), album/playlist list tracks (isrc
 * present; album lists also carry track_position/disk_number) and the track
 * detail endpoint (contributors, positions, release_date). Fields a given
 * endpoint omits stay null and are filled from the album detail where the
 * brief requires full metadata.
 */
@Serializable
internal data class DeezerTrackDto(
    val id: Long,
    val title: String,
    val link: String? = null,
    val isrc: String? = null,
    val duration: Int = 0,
    @SerialName("track_position") val trackPosition: Int? = null,
    @SerialName("disk_number") val diskNumber: Int? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val contributors: List<DeezerContributorDto>? = null,
    val artist: DeezerArtistDto? = null,
    val album: DeezerAlbumRefDto? = null,
)

@Serializable
internal data class DeezerContributorDto(
    val name: String,
    val role: String? = null,
)

@Serializable
internal data class DeezerArtistDto(
    val id: Long = 0,
    val name: String,
)

@Serializable
internal data class DeezerAlbumRefDto(
    val id: Long = 0,
    val title: String,
    @SerialName("cover_xl") val coverXl: String? = null,
    val upc: String? = null,
)

@Serializable
internal data class DeezerAlbumDetailDto(
    val id: Long,
    val title: String,
    val link: String? = null,
    val upc: String? = null,
    val label: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("nb_tracks") val nbTracks: Int? = null,
    @SerialName("cover_xl") val coverXl: String? = null,
    val artist: DeezerArtistDto? = null,
    /**
     * Album genres as returned by `/album/{id}` (`{"data":[{"name":…}]}`).
     * Kept as raw JSON and parsed tolerantly in `DeezerMusicCatalog` so a
     * shape change degrades to "no genres" instead of failing album loads.
     */
    val genres: JsonElement? = null,
)

@Serializable
internal data class DeezerAlbumSummaryDto(
    val id: Long,
    val title: String,
    @SerialName("cover_xl") val coverXl: String? = null,
    @SerialName("nb_tracks") val nbTracks: Int? = null,
    val artist: DeezerArtistDto? = null,
)

@Serializable
internal data class DeezerPlaylistSummaryDto(
    val id: Long,
    val title: String,
    @SerialName("picture_xl") val pictureXl: String? = null,
    @SerialName("nb_tracks") val nbTracks: Int? = null,
    val user: DeezerPlaylistUserDto? = null,
)

@Serializable
internal data class DeezerPlaylistUserDto(
    val name: String? = null,
)

@Serializable
internal data class DeezerPlaylistDetailDto(
    val id: Long,
    val title: String,
    val link: String? = null,
    @SerialName("nb_tracks") val nbTracks: Int? = null,
    @SerialName("picture_xl") val pictureXl: String? = null,
    val creator: DeezerPlaylistUserDto? = null,
)

/** Paged list envelope shared by search and `/album/{id}/tracks` style endpoints. */
@Serializable
internal data class DeezerPageDto<T>(
    val data: List<T> = emptyList(),
    val total: Int = 0,
)
