/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.component.base

import android.view.WindowManager
import androidx.fragment.app.DialogFragment

/**
 * Keeps dialog and sheet windows with text fields above the keyboard.
 *
 * These windows are not edge-to-edge, so resize mode shrinks the dialog content instead of
 * letting the IME cover the field and its confirm button. Call from `onStart`, after the dialog
 * window exists.
 */
fun DialogFragment.applyImeSafeWindow() {
    dialog?.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
}
