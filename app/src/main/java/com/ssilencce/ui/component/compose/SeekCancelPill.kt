package com.ssilencce.ui.component.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ssilencce.R
import com.ssilencce.ui.component.views.performSeekCancelFeedback
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * State shared by a Compose seek slider and [SeekCancelableSliderRow].
 *
 * The slider calls [onSeekStarted] on user value changes and checks [consumeCancel] in
 * `onValueChangeFinished`: when the pointer was released on the floating cancel pill, the finish
 * callback must skip seeking and only reset its preview state. Always call [hide] when the seek
 * gesture ends.
 */
@Stable
class SeekCancelState {
    internal var visible by mutableStateOf(false)
    internal var armed by mutableStateOf(false)
    internal var pillSize by mutableStateOf(IntSize.Zero)
    private var pendingCancel = false

    fun onSeekStarted() {
        visible = true
    }

    fun consumeCancel(): Boolean {
        val cancelled = pendingCancel
        pendingCancel = false
        return cancelled
    }

    fun hide() {
        visible = false
        armed = false
    }

    internal fun beginGesture() {
        pendingCancel = false
        armed = false
        visible = false
    }

    internal fun updateArmed(value: Boolean) {
        armed = value
    }

    internal fun setCancelPending() {
        pendingCancel = true
    }
}

@Composable
fun rememberSeekCancelState(): SeekCancelState = remember { SeekCancelState() }

/**
 * Wraps a seek slider row and draws the "Release here to cancel" pill just above it while a drag
 * is active. Pointer events are observed in the initial pass so the pill remains reachable even
 * though the slider itself owns the drag gesture; releasing over the armed pill sets
 * [SeekCancelState.consumeCancel], performs haptic feedback and announces the cancellation.
 */
@Composable
fun SeekCancelableSliderRow(
    state: SeekCancelState,
    modifier: Modifier = Modifier,
    pillCenterShift: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val cancelledText = stringResource(R.string.seek_cancelled)
    val currentCancelledText by rememberUpdatedState(cancelledText)
    val density = LocalDensity.current
    val overlapPx = with(density) { SEEK_CANCEL_OVERLAP.toPx() }
    val hitSlopPx = with(density) { SEEK_CANCEL_HIT_SLOP.toPx() }
    val centerShiftPx = with(density) { pillCenterShift.toPx() }
    var boxWidth by remember { mutableStateOf(0) }

    Box(
        modifier =
            modifier
                .onSizeChanged { boxWidth = it.width }
                .pointerInput(state, overlapPx, hitSlopPx, centerShiftPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        state.beginGesture()
                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                if (state.armed && state.visible) {
                                    state.setCancelPending()
                                    state.hide()
                                    view.performSeekCancelFeedback()
                                    view.announceForAccessibility(currentCancelledText)
                                }
                                break
                            }
                            if (!state.visible) {
                                state.updateArmed(false)
                                continue
                            }
                            val pill = state.pillSize
                            val position = change.position
                            val over =
                                pill.width > 0 &&
                                    pill.height > 0 &&
                                    position.y >= overlapPx - pill.height - hitSlopPx &&
                                    position.y <= overlapPx + hitSlopPx &&
                                    abs(position.x - (boxWidth / 2f + centerShiftPx)) <= pill.width / 2f + hitSlopPx
                            state.updateArmed(over)
                        }
                    }
                },
    ) {
        content()
        if (state.visible) {
            SeekCancelPill(state = state, overlapPx = overlapPx, centerShiftPx = centerShiftPx)
        }
    }
}

@Composable
private fun BoxScope.SeekCancelPill(
    state: SeekCancelState,
    overlapPx: Float,
    centerShiftPx: Float,
) {
    val armed = state.armed
    val shape = RoundedCornerShape(50)
    val background = if (armed) Color.White else Color(0xE6101010)
    val foreground = if (armed) Color(0xFF101010) else Color.White
    Row(
        modifier =
            Modifier
                .align(Alignment.TopCenter)
                .offset {
                    IntOffset(
                        centerShiftPx.roundToInt(),
                        (overlapPx - state.pillSize.height).roundToInt(),
                    )
                }.zIndex(1f)
                .onSizeChanged { state.pillSize = it }
                .clip(shape)
                .background(background)
                .border(1.dp, if (armed) Color.Transparent else Color.White.copy(alpha = .18f), shape)
                .padding(horizontal = 10.dp, vertical = 3.dp)
                .clearAndSetSemantics { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_close_24dp),
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = foreground,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.seek_release_to_cancel),
            color = foreground,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

private val SEEK_CANCEL_OVERLAP = 10.dp
private val SEEK_CANCEL_HIT_SLOP = 4.dp
