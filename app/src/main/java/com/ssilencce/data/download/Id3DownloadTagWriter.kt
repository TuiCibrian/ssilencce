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

import android.util.Log
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.TagSplitSettings
import com.ssilencce.core.model.download.DownloadEditedField
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.LyricsStatus
import com.ssilencce.util.Constants.USER_AGENT
import com.ssilencce.util.Preferences
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.http.isSuccess
import io.ktor.http.userAgent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * [DownloadTagWriter] writing the spotDL-style ID3v2.3 frames of guide §3
 * through [Id3v23TagCodec]. `WOAS` is omitted when
 * [DownloadTrackMetadata.spotifyUrl] is null (Deezer/YouTube-sourced
 * tracks) and `COMM` carries the chosen YouTube Music URL ([ytUrl] wins,
 * then [DownloadTrackMetadata.youtubeMusicUrl]).
 *
 * Multi-value conventions (run 12 fw3, user library): `TPE1` (artists),
 * `TPE2` (album artist), `TCOM` (composer) and `TCON` (genre) are joined
 * with the configured multi-value separator (default `"; "`). `TCON` carries
 * real English genre names from the catalog (or the user-edited genre);
 * the lyrics status lives only in `TXXX:LYRICS_STATUS` (only
 * [LyricsStatus.ToFix], [LyricsStatus.Unsynced] and [LyricsStatus.None]
 * write that frame; a legacy marker typed as the genre never lands in
 * `TCON`).
 */
