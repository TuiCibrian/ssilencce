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
import java.util.Locale

/**
 * Metadata for one downloadable track, sourced from the Deezer catalog
 * (directly, or via a Spotify link mapped through song.link) or suggested
 * from a YouTube URL when no catalog entry exists.
 *
 * Optional fields are null when the source did not provide them: [spotifyId]
 * and [spotifyUrl] are null for Deezer/YouTube-sourced tracks, [deezerId] and
 * [deezerUrl] are null when no Deezer entry was resolved, and
 * [youtubeMusicUrl] comes from song.link cross-links (null when unavailable).
 */
@Serializable
data class DownloadTrackMetadata(
    val spotifyId: String? = null,
    val deezerId: String? = null,
    val title: String,
    val artists: List<String> = emptyList(),
    val albumArtist: String? = null,
    /**
     * Composer(s) for the ID3v2.3 `TCOM` frame (run 12 fw3), from catalog
     * contributor roles or the editable review/form field. Joined with the
     * configured multi-value separator when tagged.
     */
    val composer: String? = null,
    val album: String? = null,
    val trackNumber: Int? = null,
    val trackTotal: Int? = null,
    val discNumber: Int? = null,
    val discTotal: Int? = null,
    val year: Int? = null,
    /**
     * User-editable genre (run-12 fw), written as the real-genre `TCON` frame.
     * When null/blank the catalog [genres] below are joined instead.
     */
    val genre: String? = null,
    /**
     * Catalog album genres (Deezer album detail, run-12 fw2). The tag writer
     * joins them with the configured multi-value separator when the user did
     * not edit [genre]; [genre] still carries a "; "-joined preset so the
     * review step shows the catalog values.
     */
    val genres: List<String> = emptyList(),
    val coverUrl: String? = null,
    /**
     * App-internal picked-cover JPEG (run-12 wiring): a bounded copy under the
     * app files directory made from a gallery pick, readable after restart.
     * Takes precedence over [coverUrl] for tagging; null for catalog covers.
     */
    val localCoverPath: String? = null,
    val label: String? = null,
    val spotifyUrl: String? = null,
    val deezerUrl: String? = null,
    val youtubeMusicUrl: String? = null,
    val isrc: String? = null,
    val durationMs: Long = 0L,
    /**
     * User-chosen output root as an absolute path (run-12 fw); null means the
     * configured library root. Persisted here (serialized metadata JSON, no
     * Room schema change) so a restart/resume keeps the exact destination the
     * review step previewed.
     */
    val outputRootPath: String? = null,
    /**
     * Whether the album folder segment is created (run-12 fw2): false saves
     * `<title>.mp3` (or `<artist>/<title>.mp3`) directly under the artist
     * folder/root. Legacy rows only carry this flag (the old single
     * "Create album folder" switch): see [effectiveCreateArtistFolder].
     */
    val createAlbumFolder: Boolean = true,
    /**
     * Whether the artist folder segment is created. Null only on legacy rows
     * persisted before the two-checkbox split, where it mirrors the old
     * [createAlbumFolder] (on -> artist+album, off -> neither); new jobs
     * always write an explicit value.
     */
    val createArtistFolder: Boolean? = null,
    /**
     * Absolute path of the library song this catalog track duplicates (run-12
     * fw2, 4A/5A), set only when the user kept the default "skip owned songs"
     * in review. The pipeline persists the job Skipped against this existing
     * file so a created playlist uses the library song in collection order;
     * null means a real download.
     */
    val ownedLibraryPath: String? = null,
    /**
     * Editable fields ([DownloadEditedField]) the user changed in the review
     * step, including fields cleared to null/blank. Catalog enrichment must
     * keep this track's value for these instead of overwriting with enriched
     * catalog values.
     */
    val editedFields: List<String> = emptyList(),
) {
    /** Legacy rows (null [createArtistFolder]) mirror the old single album-folder switch. */
    val effectiveCreateArtistFolder: Boolean
        get() = createArtistFolder ?: createAlbumFolder
}

/**
 * Stable presence/job-matching key of a track: ids first, then the
 * title+artist pair. Shared by the download pipeline (presence map keys)
 * and the Downloads UI so both sides key identically (PERF-1).
 */
