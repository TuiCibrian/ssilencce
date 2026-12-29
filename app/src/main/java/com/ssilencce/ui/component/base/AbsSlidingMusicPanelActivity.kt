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
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.annotation.SuppressLint
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.GestureDetector
import android.view.GestureDetector.SimpleOnGestureListener
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.get
import androidx.core.view.isGone
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.size
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.commit
import androidx.lifecycle.LiveData
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.navigation.NavController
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
import com.ssilencce.core.model.navigation.NavigationCustomizationState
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
import com.ssilencce.extensions.showToast
import com.ssilencce.extensions.whichFragment
import com.ssilencce.playback.Playback
import com.ssilencce.ui.IBackConsumer
import com.ssilencce.ui.IScrollHelper
import com.ssilencce.ui.component.compose.aurora.AuroraLibraryDrawer
import com.ssilencce.ui.component.compose.aurora.AuroraMoreAction
import com.ssilencce.ui.component.compose.aurora.AuroraMoreMenuOverlay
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
import com.ssilencce.ui.screen.profile.ProfileHeaderViewModel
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
import com.ssilencce.util.UI_COVER_SHAPE
import com.ssilencce.util.USE_FOLDER_ART
import org.koin.androidx.viewmodel.ext.android.viewModel
import kotlin.math.abs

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
    protected val profileHeaderViewModel: ProfileHeaderViewModel by viewModel()

    private lateinit var bottomSheetBehavior: BottomSheetBehavior<FrameLayout>
    private lateinit var nowPlayingScreen: NowPlayingScreen
    private var videoLyricsSheetDragLocked = false
    private var videoSeekDragLocked = false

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

    private var navigationHeightWithInsetsState by mutableIntStateOf(0)
    private var imeBottomInsetState by mutableIntStateOf(0)

    private var imeChromeBottom by mutableIntStateOf(0)
    private var imeChromeAnimation: ImeChromeAnimation? = null
    private var imeChromeRunning = false
    private var imeChromeSettlePosted = false
    private var imeChromeFrameGeneration = 0
    private val imeChromeFrameListeners = mutableListOf<(Int) -> Unit>()

    /**
     * Synchronous navigation height read by Compose screens (queue search field). Reading the
     * snapshot state from composition recomposes when the More row or the window insets change.
     * Never animate this value: independent tweens follow the instantaneous target.
     */
    val navigationHeightWithInsets: Int
        get() = navigationHeightWithInsetsState

    /**
     * Current bottom inset of the software keyboard. Search hosts add it to their pinned field so
     * the field sits right above the IME instead of being covered, while the screen behind keeps
     * its layout.
     */
    val imeBottomInset: Int
        get() = imeBottomInsetState

    /**
     * Frame-synchronised IME height above the window bottom (px), or 0 while the keyboard is
     * hidden. Unlike [imeBottomInset] it changes on every frame of the system keyboard animation,
     * so the pinned search field and the mini-player peek can be positioned from a single value
     * and travel together with the keyboard instead of running their own tweens.
     *
     * Backed by snapshot state: Compose hosts read it inside the layout phase so the animation
     * moves the field without recomposing the screen, and View hosts listen to
     * [addImeChromeFrameListener].
     */
    val imeChromeBottomInset: Int
        get() = imeChromeBottom

    /**
     * Bottom anchor for a pinned search field: the navigation surface normally, the keyboard while
     * it is visible. Reading both snapshot states keeps View hosts and Compose screens in sync
     * without animating the value itself.
     */
    val searchFieldBottomInset: Int
        get() = maxOf(navigationHeightWithInsetsState, imeBottomInsetState)

    /**
     * Live mini-player + bottom-search stack used by the shared floating-chrome content padding.
     * The value is animated together with the shell peeks.
     */
    val floatingChromeMargin: LiveData<LibraryMargin>
        get() = libraryViewModel.getMiniPlayerMargin()

    /**
     * Height of the bottom search field plus its vertical gaps (8 + 48 + 8 dp) on destinations
     * that show one. The mini-player peek is raised by it so the order from the bottom is
     * navigation bar, search field, mini player.
     */
    val bottomSearchAccessoryHeight: Int
        get() =
            if (Preferences.isAuroraAppearance && auroraDestination in AURORA_BOTTOM_SEARCH_DESTINATIONS) {
                64.dp(resources)
            } else {
                0
            }

    /**
     * Adds a listener that receives the frame-synchronised IME height (see
     * [imeChromeBottomInset]) on every keyboard animation frame and once immediately with the
     * current value. Used by pinned search fields to move with the mini player instead of running
     * a separate tween.
     */
    fun addImeChromeFrameListener(listener: (Int) -> Unit) {
        if (imeChromeFrameListeners.none { it === listener }) imeChromeFrameListeners += listener
        listener(imeChromeBottom)
    }

    /** Removes a listener previously added with [addImeChromeFrameListener]. */
    fun removeImeChromeFrameListener(listener: (Int) -> Unit) {
        imeChromeFrameListeners.remove(listener)
    }

    private var peekHeightAnimator: Animator? = null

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
    private val auroraEdgeSwipeSlop: Int by lazy { ViewConfiguration.get(this).scaledTouchSlop }
    private val auroraEdgeSwipeWidth: Int by lazy { AURORA_EDGE_SWIPE_WIDTH_DP.dp(resources) }
    private val auroraEdgeExclusionRect = Rect()
    private val auroraEdgeExclusionAppliedRect = Rect()
    private var auroraEdgeExclusionApplied = false
    private var auroraEdgeExclusionLayoutWidth = 0
    private var auroraEdgeExclusionLayoutHeight = 0
    private val miniPlayerTouchBounds = Rect()
    private var miniPlayerSheetRaised = false
    private var auroraEdgeSwipeTracking = false

    // Lifecycle reports RESUMED only after onResume returns, so track it for the exclusion update.
    private var auroraWindowResumed = false
    private var auroraEdgeSwipeClaimed = false
    private var auroraEdgeSwipeStartX = 0f
    private var auroraEdgeSwipeStartY = 0f
    val isAuroraOverlayVisible: Boolean
        get() = auroraMoreExpanded || auroraDrawerVisible
    val isAuroraContentVisible: Boolean
        get() = !auroraPlayerExpanded && !isAuroraOverlayVisible
    val isAuroraPlayerVisible: Boolean
        get() = auroraPlayerExpanded && !isAuroraOverlayVisible

    /**
     * True while the library/search content is the surface receiving Back. An Aurora overlay or
     * an expanded player sheet owns Back while it is up, so search callbacks must not clear a
     * query the user cannot see.
     */
    val isSearchSurfaceVisible: Boolean
        get() =
            !isAuroraOverlayVisible &&
                panelState != STATE_EXPANDED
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
        binding.root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (binding.root.width != auroraEdgeExclusionLayoutWidth ||
                binding.root.height != auroraEdgeExclusionLayoutHeight
            ) {
                auroraEdgeExclusionLayoutWidth = binding.root.width
                auroraEdgeExclusionLayoutHeight = binding.root.height
                updateAuroraEdgeGestureExclusion()
            }
        }
        setupAuroraShell()

        // Observe the shell root: later children (the mini-player sheet and the pinned search
        // field) receive insets after the app bar consumed them, which hides the IME there.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            insets.also {
                windowInsets = it
                refreshNavigationHeightWithInsets()
                refreshImeBottomInset()
                updateAuroraEdgeGestureExclusion()
            }
        }
        // One animation callback turns the system keyboard animation into per-frame values that
        // move the mini player and every pinned search field together (open and close).
        imeChromeAnimation =
            ImeChromeAnimation(
                root = binding.root,
                onStart = ::onImeChromeAnimationStart,
                onFrame = ::onImeChromeFrame,
                onEnd = ::onImeChromeAnimationEnd,
            ).also { it.start() }

        chooseFragmentForTheme()
        setupNavigationView()
        setupSlidingUpPanel()
        setupBottomSheet()
        refreshNavigationHeightWithInsets()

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
        bottomSheetBehavior.isDraggable = true
        auroraWindowResumed = true
        updateAuroraEdgeGestureExclusion()
        if (bottomSheetBehavior.state == STATE_EXPANDED) {
            setMiniPlayerAlphaProgress(1f)
        }
    }

    override fun onPause() {
        auroraWindowResumed = false
        clearAuroraEdgeGestureExclusion()
        super.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        imeChromeAnimation?.stop()
        imeChromeAnimation = null
        imeChromeFrameListeners.clear()
        cancelPeekAnimation()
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
        binding.auroraNavigation.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.auroraNavigation.setContent {
            val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle()
            val profileSummary by profileHeaderViewModel.state.collectAsStateWithLifecycle()
            LaunchedEffect(auroraDrawerVisible) {
                if (auroraDrawerVisible) profileHeaderViewModel.refresh()
            }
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
                    onSearchCategory = if (auroraHoldToSearch) ::searchAuroraCategory else null,
                    ribbonState = auroraRibbonState,
                    moreState = auroraMoreState,
                )
                AuroraLibraryDrawer(
                    visible = auroraDrawerVisible,
                    categories = auroraCategories,
                    destination = auroraDestination,
                    onNavigate = ::navigateAuroraDestination,
                    onDismiss = {
                        auroraDrawerVisible = false
                        updateAuroraEdgeGestureExclusion()
                    },
                    onTopTracks = { navigateAuroraDestination(R.id.nav_detail_list, detailArgs(ContentType.TopTracks)) },
                    onRecentlyAdded = { navigateAuroraDestination(R.id.nav_detail_list, detailArgs(ContentType.RecentSongs)) },
                    profileSummary = profileSummary,
                    onProfile = { navigateAuroraDestination(R.id.nav_profile) },
                    libraryState = auroraDrawerLibraryState,
                    discoverState = auroraDrawerDiscoverState,
                    systemState = auroraDrawerSystemState,
                    onCustomizationChange = ::onAuroraDrawerCustomizationChange,
                )
            }
        }
        binding.auroraMoreOverlay.isVisible = true
        binding.auroraMoreOverlay.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.auroraMoreOverlay.setContent {
            SsilencceTheme {
                AuroraMoreMenuOverlay(
                    visible = auroraMoreExpanded,
                    onDismiss = { updateAuroraMoreExpanded(false) },
                    onAction = ::onAuroraMoreAction,
                )
            }
        }
    }

    fun showAuroraLibraryMenu() {
        if (!Preferences.isAuroraAppearance) return
        auroraEdgeSwipeTracking = false
        updateAuroraMoreExpanded(false)
        auroraDrawerVisible = true
        updateAuroraEdgeGestureExclusion()
    }

    fun dismissAuroraOverlay(): Boolean {
        if (!Preferences.isAuroraAppearance) return false
        if (auroraMoreExpanded) {
            updateAuroraMoreExpanded(false)
            return true
        }
        if (!auroraDrawerVisible) return false
        auroraDrawerVisible = false
        updateAuroraEdgeGestureExclusion()
        return true
    }

    private fun updateAuroraMoreExpanded(expanded: Boolean) {
        if (auroraMoreExpanded == expanded) return
        auroraMoreExpanded = expanded
        refreshNavigationHeightWithInsets()
        hideBottomSheet(isHiddenByDestination || playerViewModel.queue.isEmpty(), animate = true)
        updateAuroraContentVisibility()
        updateAuroraEdgeGestureExclusion()
    }

    private fun onAuroraMoreAction(action: AuroraMoreAction) {
        updateAuroraMoreExpanded(false)
        when (action) {
            AuroraMoreAction.Equalizer -> {
                navigateAuroraDestination(R.id.nav_equalizer)
            }

            AuroraMoreAction.SleepTimer -> {
                collapsePanel()
                findNavController(R.id.fragment_container).navigate(R.id.nav_sleep_timer)
            }

            AuroraMoreAction.Scan -> {
                scanAllPaths()
            }

            AuroraMoreAction.Settings -> {
                navigateAuroraDestination(R.id.nav_settings)
            }

            AuroraMoreAction.About -> {
                navigateAuroraDestination(R.id.nav_about)
            }

            AuroraMoreAction.CloseApp -> {
                closeAuroraApp()
            }
        }
    }

    private fun closeAuroraApp() {
        mediaControllerOwner.get()?.sendCustomCommand(
            SessionCommand(Playback.CLOSE_NOTIFICATION, Bundle.EMPTY),
            Bundle.EMPTY,
        )
        finishAndRemoveTask()
    }

    fun scanAllPaths() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.scan_media)
            .setMessage(R.string.scan_media_message)
            .setPositiveButton(R.string.scan_media_positive) { _, _ ->
                libraryViewModel.scanAllPaths(this).observe(this) {
                    showToast(R.string.scan_finished)
                }
            }.setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun onAuroraDrawerCustomizationChange(
        group: NavigationCustomizationGroup,
        state: NavigationCustomizationState,
    ) {
        Preferences.setNavigationCustomization(group, state)
        when (group) {
            NavigationCustomizationGroup.AuroraDrawerLibrary -> auroraDrawerLibraryState = state
            NavigationCustomizationGroup.AuroraDrawerDiscover -> auroraDrawerDiscoverState = state
            NavigationCustomizationGroup.AuroraDrawerSystem -> auroraDrawerSystemState = state
            else -> Unit
        }
    }

    fun navigateAuroraDestination(id: Int) {
        navigateAuroraDestination(id, null)
    }

    private fun navigateAuroraDestination(
        id: Int,
        arguments: Bundle?,
    ) {
        updateAuroraMoreExpanded(false)
        auroraDrawerVisible = false
        updateAuroraEdgeGestureExclusion()
        collapsePanel()
        val controller = findNavController(R.id.fragment_container)
        if (id == R.id.nav_search) {
            // Search is opened on top of wherever the user is. Popping to the start destination
            // (the tab behavior below) loses the origin, so Back would always land on Home.
            navigateAuroraSearch(controller, arguments)
            return
        }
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

    /**
     * Pushes Search without touching the destination below it, so Back returns to the origin
     * screen with its scroll/folder/tab state. A category search requested while Search is
     * already open replaces that search screen but keeps the same origin underneath.
     */
    private fun navigateAuroraSearch(
        controller: NavController,
        arguments: Bundle?,
    ) {
        if (controller.currentDestination?.id == R.id.nav_search) {
            if (arguments == null) {
                (currentFragment(R.id.fragment_container) as? IScrollHelper)?.scrollToTop()
                hideBottomSheet(isHiddenByDestination || playerViewModel.queue.isEmpty())
                return
            }
            controller.popBackStack(R.id.nav_search, true)
        }
        controller.navigate(
            R.id.nav_search,
            arguments,
            navOptions { launchSingleTop = true },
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
        // Only the mini player is interactive while collapsed; the empty peek area is a
        // transparent pass-through so bottom search fields keep receiving taps, and
        // updateBottomSheetDragGuard() blocks sheet drags that start outside the mini player.
        binding.sheetView.isClickable = false
        binding.sheetView.isFocusable = false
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
        updateAuroraEdgeGestureExclusion()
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
        refreshNavigationHeightWithInsets()
        val miniPlayerHeight = dip(R.dimen.mini_player_height)
        val bottomNavHeight = navigationHeight
        val accessoryHeight = if (isBottomNavVisible) bottomSearchAccessoryHeight else 0
        val auroraNavigationMargin = if (Preferences.isAuroraAppearance && isBottomNavVisible) bottomNavHeight else 0
        val miniPlayerWithAccessory = miniPlayerHeight + accessoryHeight

        val bottomInsets = windowInsets.getBottomInsets(this)
        val peekHeight = collapsedPeekHeight(isBottomNavVisible)
        if (hide) {
            cancelPeekAnimation()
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
                        animatePeekHeight(peekHeight)
                    } else {
                        cancelPeekAnimation()
                        bottomSheetBehavior.peekHeight = peekHeight
                    }
                    libraryViewModel.setLibraryMargins(
                        fabBottomMargin =
                            LibraryMargin(
                                margin = miniPlayerWithAccessory + bottomNavHeight,
                                additionalSpace = dip(R.dimen.fab_margin_top_left_right),
                                bottomInsets = windowInsets.getBottomInsets(this),
                            ),
                        bottomSheetMargin =
                            LibraryMargin(
                                margin = miniPlayerWithAccessory,
                                bottomInsets = windowInsets.getBottomInsets(this),
                                navigationMargin = auroraNavigationMargin,
                            ),
                    )
                } else {
                    if (animate) {
                        animatePeekHeight(peekHeight, bringPanelToFront = true)
                    } else {
                        cancelPeekAnimation()
                        bottomSheetBehavior.peekHeight = peekHeight
                        slidingPanel.bringToFront()
                    }
                    libraryViewModel.setLibraryMargins(
                        fabBottomMargin =
                            LibraryMargin(
                                margin = miniPlayerWithAccessory,
                                additionalSpace = dip(R.dimen.fab_margin_top_left_right),
                                bottomInsets = windowInsets.getBottomInsets(this),
                            ),
                        bottomSheetMargin =
                            LibraryMargin(
                                margin = miniPlayerWithAccessory,
                                bottomInsets = windowInsets.getBottomInsets(this),
                                navigationMargin = auroraNavigationMargin,
                            ),
                    )
                }
            }
        }
    }

    /**
     * Collapsed sheet height for the current chrome state. The navigation row is covered while
     * the Aurora keyboard is up, so the mini player sits directly above the pinned bottom search
     * field on the same offset the field uses; otherwise the normal navigation-row stack is kept.
     */
    private fun collapsedPeekHeight(
        isBottomNavVisible: Boolean,
        imeBottom: Int = imeBottomInsetState,
    ): Int {
        val miniPlayerHeight = dip(R.dimen.mini_player_height)
        val accessoryHeight = if (isBottomNavVisible) bottomSearchAccessoryHeight else 0
        val bottomInsets = windowInsets.getBottomInsets(this)
        // The legacy appearance keeps its navigation-row peek; only Aurora raises the mini player
        // above the keyboard.
        val ime = if (Preferences.isAuroraAppearance) imeBottom else 0
        val chrome =
            if (isBottomNavVisible) {
                maxOf(navigationHeightWithInsets, ime)
            } else {
                maxOf(bottomInsets, ime)
            }
        return chrome + miniPlayerHeight + accessoryHeight
    }

    private fun animatePeekHeight(
        target: Int,
        bringPanelToFront: Boolean = false,
    ) {
        cancelPeekAnimation()
        val animator = bottomSheetBehavior.peekHeightAnimate(target)
        peekHeightAnimator = animator
        animator.addListener(
            object : AnimatorListenerAdapter() {
                private var canceled = false

                override fun onAnimationCancel(animation: Animator) {
                    canceled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (!canceled && bringPanelToFront) slidingPanel.bringToFront()
                    if (peekHeightAnimator === animation) peekHeightAnimator = null
                }
            },
        )
    }

    private fun cancelPeekAnimation() {
        val animator = peekHeightAnimator
        peekHeightAnimator = null
        animator?.cancel()
    }

    private fun refreshNavigationHeightWithInsets() {
        val value = navigationHeight + (windowInsets?.getBottomInsets(this) ?: 0)
        if (navigationHeightWithInsetsState == value) return
        navigationHeightWithInsetsState = value
        // Pinned search fields follow a navigation/More row change through the shared shell
        // motion while the keyboard is hidden. While the IME owns the vertical offset they must
        // be re-pinned on the frame source instead.
        if (imeChromeRunning || imeChromeBottom > 0) {
            for (listener in imeChromeFrameListeners.toList()) listener(imeChromeBottom)
        }
    }

    private fun refreshImeBottomInset() {
        val value = ImeInsets.bottom(binding.root)
        if (imeBottomInsetState != value) imeBottomInsetState = value
        // The end state of the animation is dispatched before the animation starts, so applying
        // the chrome here would place it at the final position for one frame. Defer one frame:
        // a running animation claims the frame, otherwise (rotation, external keyboard or a
        // platform that resizes the window instead of animating the IME) the settled position is
        // applied in the next animation frame.
        scheduleImeChromeSettle()
    }

    private fun scheduleImeChromeSettle() {
        if (imeChromeSettlePosted) return
        imeChromeSettlePosted = true
        val generation = imeChromeFrameGeneration
        binding.root.postOnAnimation {
            imeChromeSettlePosted = false
            // A keyboard animation that started after this end-state dispatch is already
            // positioning the chrome frame by frame; applying the settled value here would fight
            // it for a frame.
            if (generation != imeChromeFrameGeneration) return@postOnAnimation
            applyImeChromeBottom(ImeInsets.bottom(binding.root), force = true)
        }
    }

    private fun onImeChromeAnimationStart() {
        imeChromeRunning = true
        // Claim the pending settled apply: the frames own the chrome from this animation on.
        imeChromeFrameGeneration++
        // The keyboard owns the vertical motion now; a navigation-row peek animation would fight
        // the per-frame values.
        cancelPeekAnimation()
    }

    private fun onImeChromeFrame(imeBottom: Int) {
        imeChromeFrameGeneration++
        applyImeChromeBottom(imeBottom)
    }

    private fun onImeChromeAnimationEnd() {
        imeChromeRunning = false
        val settled = ImeInsets.bottom(binding.root)
        if (imeBottomInsetState != settled) imeBottomInsetState = settled
        // A cancelled or interrupted animation can end away from its last progress frame.
        applyImeChromeBottom(settled, force = true)
    }

    /**
     * Publishes the animated IME height to the mini-player peek and the pinned search fields.
     * Called for every keyboard animation frame and once with the settled value when the window
     * changes the inset without animating. [force] re-notifies the hosts even when the IME value
     * is unchanged, which is needed when only the navigation/More row moved.
     */
    private fun applyImeChromeBottom(
        imeBottom: Int,
        force: Boolean = false,
    ) {
        val changed = imeChromeBottom != imeBottom
        if (changed) imeChromeBottom = imeBottom
        applyMiniPlayerImeOffset(imeBottom)
        if (!changed && !force) return
        for (listener in imeChromeFrameListeners.toList()) listener(imeBottom)
    }

    /**
     * Keeps the collapsed mini player directly above the pinned search field: the peek is the
     * shared chrome offset (navigation row or keyboard, whichever is higher) plus the mini player
     * and the bottom-search accessory. Written frame by frame while the IME animates, never
     * tweened, so it cannot lag behind or finish after the keyboard.
     */
    private fun applyMiniPlayerImeOffset(imeBottom: Int) {
        if (!Preferences.isAuroraAppearance) return
        if (!::bottomSheetBehavior.isInitialized) return
        if (panelState != STATE_COLLAPSED) return
        if (isHiddenByDestination || playerViewModel.queue.isEmpty()) return
        if (bottomSheetBehavior.peekHeight <= 0) return
        val target = collapsedPeekHeight(isBottomNavVisible, imeBottom)
        if (target != bottomSheetBehavior.peekHeight) bottomSheetBehavior.peekHeight = target
    }

    /**
     * Re-applies the collapsed peek after the keyboard changed. The navigation row is covered by
     * the IME, so the mini player anchors directly above the search field while the keyboard is
     * up and returns to the navigation-row stack once it is hidden.
     */
    private fun refreshCollapsedPeekHeight() {
        if (!::bottomSheetBehavior.isInitialized) return
        if (!Preferences.isAuroraAppearance) return
        if (panelState != STATE_COLLAPSED) return
        if (isHiddenByDestination || playerViewModel.queue.isEmpty()) return
        if (bottomSheetBehavior.peekHeight <= 0) return
        val target = collapsedPeekHeight(isBottomNavVisible)
        if (target != bottomSheetBehavior.peekHeight) animatePeekHeight(target)
    }

    fun collapsePanel() {
        panelState = STATE_COLLAPSED
    }

    fun expandPanel() {
        panelState = STATE_EXPANDED
    }

    fun getBottomSheetBehavior() = bottomSheetBehavior

    /**
     * Blocks bottom-sheet drags while the over-video lyrics surface is shown. BottomSheetBehavior
     * only protects touches inside its single detected nested-scrolling child (the cover pager in
     * the upper area); drags starting over the former player-controls area were intercepted by the
     * sheet instead of reaching the over-video lyrics list/plain block.
     */
    fun setVideoLyricsSheetDragLock(locked: Boolean) {
        if (videoLyricsSheetDragLocked == locked) return
        videoLyricsSheetDragLocked = locked
        applyVideoSheetDragLock()
    }

    /**
     * Temporarily blocks bottom-sheet drags while a hidden bottom-bar seek gesture is active
     * (horizontal seeking at the bottom edge must never collapse or dismiss the Now Playing sheet).
     */
    fun setVideoSeekDragLock(locked: Boolean) {
        if (videoSeekDragLocked == locked) return
        videoSeekDragLocked = locked
        applyVideoSheetDragLock()
    }

    private fun isVideoSheetDragLocked(): Boolean = videoLyricsSheetDragLocked || videoSeekDragLocked

    private fun applyVideoSheetDragLock() {
        if (!::bottomSheetBehavior.isInitialized) return
        val locked = isVideoSheetDragLocked()
        if (panelState != STATE_COLLAPSED) {
            bottomSheetBehavior.isDraggable = !locked
        } else if (!locked && !isAuroraOverlayVisible) {
            bottomSheetBehavior.isDraggable = true
        }
    }

    protected open fun onPanelCollapsed() {
        restoreMiniPlayerSheetOrder()
        bottomSheetBehavior.isDraggable = true
        setMiniPlayerAlphaProgress(0f)
        // restore values
        setLightStatusBar()
        setLightNavigationBar()
        playerFragment?.onHide()
        if (imeBottomInsetState > 0) refreshCollapsedPeekHeight()
    }

    protected open fun onPanelExpanded() {
        restoreMiniPlayerSheetOrder()
        bottomSheetBehavior.isDraggable = !isVideoSheetDragLocked()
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
            val wasPlayerExpanded = auroraPlayerExpanded
            auroraPlayerExpanded = panelState == STATE_EXPANDED || progress > .8f
            if (wasPlayerExpanded != auroraPlayerExpanded) updateAuroraEdgeGestureExclusion()
            navigationSurface.bringToFront()
            updateAuroraContentVisibility()
        } else if (!resources.isLandscape) {
            binding.navigationView.translationY = progress * 500
            binding.navigationView.alpha = alpha
        }
        val playerAlpha = (progress - 0.2F) / 0.2F
        binding.playerContainer.alpha = playerAlpha
        // Collapsed: the full player must not intercept taps meant for a bottom search field.
        binding.playerContainer.isInvisible = playerAlpha <= 0f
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
        if (playerFragment?.handleLyricsFullscreenBack() == true) return true
        if (panelState == STATE_EXPANDED || (panelState == STATE_SETTLING && panelStateBefore != STATE_EXPANDED)) {
            collapsePanel()
            return true
        }
        return false
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (Preferences.isAuroraAppearance) {
            updateBottomSheetDragGuard(event)
            if (auroraEdgeSwipeClaimed) {
                if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                    auroraEdgeSwipeClaimed = false
                    auroraEdgeSwipeTracking = false
                }
                return true
            }
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    auroraEdgeSwipeTracking = canStartAuroraEdgeSwipe(event)
                    if (auroraEdgeSwipeTracking) {
                        auroraEdgeSwipeStartX = event.x
                        auroraEdgeSwipeStartY = event.y
                    }
                }

                MotionEvent.ACTION_MOVE -> {
                    if (auroraEdgeSwipeTracking) {
                        val dx = event.x - auroraEdgeSwipeStartX
                        val dy = event.y - auroraEdgeSwipeStartY
                        when {
                            dx < -auroraEdgeSwipeSlop -> {
                                auroraEdgeSwipeTracking = false
                            }

                            abs(dy) > abs(dx) && abs(dy) > auroraEdgeSwipeSlop -> {
                                auroraEdgeSwipeTracking = false
                            }

                            dx > auroraEdgeSwipeSlop * 2 && dx > abs(dy) * 1.5f -> {
                                auroraEdgeSwipeTracking = false
                                auroraEdgeSwipeClaimed = true
                                showAuroraLibraryMenu()
                                MotionEvent.obtain(event).also { cancel ->
                                    cancel.action = MotionEvent.ACTION_CANCEL
                                    super.dispatchTouchEvent(cancel)
                                    cancel.recycle()
                                }
                                return true
                            }
                        }
                    }
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL,
                -> {
                    auroraEdgeSwipeTracking = false
                }
            }
        }
        return super.dispatchTouchEvent(event)
    }

    /**
     * With a pinned bottom search field the collapsed sheet's peek also covers the field. Only a
     * gesture that starts on the mini player may drag/expand the sheet; everywhere else the
     * coordinator must ignore the vertical drag so the search field (and the empty gap) keep it.
     * Activity dispatch is used because the gesture target may live behind the sheet and the sheet
     * itself never receives the matching UP event.
     */
    private fun updateBottomSheetDragGuard(event: MotionEvent) {
        if (!::bottomSheetBehavior.isInitialized) return
        if (panelState != STATE_COLLAPSED) {
            bottomSheetBehavior.isDraggable = !isVideoSheetDragLocked()
            restoreMiniPlayerSheetOrder()
            return
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val onMiniPlayer = isTouchOnMiniPlayer(event)
                bottomSheetBehavior.isDraggable =
                    !isAuroraOverlayVisible &&
                    (bottomSearchAccessoryHeight == 0 || onMiniPlayer)
                // BottomSheetBehavior's ViewDragHelper only captures the topmost direct
                // CoordinatorLayout child. The full-screen More overlay is above the sheet, so
                // raise the sheet for this gesture; otherwise the mini player can never drag it.
                if (onMiniPlayer && !isAuroraOverlayVisible && !miniPlayerSheetRaised) {
                    miniPlayerSheetRaised = true
                    slidingPanel.bringToFront()
                }
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL,
            -> {
                bottomSheetBehavior.isDraggable = true
                restoreMiniPlayerSheetOrder()
            }
        }
    }

    private fun restoreMiniPlayerSheetOrder() {
        if (!miniPlayerSheetRaised) return
        miniPlayerSheetRaised = false
        binding.auroraMoreOverlay.bringToFront()
        navigationSurface.bringToFront()
    }

    private fun isTouchOnMiniPlayer(event: MotionEvent): Boolean {
        val miniPlayer = miniPlayerFragment?.view ?: return false
        if (!miniPlayer.isShown) return false
        return miniPlayer.getGlobalVisibleRect(miniPlayerTouchBounds) &&
            miniPlayerTouchBounds.contains(event.rawX.toInt(), event.rawY.toInt())
    }

    /**
     * Left-edge swipe-to-open-drawer. The player sheet and horizontally interactive screens are
     * excluded so the gesture never competes with the panel or queue swipe actions.
     */
    private fun canStartAuroraEdgeSwipe(event: MotionEvent): Boolean {
        if (auroraMoreExpanded || auroraDrawerVisible || auroraPlayerExpanded) return false
        if (panelState != STATE_COLLAPSED) return false
        if (auroraDestination !in AURORA_DRAWER_EDGE_DESTINATIONS) return false
        if (event.x > auroraEdgeSwipeWidth) return false
        val visibleRect = Rect()
        return !(binding.sheetView.getGlobalVisibleRect(visibleRect) && visibleRect.contains(event.rawX.toInt(), event.rawY.toInt()))
    }

    /**
     * The platform back gesture owns the screen edge unless the app asks to exclude it. Exclude
     * the same left strip as [canStartAuroraEdgeSwipe] only while the Aurora drawer is reachable,
     * so the existing recognizer receives edge swipes instead of the system navigating back.
     *
     * Android grants at least 200 dp of exclusion along a vertical edge, measured by height, so
     * a centered band inside that limit is used instead of a full-height request (which the
     * platform would truncate).
     */
    private fun updateAuroraEdgeGestureExclusion() {
        if (!::binding.isInitialized) return
        if (!Preferences.isAuroraAppearance || !auroraWindowResumed || !::bottomSheetBehavior.isInitialized) {
            clearAuroraEdgeGestureExclusion()
            return
        }
        val root = binding.root
        if (root.width <= 0 || root.height <= 0) {
            clearAuroraEdgeGestureExclusion()
            return
        }
        val systemGestureLeft =
            windowInsets?.getInsets(WindowInsetsCompat.Type.systemGestures())?.left ?: 0
        val imeVisible = windowInsets?.isVisible(WindowInsetsCompat.Type.ime()) == true
        val drawerReachable =
            systemGestureLeft > 0 &&
                !imeVisible &&
                auroraDestination in AURORA_DRAWER_EDGE_DESTINATIONS &&
                panelState == STATE_COLLAPSED &&
                !auroraPlayerExpanded &&
                !isAuroraOverlayVisible
        if (!drawerReachable) {
            clearAuroraEdgeGestureExclusion()
            return
        }
        val width = minOf(root.width, auroraEdgeSwipeWidth)
        val height = minOf(root.height, AURORA_EDGE_EXCLUSION_HEIGHT_DP.dp(resources))
        val top = (root.height - height) / 2
        auroraEdgeExclusionRect.set(0, top, width, top + height)
        if (auroraEdgeExclusionApplied && auroraEdgeExclusionAppliedRect == auroraEdgeExclusionRect) return
        auroraEdgeExclusionAppliedRect.set(auroraEdgeExclusionRect)
        auroraEdgeExclusionApplied = true
        ViewCompat.setSystemGestureExclusionRects(
            root,
            listOf(Rect(auroraEdgeExclusionRect)),
        )
    }

    private fun clearAuroraEdgeGestureExclusion() {
        if (!auroraEdgeExclusionApplied) return
        auroraEdgeExclusionApplied = false
        if (::binding.isInitialized) {
            ViewCompat.setSystemGestureExclusionRects(binding.root, emptyList())
        }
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

            NOW_PLAYING_IMAGE_CORNER_RADIUS,
            UI_COVER_SHAPE,
            -> {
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
                    STATE_EXPANDED -> {
                        cancelPeekAnimation()
                        onPanelExpanded()
                    }

                    STATE_COLLAPSED -> {
                        cancelPeekAnimation()
                        onPanelCollapsed()
                    }

                    STATE_HIDDEN -> {
                        playerViewModel.clearQueue(QueueClearingBehavior.RemoveAllSongs)
                    }
                }
                updateAuroraEdgeGestureExclusion()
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
        private const val AURORA_EDGE_SWIPE_WIDTH_DP = 20

        /**
         * Android grants at least 200 dp of gesture exclusion along a vertical edge, so the
         * requested left-edge band is kept within that platform limit and centered vertically.
         */
        private const val AURORA_EDGE_EXCLUSION_HEIGHT_DP = 200

        /**
         * Destinations with a pinned bottom quick-search field. Ghost search and Search use a
         * top bar field, Home has none, so they are deliberately not listed.
         */
        private val AURORA_BOTTOM_SEARCH_DESTINATIONS =
            setOf(
                R.id.nav_queue,
                R.id.nav_songs,
                R.id.nav_albums,
                R.id.nav_artists,
                R.id.nav_album_artists,
                R.id.nav_composers,
                R.id.nav_genres,
                R.id.nav_years,
                R.id.nav_playlists,
                R.id.nav_folders,
                R.id.nav_album_detail,
                R.id.nav_artist_detail,
                R.id.nav_genre_detail,
                R.id.nav_playlist_detail,
                R.id.nav_year_detail,
                R.id.nav_folder_detail,
                R.id.nav_detail_list,
            )

        /** Top-level library destinations where the edge swipe opens the Aurora drawer. */
        private val AURORA_DRAWER_EDGE_DESTINATIONS =
            setOf(
                R.id.nav_home,
                R.id.nav_songs,
                R.id.nav_albums,
                R.id.nav_artists,
                R.id.nav_album_artists,
                R.id.nav_composers,
                R.id.nav_playlists,
                R.id.nav_genres,
                R.id.nav_years,
                R.id.nav_folders,
            )
    }
}
