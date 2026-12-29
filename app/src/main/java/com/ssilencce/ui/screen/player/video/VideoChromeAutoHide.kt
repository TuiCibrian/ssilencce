package com.ssilencce.ui.screen.player.video

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.Window
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssilencce.R
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.screen.player.VideoLyricsControlsBounds
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy

internal const val VIDEO_CHROME_AUTO_HIDE_MS = 4_000L
internal const val VIDEO_CHROME_FADE_MS = 200L

/** True when the system animator duration scale is above 0 (fade becomes instant at scale 0). */
internal fun areAnimationsEnabled(context: Context): Boolean =
    ValueAnimator.areAnimatorsEnabled() &&
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

/** Compose variant of [areAnimationsEnabled] that follows changes of the global scale. */
@Composable
internal fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(areAnimationsEnabled(context)) }
    DisposableEffect(context) {
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    enabled = areAnimationsEnabled(context)
                }
            }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer,
        )
        enabled = areAnimationsEnabled(context)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return enabled
}

internal fun isTouchExplorationEnabled(context: Context): Boolean {
    val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
    return manager.isEnabled && manager.isTouchExplorationEnabled
}

/** Compose variant that follows TalkBack/touch exploration state changes. */
@Composable
internal fun rememberTouchExplorationEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(isTouchExplorationEnabled(context)) }
    DisposableEffect(context) {
        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        if (manager == null) {
            onDispose {}
        } else {
            val update = { enabled = manager.isEnabled && manager.isTouchExplorationEnabled }
            val stateListener = AccessibilityManager.AccessibilityStateChangeListener { update() }
            val touchListener = AccessibilityManager.TouchExplorationStateChangeListener { update() }
            manager.addAccessibilityStateChangeListener(stateListener)
            manager.addTouchExplorationStateChangeListener(touchListener)
            update()
            onDispose {
                manager.removeAccessibilityStateChangeListener(stateListener)
                manager.removeTouchExplorationStateChangeListener(touchListener)
            }
        }
    }
    return enabled
}

/**
 * Observes pointer down/up edges in the Initial pass on an ancestor of the whole player surface.
 * Discrete state changes only (no per-move recomposition); [onPointerPressedChanged] lets the
 * auto-hide controller keep the chrome visible while a finger is down (long-press, drag).
 */
@Composable
internal fun Modifier.videoChromeTouchObserver(
    enabled: Boolean,
    onInteraction: () -> Unit,
    onPointerPressedChanged: ((Boolean) -> Unit)? = null,
): Modifier {
    val currentInteraction by rememberUpdatedState(onInteraction)
    val currentPressedChanged by rememberUpdatedState(onPointerPressedChanged)
    return if (!enabled) {
        this
    } else {
        pointerInput(Unit) {
            awaitPointerEventScope {
                var pressed = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    var edge = false
                    var anyPressed = false
                    for (change in event.changes) {
                        if (change.changedToDownIgnoreConsumed() || change.changedToUpIgnoreConsumed()) {
                            edge = true
                        }
                        if (change.pressed) anyPressed = true
                    }
                    if (edge) currentInteraction()
                    if (anyPressed != pressed) {
                        pressed = anyPressed
                        currentPressedChanged?.invoke(pressed)
                    }
                }
            }
        }
    }
}

/** 2 dp thin progress line shown in the video hidden state and the lyrics navigation bar. */
@Composable
internal fun VideoThinProgressLine(
    progress: Long,
    duration: Long,
    modifier: Modifier = Modifier,
    lineHeight: Dp = 2.dp,
) {
    val fraction =
        if (duration > 0L) {
            (progress.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    Canvas(modifier.fillMaxWidth().height(lineHeight)) {
        drawRect(Color.White.copy(alpha = .30f))
        if (fraction > 0f) {
            drawRect(Color.White, size = Size(size.width * fraction, size.height))
        }
    }
}

/** Small one-line "Title - Artist" of the hidden-video state (13sp semibold, soft shadow). */
@Composable
internal fun VideoHiddenTitle(
    title: String,
    artist: String,
    modifier: Modifier = Modifier,
) {
    val text = remember(title, artist) { if (artist.isBlank()) title else "$title - $artist" }
    val density = LocalDensity.current
    val shadow =
        remember(density) {
            Shadow(
                color = Color.Black.copy(alpha = .65f),
                offset = Offset(0f, with(density) { 1.dp.toPx() }),
                blurRadius = with(density) { 4.dp.toPx() },
            )
        }
    Text(
        text = text,
        modifier = modifier,
        color = Color.White,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(shadow = shadow),
    )
}

/**
 * Full-size invisible layer that captures the tap which reveals the hidden video controls. The
 * tap is consumed before any control can receive it (it never also triggers a control).
 */
@Composable
internal fun VideoHiddenTapCatcher(
    onReveal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reveal by rememberUpdatedState(onReveal)
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.changedToDownIgnoreConsumed() }) {
                                reveal()
                            }
                            event.changes.forEach { it.consume() }
                        }
                    }
                },
    )
}

