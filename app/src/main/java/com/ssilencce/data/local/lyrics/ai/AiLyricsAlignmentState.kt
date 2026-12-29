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

import com.ssilencce.data.model.Song
import com.ssilencce.data.model.lyrics.LyricsSource
import com.ssilencce.data.remote.ai.AiLyricsError

enum class AiRequestKind {
    Transcription,
    Alignment,
}

enum class AiAlignmentOrigin {
    LyricsMenu,
    SyncEditor,
}

sealed interface AiAlignmentFailure {
    data object NotConfigured : AiAlignmentFailure

    data object NoTimestamps : AiAlignmentFailure

    data object NoMatch : AiAlignmentFailure

    data class Provider(
        val error: AiLyricsError,
    ) : AiAlignmentFailure
}

sealed interface AiSongAlignmentState {
    val songId: Long

    data class Running(
        override val songId: Long,
        val stage: AiTranscriptionStage,
        val lyricsText: String,
        val source: LyricsSource,
        val origin: AiAlignmentOrigin,
    ) : AiSongAlignmentState

    data class Review(
        override val songId: Long,
        val song: Song,
        val model: String,
        val lyricsText: String,
        val source: LyricsSource,
        val origin: AiAlignmentOrigin,
        val lines: List<AiAlignedLine>,
        val revision: Long,
    ) : AiSongAlignmentState

    data class Error(
        override val songId: Long,
        val song: Song,
        val failure: AiAlignmentFailure,
        val lyricsText: String,
        val source: LyricsSource,
        val origin: AiAlignmentOrigin,
        val revision: Long,
    ) : AiSongAlignmentState
}
