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
 * Writes the spotDL-style ID3v2.3 tags of a downloaded MP3 (guide §3). Since
 * run-12 fw2 `TCON` carries the real genre and the lyrics status lives in the
 * `TXXX` frame described by [LyricsStatus.LYRICS_STATUS_DESCRIPTION].
 *
 * [write] throws on failure; [verify] re-reads the file tags and reports whether
 * they match [metadata] (and [lyricsStatus] when given).
 */
interface DownloadTagWriter {
    suspend fun write(
        mp3: File,
        metadata: DownloadTrackMetadata,
        ytUrl: String?,
        coverJpeg: ByteArray?,
        lyricsStatus: LyricsStatus?,
    )

    suspend fun verify(
        mp3: File,
        metadata: DownloadTrackMetadata,
        lyricsStatus: LyricsStatus? = null,
    ): Boolean
}
