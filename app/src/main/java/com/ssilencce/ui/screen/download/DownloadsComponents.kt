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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssilencce.R
import com.ssilencce.core.model.download.DownloadJob
import com.ssilencce.core.model.download.DownloadStage
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.DownloadWaitReason
import com.ssilencce.core.model.download.LibraryPresence
import com.ssilencce.core.model.download.LyricsStatus
import com.ssilencce.core.model.download.YtCandidate
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.ui.component.compose.AuroraIconButton
import com.ssilencce.ui.component.compose.MediaImage
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import java.io.File

/** 56 dp floating glass circle used by every Downloads header (back, queue, settings). */
@Composable
fun DownloadsFloatingCircle(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
) {
    val aurora = Preferences.isAuroraAppearance
    Box(
        modifier = modifier.size(AuroraDesign.floatingCircleSize),
        contentAlignment = Alignment.TopEnd,
    ) {
        Box(
            modifier =
                Modifier
                    .size(AuroraDesign.floatingCircleSize)
                    .clip(CircleShape)
                    .background(if (aurora) AuroraDesign.glass else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        width = 1.dp,
                        color = if (aurora) AuroraDesign.border else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    ).clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = if (aurora) AuroraDesign.foreground else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
            )
        }
        if (badgeCount > 0) {
            Box(
                modifier =
                    Modifier
                        .padding(top = 2.dp, end = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeCount.toString(),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Cover image model for a track: picked internal copy when present, else the remote cover URL. */
fun DownloadTrackMetadata.coverModel(): Any? = localCoverPath?.let { File(it) } ?: coverUrl

/** Small cover thumbnail with the shared rounded shape. */
@Composable
fun DownloadsCover(
    model: Any?,
    modifier: Modifier = Modifier,
    sizeDp: Int = 52,
) {
    MediaImage(
        model = model,
        placeholderIcon = R.drawable.ic_music_note_24dp,
        modifier =
            modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(AuroraDesign.cornerRadius)),
    )
}

/** "Already in your library" badge of an owned track row (4A/5A). */
@Composable
fun DownloadsOwnedBadge(modifier: Modifier = Modifier) {
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = stringResource(R.string.downloads_owned_badge),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** Title + artists lines of a download row/meta track. */
@Composable
fun DownloadsTrackText(
    metadata: DownloadTrackMetadata,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    owned: Boolean = false,
) {
    Column(modifier) {
        Text(
            text = metadata.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val artists = metadata.artists.joinToString(", ")
        val line =
            when {
                subtitle != null -> subtitle
                artists.isNotBlank() && metadata.durationMs > 0L -> "$artists • ${metadata.durationMs.asReadableDuration()}"
                artists.isNotBlank() -> artists
                metadata.durationMs > 0L -> metadata.durationMs.asReadableDuration()
                else -> ""
            }
        if (line.isNotBlank()) {
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (owned) {
            Spacer(Modifier.height(4.dp))
            DownloadsOwnedBadge()
        }
    }
}

/** Row action shared by search and detail tracks: download, queued ring with %, or in-library check. */
@Composable
fun DownloadsPresenceAction(
    metadata: DownloadTrackMetadata,
    presence: LibraryPresence,
    job: DownloadJob?,
    onDownload: () -> Unit,
    onCancel: (DownloadJob) -> Unit,
    onChooseVersion: (DownloadJob) -> Unit,
    onRetry: (DownloadJob) -> Unit,
) {
    val choiceJob = job?.takeIf { it.stage == DownloadStage.NeedsChoice }
    val failedJob = job?.takeIf { it.stage == DownloadStage.Failed }
    val activeJob = job?.takeIf { it.isDownloadsActive }
    when {
        choiceJob != null -> {
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button, onClick = { onChooseVersion(choiceJob) })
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

        presence == LibraryPresence.Present -> {
            val description = stringResource(R.string.downloads_in_library)
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Failed/cancelled jobs must never look active: a failed job offers
        // Retry; cancelled/finished jobs fall through to the download action.
        failedJob != null -> {
            AuroraIconButton(
                onClick = { onRetry(failedJob) },
                contentDescription = stringResource(R.string.downloads_retry),
                iconRes = R.drawable.ic_history_24dp,
                visualSize = 36.dp,
                contentColor = MaterialTheme.colorScheme.error,
            )
        }

        activeJob != null || (job == null && presence == LibraryPresence.Queued) -> {
            val progress = activeJob?.progress ?: 0f
            val percent = (progress * 100).toInt().coerceIn(0, 100)
            val cancelLabel = stringResource(R.string.downloads_cancel_action)
            Box(contentAlignment = Alignment.Center) {
                if (progress <= 0f) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        strokeWidth = 3.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    CircularProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.size(36.dp),
                        strokeWidth = 3.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = percent.toString(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.width(2.dp))
            if (activeJob != null) {
                AuroraIconButton(
                    onClick = { onCancel(activeJob) },
                    contentDescription = cancelLabel,
                    iconRes = R.drawable.ic_close_24dp,
                    visualSize = 32.dp,
                )
            }
        }

        else -> {
            AuroraIconButton(
                onClick = onDownload,
                contentDescription = stringResource(R.string.downloads_download_action, metadata.title),
                iconRes = R.drawable.ic_download_24dp,
                visualSize = 36.dp,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Lyrics-status chip of a Recent row. */
@Composable
fun DownloadsLyricsChip(status: LyricsStatus?) {
    if (status == null) return
    @StringRes val labelRes =
        when (status) {
            LyricsStatus.Synced -> R.string.downloads_lyrics_synced
            LyricsStatus.Unsynced -> R.string.downloads_lyrics_unsynced
            LyricsStatus.None -> R.string.downloads_lyrics_none
            LyricsStatus.ToFix -> R.string.downloads_lyrics_tofix
            LyricsStatus.Instrumental -> R.string.downloads_lyrics_instrumental
            LyricsStatus.Error -> R.string.downloads_lyrics_error
        }
    val healthy = status == LyricsStatus.Synced || status == LyricsStatus.Instrumental
    Row(
        modifier =
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(
                    if (healthy) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                ),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = stringResource(labelRes),
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** Human step text of a pipeline stage. */
@Composable
fun downloadsStageLabel(stage: DownloadStage): String =
    stringResource(
        when (stage) {
            DownloadStage.Queued -> R.string.downloads_stage_queued
            DownloadStage.Matching -> R.string.downloads_stage_matching
            DownloadStage.NeedsChoice -> R.string.downloads_stage_needs_choice
            DownloadStage.Downloading -> R.string.downloads_stage_downloading
            DownloadStage.Encoding -> R.string.downloads_stage_encoding
            DownloadStage.Tagging -> R.string.downloads_stage_tagging
            DownloadStage.Lyrics -> R.string.downloads_stage_lyrics
            DownloadStage.Verifying -> R.string.downloads_stage_verifying
            DownloadStage.Done -> R.string.downloads_stage_done
            DownloadStage.Skipped -> R.string.downloads_stage_skipped
            DownloadStage.Failed -> R.string.downloads_stage_failed
            DownloadStage.Cancelled -> R.string.downloads_stage_cancelled
        },
    )

/** Human label for a live wait state (offline/backoff/paused instead of a stale stage). */
@Composable
fun downloadsWaitingReasonLabel(reason: DownloadWaitReason): String =
    stringResource(
        when (reason) {
            DownloadWaitReason.Network -> R.string.downloads_stage_waiting_network
            DownloadWaitReason.Wifi -> R.string.downloads_stage_waiting_wifi
            DownloadWaitReason.Retry -> R.string.downloads_stage_waiting_retry
            DownloadWaitReason.Paused -> R.string.downloads_stage_paused
        },
    )

/** Status text of a job row: its wait reason when waiting, otherwise its pipeline stage. */
@Composable
fun downloadsJobStatusLabel(job: DownloadJob): String {
    val reason = job.waitingReason
    return if (reason != null) downloadsWaitingReasonLabel(reason) else downloadsStageLabel(job.stage)
}

/** Duration-difference label of a candidate against its track (`+3 s`, `-2 s`, same length). */
@Composable
fun downloadsDurationDiffText(
    candidate: YtCandidate,
    trackDurationMs: Long,
): String {
    val diffSeconds = downloadsDurationDiffLabel(candidate, trackDurationMs)
    return when {
        diffSeconds == 0 -> stringResource(R.string.downloads_duration_same)
        diffSeconds > 0 -> stringResource(R.string.downloads_duration_plus, diffSeconds)
        else -> stringResource(R.string.downloads_duration_minus, -diffSeconds)
    }
}

/** Small pill tag (Song/Video, score) of the choose-version sheet. */
@Composable
fun DownloadsTagChip(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 7.dp, vertical = 3.dp),
        maxLines = 1,
    )
}
