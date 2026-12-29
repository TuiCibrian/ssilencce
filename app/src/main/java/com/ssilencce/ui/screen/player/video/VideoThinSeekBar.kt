package com.ssilencce.ui.screen.player.video

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssilencce.R
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.ui.component.compose.SeekCancelableSliderRow
import com.ssilencce.ui.component.compose.rememberSeekCancelState
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val THIN_SEEK_TOUCH_HEIGHT = 48.dp
private val THIN_SEEK_REST_HEIGHT = 2.dp
private val THIN_SEEK_ACTIVE_HEIGHT = 5.dp

/** Width of the bottom-left play/pause target plus the 8 dp row start padding. */
internal val VIDEO_THIN_SEEK_HIT_START = 56.dp

/**
 * Thin over-video progress bar shared by the hidden fullscreen-video bottom bar and the lyrics
 * Navigation bottom bar.
 *
 * At rest it is the same 2 dp white line. The invisible 48 dp touch area starts to the right of
 * the play/pause button ([hitStartPadding]) and covers the full track from there; taps and
 * horizontal drags preview the target time, grow the line slightly and seek once on release via
 * [onSeek] (callers pass `PlayerViewModel::seekTo`). Dragging up to the shared
 * "Release here to cancel" pill cancels the seek. All pointer events are consumed so the gesture
 * never reveals the video chrome, opens lyrics Navigation, drags the Now Playing sheet or changes
 * songs. Unknown duration (`duration <= 0`) or a disabled bar stays non-seekable and passes
 * touches through.
 */
@Composable
internal fun VideoThinSeekBar(
    progress: Long,
    duration: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    hitStartPadding: Dp = VIDEO_THIN_SEEK_HIT_START,
    onSeekingChanged: (Boolean) -> Unit = {},
) {
    val safeDuration = duration.coerceAtLeast(0L)
    val safeProgress = progress.coerceIn(0L, safeDuration)
    val seekable = enabled && safeDuration > 0L
    val cancelState = rememberSeekCancelState()
    var dragTargetMs by remember { mutableStateOf<Long?>(null) }
    var barWidthPx by remember { mutableIntStateOf(0) }
    var labelWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val hitStartPx = with(density) { hitStartPadding.toPx() }
    val currentDuration = rememberUpdatedState(safeDuration)
    val currentOnSeek = rememberUpdatedState(onSeek)
    val currentOnSeekingChanged = rememberUpdatedState(onSeekingChanged)
    val currentBarWidthPx = rememberUpdatedState(barWidthPx)
    val currentHitStartPx = rememberUpdatedState(hitStartPx)

    val activeTarget = dragTargetMs
    val shownProgress = (activeTarget ?: safeProgress).coerceIn(0L, safeDuration)
    val fraction =
        if (safeDuration > 0L) {
            (shownProgress.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    val lineHeight = if (activeTarget != null) THIN_SEEK_ACTIVE_HEIGHT else THIN_SEEK_REST_HEIGHT
    val seekDescription = stringResource(R.string.mini_player_seek_position)
    val stateTime = shownProgress.asReadableDuration()

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(THIN_SEEK_TOUCH_HEIGHT)
                .onSizeChanged { barWidthPx = it.width },
    ) {
        VideoThinProgressLine(
            progress = shownProgress,
            duration = safeDuration,
            lineHeight = lineHeight,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        if (seekable) {
            SeekCancelableSliderRow(
                state = cancelState,
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = hitStartPadding)
                        .height(THIN_SEEK_TOUCH_HEIGHT),
                pillCenterShift = hitStartPadding * -0.5f,
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                fun targetFor(
                                    x: Float,
                                    durationMs: Long,
                                ): Long {
                                    val width = currentBarWidthPx.value
                                    if (width <= 0 || durationMs <= 0L) return 0L
                                    val screenX = x + currentHitStartPx.value
                                    val targetFraction = (screenX / width.toFloat()).coerceIn(0f, 1f)
                                    return (targetFraction * durationMs.toFloat())
                                        .roundToLong()
                                        .coerceIn(0L, durationMs)
                                }

                                awaitEachGesture {
                                    var active = false
                                    try {
                                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                                        val pointerId = down.id
                                        var target = targetFor(down.position.x, currentDuration.value)
                                        dragTargetMs = target
                                        cancelState.onSeekStarted()
                                        active = true
                                        currentOnSeekingChanged.value(true)
                                        down.consume()
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                            val nextTarget = targetFor(change.position.x, currentDuration.value)
                                            if (nextTarget != target) {
                                                target = nextTarget
                                                dragTargetMs = nextTarget
                                            }
                                            val released = !change.pressed
                                            // Compose dispatches a system-cancelled gesture as an
                                            // already-consumed release, so only an unconsumed
                                            // release commits a seek.
                                            val cancelledBySystem = released && change.isConsumed
                                            change.consume()
                                            if (released) {
                                                val cancelled = cancelledBySystem || cancelState.consumeCancel()
                                                if (!cancelled) {
                                                    currentOnSeek.value(target)
                                                }
                                                break
                                            }
                                        }
                                    } finally {
                                        if (active) {
                                            cancelState.hide()
                                            cancelState.consumeCancel()
                                            dragTargetMs = null
                                            currentOnSeekingChanged.value(false)
                                        }
                                    }
                                }
                            },
                )
            }
        }
        if (activeTarget != null) {
            val labelOffsetX =
                (fraction * barWidthPx - labelWidthPx / 2f)
                    .coerceIn(0f, (barWidthPx - labelWidthPx).coerceAtLeast(0).toFloat())
                    .roundToInt()
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .offset { IntOffset(labelOffsetX, 0) }
                        .padding(bottom = THIN_SEEK_ACTIVE_HEIGHT + 4.dp)
                        .onSizeChanged { labelWidthPx = it.width }
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xE6101010))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeTarget.asReadableDuration(),
                    color = Color.White,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
        if (seekable) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = hitStartPadding)
                        .height(THIN_SEEK_TOUCH_HEIGHT)
                        .semantics {
                            contentDescription = seekDescription
                            stateDescription = stateTime
                            progressBarRangeInfo =
                                ProgressBarRangeInfo(
                                    current = shownProgress.toFloat(),
                                    range = 0f..safeDuration.toFloat(),
                                    steps = 0,
                                )
                            setProgress { target ->
                                val durationMs = currentDuration.value
                                if (durationMs <= 0L) {
                                    false
                                } else {
                                    val targetMs =
                                        target.roundToLong().coerceIn(0L, durationMs)
                                    currentOnSeek.value(targetMs)
                                    true
                                }
                            }
                        },
            )
        }
    }
}
