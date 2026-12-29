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

import android.content.ClipboardManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.getSystemService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.core.model.download.DownloadJob
import com.ssilencce.data.model.Song
import com.ssilencce.ui.component.compose.AuroraEmptyState
import com.ssilencce.ui.component.compose.ObserveAsEvent
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.floatingChromeBottomPadding
import com.ssilencce.ui.component.feedback.AuroraFeedback
import com.ssilencce.ui.screen.library.DownloadsPickTarget
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences

/**
 * Root of the Downloads flow (single nav destination, internal pages).
 * Handles the one-time responsibility notice and the unavailable-build state.
 */
@Composable
fun DownloadsRoute(
    viewModel: DownloadsViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onPauseForPreview: () -> Unit,
    onBrowseLibrary: (DownloadsPickTarget, String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Persist the editable draft before leaving for a picker so the round
    // trip (and process recreation) restores it exactly (run-12 fw2).
    val browseLibrary =
        remember(viewModel, onBrowseLibrary) {
            { target: DownloadsPickTarget, context: String ->
                viewModel.persistDraftSnapshotNow { onBrowseLibrary(target, context) }
            }
        }
    ObserveAsEvent(viewModel.messages) { message ->
        AuroraFeedback.show(message.resId, *message.args.toTypedArray())
    }
    // Every time the Downloads destination opens, reconcile persisted active
    // stages that are not actually running (run-12 fw3).
    LaunchedEffect(viewModel) {
        viewModel.onScreenShown()
    }
    BackHandler(enabled = state.page != DownloadsPage.Home) {
        viewModel.goBack()
    }

    if (!viewModel.isAvailable) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            DownloadsHeader(
                title = stringResource(R.string.downloads_label),
                onBack = onBack,
            )
            AuroraEmptyState(
                title = stringResource(R.string.downloads_unavailable),
                iconRes = R.drawable.ic_download_24dp,
                modifier = Modifier.weight(1f),
            )
        }
        return
    }

    Box(Modifier.fillMaxSize()) {
        when (state.page) {
            DownloadsPage.Home -> {
                DownloadsHome(
                    state = state,
                    viewModel = viewModel,
                    onBack = onBack,
                    onOpenSettings = onOpenSettings,
                    onPlaySong = onPlaySong,
                )
            }

            DownloadsPage.Search -> {
                DownloadsSearch(
                    state = state,
                    viewModel = viewModel,
                )
            }

            DownloadsPage.Detail -> {
                DownloadsDetail(
                    state = state,
                    viewModel = viewModel,
                )
            }

            DownloadsPage.Queue -> {
                DownloadsQueue(
                    state = state,
                    viewModel = viewModel,
                )
            }

            DownloadsPage.YouTubeForm -> {
                DownloadsYouTubeForm(
                    state = state,
                    viewModel = viewModel,
                    onBrowseLibrary = browseLibrary,
                )
            }
        }
    }

    if (state.showNotice) {
        AuroraModal(
            title = stringResource(R.string.downloads_notice_title),
            supportingText = stringResource(R.string.downloads_notice_message),
            dismissLabel = stringResource(R.string.downloads_notice_not_now),
            confirmLabel = stringResource(R.string.downloads_notice_understand),
            onDismissRequest = { viewModel.dismissNotice(accepted = false) },
            onConfirm = { viewModel.dismissNotice(accepted = true) },
        )
    }

    if (state.reviewDraft != null) {
        DownloadsReviewSheet(
            state = state,
            viewModel = viewModel,
            onBrowseLibrary = browseLibrary,
        )
    }

    val choiceJob = state.jobs.firstOrNull { it.id == state.choiceJobId }
    if (state.choiceJobId != null && choiceJob != null) {
        DownloadsChooseVersionSheet(
            state = state,
            job = choiceJob,
            viewModel = viewModel,
            onPauseForPreview = onPauseForPreview,
        )
    }
}

