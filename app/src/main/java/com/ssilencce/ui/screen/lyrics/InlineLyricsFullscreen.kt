package com.ssilencce.ui.screen.lyrics

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.core.model.PaletteColor
import com.ssilencce.core.model.lyrics.LyricsViewSettings
import com.ssilencce.core.model.theme.NowPlayingScreen
import com.ssilencce.core.palette.PlayerBackgroundColor
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.isPowerSaveMode
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.ui.component.compose.aurora.rememberAuroraMotionScale
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.util.ANIMATE_PLAYER_CONTROL
import com.ssilencce.util.Preferences

/**
 * Fullscreen lyrics hosted inside the Now Playing player view. It covers the cover area and the
 * player chrome with the cover-tinted backdrop while keeping progress and transport at the bottom.
 * Pressing the collapse button again (or system back) returns to the normal player.
 */
@Composable
fun PlayerLyricsFullscreenOverlay(
    playerViewModel: PlayerViewModel,
    lyricsViewModel: LyricsViewModel,
    coverColor: PaletteColor?,
    navigationHeightPx: Int,
    onClose: () -> Unit,
    onEditClick: (Song) -> Unit,
    onSyncClick: (Song) -> Unit,
) {
    SsilencceTheme {
        val fullscreen by playerViewModel.lyricsFullscreen.collectAsStateWithLifecycle()
        if (fullscreen) {
            FullscreenLyricsSurface(
                playerViewModel = playerViewModel,
                lyricsViewModel = lyricsViewModel,
                coverColor = coverColor,
                navigationHeightPx = navigationHeightPx,
                onClose = onClose,
                onEditClick = onEditClick,
                onSyncClick = onSyncClick,
            )
        }
    }
}

@Composable
private fun FullscreenLyricsSurface(
    playerViewModel: PlayerViewModel,
    lyricsViewModel: LyricsViewModel,
    coverColor: PaletteColor?,
    navigationHeightPx: Int,
    onClose: () -> Unit,
    onEditClick: (Song) -> Unit,
    onSyncClick: (Song) -> Unit,
) {
    val context = LocalContext.current
    val isPowerSaveMode = context.isPowerSaveMode()
    val animateDecorations =
        !Preferences.isAuroraAppearance ||
            rememberAuroraMotionScale(true, ANIMATE_PLAYER_CONTROL) > 0f
    val settings by lyricsViewModel.fullLyricsViewSettings.collectAsStateWithLifecycle()
    val navigationHeight = with(LocalDensity.current) { navigationHeightPx.toDp() }
    val backdrop = rememberLyricsBackdrop(coverColor)
    val rootHandlesInsets =
        !Preferences.isAuroraAppearance &&
            Preferences.nowPlayingScreen != NowPlayingScreen.Gradient &&
            Preferences.nowPlayingScreen != NowPlayingScreen.FullCover

    Box(modifier = Modifier.fillMaxSize().background(backdrop)) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = navigationHeight),
        ) {
            InlineLyricsLayer(
                lyricsViewModel = lyricsViewModel,
                playerViewModel = playerViewModel,
                layout = InlineLyricsLayout.Fullscreen,
                settings = settings,
                contentColor = Color.White,
                isPowerSaveMode = isPowerSaveMode,
                animateDecorations = animateDecorations,
                inactiveTextAlpha = .62f,
                onEditClick = onEditClick,
                onSyncClick = onSyncClick,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
            )
            FullscreenLyricsTransport(
                playerViewModel = playerViewModel,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .feedbackBottomChromeAnchor()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        LyricsTopControls(
            lyricsViewModel = lyricsViewModel,
            playerViewModel = playerViewModel,
            layout = InlineLyricsLayout.Fullscreen,
            onEditClick = onEditClick,
            onSyncClick = onSyncClick,
            onToggleFullscreen = { playerViewModel.setLyricsFullscreen(false) },
            onClose = onClose,
            iconShadow = false,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .lyricsTopControlsInsets(applyWindowInsets = !rootHandlesInsets),
        )
    }
}

@Composable
private fun FullscreenLyricsTransport(
    playerViewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
) {
    val progress by playerViewModel.progressFlow.collectAsStateWithLifecycle()
    val duration by playerViewModel.durationFlow.collectAsStateWithLifecycle()
    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
    var seek by remember { mutableStateOf<Float?>(null) }
    val total = duration.coerceAtLeast(1L)
    val displayedProgress = seek ?: progress.coerceAtLeast(0L).toFloat().coerceAtMost(total.toFloat())
    val playPauseDescription = stringResource(if (isPlaying) R.string.action_pause else R.string.action_play)
    val sliderColor = if (Preferences.isAuroraAppearance) MaterialTheme.colorScheme.primary else Color.White

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = displayedProgress.toLong().asReadableDuration(),
                color = AuroraDesign.secondary,
                fontSize = 12.sp,
                modifier = Modifier.width(48.dp),
                textAlign = TextAlign.Start,
            )
            Slider(
                value = displayedProgress,
                onValueChange = { seek = it },
                onValueChangeFinished = {
                    seek?.let { playerViewModel.seekTo(it.toLong()) }
                    seek = null
                },
                valueRange = 0f..total.toFloat(),
                enabled = duration > 0,
                modifier = Modifier.weight(1f),
                colors =
                    SliderDefaults.colors(
                        thumbColor = sliderColor,
                        activeTrackColor = sliderColor,
                        inactiveTrackColor = Color.White.copy(alpha = .24f),
                    ),
            )
            Text(
                text = duration.coerceAtLeast(0L).asReadableDuration(),
                color = AuroraDesign.secondary,
                fontSize = 12.sp,
                modifier = Modifier.width(48.dp),
                textAlign = TextAlign.End,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            IconButton(
                onClick = playerViewModel::seekToPrevious,
                modifier = Modifier.size(AuroraDesign.floatingCircleSize),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_previous_24dp),
                    contentDescription = stringResource(R.string.action_previous),
                    modifier = Modifier.size(30.dp),
                    tint = AuroraDesign.foreground,
                )
            }
            Box(
                modifier =
                    Modifier
                        .padding(horizontal = 20.dp)
                        .size(AuroraDesign.floatingCircleSize)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = playerViewModel::togglePlayPause)
                        .semantics { contentDescription = playPauseDescription },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(if (isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = Color.White,
                )
            }
            IconButton(
                onClick = playerViewModel::seekToNext,
                modifier = Modifier.size(AuroraDesign.floatingCircleSize),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_next_24dp),
                    contentDescription = stringResource(R.string.action_next),
                    modifier = Modifier.size(30.dp),
                    tint = AuroraDesign.foreground,
                )
            }
        }
    }
}

@Composable
private fun rememberLyricsBackdrop(coverColor: PaletteColor?): Brush {
    val target = remember(coverColor) { backdropBase(coverColor?.backgroundColor) }
    val base by animateColorAsState(
        targetValue = target,
        animationSpec = tween(650),
        label = "lyricsBackdrop",
    )
    return remember(base) {
        Brush.verticalGradient(
            0f to base,
            0.55f to lerp(Color.Black, base, .6f),
            1f to Color(0xFF060606),
        )
    }
}

private fun backdropBase(argb: Int?): Color {
    if (argb == null) return Color(0xFF1A1A1A)
    val color = Color(argb)
    val factor = (MAX_TOP_LUMINANCE / color.luminance().coerceAtLeast(.0001f)).coerceAtMost(1f)
    return lerp(Color.Black, color, factor)
}

private const val MAX_TOP_LUMINANCE = PlayerBackgroundColor.MAX_BACKGROUND_LUMINANCE
