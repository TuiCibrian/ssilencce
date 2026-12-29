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

import android.content.res.Resources
import android.os.Bundle
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.LiveData
import androidx.recyclerview.widget.RecyclerView
import com.ssilencce.R
import com.ssilencce.core.model.LibraryMargin
import com.ssilencce.extensions.dp
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.resources.animateBottomMargin
import com.ssilencce.extensions.resources.setBottomMarginNow
import com.ssilencce.ui.component.compose.QuickSearchBar
import com.ssilencce.ui.component.feedback.attachViewFeedbackAnchor
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.util.Preferences

/**
 * Hosts the shared Compose [QuickSearchBar] inside a View-based detail screen. The fragment owns
 * the durable query and filtering; this host mirrors it and applies the shared floating-chrome
 * list padding, the IME-aware bar margin and the three-step search Back contract.
 */
class QuickSearchHost(
    private val fragment: Fragment,
    private val bar: ComposeView,
    private val recyclerView: RecyclerView,
    private val miniPlayerMargin: LiveData<LibraryMargin>,
    private val barMargin: LiveData<LibraryMargin>,
    private val navigationHeightProvider: () -> Int,
    private val queryProvider: () -> String,
    private val onQueryChanged: (String) -> Unit,
) {
    private val miniPlayerView: View? by lazy { fragment.activity?.findViewById(R.id.mini_player_container) }
    private val resetRevision = mutableIntStateOf(0)
    private val scrollMemory = QuickSearchScrollMemory { recyclerView }
    private var feedbackAnchorDetach: (() -> Unit)? = null

    private val searchActivity: AbsSlidingMusicPanelActivity?
        get() = fragment.activity as? AbsSlidingMusicPanelActivity

    val query: String
        get() = queryProvider()

    fun showsNoMatch(
        sourceCount: Int,
        visibleCount: Int,
    ): Boolean = QuickSearchPolicy.isNoMatch(query, sourceCount, visibleCount)

    fun setup() {
        bar.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        bar.isVisible = true
        feedbackAnchorDetach?.invoke()
        feedbackAnchorDetach = attachViewFeedbackAnchor(bar)
        if (Preferences.isAuroraAppearance) {
            // The shared QuickSearchBar owns the 12 dp horizontal screen margin; the host only
            // pins it vertically (8 dp above the navigation bar) with no extra bottom padding.
            bar.setPaddingRelative(0, bar.paddingTop, 0, 0)
        }
        // The field and the shell mini player read the same frame-synchronised IME height, so a
        // focused field rides the keyboard animation instead of tweening after it settles.
        searchActivity?.let { activity ->
            bar.bindImeChromeFrames(activity) { imeBottom ->
                applyBarMargin(imeBottom, animate = false)
            }
        }
        // Place the field before its first layout so the first frame already sits at the
        // target instead of animating in from the inflated margin.
        applyBarMargin(searchActivity?.imeChromeBottomInset ?: 0, animate = false)
        bar.setContent {
            SsilencceTheme {
                // The reset revision re-seeds the field after Back clears the search.
                val revision = resetRevision.intValue
                var text by remember(revision) { mutableStateOf(queryProvider()) }
                QuickSearchBar(
                    query = text,
                    onQueryChange = { value ->
                        text = value
                        dispatchQuery(value)
                    },
                )
            }
        }
        fragment.requireActivity().onBackPressedDispatcher.addCallback(
            fragment.viewLifecycleOwner,
            SearchBackCallback(
                fragment = fragment,
                fieldVisible = { searchActivity?.isSearchSurfaceVisible ?: true },
                imeVisible = { bar.isImeVisible() },
                hasQuery = { queryProvider().isNotEmpty() },
                clearQuery = {
                    dispatchQuery("")
                    resetRevision.intValue++
                },
                hideIme = { bar.hideIme() },
            ),
        )
        miniPlayerMargin.observe(fragment.viewLifecycleOwner) {
            applyMargins()
        }
        barMargin.observe(fragment.viewLifecycleOwner) {
            applyMargins()
        }
        bar.doOnLayout {
            applyMargins()
            applyBarMargin(searchActivity?.imeChromeBottomInset ?: 0, animate = false)
        }
        fragment.viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            // Re-read the target when the More row, the window insets or the keyboard change.
            snapshotFlow { if (canUseHost()) searchFieldBottomInset() else null }.collect { inset ->
                if (inset == null) return@collect
                applyMargins()
                val activity = currentSearchActivity() ?: return@collect
                // Keyboard frames move the field from the frame source. Only a keyboard-hidden
                // change (navigation/More row) keeps the shared shell glide.
                if (activity.imeBottomInset == 0) {
                    applyBarMargin(0, animate = Preferences.isAuroraAppearance)
                }
            }
        }
        if (queryProvider().isNotBlank()) {
            onQueryChanged(queryProvider())
        }
    }

    /**
     * Single entry point for the query: remembers the list position before the first filtered
     * rows replace the full list and restores it when the query is cleared through Back or the
     * field's clear action.
     */
    private fun dispatchQuery(value: String) {
        val wasSearching = queryProvider().isNotEmpty()
        val isSearching = value.isNotEmpty()
        scrollMemory.onQueryTransition(wasSearching, isSearching)
        onQueryChanged(value)
    }

    /**
     * The host fragment can be detached or have its view destroyed while a posted margin runnable,
     * a LiveData observer or an IME frame listener is still in flight. Never touch the fragment's
     * activity/resources through [Fragment.requireActivity] in those callbacks.
     */
    private fun canUseHost(): Boolean = fragment.isAdded && fragment.activity != null && fragment.view != null

    private fun currentSearchActivity(): AbsSlidingMusicPanelActivity? = if (canUseHost()) fragment.activity as? AbsSlidingMusicPanelActivity else null

    /**
     * Re-read both margins after layout: the navigation height can still be 0 when the activity
     * first publishes the FAB margin, and no later emission is guaranteed.
     */
    private fun applyMargins() {
        bar.post {
            if (!canUseHost() || bar.parent == null) return@post
            val activity = currentSearchActivity() ?: return@post
            val resources = bar.resources
            val imeBottom = activity.imeBottomInset
            if (!Preferences.isAuroraAppearance && imeBottom == 0) {
                // Legacy keeps the field stacked above the mini player while no keyboard is up;
                // the frame source owns it as soon as the keyboard appears.
                bar.setBottomMarginNow(legacyBarTarget(resources))
            }
            val searchAccessoryHeight =
                if (Preferences.isAuroraAppearance) {
                    SEARCH_ACCESSORY_HEIGHT_DP.dp(resources)
                } else {
                    FloatingChromePadding.LEGACY_SEARCH_ACCESSORY_DP.dp(resources)
                }
            FloatingChromePadding.applyToContent(
                recyclerView = recyclerView,
                resources = resources,
                navigationHeightWithInsets = navigationHeightProvider(),
                margin = miniPlayerMargin.value,
                searchAccessoryHeight = searchAccessoryHeight,
                searchAccessoryCarriedByMiniPlayer = Preferences.isAuroraAppearance,
                imeBottomInset = imeBottom,
                imeClearance = if (imeBottom > 0) searchAccessoryHeight else 0,
            )
        }
    }

    /**
     * Pins the field above [imeBottom] (frame-synchronised keyboard height) or the navigation
     * row. Direct writes cancel a running navigation tween, so the field travels on the same
     * frame as the mini-player peek; [animate] keeps the shared 260 ms shell motion for a
     * keyboard-hidden navigation/More row change.
     */
    private fun applyBarMargin(
        imeBottom: Int,
        animate: Boolean,
    ) {
        if (!canUseHost()) return
        val resources = bar.resources
        val aurora = Preferences.isAuroraAppearance
        val navigationHeight = navigationHeightProvider()
        val target =
            when {
                aurora -> navigationSearchBarMargin(resources, maxOf(navigationHeight, imeBottom))
                imeBottom > 0 -> maxOf(legacyBarTarget(resources, navigationHeight), navigationSearchBarMargin(resources, imeBottom))
                else -> legacyBarTarget(resources, navigationHeight)
            }
        if (animate) bar.animateBottomMargin(target) else bar.setBottomMarginNow(target)
    }

    /**
     * Legacy stack: the highest of the mini-player/FAB margins, the measured mini-player position
     * and the navigation height, all expressed in this host's coordinate space.
     */
    private fun legacyBarTarget(
        resources: Resources,
        navigationHeight: Int = navigationHeightProvider(),
    ): Int {
        val miniPlayer = miniPlayerView
        val parentView = bar.parent as? View
        val miniPlayerMarginPx =
            if (miniPlayer != null && parentView != null && miniPlayer.isShown) {
                val miniLocation = IntArray(2)
                val parentLocation = IntArray(2)
                miniPlayer.getLocationOnScreen(miniLocation)
                parentView.getLocationOnScreen(parentLocation)
                parentView.height -
                    (miniLocation[1] - parentLocation[1]) +
                    8.dp(resources)
            } else {
                0
            }
        return maxOf(
            barMargin.value?.totalMarginWithNavigation ?: 0,
            miniPlayerMargin.value?.totalMarginWithNavigation ?: 0,
            miniPlayerMarginPx,
            navigationHeight,
        )
    }

    private fun searchFieldBottomInset(): Int =
        if (!canUseHost()) {
            0
        } else {
            maxOf(navigationHeightProvider(), currentSearchActivity()?.imeBottomInset ?: 0)
        }

    /**
     * Aims the Aurora search field at [navigationHeight] plus an 8 dp gap, expressed against this
     * host's real content bottom. [AbsSlidingMusicPanelActivity.navigationHeightWithInsets] is
     * measured from the window bottom, while this host may already consume the system-bar bottom
     * inset as padding, so comparing the host content bottom with the navigation surface top keeps
     * the same 8 dp gap in either coordinate space. Before the first layout the detail host spans
     * the window content, so the synchronous navigation height already matches this space.
     */
    private fun navigationSearchBarMargin(
        resources: Resources,
        searchBottomInset: Int = searchFieldBottomInset(),
    ): Int {
        val gap = 8.dp(resources)
        val host = bar.parent as? View
        if (host == null || host.height == 0) {
            // Before the first layout the host spans the window content, so the window-space
            // target already matches this space.
            return searchBottomInset + gap
        }
        val hostLocation = IntArray(2)
        host.getLocationInWindow(hostLocation)
        val hostContentBottom = hostLocation[1] + host.height - host.paddingBottom
        val searchTop = bar.rootView.height - searchBottomInset
        return (hostContentBottom - searchTop + gap).coerceAtLeast(gap)
    }

    private companion object {
        const val SEARCH_ACCESSORY_HEIGHT_DP = 64
    }
}

/** Shared saved-state key, matching the existing top-level quick-search fragments. */
object QuickSearchState {
    const val KEY = "quick_search_query"

    fun restore(savedInstanceState: Bundle?): String = savedInstanceState?.getString(KEY).orEmpty()

    fun save(
        outState: Bundle,
        query: String,
    ) {
        outState.putString(KEY, query)
    }
}
