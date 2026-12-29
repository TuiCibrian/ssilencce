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

import com.ssilencce.data.model.QueueSong
import com.ssilencce.playback.QueueBatchMovePolicy
import kotlin.math.ceil

/** Bounds of one rendered queue row in LazyColumn viewport coordinates. */
internal data class QueueDragRow(
    val key: Pair<Long, Int>,
    val top: Float,
    val bottom: Float,
)

/** Request to reveal the dropped queue row after the compact-drag rows expand back. */
internal data class QueueDropReveal(
    val token: Int,
    val key: Pair<Long, Int>,
    /**
     * Displayed row-key order at the moment of a block drop. The move is published
     * asynchronously, so the reveal waits (bounded) for the order to change from this snapshot
     * before resolving [key]'s new slot.
     */
    val originOrder: List<Pair<Long, Int>> = emptyList(),
)

/**
 * Vertical offset that keeps a picked row centered under the touch point when it switches from
 * the full row layout to the compact drag row. [rowTop], [rowBottom] and [pointerY] are in
 * LazyColumn viewport coordinates (LazyListItemInfo offsets are relative to the content start and
 * omit the list's top content padding). [pointerY] is the viewport Y the compact row should be
 * anchored to before the drag detector applies its own first slop-crossing offset; [compactHandleCenterPx]
 * is the compact row handle center from the row top.
 */
internal fun compactDragGrabCompensationPx(
    rowTop: Float,
    rowBottom: Float,
    pointerY: Float,
    compactHandleCenterPx: Float,
): Float {
    val anchorY = if (pointerY.isFinite()) pointerY else (rowTop + rowBottom) / 2f
    return (anchorY - rowTop) - compactHandleCenterPx
}

/**
 * Total height reduction of the visible queue rows above [anchorKey] when they animate from
 * their current full height to the compact drag height. While the list scrolls backward by this
 * amount over the same transition, the picked row keeps its viewport slot and the surrounding
 * rows compact around the finger instead of shifting the content underneath it.
 */
internal fun compactDragAnchorShiftPx(
    queueRows: List<QueueDragRow>,
    anchorKey: Pair<Long, Int>,
    compactRowHeightPx: Float,
): Float {
    val anchor = queueRows.firstOrNull { it.key == anchorKey } ?: return 0f
    var shift = 0f
    for (row in queueRows) {
        if (row.top >= anchor.top) continue
        val height = row.bottom - row.top
        shift += (height - compactRowHeightPx).coerceAtLeast(0f)
    }
    return shift
}

/**
 * Viewport Y of the grabbed row's top while a block drag is active. The selected block is pinned
 * under the pointer by the drag delta and the compact grab compensation, so neither compaction nor
 * edge auto-scroll moves it visually. Unlike the in-list row slots, this position stays valid when
 * the rows' layout slots scroll out of composition and are disposed by the lazy list.
 */
internal fun blockDragAnchorVisualTopPx(
    anchorInitialTopPx: Float,
    dragDeltaYPx: Float,
    grabExtraPx: Float,
): Float = anchorInitialTopPx + dragDeltaYPx + grabExtraPx

/**
 * Relative Y offset of another selected row from the grabbed row's visual top in the floating
 * block-drag preview. Rows keep their compact pitch and relative order while the block moves.
 */
internal fun blockDragPreviewOffsetPx(
    indexDelta: Int,
    compactRowHeightPx: Float,
): Float = indexDelta * compactRowHeightPx

/**
 * Maximum absolute displayed-row distance from the grabbed row whose selected rows can still be
 * visible in a viewport of [viewportHeightPx] when the overlay block follows the finger. Bounds
 * the floating preview composition on long queues while covering the screen above and below the
 * anchor.
 */
internal fun blockDragPreviewRowDistance(
    viewportHeightPx: Float,
    compactRowHeightPx: Float,
): Int {
    if (viewportHeightPx <= 0f || compactRowHeightPx <= 0f) return 0
    return ceil(viewportHeightPx / compactRowHeightPx).toInt() + 2
}

/**
 * Shared edge auto-scroll curve for queue drags.
 *
 * Proximity rises linearly from 0 at the edge-zone boundary to 1 at the viewport edge; the hold
 * multiplier grows from 1 to [MAX_HOLD_MULTIPLIER] while the finger stays inside the edge zone,
 * independently of the list length. The reorderable library already applies proximity to its
 * scroller, so its custom pixel-per-second provider only adds the hold multiplier there.
 */
internal object QueueEdgeAutoScrollPolicy {
    /** Height of the edge zone (dp) used by the block-drag loop and the hold tracker. */
    const val EDGE_ZONE_DP = 64f

