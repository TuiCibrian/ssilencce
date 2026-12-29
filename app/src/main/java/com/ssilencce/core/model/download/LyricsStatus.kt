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

package com.ssilencce.core.model.download

import java.util.Locale

// File-level constants: enum entries cannot reference the companion object
// while it is still being initialized.
private const val LYRICS_STATUS_TAG_DESCRIPTION = "LYRICS_STATUS"
private const val MARKER_TO_FIX_VALUE = "Letra a corregir"
private const val MARKER_NOT_SYNCED_VALUE = "No sincronizado"

/**
 * Lyrics state of a downloaded song. Since run-12 fw2 the status lives in the
 * ID3v2.3 user text frame `TXXX` with description [LYRICS_STATUS_DESCRIPTION]
 * (absent = OK); [tagValue] is the verbatim value written there: empty for
 * healthy synced/instrumental lyrics (no frame written) and the fixed Spanish
 * labels otherwise. [Error] is an app-side failure only and carries no frame.
 *
 * The same two label strings used to live in the genre frame (`TCON`); files
 * tagged that way are still recognised by [fromTagValue] /
 * [isLyricsStatusMarker] for backward compatibility, and the markers must
 * never be treated as genres.
 */
enum class LyricsStatus(
    val tagValue: String,
) {
    Synced(""),
    Unsynced(MARKER_NOT_SYNCED_VALUE),
    None(MARKER_NOT_SYNCED_VALUE),
    ToFix(MARKER_TO_FIX_VALUE),
    Instrumental(""),
    Error(""),
    ;

    /** Statuses that write a `TXXX:LYRICS_STATUS` frame (non-empty [tagValue]). */
    val writesTagFrame: Boolean
        get() = tagValue.isNotEmpty()

    companion object {
        /** `TXXX` description holding the lyrics status (run-12 fw2 convention). */
        const val LYRICS_STATUS_DESCRIPTION = LYRICS_STATUS_TAG_DESCRIPTION

        /** Verbatim marker for AI-generated lyrics that still need review. */
        const val MARKER_TO_FIX = MARKER_TO_FIX_VALUE

        /** Verbatim marker for missing or unsynced lyrics. */
        const val MARKER_NOT_SYNCED = MARKER_NOT_SYNCED_VALUE

        /**
         * Maps a lyrics-status tag value (new `TXXX:LYRICS_STATUS` or legacy
         * `TCON` marker) to its status, or null for blank/unknown values. The
         * not-synced marker cannot distinguish [Unsynced] from [None], so it
         * resolves to [None]; both group together in the Lyrics status section.
         */
        fun fromTagValue(value: String?): LyricsStatus? =
            when (value?.trim()?.lowercase(Locale.ROOT)) {
                MARKER_TO_FIX.lowercase(Locale.ROOT) -> ToFix
                MARKER_NOT_SYNCED.lowercase(Locale.ROOT) -> None
                else -> null
            }

        /** True when [value] is exactly one of the two legacy lyrics-status markers. */
        fun isLyricsStatusMarker(value: String?): Boolean = fromTagValue(value) != null
    }
}
