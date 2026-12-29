/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ssilencce.ui.screen.player.cover

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.Bundle
import android.os.PowerManager
import android.view.View
import android.view.ViewGroup
import androidx.annotation.ColorInt
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.animation.doOnEnd
import androidx.core.animation.doOnStart
import androidx.core.content.ContextCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.viewpager.widget.ViewPager
import com.ssilencce.R
import com.ssilencce.core.model.MediaEvent
import com.ssilencce.core.model.PaletteColor
import com.ssilencce.core.model.theme.NowPlayingScreen
import com.ssilencce.core.model.video.SongVideoDisplayMode
import com.ssilencce.data.local.video.SongVideoStore
import com.ssilencce.data.model.QueuePosition
import com.ssilencce.data.model.QueueSong
import com.ssilencce.data.model.Song
import com.ssilencce.databinding.FragmentPlayerAlbumCoverBinding
import com.ssilencce.extensions.isLandscape
import com.ssilencce.extensions.keepScreenOn
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.navigation.findActivityNavController
import com.ssilencce.extensions.resources.SSILENCCE_ANIM_TIME
import com.ssilencce.ui.adapters.pager.CustomFragmentStatePagerAdapter
import com.ssilencce.ui.component.base.AbsPlayerFragment
import com.ssilencce.ui.component.compose.player.AbRepeatChip
import com.ssilencce.ui.component.transform.CarouselPagerTransformer
import com.ssilencce.ui.screen.edits.ImageEditorVisibility
import com.ssilencce.ui.screen.player.PlayerGesturesController
import com.ssilencce.ui.screen.player.PlayerGesturesController.GestureType
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.screen.player.cover.page.ImageFragment
import com.ssilencce.ui.screen.player.cover.page.ImageFragment.ColorReceiver
import com.ssilencce.ui.screen.player.video.SongVideoBackgroundHost
import com.ssilencce.util.DISABLE_ALBUM_ART
import com.ssilencce.util.IGNORE_MEDIA_STORE
import com.ssilencce.util.Preferences
import com.ssilencce.util.SONG_VIDEOS_ENABLED
import com.ssilencce.util.SONG_VIDEOS_PAUSE_WITH_MUSIC
import com.ssilencce.util.SONG_VIDEO_DISPLAY_MODE
import com.ssilencce.util.SWIPE_ON_COVER
import com.ssilencce.util.USE_FOLDER_ART
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import org.koin.androidx.viewmodel.ext.android.activityViewModel

