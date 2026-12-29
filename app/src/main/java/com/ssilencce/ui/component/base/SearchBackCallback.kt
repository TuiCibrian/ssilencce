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

import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.activity.OnBackPressedCallback
import androidx.core.content.getSystemService
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment

/**
 * Shared Back contract for search surfaces:
 * 1. hide the IME while it is visible,
 * 2. clear the active query,
 * 3. let the host screen handle Back (navigate up / dismiss the dialog).
 *
 * Screens kept in the back stack still own an enabled callback. They must not consume Back for a
 * search field the user cannot see, so a non-resumed fragment delegates to the next callback
 * instead.
 */
class SearchBackCallback(
    private val fragment: Fragment,
    private val fieldVisible: () -> Boolean = { true },
    private val imeVisible: () -> Boolean,
    private val hasQuery: () -> Boolean,
    private val clearQuery: () -> Unit,
    private val hideIme: () -> Unit,
) : OnBackPressedCallback(true) {
    override fun handleOnBackPressed() {
        if (!fragment.isResumed || !fieldVisible()) {
            delegate()
            return
        }
        if (imeVisible()) {
            hideIme()
            return
        }
        if (hasQuery()) {
            clearQuery()
            return
        }
        delegate()
    }

    private fun delegate() {
        isEnabled = false
        fragment.requireActivity().onBackPressedDispatcher.onBackPressed()
        val activity = fragment.activity
        if (fragment.isAdded && activity != null && !activity.isFinishing) {
            isEnabled = true
        }
    }
}

/** True while the software keyboard is visible for this view's window. */
fun View.isImeVisible(): Boolean =
    ViewCompat
        .getRootWindowInsets(this)
        ?.isVisible(WindowInsetsCompat.Type.ime()) == true

/**
 * Hides the software keyboard without touching the search query. Compose-backed fields keep
 * their internal focus until the host clears it through its own state; the IME itself is hidden
 * for both View and Compose inputs.
 */
fun View.hideIme() {
    context.getSystemService<InputMethodManager>()?.hideSoftInputFromWindow(windowToken, 0)
    clearFocus()
}
