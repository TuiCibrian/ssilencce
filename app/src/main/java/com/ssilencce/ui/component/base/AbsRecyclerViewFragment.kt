/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

import android.content.SharedPreferences
import android.content.res.Resources
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.annotation.StringRes
import androidx.appcompat.widget.Toolbar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.core.view.ViewCompat
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ssilencce.R
import com.ssilencce.databinding.FragmentMainRecyclerBinding
import com.ssilencce.extensions.dp
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.resources.animateBottomMargin
import com.ssilencce.extensions.resources.createFastScroller
import com.ssilencce.extensions.resources.setBottomMarginNow
import com.ssilencce.extensions.setSupportActionBar
import com.ssilencce.extensions.topLevelTransition
import com.ssilencce.ui.IScrollHelper
import com.ssilencce.ui.adapters.PlayAllHeaderAdapter
import com.ssilencce.ui.component.compose.QuickSearchBar
import com.ssilencce.ui.component.compose.library.LibraryPlayAllHeaderSpec
import com.ssilencce.ui.component.feedback.attachViewFeedbackAnchor
import com.ssilencce.ui.dialogs.playlists.ImportPlaylistDialog
import com.ssilencce.ui.screen.MainActivity
import com.ssilencce.ui.theme.AuroraPlayAllHeaderFade
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.util.Preferences
import me.zhanghai.android.fastscroll.FastScroller
import org.koin.android.ext.android.inject