class Id3DownloadTagWriter(
    private val client: HttpClient,
) : DownloadTagWriter {
    override suspend fun write(
        mp3: File,
        metadata: DownloadTrackMetadata,
        ytUrl: String?,
        coverJpeg: ByteArray?,
        lyricsStatus: LyricsStatus?,
    ) {
        withContext(Dispatchers.IO) {
            require(mp3.exists()) { "MP3 file does not exist: ${mp3.path}" }
            val cover = coverJpeg?.takeIf { it.isJpeg() } ?: metadata.coverUrl?.let { fetchCoverJpeg(it) }
            val frames = mutableListOf<Id3v23TagCodec.Frame>()

            fun textFrame(
                id: String,
                value: String?,
            ) {
                val trimmed = value?.trim().orEmpty()
                if (trimmed.isNotEmpty()) {
                    frames += Id3v23TagCodec.Frame(id, Id3v23TagCodec.textBody(trimmed))
                }
            }

            val settings = Preferences.tagSplitSettings
            textFrame("TIT2", metadata.title)
            textFrame("TPE1", joinMultiValues(metadata.artists, settings))
            textFrame("TPE2", joinMultiValues(listOfNotNull(metadata.albumArtist), settings))
            textFrame("TCOM", joinMultiValues(listOfNotNull(metadata.composer), settings))
            textFrame("TALB", metadata.album)
            textFrame("TRCK", numberTotal(metadata.trackNumber, metadata.trackTotal))
            textFrame("TPOS", numberTotal(metadata.discNumber, metadata.discTotal))
            textFrame("TDRC", metadata.year?.takeIf { it > 0 }?.toString())
            if (cover != null) {
                frames += Id3v23TagCodec.Frame("APIC", Id3v23TagCodec.apicBody(cover))
            }
            textFrame("WOAS", metadata.spotifyUrl)
            val youtubeUrl = ytUrl?.trim().orEmpty().ifEmpty { metadata.youtubeMusicUrl?.trim().orEmpty() }
            if (youtubeUrl.isNotEmpty()) {
                frames += Id3v23TagCodec.Frame("COMM", Id3v23TagCodec.commBody(youtubeUrl))
            }
            textFrame("TENC", metadata.label)
            frames += Id3v23TagCodec.Frame("TSSE", Id3v23TagCodec.textBody(ENCODER_TAG))
            // TCON is the real genre only; the lyrics status goes to
            // TXXX:LYRICS_STATUS (absent = OK).
            expectedGenre(metadata, settings).takeIf { it.isNotEmpty() }?.let { genreValue ->
                frames += Id3v23TagCodec.Frame("TCON", Id3v23TagCodec.textBody(genreValue))
            }
            lyricsStatus?.takeIf { it.writesTagFrame }?.let { status ->
                frames +=
                    Id3v23TagCodec.Frame(
                        "TXXX",
                        Id3v23TagCodec.txxxBody(LyricsStatus.LYRICS_STATUS_DESCRIPTION, status.tagValue),
                    )
            }
            Id3v23TagCodec.replaceTag(mp3, frames)
        }
    }

    override suspend fun verify(
        mp3: File,
        metadata: DownloadTrackMetadata,
        lyricsStatus: LyricsStatus?,
    ): Boolean =
        withContext(Dispatchers.IO) {
            try {
                if (!mp3.exists()) {
                    return@withContext false
                }
                val parsed = Id3v23TagCodec.readTag(mp3) ?: return@withContext false
                if (parsed.majorVersion != 3) {
                    return@withContext false
                }
                val settings = Preferences.tagSplitSettings
                val expectedGenreValue = expectedGenre(metadata, settings)
                val expected =
                    linkedMapOf<String, String>().apply {
                        if (metadata.title.isNotBlank()) put("TIT2", metadata.title.trim())
                        joinMultiValues(metadata.artists, settings)
                            .takeIf { it.isNotBlank() }
                            ?.let { put("TPE1", it) }
                        joinMultiValues(listOfNotNull(metadata.albumArtist), settings)
                            .takeIf { it.isNotBlank() }
                            ?.let { put("TPE2", it) }
                        joinMultiValues(listOfNotNull(metadata.composer), settings)
                            .takeIf { it.isNotBlank() }
                            ?.let { put("TCOM", it) }
                        metadata.album
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { put("TALB", it) }
                        numberTotal(metadata.trackNumber, metadata.trackTotal)?.let { put("TRCK", it) }
                        numberTotal(metadata.discNumber, metadata.discTotal)?.let { put("TPOS", it) }
                        metadata.year?.takeIf { it > 0 }?.let { put("TDRC", it.toString()) }
                        metadata.spotifyUrl
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { put("WOAS", it) }
                        metadata.label
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { put("TENC", it) }
                        put("TSSE", ENCODER_TAG)
                        expectedGenreValue.takeIf { it.isNotEmpty() }?.let { put("TCON", it) }
                    }
                val actual =
                    parsed.frames
                        .filter { (it.id.startsWith("T") && it.id != "TXXX") || it.id == "WOAS" }
                        .associate { it.id to Id3v23TagCodec.decodeTextBody(it.body) }
                if (expected.any { (id, value) -> actual[id] != value }) {
                    return@withContext false
                }
                // Run-12 fw2 read-back: TCON must be the real genre only (never
                // a legacy lyrics marker), and TXXX:LYRICS_STATUS must match
                // the expected status exactly (absent for healthy/Error/null
                // when a status is given; a recognised marker otherwise).
                val actualGenre = actual["TCON"].orEmpty()
                if (LyricsStatus.isLyricsStatusMarker(actualGenre)) {
                    return@withContext false
                }
                if (expectedGenreValue.isEmpty() && actualGenre.isNotEmpty()) {
                    return@withContext false
                }
                val statusValues =
                    parsed.frames
                        .filter { it.id == "TXXX" }
                        .mapNotNull { Id3v23TagCodec.parseTxxx(it.body) }
                        .filter { it.description.equals(LyricsStatus.LYRICS_STATUS_DESCRIPTION, ignoreCase = true) }
                        .map { it.value.trim() }
                val expectedStatusValue = lyricsStatus?.tagValue.orEmpty()
                if (expectedStatusValue.isNotEmpty()) {
                    if (statusValues != listOf(expectedStatusValue)) {
                        return@withContext false
                    }
                } else if (lyricsStatus != null) {
                    if (statusValues.any { it.isNotEmpty() }) {
                        return@withContext false
                    }
                } else if (statusValues.any { LyricsStatus.fromTagValue(it) == null }) {
                    return@withContext false
                }
                if (metadata.spotifyUrl.isNullOrBlank() && parsed.frames.any { it.id == "WOAS" }) {
                    return@withContext false
                }
                if ((!metadata.coverUrl.isNullOrBlank() || !metadata.localCoverPath.isNullOrBlank()) &&
                    parsed.frames.none { it.id == "APIC" }
                ) {
                    return@withContext false
                }
                true
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                Log.w(TAG, "Tag verification failed for ${mp3.name}", throwable)
                false
            }
        }

    /**
     * Joins [values] with the configured multi-value separator (first enabled
     * separator; the semicolon token is written as `"; "`, the default).
     * Each value is split with the same configured separators first so raw
     * edited/library values never keep a foreign separator.
     */
    private fun joinMultiValues(
        values: Collection<String>,
        settings: TagSplitSettings,
    ): String {
        val parts =
            values
                .flatMap { raw -> TagSplitPolicy.split(raw, settings.separators) }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        return TagSplitPolicy.joinForWriting(parts, settings)
    }

    /**
     * The `TCON` value for [metadata]: real catalog genres (Deezer with
     * `Accept-Language: en`, e.g. "Films/Games", "Rap/Hip Hop") joined with
     * the configured multi-value separator, unless the user edited the genre
     * in the review step, in which case the edited values win. Legacy
     * lyrics-status markers are never written as a genre.
     */
    private fun expectedGenre(
        metadata: DownloadTrackMetadata,
        settings: TagSplitSettings,
    ): String {
        fun clean(raw: Collection<String>): List<String> =
            raw
                .flatMap { value -> TagSplitPolicy.split(value, settings.separators) }
                .map { it.trim() }
                .filter { it.isNotEmpty() && !LyricsStatus.isLyricsStatusMarker(it) }

        val catalogGenres = clean(metadata.genres)
        val userEditedGenre = DownloadEditedField.GENRE in metadata.editedFields
        val values =
            if (!userEditedGenre && catalogGenres.isNotEmpty()) {
                catalogGenres
            } else {
                clean(listOfNotNull(metadata.genre))
            }
        return TagSplitPolicy.joinForWriting(values, settings)
    }

    private suspend fun fetchCoverJpeg(url: String): ByteArray? =
        try {
            val response =
                client.get(url) {
                    userAgent(USER_AGENT)
                    timeout {
                        connectTimeoutMillis = 5_000
                        socketTimeoutMillis = 10_000
                        requestTimeoutMillis = 15_000
                    }
                }
            if (!response.status.isSuccess()) {
                Log.w(TAG, "Cover fetch failed with HTTP ${response.status.value}")
                null
            } else {
                response.body<ByteArray>().takeIf { it.isJpeg() }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            Log.w(TAG, "Cover fetch failed", throwable)
            null
        }

    private fun ByteArray.isJpeg(): Boolean = size >= 3 && this[0] == 0xFF.toByte() && this[1] == 0xD8.toByte() && this[2] == 0xFF.toByte()

    private fun numberTotal(
        number: Int?,
        total: Int?,
    ): String? {
        val n = number?.takeIf { it > 0 } ?: return null
        val t = total?.takeIf { it > 0 } ?: return n.toString()
        return "$n/$t"
    }

    private companion object {
        const val TAG = "DownloadTagWriter"
        const val ENCODER_TAG = "Lavf58.76.100"
    }
}