/**
 * Legacy (XML view) player auto-hide controller for the fullscreen background song video.
 *
 * Fades the XML player chrome (every root view except the cover/lyrics host, the video host and
 * the Compose overlays) and publishes [PlayerViewModel.videoChromeHidden] for the over-video
 * lyrics and hidden overlay. Interactions are observed through a delegating window callback
 * (every touch in the activity window), the seek slider hook, gestures and window focus changes
 * (menus/popups/dialogs/sheets are separate windows and take focus away).
 */
internal class LegacyVideoChromeController(
    private val activity: Activity?,
    private val root: ViewGroup,
    private val playerViewModel: PlayerViewModel,
    private val keepAliveViews: () -> Set<View>,
    private val anchorViews: () -> List<View?>,
    private val onHiddenChanged: () -> Unit,
) {
    var hidden by mutableStateOf(false)
        private set

    private var videoActive = false
    private var playerShown = false
    private var lyricsFullscreen = false
    private var navigationActive = false
    private var restoreHiddenAfterNavigation = false
    private var seeking = false
    private var pointerDown = false
    private var windowFocused = true
    private var touchExploration = false
    private var chromeFadedOut = false

    private data class HiddenChromeView(
        val alpha: Float,
        val importantForAccessibility: Int,
    )

    private val hiddenViews = LinkedHashMap<View, HiddenChromeView>()
    private val handler = Handler(Looper.getMainLooper())
    private val hideRunnable = Runnable { hideIfAllowed() }
    private val accessibilityManager =
        root.context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    private var listenersInstalled = false
    private var focusListener: ViewTreeObserver.OnWindowFocusChangeListener? = null
    private var accessibilityListener: AccessibilityManager.AccessibilityStateChangeListener? = null
    private var touchExplorationListener: AccessibilityManager.TouchExplorationStateChangeListener? = null
    private var layoutListener: ViewTreeObserver.OnGlobalLayoutListener? = null
    private var originalWindowCallback: Window.Callback? = null
    private var proxyWindowCallback: Window.Callback? = null

    fun onVideoBackdropChanged(active: Boolean) {
        if (videoActive == active) {
            if (active) {
                scheduleHide()
                updateControlsBounds()
            }
            return
        }
        videoActive = active
        if (active) {
            windowFocused = root.hasWindowFocus()
            installListeners()
            installGeometryListener()
            updateTouchExplorationState()
            updateHidden(false)
            syncChromeFade()
            scheduleHide()
        } else {
            cancelHide()
            pointerDown = false
            updateHidden(false)
            syncChromeFade()
            uninstallGeometryListener()
            uninstallListeners()
        }
    }

    fun setPlayerShown(shown: Boolean) {
        if (playerShown == shown) return
        playerShown = shown
        if (shown) {
            scheduleHide()
        } else {
            cancelHide()
            updateHidden(false)
            syncChromeFade()
        }
    }

    fun setLyricsFullscreen(fullscreen: Boolean) {
        if (lyricsFullscreen == fullscreen) return
        lyricsFullscreen = fullscreen
        if (fullscreen) {
            cancelHide()
            updateHidden(false)
            syncChromeFade()
        } else {
            scheduleHide()
        }
    }

    fun setNavigationActive(active: Boolean) {
        if (navigationActive == active) return
        navigationActive = active
        if (active) {
            restoreHiddenAfterNavigation = hidden
            cancelHide()
            updateHidden(false)
            syncChromeFade()
        } else {
            val restoreHidden = restoreHiddenAfterNavigation
            restoreHiddenAfterNavigation = false
            if (restoreHidden) {
                hidden = true
                playerViewModel.setVideoChromeHidden(true)
                onHiddenChanged()
                syncChromeFade()
            } else {
                updateHidden(false)
                syncChromeFade()
                scheduleHide()
            }
        }
    }

    fun setSeeking(active: Boolean) {
        if (seeking == active) return
        seeking = active
        if (active) cancelHide() else scheduleHide()
    }

    /** Reveals the chrome after a tap on the hidden overlay (the tap is consumed there). */
    fun reveal() {
        if (navigationActive) return
        updateHidden(false)
        syncChromeFade()
        scheduleHide()
    }

    /** Hides the chrome immediately after a tap on the visible video area. */
    fun hideNow() {
        if (!canAutoHide(ignorePointerDown = true) || hidden) return
        cancelHide()
        updateHidden(true)
        syncChromeFade()
    }

    /** Called from the window touch observer for every touch down in the activity window. */
    fun noteWindowTouch() {
        if (!videoActive || lyricsFullscreen || navigationActive || hidden) return
        scheduleHide()
    }

    /** Called from player gestures (cover tap/double tap/long press/fling). */
    fun noteGesture() {
        if (!videoActive || lyricsFullscreen || navigationActive || hidden) return
        scheduleHide()
    }

    fun destroy() {
        cancelHide()
        pointerDown = false
        uninstallGeometryListener()
        uninstallListeners()
        restoreChromeImmediately()
        updateHidden(false)
        restoreHiddenAfterNavigation = false
    }

    private fun installGeometryListener() {
        if (layoutListener != null) return
        val listener =
            ViewTreeObserver.OnGlobalLayoutListener {
                if (videoActive) updateControlsBounds()
            }
        layoutListener = listener
        root.viewTreeObserver.addOnGlobalLayoutListener(listener)
        updateControlsBounds()
    }

    private fun uninstallGeometryListener() {
        layoutListener?.let { root.viewTreeObserver.removeOnGlobalLayoutListener(it) }
        layoutListener = null
        playerViewModel.setVideoLyricsControlsBounds(null)
    }

    private fun updateControlsBounds() {
        val width = (root.width - root.paddingLeft - root.paddingRight).toFloat()
        val height = (root.height - root.paddingTop - root.paddingBottom).toFloat()
        if (!videoActive || width <= 0f || height <= 0f) {
            playerViewModel.setVideoLyricsControlsBounds(null)
            return
        }
        val rootLocation = IntArray(2)
        root.getLocationInWindow(rootLocation)
        val originX = (rootLocation[0] + root.paddingLeft).toFloat()
        val originY = (rootLocation[1] + root.paddingTop).toFloat()
        val controlIds =
            intArrayOf(
                R.id.playbackControlsFragment,
                R.id.playbackControlsContainer,
                R.id.actionContainer,
                R.id.bottomActionContainer,
                R.id.actionGroup,
                R.id.titleContainer,
            )
        var left = Float.MAX_VALUE
        var top = Float.MAX_VALUE
        var right = Float.MIN_VALUE
        var bottom = Float.MIN_VALUE
        val viewLocation = IntArray(2)
        for (id in controlIds) {
            val control = root.findViewById<View?>(id) ?: continue
            if (!control.isShown || control.width <= 0 || control.height <= 0) continue
            control.getLocationInWindow(viewLocation)
            val viewLeft = viewLocation[0] - originX
            val viewTop = viewLocation[1] - originY
            val viewRight = viewLeft + control.width
            val viewBottom = viewTop + control.height
            if (viewLeft < left) left = viewLeft
            if (viewTop < top) top = viewTop
            if (viewRight > right) right = viewRight
            if (viewBottom > bottom) bottom = viewBottom
        }
        if (left == Float.MAX_VALUE || right <= left || bottom <= top) {
            playerViewModel.setVideoLyricsControlsBounds(null)
            return
        }
        val blockLeft = left.coerceIn(0f, width)
        val blockTop = top.coerceIn(0f, height)
        val blockRight = right.coerceIn(blockLeft, width)
        val blockBottom = bottom.coerceIn(blockTop, height)
        if (blockRight <= blockLeft || blockBottom <= blockTop) {
            playerViewModel.setVideoLyricsControlsBounds(null)
            return
        }
        // The free area is either the full-height band beside a right-anchored controls column
        // (landscape player styles) or the band above a bottom controls block (portrait and
        // FullCover). Pick it from the measured geometry instead of layout-specific ids.
        val sideColumn =
            width > height &&
                blockRight >= width * SIDE_COLUMN_MIN_RIGHT_FRACTION &&
                blockLeft >= width * SIDE_COLUMN_MIN_FREE_WIDTH_FRACTION &&
                blockLeft * height >= blockTop * width
        playerViewModel.setVideoLyricsControlsBounds(
            VideoLyricsControlsBounds(
                rootWidth = width,
                rootHeight = height,
                blockLeft = blockLeft,
                blockTop = blockTop,
                blockRight = blockRight,
                blockBottom = blockBottom,
                rightColumn = sideColumn,
                freeAreaOnly = sideColumn,
            ),
        )
    }

    private companion object {
        const val SIDE_COLUMN_MIN_RIGHT_FRACTION = 0.85f
        const val SIDE_COLUMN_MIN_FREE_WIDTH_FRACTION = 0.15f
    }

    private fun installListeners() {
        if (listenersInstalled) return
        listenersInstalled = true
        val focusChangeListener =
            ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
                windowFocused = hasFocus
                if (hasFocus) scheduleHide() else cancelHide()
            }
        focusListener = focusChangeListener
        root.viewTreeObserver.addOnWindowFocusChangeListener(focusChangeListener)
        accessibilityManager?.let { manager ->
            val stateListener = AccessibilityManager.AccessibilityStateChangeListener { updateTouchExplorationState() }
            val explorationListener = AccessibilityManager.TouchExplorationStateChangeListener { updateTouchExplorationState() }
            accessibilityListener = stateListener
            touchExplorationListener = explorationListener
            manager.addAccessibilityStateChangeListener(stateListener)
            manager.addTouchExplorationStateChangeListener(explorationListener)
        }
        installWindowTouchObserver()
    }

    private fun uninstallListeners() {
        if (!listenersInstalled) return
        listenersInstalled = false
        focusListener?.let { root.viewTreeObserver.removeOnWindowFocusChangeListener(it) }
        focusListener = null
        accessibilityManager?.let { manager ->
            accessibilityListener?.let { manager.removeAccessibilityStateChangeListener(it) }
            touchExplorationListener?.let { manager.removeTouchExplorationStateChangeListener(it) }
        }
        accessibilityListener = null
        touchExplorationListener = null
        uninstallWindowTouchObserver()
    }

    private fun updateTouchExplorationState() {
        val manager = accessibilityManager
        val enabled = manager != null && manager.isEnabled && manager.isTouchExplorationEnabled
        touchExploration = enabled
        if (enabled) {
            cancelHide()
            if (hidden) {
                updateHidden(false)
                syncChromeFade()
            }
        } else {
            scheduleHide()
        }
    }

    private fun installWindowTouchObserver() {
        if (proxyWindowCallback != null) return
        val window = activity?.window ?: return
        val original = window.callback ?: return
        val proxy =
            Proxy.newProxyInstance(
                Window.Callback::class.java.classLoader,
                arrayOf(Window.Callback::class.java),
            ) { _, method, args ->
                if (method.name == "dispatchTouchEvent") {
                    val methodArgs = args ?: emptyArray<Any?>()
                    (methodArgs.firstOrNull() as? MotionEvent)?.let { event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN -> {
                                pointerDown = true
                                noteWindowTouch()
                            }

                            MotionEvent.ACTION_UP,
                            MotionEvent.ACTION_CANCEL,
                            -> {
                                if (pointerDown) {
                                    pointerDown = false
                                    scheduleHide()
                                }
                            }
                        }
                    }
                }
                try {
                    method.invoke(original, *(args ?: emptyArray<Any?>()))
                } catch (error: InvocationTargetException) {
                    throw error.targetException
                }
            } as Window.Callback
        runCatching {
            window.callback = proxy
            originalWindowCallback = original
            proxyWindowCallback = proxy
        }
    }

    private fun uninstallWindowTouchObserver() {
        val proxy = proxyWindowCallback ?: return
        val window = activity?.window
        if (window != null && window.callback === proxy) {
            runCatching { window.callback = originalWindowCallback }
        }
        proxyWindowCallback = null
        originalWindowCallback = null
    }

    private fun canAutoHide(ignorePointerDown: Boolean = false): Boolean =
        videoActive &&
            playerShown &&
            !lyricsFullscreen &&
            !hidden &&
            !navigationActive &&
            !seeking &&
            (ignorePointerDown || !pointerDown) &&
            windowFocused &&
            !touchExploration

    private fun scheduleHide() {
        handler.removeCallbacks(hideRunnable)
        if (!canAutoHide()) return
        handler.postDelayed(hideRunnable, VIDEO_CHROME_AUTO_HIDE_MS)
    }

    private fun cancelHide() {
        handler.removeCallbacks(hideRunnable)
    }

    private fun hideIfAllowed() {
        if (!canAutoHide()) return
        hidden = true
        playerViewModel.setVideoChromeHidden(true)
        syncChromeFade()
        onHiddenChanged()
    }

    private fun updateHidden(value: Boolean) {
        if (hidden == value) return
        hidden = value
        playerViewModel.setVideoChromeHidden(value)
        onHiddenChanged()
    }

    private fun syncChromeFade() {
        val shouldHide = videoActive && !lyricsFullscreen && (hidden || navigationActive)
        if (shouldHide) {
            fadeChromeOut()
        } else {
            fadeChromeIn(animated = true)
        }
    }

    private fun fadeDuration(): Long = if (areAnimationsEnabled(root.context)) VIDEO_CHROME_FADE_MS else 0L

    private fun fadeChromeOut() {
        val duration = fadeDuration()
        val views = collectChromeViews()
        for (view in views) {
            if (hiddenViews.containsKey(view)) continue
            hiddenViews[view] =
                HiddenChromeView(
                    alpha = view.alpha,
                    importantForAccessibility = view.importantForAccessibility,
                )
            view.animate().cancel()
            view.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            if (duration == 0L) {
                view.alpha = 0f
                view.visibility = View.INVISIBLE
            } else {
                view
                    .animate()
                    .alpha(0f)
                    .setDuration(duration)
                    .withEndAction {
                        if (hiddenViews.containsKey(view)) {
                            view.visibility = View.INVISIBLE
                        }
                    }.start()
            }
        }
        chromeFadedOut = true
    }

    private fun fadeChromeIn(animated: Boolean) {
        if (hiddenViews.isEmpty()) {
            chromeFadedOut = false
            return
        }
        val duration = if (animated) fadeDuration() else 0L
        val entries = hiddenViews.entries.toList()
        hiddenViews.clear()
        chromeFadedOut = false
        for ((view, state) in entries) {
            view.animate().cancel()
            val startAlpha = if (view.visibility == View.INVISIBLE) 0f else view.alpha
            view.visibility = View.VISIBLE
            view.importantForAccessibility = state.importantForAccessibility
            if (duration == 0L) {
                view.alpha = state.alpha
            } else {
                view.alpha = startAlpha
                view
                    .animate()
                    .alpha(state.alpha)
                    .setDuration(duration)
                    .start()
            }
        }
    }

    private fun restoreChromeImmediately() {
        if (hiddenViews.isEmpty()) return
        val entries = hiddenViews.entries.toList()
        hiddenViews.clear()
        chromeFadedOut = false
        for ((view, state) in entries) {
            view.animate().cancel()
            view.visibility = View.VISIBLE
            view.importantForAccessibility = state.importantForAccessibility
            view.alpha = state.alpha
        }
    }

    /**
     * Chrome is every visible root view outside the cover/lyrics host, the fullscreen video host
     * and the Compose overlays owned by the player fragment. ViewGroups that contain one of the
     * anchors (Peek's cover row, Gradient's colorBackground) are recursed into so their siblings
     * fade while the anchor subtree stays untouched.
     */
    private fun collectChromeViews(): List<View> {
        val out = ArrayList<View>()
        val keep = keepAliveViews()
        val anchors = anchorViews().filterNotNull().toSet()
        for (index in 0 until root.childCount) {
            collectChromeView(root.getChildAt(index), keep, anchors, out)
        }
        return out
    }

    private fun collectChromeView(
        view: View,
        keep: Set<View>,
        anchors: Set<View>,
        out: MutableList<View>,
    ) {
        if (view in keep || view in anchors) return
        if (view.visibility != View.VISIBLE) return
        if (view is ViewGroup && containsAnchor(view, anchors)) {
            for (index in 0 until view.childCount) {
                collectChromeView(view.getChildAt(index), keep, anchors, out)
            }
        } else {
            out.add(view)
        }
    }

    private fun containsAnchor(
        view: View,
        anchors: Set<View>,
    ): Boolean {
        if (view in anchors) return true
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                if (containsAnchor(view.getChildAt(index), anchors)) return true
            }
        }
        return false
    }
}
