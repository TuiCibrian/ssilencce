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

import android.graphics.Rect
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Window-level software-keyboard metrics.
 *
 * The IME inset is consumed per view: a child earlier in the activity (for example a
 * `fitsSystemWindows` app bar) can consume the insets before the floating chrome below it is
 * dispatched, so the mini-player sheet and the pinned bottom search field see a zero IME height
 * while the keyboard is fully up. The window's root insets are not part of that dispatch chain, so
 * they keep the real keyboard inset for every child of the window.
 */
object ImeInsets {
    /**
     * Current bottom IME inset of [view]'s window, or 0 while the keyboard is hidden.
     *
     * Some platform versions keep the IME source visible while reporting a zero inset (the window
     * is resized instead of receiving the keyboard as an inset). In that case the visible display
     * frame still ends at the keyboard top, which is used as the fallback height.
     */
    fun bottom(view: View): Int {
        val insets = ViewCompat.getRootWindowInsets(view) ?: return 0
        if (!insets.isVisible(WindowInsetsCompat.Type.ime())) return 0
        val bottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        if (bottom > 0) return bottom
        val frame = Rect()
        view.getWindowVisibleDisplayFrame(frame)
        return (view.rootView.height - frame.bottom).coerceAtLeast(0)
    }
}
