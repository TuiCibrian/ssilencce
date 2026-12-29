package com.ssilencce.ui.screen.player.cover.page

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.os.BundleCompat
import androidx.core.view.doOnLayout
import androidx.core.view.updateLayoutParams
import androidx.core.view.updateMarginsRelative
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil3.SingletonImageLoader
import coil3.dispose
import coil3.memory.MemoryCache
import coil3.request.Disposable
import coil3.size.Precision
import coil3.size.Scale
import coil3.size.Size
import coil3.toBitmap
import com.google.android.material.shape.Shapeable
import com.ssilencce.R
import com.ssilencce.coil.crispCoverArtwork
import com.ssilencce.coil.songArtworkCacheIdentity
import com.ssilencce.coil.songImage
import com.ssilencce.core.model.PaletteColor
import com.ssilencce.core.model.theme.CoverShape
import com.ssilencce.core.model.theme.NowPlayingScreen
import com.ssilencce.core.model.video.SongVideoDisplayMode
import com.ssilencce.core.palette.PaletteProcessor
import com.ssilencce.data.local.video.SongVideoStore
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.EXTRA_SONG
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.requestView
import com.ssilencce.extensions.withArgs
import com.ssilencce.ui.component.views.SongVideoView
import com.ssilencce.ui.screen.player.cover.CoverPagerFragment
import com.ssilencce.ui.theme.applyCoverShape
import com.ssilencce.util.Preferences
import com.ssilencce.util.SONG_VIDEOS_ENABLED
import com.ssilencce.util.SONG_VIDEO_DISPLAY_MODE
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ImageFragment : Fragment() {
    private var isColorReady = false
    private var loadFailed = false
    private lateinit var color: PaletteColor
    private lateinit var song: Song
    private var colorReceiver: ColorReceiver? = null
    private var request = 0

    private var disposable: Disposable? = null
    private var albumCover: ImageView? = null
    private var imageCacheKey: String? = null
    private var layoutChangeListener: View.OnLayoutChangeListener? = null
    private var loadedCoverSide = 0
    private var loadGeneration = 0
    private var songVideoView: SongVideoView? = null
    private var videoHostVisible = false
    private var videoPlaybackAllowed = false
    private var songPlaying = false
    private var songPositionMs = 0L
    private var songDurationMs = 0L

    private val videoPreferenceListener =
        android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == SONG_VIDEOS_ENABLED || key == SONG_VIDEO_DISPLAY_MODE) {
                updateCoverVisibility()
                if (videoHostVisible && isResumed) {
                    bindSongVideo()
                }
                updateVideoPlayback()
            }
        }

    private val nowPlayingScreen: NowPlayingScreen
        get() = Preferences.nowPlayingScreen

    private fun getLayoutWithPlayerTheme(): Int {
        if (nowPlayingScreen.supportsCarouselEffect) {
            if (Preferences.isCarouselEffect) {
                return R.layout.fragment_album_cover_carousel
            }
        }
        return nowPlayingScreen.albumCoverLayoutRes
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        song = BundleCompat.getParcelable(requireArguments(), EXTRA_SONG, Song::class.java)!!
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = inflater.inflate(getLayoutWithPlayerTheme(), container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        albumCover = view.findViewById(R.id.player_image)
        setupImageStyle()
        setupSongVideo()
        updateCoverVisibility()
        albumCover?.let { cover ->
            val listener =
                View.OnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
                    if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                        loadAlbumCoverIfNeeded()
                        updateSongVideoShape()
                    }
                }
            layoutChangeListener = listener
            cover.addOnLayoutChangeListener(listener)
            cover.doOnLayout { loadAlbumCoverIfNeeded() }
        }
        Preferences.registerOnSharedPreferenceChangeListener(videoPreferenceListener)
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            SongVideoStore.revision.collect {
                updateCoverVisibility()
                // While lyrics or the image editor cover the page the host is hidden and any
                // existing clip player has been released; do not rebuild it behind them.
                if (videoHostVisible && isResumed) {
                    bindSongVideo()
                    updateVideoPlayback()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateCoverVisibility()
        (parentFragment as? CoverPagerFragment)?.applyVideoState(this)
        if (videoHostVisible) {
            bindSongVideo()
            updateVideoPlayback()
        }
    }

    override fun onPause() {
        songVideoView?.release()
        super.onPause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        Preferences.unregisterOnSharedPreferenceChangeListener(videoPreferenceListener)
        songVideoView?.release()
        songVideoView = null
        val cover = albumCover
        layoutChangeListener?.let { cover?.removeOnLayoutChangeListener(it) }
        layoutChangeListener = null
        loadGeneration++
        loadedCoverSide = 0
        disposable?.dispose()
        disposable = null
        cover?.dispose()
        albumCover = null
        imageCacheKey = null
        isColorReady = false
        colorReceiver = null
        videoHostVisible = false
        videoPlaybackAllowed = false
    }

    /** Video is shown only for the resumed (current) page and while the host is visible. */
    fun setVideoState(
        hostVisible: Boolean,
        playbackAllowed: Boolean,
        playing: Boolean,
        positionMs: Long,
        durationMs: Long,
    ) {
        videoHostVisible = hostVisible
        videoPlaybackAllowed = playbackAllowed
        songPlaying = playing
        songPositionMs = positionMs
        songDurationMs = durationMs
        val videoView = songVideoView ?: return
        if (!hostVisible) {
            videoView.release()
            return
        }
        if (!isResumed) return
        bindSongVideo()
        videoView.setSongPlaybackState(songPlaying, songPositionMs, songDurationMs)
        updateVideoPlayback()
    }

    /** Position/playing updates for the current page's clip (seek, pause/resume and sync). */
    fun setVideoProgress(
        playing: Boolean,
        positionMs: Long,
        durationMs: Long,
    ) {
        songPlaying = playing
        songPositionMs = positionMs
        songDurationMs = durationMs
        songVideoView?.setSongPlaybackState(songPlaying, songPositionMs, songDurationMs)
    }

    private fun setupSongVideo() {
        val cover = albumCover ?: return
        val parent = cover.parent as? ViewGroup ?: return
        val overlay = SongVideoView(requireContext())
        parent.addView(overlay, parent.indexOfChild(cover) + 1, overlayLayoutParams(cover, parent))
        overlay.doOnLayout { updateSongVideoShape() }
        songVideoView = overlay
    }

    /**
     * Fresh params that place the overlay exactly over the cover. Never copy the cover's
     * LayoutParams: ConstraintLayout's copy constructor shares internal solver state with the
     * source, which leaves the cover measured at 0x0.
     */
    private fun overlayLayoutParams(
        cover: View,
        parent: ViewGroup,
    ): ViewGroup.LayoutParams =
        when (parent) {
            is ConstraintLayout -> {
                if (cover.id == View.NO_ID) {
                    cover.id = View.generateViewId()
                }
                ConstraintLayout
                    .LayoutParams(0, 0)
                    .apply {
                        topToTop = cover.id
                        bottomToBottom = cover.id
                        startToStart = cover.id
                        endToEnd = cover.id
                    }
            }

            is FrameLayout -> {
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }

            is LinearLayout -> {
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }

            else -> {
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
        }

    private fun updateSongVideoShape() {
        val overlay = songVideoView ?: return
        val cover = albumCover ?: return
        val size = minOf(cover.width, cover.height).toFloat()
        if (size <= 0f) {
            overlay.setCornerRadius(0f)
            return
        }
        // Mirror the clip actually applied to the cover (ShapeableImageView or its Shapeable
        // card parent); styles without a shape keep square corners.
        val shapeable = cover as? Shapeable ?: cover.parent as? Shapeable
        val radius =
            shapeable
                ?.shapeAppearanceModel
                ?.topLeftCornerSize
                ?.getCornerSize(android.graphics.RectF(0f, 0f, size, size))
                ?.coerceIn(0f, size / 2f)
                ?: 0f
        overlay.setCornerRadius(radius)
    }

    private fun bindSongVideo() {
        val overlay = songVideoView ?: return
        val context = context ?: return
        val globalMode = Preferences.songVideoDisplayMode
        val inCoverActive =
            Preferences.songVideosEnabled &&
                SongVideoStore.isInCoverVideoActive(context, song.id, globalMode)
        if (!inCoverActive) {
            overlay.release()
            return
        }
        updateSongVideoShape()
        overlay.bind(SongVideoStore.find(context, song.id))
        overlay.setTransform(SongVideoStore.transformFor(context, song.id, SongVideoDisplayMode.InCover))
        overlay.setSongPlaybackState(songPlaying, songPositionMs, songDurationMs)
    }

    private fun updateVideoPlayback() {
        val context = context ?: return
        val active =
            videoHostVisible &&
                videoPlaybackAllowed &&
                isResumed &&
                Preferences.songVideosEnabled &&
                SongVideoStore.isInCoverVideoActive(context, song.id, Preferences.songVideoDisplayMode)
        songVideoView?.setPlaybackActive(active)
    }

    /**
     * In fullscreen reference mode the clip is hosted behind the whole player and the cover
     * disappears; keeping the page view and its gesture layer attached preserves cover gestures.
     * A per-song Show cover toggle or an In cover override keeps the cover visible.
     */
    private fun updateCoverVisibility() {
        val cover = albumCover ?: return
        val context = context ?: return
        val fullscreen =
            Preferences.songVideosEnabled &&
                SongVideoStore.isFullscreenVideoActive(context, song.id, Preferences.songVideoDisplayMode)
        cover.alpha = if (fullscreen) 0f else 1f
    }

    /** Current cover bounds for previewing the in-cover crop editor at the same aspect ratio. */
    fun coverViewSize(): Pair<Int, Int>? {
        val cover = albumCover ?: return null
        if (cover.width <= 0 || cover.height <= 0) return null
        return cover.width to cover.height
    }

    fun setupImageStyle() {
        val coverShape = Preferences.coverShape
        // Rounded is the historical behaviour: screens without a custom radius keep their layout.
        if (!nowPlayingScreen.supportsCustomCornerRadius && coverShape == CoverShape.Rounded) {
            return
        }

        val cornerRadius = Preferences.getNowPlayingImageCornerRadius(requireContext()).toFloat()
        val shapeable = albumCover as? Shapeable
        if (shapeable != null) {
            shapeable.applyCoverShape(coverShape, cornerRadius)
        } else {
            val card = requestView { it.findViewById<View>(R.id.player_image_card) }
            (card as? Shapeable)?.applyCoverShape(coverShape, cornerRadius)
        }

        if (nowPlayingScreen.supportsSmallImage && Preferences.isSmallImage) {
            val carouselCard = requestView { it.findViewById<View>(R.id.player_image_card) }
            if (carouselCard == null) {
                albumCover?.let { image ->
                    image.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                        updateMarginsRelative(start = marginStart * 2, end = marginEnd * 2)
                    }
                }
            }
        }
    }

    /** Reloads the cover for the already created page, e.g. when a scan or tag write added art. */
    fun refresh() {
        loadedCoverSide = 0
        if (view != null && albumCover != null) {
            loadAlbumCoverIfNeeded()
        }
    }

    /** Drops the cached bitmap and reloads, for artwork that changed after a successful load. */
    fun invalidateArtwork() {
        imageCacheKey?.let(::clearMemoryCacheEntry)
        refresh()
    }

    /** Retries a failed load when the page becomes visible again; art can appear later. */
    fun refreshIfFailed() {
        if (loadFailed) {
            refresh()
        }
    }

    private fun loadAlbumCoverIfNeeded() {
        val side = requestedCoverSide()
        if (side <= 0 || side == loadedCoverSide) return
        loadAlbumCover(side)
    }

    private fun loadAlbumCover(side: Int) {
        disposable?.dispose()
        loadedCoverSide = side
        val generation = ++loadGeneration
        val coverSize = Size(side, side)
        val cacheKey = coverMemoryCacheKey(coverSize)
        imageCacheKey = cacheKey
        loadFailed = false
        isColorReady = false
        disposable =
            albumCover?.songImage(song) {
                crispCoverArtwork()
                size(coverSize)
                precision(Precision.EXACT)
                // Center-cropped views need the short side filled even when the embedded art is
                // not square; FIT would decode one dimension smaller and upscale it in the view.
                scale(Scale.FILL)
                memoryCacheKey(cacheKey)
                listener(
                    onError = onError@{ _, _ ->
                        if (generation != loadGeneration) return@onError
                        // A failed request must not keep a stale/placeholder entry pinned for the
                        // next attempt; the page retries when it is shown again.
                        loadFailed = true
                        clearMemoryCacheEntry(cacheKey)
                        context?.let {
                            setPalette(PaletteColor.errorColor(it))
                        }
                    },
                    onSuccess = onSuccess@{ _, result ->
                        if (generation != loadGeneration) return@onSuccess
                        loadFailed = false
                        viewLifecycleOwner.lifecycleScope.launch {
                            val color =
                                withContext(Dispatchers.Default) {
                                    context?.let { fragmentCtx ->
                                        PaletteProcessor.getPaletteColor(fragmentCtx, result.image.toBitmap())
                                    }
                                }
                            if (isActive && generation == loadGeneration && color != null) {
                                setPalette(color)
                            }
                        }
                    },
                )
            }
    }

    /**
     * The now-playing cover is the largest bitmap on screen. Decode it at the view's real pixel
     * size (a square page asks for its side; full-bleed styles use the larger view dimension so
     * centerCrop is not upscaled from a width-only bitmap). The request is capped at the screen
     * size and at [MAX_PLAYER_COVER_SIZE_PX] to keep memory bounded on tablets and foldables.
     */
    private fun requestedCoverSide(): Int {
        val cover = albumCover ?: return 0
        val viewSide = maxOf(cover.width, cover.height)
        if (viewSide <= 0) return 0
        val metrics = resources.displayMetrics
        val screenSide = maxOf(metrics.widthPixels, metrics.heightPixels)
        return viewSide.coerceAtMost(screenSide).coerceAtMost(MAX_PLAYER_COVER_SIZE_PX)
    }

    /**
     * The cache key must describe the artwork itself, not only the song id: a tag edit, a new
     * folder/embedded cover or a changed artwork policy has to invalidate the previous bitmap.
     * The requested size stays part of the key so a larger decode never reuses a small bitmap.
     */
    private fun coverMemoryCacheKey(size: Size): String = "nowplaying:song:${size.width}x${size.height}:${songArtworkCacheIdentity(requireContext(), song)}"

    private fun clearMemoryCacheEntry(key: String) {
        val context = context ?: return
        SingletonImageLoader.get(context).memoryCache?.remove(MemoryCache.Key(key))
    }

    private fun setPalette(color: PaletteColor) {
        this.color = color
        isColorReady = true
        if (colorReceiver != null) {
            colorReceiver!!.onColorReady(color, request)
            colorReceiver = null
        }
    }

    fun receivePalette(
        paletteReceiver: ColorReceiver,
        request: Int,
    ) {
        if (isColorReady) {
            paletteReceiver.onColorReady(color, request)
        } else {
            this.colorReceiver = paletteReceiver
            this.request = request
        }
    }

    interface ColorReceiver {
        fun onColorReady(
            color: PaletteColor,
            request: Int,
        )
    }

    companion object {
        private const val MAX_PLAYER_COVER_SIZE_PX = 2048

        fun newInstance(song: Song) =
            ImageFragment().withArgs {
                putParcelable(EXTRA_SONG, song)
            }
    }
}