abstract class AbsRecyclerViewFragment<A : RecyclerView.Adapter<*>, LM : RecyclerView.LayoutManager> :
    AbsMainActivityFragment(R.layout.fragment_main_recycler),
    IScrollHelper {
    private var _binding: FragmentMainRecyclerBinding? = null
    private val binding get() = _binding!!

    protected var adapter: A? = null
    protected var layoutManager: LM? = null
    private var playAllHeaderAdapter: PlayAllHeaderAdapter? = null
    private var playAllConcatAdapter: ConcatAdapter? = null
    private var playAllHeaderFade: AuroraPlayAllHeaderFade? = null
    private var quickSearchResetRevision by mutableIntStateOf(0)
    private var quickSearchFeedbackAnchorDetach: (() -> Unit)? = null
    private val quickSearchScrollMemory by lazy {
        QuickSearchScrollMemory { _binding?.recyclerView }
    }

    val toolbar: Toolbar get() = binding.appBarLayout.toolbar

    abstract val titleRes: Int

    /** True on lists that host the play-all header (Songs, Albums). */
    protected open val supportsPlayAllHeader: Boolean get() = false

    /** True on lists whose play-all row scrolls under the fixed Aurora header (Songs/Albums/Folders). */
    protected open val fadesPlayAllHeader: Boolean get() = supportsPlayAllHeader

    /** Current header content; null hides the row (for example while a search has no results). */
    protected open val playAllHeaderSpec: LibraryPlayAllHeaderSpec? get() = null

    /** Re-reads [playAllHeaderSpec] after a dataset or saved-mode change. */
    protected fun refreshPlayAllHeader() {
        playAllHeaderAdapter?.submit(playAllHeaderSpec)
        refreshPlayAllHeaderFade()
    }

    /** Re-applies the scroll treatment after the owner replaces its header content. */
    protected fun refreshPlayAllHeaderFade() {
        playAllHeaderFade?.refresh()
    }

    protected val sharedPreferences: SharedPreferences by inject()

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        applyWindowInsetsFromView(view)

        _binding = FragmentMainRecyclerBinding.bind(view)

        topLevelTransition(view)
        setSupportActionBar(toolbar)

        initLayoutManager()
        initAdapter()
        checkForMargins()
        setUpRecyclerView()
        (this as? QuickSearchable)?.let { quickSearchable ->
            savedInstanceState?.getString(STATE_QUICK_SEARCH)?.let { quickSearchable.quickSearchQuery = it }
        }
        setupQuickSearch()
        setupSearchBackHandling()
        setupToolbar()

        libraryViewModel.getMiniPlayerMargin().observe(viewLifecycleOwner) {
            applyContentBottomPadding()
            val host = attachedHostActivity() ?: return@observe
            if (this is QuickSearchable && !Preferences.isAuroraAppearance) {
                // The legacy field is stacked above the mini player; re-read its base margin.
                applyQuickSearchBarMargin(host.imeChromeBottomInset, animate = false)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            // Insets, the More row and the IME change this target without changing the library
            // margins. The keyboard only moves the pinned field and adds scroll room; it never
            // reflows the background list.
            snapshotFlow {
                val host = attachedHostActivity()
                if (host != null && _binding != null) host.searchFieldBottomInset else null
            }.collect { inset ->
                if (inset == null) return@collect
                val host = attachedHostActivity() ?: return@collect
                applyContentBottomPadding()
                // Keyboard frames move the field from the frame source. Only a keyboard-hidden
                // change (navigation/More row) keeps the shared shell glide.
                if (this@AbsRecyclerViewFragment is QuickSearchable && host.imeBottomInset == 0) {
                    applyQuickSearchBarMargin(0, animate = Preferences.isAuroraAppearance)
                }
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            snapshotFlow {
                val host = attachedHostActivity()
                if (host != null && _binding != null) host.imeBottomInset else null
            }.collect { inset ->
                if (inset != null) applyContentBottomPadding()
            }
        }
    }

    /** Null while detached or after the fragment view has been destroyed. */
    private fun attachedHostActivity(): MainActivity? = if (isAdded && view != null) activity as? MainActivity else null

    private fun legacyQuickSearchBaseMargin(): Int = libraryViewModel.getMiniPlayerMargin().value?.totalMarginWithNavigation ?: 0

    private fun setupSearchBackHandling() {
        val quickSearchable = this as? QuickSearchable ?: return
        val callback =
            SearchBackCallback(
                fragment = this,
                fieldVisible = { attachedHostActivity()?.isSearchSurfaceVisible ?: true },
                imeVisible = { _binding?.quickSearchBar?.isImeVisible() ?: false },
                hasQuery = { quickSearchable.quickSearchQuery.isNotEmpty() },
                clearQuery = {
                    applyQuickSearchQuery("")
                    quickSearchResetRevision++
                },
                hideIme = { _binding?.quickSearchBar?.hideIme() },
            )
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)
    }

    /**
     * Single entry point for the quick-search query. The scroll memory captures the list position
     * before the first filtered rows replace the full list, and restores it when the query is
     * cleared through Back or the field's clear action.
     */
    private fun applyQuickSearchQuery(value: String) {
        val quickSearchable = this as? QuickSearchable ?: return
        val wasSearching = quickSearchable.quickSearchQuery.isNotEmpty()
        val isSearching = value.isNotEmpty()
        quickSearchScrollMemory.onQueryTransition(wasSearching, isSearching)
        quickSearchable.quickSearchQuery = value
        quickSearchable.onQuickSearch(value)
    }

    /**
     * Base bottom padding owned by the list itself (grid layouts keep their item margins).
     * The shared helper adds the floating chrome, navigation inset and 16 dp clearance.
     */
    protected open val contentBottomPaddingBase: Int
        get() = 0

    protected fun applyContentBottomPadding() {
        val binding = _binding ?: return
        val host = attachedHostActivity() ?: return
        val resources = binding.root.resources
        val quickSearchable = this is QuickSearchable
        val searchAccessoryHeight =
            if (quickSearchable) {
                if (Preferences.isAuroraAppearance) {
                    host.bottomSearchAccessoryHeight
                } else {
                    FloatingChromePadding.LEGACY_SEARCH_ACCESSORY_DP.dp(resources)
                }
            } else {
                0
            }
        val imeBottomInset = if (quickSearchable) host.imeBottomInset else 0
        FloatingChromePadding.applyToContent(
            recyclerView = binding.recyclerView,
            resources = resources,
            navigationHeightWithInsets = host.navigationHeightWithInsets,
            margin = libraryViewModel.getMiniPlayerMargin().value,
            searchAccessoryHeight = searchAccessoryHeight,
            searchAccessoryCarriedByMiniPlayer = Preferences.isAuroraAppearance,
            extraBottomPadding = contentBottomPaddingBase,
            imeBottomInset = imeBottomInset,
            imeClearance = if (imeBottomInset > 0) searchAccessoryHeight else 0,
        )
    }

    private fun setupToolbar() {
        toolbar.setNavigationOnClickListener {
            findNavController().navigate(R.id.nav_search)
        }
        val appName = resources.getString(titleRes)
        binding.appBarLayout.title = appName
    }

    private fun setUpRecyclerView() {
        binding.recyclerView.layoutManager = layoutManager
        setupRecyclerAdapter()
        createFastScroller(binding.recyclerView)
        if (fadesPlayAllHeader && Preferences.isAuroraAppearance) {
            playAllHeaderFade =
                AuroraPlayAllHeaderFade(binding.recyclerView) {
                    binding.recyclerView.findViewHolderForAdapterPosition(0)?.itemView
                }.also { it.install() }
        }
    }

    /**
     * Installs the content adapter, preceded by the play-all header when this list supports it.
     * The header adapter always exists on supporting lists so it can appear/disappear as the
     * dataset changes without recreating the RecyclerView adapter.
     */
    private fun setupRecyclerAdapter() {
        val contentAdapter = adapter ?: return
        playAllHeaderAdapter =
            if (supportsPlayAllHeader) {
                PlayAllHeaderAdapter().apply { submit(playAllHeaderSpec) }
            } else {
                null
            }
        playAllConcatAdapter = playAllHeaderAdapter?.let { header -> ConcatAdapter(header, contentAdapter) }
        binding.recyclerView.adapter = playAllConcatAdapter ?: contentAdapter
        installHeaderSpanSizeLookup()
    }

    private fun installHeaderSpanSizeLookup() {
        val grid = layoutManager as? GridLayoutManager ?: return
        val concat = playAllConcatAdapter ?: return
        val header = playAllHeaderAdapter ?: return
        grid.spanSizeLookup =
            object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int {
                    val wrapped = concat.getWrappedAdapterAndPosition(position).first
                    return if (wrapped === header) grid.spanCount else 1
                }
            }
    }

    private fun setupQuickSearch() {
        val quickSearchable = this as? QuickSearchable ?: return
        val host = attachedHostActivity() ?: return
        binding.quickSearchBar.isVisible = true
        quickSearchFeedbackAnchorDetach?.invoke()
        quickSearchFeedbackAnchorDetach = attachViewFeedbackAnchor(binding.quickSearchBar)
        if (Preferences.isAuroraAppearance) {
            // The shared QuickSearchBar owns the 12 dp horizontal screen margin and the pill's
            // height; the host only pins it vertically (8 dp above the navigation bar) with no
            // extra bottom padding.
            binding.quickSearchBar.setPaddingRelative(0, binding.quickSearchBar.paddingTop, 0, 0)
        }
        // The field shares the shell's frame-synchronised IME height with the mini player: both
        // are written on every keyboard animation frame, so no local tween can lag behind.
        binding.quickSearchBar.bindImeChromeFrames(host) { imeBottom ->
            applyQuickSearchBarMargin(imeBottom, animate = false)
        }
        applyQuickSearchBarMargin(host.imeChromeBottomInset, animate = false)
        binding.quickSearchBar.doOnLayout {
            // The host's own insets settle with the first layout; re-read the margin once the real
            // content bounds exist so the initial placement already matches the target.
            val currentHost = attachedHostActivity() ?: return@doOnLayout
            applyQuickSearchBarMargin(currentHost.imeChromeBottomInset, animate = false)
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.quickSearchBar) { _, insets ->
            if (Preferences.isAuroraAppearance) {
                // The host applies its inset space during dispatch; re-read the target here so a
                // late inset change cannot leave the field on an old margin.
                attachedHostActivity()?.let { currentHost ->
                    applyQuickSearchBarMargin(currentHost.imeChromeBottomInset, animate = false)
                }
            }
            insets
        }
        binding.quickSearchBar.setContent {
            SsilencceTheme {
                // The fragment owns the durable query; Compose mirrors it while the view exists.
                // The reset revision re-seeds the field after Back clears the search.
                val resetRevision = quickSearchResetRevision
                var query by remember(resetRevision) { mutableStateOf(quickSearchable.quickSearchQuery) }
                QuickSearchBar(
                    query = query,
                    onQueryChange = {
                        query = it
                        applyQuickSearchQuery(it)
                    },
                )
            }
        }
        if (quickSearchable.quickSearchQuery.isNotBlank()) {
            quickSearchable.onQuickSearch(quickSearchable.quickSearchQuery)
        }
    }

    /**
     * Pins the field above the keyboard ([imeBottom], a frame value) or the navigation row.
     * Direct writes cancel a running navigation tween and keep the field on the same frame as the
     * mini-player peek; [animate] keeps the shared 260 ms shell motion for a keyboard-hidden
     * navigation/More row change.
     */
    private fun applyQuickSearchBarMargin(
        imeBottom: Int,
        animate: Boolean,
    ) {
        val bar = _binding?.quickSearchBar ?: return
        val host = attachedHostActivity() ?: return
        val resources = bar.resources
        val target =
            if (Preferences.isAuroraAppearance) {
                quickSearchBarBottomMargin(
                    bar,
                    host,
                    resources,
                    maxOf(host.navigationHeightWithInsets, imeBottom),
                )
            } else {
                maxOf(
                    legacyQuickSearchBaseMargin(),
                    if (imeBottom > 0) quickSearchBarBottomMargin(bar, host, resources, imeBottom) else 0,
                )
            }
        if (animate) bar.animateBottomMargin(target) else bar.setBottomMarginNow(target)
    }

    /**
     * Aims the Aurora search field at [navigationHeight] plus an 8 dp gap, expressed against the
     * host's real content bottom. [AbsSlidingMusicPanelActivity.navigationHeightWithInsets] is
     * measured from the window bottom, while this host's parent may already consume the system-bar
     * bottom inset as padding (or a reduced height). Comparing the parent content bottom with the
     * navigation surface top keeps the same 8 dp gap in either coordinate space, without assuming
     * the inset size or density.
     */
    private fun quickSearchBarBottomMargin(
        bar: View,
        hostActivity: MainActivity,
        resources: Resources,
        navigationHeight: Int = hostActivity.searchFieldBottomInset,
    ): Int {
        val gap = 8.dp(resources)
        val host = bar.parent as? View
        if (host == null || host.height == 0) {
            // Before the first layout there are no host bounds yet. Subtract only the inset the
            // host consumes, leaving the navigation height inside the host's coordinate space.
            val consumedBottomInset =
                (hostActivity.navigationHeightWithInsets - hostActivity.navigationHeight).coerceAtLeast(0)
            return (navigationHeight - consumedBottomInset).coerceAtLeast(0) + gap
        }
        val hostLocation = IntArray(2)
        host.getLocationInWindow(hostLocation)
        val hostContentBottom = hostLocation[1] + host.height - host.paddingBottom
        val navigationTop = bar.rootView.height - navigationHeight
        return (hostContentBottom - navigationTop + gap).coerceAtLeast(gap)
    }

    protected open fun createFastScroller(recyclerView: RecyclerView): FastScroller = recyclerView.createFastScroller()

    private fun initAdapter() {
        adapter = createAdapter()
        adapter?.registerAdapterDataObserver(
            object : RecyclerView.AdapterDataObserver() {
                override fun onChanged() {
                    super.onChanged()
                    checkIsEmpty()
                    refreshPlayAllHeader()
                }
            },
        )
    }

    protected open val emptyMessageRes: Int
        @StringRes get() = R.string.empty_label

    private fun checkIsEmpty() {
        binding.empty.setTitle(emptyMessageRes)
        binding.empty.isVisible = adapter!!.itemCount == 0
    }

    private fun checkForMargins() {
        checkForMargins(binding.recyclerView)
    }

    private fun initLayoutManager() {
        layoutManager = createLayoutManager()
    }

    protected abstract fun createLayoutManager(): LM

    protected abstract fun createAdapter(): A

    protected fun invalidateLayoutManager() {
        initLayoutManager()
        binding.recyclerView.layoutManager = layoutManager
    }

    protected fun invalidateAdapter() {
        initAdapter()
        checkIsEmpty()
        setupRecyclerAdapter()
    }

    val recyclerView get() = binding.recyclerView

    val container get() = binding.root

    override fun scrollToTop() {
        recyclerView.scrollToPosition(0)
        binding.appBarLayout.setExpanded(true, true)
    }

    override fun onPrepareMenu(menu: Menu) {
    }

    override fun onCreateMenu(
        menu: Menu,
        inflater: MenuInflater,
    ) {
        inflater.inflate(R.menu.menu_library, menu)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_settings -> findNavController().navigate(R.id.nav_settings)
            R.id.action_scan -> mainActivity.scanAllPaths()
            R.id.action_equalizer -> findNavController().navigate(R.id.nav_equalizer)
            R.id.action_import_playlist -> ImportPlaylistDialog().show(childFragmentManager, "IMPORT_PLAYLIST")
        }
        return false
    }

    override fun onResume() {
        super.onResume()
        checkForMargins()
        refreshPlayAllHeader()
    }

    override fun onDestroyView() {
        quickSearchScrollMemory.clear()
        quickSearchFeedbackAnchorDetach?.invoke()
        quickSearchFeedbackAnchorDetach = null
        playAllHeaderFade?.uninstall()
        playAllHeaderFade = null
        _binding?.recyclerView?.layoutManager = null
        _binding?.recyclerView?.adapter = null
        _binding = null
        super.onDestroyView()
        layoutManager = null
        adapter = null
        playAllHeaderAdapter = null
        playAllConcatAdapter = null
    }

    override fun onPause() {
        super.onPause()
        (adapter as? AbsMultiSelectAdapter<*, *>)?.actionMode?.finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        (this as? QuickSearchable)?.let { outState.putString(STATE_QUICK_SEARCH, it.quickSearchQuery) }
    }

    companion object {
        private const val STATE_QUICK_SEARCH = "quick_search_query"
    }
}
