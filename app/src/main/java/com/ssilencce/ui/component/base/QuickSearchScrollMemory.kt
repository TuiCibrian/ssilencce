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

import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Keeps the list position the user had before an inline quick search.
 *
 * Filtering swaps the adapter data set in place, which clamps the list to the end of the filtered
 * rows. Clearing the query then has nothing left to restore from, so the origin is captured when
 * the first character is typed and re-applied once the unfiltered data set is back.
 */
class QuickSearchScrollMemory(
    private val recyclerView: () -> RecyclerView?,
) {
    private var origin: IntArray? = null

    /** Call around every query change with the previous and the new "has query" state. */
    fun onQueryTransition(
        wasSearching: Boolean,
        isSearching: Boolean,
    ) {
        when {
            !wasSearching && isSearching -> remember()
            wasSearching && !isSearching -> restore()
        }
    }

    /** Drops the saved origin when the hosting view goes away. */
    fun clear() {
        origin = null
    }

    private fun remember() {
        val list = recyclerView() ?: return
        val manager = list.layoutManager as? LinearLayoutManager ?: return
        val position = manager.findFirstVisibleItemPosition()
        if (position == RecyclerView.NO_POSITION) return
        val view = manager.findViewByPosition(position) ?: return
        // View.top is in RecyclerView coordinates, while scrollToPositionWithOffset (and the
        // layout manager anchor) measures from the padded content start. The Aurora header
        // reserves its height as top padding, so saving the raw top and restoring it as an
        // offset adds that padding a second time.
        //
        // The anchor coordinate also includes the item's margins: the layout managers lay out
        // the item's bounding box and then subtract the margins, while getDecoratedTop only
        // removes the decoration insets. Remove the top margin as well, otherwise a grid card
        // with a root margin is pushed down by that margin on every restore cycle.
        val topMargin = (view.layoutParams as? RecyclerView.LayoutParams)?.topMargin ?: 0
        val offset = manager.getDecoratedTop(view) - topMargin - list.paddingTop
        origin = intArrayOf(position, offset)
    }

    private fun restore() {
        val saved = origin ?: return
        origin = null
        val list = recyclerView() ?: return
        // The owner has already published the unfiltered rows; post so RecyclerView can consume
        // the pending position on the layout pass scheduled by notifyDataSetChanged.
        list.post {
            val manager = list.layoutManager as? LinearLayoutManager ?: return@post
            val itemCount = list.adapter?.itemCount ?: 0
            if (saved[0] < itemCount) {
                manager.scrollToPositionWithOffset(saved[0], saved[1])
            }
        }
    }
}
