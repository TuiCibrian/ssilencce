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

import android.Manifest.permission.READ_MEDIA_IMAGES
import android.annotation.SuppressLint
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.GestureDetector
import android.view.GestureDetector.SimpleOnGestureListener
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.animation.doOnEnd
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.get
import androidx.core.view.isGone
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.size
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.commit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.findNavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetBehavior.BottomSheetCallback
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_COLLAPSED
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_HIDDEN
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_SETTLING
import com.google.android.material.bottomsheet.BottomSheetBehavior.from
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.navigation.NavigationBarView
import com.google.android.material.navigationrail.NavigationRailView
import com.ssilencce.MediaControllerOwner
import com.ssilencce.R
import com.ssilencce.core.model.CategoryInfo
import com.ssilencce.core.model.LibraryMargin
import com.ssilencce.core.model.action.QueueClearingBehavior
import com.ssilencce.core.model.navigation.NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_DISCOVER
import com.ssilencce.core.model.navigation.NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_LIBRARY
import com.ssilencce.core.model.navigation.NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_SYSTEM
import com.ssilencce.core.model.navigation.NAVIGATION_CUSTOMIZATION_AURORA_MORE
import com.ssilencce.core.model.navigation.NAVIGATION_CUSTOMIZATION_AURORA_RIBBON
import com.ssilencce.core.model.navigation.NavigationCustomizationGroup
import com.ssilencce.core.model.theme.NowPlayingScreen
import com.ssilencce.data.model.ContentType
import com.ssilencce.data.model.search.SearchQuery
import com.ssilencce.databinding.SlidingMusicPanelLayoutBinding
import com.ssilencce.extensions.applyWindowInsets
import com.ssilencce.extensions.currentFragment
import com.ssilencce.extensions.dip
import com.ssilencce.extensions.dp
import com.ssilencce.extensions.getBottomInsets
import com.ssilencce.extensions.hasT
import com.ssilencce.extensions.isLandscape
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.navigation.detailArgs
import com.ssilencce.extensions.resources.darkenColor
import com.ssilencce.extensions.resources.hide
import com.ssilencce.extensions.resources.isColorLight
import com.ssilencce.extensions.resources.peekHeightAnimate
import com.ssilencce.extensions.resources.show
import com.ssilencce.extensions.whichFragment
import com.ssilencce.ui.IBackConsumer
import com.ssilencce.ui.IScrollHelper
import com.ssilencce.ui.component.compose.aurora.AuroraLibraryDrawer
import com.ssilencce.ui.component.compose.aurora.AuroraNavigation
import com.ssilencce.ui.component.compose.aurora.AuroraRibbon
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.ui.screen.library.search.SearchFragment
import com.ssilencce.ui.screen.lyrics.LyricsViewModel
import com.ssilencce.ui.screen.other.MiniPlayerFragment
import com.ssilencce.ui.screen.permissions.PermissionsActivity
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.screen.player.aurora.AuroraPlayerFragment
import com.ssilencce.ui.screen.player.styles.defaultstyle.DefaultPlayerFragment
import com.ssilencce.ui.screen.player.styles.expressivestyle.ExpressivePlayerFragment
import com.ssilencce.ui.screen.player.styles.fullcoverstyle.FullCoverPlayerFragment
import com.ssilencce.ui.screen.player.styles.gradientstyle.GradientPlayerFragment
import com.ssilencce.ui.screen.player.styles.m3style.M3PlayerFragment
import com.ssilencce.ui.screen.player.styles.peekplayerstyle.PeekPlayerFragment
import com.ssilencce.ui.screen.player.styles.plainstyle.PlainPlayerFragment
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.util.ADAPTIVE_CONTROLS
import com.ssilencce.util.ADD_EXTRA_CONTROLS
import com.ssilencce.util.CAROUSEL_EFFECT
import com.ssilencce.util.CIRCLE_PLAY_BUTTON
import com.ssilencce.util.ENABLE_ROTATION_LOCK
import com.ssilencce.util.HOLD_TAB_TO_SEARCH
import com.ssilencce.util.LIBRARY_CATEGORIES
import com.ssilencce.util.NOW_PLAYING_IMAGE_CORNER_RADIUS
import com.ssilencce.util.NOW_PLAYING_SCREEN
import com.ssilencce.util.NOW_PLAYING_SMALL_IMAGE
import com.ssilencce.util.PLAYER_BLUR_RADIUS
import com.ssilencce.util.Preferences
import com.ssilencce.util.SQUIGGLY_SEEK_BAR
import com.ssilencce.util.SWIPE_DOWN_TO_DISMISS
import com.ssilencce.util.TAB_TITLES_MODE
import com.ssilencce.util.USE_FOLDER_ART
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * @author Christians M. A. (mardous)
 */
