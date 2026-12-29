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

package com.ssilencce.ui.screen.lyrics.ai

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import com.ssilencce.R
import com.ssilencce.data.local.lyrics.ai.AiAlignmentFailure
import com.ssilencce.data.local.lyrics.ai.AiTranscriptionPreset
import com.ssilencce.data.local.lyrics.ai.AiTranscriptionStage
import com.ssilencce.data.local.lyrics.ai.AiUrlError
import com.ssilencce.data.remote.ai.AiLyricsError

/** A localized message kept as a resource id so coroutine results stay context-free. */
data class AiUiText(
    @StringRes val resId: Int,
    val args: List<Any> = emptyList(),
)

@Composable
fun AiUiText.resolve(): String {
    val resources = LocalResources.current
    return if (args.isEmpty()) resources.getString(resId) else resources.getString(resId, *args.toTypedArray())
}

@StringRes
internal fun AiTranscriptionPreset.labelRes(): Int =
    when (this) {
        AiTranscriptionPreset.Groq -> R.string.ai_lyrics_preset_groq
        AiTranscriptionPreset.OpenAi -> R.string.ai_lyrics_preset_openai
        AiTranscriptionPreset.Custom -> R.string.ai_lyrics_preset_custom
    }

@StringRes
internal fun AiTranscriptionStage.labelRes(): Int =
    when (this) {
        AiTranscriptionStage.Preparing -> R.string.ai_lyrics_stage_preparing
        AiTranscriptionStage.Uploading -> R.string.ai_lyrics_stage_uploading
        AiTranscriptionStage.Transcribing -> R.string.ai_lyrics_stage_transcribing
        AiTranscriptionStage.Correcting -> R.string.ai_lyrics_stage_correcting
        AiTranscriptionStage.Aligning -> R.string.ai_align_stage_aligning
    }

fun AiAlignmentFailure.toUiText(): AiUiText =
    when (this) {
        AiAlignmentFailure.NotConfigured -> {
            AiUiText(R.string.ai_lyrics_error_not_configured)
        }

        AiAlignmentFailure.NoTimestamps -> {
            AiUiText(R.string.ai_align_error_no_timestamps)
        }

        AiAlignmentFailure.NoMatch -> {
            AiUiText(R.string.ai_align_error_no_match)
        }

        is AiAlignmentFailure.Provider -> {
            error.toUiText()
        }
    }

@StringRes
fun AiUrlError.messageRes(): Int =
    when (this) {
        AiUrlError.Empty -> R.string.ai_lyrics_url_error_empty
        AiUrlError.Malformed -> R.string.ai_lyrics_url_error_malformed
        AiUrlError.SchemeNotAllowed -> R.string.ai_lyrics_url_error_scheme
        AiUrlError.InsecureHttpNotAllowed -> R.string.ai_lyrics_url_error_insecure
        AiUrlError.CredentialsNotAllowed -> R.string.ai_lyrics_url_error_credentials
        AiUrlError.QueryOrFragmentNotAllowed -> R.string.ai_lyrics_url_error_query
    }

fun AiLyricsError.toUiText(): AiUiText =
    when (this) {
        AiLyricsError.NotConfigured -> {
            AiUiText(R.string.ai_lyrics_error_not_configured)
        }

        AiLyricsError.Unauthorized -> {
            AiUiText(R.string.ai_lyrics_error_unauthorized)
        }

        is AiLyricsError.RateLimited -> {
            val seconds = retryAfterSeconds
            if (seconds != null) {
                AiUiText(R.string.ai_lyrics_error_rate_limited_retry, listOf(seconds))
            } else {
                AiUiText(R.string.ai_lyrics_error_rate_limited_no_wait)
            }
        }

        AiLyricsError.TooLarge -> {
            AiUiText(R.string.ai_lyrics_error_too_large)
        }

        is AiLyricsError.UnsupportedModelOrParameter -> {
            val detail = detail?.takeIf { it.isNotBlank() }
            if (detail != null) {
                AiUiText(R.string.ai_lyrics_error_bad_parameter_detail, listOf(detail))
            } else {
                AiUiText(R.string.ai_lyrics_error_bad_parameter)
            }
        }

        is AiLyricsError.HttpError -> {
            val detail = detail?.takeIf { it.isNotBlank() }
            if (detail != null) {
                AiUiText(R.string.ai_lyrics_error_http_detail, listOf(statusCode, detail))
            } else {
                AiUiText(R.string.ai_lyrics_error_http, listOf(statusCode))
            }
        }

        AiLyricsError.Offline -> {
            AiUiText(R.string.ai_lyrics_error_offline)
        }

        AiLyricsError.Timeout -> {
            AiUiText(R.string.ai_lyrics_error_timeout)
        }

        is AiLyricsError.ServerError -> {
            AiUiText(R.string.ai_lyrics_error_server, listOf(statusCode))
        }

        AiLyricsError.MalformedResponse -> {
            AiUiText(R.string.ai_lyrics_error_malformed)
        }

        is AiLyricsError.AudioProcessingFailed -> {
            AiUiText(R.string.ai_lyrics_error_audio_processing)
        }

        is AiLyricsError.Unexpected -> {
            val detail = detail?.takeIf { it.isNotBlank() }
            if (detail != null) {
                AiUiText(R.string.ai_lyrics_error_unexpected_detail, listOf(detail))
            } else {
                AiUiText(R.string.ai_lyrics_error_unexpected)
            }
        }
    }
