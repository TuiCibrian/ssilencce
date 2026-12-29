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

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.data.local.lyrics.ai.AiLyricsTranscriptionEvent
import com.ssilencce.data.local.lyrics.ai.AiRequestKind
import com.ssilencce.data.local.lyrics.ai.AiSongTranscriptionState
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.hasR
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.AuroraSheet
import com.ssilencce.ui.component.feedback.AuroraFeedback
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import com.ssilencce.ui.screen.lyrics.LyricsViewModel

/**
 * Hosts the AI transcription dialogs on top of the lyrics layer: the metered-network
 * confirmation, the non-dismissible review sheet and the overwrite confirmation. The unreviewed
 * result itself lives in the application-scoped manager, so it survives rotation, leaving the
 * screen and changing songs.
 */
@Composable
internal fun AiLyricsReviewHost(
    lyricsViewModel: LyricsViewModel,
    song: Song,
) {
    if (song == Song.emptySong) return
    val states by lyricsViewModel.aiLyricsStates.collectAsStateWithLifecycle()
    val pendingMetered by lyricsViewModel.aiLyricsPendingMetered.collectAsStateWithLifecycle()
    val review = states[song.id] as? AiSongTranscriptionState.Review
    val metered =
        pendingMetered?.takeIf {
            it.songId == song.id && it.kind == AiRequestKind.Transcription
        }

    var overwritePrompt by remember { mutableStateOf<AiLyricsTranscriptionEvent.OverwriteRequired?>(null) }
    val events = lyricsViewModel.aiLyricsEvents
    LaunchedEffect(events, song.id) {
        events.collect { event ->
            if (event is AiLyricsTranscriptionEvent.OverwriteRequired && event.songId == song.id) {
                overwritePrompt = event
            }
        }
    }
    LaunchedEffect(review, overwritePrompt) {
        if (review == null && overwritePrompt != null) {
            overwritePrompt = null
        }
    }

    if (metered != null) {
        AiMeteredConfirmationModal(
            metered = metered,
            onConfirm = { lyricsViewModel.confirmAiMeteredStart() },
            onCancel = { lyricsViewModel.cancelAiMeteredStart() },
        )
    }

    if (review != null) {
        AiLyricsReviewSheet(
            lyricsViewModel = lyricsViewModel,
            review = review,
        )
    }

    overwritePrompt?.let { prompt ->
        AuroraModal(
            title = stringResource(R.string.ai_lyrics_overwrite_title),
            onDismissRequest = { overwritePrompt = null },
            supportingText = stringResource(R.string.ai_lyrics_overwrite_message),
            dismissLabel = stringResource(R.string.action_cancel),
            confirmLabel = stringResource(R.string.ai_lyrics_overwrite_confirm),
            onDismiss = { overwritePrompt = null },
            onConfirm = {
                val currentText =
                    (lyricsViewModel.aiLyricsStates.value[song.id] as? AiSongTranscriptionState.Review)?.lyrics
                val writeToFile = prompt.writeToFile
                overwritePrompt = null
                if (currentText != null) {
                    lyricsViewModel.saveAiReview(
                        songId = song.id,
                        text = currentText,
                        writeToFile = writeToFile,
                        overwriteExisting = true,
                    )
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("DEPRECATION")
@Composable
private fun AiLyricsReviewSheet(
    lyricsViewModel: LyricsViewModel,
    review: AiSongTranscriptionState.Review,
) {
    val context = LocalContext.current
    var text by rememberSaveable(review.songId, review.revision) { mutableStateOf(review.lyrics) }
    var writeToFile by rememberSaveable(review.songId, review.revision) { mutableStateOf(false) }
    val sheetState =
        rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { it != SheetValue.Hidden },
        )
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val latest =
                    (lyricsViewModel.aiLyricsStates.value[review.songId] as? AiSongTranscriptionState.Review)?.lyrics
                if (latest != null) {
                    lyricsViewModel.saveAiReview(
                        songId = review.songId,
                        text = latest,
                        writeToFile = true,
                        overwriteExisting = false,
                    )
                }
            } else {
                AuroraFeedback.show(R.string.ai_lyrics_permission_denied, long = true)
            }
        }

    fun save(writeToFile: Boolean) {
        lyricsViewModel.updateAiReviewText(review.songId, text)
        lyricsViewModel.saveAiReview(
            songId = review.songId,
            text = text,
            writeToFile = writeToFile,
            overwriteExisting = false,
        )
    }

    fun requestSave() {
        if (review.saving || text.isBlank()) return
        if (!writeToFile) {
            save(false)
            return
        }
        val uri = review.song.uri
        if (uri != Uri.EMPTY && hasR()) {
            val granted =
                context.checkUriPermission(
                    uri,
                    Process.myPid(),
                    Process.myUid(),
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                val pendingIntent =
                    runCatching {
                        MediaStore.createWriteRequest(context.contentResolver, listOf(uri))
                    }.getOrNull()
                if (pendingIntent == null) {
                    AuroraFeedback.show(R.string.ai_lyrics_permission_denied, long = true)
                    return
                }
                runCatching {
                    permissionLauncher.launch(IntentSenderRequest.Builder(pendingIntent).build())
                }.onFailure {
                    AuroraFeedback.show(R.string.ai_lyrics_permission_denied, long = true)
                }
                return
            }
        }
        save(true)
    }

    AuroraSheet(
        onDismissRequest = {},
        sheetState = sheetState,
        title = stringResource(R.string.ai_lyrics_review_title),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.ai_lyrics_review_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { updated ->
                    text = updated
                    lyricsViewModel.updateAiReviewText(review.songId, updated)
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 320.dp),
                enabled = !review.saving,
                label = { Text(stringResource(R.string.lyrics)) },
                minLines = 6,
                maxLines = 12,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = writeToFile,
                            enabled = !review.saving,
                            role = Role.Checkbox,
                            onValueChange = { writeToFile = it },
                        ).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = writeToFile,
                    onCheckedChange = null,
                    enabled = !review.saving,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_lyrics_review_write_to_file),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(R.string.ai_lyrics_review_write_to_file_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .feedbackBottomChromeAnchor()
                        .padding(top = 12.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { lyricsViewModel.discardAiReview(review.songId) },
                    enabled = !review.saving,
                ) {
                    Text(stringResource(R.string.ai_lyrics_review_discard))
                }
                Button(
                    onClick = ::requestSave,
                    enabled = !review.saving && text.isNotBlank(),
                ) {
                    if (review.saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}
