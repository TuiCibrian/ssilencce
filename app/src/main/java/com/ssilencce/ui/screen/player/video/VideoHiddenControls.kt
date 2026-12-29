package com.ssilencce.ui.screen.player.video

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.screen.player.aurora.songVideoIconShadow

/**
 * Shared 48 dp play/pause control of the lyrics navigation bottom bar and the hidden
 * fullscreen-video chrome.
 */
@Composable
internal fun VideoPlaybackToggleButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val description = stringResource(if (isPlaying) R.string.action_pause else R.string.action_play)
    Box(
        modifier =
            modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp),
            contentDescription = null,
            modifier = Modifier.size(28.dp).songVideoIconShadow(),
            tint = Color.White,
        )
    }
}

/**
 * Hidden fullscreen-video chrome bottom bar: the persistent bottom-left play/pause button,
 * the optional "Title - Artist" line and the 2 dp thin progress line. Matches the geometry of
 * the lyrics navigation bottom bar. The progress line is the shared seekable thin bar: touches to
 * the right of the play/pause button over its 48 dp area preview and seek on release without
 * revealing the chrome.
 */
@Composable
internal fun VideoHiddenBottomBar(
    playerViewModel: PlayerViewModel,
    title: String,
    artist: String,
    showTitle: Boolean,
    enabled: Boolean,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
    onSeekingChanged: (Boolean) -> Unit = {},
) {
    val progress by playerViewModel.progressFlow.collectAsStateWithLifecycle()
    val duration by playerViewModel.durationFlow.collectAsStateWithLifecycle()
    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (enabled) Modifier else Modifier.clearAndSetSemantics { }),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VideoPlaybackToggleButton(
                    isPlaying = isPlaying,
                    onClick = onTogglePlayPause,
                    enabled = enabled,
                )
                if (showTitle) {
                    VideoHiddenTitle(
                        title = title,
                        artist = artist,
                        modifier = Modifier.weight(1f).padding(start = 4.dp, end = 12.dp),
                    )
                }
            }
            Spacer(Modifier.fillMaxWidth().height(2.dp))
        }
        VideoThinSeekBar(
            progress = progress.coerceAtLeast(0L),
            duration = duration.coerceAtLeast(0L),
            onSeek = playerViewModel::seekTo,
            enabled = enabled,
            onSeekingChanged = onSeekingChanged,
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
        )
    }
}
