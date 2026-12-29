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

import android.animation.AnimatorSet
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.AnimatedVectorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.CallSuper
import androidx.annotation.LayoutRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.Toolbar
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.os.postDelayed
import androidx.core.view.animation.PathInterpolatorCompat
import androidx.core.view.drawToBitmap
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.findNavController
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import androidx.preference.PreferenceManager
import coil3.load
import coil3.request.allowHardware
import coil3.request.allowRgb565
import coil3.request.bitmapConfig
import coil3.request.crossfade
import coil3.request.transformations
import coil3.size.Precision
import coil3.size.Scale
import com.commit451.coiltransformations.BlurTransformation
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.button.MaterialButton
import com.ssilencce.R
import com.ssilencce.core.model.MediaEvent
import com.ssilencce.core.model.PaletteColor
import com.ssilencce.core.model.action.NowPlayingAction
import com.ssilencce.core.model.action.QuickAccessAction
import com.ssilencce.core.model.edits.ImageEdit
import com.ssilencce.core.model.player.PlayerColorScheme
import com.ssilencce.core.model.player.PlayerColorSchemeMode
import com.ssilencce.core.model.player.PlayerTintTarget
import com.ssilencce.core.model.theme.NowPlayingScreen
import com.ssilencce.core.model.video.SongVideoConfig
import com.ssilencce.core.model.video.SongVideoDisplayMode
import com.ssilencce.core.palette.PlayerBackgroundColor
import com.ssilencce.data.local.EditTarget
import com.ssilencce.data.local.notes.SongNotesRepository
import com.ssilencce.data.local.repository.AlbumGroupingPolicy
import com.ssilencce.data.local.video.SongVideoStore
import com.ssilencce.data.model.Genre
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.currentFragment
import com.ssilencce.extensions.isPowerSaveMode
import com.ssilencce.extensions.keepScreenOn
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.media.albumArtistName
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.extensions.media.displayArtistName
import com.ssilencce.extensions.media.isArtistNameUnknown
import com.ssilencce.extensions.media.nowPlayingAlbumName
import com.ssilencce.extensions.media.nowPlayingTitle
import com.ssilencce.extensions.navigation.albumDetailArgs
import com.ssilencce.extensions.navigation.artistDetailArgs
import com.ssilencce.extensions.navigation.findActivityNavController
import com.ssilencce.extensions.navigation.genreDetailArgs
import com.ssilencce.extensions.observeKeyAsState
import com.ssilencce.extensions.resources.animateBackgroundColor
import com.ssilencce.extensions.resources.animateTintColor
import com.ssilencce.extensions.resources.inflateMenu
import com.ssilencce.extensions.resources.setMarquee
import com.ssilencce.extensions.showToast
import com.ssilencce.extensions.utilities.buildInfoString
import com.ssilencce.extensions.whichFragment
import com.ssilencce.playback.cast.CastPlaybackProvider
import com.ssilencce.playback.equalizer.EqualizerManager
import com.ssilencce.ui.component.compose.QuickAccessRow
import com.ssilencce.ui.component.compose.aurora.rememberAuroraMotionScale
import com.ssilencce.ui.component.compose.container.AuroraChoiceDialogFragment
import com.ssilencce.ui.component.feedback.AuroraFeedback
import com.ssilencce.ui.component.feedback.attachViewFeedbackAnchor
import com.ssilencce.ui.component.menu.newPopupMenu
import com.ssilencce.ui.component.menu.onSongMenu
import com.ssilencce.ui.dialogs.WebSearchDialog
import com.ssilencce.ui.dialogs.playlists.AddToPlaylistDialog
import com.ssilencce.ui.dialogs.songs.DeleteSongsDialog
import com.ssilencce.ui.screen.MainActivity
import com.ssilencce.ui.screen.edits.ImageEditPrefills
import com.ssilencce.ui.screen.edits.ImageEditorDialogFragment
import com.ssilencce.ui.screen.equalizer.EqualizerFragment
import com.ssilencce.ui.screen.equalizer.EqualizerFragmentArgs
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.ui.screen.lyrics.InlineLyricsLayer
import com.ssilencce.ui.screen.lyrics.InlineLyricsLayout
import com.ssilencce.ui.screen.lyrics.LyricsEditorFragmentArgs
import com.ssilencce.ui.screen.lyrics.LyricsTopControls
import com.ssilencce.ui.screen.lyrics.LyricsUiState
import com.ssilencce.ui.screen.lyrics.LyricsViewModel
import com.ssilencce.ui.screen.lyrics.PlayerLyricsFullscreenOverlay
import com.ssilencce.ui.screen.lyrics.VideoLyricsVisibilityButton
import com.ssilencce.ui.screen.lyrics.hasDisplayableLyrics
import com.ssilencce.ui.screen.lyrics.lineStartsOrNull
import com.ssilencce.ui.screen.lyrics.lyricsTopControlsInsets
import com.ssilencce.ui.screen.lyrics.rememberVideoLyricsTopLayout
import com.ssilencce.ui.screen.lyrics.selectableLines
import com.ssilencce.ui.screen.notes.SongNotesFragmentArgs
import com.ssilencce.ui.screen.player.AbRepeatToggleResult
import com.ssilencce.ui.screen.player.BackgroundColorDialogFragment
import com.ssilencce.ui.screen.player.PlayerGesturesController
import com.ssilencce.ui.screen.player.PlayerGesturesController.GestureType
import com.ssilencce.ui.screen.player.PlayerScreenshot
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.screen.player.SeekToDialogFragment
import com.ssilencce.ui.screen.player.art.FullScreenArtDialogFragment
import com.ssilencce.ui.screen.player.cover.CoverPagerFragment
import com.ssilencce.ui.screen.player.screencast.ScreencastManager
import com.ssilencce.ui.screen.player.screencast.ScreencastPickerDialogFragment
import com.ssilencce.ui.screen.player.share.InstagramStoryShare
import com.ssilencce.ui.screen.player.video.LegacyVideoChromeController
import com.ssilencce.ui.screen.player.video.SongVideoActions
import com.ssilencce.ui.screen.player.video.VIDEO_CHROME_FADE_MS
import com.ssilencce.ui.screen.player.video.VideoHiddenBottomBar
import com.ssilencce.ui.screen.player.video.VideoHiddenTapCatcher
import com.ssilencce.ui.screen.player.video.rememberAnimationsEnabled
import com.ssilencce.ui.screen.tageditor.SongTagEditorActivity
import com.ssilencce.ui.theme.PlayerTheme
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.util.ANIMATE_PLAYER_CONTROL
import com.ssilencce.util.KEEP_SCREEN_ON_NOW_PLAYING
import com.ssilencce.util.NOW_PLAYING_EXTRA_INFO
import com.ssilencce.util.NOW_PLAYING_QUICK_ACCESS
import com.ssilencce.util.Preferences
import com.ssilencce.util.SONG_VIDEO_DISPLAY_MODE
import com.ssilencce.util.TagWebsiteFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel

private const val SHARE_NOW_PLAYING_REQUEST = "share_now_playing_request"
private const val SHARE_NOW_PLAYING_TAG = "SHARE_NOW_PLAYING"

/**
 * @author Christians M. A. (mardous)
 */
