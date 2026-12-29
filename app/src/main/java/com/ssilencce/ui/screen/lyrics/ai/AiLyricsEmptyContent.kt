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

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.data.local.lyrics.ai.AiSongTranscriptionState
import com.ssilencce.data.local.lyrics.ai.AiTranscriptionFailure
import com.ssilencce.data.model.Song
import com.ssilencce.data.remote.ai.AiLyricsError
import com.ssilencce.ui.component.base.goToDestination
import com.ssilencce.ui.screen.MainActivity
import com.ssilencce.ui.screen.lyrics.LyricsViewModel

/**
 * Empty lyrics placeholder with the explicit AI transcription entry point. The button is only
 * rendered when AI lyrics is enabled and configured; running jobs show their stage with Cancel,
 * and failures show a clear message with Retry / Open settings.
 */
@Composable
internal fun AiLyricsEmptyContent(
    lyricsViewModel: LyricsViewModel,
    song: Song,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    val states by lyricsViewModel.aiLyricsStates.collectAsStateWithLifecycle()
    val configured by lyricsViewModel.aiLyricsConfigured.collectAsStateWithLifecycle()
    val state = states[song.id]
    val resources = LocalResources.current
    val context = LocalContext.current
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (state) {
                is AiSongTranscriptionState.Running -> {
                    CircularProgressIndicator(
                        color = contentColor,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = stringResource(state.stage.labelRes()),
                        color = contentColor,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    OutlinedButton(
                        onClick = { lyricsViewModel.cancelAiTranscription(song.id) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
                        border = BorderStroke(1.dp, contentColor.copy(alpha = .5f)),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }

                is AiSongTranscriptionState.Error -> {
                    val failure = state.failure
                    if (failure is AiTranscriptionFailure.NoSpeech) {
                        Text(
                            text = stringResource(R.string.ai_lyrics_no_vocals),
                            color = contentColor,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                        )
                        if (configured && song != Song.emptySong) {
                            AiTranscribeButton(
                                contentColor = contentColor,
                                onClick = { lyricsViewModel.requestAiTranscription(song) },
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.no_lyrics_found),
                            color = contentColor,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = aiFailureText(resources, failure),
                            color = contentColor,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        aiFailureDetail(failure)?.let { detail ->
                            Text(
                                text = detail,
                                color = contentColor.copy(alpha = .72f),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                        }
                        OutlinedButton(
                            onClick = { lyricsViewModel.requestAiTranscription(song) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
                            border = BorderStroke(1.dp, contentColor.copy(alpha = .5f)),
                        ) {
                            Text(stringResource(R.string.ai_lyrics_retry))
                        }
                        OutlinedButton(
                            onClick = { openAiLyricsSettings(context) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
                            border = BorderStroke(1.dp, contentColor.copy(alpha = .5f)),
                        ) {
                            Text(stringResource(R.string.ai_lyrics_open_settings))
                        }
                    }
                }

                else -> {
                    Text(
                        text = stringResource(R.string.no_lyrics_found),
                        color = contentColor,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    if (configured && song != Song.emptySong) {
                        AiTranscribeButton(
                            contentColor = contentColor,
                            onClick = { lyricsViewModel.requestAiTranscription(song) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiTranscribeButton(
    contentColor: Color,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
        border = BorderStroke(1.dp, contentColor.copy(alpha = .5f)),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_mic_24dp),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.ai_lyrics_transcribe))
    }
}

private fun aiFailureText(
    resources: Resources,
    failure: AiTranscriptionFailure,
): String =
    when (failure) {
        AiTranscriptionFailure.NoSpeech -> {
            resources.getString(R.string.ai_lyrics_no_vocals)
        }

        AiTranscriptionFailure.NotConfigured -> {
            resources.getString(R.string.ai_lyrics_error_not_configured)
        }

        is AiTranscriptionFailure.Provider -> {
            when (val error = failure.error) {
                AiLyricsError.NotConfigured -> {
                    resources.getString(R.string.ai_lyrics_error_not_configured)
                }

                AiLyricsError.Unauthorized -> {
                    resources.getString(R.string.ai_lyrics_error_unauthorized)
                }

                is AiLyricsError.RateLimited -> {
                    error.retryAfterSeconds?.let { seconds ->
                        resources.getString(R.string.ai_lyrics_error_rate_limited, seconds)
                    } ?: resources.getString(R.string.ai_lyrics_error_rate_limited_no_wait)
                }

                AiLyricsError.TooLarge -> {
                    resources.getString(R.string.ai_lyrics_error_too_large)
                }

                is AiLyricsError.UnsupportedModelOrParameter -> {
                    resources.getString(R.string.ai_lyrics_error_unsupported)
                }

                is AiLyricsError.HttpError -> {
                    resources.getString(R.string.ai_lyrics_error_http, error.statusCode)
                }

                AiLyricsError.Offline -> {
                    resources.getString(R.string.ai_lyrics_error_offline)
                }

                AiLyricsError.Timeout -> {
                    resources.getString(R.string.ai_lyrics_error_timeout)
                }

                is AiLyricsError.ServerError -> {
                    resources.getString(R.string.ai_lyrics_error_server, error.statusCode)
                }

                AiLyricsError.MalformedResponse -> {
                    resources.getString(R.string.ai_lyrics_error_malformed)
                }

                is AiLyricsError.AudioProcessingFailed -> {
                    resources.getString(R.string.ai_lyrics_error_audio)
                }

                is AiLyricsError.Unexpected -> {
                    resources.getString(R.string.ai_lyrics_error_unexpected)
                }
            }
        }
    }

private fun aiFailureDetail(failure: AiTranscriptionFailure): String? {
    if (failure !is AiTranscriptionFailure.Provider) return null
    val detail =
        when (val error = failure.error) {
            is AiLyricsError.UnsupportedModelOrParameter -> error.detail
            is AiLyricsError.HttpError -> error.detail
            is AiLyricsError.AudioProcessingFailed -> error.detail
            is AiLyricsError.Unexpected -> error.detail
            else -> null
        }
    return detail?.takeIf { it.isNotBlank() }
}

internal fun openAiLyricsSettings(context: Context) {
    val activity = context.findFragmentActivity() ?: return
    if (activity is MainActivity) {
        goToDestination(activity, R.id.nav_settings)
    }
}

private fun Context.findFragmentActivity(): FragmentActivity? {
    var current: Context? = this
    while (current != null) {
        if (current is FragmentActivity) return current
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}
