/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.queue

import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlin.math.abs
import kotlin.math.roundToInt

/** Settled, or dismissed toward one of the two horizontal ends. */
private enum class QueueSwipeValue { Settled, StartToEnd, EndToStart }

private const val SWIPE_POSITIONAL_THRESHOLD = .4f
private const val SWIPE_VELOCITY_THRESHOLD_DP = 1200
private const val SWIPE_RECOVERY_DELAY_MS = 150L

/**
 * Bidirectional swipe-to-remove wrapper for a queue row.
 *
 * The row only reports a removal once the drag passes [SWIPE_POSITIONAL_THRESHOLD] of its width or
 * reaches the velocity threshold and the settle animation finishes. It is snapped back to settled
 * right after reporting, so a recycled row can never be left stuck in a dismissed state. The caller
 * owns the per-row eligibility gate (lock, search, selection, active drag and a pending removal by
 * key).
 */
@Composable
internal fun QueueSwipeRow(
    rowKey: Any,
    enabled: Boolean,
    cornerRadius: Dp,
    onRemove: (startToEnd: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val canDismiss by rememberUpdatedState(enabled)
    val remove by rememberUpdatedState(onRemove)
    var rowWidth by remember { mutableIntStateOf(0) }

    val swipeState =
        remember(rowKey) {
            AnchoredDraggableState(
                initialValue = QueueSwipeValue.Settled,
                positionalThreshold = { distance -> distance * SWIPE_POSITIONAL_THRESHOLD },
                velocityThreshold = { with(density) { SWIPE_VELOCITY_THRESHOLD_DP.dp.toPx() } },
                snapAnimationSpec = tween(durationMillis = 220),
                decayAnimationSpec = exponentialDecay(),
            )
        }

    // confirmValueChange also fires while dragging past half of an anchor distance, so the removal
    // is requested only after the state has settled on a dismiss anchor (gesture finished). The
    // row normally leaves the composition as the queue updates; the delayed snap-back is a bounded
    // fallback that keeps a reused row visible if the removal is vetoed or lost.
    LaunchedEffect(swipeState) {
        snapshotFlow { swipeState.settledValue }
            .filter { it != QueueSwipeValue.Settled }
            .collect { value ->
                if (canDismiss) {
                    remove(value == QueueSwipeValue.StartToEnd)
                    delay(SWIPE_RECOVERY_DELAY_MS)
                }
                swipeState.snapTo(QueueSwipeValue.Settled)
            }
    }

    LaunchedEffect(swipeState, rowWidth, enabled) {
        val anchors =
            DraggableAnchors {
                QueueSwipeValue.Settled at 0f
                if (enabled && rowWidth > 0) {
                    QueueSwipeValue.StartToEnd at rowWidth.toFloat()
                    QueueSwipeValue.EndToStart at -rowWidth.toFloat()
                }
            }
        swipeState.updateAnchors(
            anchors,
            if (anchors.hasPositionFor(swipeState.currentValue)) {
                swipeState.currentValue
            } else {
                QueueSwipeValue.Settled
            },
        )
    }

    val colors = MaterialTheme.colorScheme
    val offset = swipeState.offset.takeUnless { it.isNaN() } ?: 0f
    val progress = if (rowWidth > 0) (offset / rowWidth).coerceIn(-1f, 1f) else 0f
    val revealed = abs(progress)
    val revealWidth = with(density) { abs(offset).toDp() }

    Box(
        modifier = modifier.onSizeChanged { rowWidth = it.width },
    ) {
        Box(Modifier.matchParentSize()) {
            if (revealed > 0f) {
                val revealingStart = progress > 0f
                Box(
                    modifier =
                        Modifier
                            .align(if (revealingStart) Alignment.CenterStart else Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(revealWidth)
                            .clip(
                                if (revealingStart) {
                                    RoundedCornerShape(topStart = cornerRadius, bottomStart = cornerRadius)
                                } else {
                                    RoundedCornerShape(topEnd = cornerRadius, bottomEnd = cornerRadius)
                                },
                            ).background(colors.errorContainer),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_remove_from_queue_24dp),
                        contentDescription = stringResource(R.string.remove_action),
                        modifier =
                            Modifier
                                .align(if (revealingStart) Alignment.CenterStart else Alignment.CenterEnd)
                                .padding(horizontal = 14.dp)
                                .size(22.dp)
                                .alpha(revealed),
                        tint = colors.error,
                    )
                }
            }
        }
        Box(
            modifier =
                Modifier
                    .offset { IntOffset(offset.roundToInt(), 0) }
                    .anchoredDraggable(
                        state = swipeState,
                        reverseDirection = false,
                        orientation = Orientation.Horizontal,
                        enabled = enabled,
                    ),
        ) {
            content()
        }
    }
}
