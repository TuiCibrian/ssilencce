/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.component.compose.container

import android.view.View
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.unit.dp
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.google.android.material.bottomsheet.BottomSheetBehavior
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Share of the sheet height that a slow drag must cross before the sheet is dismissed. */
private const val DISMISS_HEIGHT_FRACTION = 0.3f

/** Downward velocity that dismisses the sheet regardless of the dragged distance. */
private val DISMISS_VELOCITY = 1000.dp

/**
 * Drag-to-dismiss support for a sheet rendered by the platform
 * [com.google.android.material.bottomsheet.BottomSheetDialogFragment] host.
 *
 * The platform [BottomSheetBehavior] ignores drags over Compose content once the ComposeView is a
 * nested scrolling child (which the Compose/View bridge below makes it), so a sheet could only be
 * dragged by overscrolling a list. This wrapper closes both gaps for every sheet:
 * - it installs the Compose/View nested-scroll bridge once, so an inner list scrolls first and
 *   passes the leftover overscroll to the platform behavior (which drags the sheet), and
 * - it adds a Compose vertical drag fallback for gestures that start on the sheet header, clickable
 *   rows or other non-scrollable content, translating the sheet container and dismissing it past
 *   the threshold or with a downward flick.
 */
@Composable
fun SheetSwipeToDismiss(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val hostView = remember(view) { mutableStateOf(view.findSheetHostView()) }
    val dismissVelocity = with(LocalDensity.current) { DISMISS_VELOCITY.toPx() }
    val currentDismissRequest by rememberUpdatedState(onDismissRequest)
    val driver =
        remember(scope, view, dismissVelocity) {
            SheetSwipeDriver(
                scope = scope,
                dismissVelocityPx = dismissVelocity,
                onDismiss = { currentDismissRequest() },
                onOffsetChanged = { offset ->
                    val host = hostView.value ?: view.findSheetHostView()?.also { hostView.value = it }
                    host?.translationY = offset
                },
            )
        }
    val dragState = rememberDraggableState { delta -> driver.drag(delta) }
    val nestedScrollInterop = rememberNestedScrollInteropConnection()

    DisposableEffect(view, driver) {
        onDispose {
            driver.cancel()
            hostView.value?.translationY = 0f
        }
    }

    Box(
        modifier =
            modifier
                .onSizeChanged { size ->
                    driver.onHeightChanged(size.height)
                    if (hostView.value == null) hostView.value = view.findSheetHostView()
                }.nestedScroll(nestedScrollInterop)
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity -> driver.settle(velocity) },
                ),
    ) {
        content()
    }
}

/**
 * Tracks the sheet translation while a drag is in progress and runs the settle animation that
 * either returns the sheet to its resting place or dismisses it.
 */
private class SheetSwipeDriver(
    private val scope: CoroutineScope,
    private val dismissVelocityPx: Float,
    private val onDismiss: () -> Unit,
    private val onOffsetChanged: (Float) -> Unit,
) {
    private var heightPx = 0f
    private var offset = 0f
    private var dragging = false
    private var settleJob: Job? = null

    fun onHeightChanged(height: Int) {
        if (height > 0) heightPx = height.toFloat()
    }

    fun drag(delta: Float) {
        if (!dragging) {
            dragging = true
            settleJob?.cancel()
        }
        setOffset((offset + delta).coerceIn(0f, heightPx))
    }

    fun settle(velocity: Float) {
        if (!dragging) return
        dragging = false
        settleJob?.cancel()
        if (offset <= 0f) {
            setOffset(0f)
            return
        }
        val dismiss = offset > heightPx * DISMISS_HEIGHT_FRACTION || velocity > dismissVelocityPx
        settleJob =
            scope.launch {
                val target = if (dismiss) heightPx.coerceAtLeast(offset) else 0f
                animate(
                    initialValue = offset,
                    targetValue = target,
                    animationSpec = tween(durationMillis = if (dismiss) 180 else 240),
                ) { value, _ ->
                    setOffset(value)
                }
                if (dismiss) onDismiss()
            }
    }

    fun cancel() {
        settleJob?.cancel()
        dragging = false
    }

    private fun setOffset(value: Float) {
        if (offset == value) return
        offset = value
        onOffsetChanged(value)
    }
}

/** Finds the platform bottom-sheet container that owns this sheet content. */
private fun View.findSheetHostView(): View? {
    var current: View? = this
    while (current != null) {
        val params = current.layoutParams
        if (params is CoordinatorLayout.LayoutParams && params.behavior is BottomSheetBehavior<*>) {
            return current
        }
        current = current.parent as? View
    }
    return null
}
