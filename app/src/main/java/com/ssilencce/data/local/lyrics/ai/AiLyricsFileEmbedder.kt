/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.data.local.lyrics.ai

import android.content.Context
import android.net.Uri
import com.ssilencce.core.model.download.LyricsStatus
import com.ssilencce.core.model.tag.CustomTagOperation
import com.ssilencce.core.model.tag.CustomTagRules
import com.ssilencce.data.local.EditTarget
import com.ssilencce.data.local.MetadataReader
import com.ssilencce.data.local.MetadataWriter
import com.ssilencce.data.model.Song
import kotlinx.coroutines.CancellationException

/**
 * Writes AI-generated lyrics and `TXXX:LYRICS_STATUS = ToFix` into the song file through the
 * existing [MetadataWriter] (leaving the genre and all other tags untouched) and verifies both
 * values by reading the file back. Callers must have the write permission for [Song.uri] first.
 */
object AiLyricsFileEmbedder {
    suspend fun embed(
        context: Context,
        song: Song,
        lyrics: String,
    ): Boolean {
        if (song.id <= 0L || song.uri == Uri.EMPTY || lyrics.isBlank()) return false
        val status = LyricsStatus.ToFix
        val statusKey = LyricsStatus.LYRICS_STATUS_DESCRIPTION
        val writer = MetadataWriter()
        writer.propertyMap(
            mapOf(
                MetadataReader.LYRICS to lyrics,
                statusKey to status.tagValue,
            ),
        )
        writer.customTagOperations(mapOf(statusKey to CustomTagOperation.Set(status.tagValue)))
        val result =
            try {
                writer.write(context, EditTarget.song(song))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                return false
            }
        if (!result.isSuccess) return false
        return verifyReadBack(song, lyrics, status)
    }

    private fun verifyReadBack(
        song: Song,
        expectedLyrics: String,
        expectedStatus: LyricsStatus,
    ): Boolean {
        val reader =
            try {
                MetadataReader(song.uri)
            } catch (_: Throwable) {
                return false
            }
        if (!reader.hasMetadata) return false
        val writtenLyrics = reader.value(MetadataReader.LYRICS)
        if (writtenLyrics == null || normalizeNewlines(writtenLyrics) != normalizeNewlines(expectedLyrics)) {
            return false
        }
        val properties = reader.all()
        return properties.entries.any { (key, values) ->
            val isStatusKey =
                key.equals(LyricsStatus.LYRICS_STATUS_DESCRIPTION, ignoreCase = true) ||
                    CustomTagRules.canonicalName(key).equals(LyricsStatus.LYRICS_STATUS_DESCRIPTION, ignoreCase = true)
            isStatusKey && values.any { value -> LyricsStatus.fromTagValue(value) == expectedStatus }
        }
    }

    private fun normalizeNewlines(text: String): String = text.replace("\r\n", "\n").replace('\r', '\n')
}