abstract class AbsSlidingMusicPanelActivity :
    AbsBaseActivity(),
    MediaController.Listener,
    SharedPreferences.OnSharedPreferenceChangeListener {
    protected lateinit var binding: SlidingMusicPanelLayoutBinding

    protected val mediaControllerOwner by lazy { MediaControllerOwner(this, this) }

    protected val libraryViewModel: LibraryViewModel by viewModel()
    protected val playerViewModel: PlayerViewModel by viewModel()
    protected val lyricsViewModel: LyricsViewModel by viewModel()

    private lateinit var bottomSheetBehavior: BottomSheetBehavior<FrameLayout>
    private lateinit var nowPlayingScreen: NowPlayingScreen

    private var miniPlayerFragment: MiniPlayerFragment? = null
    private var windowInsets: WindowInsetsCompat? = null

    var isInOneTabMode: Boolean = false

    val navigationView: NavigationBarView
        get() = binding.navigationView
    private val navigationSurface: View
        get() = if (Preferences.isAuroraAppearance) binding.auroraNavigation else navigationView
    val navigationHeight: Int
        get() =
            if (Preferences.isAuroraAppearance) {
                dip(R.dimen.ribbon_navigation_height) + if (auroraMoreExpanded) 64.dp(resources) else 0
            } else {
                dip(R.dimen.bottom_nav_height)
            }

    val navigationHeightWithInsets: Int
        get() = navigationHeight + (windowInsets?.getBottomInsets(this) ?: 0)

    var auroraDestination by mutableIntStateOf(R.id.nav_home)
        protected set
    private var auroraPlayerExpanded by mutableStateOf(false)
    private var auroraMoreExpanded by mutableStateOf(false)
    private var auroraDrawerVisible by mutableStateOf(false)
    private var auroraHoldToSearch by mutableStateOf(Preferences.holdTabToSearch)
    private var auroraRibbonState by mutableStateOf(Preferences.navigationCustomization(NavigationCustomizationGroup.AuroraRibbon))
    private var auroraMoreState by mutableStateOf(Preferences.navigationCustomization(NavigationCustomizationGroup.AuroraMore))
    private var auroraDrawerLibraryState by mutableStateOf(Preferences.navigationCustomization(NavigationCustomizationGroup.AuroraDrawerLibrary))
    private var auroraDrawerDiscoverState by mutableStateOf(Preferences.navigationCustomization(NavigationCustomizationGroup.AuroraDrawerDiscover))
    private var auroraDrawerSystemState by mutableStateOf(Preferences.navigationCustomization(NavigationCustomizationGroup.AuroraDrawerSystem))
    private var auroraRibbonOccluded by mutableStateOf(false)
    private var auroraCategories by mutableStateOf(Preferences.libraryCategories)
    private val auroraFocusability = mutableMapOf<ViewGroup, Int>()
    val isAuroraOverlayVisible: Boolean
        get() = auroraMoreExpanded || auroraDrawerVisible
    val isAuroraContentVisible: Boolean
        get() = !auroraPlayerExpanded && !isAuroraOverlayVisible
    val isAuroraPlayerVisible: Boolean
        get() = auroraPlayerExpanded && !isAuroraOverlayVisible
    val slidingPanel: FrameLayout
        get() = binding.sheetView

    private var playerFragment: AbsPlayerFragment? = null
    private var paletteColor: Int = 0

    var panelState: Int
        get() = bottomSheetBehavior.state
        set(value) {
            bottomSheetBehavior.state = value
        }
    private var panelStateBefore: Int? = null
    private var panelStateCurrent: Int? = null
    val isBottomNavVisible: Boolean
        get() = navigationSurface.isVisible && (Preferences.isAuroraAppearance || navigationView is BottomNavigationView)

    val isBottomSheetHidden: Boolean
        get() = panelState == STATE_COLLAPSED && bottomSheetBehavior.peekHeight == 0

    /**
     * Set while a destination is holding the sheet down.
     * Queue changes must not slide the mini player back in until the next destination.
     */
    private var isHiddenByDestination = false

    private val onBackPressedCallback =
        object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (handleBackPress()) {
                    return
                }
                val navHostFragment = whichFragment<NavHostFragment>(R.id.fragment_container)
                val currentFragment = navHostFragment.currentFragment()
                if (currentFragment is IBackConsumer && currentFragment.handleBackPress()) {
                    return
                }
                if (!navHostFragment.navController.navigateUp()) {
                    finish()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!hasPermissions()) {
            startActivity(Intent(this, PermissionsActivity::class.java))
            finish()
        }

        binding = SlidingMusicPanelLayoutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupAuroraShell()

        ViewCompat.setOnApplyWindowInsetsListener(binding.sheetView) { _, insets ->
            insets.also { windowInsets = it }
        }

        chooseFragmentForTheme()
        setupNavigationView()
        setupSlidingUpPanel()
        setupBottomSheet()

        launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                paletteColor = scheme.surfaceColor
                onPaletteColorChanged()
            }
        }

        launchAndRepeatWithViewLifecycle {
            playerViewModel.queueFlow.collect { queue ->
                if (!isHiddenByDestination) {
                    hideBottomSheet(queue.isEmpty())
                }
            }
        }

        launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect { currentSong ->
                lyricsViewModel.updateSong(currentSong)
            }
        }

        launchAndRepeatWithViewLifecycle {
            mediaControllerOwner.isConnected.collect { event ->
                val isConnected = event.getContentIfNotConsumed()
                if (isConnected == true) {
                    mediaControllerOwner.get()?.let { onConnected(it) }
                }
            }
        }

        mediaControllerOwner.attachTo(this)
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    protected open fun onConnected(controller: MediaController) {
        mediaControllerOwner.addPlayerListener(playerViewModel, lifecycle)
        playerViewModel.setMediaController(controller)
    }

    override fun onDisconnected(controller: MediaController) {
        playerViewModel.setMediaController(null)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        if (playerViewModel.queue.isEmpty() || savedInstanceState.getBoolean(BOTTOM_SHEET_HIDDEN)) {
            hideBottomSheet(true)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(BOTTOM_SHEET_HIDDEN, isBottomSheetHidden)
    }

    override fun onResume() {
        super.onResume()
        Preferences.registerOnSharedPreferenceChangeListener(this)
        if (bottomSheetBehavior.state == STATE_EXPANDED) {
            setMiniPlayerAlphaProgress(1f)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        clearNavigationViewGestures()
        bottomSheetBehavior.removeBottomSheetCallback(bottomSheetCallback)
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        miniPlayerFragment = null
        playerFragment = null
    }

    private fun setupNavigationView() {
        navigationView.labelVisibilityMode = Preferences.bottomTitlesMode
        if (navigationView is NavigationRailView) {
            navigationView.applyWindowInsets(left = true, top = true)
        }
    }

    private fun setupAuroraShell() {
        if (!Preferences.isAuroraAppearance) return
        navigationView.isGone = true
        binding.fragmentContainer.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        binding.sheetView.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        binding.auroraBackground.isVisible = true
        binding.auroraBackground.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.auroraBackground.setContent {
            AuroraRibbon(Modifier.fillMaxSize(), visible = !isAuroraOverlayVisible && if (auroraPlayerExpanded) Preferences.nowPlayingScreen != NowPlayingScreen.FullCover else !auroraRibbonOccluded)
        }
        binding.auroraNavigation.isVisible = true
        binding.auroraScrim.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.auroraScrim.setContent {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .52f)).clickable(onClickLabel = getString(R.string.close_action)) { updateAuroraMoreExpanded(false) })
        }
        binding.auroraNavigation.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.auroraNavigation.setContent {
            val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle()
            SsilencceTheme {
                AuroraNavigation(
                    destination = auroraDestination,
                    playerExpanded = auroraPlayerExpanded,
                    playerAvailable = queue.isNotEmpty(),
                    moreExpanded = auroraMoreExpanded,
                    onNavigate = ::navigateAuroraDestination,
                    onPlayer = {
                        updateAuroraMoreExpanded(false)
                        expandPanel()
                    },
                    onMore = { updateAuroraMoreExpanded(!auroraMoreExpanded) },
                    onLibrary = ::showAuroraLibraryMenu,
                    onSearchCategory = if (auroraHoldToSearch) ::searchAuroraCategory else null,
                    ribbonState = auroraRibbonState,
                    moreState = auroraMoreState,
                )
                if (auroraDrawerVisible) {
                    AuroraLibraryDrawer(
                        categories = auroraCategories,
                        destination = auroraDestination,
                        onNavigate = ::navigateAuroraDestination,
                        onDismiss = { auroraDrawerVisible = false },
                        onTopTracks = { navigateAuroraDestination(R.id.nav_detail_list, detailArgs(ContentType.TopTracks)) },
                        onRecentlyAdded = { navigateAuroraDestination(R.id.nav_detail_list, detailArgs(ContentType.RecentSongs)) },
                        libraryState = auroraDrawerLibraryState,
                        discoverState = auroraDrawerDiscoverState,
                        systemState = auroraDrawerSystemState,
                    )
                }
            }
        }
    }

    private fun updateAuroraMoreExpanded(expanded: Boolean) {
        auroraMoreExpanded = expanded
        binding.auroraScrim.isVisible = expanded
        if (expanded) binding.auroraScrim.bringToFront()
        binding.auroraNavigation.bringToFront()
        hideBottomSheet(isHiddenByDestination || playerViewModel.queue.isEmpty())
        updateAuroraContentVisibility()
    }

    fun showAuroraLibraryMenu() {
        auroraDrawerVisible = true
        updateAuroraMoreExpanded(false)
    }

    fun dismissAuroraOverlay(): Boolean {
        if (!Preferences.isAuroraAppearance || !isAuroraOverlayVisible) return false
        auroraDrawerVisible = false
        updateAuroraMoreExpanded(false)
        return true
    }

    fun navigateAuroraDestination(id: Int) {
        navigateAuroraDestination(id, null)
    }

    private fun navigateAuroraDestination(
        id: Int,
        arguments: Bundle?,
    ) {
        auroraDrawerVisible = false
        updateAuroraMoreExpanded(false)
        collapsePanel()
        val controller = findNavController(R.id.fragment_container)
        if (controller.currentDestination?.id == id && arguments == null) {
            (currentFragment(R.id.fragment_container) as? IScrollHelper)?.scrollToTop()
            hideBottomSheet(isHiddenByDestination || playerViewModel.queue.isEmpty())
            return
        }
        if (arguments != null) {
            controller.clearBackStack(id)
            if (controller.currentDestination?.id == id) controller.popBackStack(id, true)
        }
        controller.navigate(
            id,
            arguments,
            navOptions {
                launchSingleTop = true
                restoreState = arguments == null
                popUpTo(controller.graph.findStartDestination().id) { saveState = true }
            },
        )
    }

    fun searchAuroraCategory(id: Int) {
        val category = CategoryInfo.Category.entries.firstOrNull { it.id == id } ?: return
        val filter = SearchQuery.FilterMode.entries.firstOrNull { it.name == category.name }
        navigateAuroraDestination(R.id.nav_search, Bundle().apply { putSerializable(SearchFragment.MODE, filter) })
    }

    fun updateAuroraRibbonOcclusion(occluded: Boolean) {
        auroraRibbonOccluded = occluded
    }

    private fun updateAuroraContentVisibility() {
        if (!Preferences.isAuroraAppearance) return
        binding.fragmentContainer.isInvisible = auroraPlayerExpanded && nowPlayingScreen != NowPlayingScreen.Peek
        setAuroraFocusBlocked(binding.fragmentContainer, auroraPlayerExpanded || auroraMoreExpanded)
        setAuroraFocusBlocked(binding.sheetView, auroraMoreExpanded)
        setAuroraFocusBlocked(binding.playerContainer, !auroraPlayerExpanded || auroraMoreExpanded)
    }

    private fun setAuroraFocusBlocked(
        group: ViewGroup,
        blocked: Boolean,
    ) {
        group.importantForAccessibility = if (blocked) View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS else View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        if (blocked) {
            if (!auroraFocusability.containsKey(group)) {
                auroraFocusability[group] = group.descendantFocusability
                group.clearFocus()
                group.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            }
        } else {
            auroraFocusability.remove(group)?.let { group.descendantFocusability = it }
        }
    }

    private fun setupBottomSheet() {
        bottomSheetBehavior = from(binding.sheetView)
        bottomSheetBehavior.addBottomSheetCallback(bottomSheetCallback)
        bottomSheetBehavior.isHideable = Preferences.swipeDownToDismiss
        bottomSheetBehavior.significantVelocityThreshold = 300
        setMiniPlayerAlphaProgress(0F)
    }

    private fun setupSlidingUpPanel() {
        binding.sheetView.viewTreeObserver.addOnGlobalLayoutListener(
            object :
                ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    binding.sheetView.viewTreeObserver.removeOnGlobalLayoutListener(this)
                    if (nowPlayingScreen == NowPlayingScreen.Peek) {
                        slidingPanel.updateLayoutParams<ViewGroup.LayoutParams> {
                            height = ViewGroup.LayoutParams.WRAP_CONTENT
                        }
                    }
                    when (panelState) {
                        STATE_EXPANDED -> {
                            onPanelExpanded()
                        }

                        STATE_COLLAPSED -> {
                            onPanelCollapsed()
                        }

                        else -> {
                            // playerFragment!!.onHide()
                        }
                    }
                }
            },
        )
    }

    /**
     * @param hideBottomSheet `true` hides the sheet. `null` lets the queue decide
     */
    fun setBottomNavVisibility(
        visible: Boolean,
        animate: Boolean = false,
        hideBottomSheet: Boolean? = null,
    ) {
        isHiddenByDestination = (hideBottomSheet == true)
        val hide = hideBottomSheet ?: playerViewModel.queue.isEmpty()
        if (isInOneTabMode) {
            hideBottomSheet(hide = hide, animate = animate, isBottomNavVisible = false)
            return
        }
        val isBottomNavView = Preferences.isAuroraAppearance || (navigationView is BottomNavigationView)
        val navigationView = navigationSurface
        if (visible xor navigationView.isVisible) {
            val mAnimate = animate && isBottomNavView && panelState == STATE_COLLAPSED
            if (mAnimate) {
                if (visible) {
                    navigationView.bringToFront()
                    navigationView.show()
                } else {
                    navigationView.hide()
                }
            } else {
                navigationView.isVisible = visible
                if (visible && isBottomNavView && panelState != STATE_EXPANDED) {
                    navigationView.bringToFront()
                }
            }
        }
        hideBottomSheet(
            hide = hide,
            animate = animate,
            isBottomNavVisible = visible && isBottomNavView,
        )
    }

    private fun hideBottomSheet(
        hide: Boolean,
        animate: Boolean = false,
        isBottomNavVisible: Boolean = this.isBottomNavVisible,
    ) {
        val miniPlayerHeight = dip(R.dimen.mini_player_height)
        val bottomNavHeight = navigationHeight
        val auroraNavigationMargin = if (Preferences.isAuroraAppearance && isBottomNavVisible) bottomNavHeight else 0

        val bottomInsets = windowInsets.getBottomInsets(this)
        val heightOfBar = bottomInsets + miniPlayerHeight
        val heightOfBarWithTabs = heightOfBar + bottomNavHeight
        if (hide) {
            bottomSheetBehavior.peekHeight = (-bottomInsets).coerceAtLeast(0)
            panelState = STATE_COLLAPSED
            libraryViewModel.setLibraryMargins(
                fabBottomMargin =
                    LibraryMargin(
                        margin = if (isBottomNavVisible) bottomNavHeight else 0,
                        additionalSpace = dip(R.dimen.fab_margin_top_left_right),
                        bottomInsets = windowInsets.getBottomInsets(this),
                    ),
                bottomSheetMargin =
                    LibraryMargin(
                        margin = 0,
                        bottomInsets = windowInsets.getBottomInsets(this),
                        navigationMargin = auroraNavigationMargin,
                    ),
            )
        } else {
            if (playerViewModel.queue.isNotEmpty()) {
                slidingPanel.elevation = 0f
                navigationSurface.elevation = 5f
                if (isBottomNavVisible) {
                    if (animate) {
                        bottomSheetBehavior.peekHeightAnimate(heightOfBarWithTabs)
                    } else {
                        bottomSheetBehavior.peekHeight = heightOfBarWithTabs
                    }
                    libraryViewModel.setLibraryMargins(
                        fabBottomMargin =
                            LibraryMargin(
                                margin = miniPlayerHeight + bottomNavHeight,
                                additionalSpace = dip(R.dimen.fab_margin_top_left_right),
                                bottomInsets = windowInsets.getBottomInsets(this),
                            ),
                        bottomSheetMargin =
                            LibraryMargin(
                                margin = miniPlayerHeight,
                                bottomInsets = windowInsets.getBottomInsets(this),
                                navigationMargin = auroraNavigationMargin,
                            ),
                    )
                } else {
                    if (animate) {
                        bottomSheetBehavior.peekHeightAnimate(heightOfBar).doOnEnd {
                            slidingPanel.bringToFront()
                        }
                    } else {
                        bottomSheetBehavior.peekHeight = heightOfBar
                        slidingPanel.bringToFront()
                    }
                    libraryViewModel.setLibraryMargins(
                        fabBottomMargin =
                            LibraryMargin(
                                margin = miniPlayerHeight,
                                additionalSpace = dip(R.dimen.fab_margin_top_left_right),
                                bottomInsets = windowInsets.getBottomInsets(this),
                            ),
                        bottomSheetMargin =
                            LibraryMargin(
                                margin = miniPlayerHeight,
                                bottomInsets = windowInsets.getBottomInsets(this),
                                navigationMargin = auroraNavigationMargin,
                            ),
                    )
                }
            }
        }
    }

    fun collapsePanel() {
        panelState = STATE_COLLAPSED
    }

    fun expandPanel() {
        panelState = STATE_EXPANDED
    }

    fun getBottomSheetBehavior() = bottomSheetBehavior

    protected open fun onPanelCollapsed() {
        setMiniPlayerAlphaProgress(0f)
        // restore values
        setLightStatusBar()
        setLightNavigationBar()
        playerFragment?.onHide()
    }

    protected open fun onPanelExpanded() {
        setMiniPlayerAlphaProgress(1f)
        onPaletteColorChanged()
        playerFragment?.onShow()
    }

    protected fun updateTabs() {
        if (Preferences.isAuroraAppearance) {
            auroraCategories = Preferences.libraryCategories
            isInOneTabMode = false
            return
        }
        clearNavigationViewGestures()
        navigationView.menu.clear()
        val currentTabs: List<CategoryInfo> = Preferences.libraryCategories
        for (tab in currentTabs) {
            if (tab.visible) {
                val menu = tab.category
                navigationView.menu
                    .add(0, menu.id, 0, menu.titleRes)
                    .setIcon(menu.iconRes)
            }
        }
        setupNavigationViewGestures()
        if (navigationView.menu.size == 1) {
            isInOneTabMode = true
            navigationView.isVisible = false
        } else {
            isInOneTabMode = false
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupNavigationViewGestures() {
        if (!Preferences.holdTabToSearch) {
            return
        }

        val selectedCategories = Preferences.libraryCategories.filter { it.visible }
        for (info in selectedCategories) {
            val filterMode =
                SearchQuery.FilterMode.entries.firstOrNull {
                    it.name == info.category.name
                }

            val gestureDetector =
                GestureDetector(
                    this,
                    object : SimpleOnGestureListener() {
                        override fun onLongPress(e: MotionEvent) {
                            findNavController(R.id.fragment_container)
                                .navigate(
                                    R.id.nav_search,
                                    Bundle().apply {
                                        putSerializable(SearchFragment.MODE, filterMode)
                                    },
                                )
                        }
                    },
                )
            navigationView.setItemOnTouchListener(info.category.id) { _: View, event: MotionEvent ->
                gestureDetector.onTouchEvent(event)
            }
        }
    }

    private fun clearNavigationViewGestures() {
        for (index in 0 until navigationView.menu.size) {
            navigationView.setItemOnTouchListener(navigationView.menu[index].itemId, null)
        }
    }

    private fun setMiniPlayerAlphaProgress(progress: Float) {
        if (progress < 0) return
        val alpha = 1 - progress
        miniPlayerFragment?.view?.alpha = 1 - (progress / 0.2F)
        miniPlayerFragment?.view?.isGone = alpha == 0f
        if (Preferences.isAuroraAppearance) {
            auroraPlayerExpanded = panelState == STATE_EXPANDED || progress > .8f
            navigationSurface.bringToFront()
            updateAuroraContentVisibility()
        } else if (!resources.isLandscape) {
            binding.navigationView.translationY = progress * 500
            binding.navigationView.alpha = alpha
        }
        binding.playerContainer.alpha = (progress - 0.2F) / 0.2F
    }

    private fun onPaletteColorChanged() {
        if (Preferences.isAuroraAppearance) {
            setLightStatusBar(false)
            setLightNavigationBar(false)
            return
        }
        if (panelState == STATE_EXPANDED) {
            val isColorLight = paletteColor.isColorLight
            when (nowPlayingScreen) {
                NowPlayingScreen.Default,
                NowPlayingScreen.Plain,
                NowPlayingScreen.Peek,
                NowPlayingScreen.M3,
                NowPlayingScreen.Expressive,
                -> {
                    setLightStatusBar(isColorLight)
                    setLightNavigationBar(isColorLight)
                }

                NowPlayingScreen.FullCover -> {
                    setLightNavigationBar(isColorLight)
                    setLightStatusBar(false)
                }

                NowPlayingScreen.Gradient -> {
                    val navigationbarColor = paletteColor.darkenColor
                    setLightNavigationBar(navigationbarColor.isColorLight)
                    setLightStatusBar(isColorLight)
                }
            }
        }
    }

    private fun handleBackPress(): Boolean {
        if (dismissAuroraOverlay()) return true
        if (panelState == STATE_EXPANDED || (panelState == STATE_SETTLING && panelStateBefore != STATE_EXPANDED)) {
            collapsePanel()
            return true
        }
        return false
    }

    override fun onSharedPreferenceChanged(
        preferences: SharedPreferences,
        key: String?,
    ) {
        if (isDestroyed || isFinishing) return
        when (key) {
            TAB_TITLES_MODE -> {
                navigationView.labelVisibilityMode = Preferences.bottomTitlesMode
            }

            HOLD_TAB_TO_SEARCH -> {
                if (Preferences.isAuroraAppearance) {
                    auroraHoldToSearch = Preferences.holdTabToSearch
                } else if (preferences.getBoolean(key, true)) {
                    setupNavigationViewGestures()
                } else {
                    clearNavigationViewGestures()
                }
            }

            LIBRARY_CATEGORIES -> {
                updateTabs()
            }

            NAVIGATION_CUSTOMIZATION_AURORA_RIBBON -> {
                auroraRibbonState = Preferences.navigationCustomization(NavigationCustomizationGroup.AuroraRibbon)
            }

            NAVIGATION_CUSTOMIZATION_AURORA_MORE -> {
                auroraMoreState = Preferences.navigationCustomization(NavigationCustomizationGroup.AuroraMore)
            }

            NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_LIBRARY -> {
                auroraDrawerLibraryState = Preferences.navigationCustomization(NavigationCustomizationGroup.AuroraDrawerLibrary)
            }

            NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_DISCOVER -> {
                auroraDrawerDiscoverState = Preferences.navigationCustomization(NavigationCustomizationGroup.AuroraDrawerDiscover)
            }

            NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_SYSTEM -> {
                auroraDrawerSystemState = Preferences.navigationCustomization(NavigationCustomizationGroup.AuroraDrawerSystem)
            }

            NOW_PLAYING_SCREEN -> {
                chooseFragmentForTheme()
                slidingPanel.updateLayoutParams<ViewGroup.LayoutParams> {
                    height =
                        if (nowPlayingScreen != NowPlayingScreen.Peek) {
                            ViewGroup.LayoutParams.MATCH_PARENT
                        } else {
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        }
                }
                miniPlayerFragment?.setupButtonStyle()
            }

            ADAPTIVE_CONTROLS -> {
                miniPlayerFragment?.setupButtonStyle()
            }

            ADD_EXTRA_CONTROLS -> {
                miniPlayerFragment?.setupExtraControls()
            }

            SQUIGGLY_SEEK_BAR -> {
                miniPlayerFragment?.setUpProgressStyle()
            }

            CAROUSEL_EFFECT,
            NOW_PLAYING_SMALL_IMAGE,
            PLAYER_BLUR_RADIUS,
            CIRCLE_PLAY_BUTTON,
            -> {
                chooseFragmentForTheme()
            }

            NOW_PLAYING_IMAGE_CORNER_RADIUS -> {
                miniPlayerFragment?.setupImageStyle()
                chooseFragmentForTheme()
            }

            SWIPE_DOWN_TO_DISMISS -> {
                bottomSheetBehavior.isHideable =
                    Preferences.swipeDownToDismiss
            }

            ENABLE_ROTATION_LOCK -> {
                requestedOrientation =
                    if (preferences.getBoolean(key, false)) {
                        ActivityInfo.SCREEN_ORIENTATION_LOCKED
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
            }

            USE_FOLDER_ART -> {
                if (preferences.getBoolean(key, false)) {
                    if (hasT() && checkSelfPermission(READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                        MaterialAlertDialogBuilder(this)
                            .setMessage(R.string.permission_read_images_denied)
                            .setPositiveButton(R.string.action_grant) { _, _ ->
                                startActivity(
                                    Intent()
                                        .setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                        .setData(Uri.fromParts("package", packageName, null)),
                                )
                            }.show()
                    }
                }
            }
        }
    }

    private fun chooseFragmentForTheme() {
        nowPlayingScreen = Preferences.nowPlayingScreen
        if (Preferences.isAuroraAppearance) {
            val height = if (nowPlayingScreen == NowPlayingScreen.Peek) ViewGroup.LayoutParams.WRAP_CONTENT else ViewGroup.LayoutParams.MATCH_PARENT
            slidingPanel.updateLayoutParams<ViewGroup.LayoutParams> { this.height = height }
            binding.playerContainer.updateLayoutParams<ViewGroup.LayoutParams> { this.height = height }
        }

        val fragment: AbsPlayerFragment =
            if (Preferences.isAuroraAppearance) {
                AuroraPlayerFragment()
            } else {
                when (nowPlayingScreen) {
                    NowPlayingScreen.FullCover -> FullCoverPlayerFragment()
                    NowPlayingScreen.Gradient -> GradientPlayerFragment()
                    NowPlayingScreen.Peek -> PeekPlayerFragment()
                    NowPlayingScreen.Plain -> PlainPlayerFragment()
                    NowPlayingScreen.M3 -> M3PlayerFragment()
                    NowPlayingScreen.Expressive -> ExpressivePlayerFragment()
                    else -> DefaultPlayerFragment()
                }
            }

        supportFragmentManager.commit {
            replace(R.id.player_container, fragment)
        }
        supportFragmentManager.executePendingTransactions()
        playerFragment = whichFragment(R.id.player_container)
        miniPlayerFragment = whichFragment(R.id.mini_player_container)
        miniPlayerFragment?.view?.setOnClickListener { expandPanel() }
    }

    private val bottomSheetCallback =
        object : BottomSheetCallback() {
            @SuppressLint("SwitchIntDef")
            override fun onStateChanged(
                bottomSheet: View,
                newState: Int,
            ) {
                if (panelStateCurrent != null) {
                    panelStateBefore = panelStateCurrent
                }
                panelStateCurrent = newState
                when (newState) {
                    STATE_EXPANDED -> onPanelExpanded()
                    STATE_COLLAPSED -> onPanelCollapsed()
                    STATE_HIDDEN -> playerViewModel.clearQueue(QueueClearingBehavior.RemoveAllSongs)
                }
            }

            override fun onSlide(
                bottomSheet: View,
                slideOffset: Float,
            ) {
                setMiniPlayerAlphaProgress(slideOffset)
            }
        }

    companion object {
        private const val BOTTOM_SHEET_HIDDEN = "is_bottom_sheet_hidden"
    }
}
