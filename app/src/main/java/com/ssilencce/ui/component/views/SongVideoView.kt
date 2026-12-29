package com.ssilencce.ui.component.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Movie
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.SurfaceTexture
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AttributeSet
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.appcompat.widget.AppCompatImageView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.ssilencce.core.model.video.SongVideoTransform
import com.ssilencce.core.model.video.centerCropAxisScales
import com.ssilencce.core.model.video.maxPanPx
import com.ssilencce.data.local.video.GifPreflight
import com.ssilencce.playback.renderer.videoOnlyTrackSelector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.max

/**
 * Muted looping (or playback-synced) song clip drawn on Now Playing.
 *
 * Video uses a single lightweight ExoPlayer with audio/text tracks disabled and the maximum
 * resolution video track selected, no audio focus and no wake lock. The decoded video renders to a
 * TextureView whose Surface buffer matches the decoded frame size; crop/scale is applied only by
 * the TextureView matrix (filtered GPU sampling), never by resizing the view. GIFs decode at full
 * source size (no target size / sample size downscale) and use an equivalent ImageView matrix,
 * with [Movie] on older releases. Playback is entirely driven by the owner: this view never starts
 * a player by itself beyond the latest [setPlaybackActive] and [setSongPlaybackState] values.
 */
class SongVideoView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
    ) : FrameLayout(context, attrs) {
        private val texture =
            TextureView(context).apply {
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
                // Keep GPU sampling filtered when the crop/scale matrix scales the frame.
                isOpaque = false
            }
        private val gifImage =
            AppCompatImageView(context).apply {
                scaleType = ImageView.ScaleType.MATRIX
                visibility = GONE
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }
        private val legacyGifView: GifMovieView? =
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                GifMovieView(context).apply { visibility = GONE }
            } else {
                null
            }
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private val textureMatrix = Matrix()
        private val gifMatrix = Matrix()

        private var player: ExoPlayer? = null
        private var playerSurface: Surface? = null
        private var animatedDrawable: Drawable? = null
        private var gifJob: Job? = null
        private var currentFile: File? = null
        private var playbackActive = false
        private var cornerRadiusPx = 0f
        private var videoWidth = 0
        private var videoHeight = 0
        private var pixelWidthHeightRatio = 1f
        private var gifWidth = 0
        private var gifHeight = 0
        private var clipDurationMs = 0L
        private var songDurationMs = 0L
        private var songPositionMs = 0L
        private var songPlaying = false
        private var wasPlaying = false
        private var currentTransform: SongVideoTransform = SongVideoTransform.Identity
        private var videoAspectListener: ((Float) -> Unit)? = null

        init {
            addView(texture, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            addView(gifImage, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            legacyGifView?.let { addView(it, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)) }
            visibility = GONE
            clipToOutline = true
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            isClickable = false
            isFocusable = false
            outlineProvider =
                object : ViewOutlineProvider() {
                    override fun getOutline(
                        view: View,
                        outline: Outline,
                    ) {
                        if (cornerRadiusPx > 0f) {
                            outline.setRoundRect(0, 0, view.width, view.height, cornerRadiusPx)
                        } else {
                            outline.setRect(0, 0, view.width, view.height)
                        }
                    }
                }
            texture.surfaceTextureListener =
                object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        surface: SurfaceTexture,
                        width: Int,
                        height: Int,
                    ) {
                        attachSurface(surface)
                        updateTextureTransform()
                    }

                    override fun onSurfaceTextureSizeChanged(
                        surface: SurfaceTexture,
                        width: Int,
                        height: Int,
                    ) {
                        // The view changed size; the Surface buffer stays at the decoded size.
                        applyDecodedBufferSize(surface)
                        updateTextureTransform()
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        detachSurface()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            gifImage.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
                if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                    updateGifMatrix()
                }
            }
        }

        fun setCornerRadius(radiusPx: Float) {
            val value = radiusPx.coerceAtLeast(0f)
            if (cornerRadiusPx != value) {
                cornerRadiusPx = value
                invalidateOutline()
            }
        }

        /** Receives the display aspect ratio of the loaded clip (width / height) for the editor. */
        fun setVideoAspectListener(listener: ((Float) -> Unit)?) {
            videoAspectListener = listener
            notifyVideoAspect()
        }

        /** Crop/scale transform applied through the texture/GIF matrix only. */
        fun setTransform(transform: SongVideoTransform) {
            val clean = transform.sanitized()
            if (currentTransform == clean) return
            currentTransform = clean
            updateTextureTransform()
            updateGifMatrix()
            legacyGifView?.setTransform(clean)
        }

        /** Shows [file], or clears the overlay when null. Re-binding the same file is a no-op. */
        fun bind(file: File?) {
            if (file == null) {
                release()
                return
            }
            if (currentFile?.absolutePath == file.absolutePath && hasPlayableContent()) {
                visibility = VISIBLE
                applyPlayback(syncAfterReady = true)
                return
            }
            clearPlayback()
            currentFile = file
            visibility = VISIBLE
            if (file.extension.equals("gif", ignoreCase = true)) {
                bindGif(file)
            } else {
                bindVideo(file)
            }
        }

        /** Pauses or resumes the clip without rebuilding the player. */
        fun setPlaybackActive(active: Boolean) {
            playbackActive = active
            applyPlayback()
        }

        /**
         * Feeds the host's playback state so a clip whose duration is within ±3 s of the song
         * follows seeks, pause/resume and resume/screen-on resyncs. A much shorter or longer clip
         * keeps looping as before.
         */
        fun setSongPlaybackState(
            playing: Boolean,
            positionMs: Long,
            durationMs: Long,
        ) {
            songPlaying = playing
            if (durationMs > 0L) {
                songDurationMs = durationMs
            } else if (durationMs == 0L) {
                songDurationMs = 0L
            }
            if (positionMs >= 0L) {
                songPositionMs = positionMs
            }
            applyPlayback()
            syncVideoPosition(force = false)
        }

        /** Releases the player and decoded frames; the host hides the overlay. */
        fun release() {
            clearPlayback()
            currentFile = null
            visibility = GONE
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            applyPlayback(syncAfterReady = true)
        }

        override fun onDetachedFromWindow() {
            player?.playWhenReady = false
            wasPlaying = false
            setAnimatedPlayback(false)
            legacyGifView?.setAnimating(false)
            super.onDetachedFromWindow()
        }

        override fun onSizeChanged(
            w: Int,
            h: Int,
            oldw: Int,
            oldh: Int,
        ) {
            super.onSizeChanged(w, h, oldw, oldh)
            updateTextureTransform()
            updateGifMatrix()
        }

        private fun hasPlayableContent(): Boolean = player != null || animatedDrawable != null || gifImage.drawable != null || legacyGifView?.hasMovie == true

        @OptIn(UnstableApi::class)
        private fun bindVideo(file: File) {
            gifImage.visibility = GONE
            gifJob?.cancel()
            legacyGifView?.visibility = GONE
            texture.visibility = VISIBLE
            val audioAttributes =
                AudioAttributes
                    .Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build()
            val exoPlayer =
                ExoPlayer
                    .Builder(context.applicationContext)
                    .setTrackSelector(videoOnlyTrackSelector(context.applicationContext))
                    .setAudioAttributes(audioAttributes, false)
                    .setHandleAudioBecomingNoisy(false)
                    .setWakeMode(C.WAKE_MODE_NONE)
                    .build()
            exoPlayer.volume = 0f
            exoPlayer.repeatMode = Player.REPEAT_MODE_ONE
            exoPlayer.addListener(
                object : Player.Listener {
                    override fun onVideoSizeChanged(videoSize: VideoSize) {
                        videoWidth = videoSize.width
                        videoHeight = videoSize.height
                        pixelWidthHeightRatio =
                            videoSize.pixelWidthHeightRatio.takeIf { it > 0f } ?: 1f
                        texture.surfaceTexture?.let(::applyDecodedBufferSize)
                        updateTextureTransform()
                        notifyVideoAspect()
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            val readyDuration = exoPlayer.duration
                            if (readyDuration > 0L) {
                                clipDurationMs = readyDuration
                                applyPlayback()
                            }
                        }
                    }
                },
            )
            player = exoPlayer
            texture.surfaceTexture?.let(::attachSurface)
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            exoPlayer.prepare()
            applyPlayback(syncAfterReady = true)
        }

        private fun attachSurface(surfaceTexture: SurfaceTexture) {
            val exo = player ?: return
            applyDecodedBufferSize(surfaceTexture)
            if (playerSurface != null) return
            val surface = Surface(surfaceTexture)
            playerSurface = surface
            exo.setVideoSurface(surface)
        }

        private fun detachSurface() {
            player?.setVideoSurface(null)
            playerSurface?.release()
            playerSurface = null
        }

        private fun applyDecodedBufferSize(surfaceTexture: SurfaceTexture) {
            if (videoWidth <= 0 || videoHeight <= 0) return
            // Always request buffers at the decoded frame size, never at the view size.
            runCatching { surfaceTexture.setDefaultBufferSize(videoWidth, videoHeight) }
        }

        private fun bindGif(file: File) {
            texture.visibility = GONE
            player?.release()
            player = null
            gifImage.setImageDrawable(null)
            clearAnimatedDrawable()
            gifJob?.cancel()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                legacyGifView?.visibility = GONE
                gifImage.visibility = VISIBLE
                gifJob =
                    scope.launch {
                        val drawable = withContext(Dispatchers.IO) { decodeAnimatedGif(file) }
                        if (currentFile?.absolutePath != file.absolutePath || drawable == null) return@launch
                        prepareAnimatedDrawable(drawable)
                        gifImage.setImageDrawable(drawable)
                        updateGifContentSize(drawable.intrinsicWidth, drawable.intrinsicHeight)
                        updateGifMatrix()
                        applyPlayback()
                    }
            } else {
                gifImage.visibility = GONE
                val movieView = legacyGifView ?: return
                movieView.visibility = VISIBLE
                gifJob =
                    scope.launch {
                        val movie =
                            withContext(Dispatchers.IO) {
                                if (!GifPreflight.isSafe(file)) {
                                    null
                                } else {
                                    runCatching { Movie.decodeFile(file.absolutePath) }.getOrNull()
                                }
                            }
                        if (currentFile?.absolutePath != file.absolutePath) return@launch
                        movieView.setMovie(movie)
                        movieView.setTransform(currentTransform)
                        if (movie != null) {
                            gifWidth = movie.width()
                            gifHeight = movie.height()
                            notifyVideoAspect()
                        }
                        movieView.setAnimating(playbackActive && isAttachedToWindow)
                    }
            }
        }

        private fun updateGifContentSize(
            width: Int,
            height: Int,
        ) {
            gifWidth = width
            gifHeight = height
            notifyVideoAspect()
        }

        @RequiresApi(Build.VERSION_CODES.P)
        private fun prepareAnimatedDrawable(drawable: Drawable) {
            if (drawable is AnimatedImageDrawable) {
                drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                animatedDrawable = drawable
            }
        }

        @RequiresApi(Build.VERSION_CODES.P)
        private fun decodeAnimatedGif(file: File): Drawable? {
            // Bound the allocation before the platform decoder touches pixel data; legacy clips
            // restored before preflight existed are checked here too.
            if (!GifPreflight.isSafe(file)) return null
            return runCatching {
                // Full source resolution: never set a target size or sample-size downscale.
                ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) { _, info, _ ->
                    val width = info.size.width
                    val height = info.size.height
                    if (width <= 0 ||
                        height <= 0 ||
                        width > GifPreflight.MAX_SIDE_PX ||
                        height > GifPreflight.MAX_SIDE_PX ||
                        width.toLong() * height.toLong() > GifPreflight.MAX_FRAME_PIXELS
                    ) {
                        throw IllegalStateException("Unsafe GIF header ${width}x$height")
                    }
                }
            }.getOrNull()
        }

        private fun applyPlayback(syncAfterReady: Boolean = false) {
            val attachedVisible = playbackActive && isAttachedToWindow && visibility == VISIBLE
            val exo = player
            if (exo != null) {
                val wantPlay = attachedVisible && (!isSynced() || songPlaying)
                exo.playWhenReady = wantPlay
                if (wantPlay) {
                    syncVideoPosition(force = !wasPlaying || syncAfterReady)
                } else if (isSynced() && songPositionMs >= 0L && exo.playbackState == Player.STATE_READY) {
                    // Keep a paused synced clip on the current song frame after a seek.
                    syncVideoPosition(force = false)
                }
                wasPlaying = wantPlay
            }
            setAnimatedPlayback(attachedVisible)
            legacyGifView?.setAnimating(attachedVisible)
        }

        private fun isSynced(): Boolean =
            clipDurationMs > 0L &&
                songDurationMs > 0L &&
                abs(clipDurationMs - songDurationMs) <= SYNC_MAX_DIFF_MS

        private fun syncVideoPosition(force: Boolean) {
            val exo = player ?: return
            val clipDuration = clipDurationMs
            if (clipDuration <= 0L || !isSynced() || songPositionMs < 0L) return
            val target = ((songPositionMs % clipDuration) + clipDuration) % clipDuration
            val drift = abs(exo.currentPosition - target)
            if (force || drift > SYNC_TOLERANCE_MS) {
                exo.seekTo(target)
            }
        }

        private fun setAnimatedPlayback(active: Boolean) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
            val animated = animatedDrawable as? AnimatedImageDrawable ?: return
            if (active) animated.start() else animated.stop()
        }

        private fun clearAnimatedDrawable() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                (animatedDrawable as? AnimatedImageDrawable)?.stop()
            }
            animatedDrawable = null
        }

        private fun clearPlayback() {
            detachSurface()
            gifJob?.cancel()
            gifJob = null
            clearAnimatedDrawable()
            gifImage.setImageDrawable(null)
            gifImage.visibility = GONE
            legacyGifView?.setMovie(null)
            legacyGifView?.setAnimating(false)
            legacyGifView?.visibility = GONE
            player?.release()
            player = null
            texture.visibility = GONE
            videoWidth = 0
            videoHeight = 0
            gifWidth = 0
            gifHeight = 0
            pixelWidthHeightRatio = 1f
            clipDurationMs = 0L
            wasPlaying = false
            currentTransform = SongVideoTransform.Identity
            textureMatrix.reset()
            texture.setTransform(textureMatrix)
            gifMatrix.reset()
            gifImage.imageMatrix = gifMatrix
        }

        private fun contentAspectRatio(): Float =
            when {
                videoWidth > 0 && videoHeight > 0 -> {
                    (videoWidth * pixelWidthHeightRatio) / videoHeight.toFloat()
                }

                gifWidth > 0 && gifHeight > 0 -> {
                    gifWidth.toFloat() / gifHeight.toFloat()
                }

                else -> {
                    0f
                }
            }

        private fun notifyVideoAspect() {
            val aspect = contentAspectRatio()
            if (aspect.isFinite() && aspect > 0f) {
                videoAspectListener?.invoke(aspect)
            }
        }

        private fun updateTextureTransform() {
            val viewWidth = (if (texture.width > 0) texture.width else width).toFloat()
            val viewHeight = (if (texture.height > 0) texture.height else height).toFloat()
            if (viewWidth <= 0f || viewHeight <= 0f) return
            val videoAspect = contentAspectRatio()
            if (videoAspect.isFinite().not() || videoAspect <= 0f) {
                textureMatrix.reset()
                texture.setTransform(textureMatrix)
                return
            }
            val viewAspect = viewWidth / viewHeight
            val transform = currentTransform.sanitized()
            // TextureView stretches the decoded frame to the view bounds by default. Scaling only
            // the overflowing axis turns that stretch into a centered fill; the user's scale
            // multiplies both axes and pan shifts the already-covered content within its bounds.
            val (baseScaleX, baseScaleY) = centerCropAxisScales(videoAspect, viewAspect)
            val scaleX = baseScaleX * transform.scale
            val scaleY = baseScaleY * transform.scale
            val (maxPanX, maxPanY) = transform.maxPanPx(viewWidth, viewHeight, videoAspect)
            val panX = transform.offsetX * maxPanX
            val panY = transform.offsetY * maxPanY
            textureMatrix.reset()
            textureMatrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
            if (panX != 0f || panY != 0f) {
                textureMatrix.postTranslate(panX, panY)
            }
            texture.setTransform(textureMatrix)
        }

        private fun updateGifMatrix() {
            val drawable = gifImage.drawable
            if (drawable == null) {
                gifMatrix.reset()
                gifImage.imageMatrix = gifMatrix
                return
            }
            val viewWidth = (if (gifImage.width > 0) gifImage.width else width).toFloat()
            val viewHeight = (if (gifImage.height > 0) gifImage.height else height).toFloat()
            if (viewWidth <= 0f || viewHeight <= 0f) return
            val drawableWidth = drawable.intrinsicWidth.coerceAtLeast(1)
            val drawableHeight = drawable.intrinsicHeight.coerceAtLeast(1)
            val aspect =
                if (gifWidth > 0 && gifHeight > 0) {
                    gifWidth.toFloat() / gifHeight.toFloat()
                } else {
                    drawableWidth.toFloat() / drawableHeight.toFloat()
                }
            val transform = currentTransform.sanitized()
            val baseScale = max(viewWidth / drawableWidth.toFloat(), viewHeight / drawableHeight.toFloat())
            val totalScale = baseScale * transform.scale
            val (maxPanX, maxPanY) = transform.maxPanPx(viewWidth, viewHeight, aspect)
            val panX = transform.offsetX * maxPanX
            val panY = transform.offsetY * maxPanY
            val tx = (viewWidth - drawableWidth * totalScale) / 2f + panX
            val ty = (viewHeight - drawableHeight * totalScale) / 2f + panY
            gifMatrix.reset()
            gifMatrix.setScale(totalScale, totalScale)
            gifMatrix.postTranslate(tx, ty)
            gifImage.imageMatrix = gifMatrix
        }

        private class GifMovieView(
            context: Context,
        ) : View(context) {
            private val handler = Handler(Looper.getMainLooper())
            private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            private var movie: Movie? = null
            private var animating = false
            private var startedAt = 0L
            private var transform: SongVideoTransform = SongVideoTransform.Identity

            val hasMovie: Boolean
                get() = movie != null

            private val frame =
                object : Runnable {
                    override fun run() {
                        if (!animating) return
                        invalidate()
                        handler.postDelayed(this, FRAME_DELAY_MS)
                    }
                }

            fun setMovie(movie: Movie?) {
                this.movie = movie
                invalidate()
            }

            fun setTransform(value: SongVideoTransform) {
                transform = value.sanitized()
                invalidate()
            }

            fun setAnimating(value: Boolean) {
                if (animating == value) return
                animating = value
                handler.removeCallbacks(frame)
                if (value && movie != null) {
                    startedAt = SystemClock.uptimeMillis()
                    handler.post(frame)
                }
            }

            override fun onDraw(canvas: Canvas) {
                val movie = movie ?: return
                val duration = movie.duration()
                if (duration > 0) {
                    movie.setTime(((SystemClock.uptimeMillis() - startedAt) % duration).toInt())
                }
                val movieWidth = movie.width().toFloat()
                val movieHeight = movie.height().toFloat()
                if (movieWidth <= 0f || movieHeight <= 0f) return
                val viewWidth = width.toFloat()
                val viewHeight = height.toFloat()
                val aspect = movieWidth / movieHeight
                val baseScale = max(viewWidth / movieWidth, viewHeight / movieHeight)
                val totalScale = baseScale * transform.scale
                val (maxPanX, maxPanY) = transform.maxPanPx(viewWidth, viewHeight, aspect)
                val panX = transform.offsetX * maxPanX
                val panY = transform.offsetY * maxPanY
                val tx = (viewWidth - movieWidth * totalScale) / 2f + panX
                val ty = (viewHeight - movieHeight * totalScale) / 2f + panY
                canvas.save()
                canvas.translate(tx, ty)
                canvas.scale(totalScale, totalScale)
                movie.draw(canvas, 0f, 0f, paint)
                canvas.restore()
            }

            override fun onDetachedFromWindow() {
                handler.removeCallbacks(frame)
                super.onDetachedFromWindow()
            }
        }

        companion object {
            private const val FRAME_DELAY_MS = 16L
            private const val SYNC_MAX_DIFF_MS = 3_000L
            private const val SYNC_TOLERANCE_MS = 400L
        }
    }
