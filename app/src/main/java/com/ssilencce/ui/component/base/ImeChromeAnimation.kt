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

package com.ssilencce.ui.component.base

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsAnimationCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Frame-synchronised software-keyboard motion for the floating shell chrome.
 *
 * The platform dispatches the end state of the IME once, before the keyboard animation starts, and
 * reports the intermediate values only to a [WindowInsetsAnimationCompat.Callback]. Consumers that
 * reacted to that single dispatch with their own tween (the mini-player peek and the pinned bottom
 * search field) started on different frames and finished after the keyboard, which left the field
 * under the IME for a moment and showed a second animation once the keyboard had settled.
 *
 * This driver turns the system animation into one per-frame IME height. The shell positions the
 * mini player and notifies the search-field hosts from that same value on every frame, so both
 * travel with the keyboard on open and on close and no local animation runs afterwards.
 */
class ImeChromeAnimation(
    private val root: View,
    private val onStart: () -> Unit,
    private val onFrame: (imeBottom: Int) -> Unit,
    private val onEnd: () -> Unit,
) {
    private var installed = false

    /** Installs the single window animation callback that feeds the floating chrome. */
    fun start() {
        if (installed) return
        installed = true
        ViewCompat.setWindowInsetsAnimationCallback(root, callback)
    }

    /** Removes the callback; the shell calls this on destroy so the window stops posting frames. */
    fun stop() {
        if (!installed) return
        installed = false
        ViewCompat.setWindowInsetsAnimationCallback(root, null)
    }

    private val callback =
        object : WindowInsetsAnimationCompat.Callback(WindowInsetsAnimationCompat.Callback.DISPATCH_MODE_STOP) {
            override fun onStart(
                animation: WindowInsetsAnimationCompat,
                bounds: WindowInsetsAnimationCompat.BoundsCompat,
            ): WindowInsetsAnimationCompat.BoundsCompat {
                if (animation.isIme()) onStart()
                return bounds
            }

            override fun onProgress(
                insets: WindowInsetsCompat,
                runningAnimations: MutableList<WindowInsetsAnimationCompat>,
            ): WindowInsetsCompat {
                // One progress callback per frame covers every running type; only the IME is ours.
                if (runningAnimations.none { it.isIme() }) return insets
                onFrame(insets.getInsets(WindowInsetsCompat.Type.ime()).bottom)
                return insets
            }

            override fun onEnd(animation: WindowInsetsAnimationCompat) {
                if (animation.isIme()) onEnd()
            }
        }

    private fun WindowInsetsAnimationCompat.isIme(): Boolean = typeMask and WindowInsetsCompat.Type.ime() != 0
}

/**
 * Keeps a pinned bottom search field on the shell's frame-synchronised IME height.
 *
 * The listener is removed when [this] view is detached, so fragment views cannot keep a stale
 * listener in the activity after the screen is gone.
 */
fun View.bindImeChromeFrames(
    activity: AbsSlidingMusicPanelActivity,
    onFrame: (imeBottom: Int) -> Unit,
) {
    val listener: (Int) -> Unit = onFrame
    activity.addImeChromeFrameListener(listener)
    addOnAttachStateChangeListener(
        object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) = Unit

            override fun onViewDetachedFromWindow(view: View) {
                activity.removeImeChromeFrameListener(listener)
                view.removeOnAttachStateChangeListener(this)
            }
        },
    )
}
