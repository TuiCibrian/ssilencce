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

package com.ssilencce.ui.screen.download

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.download.DownloadJob
import com.ssilencce.core.model.download.DownloadStage
import com.ssilencce.core.model.download.DownloadWaitReason
import com.ssilencce.data.local.SafVolumeAccess
import com.ssilencce.ui.component.compose.AuroraEmptyState
import com.ssilencce.ui.component.compose.AuroraIconButton
import com.ssilencce.ui.component.compose.container.AuroraSectionHeader
import com.ssilencce.ui.component.compose.floatingChromeBottomPadding
import com.ssilencce.ui.component.feedback.AuroraFeedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Stable pipeline error code for a missing library-tree grant (see WorkDownloadManager). */
private const val STORAGE_ACCESS_ERROR = "storage_access_required"

/** Screen 5: the download queue with progress, attention, queued and finished-today sections. */
@Composable
fun DownloadsQueue(
    state: DownloadsUiState,
    viewModel: DownloadsViewModel,
) {
    val bottomPadding = floatingChromeBottomPadding()
    val activeStages =
        setOf(
            DownloadStage.Matching,
            DownloadStage.Downloading,
            DownloadStage.Encoding,
            DownloadStage.Tagging,
            DownloadStage.Lyrics,
            DownloadStage.Verifying,
        )
    val inProgress = state.jobs.filter { it.stage in activeStages && it.waitingReason == null }
    val needsAttention = state.jobs.filter { it.stage == DownloadStage.NeedsChoice || it.stage == DownloadStage.Failed }
    val queued = state.jobs.filter { it.stage == DownloadStage.Queued || it.waitingReason != null }
    val finishedEnum =
        setOf(DownloadStage.Done, DownloadStage.Skipped, DownloadStage.Cancelled)
    val finishedToday = state.jobs.filter { it.stage in finishedEnum && downloadsIsToday(it.createdAt) }
    val hasFailed = state.jobs.any { it.stage == DownloadStage.Failed }
    val isEmpty = state.jobs.isEmpty()

    // Storage grant (run-12 wiring): the background pipeline cannot ask for
    // SAF itself, so offer the tree picker here once a job actually needs it.
    val storageJobs = state.jobs.filter { it.error?.startsWith(STORAGE_ACCESS_ERROR) == true }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val treeLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                scope.launch {
                    val granted =
                        withContext(Dispatchers.IO) {
                            runCatching { SafVolumeAccess.add(context, uri) }.getOrDefault(false)
                        }
                    if (granted) {
                        AuroraFeedback.show(R.string.downloads_storage_access_granted)
                        storageJobs.forEach { viewModel.retryJob(it.id) }
                    } else {
                        AuroraFeedback.show(R.string.downloads_storage_access_failed)
                    }
                }
            }
        }

    Column(Modifier.fillMaxSize()) {
        DownloadsHeader(
            title = stringResource(R.string.downloads_queue_title),
            onBack = viewModel::goBack,
        )

        if (isEmpty) {
            AuroraEmptyState(
                title = stringResource(R.string.downloads_queue_empty_title),
                subtitle = stringResource(R.string.downloads_queue_empty_summary),
                iconRes = R.drawable.ic_queue_24dp,
                modifier = Modifier.fillMaxSize(),
            )
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = viewModel::pauseAll) { Text(stringResource(R.string.downloads_pause_all)) }
            TextButton(onClick = viewModel::resumeAll) { Text(stringResource(R.string.downloads_resume_all)) }
            Spacer(Modifier.weight(1f))
            if (hasFailed) {
                TextButton(onClick = viewModel::retryFailedJobs) { Text(stringResource(R.string.downloads_retry_errors)) }
            }
            TextButton(onClick = viewModel::clearFinished) { Text(stringResource(R.string.downloads_clear_finished)) }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding),
        ) {
            if (storageJobs.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 0.dp,
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.downloads_storage_access_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.downloads_storage_access_message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { treeLauncher.launch(null) }) {
                                Text(stringResource(R.string.downloads_storage_access_action))
                            }
                        }
                    }
                }
            }
            if (inProgress.isNotEmpty()) {
                item { AuroraSectionHeader(stringResource(R.string.downloads_queue_in_progress)) }
                items(inProgress, key = { "active-" + it.id }) { job ->
                    DownloadsQueueRow(
                        job = job,
                        viewModel = viewModel,
                        showProgress = true,
                    )
                }
            }
            if (needsAttention.isNotEmpty()) {
                item { AuroraSectionHeader(stringResource(R.string.downloads_queue_needs_attention)) }
                items(needsAttention, key = { "attention-" + it.id }) { job ->
                    DownloadsQueueRow(job = job, viewModel = viewModel, showProgress = false)
                }
            }
            if (queued.isNotEmpty()) {
                item { AuroraSectionHeader(stringResource(R.string.downloads_queue_queued)) }
                items(queued, key = { "queued-" + it.id }) { job ->
                    DownloadsQueueRow(job = job, viewModel = viewModel, showProgress = false)
                }
            }
            if (finishedToday.isNotEmpty()) {
                item { AuroraSectionHeader(stringResource(R.string.downloads_queue_finished_today)) }
                items(finishedToday, key = { "finished-" + it.id }) { job ->
                    DownloadsQueueRow(job = job, viewModel = viewModel, showProgress = false)
                }
            }
        }
    }
}

