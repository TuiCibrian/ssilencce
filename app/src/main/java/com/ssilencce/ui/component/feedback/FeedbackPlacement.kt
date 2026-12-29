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

package com.ssilencce.ui.component.feedback

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import java.util.WeakHashMap

/** Gap between the snackbar and the topmost visible bottom chrome. */
internal const val FEEDBACK_GAP_DP = 8

/**
 * Window-scoped registry of bottom-chrome top edges. Every anchor reports its top edge in window
 * coordinates; the feedback host of that window floats [FEEDBACK_GAP_DP] above the topmost
 * (smallest top coordinate) anchor, so nested chrome stacks (mini player above search pill, Locate
 * pill above both, sheet action row above sheet bottom) resolve without per-screen host copies.
 *
 * The map is snapshot-state backed and read during placement, so anchor movement (tween,
 * keyboard frame, drag, scroll) repositions the snackbar without recomposing screens.
 */
internal object FeedbackChromeAnchors {
    private class WindowAnchors {
        val tops = mutableStateMapOf<Any, Float>()
    }

    private val windows = WeakHashMap<View, WindowAnchors>()

    @Synchronized
    private fun windowFor(root: View): WindowAnchors = windows.getOrPut(root) { WindowAnchors() }

    fun update(
        root: View,
        key: Any,
        topWindowPx: Float,
    ) {
        val window = windowFor(root)
        if (window.tops[key] != topWindowPx) {
            window.tops[key] = topWindowPx
        }
    }

    fun clear(
        root: View,
        key: Any,
    ) {
        windowFor(root).tops.remove(key)
    }

    /** Reads all anchors of [root]; call from a layout/placement scope to invalidate that phase. */
    fun topEdgePx(root: View): Float? = windowFor(root).tops.values.minOrNull()
}

/**
 * Marks a Compose element as bottom chrome that feedback must stay above. The anchor is removed
 * when the element leaves composition or [enabled] turns false (collapsed/hidden chrome).
 */
@Composable
fun Modifier.feedbackBottomChromeAnchor(enabled: Boolean = true): Modifier {
    val key = remember { Any() }
    val view = LocalView.current
    val rootView = view.rootView
    DisposableEffect(rootView, enabled) {
        if (!enabled) FeedbackChromeAnchors.clear(rootView, key)
        onDispose { FeedbackChromeAnchors.clear(rootView, key) }
    }
    if (!enabled) return this
    return this.onGloballyPositioned { coordinates ->
        FeedbackChromeAnchors.update(rootView, key, coordinates.boundsInWindow().top)
    }
}

/**
 * View-system counterpart of [feedbackBottomChromeAnchor] for XML bottom bars/FABs. Tracks the
 * view's window top through layout passes until the returned detach lambda runs or the view leaves
 * its window.
 */
internal fun attachViewFeedbackAnchor(view: View): () -> Unit {
    val key = Any()
    val rootView = view.rootView

    fun update() {
        if (!view.isAttachedToWindow) {
            FeedbackChromeAnchors.clear(rootView, key)
            return
        }
        val location = IntArray(2)
        view.getLocationInWindow(location)
        FeedbackChromeAnchors.update(rootView, key, location[1].toFloat())
    }

    val layoutListener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> update() }
    val attachListener =
        object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = update()

            override fun onViewDetachedFromWindow(v: View) {
                FeedbackChromeAnchors.clear(rootView, key)
            }
        }
    view.addOnLayoutChangeListener(layoutListener)
    view.addOnAttachStateChangeListener(attachListener)
    if (view.isAttachedToWindow) update() else view.post { if (view.isAttachedToWindow) update() }
    return {
        view.removeOnLayoutChangeListener(layoutListener)
        view.removeOnAttachStateChangeListener(attachListener)
        FeedbackChromeAnchors.clear(rootView, key)
    }
}
