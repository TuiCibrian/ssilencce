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

import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.LyricsStatus
import java.io.File

/**
 * Result of resolving lyrics for a track. [lrcText] is the exact `.lrc` content
 * to store next to the MP3 (for [LyricsStatus.Instrumental] it is
 * `"[au: instrumental]"`), or null when no lyrics text exists.
 */
data class LyricsResult(
    val lrcText: String?,
    val status: LyricsStatus,
)

/**
 * Resolves synced/plain/instrumental lyrics for a downloaded track and embeds
 * them into the MP3.
 *
 * [resolve] tries synced lyrics first (LRCLIB get, then search within ±2 s;
 * NetEase; Deezer only if usable without login). Without syncing in this run a
 * plain-only or missing result maps to [LyricsStatus.Unsynced]/[LyricsStatus.None].
 *
 * [embed] writes `USLT` and `SYLT` equal to the `.lrc` file content (guide §4.6)
 * and verifies by reading back; the result is false when verification fails.
 */
interface DownloadLyricsResolver {
    suspend fun resolve(metadata: DownloadTrackMetadata): LyricsResult

    suspend fun embed(
        mp3: File,
        lrcFile: File,
        lrcText: String,
    ): Boolean
}