@SuppressLint("ClickableViewAccessibility")
class CoverPagerFragment :
    Fragment(R.layout.fragment_player_album_cover),
    ViewPager.OnPageChangeListener,
    SharedPreferences.OnSharedPreferenceChangeListener,
    NavController.OnDestinationChangedListener {
    private val playerViewModel: PlayerViewModel by activityViewModel()

    private var _binding: FragmentPlayerAlbumCoverBinding? = null
    private val binding get() = _binding!!
    private val viewPager get() = binding.viewPager

    private var gesturesController: PlayerGesturesController? = null

    private var navController: NavController? = null
    private var coverLyricsFragment: CoverLyricsFragment? = null
    private val nps: NowPlayingScreen by lazy {
        Preferences.nowPlayingScreen
    }

    private var lyricsAnimator: AnimatorSet? = null
    private var isAnimatingLyrics: Boolean = false
    private val isLyricsViewVisible: Boolean
        get() = _binding?.coverLyricsFragment?.isVisible == true
    private var isShowLyricsOnCover: Boolean
        get() = Preferences.showLyricsOnCover
        set(value) {
            Preferences.showLyricsOnCover = value
        }

    val isAllowedToLoadLyrics: Boolean
        get() = nps.supportsCoverLyrics

    /**
     * True only while the inline lyrics container is part of the attached player view. Lyrics
     * availability must never depend on whether artwork loaded, only on the host being there.
     */
    val isLyricsHostAvailable: Boolean
        get() =
            _binding != null &&
                view?.isAttachedToWindow == true &&
                isAllowedToLoadLyrics &&
                coverLyricsFragmentOrNull()?.view != null

    private var callbacks: Callbacks? = null

    private var currentPosition = 0

    /** Now Playing panel state, supplied by the player fragment. */
    private var playerVisible = false
    private var inlineLyricsVisible = false
    private var fullscreenLyricsVisible = false
    private var imageEditorVisible = false
    private var screenOn = true
    private var musicPlaying = false
    private var videoReceiverRegistered = false
    private var videoHostVisible = false
    private var videoBackdropNotified = false
    private var videoPlaybackAllowed = false
    private var songPositionMs = 0L
    private var songDurationMs = 0L
    private var backgroundVideoHost: SongVideoBackgroundHost? = null

    private val screenReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                val powerManager = this@CoverPagerFragment.context?.getSystemService(PowerManager::class.java)
                screenOn = powerManager?.isInteractive ?: true
                publishVideoState()
            }
        }

    /** Set while the pager follows the player; page callbacks must not issue playback commands. */
    private var syncingWithPlayer = false

    /** Stable signatures of the pages currently bound to the pager. */
    private var boundSongKeys: List<PageKey> = emptyList()

    private data class PagerSnapshot(
        val queue: List<QueueSong>,
        val position: QueuePosition,
        val currentSong: Song,
    )

    /**
     * Identity of a cover page. The metadata fields are part of the signature so a queue
     * publication after a tag/cover write rebuilds the page instead of keeping a stale song.
     */
    private data class PageKey(
        val id: Long,
        val occurrence: Int,
        val modified: Long,
        val albumId: Long,
        val path: String,
    )

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentPlayerAlbumCoverBinding.bind(view)
        binding.abRepeatChip.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed,
        )
        binding.abRepeatChip.setContent {
            val abRepeat by playerViewModel.abRepeat.collectAsStateWithLifecycle()
            val abRepeatStart by playerViewModel.abRepeatStart.collectAsStateWithLifecycle()
            AbRepeatChip(
                abRepeat = abRepeat,
                abRepeatStart = abRepeatStart,
                onClear = playerViewModel::clearAbRepeat,
            )
        }
        coverLyricsFragment =
            childFragmentManager.findFragmentById(R.id.coverLyricsFragment) as? CoverLyricsFragment
        navController = findActivityNavController(R.id.fragment_container)
        navController?.addOnDestinationChangedListener(this)
        // The pager is always rebuilt from the live queue, never from a previous view's state.
        binding.viewPager.isSaveEnabled = false
        setupPageTransformer()
        setupEventObserver()
        Preferences.registerOnSharedPreferenceChangeListener(this)
        playerVisible = (parentFragment as? AbsPlayerFragment)?.isPlayerShown == true
        screenOn = context?.getSystemService(PowerManager::class.java)?.isInteractive ?: true
        musicPlaying = playerViewModel.isPlaying
        imageEditorVisible = ImageEditorVisibility.isOpen.value
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.isPlayingFlow.collect { playing ->
                musicPlaying = playing
                publishVideoState()
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            ImageEditorVisibility.isOpen.collect { open ->
                imageEditorVisible = open
                publishVideoState()
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.progressFlow.collect { position ->
                if (position >= 0L) {
                    songPositionMs = position
                    applyVideoProgress()
                }
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.durationFlow.collect { duration ->
                songDurationMs = if (duration > 0L) duration else 0L
                applyVideoProgress()
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            SongVideoStore.revision.collect {
                // Per-song visibility/placement/transform changes can alter both the
                // fullscreen host and whether lyrics should release the in-cover clip.
                publishVideoState()
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                backgroundVideoHost?.setSurfaceColor(scheme.surfaceColor)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.videoChromeHidden,
                playerViewModel.videoLyricsNavigation,
                playerViewModel.lyricsFullscreen,
            ) { chromeHidden, navigation, fullscreenLyrics -> Triple(chromeHidden, navigation, fullscreenLyrics) }
                .collect { applyVideoHostChromeState(animate = true) }
        }
        publishVideoState()
    }

    override fun onResume() {
        super.onResume()
        updateFullscreenVideo()
    }

    override fun onPause() {
        backgroundVideoHost?.releaseAndHide()
        notifyVideoBackdrop(false)
        super.onPause()
    }

    override fun onStart() {
        super.onStart()
        if (!videoReceiverRegistered) {
            ContextCompat.registerReceiver(
                requireContext(),
                screenReceiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_SCREEN_OFF)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            videoReceiverRegistered = true
            screenOn = requireContext().getSystemService(PowerManager::class.java)?.isInteractive ?: true
            publishVideoState()
        }
    }

    override fun onStop() {
        if (videoReceiverRegistered) {
            runCatching { requireContext().unregisterReceiver(screenReceiver) }
            videoReceiverRegistered = false
        }
        super.onStop()
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        removeRestoredPages()
    }

    override fun onDestinationChanged(
        controller: NavController,
        destination: NavDestination,
        arguments: androidx.savedstate.SavedState?,
    ) {
        if (isLyricsViewVisible && isShowLyricsOnCover) {
            // Keep cover lyrics awake only while the player is visible and not behind a dialog,
            // unless the user explicitly enabled Keep screen on for the whole player.
            activity?.keepScreenOn(
                Preferences.keepScreenOnForNowPlaying ||
                    (destination.navigatorName != "dialog" && playerViewModel.isPlaying),
            )
        }
    }

    private fun applyCurrentTransition() {
        if (nps.supportsCarouselEffect && Preferences.isCarouselEffect && !resources.isLandscape) {
            val metrics = resources.displayMetrics
            val ratio = metrics.heightPixels.toFloat() / metrics.widthPixels.toFloat()
            val padding = if (ratio >= 1.777f) 40 else 100
            viewPager.clipToPadding = false
            viewPager.setPadding(padding, 0, padding, 0)
            viewPager.pageMargin = 0
            viewPager.offscreenPageLimit = 1 // Only adjacent pages are visible in carousel
            viewPager.setPageTransformer(false, CarouselPagerTransformer(requireContext()))
        } else {
            val (transformer, reverse) =
                Preferences
                    .getNowPlayingTransition(nps)
                    .transformerFactory(R.id.player_image)
            viewPager.offscreenPageLimit = 2 // Parallax and other transitions need more pages
            viewPager.setPageTransformer(reverse, transformer)
        }
    }

    private fun setupPageTransformer() {
        val gesturesListener = (parentFragment as? AbsPlayerFragment)
        if (gesturesListener != null) {
            gesturesController =
                PlayerGesturesController(
                    context = viewPager.context,
                    acceptedGestures =
                        setOf(
                            GestureType.Tap,
                            GestureType.DoubleTap(GestureType.DoubleTap.TYPE_CENTER),
                            GestureType.DoubleTap(GestureType.DoubleTap.TYPE_LEFT_EDGE),
                            GestureType.DoubleTap(GestureType.DoubleTap.TYPE_RIGHT_EDGE),
                            GestureType.LongPress,
                        ),
                    listener = gesturesListener,
                )
            viewPager.setOnTouchListener(gesturesController)
        }
    }

    private fun setupEventObserver() {
        viewPager.addOnPageChangeListener(this)
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.queueFlow,
                playerViewModel.positionFlow,
                playerViewModel.currentSongFlow,
            ) { queue, position, currentSong -> PagerSnapshot(queue, position, currentSong) }
                .collect(::syncPager)
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.mediaEvent
                .filter { it == MediaEvent.MediaContentChanged }
                .collect {
                    // Artwork can become available after the first load (scan, tag write,
                    // mounted volume). Retry the visible page instead of keeping the placeholder.
                    refreshCurrentPage()
                }
        }
    }

    private fun syncPager(snapshot: PagerSnapshot) {
        val binding = _binding ?: return
        val pager = binding.viewPager
        val songs = pagerSongs(snapshot)
        val songKeys = stableSongKeys(songs)
        if (pager.adapter !is AlbumCoverPagerAdapter || songKeys != boundSongKeys) {
            bindAdapter(pager, songs, snapshot)
            boundSongKeys = songKeys
            requestColor(pager.currentItem)
        } else if (songs.isNotEmpty()) {
            val target = pageFor(snapshot, songs)
            if (pager.currentItem != target) {
                currentPosition = target
                // onPageSelected requests the palette color for the new page.
                moveToPage(pager, target, smoothScroll = true)
            }
        }
        updateFullscreenVideo()
    }

    /**
     * A queue publication can be momentarily empty while a timeline is replaced. Never blank
     * the cover (and the lyrics host) because of it: fall back to the playing song.
     */
    private fun pagerSongs(snapshot: PagerSnapshot): List<Song> {
        if (snapshot.queue.isNotEmpty()) return snapshot.queue
        return if (snapshot.currentSong.id != -1L) listOf(snapshot.currentSong) else emptyList()
    }

    private fun stableSongKeys(songs: List<Song>): List<PageKey> {
        val occurrences = HashMap<Long, Int>()
        return songs.map { song ->
            val count = occurrences.getOrDefault(song.id, 0)
            occurrences[song.id] = count + 1
            PageKey(
                id = song.id,
                occurrence = count,
                modified = song.rawDateModified,
                albumId = song.albumId,
                path = song.data,
            )
        }
    }

    private fun bindAdapter(
        pager: ViewPager,
        songs: List<Song>,
        snapshot: PagerSnapshot,
    ) {
        // Pages live in this fragment's own manager. Using the player's manager let restored
        // pages outlive the pager and shadow the live queue after a process/view restore.
        pager.adapter = AlbumCoverPagerAdapter(childFragmentManager, songs)
        applyCurrentTransition()
        publishVideoState()
        if (songs.isEmpty()) {
            currentPosition = 0
            return
        }
        val target = pageFor(snapshot, songs)
        currentPosition = target
        // ViewPager resets to page 0 when an adapter is set. Bind immediately; do not wait for
        // a draw pass, which is dropped when the pager is detached while the player is hidden.
        moveToPage(pager, target, smoothScroll = false)
    }

    /**
     * The page index that shows the current song. A valid queue position is authoritative (the
     * queue list and the position are published together and stay index-aligned); the current
     * song lookup is only a fallback for a temporarily undefined position, e.g. while a queue
     * publication from a source switch is still settling.
     */
    private fun pageFor(
        snapshot: PagerSnapshot,
        songs: List<Song>,
    ): Int {
        if (songs.isEmpty()) return 0
        val position = snapshot.position.current
        if (position in songs.indices) return position
        val currentIndex = indexOfSong(songs, snapshot.currentSong)
        return if (currentIndex >= 0) currentIndex else 0
    }

    private fun indexOfSong(
        songs: List<Song>,
        song: Song,
    ): Int {
        if (song.id == -1L) return -1
        val key = (song as? QueueSong)?.key
        if (key != null) {
            val index = songs.indexOfFirst { (it as? QueueSong)?.key == key }
            if (index >= 0) return index
        }
        return songs.indexOfFirst { it.id == song.id && it.data == song.data }
    }

    private fun moveToPage(
        pager: ViewPager,
        position: Int,
        smoothScroll: Boolean,
    ) {
        syncingWithPlayer = true
        try {
            pager.setCurrentItem(position, smoothScroll)
        } finally {
            syncingWithPlayer = false
        }
    }

    private fun refreshCurrentPage() {
        val binding = _binding ?: return
        val adapter = binding.viewPager.adapter as? AlbumCoverPagerAdapter ?: return
        val position = binding.viewPager.currentItem
        adapter.invalidatePage(position)
        if (position in 0 until adapter.count) {
            adapter.receiveColor(colorReceiver, position)
        }
    }

    /**
     * Child pages can be restored with the fragment after process death even when the live
     * queue no longer matches the saved timeline; the adapter recreates them from the queue.
     */
    private fun removeRestoredPages() {
        removeImageFragments(childFragmentManager)
        // Previous builds hosted the cover pages in the player's manager; a restored task can
        // still bring those orphans back into the pager container.
        if (isAdded) {
            removeImageFragments(parentFragmentManager)
        }
    }

    private fun removeImageFragments(manager: FragmentManager) {
        val pages = manager.fragments.filterIsInstance<ImageFragment>()
        if (pages.isEmpty()) return
        manager
            .beginTransaction()
            .apply { pages.forEach(::remove) }
            .commitAllowingStateLoss()
    }

    override fun onSharedPreferenceChanged(
        sharedPreferences: SharedPreferences,
        key: String?,
    ) {
        // A whole-map commit can enqueue a listener callback before teardown; the callback may
        // run after onDestroyView. Do not touch the binding after the view is gone.
        val binding = _binding ?: return
        if (Preferences.getNowPlayingColorSchemeKey(nps) == key) {
            requestColor(currentPosition)
        } else {
            when (key) {
                SWIPE_ON_COVER -> {
                    binding.viewPager.setAllowSwiping(Preferences.swipeOnCover)
                }

                Preferences.getNowPlayingTransitionKey(nps) -> {
                    applyCurrentTransition()
                }

                SONG_VIDEOS_ENABLED, SONG_VIDEOS_PAUSE_WITH_MUSIC, SONG_VIDEO_DISPLAY_MODE -> {
                    publishVideoState()
                }

                DISABLE_ALBUM_ART, USE_FOLDER_ART, IGNORE_MEDIA_STORE -> {
                    // The artwork source policy is part of the request key; reload the visible
                    // page instead of keeping the bitmap from the previous policy.
                    refreshCurrentPage()
                }
            }
        }
    }

    /** Called by the player fragment when the Now Playing panel is expanded/collapsed. */
    fun onPlayerVisibilityChanged(visible: Boolean) {
        if (playerVisible == visible) return
        playerVisible = visible
        publishVideoState()
    }

    /** Fullscreen lyrics fully cover the pager; release the clip until they close. */
    fun setVideoSuppressed(suppressed: Boolean) {
        if (fullscreenLyricsVisible == suppressed) return
        fullscreenLyricsVisible = suppressed
        publishVideoState()
    }

    internal fun applyVideoState(page: ImageFragment) {
        page.setVideoState(videoHostVisible, videoPlaybackAllowed, musicPlaying, songPositionMs, songDurationMs)
    }

    private fun publishVideoState() {
        val context = context
        val song = currentVideoSong()
        val fullscreenVideoActive =
            context != null &&
                song != null &&
                Preferences.songVideosEnabled &&
                SongVideoStore.isFullscreenVideoActive(context, song.id, Preferences.songVideoDisplayMode)
        // Fullscreen background video keeps playing behind inline and fullscreen lyrics; the
        // in-cover overlay keeps the run-8 rule (released while lyrics cover it).
        val lyricsCoverVideo = !fullscreenVideoActive && (inlineLyricsVisible || fullscreenLyricsVisible)
        val hostVisible =
            playerVisible &&
                screenOn &&
                !lyricsCoverVideo &&
                !imageEditorVisible
        val playbackAllowed = hostVisible && (musicPlaying || !Preferences.songVideosPauseWithMusic)
        videoHostVisible = hostVisible
        videoPlaybackAllowed = playbackAllowed
        val adapter = _binding?.viewPager?.adapter as? AlbumCoverPagerAdapter
        if (adapter != null) {
            for (position in 0 until adapter.count) {
                adapter
                    .getFragmentForVideo(position)
                    ?.setVideoState(hostVisible, playbackAllowed, musicPlaying, songPositionMs, songDurationMs)
            }
        }
        updateFullscreenVideo()
    }

    private fun applyVideoProgress() {
        val binding = _binding ?: return
        val adapter = binding.viewPager.adapter as? AlbumCoverPagerAdapter
        adapter
            ?.getFragmentForVideo(binding.viewPager.currentItem)
            ?.setVideoProgress(musicPlaying, songPositionMs, songDurationMs)
        backgroundVideoHost?.setSongPlaybackState(musicPlaying, songPositionMs, songDurationMs)
    }

    private fun currentVideoSong(): Song? {
        val binding = _binding ?: return null
        val adapter = binding.viewPager.adapter as? AlbumCoverPagerAdapter ?: return null
        return adapter.songAt(binding.viewPager.currentItem)
    }

    private fun updateFullscreenVideo() {
        val context = context ?: return
        val song = currentVideoSong()
        val fullscreen =
            song != null &&
                Preferences.songVideosEnabled &&
                SongVideoStore.isFullscreenVideoActive(context, song.id, Preferences.songVideoDisplayMode)
        val file =
            if (fullscreen && videoHostVisible && isResumed && song != null) {
                SongVideoStore.find(context, song.id)
            } else {
                null
            }
        if (file != null && song != null) {
            val host = backgroundVideoHost ?: createBackgroundHost() ?: return
            host.show(file, SongVideoStore.transformFor(context, song.id, SongVideoDisplayMode.FullscreenBackground))
            applyVideoHostChromeState(animate = false)
            host.setPlaybackActive(videoPlaybackAllowed)
            host.setSongPlaybackState(musicPlaying, songPositionMs, songDurationMs)
            notifyVideoBackdrop(true)
        } else {
            backgroundVideoHost?.releaseAndHide()
            notifyVideoBackdrop(false)
        }
    }

    /** Soft top/bottom gradients follow the auto-hidden chrome; lyrics navigation blurs the clip. */
    private fun applyVideoHostChromeState(animate: Boolean) {
        val host = backgroundVideoHost ?: return
        val chromeHidden = playerViewModel.videoChromeHidden.value
        val navigation = playerViewModel.videoLyricsNavigation.value
        val fullscreenLyrics = playerViewModel.isLyricsFullscreen
        host.setChromeVisible(!(chromeHidden || navigation || fullscreenLyrics), animate = animate)
        host.setSoftBlur(navigation)
    }

    /** Attached fullscreen video host container when the backdrop clip is shown, or null. */
    fun backgroundVideoHostView(): View? =
        if (videoHostVisible) {
            backgroundVideoHost?.visibleHostView()
        } else {
            null
        }

    private fun notifyVideoBackdrop(active: Boolean) {
        if (videoBackdropNotified == active) return
        videoBackdropNotified = active
        callbacks?.onVideoBackdropChanged(active)
    }

    /** Current cover page bounds, used by the crop editor to match the in-cover aspect ratio. */
    fun currentCoverSize(): Pair<Int, Int>? {
        val binding = _binding ?: return null
        val adapter = binding.viewPager.adapter as? AlbumCoverPagerAdapter ?: return null
        return adapter.getFragmentForVideo(binding.viewPager.currentItem)?.coverViewSize()
    }

    private fun createBackgroundHost(): SongVideoBackgroundHost? {
        val root = (parentFragment as? AbsPlayerFragment)?.view as? ViewGroup ?: return null
        val host =
            SongVideoBackgroundHost(
                root = root,
                paintScrim = !Preferences.isAuroraAppearance,
                compactScrim = nps == NowPlayingScreen.Peek,
                sideControls = nps != NowPlayingScreen.FullCover,
            )
        host.setSurfaceColor(playerViewModel.colorScheme.surfaceColor)
        backgroundVideoHost = host
        return host
    }

    override fun onPageScrolled(
        position: Int,
        positionOffset: Float,
        positionOffsetPixels: Int,
    ) {}

    override fun onPageScrollStateChanged(state: Int) {}

    override fun onPageSelected(position: Int) {
        currentPosition = position
        val adapter = _binding?.viewPager?.adapter as? AlbumCoverPagerAdapter
        adapter?.refreshFailedPage(position)
        requestColor(position)
        updateFullscreenVideo()
        if (syncingWithPlayer) return
        val song = adapter?.songAt(position) ?: return
        if (song.id == -1L) return
        // A swipe must only seek when the page still describes the live queue; a page from an
        // adapter that is being replaced must not issue a stale playSongAt.
        if (boundSongKeys != stableSongKeys(playerViewModel.queue)) return
        if (song.id == playerViewModel.currentSong.id) return
        playerViewModel.playSongAt(position)
    }

    override fun onDestroyView() {
        if (videoReceiverRegistered) {
            runCatching { requireContext().unregisterReceiver(screenReceiver) }
            videoReceiverRegistered = false
        }
        gesturesController?.release()
        gesturesController = null
        lyricsAnimator?.cancel()
        lyricsAnimator = null
        isAnimatingLyrics = false
        coverLyricsFragment = null
        boundSongKeys = emptyList()
        syncingWithPlayer = false
        backgroundVideoHost?.releaseAndHide()
        backgroundVideoHost = null
        notifyVideoBackdrop(false)
        songPositionMs = 0L
        songDurationMs = 0L
        viewPager.adapter = null
        viewPager.setOnTouchListener(null)
        viewPager.removeOnPageChangeListener(this)
        navController?.removeOnDestinationChangedListener(this)
        navController = null
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        super.onDestroyView()
        _binding = null
    }

    private fun coverLyricsFragmentOrNull(): CoverLyricsFragment? =
        coverLyricsFragment
            ?: (childFragmentManager.findFragmentById(R.id.coverLyricsFragment) as? CoverLyricsFragment)
                ?.also { coverLyricsFragment = it }

    /**
     * Returns true when the inline cover lyrics handled the action. False lets the player fall
     * back to the fullscreen lyrics overlay instead of animating a missing/detached host.
     */
    fun toggleLyrics(): Boolean {
        if (isAnimatingLyrics) return true
        if (isLyricsViewVisible) {
            hideLyrics(true)
            return true
        }
        return showLyrics(isForced = true)
    }

    fun showLyrics(isForced: Boolean = false): Boolean {
        if (!isAllowedToLoadLyrics || (!isShowLyricsOnCover && !isForced) || isAnimatingLyrics) {
            return false
        }
        val binding = _binding ?: return false
        val lyricsFragment = coverLyricsFragmentOrNull() ?: return false
        if (lyricsFragment.view == null || view?.isAttachedToWindow != true) return false

        isAnimatingLyrics = true
        inlineLyricsVisible = true
        publishVideoState()

        val animatorSet = AnimatorSet()
        animatorSet.playTogether(
            ObjectAnimator.ofFloat(binding.coverLyricsFragment, View.ALPHA, 1f),
            ObjectAnimator.ofFloat(binding.viewPager, View.ALPHA, 0f),
        )
        animatorSet.duration = SSILENCCE_ANIM_TIME
        animatorSet.doOnEnd {
            lyricsAnimator = null
            _binding?.viewPager?.isInvisible = true
            isAnimatingLyrics = false
            it.removeAllListeners()
        }
        animatorSet.doOnStart {
            if (isVisible) {
                childFragmentManager
                    .beginTransaction()
                    .setMaxLifecycle(lyricsFragment, Lifecycle.State.RESUMED)
                    .commitAllowingStateLoss()
            }
            isShowLyricsOnCover = true
            _binding?.coverLyricsFragment?.isVisible = true
        }
        callbacks?.onLyricsVisibilityChange(animatorSet, true)
        lyricsAnimator = animatorSet
        animatorSet.start()
        return true
    }

    fun hideLyrics(isPermanent: Boolean = false) {
        if (isAnimatingLyrics) return
        if (!isShowLyricsOnCover && !isLyricsViewVisible) return
        val binding = _binding ?: return
        val lyricsFragment = coverLyricsFragmentOrNull() ?: return

        isAnimatingLyrics = true
        inlineLyricsVisible = false
        publishVideoState()

        val animatorSet = AnimatorSet()
        animatorSet.playTogether(
            ObjectAnimator.ofFloat(binding.coverLyricsFragment, View.ALPHA, 0f),
            ObjectAnimator.ofFloat(binding.viewPager, View.ALPHA, 1f),
        )
        animatorSet.duration = SSILENCCE_ANIM_TIME
        animatorSet.doOnStart {
            _binding?.viewPager?.isInvisible = false
        }
        animatorSet.doOnEnd {
            lyricsAnimator = null
            if (isVisible) {
                childFragmentManager
                    .beginTransaction()
                    .setMaxLifecycle(lyricsFragment, Lifecycle.State.STARTED)
                    .commitAllowingStateLoss()
            }
            if (isPermanent) {
                isShowLyricsOnCover = false
            }
            _binding?.coverLyricsFragment?.isVisible = false
            isAnimatingLyrics = false
            it.removeAllListeners()
        }
        callbacks?.onLyricsVisibilityChange(animatorSet, false)
        lyricsAnimator = animatorSet
        animatorSet.start()
    }

    private fun requestColor(position: Int) {
        val binding = _binding ?: return
        val adapter = binding.viewPager.adapter as? AlbumCoverPagerAdapter ?: return
        if (position in 0 until adapter.count) {
            adapter.receiveColor(colorReceiver, position)
        }
    }

    private val colorReceiver =
        object : ColorReceiver {
            override fun onColorReady(
                color: PaletteColor,
                request: Int,
            ) {
                if (currentPosition == request) {
                    callbacks?.onColorChanged(color, request)
                }
            }
        }

    internal fun setCallbacks(callbacks: Callbacks?) {
        this.callbacks = callbacks
    }

    interface Callbacks {
        fun onColorChanged(
            color: PaletteColor,
            position: Int,
        )

        fun onLyricsVisibilityChange(
            animatorSet: AnimatorSet,
            lyricsVisible: Boolean,
        )

        /** Fullscreen background clip visibility for the player chrome (legacy masks/shadows). */
        fun onVideoBackdropChanged(active: Boolean) {}
    }

    companion object {
        const val TAG = "PlayerAlbumCoverFragment"
    }
}

