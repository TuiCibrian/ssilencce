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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.ssilencce.R
import com.ssilencce.core.model.download.DownloadJob
import com.ssilencce.core.model.download.YtCandidate
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.ui.component.compose.AuroraIconButton
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.container.AuroraSheet
import com.ssilencce.ui.component.compose.modalBottomPadding
import com.ssilencce.ui.component.feedback.AuroraFeedback
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PREVIEW_DURATION_MS = 15_000L

/**
 * Screen 4: choose the audio version of a low-confidence match. Candidates are
 * radio rows (Song/Video tag, duration diff, score) with a 15-second preview
 * played by a dedicated ExoPlayer that never requests audio focus, so the main
 * player is not ducked or interrupted beyond the caller's pause hook.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsChooseVersionSheet(
    state: DownloadsUiState,
    job: DownloadJob,
    viewModel: DownloadsViewModel,
    onPauseForPreview: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val player =
        remember(context.applicationContext) {
            ExoPlayer.Builder(context.applicationContext).build()
        }
    var playingVideoId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(player) {
        val listener =
            object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        playingVideoId = null
                        player.pause()
                        player.seekTo(0)
                    }
                }
            }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(playingVideoId) {
        val videoId = playingVideoId ?: return@LaunchedEffect
        delay(PREVIEW_DURATION_MS)
        if (playingVideoId == videoId) {
            player.pause()
            player.seekTo(0)
            playingVideoId = null
        }
    }

    fun togglePreview(candidate: YtCandidate) {
        if (playingVideoId == candidate.videoId) {
            player.pause()
            player.seekTo(0)
            playingVideoId = null
            return
        }
        scope.launch {
            val url = viewModel.previewUrl(candidate.videoId)
            if (url.isNullOrBlank()) {
                AuroraFeedback.show(R.string.downloads_preview_failed)
                return@launch
            }
            onPauseForPreview()
            player.setMediaItem(MediaItem.fromUri(url))
            player.seekTo(0)
            player.prepare()
            player.play()
            playingVideoId = candidate.videoId
        }
    }

    AuroraSheet(
        onDismissRequest = viewModel::dismissChoice,
        title = stringResource(R.string.downloads_choose_version_title),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = modalBottomPadding()),
        ) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = job.metadata.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val artists = job.metadata.artists.joinToString(", ")
                if (artists.isNotBlank()) {
                    Text(
                        text = artists,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            when {
                state.choiceLoading -> {
                    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        AuroraLoadingIndicator(size = 36.dp)
                    }
                }

                state.choiceMatch == null || state.choiceMatch.candidates.isEmpty() -> {
                    Text(
                        text = stringResource(R.string.downloads_no_candidates),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }

                else -> {
                    state.choiceMatch.candidates.forEach { candidate ->
                        DownloadsCandidateRow(
                            candidate = candidate,
                            trackDurationMs = job.metadata.durationMs,
                            selected = state.choiceSelectedVideoId == candidate.videoId,
                            previewing = playingVideoId == candidate.videoId,
                            onSelect = { viewModel.onChoiceSelected(candidate.videoId) },
                            onPreview = { togglePreview(candidate) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Column(Modifier.padding(horizontal = 20.dp)) {
                OutlinedTextField(
                    value = state.choicePasteUrl,
                    onValueChange = viewModel::onChoicePasteUrlChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.downloads_paste_youtube_hint)) },
                    singleLine = true,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        onClick = viewModel::confirmChoiceUrl,
                        enabled = state.choicePasteUrl.isNotBlank(),
                    ) {
                        Text(stringResource(R.string.downloads_use_link))
                    }
                }
            }

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .feedbackBottomChromeAnchor()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = viewModel::skipChoice) {
                    Text(stringResource(R.string.downloads_skip))
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = viewModel::confirmChoice,
                    enabled = state.choiceSelectedVideoId != null,
                ) {
                    Text(stringResource(R.string.downloads_download_this))
                }
            }
        }
    }
}

@Composable
private fun DownloadsCandidateRow(
    candidate: YtCandidate,
    trackDurationMs: Long,
    selected: Boolean,
    previewing: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (selected) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        Color.Transparent
                    },
                ).selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(6.dp))
        DownloadsCover(model = candidate.thumbnailUrl, sizeDp = 52)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = candidate.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val channelLine =
                listOfNotNull(
                    candidate.channel?.takeIf { it.isNotBlank() },
                    candidate.durationMs.takeIf { it > 0L }?.asReadableDuration(),
                ).joinToString(" • ")
            if (channelLine.isNotBlank()) {
                Text(
                    text = channelLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DownloadsTagChip(
                    text =
                        stringResource(
                            if (candidate.isSong) R.string.downloads_song_tag else R.string.downloads_video_tag,
                        ),
                )
                DownloadsTagChip(text = downloadsDurationDiffText(candidate, trackDurationMs))
                DownloadsTagChip(text = stringResource(R.string.downloads_score, (candidate.score.coerceIn(0f, 1f) * 100).toInt()))
            }
        }
        AuroraIconButton(
            onClick = onPreview,
            contentDescription =
                stringResource(if (previewing) R.string.downloads_preview_stop else R.string.downloads_preview),
            iconRes = if (previewing) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp,
            visualSize = 40.dp,
            contentColor = MaterialTheme.colorScheme.primary,
        )
    }
}
