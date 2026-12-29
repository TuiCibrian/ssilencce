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

/**
 * One YouTube Music candidate found while matching a track.
 *
 * [isSong] marks official audio results ("Provided to YouTube by…") over plain
 * videos; [score] is the matcher confidence in the 0..1 range.
 */
@Serializable
data class YtCandidate(
    val videoId: String,
    val url: String,
    val title: String,
    val channel: String? = null,
    val durationMs: Long = 0L,
    val isSong: Boolean = false,
    val score: Float = 0f,
    val thumbnailUrl: String? = null,
)

/**
 * Result of matching a track against YouTube Music. [confident] is false when the
 * best candidate is weak (low similarity or a duration mismatch over ~10 s), so the
 * user must pick a candidate, paste a URL or skip.
 */
@Serializable
data class YtMatch(
    val best: YtCandidate? = null,
    val candidates: List<YtCandidate> = emptyList(),
    val confident: Boolean = false,
)

/** A pasted YouTube URL resolved to a candidate plus editable suggested metadata. */
@Serializable
data class YtUrlResolution(
    val candidate: YtCandidate,
    val suggestedMetadata: DownloadTrackMetadata,
)

/**
 * A direct audio stream URL ready to download.
 *
 * [contentLength] is the extractor-reported total size when known (used to bound
 * and verify the download); [durationMs] is the stream duration used for the
 * completeness duration check before encoding.
 */
@Serializable
data class AudioStreamInfo(
    val url: String,
    val mimeType: String,
    val bitrate: Int,
    val contentLength: Long? = null,
    val headers: Map<String, String> = emptyMap(),
    val durationMs: Long = 0L,
)