abstract class AbsPlayerFragment(
    @LayoutRes layoutRes: Int,
) : Fragment(layoutRes),
    Toolbar.OnMenuItemClickListener,
    PlayerGesturesController.Listener,
    CoverPagerFragment.Callbacks {
    val playerViewModel: PlayerViewModel by activityViewModel()
    val libraryViewModel: LibraryViewModel by activityViewModel()
    private val lyricsViewModel: LyricsViewModel by activityViewModel()
    private val songNotesRepository: SongNotesRepository by inject()
    private val screencastManager: ScreencastManager by inject()
    private val equalizerManager: EqualizerManager by inject()

    private var gesturesController: PlayerGesturesController? = null
    private var coverFragment: CoverPagerFragment? = null
    private var inflatedPopupMenu: PopupMenu? = null

    internal val isPlayerShown: Boolean
        get() = playerShown

    internal fun setCoverPlayerVisible(visible: Boolean) {
        coverFragment?.onPlayerVisibilityChanged(visible)
    }

    internal fun currentCoverSizeForVideo(): Pair<Int, Int>? = coverFragment?.currentCoverSize()

    protected abstract val colorSchemeMode: PlayerColorSchemeMode
    protected open val playerControlsFragment: AbsPlayerControlsFragment? = null

    protected open val playerToolbar: Toolbar?
        get() = null

    protected open val blurView: ImageView?
        get() = null

    private var colorAnimatorSet: AnimatorSet? = null
    private var playerShown = false
    private var lyricsVisible by mutableStateOf(false)
    private var videoOnlyLyricsVisible by mutableStateOf(false)
    protected val lyricsShownForUi: Boolean
        get() = lyricsVisible || videoOnlyLyricsVisible
    private var lyricsFullscreen = false
    private var videoBackdropActive by mutableStateOf(false)
    private var videoLyricsOverlay: ComposeView? = null
    private var legacyHiddenOverlay: ComposeView? = null
    private var legacyChromeController: LegacyVideoChromeController? = null
    private var videoOverlayNavigationHeightPx: Int = 0
    private var videoOverlayApplyWindowInsets: Boolean = true

    /** Aurora hosts the auto-hiding video chrome inside its Compose player screen. */
    protected open val handlesVideoChromeInCompose: Boolean
        get() = false
    private var currentCoverColor by mutableStateOf<PaletteColor?>(null)
    private var currentSongPalette: PaletteColor? = null
    private var paletteSongId: Long = -1L
    private var effectiveColorSongId: Long = -1L
    private var quickAccessOverlay: ComposeView? = null
    private var lyricsTopControlsOverlay: ComposeView? = null
    private var lyricsFullscreenOverlay: ComposeView? = null
    private val lyricsFullscreenSiblings = mutableMapOf<View, Int>()
    private var legacyBottomChromeView: View? = null
    private var legacyBottomChromeAnchorDetach: (() -> Unit)? = null

    private val preferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                KEEP_SCREEN_ON_NOW_PLAYING -> {
                    applyKeepScreenOn()
                }

                SONG_VIDEO_DISPLAY_MODE -> {
                    updateCurrentSongMenuItems()
                }
            }
        }

    @CallSuper
    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        childFragmentManager.setFragmentResultListener(SHARE_NOW_PLAYING_REQUEST, viewLifecycleOwner) { _, result ->
            shareNowPlaying(
                square = result.getInt(AuroraChoiceDialogFragment.RESULT_SELECTED_INDEX) == 1,
            )
        }
        onCreateChildFragments()
        onPrepareViewGestures(view)
        setupQuickAccessOverlay(view)
        setupLyricsTopControlsOverlay(view)
        val overlayHost: View = if (view is ViewGroup) videoOverlayHost(view) else view
        if (!handlesVideoChromeInCompose && view is ViewGroup) {
            val chromeRoot = videoOverlayHost(view)
            legacyChromeController =
                LegacyVideoChromeController(
                    activity = activity,
                    root = chromeRoot,
                    playerViewModel = playerViewModel,
                    keepAliveViews = { setOfNotNull(lyricsFullscreenOverlay, videoLyricsOverlay, legacyHiddenOverlay) },
                    anchorViews = { listOf(coverFragment?.view, coverFragment?.backgroundVideoHostView()) },
                    onHiddenChanged = {
                        updateLegacyHiddenOverlayVisibility()
                        updateLyricsTopControlsVisibility()
                    },
                )
            setupLegacyHiddenOverlay(chromeRoot)
        }
        setupVideoLyricsOverlay(overlayHost)
        setupLyricsFullscreenOverlay(view)
        legacyBottomChromeView = findLegacyBottomChrome(view)
        Preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
        playerShown = (activity as? MainActivity)?.panelState == BottomSheetBehavior.STATE_EXPANDED
        legacyChromeController?.setPlayerShown(playerShown)
        legacyChromeController?.onVideoBackdropChanged(videoBackdropActive)
        updateLyricsTopControlsVisibility()
        coverFragment?.onPlayerVisibilityChanged(playerShown)
        applyKeepScreenOn()
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.videoChromeHidden,
                playerViewModel.videoLyricsNavigation,
            ) { _, navigation -> navigation }
                .collect { navigation ->
                    legacyChromeController?.setNavigationActive(navigation)
                    updateLegacyHiddenOverlayVisibility()
                    updateLyricsTopControlsVisibility()
                }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.lyricsFullscreen.collect { fullscreen ->
                if (fullscreen && videoBackdropActive) {
                    playerViewModel.setLyricsFullscreen(false)
                    ensureVideoLyricsInlineShown()
                    return@collect
                }
                lyricsFullscreen = fullscreen
                legacyChromeController?.setLyricsFullscreen(fullscreen)
                updateLegacyFeedbackAnchor()
                updateLyricsTopControlsVisibility()
                coverFragment?.setVideoSuppressed(fullscreen)
                applyKeepScreenOn()
                playerToolbar?.menu?.onLyricsVisibilityChang(lyricsVisible || fullscreen || videoOnlyLyricsVisible)
                lyricsFullscreenOverlay?.let { overlay ->
                    if (view is ViewGroup) {
                        if (fullscreen) {
                            for (index in 0 until view.childCount) {
                                val child = view.getChildAt(index)
                                if (child === overlay) {
                                    child.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                                } else {
                                    if (!lyricsFullscreenSiblings.containsKey(child)) {
                                        lyricsFullscreenSiblings[child] = child.importantForAccessibility
                                    }
                                    child.importantForAccessibility =
                                        View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                                }
                            }
                        } else {
                            lyricsFullscreenSiblings.forEach { (child, value) ->
                                child.importantForAccessibility = value
                            }
                            lyricsFullscreenSiblings.clear()
                        }
                    }
                    overlay.animate().cancel()
                    if (fullscreen) {
                        overlay.isVisible = true
                        overlay.alpha = 0f
                        overlay.scaleX = .96f
                        overlay.scaleY = .96f
                        overlay
                            .animate()
                            .alpha(1f)
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(240)
                            .setInterpolator(PathInterpolatorCompat.create(.4f, 0f, .2f, 1f))
                            .start()
                    } else if (overlay.isVisible) {
                        overlay
                            .animate()
                            .alpha(0f)
                            .setDuration(160)
                            .withEndAction { overlay.isVisible = false }
                            .start()
                    }
                }
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            SongVideoStore.revision.collect {
                updateCurrentSongMenuItems()
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.mediaEvent
                .filter { it == MediaEvent.FavoriteContentChanged }
                .collect {
                    updateIsFavorite(withAnim = true)
                }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect { song ->
                updateIsFavorite(withAnim = false)
                updateCurrentSongMenuItems()
                if (song.id != effectiveColorSongId) {
                    effectiveColorSongId = song.id
                    // Keep a palette that already belongs to the incoming song (it can arrive
                    // before the ViewModel switches currentSongFlow).
                    if (paletteSongId != song.id) {
                        currentSongPalette = null
                        paletteSongId = -1L
                    }
                    refreshEffectiveCoverColor()
                }
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.songBackgroundColor.collect {
                refreshEffectiveCoverColor()
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.songBackgroundPreview.collect {
                refreshEffectiveCoverColor()
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                applyColorScheme(scheme)?.start()
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.currentSongFlow,
                playerViewModel.colorSchemeFlow,
            ) { song, scheme -> Pair(song, scheme) }
                .filter { (song, scheme) -> song.id != -1L && scheme != PlayerColorScheme.Unspecified }
                .collect { (song, scheme) ->
                    applyBlur(song, scheme)
                }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            equalizerManager.balanceState.collect {
                if (playerShown) showBalanceHintIfNeeded()
            }
        }
    }

    @CallSuper
    protected open fun onCreateChildFragments() {
        coverFragment = whichFragment(R.id.playerAlbumCoverFragment)
        coverFragment?.setCallbacks(this)
    }

    protected open fun onPrepareViewGestures(view: View) {
        gesturesController =
            PlayerGesturesController(
                context = view.context,
                acceptedGestures =
                    setOf(
                        GestureType.Fling(GestureType.Fling.DIRECTION_UP),
                        GestureType.Fling(GestureType.Fling.DIRECTION_LEFT),
                        GestureType.Fling(GestureType.Fling.DIRECTION_RIGHT),
                    ),
                listener = this,
            )
        view.setOnTouchListener(gesturesController)
    }

    internal fun inflateMenuInView(view: View?): PopupMenu? {
        if (view != null) {
            if (view is Toolbar) {
                view.inflateMenu(R.menu.menu_now_playing, this) {
                    onMenuInflated(it)
                }
            } else {
                val popupMenu =
                    newPopupMenu(view, R.menu.menu_now_playing) {
                        onMenuInflated(it)
                    }.also { popupMenu ->
                        popupMenu.setOnMenuItemClickListener { onMenuItemClick(it) }
                    }
                inflatedPopupMenu = popupMenu
                view.setOnClickListener {
                    updateCurrentSongMenuItems(popupMenu.menu)
                    popupMenu.show()
                }
                return popupMenu
            }
        }
        return null
    }

    @CallSuper
    protected open fun onMenuInflated(menu: Menu) {
        CastPlaybackProvider.get(requireContext()).setupMenu(menu, R.id.action_cast)
        menu.findItem(R.id.action_screencast)?.apply {
            isCheckable = true
            isChecked = screencastManager.isActive
        }
        menu.findItem(R.id.action_share_instagram_story)?.isVisible = InstagramStoryShare.isAvailable(requireContext())
        updateCurrentSongMenuItems(menu)
    }

    // Classic styles inflate the menu before the asynchronous queue publishes its current song.
    private fun updateCurrentSongMenuItems() {
        playerToolbar?.menu?.let { updateCurrentSongMenuItems(it) }
        inflatedPopupMenu?.menu?.let { updateCurrentSongMenuItems(it) }
    }

    private fun updateCurrentSongMenuItems(menu: Menu) {
        val song = playerViewModel.currentSong
        val hasSong = song != Song.emptySong
        val hostContext = context ?: return
        val hasVideo = hasSong && SongVideoStore.hasVideo(hostContext, song.id)
        val configLoaded = SongVideoStore.isConfigLoaded()
        val config = if (hasVideo && configLoaded) SongVideoStore.config(hostContext, song.id) else SongVideoConfig.Default
        menu.findItem(R.id.action_remove_song_video)?.isVisible = hasVideo
        menu.findItem(R.id.action_song_video_visibility)?.apply {
            isVisible = hasVideo
            if (hasVideo && configLoaded) {
                setTitle(
                    if (config.showVideo) {
                        R.string.action_song_video_show_cover
                    } else {
                        R.string.action_song_video_show_video
                    },
                )
            }
        }
        menu.findItem(R.id.action_song_video_adjust)?.isVisible = hasVideo
        menu.findItem(R.id.action_song_video_song_display)?.apply {
            isVisible = hasVideo
            if (hasVideo && configLoaded) {
                val globalFullscreen = Preferences.songVideoDisplayMode == SongVideoDisplayMode.FullscreenBackground
                setTitle(
                    when (config.requestedDisplayMode()) {
                        null -> {
                            if (globalFullscreen) {
                                R.string.action_song_video_song_cover
                            } else {
                                R.string.action_song_video_song_fullscreen
                            }
                        }

                        SongVideoDisplayMode.FullscreenBackground -> {
                            R.string.action_song_video_song_cover
                        }

                        SongVideoDisplayMode.InCover -> {
                            R.string.action_song_video_song_default
                        }
                    },
                )
            }
        }
        menu.findItem(R.id.action_song_video_display)?.apply {
            val fullscreen = Preferences.songVideoDisplayMode == SongVideoDisplayMode.FullscreenBackground
            isChecked = fullscreen
            setTitle(
                if (fullscreen) {
                    R.string.action_song_video_display_cover
                } else {
                    R.string.action_song_video_display_fullscreen
                },
            )
        }
        menu.findItem(R.id.action_create_edit)?.isVisible = hasSong
        menu.onLyricsVisibilityChang(lyricsVisible || videoOnlyLyricsVisible)
    }

    protected fun Menu.setShowAsAction(
        itemId: Int,
        mode: Int = MenuItem.SHOW_AS_ACTION_IF_ROOM,
    ) {
        findItem(itemId)?.setShowAsAction(mode)
    }

    override fun onMenuItemClick(menuItem: MenuItem): Boolean {
        val currentSong = playerViewModel.currentSong
        return when (menuItem.itemId) {
            R.id.action_playing_queue -> {
                onQuickActionEvent(NowPlayingAction.OpenPlayQueue)
                true
            }

            R.id.action_favorite -> {
                onQuickActionEvent(NowPlayingAction.ToggleFavoriteState)
                true
            }

            R.id.action_cast -> {
                CastPlaybackProvider.get(requireContext()).showDeviceChooser(requireActivity())
                true
            }

            R.id.action_screencast -> {
                if (!childFragmentManager.isStateSaved) {
                    ScreencastPickerDialogFragment
                        .newInstance()
                        .show(childFragmentManager, ScreencastPickerDialogFragment.TAG)
                }
                true
            }

            R.id.action_show_lyrics -> {
                onQuickActionEvent(NowPlayingAction.Lyrics)
                true
            }

            R.id.action_lyrics_editor -> {
                onQuickActionEvent(NowPlayingAction.LyricsEditor)
                true
            }

            R.id.action_sound_settings -> {
                onQuickActionEvent(NowPlayingAction.SoundSettings)
                true
            }

            R.id.action_sleep_timer -> {
                onQuickActionEvent(NowPlayingAction.SleepTimer)
                true
            }

            R.id.action_play_again -> {
                playerViewModel.schedulePlayAgainForCurrentSong()
                true
            }

            R.id.action_pause_after_this_song -> {
                playerViewModel.pauseAfterSong(currentSong)
                true
            }

            R.id.action_load_next_and_pause -> {
                playerViewModel.loadNextSongAndPause()
                true
            }

            R.id.action_ab_repeat -> {
                when (val result = playerViewModel.toggleAbRepeatPoint()) {
                    is AbRepeatToggleResult.PointASet -> {
                        showToast(
                            getString(
                                R.string.ab_repeat_point_a_set,
                                result.positionMs.asReadableDuration(),
                            ),
                        )
                    }

                    is AbRepeatToggleResult.RangeSet -> {
                        showToast(
                            getString(
                                R.string.ab_repeat_range_set,
                                result.startMs.asReadableDuration(),
                                result.endMs.asReadableDuration(),
                            ),
                        )
                    }

                    AbRepeatToggleResult.Cleared -> {
                        showToast(R.string.ab_repeat_cleared)
                    }

                    AbRepeatToggleResult.TooClose -> {
                        showToast(R.string.ab_repeat_too_close)
                    }

                    AbRepeatToggleResult.Unavailable -> {
                        Unit
                    }
                }
                true
            }

            R.id.action_tag_editor -> {
                onQuickActionEvent(NowPlayingAction.TagEditor)
                true
            }

            R.id.action_web_search -> {
                onQuickActionEvent(NowPlayingAction.WebSearch)
                true
            }

            R.id.action_go_to_album -> {
                onQuickActionEvent(NowPlayingAction.OpenAlbum)
                true
            }

            R.id.action_go_to_artist -> {
                onQuickActionEvent(NowPlayingAction.OpenArtist)
                true
            }

            R.id.action_go_to_genre -> {
                libraryViewModel.genreBySong(currentSong).observe(viewLifecycleOwner) { genre ->
                    goToGenre(requireActivity(), genre)
                }
                true
            }

            R.id.action_equalizer -> {
                openEqualizer()
                true
            }

            R.id.action_fullscreen_art -> {
                showFullScreenArt()
                true
            }

            R.id.action_set_song_video -> {
                SongVideoActions.pick(this, currentSong)
                true
            }

            R.id.action_remove_song_video -> {
                SongVideoActions.remove(this, currentSong)
                true
            }

            R.id.action_song_video_visibility -> {
                SongVideoActions.toggleVisibility(this, currentSong)
                true
            }

            R.id.action_song_video_adjust -> {
                SongVideoActions.adjust(this, currentSong)
                true
            }

            R.id.action_song_video_song_display -> {
                SongVideoActions.cycleSongDisplayMode(this, currentSong)
                true
            }

            R.id.action_song_video_display -> {
                val nextMode =
                    if (Preferences.songVideoDisplayMode == SongVideoDisplayMode.InCover) {
                        SongVideoDisplayMode.FullscreenBackground
                    } else {
                        SongVideoDisplayMode.InCover
                    }
                Preferences.songVideoDisplayMode = nextMode
                updateCurrentSongMenuItems()
                if (nextMode == SongVideoDisplayMode.FullscreenBackground && currentSong.id > 0L) {
                    SongVideoActions.openAdjustIfFullscreenActive(this, currentSong, nextMode)
                }
                true
            }

            R.id.action_background_color -> {
                if (!childFragmentManager.isStateSaved) {
                    BackgroundColorDialogFragment
                        .newInstance()
                        .show(childFragmentManager, BackgroundColorDialogFragment.TAG)
                }
                true
            }

            R.id.action_seek_to -> {
                SeekToDialogFragment.show(childFragmentManager)
                true
            }

            R.id.action_add_bookmark -> {
                onQuickActionEvent(NowPlayingAction.AddBookmark)
                true
            }

            R.id.action_song_notes -> {
                onQuickActionEvent(NowPlayingAction.SongNotes)
                true
            }

            R.id.action_share_now_playing -> {
                showShareNowPlayingDialog()
                true
            }

            R.id.action_create_edit -> {
                val lyricLines =
                    lyricsViewModel.lyricsUiState.value
                        .selectableLines()
                val lines = lyricLines.map { it.text }
                ImageEditorDialogFragment.show(
                    fragmentManager = childFragmentManager,
                    song = currentSong,
                    allLines = lines,
                    selectedLines = lines.take(ImageEdit.MAX_LINES),
                    lineStarts = lyricLines.lineStartsOrNull(),
                )
                true
            }

            R.id.action_share_instagram_story -> {
                openInstagramStoryCover()
                true
            }

            else -> {
                currentSong.onSongMenu(this, menuItem)
            }
        }
    }

    override fun gestureDetected(gestureType: GestureType): Boolean {
        legacyChromeController?.noteGesture()
        return when (gestureType) {
            is GestureType.Tap -> {
                if (videoBackdropActive && !lyricsFullscreen) {
                    if (playerViewModel.videoChromeHidden.value) {
                        if (legacyChromeController != null) {
                            legacyChromeController?.reveal()
                        } else {
                            playerViewModel.noteVideoChromeInteraction()
                        }
                    } else if (legacyChromeController != null) {
                        legacyChromeController?.hideNow()
                    } else {
                        playerViewModel.requestVideoChromeHide()
                    }
                    true
                } else {
                    onQuickActionEvent(Preferences.coverSingleTapAction)
                }
            }

            is GestureType.LongPress -> {
                onQuickActionEvent(Preferences.coverLongPressAction)
            }

            is GestureType.DoubleTap -> {
                when (gestureType.type) {
                    GestureType.DoubleTap.TYPE_LEFT_EDGE -> {
                        val action =
                            Preferences.coverLeftDoubleTapAction
                                .takeIf { it != NowPlayingAction.Nothing }
                                ?: Preferences.coverDoubleTapAction

                        onQuickActionEvent(action)
                    }

                    GestureType.DoubleTap.TYPE_RIGHT_EDGE -> {
                        val action =
                            Preferences.coverRightDoubleTapAction
                                .takeIf { it != NowPlayingAction.Nothing }
                                ?: Preferences.coverDoubleTapAction

                        onQuickActionEvent(action)
                    }

                    GestureType.DoubleTap.TYPE_CENTER -> {
                        onQuickActionEvent(Preferences.coverDoubleTapAction)
                    }

                    else -> {
                        false
                    }
                }
            }

            is GestureType.Fling -> {
                when (gestureType.direction) {
                    GestureType.Fling.DIRECTION_LEFT -> {
                        if (Preferences.isSwipeAnywhere) {
                            playerViewModel.seekToNext()
                            true
                        } else {
                            false
                        }
                    }

                    GestureType.Fling.DIRECTION_RIGHT -> {
                        if (Preferences.isSwipeAnywhere) {
                            playerViewModel.seekToPrevious()
                            true
                        } else {
                            false
                        }
                    }

                    GestureType.Fling.DIRECTION_UP -> {
                        if (Preferences.isSwipeUpQueue) {
                            onQuickActionEvent(NowPlayingAction.OpenPlayQueue)
                            true
                        } else {
                            false
                        }
                    }

                    else -> {
                        false
                    }
                }
            }
        }
    }

    internal fun onSeekInteraction(seeking: Boolean) {
        legacyChromeController?.setSeeking(seeking)
    }

    override fun onColorChanged(
        color: PaletteColor,
        position: Int,
    ) {
        // The palette belongs to the queue position that requested it; the ViewModel may not
        // have reported that song as current yet.
        paletteSongId = playerViewModel.queue.getOrNull(position)?.id ?: -1L
        currentSongPalette = color
        refreshEffectiveCoverColor()
    }

    /**
     * Resolves the color actually shown by the player: the live preview while the picker is open,
     * else the stored per-song color, else the fixed cover palette. The previous song's palette is
     * never reused.
     */
    private fun refreshEffectiveCoverColor() {
        if (!isAdded) return
        val song = playerViewModel.currentSong
        val preview = playerViewModel.songBackgroundPreviewFor(song.id)
        val manual = preview ?: playerViewModel.songBackgroundColorFor(song.id)
        val cover = currentSongPalette?.takeIf { paletteSongId == song.id }
        val effective =
            when {
                manual != null -> {
                    cover?.let { PlayerBackgroundColor.withBackground(it, manual) }
                        ?: PlayerBackgroundColor.effectivePalette(manual)
                }

                cover != null -> {
                    cover
                }

                else -> {
                    null
                }
            }
        if (effective == null) {
            playerViewModel.resetPlayerScheme(requireContext(), colorSchemeMode)
        } else {
            playerViewModel.generatePlayerScheme(requireContext(), colorSchemeMode, effective)
        }
        publishCoverColor(effective)
    }

    private fun publishCoverColor(color: PaletteColor?) {
        currentCoverColor = color
        onCoverColorChanged(color)
    }

    protected open fun onCoverColorChanged(color: PaletteColor?) {}

    protected abstract fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget>

    private fun applyColorScheme(scheme: PlayerColorScheme): AnimatorSet? {
        cancelColorAnimator()
        colorAnimatorSet =
            AnimatorSet()
                .setDuration(scheme.mode.preferredAnimDuration)
                .apply {
                    val tintTargets =
                        getTintTargets(scheme).mapTo(mutableListOf()) {
                            if (it.isSurface) {
                                it.target.animateBackgroundColor(it.newColor)
                            } else {
                                it.target.animateTintColor(
                                    fromColor = it.oldColor,
                                    toColor = it.newColor,
                                    isForeground = it.isForeground,
                                    isIconButton = it.isIcon,
                                )
                            }
                        }
                    blurView?.let {
                        if (scheme.blurToken.isBlur) {
                            tintTargets.add(
                                it.animateTintColor(
                                    fromColor =
                                        it.foregroundTintList?.defaultColor
                                            ?: Color.TRANSPARENT,
                                    toColor = scheme.surfaceColor,
                                    isForeground = true,
                                ),
                            )
                        }
                    }
                    playTogether(tintTargets)
                }
        return colorAnimatorSet
    }

    private fun cancelColorAnimator() {
        colorAnimatorSet?.cancel()
        colorAnimatorSet = null
    }

    private fun applyBlur(
        song: Song,
        scheme: PlayerColorScheme,
    ) {
        blurView?.let {
            if (scheme.blurToken.isBlur) {
                it.isVisible = true
                it.load(song) {
                    size(256)
                    precision(Precision.INEXACT)
                    scale(Scale.FILL)
                    allowHardware(false)
                    allowRgb565(false)
                    bitmapConfig(android.graphics.Bitmap.Config.ARGB_8888)
                    memoryCacheKey("nowplaying:blur:${song.id}:${scheme.blurToken.blurRadius}")
                    crossfade(1000)
                    transformations(
                        BlurTransformation(
                            context = it.context,
                            radius = scheme.blurToken.blurRadius.coerceIn(0f, 25f),
                        ),
                    )
                }
            } else {
                it.isGone = true
                it.setImageDrawable(null)
            }
        }
    }

    protected fun Menu.onLyricsVisibilityChang(lyricsVisible: Boolean) {
        val lyricsItem = findItem(R.id.action_show_lyrics)
        if (lyricsItem != null) {
            if (lyricsVisible) {
                lyricsItem
                    .setIcon(getTintedDrawable(R.drawable.ic_lyrics_24dp))
                    .setTitle(R.string.action_hide_lyrics)
            } else {
                lyricsItem
                    .setIcon(getTintedDrawable(R.drawable.ic_lyrics_outline_24dp))
                    .setTitle(R.string.action_show_lyrics)
            }
        }
    }

    override fun onLyricsVisibilityChange(
        animatorSet: AnimatorSet,
        lyricsVisible: Boolean,
    ) {
        this.lyricsVisible = lyricsVisible
        if (lyricsVisible) videoOnlyLyricsVisible = false
        updateLyricsTopControlsVisibility()
        updateLegacyHiddenOverlayVisibility()
        applyKeepScreenOn()
        val shown = lyricsVisible || videoOnlyLyricsVisible
        playerToolbar?.menu?.onLyricsVisibilityChang(shown)
        inflatedPopupMenu?.menu?.onLyricsVisibilityChang(shown)
    }

    override fun onDestroyView() {
        view?.setOnTouchListener(null)
        gesturesController?.release()
        gesturesController = null
        legacyChromeController?.destroy()
        legacyChromeController = null
        legacyHiddenOverlay = null
        videoLyricsOverlay = null
        (activity as? AbsSlidingMusicPanelActivity)?.setVideoSeekDragLock(false)
        playerViewModel.setVideoChromeHidden(false)
        playerViewModel.setVideoLyricsNavigation(false)
        playerViewModel.setVideoLyricsControlsBounds(null)
        videoOnlyLyricsVisible = false
        cancelColorAnimator()
        coverFragment = null
        inflatedPopupMenu = null
        lyricsFullscreenSiblings.forEach { (child, value) -> child.importantForAccessibility = value }
        lyricsFullscreenSiblings.clear()
        lyricsTopControlsOverlay = null
        lyricsFullscreenOverlay = null
        legacyBottomChromeAnchorDetach?.invoke()
        legacyBottomChromeAnchorDetach = null
        legacyBottomChromeView = null
        Preferences.unregisterOnSharedPreferenceChangeListener(preferenceListener)
        (quickAccessOverlay?.parent as? ViewGroup)?.removeView(quickAccessOverlay)
        quickAccessOverlay = null
        activity?.keepScreenOn(false)
        super.onDestroyView()
    }

    internal fun onQuickActionEvent(action: NowPlayingAction): Boolean {
        val currentSong = playerViewModel.currentSong
        return when (action) {
            NowPlayingAction.OpenAlbum -> {
                goToAlbum(requireActivity(), currentSong)
                true
            }

            NowPlayingAction.OpenArtist -> {
                goToArtist(requireActivity(), currentSong)
                true
            }

            NowPlayingAction.OpenPlayQueue -> {
                if (Preferences.isAuroraAppearance) {
                    (activity as? MainActivity)?.navigateAuroraDestination(R.id.nav_queue)
                } else {
                    findNavController().navigate(R.id.nav_queue)
                }
                true
            }

            NowPlayingAction.TogglePlayState -> {
                playerViewModel.togglePlayPause()
                true
            }

            NowPlayingAction.WebSearch -> {
                WebSearchDialog.create(currentSong).show(childFragmentManager, "WEB_SEARCH_DIALOG")
                true
            }

            NowPlayingAction.DeleteFromDevice -> {
                DeleteSongsDialog.create(currentSong).show(childFragmentManager, "DELETE_SONGS")
                true
            }

            NowPlayingAction.Lyrics -> {
                if (videoBackdropActive) {
                    if (playerViewModel.isLyricsFullscreen) {
                        playerViewModel.setLyricsFullscreen(false)
                        ensureVideoLyricsInlineShown()
                    } else {
                        toggleVideoLyrics()
                    }
                } else {
                    when {
                        playerViewModel.isLyricsFullscreen -> {
                            playerViewModel.setLyricsFullscreen(false)
                            if (coverFragment?.isAllowedToLoadLyrics == true) {
                                coverFragment?.hideLyrics(true)
                            }
                        }

                        // The inline host may be missing or detached (view recreated, artwork
                        // missing); never let that swallow the action: fall back to fullscreen.
                        coverFragment?.takeIf { it.isLyricsHostAvailable }?.toggleLyrics() == true -> {
                            Unit
                        }

                        else -> {
                            playerViewModel.setLyricsFullscreen(true)
                        }
                    }
                }
                true
            }

            NowPlayingAction.LyricsEditor -> {
                goToDestination(
                    requireActivity(),
                    R.id.nav_lyrics_editor,
                    LyricsEditorFragmentArgs
                        .Builder(currentSong)
                        .build()
                        .toBundle(),
                )
                true
            }

            NowPlayingAction.AddBookmark -> {
                addQuickBookmark()
                true
            }

            NowPlayingAction.SongNotes -> {
                openSongNotes()
                true
            }

            NowPlayingAction.AddToPlaylist -> {
                AddToPlaylistDialog
                    .create(currentSong)
                    .show(childFragmentManager, "ADD_TO_PLAYLIST")
                true
            }

            NowPlayingAction.ToggleFavoriteState -> {
                toggleFavorite()
                true
            }

            NowPlayingAction.TagEditor -> {
                val tagEditorIntent = Intent(requireContext(), SongTagEditorActivity::class.java)
                tagEditorIntent.putExtra(AbsTagEditorActivity.EXTRA_TARGET, EditTarget.song(currentSong))
                startActivity(tagEditorIntent)
                true
            }

            NowPlayingAction.SleepTimer -> {
                findActivityNavController(R.id.fragment_container)
                    .navigate(R.id.nav_sleep_timer)
                true
            }

            NowPlayingAction.SoundSettings -> {
                findNavController().navigate(R.id.nav_sound_settings)
                true
            }

            NowPlayingAction.SeekBackward -> {
                playerViewModel.seekBack()
                true
            }

            NowPlayingAction.SeekForward -> {
                playerViewModel.seekForward()
                true
            }

            NowPlayingAction.ShowFullScreenArt -> {
                showFullScreenArt()
                true
            }

            NowPlayingAction.Nothing -> {
                false
            }
        }
    }

    internal fun onQuickAccessAction(action: QuickAccessAction): Boolean =
        when (action) {
            QuickAccessAction.Lyrics -> {
                onQuickActionEvent(NowPlayingAction.Lyrics)
            }

            QuickAccessAction.Equalizer -> {
                openEqualizer()
                true
            }

            QuickAccessAction.SleepTimer -> {
                onQuickActionEvent(NowPlayingAction.SleepTimer)
            }

            QuickAccessAction.Tempo -> {
                findNavController().navigate(R.id.nav_sound_settings)
                true
            }

            QuickAccessAction.PlayQueue -> {
                onQuickActionEvent(NowPlayingAction.OpenPlayQueue)
            }

            QuickAccessAction.TagEditor -> {
                onQuickActionEvent(NowPlayingAction.TagEditor)
            }

            QuickAccessAction.AddToPlaylist -> {
                onQuickActionEvent(NowPlayingAction.AddToPlaylist)
            }

            QuickAccessAction.Bookmark -> {
                onQuickActionEvent(NowPlayingAction.AddBookmark)
            }

            QuickAccessAction.SongNotes -> {
                onQuickActionEvent(NowPlayingAction.SongNotes)
            }
        }

    private fun openEqualizer() {
        if (currentFragment(R.id.fragment_container) is EqualizerFragment) {
            (activity as? MainActivity)?.collapsePanel()
        } else {
            goToDestination(
                activity = requireActivity(),
                destinationId = R.id.nav_equalizer,
                args =
                    EqualizerFragmentArgs
                        .Builder()
                        .setFromPlayer(true)
                        .build()
                        .toBundle(),
            )
        }
    }

    private fun addQuickBookmark() {
        val song = playerViewModel.currentSong
        if (song.id == -1L) return
        val position = playerViewModel.progress.coerceAtLeast(0L)
        viewLifecycleOwner.lifecycleScope.launch {
            val added = songNotesRepository.addBookmark(song, position, "")
            if (added) {
                showToast(getString(R.string.song_notes_bookmark_added, position.asReadableDuration()))
            } else {
                showToast(R.string.song_notes_bookmark_add_failed)
            }
        }
    }

    private fun openSongNotes() {
        val song = playerViewModel.currentSong
        if (song.id == -1L) return
        goToDestination(
            activity = requireActivity(),
            destinationId = R.id.nav_song_notes,
            args =
                SongNotesFragmentArgs
                    .Builder(song)
                    .setFromPlayer(true)
                    .build()
                    .toBundle(),
        )
    }

    private fun showFullScreenArt() {
        if (childFragmentManager.isStateSaved) return
        val song = playerViewModel.currentSong
        if (song.id == -1L) return
        FullScreenArtDialogFragment
            .newInstance(song)
            .show(childFragmentManager, FullScreenArtDialogFragment.TAG)
    }

    private fun showShareNowPlayingDialog() {
        AuroraChoiceDialogFragment.show(
            manager = childFragmentManager,
            tag = SHARE_NOW_PLAYING_TAG,
            title = getString(R.string.share_now_playing),
            labels =
                listOf(
                    getString(R.string.share_now_playing_original),
                    getString(R.string.share_now_playing_square),
                ),
            requestKey = SHARE_NOW_PLAYING_REQUEST,
        )
    }

    private fun openInstagramStoryCover() {
        val context = requireContext()
        val song = playerViewModel.currentSong
        if (song.id == -1L || !InstagramStoryShare.isAvailable(context)) {
            showToast(R.string.share_instagram_story_failed)
            return
        }
        val lyricLines = lyricsViewModel.lyricsUiState.value.selectableLines()
        ImageEditorDialogFragment.show(
            fragmentManager = childFragmentManager,
            song = song,
            allLines = lyricLines.map { it.text },
            selectedLines = emptyList(),
            initialEdit = ImageEditPrefills.coverStory(song),
            lineStarts = lyricLines.lineStartsOrNull(),
        )
    }

    private fun shareNowPlaying(square: Boolean) {
        val root = view ?: return
        val context = requireContext()
        val screenshot =
            runCatching { root.drawToBitmap() }
                .onFailure { error ->
                    android.util.Log.e("AbsPlayerFragment", "Could not render the player view", error)
                }.getOrNull()
        if (screenshot == null) {
            showToast(R.string.share_now_playing_failed)
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val uri =
                withContext(Dispatchers.IO) {
                    PlayerScreenshot.createShareUri(context, screenshot, square)
                }
            screenshot.recycle()
            if (uri == null) {
                showToast(R.string.share_now_playing_failed)
                return@launch
            }
            val title = getString(R.string.share_now_playing)
            runCatching {
                startActivity(Intent.createChooser(PlayerScreenshot.shareIntent(context, uri, title), title))
            }
        }
    }

    private fun setupQuickAccessOverlay(root: View) {
        if (Preferences.isAuroraAppearance || root !is ViewGroup) return
        val context = requireContext()
        val margin = (12 * resources.displayMetrics.density).toInt()
        val composeView =
            ComposeView(context).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    SsilencceTheme {
                        val preferences = remember { PreferenceManager.getDefaultSharedPreferences(context) }
                        val raw by preferences.observeKeyAsState(NOW_PLAYING_QUICK_ACCESS, Preferences.quickAccessActionsRaw)
                        val actions = remember(raw) { QuickAccessAction.fromPreference(raw) }
                        QuickAccessRow(
                            actions = actions,
                            onAction = { onQuickAccessAction(it) },
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }
        val params: ViewGroup.LayoutParams =
            when (root) {
                is ConstraintLayout -> {
                    ConstraintLayout
                        .LayoutParams(
                            ConstraintLayout.LayoutParams.WRAP_CONTENT,
                            ConstraintLayout.LayoutParams.WRAP_CONTENT,
                        ).apply {
                            topToTop = ConstraintLayout.LayoutParams.PARENT_ID
                            startToStart = ConstraintLayout.LayoutParams.PARENT_ID
                            endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
                            topMargin = margin
                        }
                }

                is FrameLayout -> {
                    FrameLayout
                        .LayoutParams(
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            Gravity.TOP or Gravity.CENTER_HORIZONTAL,
                        ).apply {
                            topMargin = margin
                        }
                }

                is LinearLayout -> {
                    LinearLayout
                        .LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                        ).apply {
                            gravity = Gravity.CENTER_HORIZONTAL
                            topMargin = margin
                        }
                }

                else -> {
                    return
                }
            }
        if (root is LinearLayout) {
            root.addView(composeView, 0, params)
        } else {
            root.addView(composeView, params)
        }
        quickAccessOverlay = composeView
    }

    /**
     * The inline lyrics top controls must float on the screen's top-right corner, not on the
     * cover-sized lyrics host. The row lives in its own player-root Compose overlay and is only
     * shown while the inline lyrics are visible (the fullscreen surface hosts its own copy).
     */
    private fun setupLyricsTopControlsOverlay(root: View) {
        if (root !is ViewGroup) return
        val context = requireContext()
        val legacyTopToolbar =
            !Preferences.isAuroraAppearance &&
                (
                    Preferences.nowPlayingScreen == NowPlayingScreen.M3 ||
                        Preferences.nowPlayingScreen == NowPlayingScreen.Expressive
                )
        val rootHandlesInsets =
            !Preferences.isAuroraAppearance &&
                Preferences.nowPlayingScreen != NowPlayingScreen.Gradient &&
                Preferences.nowPlayingScreen != NowPlayingScreen.FullCover
        val composeView =
            ComposeView(context).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                isVisible = false
                setContent {
                    SsilencceTheme {
                        val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsState(
                            initial = PlayerColorScheme.themeColorScheme(context),
                        )
                        // Legacy styles can show the quick-access row at the top of the player;
                        // keep the lyrics row below it (and below the M3/Expressive toolbar) so
                        // the floating top controls never overlap.
                        val preferences = remember { PreferenceManager.getDefaultSharedPreferences(context) }
                        val quickAccessRaw by preferences.observeKeyAsState(
                            NOW_PLAYING_QUICK_ACCESS,
                            Preferences.quickAccessActionsRaw,
                        )
                        val hasQuickAccess =
                            remember(quickAccessRaw) {
                                QuickAccessAction.fromPreference(quickAccessRaw).isNotEmpty()
                            } && !Preferences.isAuroraAppearance
                        val topClearance =
                            when {
                                legacyTopToolbar && hasQuickAccess -> 65.dp

                                // The M3/Expressive root consumes the status inset; start below
                                // the 56 dp toolbar.
                                legacyTopToolbar -> 57.dp

                                hasQuickAccess -> 65.dp

                                else -> 1.dp
                            }
                        PlayerTheme(playerColorScheme) {
                            LyricsTopControls(
                                lyricsViewModel = lyricsViewModel,
                                playerViewModel = playerViewModel,
                                layout = InlineLyricsLayout.Inline,
                                onEditClick = { song ->
                                    goToDestination(
                                        requireActivity(),
                                        R.id.nav_lyrics_editor,
                                        LyricsEditorFragmentArgs
                                            .Builder(song)
                                            .build()
                                            .toBundle(),
                                    )
                                },
                                onSyncClick = { song ->
                                    goToDestination(
                                        requireActivity(),
                                        R.id.nav_lyrics_editor,
                                        LyricsEditorFragmentArgs
                                            .Builder(song)
                                            .setStartInSync(true)
                                            .build()
                                            .toBundle(),
                                    )
                                },
                                onToggleFullscreen = { showInlineLyricsFullscreen() },
                                onClose = { coverFragment?.hideLyrics(true) },
                                modifier =
                                    Modifier.lyricsTopControlsInsets(
                                        topInset = topClearance,
                                        applyWindowInsets = !rootHandlesInsets,
                                    ),
                            )
                        }
                    }
                }
            }
        val params: ViewGroup.LayoutParams =
            when (root) {
                is ConstraintLayout -> {
                    ConstraintLayout
                        .LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        ).apply {
                            topToTop = ConstraintLayout.LayoutParams.PARENT_ID
                            endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
                        }
                }

                is FrameLayout -> {
                    FrameLayout
                        .LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            Gravity.TOP or Gravity.END,
                        )
                }

                is LinearLayout -> {
                    LinearLayout
                        .LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        ).apply {
                            gravity = Gravity.TOP or Gravity.END
                        }
                }

                else -> {
                    return
                }
            }
        root.addView(composeView, params)
        lyricsTopControlsOverlay = composeView
    }

    private fun updateLyricsTopControlsVisibility() {
        lyricsTopControlsOverlay?.isVisible =
            lyricsVisible && !lyricsFullscreen && playerShown && !videoBackdropActive
    }

    private fun updateLegacyHiddenOverlayVisibility() {
        legacyHiddenOverlay?.isVisible =
            legacyChromeController?.hidden == true &&
            !playerViewModel.videoLyricsNavigation.value &&
            !lyricsFullscreen
    }

    override fun onVideoBackdropChanged(active: Boolean) {
        videoBackdropActive = active
        legacyChromeController?.onVideoBackdropChanged(active)
        if (active) {
            if (playerViewModel.isLyricsFullscreen) {
                playerViewModel.setLyricsFullscreen(false)
                ensureVideoLyricsInlineShown()
            }
        } else if (videoOnlyLyricsVisible) {
            videoOnlyLyricsVisible = false
            syncVideoLyricsMenuState()
        }
        updateLyricsTopControlsVisibility()
        updateLegacyHiddenOverlayVisibility()
    }

    private fun syncVideoLyricsMenuState() {
        val shown = lyricsVisible || videoOnlyLyricsVisible
        playerToolbar?.menu?.onLyricsVisibilityChang(shown)
        inflatedPopupMenu?.menu?.onLyricsVisibilityChang(shown)
        updateCurrentSongMenuItems()
        updateLyricsTopControlsVisibility()
        updateLegacyHiddenOverlayVisibility()
        applyKeepScreenOn()
    }

    private fun ensureVideoLyricsInlineShown() {
        if (lyricsVisible || videoOnlyLyricsVisible) return
        if (coverFragment?.isAllowedToLoadLyrics == true) {
            if (coverFragment?.showLyrics(isForced = true) == true) return
        }
        videoOnlyLyricsVisible = true
        syncVideoLyricsMenuState()
    }

    private fun toggleVideoLyrics() {
        if (lyricsVisible || videoOnlyLyricsVisible) {
            hideVideoLyrics()
        } else {
            ensureVideoLyricsInlineShown()
        }
    }

    private fun hideVideoLyrics() {
        if (videoOnlyLyricsVisible) {
            videoOnlyLyricsVisible = false
            syncVideoLyricsMenuState()
        }
        if (lyricsVisible && coverFragment?.isAllowedToLoadLyrics == true) {
            coverFragment?.hideLyrics(true)
        }
    }

    /**
     * Fullscreen lyrics live inside the player view (never a separate destination). The overlay is
     * kept ready but hidden so entering/exiting only animates alpha/scale.
     */
    private fun setupLyricsFullscreenOverlay(root: View) {
        if (root !is ViewGroup) return
        val navigationHeightPx =
            if (Preferences.isAuroraAppearance) {
                (activity as? MainActivity)?.navigationHeight ?: 0
            } else {
                0
            }
        val composeView =
            ComposeView(requireContext()).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                isVisible = false
                alpha = 0f
                setContent {
                    PlayerLyricsFullscreenOverlay(
                        playerViewModel = playerViewModel,
                        lyricsViewModel = lyricsViewModel,
                        coverColor = currentCoverColor,
                        navigationHeightPx = navigationHeightPx,
                        onClose = {
                            playerViewModel.setLyricsFullscreen(false)
                            coverFragment?.hideLyrics(true)
                        },
                        onEditClick = { song ->
                            goToDestination(
                                requireActivity(),
                                R.id.nav_lyrics_editor,
                                LyricsEditorFragmentArgs
                                    .Builder(song)
                                    .build()
                                    .toBundle(),
                            )
                        },
                        onSyncClick = { song ->
                            goToDestination(
                                requireActivity(),
                                R.id.nav_lyrics_editor,
                                LyricsEditorFragmentArgs
                                    .Builder(song)
                                    .setStartInSync(true)
                                    .build()
                                    .toBundle(),
                            )
                        },
                    )
                }
            }
        val params: ViewGroup.LayoutParams =
            when (root) {
                is ConstraintLayout -> {
                    ConstraintLayout
                        .LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        ).apply {
                            topToTop = ConstraintLayout.LayoutParams.PARENT_ID
                            bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
                            startToStart = ConstraintLayout.LayoutParams.PARENT_ID
                            endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
                        }
                }

                is LinearLayout -> {
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }

                else -> {
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            }
        root.addView(composeView, params)
        lyricsFullscreenOverlay = composeView
    }

    /**
     * Expressive hosts its already-inset controls inside `insetsConsumer` in landscape while the
     * fragment root stays unpadded. Hosting the over-video controller and its Compose overlays in
     * that padded container keeps their coordinates, corner button and hidden bar clear of the
     * system bars, cutout and navigation ribbon like the padded legacy player roots.
     */
    private fun videoOverlayHost(root: ViewGroup): ViewGroup = root.findViewById<ViewGroup?>(R.id.insetsConsumer) ?: root

    /**
     * Full-screen inline video lyrics overlay used only while a Fullscreen background clip and the
     * inline lyrics are both active. It fills the whole player (not only the cover area) so the
     * reading typography, karaoke line and lyrics navigation list match the fullscreen surface.
     * When inactive it composes nothing and lets touches fall through to the player chrome.
     */
    private fun setupVideoLyricsOverlay(root: View) {
        if (root !is ViewGroup) return
        val context = requireContext()
        videoOverlayNavigationHeightPx =
            if (Preferences.isAuroraAppearance) {
                (activity as? MainActivity)?.navigationHeight ?: 0
            } else {
                0
            }
        videoOverlayApplyWindowInsets =
            Preferences.isAuroraAppearance ||
            Preferences.nowPlayingScreen == NowPlayingScreen.Gradient ||
            Preferences.nowPlayingScreen == NowPlayingScreen.FullCover
        val composeView =
            ComposeView(context).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    SsilencceTheme {
                        val fullscreen by playerViewModel.lyricsFullscreen.collectAsStateWithLifecycle()
                        val videoNavigation by playerViewModel.videoLyricsNavigation.collectAsStateWithLifecycle()
                        val chromeHidden by playerViewModel.videoChromeHidden.collectAsStateWithLifecycle()
                        val lyricsState by lyricsViewModel.lyricsUiState.collectAsStateWithLifecycle()
                        val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
                        val videoActive = videoBackdropActive
                        val lyricsShown = lyricsVisible || videoOnlyLyricsVisible
                        val active = videoActive && lyricsShown && !fullscreen
                        val hasLyrics =
                            videoActive &&
                                !fullscreen &&
                                currentSong.id > 0L &&
                                lyricsState.id == currentSong.id &&
                                lyricsState.hasDisplayableLyrics()
                        val topLayout = rememberVideoLyricsTopLayout()
                        val animationsEnabled = rememberAnimationsEnabled()
                        val fadeMillis = if (animationsEnabled) VIDEO_CHROME_FADE_MS.toInt() else 0
                        val navigationHeight = with(LocalDensity.current) { videoOverlayNavigationHeightPx.toDp() }
                        val hiddenArtist =
                            remember(currentSong) {
                                val name =
                                    if (Preferences.preferAlbumArtistName) {
                                        currentSong.albumArtistName().displayArtistName()
                                    } else {
                                        currentSong.displayArtistName()
                                    }
                                (TagWebsiteFilter.forNowPlaying(name) ?: name).toString()
                            }
                        val showHiddenChrome = videoActive && chromeHidden && !videoNavigation && !fullscreen
                        val hiddenBarInsetModifier =
                            if (videoOverlayApplyWindowInsets) {
                                Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = navigationHeight)
                            } else {
                                Modifier.padding(bottom = navigationHeight)
                            }
                        val sheetActivity = activity as? AbsSlidingMusicPanelActivity
                        val scrollableLyrics = videoNavigation || lyricsState is LyricsUiState.Plain
                        val sheetDragLocked = active && scrollableLyrics
                        LaunchedEffect(sheetDragLocked) {
                            sheetActivity?.setVideoLyricsSheetDragLock(sheetDragLocked)
                        }
                        DisposableEffect(sheetActivity) {
                            onDispose {
                                sheetActivity?.setVideoLyricsSheetDragLock(false)
                                sheetActivity?.setVideoSeekDragLock(false)
                            }
                        }
                        Box(Modifier.fillMaxSize()) {
                            if (active) {
                                val settings by lyricsViewModel.playerLyricsViewSettings.collectAsStateWithLifecycle()
                                val isPowerSaveMode = LocalContext.current.isPowerSaveMode()
                                val motionEnabled = rememberAuroraMotionScale(true, ANIMATE_PLAYER_CONTROL) > 0f
                                val animateDecorations = !Preferences.isAuroraAppearance || motionEnabled
                                InlineLyricsLayer(
                                    lyricsViewModel = lyricsViewModel,
                                    playerViewModel = playerViewModel,
                                    layout = InlineLyricsLayout.Inline,
                                    settings = settings,
                                    contentColor = androidx.compose.ui.graphics.Color.White,
                                    isPowerSaveMode = isPowerSaveMode,
                                    animateDecorations = animateDecorations,
                                    inactiveTextAlpha = .62f,
                                    onEditClick = { song -> openLyricsEditor(song, startInSync = false) },
                                    onSyncClick = { song -> openLyricsEditor(song, startInSync = true) },
                                    modifier = Modifier.fillMaxSize(),
                                    videoLyrics = true,
                                    videoControlsHidden = chromeHidden,
                                    videoApplyWindowInsets = videoOverlayApplyWindowInsets,
                                    videoBottomInset = navigationHeight,
                                )
                            }
                            if (hasLyrics && !videoNavigation) {
                                if (!lyricsShown) {
                                    VideoLyricsVisibilityButton(
                                        showLyrics = true,
                                        onClick = {
                                            if (!chromeHidden) playerViewModel.noteVideoChromeInteraction()
                                            ensureVideoLyricsInlineShown()
                                        },
                                        modifier =
                                            Modifier
                                                .align(Alignment.TopEnd)
                                                .lyricsTopControlsInsets(
                                                    topInset = topLayout.topClearance,
                                                    applyWindowInsets = topLayout.applyWindowInsets,
                                                ),
                                    )
                                } else {
                                    AnimatedVisibility(
                                        visible = !chromeHidden,
                                        enter = fadeIn(tween(durationMillis = fadeMillis)),
                                        exit = fadeOut(tween(durationMillis = fadeMillis)),
                                        modifier = Modifier.align(Alignment.TopEnd),
                                    ) {
                                        VideoLyricsVisibilityButton(
                                            showLyrics = false,
                                            onClick = {
                                                playerViewModel.noteVideoChromeInteraction()
                                                hideVideoLyrics()
                                            },
                                            modifier =
                                                Modifier.lyricsTopControlsInsets(
                                                    topInset = topLayout.topClearance,
                                                    applyWindowInsets = topLayout.applyWindowInsets,
                                                ),
                                        )
                                    }
                                }
                            }
                            AnimatedVisibility(
                                visible = showHiddenChrome,
                                enter = fadeIn(tween(durationMillis = fadeMillis)),
                                exit = fadeOut(tween(durationMillis = fadeMillis)),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                Box(Modifier.fillMaxSize().then(hiddenBarInsetModifier)) {
                                    VideoHiddenBottomBar(
                                        playerViewModel = playerViewModel,
                                        title = currentSong.nowPlayingTitle(),
                                        artist = hiddenArtist,
                                        showTitle = !lyricsShown,
                                        enabled = showHiddenChrome,
                                        onTogglePlayPause = { playerViewModel.togglePlayPause() },
                                        onSeekingChanged = { seeking ->
                                            sheetActivity?.setVideoSeekDragLock(seeking)
                                        },
                                        modifier = Modifier.align(Alignment.BottomCenter),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        root.addView(composeView, matchParentLayoutParams(root))
        videoLyricsOverlay = composeView
    }

    /**
     * Legacy hidden video chrome overlay: the tap that reveals the hidden controls (consumed so it
     * never triggers a control). The hidden title, progress line and play/pause bar are rendered
     * by the over-video overlay above so the button stays above this tap catcher.
     */
    private fun setupLegacyHiddenOverlay(root: ViewGroup) {
        val context = requireContext()
        val composeView =
            ComposeView(context).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                isVisible = false
                setContent {
                    SsilencceTheme {
                        val controller = legacyChromeController
                        val hidden = controller?.hidden == true
                        if (hidden) {
                            Box(Modifier.fillMaxSize()) {
                                VideoHiddenTapCatcher(
                                    onReveal = { controller?.reveal() },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        root.addView(composeView, matchParentLayoutParams(root))
        legacyHiddenOverlay = composeView
    }

    private fun matchParentLayoutParams(root: ViewGroup): ViewGroup.LayoutParams =
        when (root) {
            is ConstraintLayout -> {
                ConstraintLayout
                    .LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    ).apply {
                        topToTop = ConstraintLayout.LayoutParams.PARENT_ID
                        bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
                        startToStart = ConstraintLayout.LayoutParams.PARENT_ID
                        endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
                    }
            }

            is LinearLayout -> {
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }

            else -> {
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
        }

    private fun openLyricsEditor(
        song: Song,
        startInSync: Boolean = false,
    ) {
        goToDestination(
            requireActivity(),
            R.id.nav_lyrics_editor,
            LyricsEditorFragmentArgs
                .Builder(song)
                .setStartInSync(startInSync)
                .build()
                .toBundle(),
        )
    }

    fun showInlineLyricsFullscreen() {
        if (videoBackdropActive) {
            ensureVideoLyricsInlineShown()
            return
        }
        playerViewModel.setLyricsFullscreen(true)
    }

    /**
     * Collapses the inline fullscreen lyrics when they are showing and reports whether the back
     * action was consumed. The panel activity calls this before it collapses the player panel, so
     * the first system back leaves Now Playing expanded.
     */
    fun handleLyricsFullscreenBack(): Boolean {
        if (!playerViewModel.isLyricsFullscreen) return false
        playerViewModel.setLyricsFullscreen(false)
        return true
    }

    private fun applyKeepScreenOn() {
        activity?.keepScreenOn(
            playerShown &&
                (
                    Preferences.keepScreenOnForNowPlaying ||
                        lyricsVisible ||
                        lyricsFullscreen ||
                        videoOnlyLyricsVisible
                ),
        )
    }

    @CallSuper
    open fun onShow() {
        playerShown = true
        legacyChromeController?.setPlayerShown(true)
        updateLegacyFeedbackAnchor()
        updateLyricsTopControlsVisibility()
        coverFragment?.onPlayerVisibilityChanged(true)
        applyKeepScreenOn()
        coverFragment?.showLyrics()
        playerControlsFragment?.onShow()
        showBalanceHintIfNeeded()
    }

    /**
     * One-time, non-blocking hint: a non-centered balance is the usual cause of "one earbud is
     * quieter" reports, and it is easy to leave behind after a single manual adjustment.
     */
    private fun showBalanceHintIfNeeded() {
        if (Preferences.balanceOffCenterHintShown) return
        if (equalizerManager.balanceState.value.isCentered) return
        Preferences.balanceOffCenterHintShown = true
        AuroraFeedback.showAction(
            messageRes = R.string.balance_off_center_hint,
            actionLabelRes = R.string.sound_settings,
        ) {
            findActivityNavController(R.id.fragment_container).navigate(R.id.nav_sound_settings)
        }
    }

    private fun findLegacyBottomChrome(root: View): View? =
        root.findViewById<View?>(R.id.actionContainer)
            ?: root.findViewById(R.id.bottomActionContainer)
            ?: root.findViewById(R.id.actionGroup)
            ?: root.findViewById(R.id.playbackControlsContainer)
            ?: root.findViewById(R.id.toolbar)

    private fun updateLegacyFeedbackAnchor() {
        val shouldAnchor = playerShown && !lyricsFullscreen
        val target = legacyBottomChromeView
        if (shouldAnchor && target != null) {
            if (legacyBottomChromeAnchorDetach == null) {
                legacyBottomChromeAnchorDetach = attachViewFeedbackAnchor(target)
            }
        } else {
            legacyBottomChromeAnchorDetach?.invoke()
            legacyBottomChromeAnchorDetach = null
        }
    }

    @CallSuper
    open fun onHide() {
        playerShown = false
        legacyChromeController?.setPlayerShown(false)
        updateLegacyFeedbackAnchor()
        videoOnlyLyricsVisible = false
        syncVideoLyricsMenuState()
        updateLyricsTopControlsVisibility()
        coverFragment?.onPlayerVisibilityChanged(false)
        playerViewModel.setLyricsFullscreen(false)
        playerViewModel.setVideoLyricsNavigation(false)
        applyKeepScreenOn()
        coverFragment?.hideLyrics()
        playerControlsFragment?.onHide()
    }

    protected fun getTintedDrawable(
        drawableRes: Int,
        color: Int = playerViewModel.colorScheme.onSurfaceColor,
    ) = AppCompatResources.getDrawable(requireContext(), drawableRes).also {
        it?.setTint(color)
    }

    protected open fun onIsFavoriteChanged(
        isFavorite: Boolean,
        withAnimation: Boolean,
    ) {
        playerToolbar?.menu?.setIsFavorite(isFavorite, withAnimation)
    }

    private fun updateIsFavorite(
        song: Song = playerViewModel.currentSong,
        withAnim: Boolean = false,
    ) {
        libraryViewModel.isSongFavorite(song).observe(viewLifecycleOwner) { isFavorite ->
            onIsFavoriteChanged(isFavorite, withAnim)
        }
    }

    private fun toggleFavorite() {
        playerViewModel.toggleFavorite()
    }

    fun setMarquee(
        vararg textView: TextView?,
        marquee: Boolean,
    ) {
        val scrollingTextEnabled = Preferences.enableScrollingText
        textView.forEach { it?.setMarquee(marquee && scrollingTextEnabled) }
    }

    fun MaterialButton.setIsFavorite(
        isFavorite: Boolean,
        withAnimation: Boolean,
    ) {
        /*
        val iconRes = if (withAnimation) {
            if (isFavorite) R.drawable.avd_favorite else R.drawable.avd_unfavorite
        } else {
            if (isFavorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_outline_24dp
        }
         */

        // There's a bug in the Material Components library that affects the
        // icon animation on a MaterialButton, so for now, we'll change the
        // icon in a simple way.
        val iconRes = if (isFavorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_outline_24dp
        icon =
            ContextCompat.getDrawable(context, iconRes).also { drawable ->
                if (drawable is AnimatedVectorDrawable) {
                    drawable.start()
                }
            }
    }

    protected fun Menu.setIsFavorite(
        isFavorite: Boolean,
        withAnimation: Boolean,
    ) {
        val iconRes =
            if (withAnimation) {
                if (isFavorite) R.drawable.avd_favorite else R.drawable.avd_unfavorite
            } else {
                if (isFavorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_outline_24dp
            }
        val titleRes = if (isFavorite) R.string.action_remove_from_favorites else R.string.action_add_to_favorites

        findItem(R.id.action_favorite)?.apply {
            setTitle(titleRes)
            icon =
                getTintedDrawable(iconRes).also {
                    if (it is AnimatedVectorDrawable) {
                        it.start()
                    }
                }
        }
    }

    fun setViewAction(
        view: View,
        action: NowPlayingAction,
    ) {
        view.setOnClickListener { onQuickActionEvent(action) }
    }

    fun getSongArtist(song: Song): CharSequence {
        val artistName =
            if (Preferences.preferAlbumArtistName) {
                song.albumArtistName().displayArtistName()
            } else {
                song.displayArtistName()
            }
        val visibleArtistName = TagWebsiteFilter.forNowPlaying(artistName) ?: artistName
        if (Preferences.displayAlbumTitle) {
            return buildInfoString(visibleArtistName, song.nowPlayingAlbumName())
        }
        return visibleArtistName
    }

    fun isExtraInfoEnabled(): Boolean =
        Preferences.displayExtraInfo &&
            Preferences
                .getExtraInfoContent(
                    NOW_PLAYING_EXTRA_INFO,
                    Preferences.getDefaultNowPlayingInfo(),
                ).any { it.isEnabled }

    fun getNextSongInfo(nextSong: Song): String =
        if (nextSong != Song.emptySong) {
            val nextTitle = TagWebsiteFilter.forEverywhere(nextSong.title) ?: nextSong.title
            if (!nextSong.isArtistNameUnknown()) {
                getString(R.string.next_song_x_by_artist_x, nextTitle, nextSong.displayArtistName())
            } else {
                getString(R.string.next_song_x, nextTitle)
            }
        } else {
            getString(R.string.list_end)
        }
}

fun goToArtist(
    activity: Activity,
    song: Song,
) {
    goToDestination(
        activity,
        R.id.nav_artist_detail,
        artistDetailArgs(song),
        removeTransition = true,
        singleTop = false,
    )
}

fun goToAlbum(
    activity: Activity,
    song: Song,
) {
    goToDestination(
        activity,
        R.id.nav_album_detail,
        albumDetailArgs(AlbumGroupingPolicy.albumIdFor(song)),
        removeTransition = true,
        singleTop = false,
    )
}

fun goToGenre(
    activity: Activity,
    genre: Genre,
) {
    goToDestination(
        activity,
        R.id.nav_genre_detail,
        genreDetailArgs(genre),
        singleTop = false,
    )
}

fun goToDestination(
    activity: Activity,
    destinationId: Int,
    args: Bundle? = null,
    removeTransition: Boolean = false,
    singleTop: Boolean = true,
) {
    if (activity !is MainActivity) return
    activity.apply {
        if (removeTransition) {
            // Remove exit transition of current fragment, so
            // it doesn't exit with a weird transition
            currentFragment(R.id.fragment_container)?.exitTransition = null
        }

        // Hide Bottom Bar First, else Bottom Sheet doesn't collapse fully
        setBottomNavVisibility(false)
        if (getBottomSheetBehavior().state == BottomSheetBehavior.STATE_EXPANDED) {
            collapsePanel()
        }

        Handler(Looper.getMainLooper()).postDelayed(250) {
            val navOptions =
                when {
                    singleTop -> navOptions { launchSingleTop = true }
                    else -> null
                }
            findNavController(R.id.fragment_container)
                .navigate(destinationId, args, navOptions)
        }
    }
}