fun DownloadTrackMetadata.downloadsPresenceKey(): String {
    deezerId?.takeIf { it.isNotBlank() }?.let { return "deezer:$it" }
    spotifyId?.takeIf { it.isNotBlank() }?.let { return "spotify:$it" }
    isrc?.takeIf { it.isNotBlank() }?.let { return "isrc:$it" }
    val artist = artists.firstOrNull().orEmpty()
    return "title:${title.lowercase(Locale.ROOT)}|${artist.lowercase(Locale.ROOT)}"
}

/** Names of the [DownloadTrackMetadata] fields editable in the review step (stored in `editedFields`). */
object DownloadEditedField {
    const val TITLE = "title"
    const val ARTISTS = "artists"
    const val ALBUM_ARTIST = "albumArtist"
    const val COMPOSER = "composer"
    const val ALBUM = "album"
    const val YEAR = "year"
    const val TRACK_NUMBER = "trackNumber"
    const val GENRE = "genre"
    const val COVER = "cover"
}

/**
 * Merges a fully-resolved catalog [enriched] track into this (possibly sparse,
 * possibly user-edited) track. Enriched values complete the fields this track
 * lacks, but any field listed in [editedFields] keeps this track's value —
 * user edits from the review step win over later catalog enrichment, even
 * when the user cleared a field. The user destination ([outputRootPath],
 * [createAlbumFolder]/[createArtistFolder]) and identity fallbacks always survive.
 */
fun DownloadTrackMetadata.withCatalogEnrichment(enriched: DownloadTrackMetadata): DownloadTrackMetadata {
    fun edited(field: String): Boolean = field in editedFields

    return enriched.copy(
        title = if (edited(DownloadEditedField.TITLE)) title else enriched.title.ifBlank { title },
        artists = if (edited(DownloadEditedField.ARTISTS)) artists else enriched.artists.ifEmpty { artists },
        albumArtist = if (edited(DownloadEditedField.ALBUM_ARTIST)) albumArtist else enriched.albumArtist ?: albumArtist,
        composer = if (edited(DownloadEditedField.COMPOSER)) composer else enriched.composer ?: composer,
        album = if (edited(DownloadEditedField.ALBUM)) album else enriched.album ?: album,
        year = if (edited(DownloadEditedField.YEAR)) year else enriched.year ?: year,
        trackNumber = if (edited(DownloadEditedField.TRACK_NUMBER)) trackNumber else enriched.trackNumber ?: trackNumber,
        genre = if (edited(DownloadEditedField.GENRE)) genre else enriched.genre ?: genre,
        genres = if (edited(DownloadEditedField.GENRE)) genres else enriched.genres.ifEmpty { genres },
        coverUrl =
            if (edited(DownloadEditedField.COVER)) {
                coverUrl
            } else {
                enriched.coverUrl ?: coverUrl
            },
        localCoverPath =
            if (edited(DownloadEditedField.COVER)) {
                localCoverPath
            } else {
                localCoverPath ?: enriched.localCoverPath
            },
        trackTotal = enriched.trackTotal ?: trackTotal,
        discNumber = enriched.discNumber ?: discNumber,
        discTotal = enriched.discTotal ?: discTotal,
        label = enriched.label ?: label,
        isrc = enriched.isrc ?: isrc,
        durationMs = enriched.durationMs.takeIf { it > 0L } ?: durationMs,
        spotifyId = enriched.spotifyId ?: spotifyId,
        deezerId = enriched.deezerId ?: deezerId,
        spotifyUrl = enriched.spotifyUrl ?: spotifyUrl,
        deezerUrl = enriched.deezerUrl ?: deezerUrl,
        youtubeMusicUrl = enriched.youtubeMusicUrl ?: youtubeMusicUrl,
        outputRootPath = outputRootPath,
        createAlbumFolder = createAlbumFolder,
        createArtistFolder = createArtistFolder,
        ownedLibraryPath = ownedLibraryPath ?: enriched.ownedLibraryPath,
        editedFields = editedFields,
    )
}