@Composable
private fun DownloadsQueueRow(
    job: DownloadJob,
    viewModel: DownloadsViewModel,
    showProgress: Boolean,
) {
    val context = LocalContext.current
    val copyDetailsLabel = stringResource(R.string.downloads_copy_details)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DownloadsCover(model = job.metadata.coverModel())
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = job.metadata.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val artists = job.metadata.artists.joinToString(", ")
            val stageText = downloadsJobStatusLabel(job)
            val waitingErrorText = job.error.orEmpty()
            val waitingError =
                if (job.waitingReason != null &&
                    job.waitingReason != DownloadWaitReason.Paused &&
                    waitingErrorText.isNotBlank()
                ) {
                    downloadsErrorText(waitingErrorText)
                } else {
                    null
                }
            val subtitle =
                when {
                    job.stage == DownloadStage.Failed && job.error?.startsWith(STORAGE_ACCESS_ERROR) == true -> {
                        stringResource(R.string.downloads_error_storage_access)
                    }

                    job.stage == DownloadStage.Failed && !job.error.isNullOrBlank() -> {
                        // SPEC-5: persisted codes are stable but raw; show the
                        // short localized reason for the known code.
                        downloadsErrorText(job.error.orEmpty())
                    }

                    waitingError != null && artists.isNotBlank() -> {
                        "$artists • $stageText\n$waitingError"
                    }

                    waitingError != null -> {
                        "$stageText\n$waitingError"
                    }

                    artists.isNotBlank() -> {
                        "$artists • $stageText"
                    }

                    else -> {
                        stageText
                    }
                }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (job.stage == DownloadStage.Failed) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            DownloadsLyricsChip(status = job.lyricsStatus)
            if (job.stage == DownloadStage.Failed) {
                TextButton(
                    onClick = {
                        val details = buildDownloadErrorDetails(job, subtitle)
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText(context.packageName, details),
                        )
                        AuroraFeedback.show(R.string.downloads_error_details_copied)
                    },
                ) {
                    Text(copyDetailsLabel)
                }
            }
            if (showProgress) {
                Spacer(Modifier.height(6.dp))
                if (job.progress > 0f) {
                    LinearProgressIndicator(
                        progress = { job.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        when (job.stage) {
            DownloadStage.NeedsChoice -> {
                Box(
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(role = Role.Button, onClick = { viewModel.openChoice(job) })
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.downloads_choose_version),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }

            DownloadStage.Failed -> {
                AuroraIconButton(
                    onClick = { viewModel.retryJob(job.id) },
                    contentDescription = stringResource(R.string.downloads_retry),
                    iconRes = R.drawable.ic_history_24dp,
                    visualSize = 36.dp,
                )
            }

            DownloadStage.Done,
            DownloadStage.Skipped,
            DownloadStage.Cancelled,
            -> {
                Unit
            }

            else -> {
                AuroraIconButton(
                    onClick = { viewModel.cancelJob(job.id) },
                    contentDescription = stringResource(R.string.downloads_cancel_action),
                    iconRes = R.drawable.ic_close_24dp,
                    visualSize = 36.dp,
                )
            }
        }
    }
}

/** Localized short reason for a persisted pipeline error code (`code[: detail]`). */
@Composable
private fun downloadsErrorText(error: String): String {
    val resId =
        when (error.substringBefore(':').trim()) {
            "match_failed" -> R.string.downloads_error_no_match
            "invalid_youtube_url", "no_audio_stream" -> R.string.downloads_error_extraction
            "download_failed" -> R.string.downloads_error_network
            "transcode_failed" -> R.string.downloads_error_encode
            "storage_access_required" -> R.string.downloads_error_storage_access
            "library_write_failed" -> R.string.downloads_error_storage_write
            "tagging_failed", "cover_fetch_failed", "tag_writer_unavailable" -> R.string.downloads_error_tagging
            "lyrics_failed", "lyrics_embed_failed", "lyrics_unavailable" -> R.string.downloads_error_lyrics
            "verify_failed" -> R.string.downloads_error_verify
            else -> R.string.downloads_error_generic
        }
    return stringResource(resId)
}

/** Plain-text diagnostics copied by the failed-job "Copy details" action (no stream URLs/secrets). */
private fun buildDownloadErrorDetails(
    job: DownloadJob,
    reason: String,
): String =
    buildString {
        appendLine("Title: ${job.metadata.title}")
        appendLine("Artists: ${job.metadata.artists.joinToString("; ")}")
        job.metadata.album
            ?.takeIf { it.isNotBlank() }
            ?.let { appendLine("Album: $it") }
        job.metadata.albumArtist
            ?.takeIf { it.isNotBlank() }
            ?.let { appendLine("Album artist: $it") }
        appendLine("Job id: ${job.id}")
        appendLine("Source: ${job.source.name}")
        appendLine("Stage: ${job.stage.name}")
        appendLine("Error: ${job.error ?: "(none)"}")
        appendLine("Reason: $reason")
        job.ytUrl?.takeIf { it.isNotBlank() }?.let { appendLine("YouTube URL: $it") }
        job.outputPath?.takeIf { it.isNotBlank() }?.let { appendLine("Output path: $it") }
        appendLine("Created at: ${job.createdAt}")
    }.trimEnd()