class AlbumCoverPagerAdapter(
    fm: FragmentManager,
    private val dataSet: List<Song>,
) : CustomFragmentStatePagerAdapter(fm) {
    private var currentPaletteReceiver: ColorReceiver? = null
    private var currentColorReceiverPosition = -1

    override fun getItem(position: Int): Fragment = ImageFragment.newInstance(dataSet[position])

    override fun getCount(): Int = dataSet.size

    fun songAt(position: Int): Song? = dataSet.getOrNull(position)

    fun getFragmentForVideo(position: Int): ImageFragment? = getFragment(position) as? ImageFragment

    /** Drops a cached bitmap that may be stale after a media content change, then reloads. */
    fun invalidatePage(position: Int) {
        (getFragment(position) as? ImageFragment)?.invalidateArtwork()
    }

    /** Retries a page whose previous artwork load failed, e.g. when it is shown again. */
    fun refreshFailedPage(position: Int) {
        (getFragment(position) as? ImageFragment)?.refreshIfFailed()
    }

    override fun instantiateItem(
        container: ViewGroup,
        position: Int,
    ): Any {
        val o = super.instantiateItem(container, position)
        if (currentPaletteReceiver != null && currentColorReceiverPosition == position) {
            receiveColor(currentPaletteReceiver!!, currentColorReceiverPosition)
        }
        return o
    }

    /**
     * Only the latest passed [ImageFragment.ColorReceiver] is guaranteed to receive a response
     */
    fun receiveColor(
        paletteReceiver: ColorReceiver,
        @ColorInt position: Int,
    ) {
        val fragment = getFragment(position) as ImageFragment?
        if (fragment != null) {
            currentPaletteReceiver = null
            currentColorReceiverPosition = -1
            fragment.receivePalette(paletteReceiver, position)
        } else {
            currentPaletteReceiver = paletteReceiver
            currentColorReceiverPosition = position
        }
    }
}