    /** Block-drag scroll speed at the very edge before hold acceleration (dp/s). */
    const val BLOCK_DRAG_BASE_SPEED_DP_PER_SECOND = 420f

    /** Time (ms) inside the edge zone to reach the maximum hold multiplier. */
    const val HOLD_RAMP_MS = 1200L

    /** Maximum multiplier applied on top of proximity after a continuous edge hold. */
    const val MAX_HOLD_MULTIPLIER = 6f

    fun proximity(
        distancePx: Float,
        edgeZonePx: Float,
    ): Float {
        if (edgeZonePx <= 0f) return 0f
        return (1f - (distancePx / edgeZonePx)).coerceIn(0f, 1f)
    }

    fun holdMultiplier(holdMs: Long): Float {
        val ramp = (holdMs.coerceAtLeast(0L).toFloat() / HOLD_RAMP_MS.toFloat()).coerceIn(0f, 1f)
        return 1f + ramp * (MAX_HOLD_MULTIPLIER - 1f)
    }

    fun speedPxPerSecond(
        baseSpeedPxPerSecond: Float,
        distancePx: Float,
        edgeZonePx: Float,
        holdMs: Long,
    ): Float = baseSpeedPxPerSecond * proximity(distancePx, edgeZonePx) * holdMultiplier(holdMs)
}

/**
 * Tracks how long the pointer has been held inside one edge zone for the reorderable single-row
 * scroller. The tracker is read on every scroller loop tick and updated from the pointer samples;
 * it is not Compose state on purpose so the animation loop never recomposes the screen.
 */
internal class QueueEdgeHoldTracker {
    private var direction = 0
    private var holdStartMs = 0L

    fun update(
        edgeDirection: Int,
        nowMs: Long,
    ) {
        if (edgeDirection == 0) {
            direction = 0
            holdStartMs = 0L
        } else if (edgeDirection != direction) {
            direction = edgeDirection
            holdStartMs = nowMs
        }
    }

    fun reset() {
        direction = 0
        holdStartMs = 0L
    }

    fun multiplier(nowMs: Long): Float {
        if (direction == 0) return 1f
        return QueueEdgeAutoScrollPolicy.holdMultiplier(nowMs - holdStartMs)
    }
}

internal fun findBlockDropTarget(
    playQueue: List<QueueSong>,
    selectedKeys: Set<Pair<Long, Int>>,
    rows: List<QueueDragRow>,
    draggedCenterY: Float,
): Int? {
    val targetKey = rows.firstOrNull { draggedCenterY in it.top..it.bottom }?.key ?: return null
    val targetIndex = playQueue.indexOfFirst { it.key == targetKey }
    if (targetIndex < 0) return null
    val selectedIndices =
        playQueue.withIndex().filter { it.value.key in selectedKeys }.map { it.index }
    return targetIndex.takeUnless {
        QueueBatchMovePolicy.isDropInsideSelection(selectedIndices, it)
    }
}

/**
 * Resolves the final index of the dragged row from the stationary row under the finger at
 * release, not from the number of swaps the reorderable library managed to apply.
 *
 * Fast drags can cross several rows between two pointer samples and a release can happen in the
 * same frame as the last move; the mirrored preview then lags behind the finger and committing its
 * index lands short of the drop. The rows that do not move keep their relative order, so the
 * stationary row under the finger names the slot the dragged row is being dropped into; its index
 * in [originOrder] is the final position (remove + insert semantics: before a row above, after a
 * row below). The dragged row is drawn translated under the finger, so when the finger sits over
 * its own layout slot the visible preview index is already correct.
 *
 * [rows] are the current layout slots in viewport coordinates and [pointerY] is the release
 * position in the same viewport. A release above the first row targets the first slot; a release
 * below the last visible row (floating chrome or empty space) targets the last visible slot.
 */
internal fun resolveQueueDropIndex(
    originOrder: List<Pair<Long, Int>>,
    previewOrder: List<Pair<Long, Int>>,
    draggedKey: Pair<Long, Int>,
    rows: List<QueueDragRow>,
    pointerY: Float,
): Int? {
    val fromIndex = originOrder.indexOf(draggedKey)
    val currentIndex = previewOrder.indexOf(draggedKey)
    if (fromIndex < 0 || currentIndex < 0) return null
    if (rows.isEmpty() || pointerY.isNaN()) return currentIndex
    val target =
        rows.firstOrNull { pointerY >= it.top && pointerY < it.bottom }
            ?: if (pointerY < rows.first().top) rows.first() else rows.last()
    if (target.key == draggedKey) return currentIndex
    return originOrder.indexOf(target.key).takeIf { it >= 0 } ?: currentIndex
}
