package com.ssilencce.ui.screen.player.video

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.constraintlayout.widget.ConstraintLayout
import com.ssilencce.R
import com.ssilencce.core.model.video.SongVideoTransform
import com.ssilencce.ui.component.views.SongVideoView
import java.io.File
import kotlin.math.abs

/**
 * Full-panel song video drawn behind a Now Playing fragment's UI.
 *
 * The host is inserted at the bottom of the fragment root's z-order (or of the gradient style's
 * background container) without changing any existing layout bounds, so toggling the display
 * mode never moves the player controls. Legacy styles keep soft top (header/controls) and bottom
 * (title/seek/controls) surface-colour gradients with text shadows over the clip (decision 3A: no
 * uniform full-panel scrim); Aurora draws its own Compose gradients and shadows instead.
 */
class SongVideoBackgroundHost(
    private val root: ViewGroup,
    private val paintScrim: Boolean,
    private val compactScrim: Boolean = false,
    private val sideControls: Boolean = false,
) {
    private val container = FrameLayout(root.context).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
    private val videoView = SongVideoView(root.context)
    private val scrimView: SongVideoScrimView? =
        if (paintScrim) SongVideoScrimView(root.context, compactScrim, sideControls) else null
    private var attached = false
    private var hostParent: ViewGroup? = null
    private var blurView: View? = null
    private var savedBlurAlpha = 1f
    private var controlShadowsApplied = false
    private var chromeVisible = true
    private var softBlurActive = false
    private var anchorListener: View.OnLayoutChangeListener? = null
    private val anchorListenerViews = ArrayList<View>()
    private val anchorCandidateIds =
        intArrayOf(
            R.id.playbackControlsContainer,
            R.id.playbackControlsFragment,
            R.id.actionContainer,
            R.id.bottomActionContainer,
            R.id.actionGroup,
            R.id.titleContainer,
        )

    init {
        container.addView(videoView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        scrimView?.let {
            container.addView(it, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
    }

    fun show(
        file: File,
        transform: SongVideoTransform = SongVideoTransform.Identity,
    ) {
        attachIfNeeded()
        attachAnchorListeners()
        videoView.bind(file)
        videoView.setTransform(transform)
        applyLegacyControlShadows(true)
        scrimView?.animate()?.cancel()
        scrimView?.alpha = if (chromeVisible) 1f else 0f
        applySoftBlur()
    }

    /** Fades the soft top/bottom gradients with the auto-hiding controls (200 ms, instant at scale 0). */
    fun setChromeVisible(
        visible: Boolean,
        animate: Boolean = true,
    ) {
        chromeVisible = visible
        val scrim = scrimView ?: return
        scrim.animate().cancel()
        val target = if (visible) 1f else 0f
        val duration = if (animate && areAnimationsEnabled(root.context)) VIDEO_CHROME_FADE_MS else 0L
        if (duration == 0L) {
            scrim.alpha = target
        } else {
            scrim
                .animate()
                .alpha(target)
                .setDuration(duration)
                .start()
        }
    }

    /**
     * Soft blur behind the lyrics navigation mode: RenderEffect ~10dp on API 31+, otherwise the
     * Compose overlay draws a light radial vignette.
     */
    fun setSoftBlur(active: Boolean) {
        if (softBlurActive == active) return
        softBlurActive = active
        applySoftBlur()
    }

    private fun applySoftBlur() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        applySoftBlurApi31(softBlurActive)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun applySoftBlurApi31(active: Boolean) {
        runCatching {
            if (active) {
                val radius = 10f * root.resources.displayMetrics.density
                videoView.setRenderEffect(
                    RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP),
                )
            } else {
                videoView.setRenderEffect(null)
            }
        }
    }

    /** The attached host container while a fullscreen backdrop clip is shown, or null. */
    fun visibleHostView(): View? = if (attached) container else null

    fun setPlaybackActive(active: Boolean) {
        videoView.setPlaybackActive(active)
    }

    fun setSongPlaybackState(
        playing: Boolean,
        positionMs: Long,
        durationMs: Long,
    ) {
        videoView.setSongPlaybackState(playing, positionMs, durationMs)
    }

    fun setSurfaceColor(color: Int) {
        scrimView?.setSurfaceColor(color)
    }

    fun releaseAndHide() {
        videoView.release()
        softBlurActive = false
        applySoftBlur()
        scrimView?.animate()?.cancel()
        applyLegacyControlShadows(false)
        detachAnchorListeners()
        if (!attached) return
        attached = false
        (hostParent ?: container.parent as? ViewGroup)?.removeView(container)
        hostParent = null
        blurView?.let { view ->
            view.alpha = savedBlurAlpha
            blurView = null
        }
    }

    /**
     * Measures the top of the visible playback controls block relative to the scrim on layout
     * changes (never per frame) so the bottom band follows tall control blocks such as legacy
     * FullCover landscape instead of assuming a fixed fraction of the height.
     */
    private fun attachAnchorListeners() {
        val scrim = scrimView ?: return
        if (compactScrim || anchorListener != null || !attached) return
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateControlsAnchor() }
        anchorListener = listener
        anchorListenerViews.clear()
        val directViews = listOf(root, scrim)
        for (view in directViews) {
            if (anchorListenerViews.none { it === view }) {
                anchorListenerViews.add(view)
                view.addOnLayoutChangeListener(listener)
            }
        }
        for (id in anchorCandidateIds) {
            val view = root.findViewById<View?>(id) ?: continue
            if (anchorListenerViews.none { it === view }) {
                anchorListenerViews.add(view)
                view.addOnLayoutChangeListener(listener)
            }
        }
        updateControlsAnchor()
    }

    private fun detachAnchorListeners() {
        val listener = anchorListener ?: return
        for (view in anchorListenerViews) {
            view.removeOnLayoutChangeListener(listener)
        }
        anchorListenerViews.clear()
        anchorListener = null
        scrimView?.setControlsTop(null)
    }

    private fun updateControlsAnchor() {
        val scrim = scrimView ?: return
        if (!attached || !scrim.isAttachedToWindow) {
            scrim.setControlsTop(null)
            return
        }
        val scrimLocation = IntArray(2)
        scrim.getLocationInWindow(scrimLocation)
        val location = IntArray(2)
        var top = Float.MAX_VALUE
        for (id in anchorCandidateIds) {
            val view = root.findViewById<View?>(id) ?: continue
            if (!view.isShown || view.width <= 0 || view.height <= 0) continue
            view.getLocationInWindow(location)
            val viewTop = (location[1] - scrimLocation[1]).toFloat()
            if (viewTop < top) top = viewTop
        }
        scrim.setControlsTop(if (top == Float.MAX_VALUE) null else top)
    }

    private fun applyLegacyControlShadows(active: Boolean) {
        if (!paintScrim || controlShadowsApplied == active) return
        controlShadowsApplied = active
        val density = root.resources.displayMetrics.density
        applyTextShadows(root, active, radius = 3f * density, dy = 1.5f * density)
    }

    private fun applyTextShadows(
        view: View,
        active: Boolean,
        radius: Float,
        dy: Float,
    ) {
        if (view is TextView) {
            if (active) {
                view.setShadowLayer(radius, 0f, dy, Color.argb(210, 0, 0, 0))
            } else {
                view.setShadowLayer(0f, 0f, 0f, 0)
            }
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                applyTextShadows(view.getChildAt(index), active, radius, dy)
            }
        }
    }

    private fun attachIfNeeded() {
        if (attached) return
        val parent = findHostParent() ?: return
        hostParent = parent
        val params =
            when (parent) {
                is ConstraintLayout -> {
                    ConstraintLayout
                        .LayoutParams(0, 0)
                        .apply {
                            topToTop = ConstraintLayout.LayoutParams.PARENT_ID
                            bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
                            startToStart = ConstraintLayout.LayoutParams.PARENT_ID
                            endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
                        }
                }

                is FrameLayout -> {
                    FrameLayout.LayoutParams(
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
        parent.addView(container, 0, params)
        attached = true
        // The blurred cover backdrop sits above the panel background; never let it cover the clip.
        root.findViewById<View?>(R.id.blur)?.let { blur ->
            blurView = blur
            savedBlurAlpha = blur.alpha
            blur.alpha = 0f
        }
    }

    private fun findHostParent(): ViewGroup? {
        val colorBackground = root.findViewById<View?>(R.id.colorBackground)
        if (colorBackground is ViewGroup) return colorBackground
        return root
    }

    private class SongVideoScrimView(
        context: Context,
        private val compactScrim: Boolean,
        private val sideControls: Boolean,
    ) : View(context) {
        private val density = resources.displayMetrics.density
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var surfaceColor = Color.BLACK
        private var topShader: LinearGradient? = null
        private var bottomShader: LinearGradient? = null
        private var sideShader: LinearGradient? = null
        private var compactShader: LinearGradient? = null
        private var anchoredShader: LinearGradient? = null
        private var controlsTop: Float? = null

        init {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        fun setControlsTop(top: Float?) {
            val normalized = top?.takeIf { it.isFinite() }?.coerceAtLeast(0f)
            val current = controlsTop
            if (normalized == null) {
                if (current == null) return
            } else if (current != null && abs(normalized - current) < 0.5f) {
                return
            }
            controlsTop = normalized
            rebuildShaders(width, height)
            invalidate()
        }

        fun setSurfaceColor(color: Int) {
            val rgb =
                if (Color.alpha(color) == 0) {
                    Color.BLACK
                } else {
                    Color.rgb(Color.red(color), Color.green(color), Color.blue(color))
                }
            if (rgb == surfaceColor) return
            surfaceColor = rgb
            rebuildShaders(width, height)
            invalidate()
        }

        override fun onSizeChanged(
            w: Int,
            h: Int,
            oldw: Int,
            oldh: Int,
        ) {
            super.onSizeChanged(w, h, oldw, oldh)
            rebuildShaders(w, h)
        }

        private fun rebuildShaders(
            w: Int,
            h: Int,
        ) {
            topShader = if (compactScrim) null else buildTopShader(h)
            bottomShader = if (compactScrim) null else buildBottomShader(h)
            sideShader = if (compactScrim || !sideControls || w <= h) null else buildSideShader(w)
            compactShader = if (compactScrim) buildCompactShader(h) else null
            val anchor = controlsTop
            anchoredShader =
                if (compactScrim || anchor == null) {
                    null
                } else {
                    buildAnchoredBottomShader(anchor, h)
                }
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            if (compactScrim) {
                val compact = compactShader ?: buildCompactShader(height)?.also { compactShader = it }
                if (compact != null) {
                    paint.shader = compact
                    canvas.drawRect(0f, 0f, w, h, paint)
                }
                return
            }
            // Decision 3A: nothing covers the centre; soft surface-colour gradients sit behind
            // the top header/controls and the measured bottom/right control area.
            val top = topShader ?: buildTopShader(height)?.also { topShader = it }
            if (top != null) {
                paint.shader = top
                canvas.drawRect(0f, 0f, w, h * TOP_END_FRACTION, paint)
            }
            val sideOnly = sideControls && w > h
            val anchor = controlsTop
            if (!sideOnly && anchor != null) {
                val anchored = anchoredShader ?: buildAnchoredBottomShader(anchor, height)?.also { anchoredShader = it }
                if (anchored != null) {
                    paint.shader = anchored
                    canvas.drawRect(0f, anchoredStart(anchor, height), w, h, paint)
                }
            } else {
                val bottom = bottomShader ?: buildBottomShader(height)?.also { bottomShader = it }
                if (bottom != null) {
                    paint.shader = bottom
                    canvas.drawRect(0f, h * BOTTOM_START_FRACTION, w, h, paint)
                }
            }
            if (sideControls && w > h) {
                val side = sideShader ?: buildSideShader(width)?.also { sideShader = it }
                if (side != null) {
                    paint.shader = side
                    canvas.drawRect(0f, 0f, w, h, paint)
                }
            }
        }

        private fun buildCompactShader(h: Int): LinearGradient? {
            if (h <= 0) return null
            return LinearGradient(
                0f,
                0f,
                0f,
                h.toFloat(),
                intArrayOf(
                    withAlpha(surfaceColor, .88f),
                    withAlpha(surfaceColor, .91f),
                    withAlpha(surfaceColor, .94f),
                ),
                floatArrayOf(0f, .35f, 1f),
                Shader.TileMode.CLAMP,
            )
        }

        private fun buildAnchoredBottomShader(
            anchor: Float,
            h: Int,
        ): LinearGradient? {
            if (h <= 0) return null
            val heightF = h.toFloat()
            val start = anchoredStart(anchor, h)
            val solid = anchor.coerceIn(start, heightF)
            val span = (heightF - start).coerceAtLeast(1f)
            val solidFraction = ((solid - start) / span).coerceIn(0f, 1f)
            return if (solidFraction <= 0.001f || solidFraction >= 0.999f) {
                LinearGradient(
                    0f,
                    start,
                    0f,
                    heightF,
                    intArrayOf(
                        withAlpha(surfaceColor, .88f),
                        withAlpha(surfaceColor, .94f),
                    ),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
            } else {
                LinearGradient(
                    0f,
                    start,
                    0f,
                    heightF,
                    intArrayOf(
                        withAlpha(surfaceColor, 0f),
                        withAlpha(surfaceColor, .88f),
                        withAlpha(surfaceColor, .94f),
                    ),
                    floatArrayOf(0f, solidFraction, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
        }

        private fun anchoredStart(
            anchor: Float,
            h: Int,
        ): Float = (anchor - ANCHOR_FADE_ABOVE_DP * density).coerceIn(0f, h.toFloat())

        private fun buildTopShader(h: Int): LinearGradient? {
            if (h <= 0) return null
            val end = minOf(h * TOP_END_FRACTION, 140f * density)
            return LinearGradient(
                0f,
                0f,
                0f,
                end,
                intArrayOf(
                    withAlpha(surfaceColor, .92f),
                    withAlpha(surfaceColor, .86f),
                    withAlpha(surfaceColor, 0f),
                ),
                floatArrayOf(0f, .55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }

        private fun buildBottomShader(h: Int): LinearGradient? {
            if (h <= 0) return null
            val start = h * BOTTOM_START_FRACTION
            return LinearGradient(
                0f,
                start,
                0f,
                h.toFloat(),
                intArrayOf(
                    withAlpha(surfaceColor, 0f),
                    withAlpha(surfaceColor, .35f),
                    withAlpha(surfaceColor, .78f),
                    withAlpha(surfaceColor, .88f),
                    withAlpha(surfaceColor, .92f),
                    withAlpha(surfaceColor, .94f),
                    withAlpha(surfaceColor, .95f),
                ),
                floatArrayOf(0f, .04f, .10f, .14f, .25f, .50f, 1f),
                Shader.TileMode.CLAMP,
            )
        }

        private fun buildSideShader(w: Int): LinearGradient? {
            if (w <= 0) return null
            val coverEdge = (height - 32f * density).coerceIn(0f, w.toFloat())
            val fadeStart = (coverEdge - 40f * density).coerceAtLeast(0f)
            val span = (w - fadeStart).coerceAtLeast(1f)
            val solidFraction = ((coverEdge - fadeStart) / span).coerceIn(0f, 1f)
            return if (solidFraction <= 0.001f) {
                LinearGradient(
                    fadeStart,
                    0f,
                    w.toFloat(),
                    0f,
                    intArrayOf(
                        withAlpha(surfaceColor, .90f),
                        withAlpha(surfaceColor, .95f),
                    ),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
            } else {
                LinearGradient(
                    fadeStart,
                    0f,
                    w.toFloat(),
                    0f,
                    intArrayOf(
                        withAlpha(surfaceColor, 0f),
                        withAlpha(surfaceColor, .90f),
                        withAlpha(surfaceColor, .95f),
                    ),
                    floatArrayOf(0f, solidFraction, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
        }

        private fun withAlpha(
            color: Int,
            alpha: Float,
        ): Int = Color.argb((255f * alpha).toInt().coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

        private companion object {
            private const val TOP_END_FRACTION = 0.24f
            private const val BOTTOM_START_FRACTION = 0.36f
            private const val ANCHOR_FADE_ABOVE_DP = 40f
        }
    }
}
