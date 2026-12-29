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

import com.ssilencce.core.model.download.AudioStreamInfo
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.YtMatch
import com.ssilencce.core.model.download.YtUrlResolution

/**
 * YouTube Music matching and audio stream resolution (github/fdroid only).
 *
 * [match] scores candidates for a Spotify track; a low-confidence result has
 * `confident = false` and expects the user to choose. [resolveUrl] backs the
 * pasted-URL flow and returns null when the URL cannot be resolved.
 * [audioStream] and [previewStream] return null when no stream is available.
 */
interface YouTubeMusicMatcher {
    suspend fun match(metadata: DownloadTrackMetadata): YtMatch

    suspend fun resolveUrl(url: String): YtUrlResolution?

    suspend fun audioStream(videoId: String): AudioStreamInfo?

    suspend fun previewStream(videoId: String): AudioStreamInfo?

    /**
     * Drops cached extractor results (stream infos plus the extractor's
     * player/throttling caches) so the next match/stream lookup performs a
     * fresh extraction. Called after a failed attempt; no-op by default.
     */
    fun clearExtractionCache() = Unit
}