/** Shared Downloads header row: floating back circle, title, optional trailing actions. */
@Composable
fun DownloadsHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DownloadsFloatingCircle(
            iconRes = R.drawable.ic_back_24dp,
            contentDescription = stringResource(R.string.back_action),
            onClick = onBack,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/** Screen 1: link card, progress strip, and the last 10 downloads. */
@Composable
fun DownloadsHome(
    state: DownloadsUiState,
    viewModel: DownloadsViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onPlaySong: (Song) -> Unit,
) {
    val context = LocalContext.current
    val clipboardPaste: () -> String? =
        remember(context) {
            {
                val clipboard = context.getSystemService<ClipboardManager>()
                clipboard
                    ?.primaryClip
                    ?.takeIf { it.itemCount > 0 }
                    ?.getItemAt(0)
                    ?.text
                    ?.toString()
            }
        }
    val activeJobs = remember(state.jobs) { state.jobs.filter { it.isDownloadsActive } }
    val stripJob = activeJobs.firstOrNull { it.waitingReason == null } ?: activeJobs.firstOrNull()
    val aurora = Preferences.isAuroraAppearance
    val bottomPadding = floatingChromeBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            androidx.compose.foundation.layout
                .PaddingValues(bottom = bottomPadding),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DownloadsFloatingCircle(
                    iconRes = R.drawable.ic_back_24dp,
                    contentDescription = stringResource(R.string.back_action),
                    onClick = onBack,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.downloads_label),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                DownloadsFloatingCircle(
                    iconRes = R.drawable.ic_queue_24dp,
                    contentDescription = stringResource(R.string.downloads_queue_action),
                    onClick = viewModel::openQueue,
                    badgeCount = activeJobs.size,
                )
                Spacer(Modifier.width(10.dp))
                DownloadsFloatingCircle(
                    iconRes = R.drawable.ic_settings_24dp,
                    contentDescription = stringResource(R.string.downloads_settings_action),
                    onClick = onOpenSettings,
                )
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(24.dp),
                color = if (aurora) AuroraDesign.glassStrong else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = if (aurora) BorderStroke(1.dp, AuroraDesign.border) else null,
                tonalElevation = 0.dp,
            ) {
                Column(Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = state.linkText,
                        onValueChange = viewModel::onLinkTextChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.downloads_link_hint)) },
                        singleLine = false,
                        maxLines = 3,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { clipboardPaste()?.let(viewModel::onLinkTextChange) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_content_paste_24dp),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.downloads_paste))
                        }
                        Button(
                            onClick = { viewModel.submitLink() },
                            enabled = state.linkText.isNotBlank() && !state.linkBusy,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.downloads_resolve))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = viewModel::openSearch,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_search_24dp),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.downloads_search_action))
                    }
                }
            }
        }

        if (stripJob != null) {
            item {
                DownloadsProgressStrip(
                    job = stripJob,
                    onClick = viewModel::openQueue,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.downloads_recent_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp),
            )
        }

        if (state.recent.isEmpty()) {
            item {
                AuroraEmptyState(
                    title = stringResource(R.string.downloads_recent_empty_title),
                    subtitle = stringResource(R.string.downloads_recent_empty_summary),
                    iconRes = R.drawable.ic_download_24dp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
            }
        } else {
            items(state.recent, key = { "recent-" + it.id }) { job ->
                DownloadsRecentRow(
                    job = job,
                    onClick = {
                        viewModel.playRecent(
                            job = job,
                            onSong = onPlaySong,
                            onMissing = { AuroraFeedback.show(R.string.downloads_not_in_library_yet) },
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun DownloadsProgressStrip(
    job: DownloadJob,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_download_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = job.metadata.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = downloadsJobStatusLabel(job),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    text = "${((job.progress.coerceIn(0f, 1f)) * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            if (job.waitingReason != null || job.progress > 0f) {
                // Waiting rows keep their persisted progress but never animate:
                // a backoff/network wait is not active downloading.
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
}

@Composable
private fun DownloadsRecentRow(
    job: DownloadJob,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DownloadsCover(model = job.metadata.coverModel(), modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            DownloadsTrackText(metadata = job.metadata)
            Spacer(Modifier.height(3.dp))
            DownloadsLyricsChip(status = job.lyricsStatus)
        }
        Icon(
            painter = painterResource(R.drawable.ic_play_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}
