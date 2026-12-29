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

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.RecyclerView
import com.ssilencce.core.model.LibraryMargin
import com.ssilencce.extensions.dp

/**
 * Single source of truth for the bottom space reserved by the floating shell chrome.
 *
 * The stack from the window bottom is: system navigation bar, navigation/More row, optional
 * bottom search field, optional mini player. The mini-player LiveData already carries the
 * animated mini player plus the search accessory when it is visible; the synchronous
 * [AbsSlidingMusicPanelActivity.navigationHeightWithInsets] carries the navigation row and the
 * system bar. Content must clear all of it plus a comfortable tap margin.
 */
object FloatingChromePadding {
    /** Minimum gap between the last item and the floating chrome. */
    const val EXTRA_SPACE_DP = 16

    /** Height of the legacy View quick-search field plus its gaps, when it floats alone. */
    const val LEGACY_SEARCH_ACCESSORY_DP = 56

    /**
     * Bottom padding for a scrollable content view hosted by the sliding shell.
     *
     * @param navigationHeightWithInsets synchronous navigation/More height including the system
     *   navigation-bar inset.
     * @param margin current animated mini-player stack. Its `margin` contains the mini player and
     *   the search accessory whenever the player is visible.
     * @param searchAccessoryHeight height of the pinned bottom search field, or 0 when the current
     *   destination has none. It is only added when the mini player is not already carrying it.
     * @param imeBottomInset current software-keyboard height, or 0 while it is hidden. Focused search
     *   surfaces use it so the last row can scroll above the keyboard and the pinned field.
     * @param imeClearance height of the pinned field plus its gap, added on top of
     *   [imeBottomInset]; ignored while the keyboard is hidden.
     */
    fun contentBottomPadding(
        resources: Resources,
        navigationHeightWithInsets: Int,
        margin: LibraryMargin?,
        searchAccessoryHeight: Int,
        searchAccessoryCarriedByMiniPlayer: Boolean = true,
        extraBottomPadding: Int = 0,
        imeBottomInset: Int = 0,
        imeClearance: Int = 0,
    ): Int {
        val miniPlayerAndAccessory = margin?.margin ?: 0
        val accessoryIncluded = miniPlayerAndAccessory > 0 && searchAccessoryCarriedByMiniPlayer
        val searchField = if (accessoryIncluded) 0 else searchAccessoryHeight
        val chrome =
            navigationHeightWithInsets +
                miniPlayerAndAccessory +
                searchField +
                extraBottomPadding +
                EXTRA_SPACE_DP.dp(resources)
        val ime =
            if (imeBottomInset > 0) {
                imeBottomInset + imeClearance + extraBottomPadding + EXTRA_SPACE_DP.dp(resources)
            } else {
                0
            }
        return maxOf(chrome, ime)
    }

    /**
     * Applies [contentBottomPadding] to a RecyclerView while preserving its other paddings.
     * `clipToPadding` stays disabled so the final row can scroll fully clear of the chrome.
     */
    fun applyToContent(
        recyclerView: RecyclerView,
        resources: Resources,
        navigationHeightWithInsets: Int,
        margin: LibraryMargin?,
        searchAccessoryHeight: Int,
        searchAccessoryCarriedByMiniPlayer: Boolean = true,
        extraBottomPadding: Int = 0,
        imeBottomInset: Int = 0,
        imeClearance: Int = 0,
    ) {
        recyclerView.clipToPadding = false
        recyclerView.updatePadding(
            bottom =
                contentBottomPadding(
                    resources = resources,
                    navigationHeightWithInsets = navigationHeightWithInsets,
                    margin = margin,
                    searchAccessoryHeight = searchAccessoryHeight,
                    searchAccessoryCarriedByMiniPlayer = searchAccessoryCarriedByMiniPlayer,
                    extraBottomPadding = extraBottomPadding,
                    imeBottomInset = imeBottomInset,
                    imeClearance = imeClearance,
                ),
        )
    }

    /**
     * Applies the navigation-bar inset plus the shared tap margin to a RecyclerView that lives in
     * a dialog or sheet window, where the shell navigation surface is not part of the layout.
     */
    fun applyToModal(
        recyclerView: RecyclerView,
        resources: Resources,
    ) {
        recyclerView.clipToPadding = false
        ViewCompat.setOnApplyWindowInsetsListener(recyclerView) { view, insets ->
            val navigationBar = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            view.updatePadding(bottom = navigationBar + EXTRA_SPACE_DP.dp(resources))
            insets
        }
        ViewCompat.requestApplyInsets(recyclerView)
    }
}

/** Finds the shell activity that owns the floating navigation and mini player. */
tailrec fun Context.findSlidingMusicPanelActivity(): AbsSlidingMusicPanelActivity? =
    when (this) {
        is AbsSlidingMusicPanelActivity -> this
        is ContextWrapper -> baseContext.findSlidingMusicPanelActivity()
        else -> null
    }
