package com.ssilencce.ui.theme

import android.content.Context
import android.content.res.ColorStateList
import android.database.ContentObserver
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.widget.ActionMenuView
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.children
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL
import com.google.android.material.appbar.CollapsingToolbarLayout
import com.google.android.material.appbar.MaterialToolbar
import com.ssilencce.R
import com.ssilencce.ui.component.views.TopAppBarLayout
import com.ssilencce.util.Preferences
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Removes every opaque layer Material paints behind the floating Aurora action pills:
 * the AppBarLayout lift-on-scroll container color and elevation (Home, top-level lists,
 * album/artist detail, search) and the CollapsingToolbarLayout content/status scrims
 * (playlist detail, Top Tracks / Recently added detail list). The status-bar foreground,
 * app bar and toolbar stay fully transparent, so the scrolling content (artist circles,
 * song rows, covers) passes underneath the floating pills with no colour band.
 */
fun styleAuroraAppBar(appBar: AppBarLayout) {
    appBar.isLiftOnScroll = false
    appBar.stateListAnimator?.jumpToCurrentState()
    appBar.stateListAnimator = null
    appBar.background = null
    // Clear a lifted state only after removing the surface drawable, so no color animation starts.
    appBar.setLifted(false)
    appBar.elevation = 0f
    // Option H1: no status-bar scrim, the content scrolls under the transparent system bar.
    appBar.statusBarForeground = null
    appBar.children.filterIsInstance<CollapsingToolbarLayout>().forEach { collapsing ->
        collapsing.setContentScrimColor(Color.TRANSPARENT)
        collapsing.setStatusBarScrimColor(Color.TRANSPARENT)
        collapsing.background = null
        collapsing.elevation = 0f
    }
}

/**
 * Reference scroll treatment for the Aurora header (ssilencce-auroras.html CSS 927-998 and
 * JS 2609-2737): the title fades, translates and blurs away while the hamburger/search/
 * overflow actions stay on screen as floating glass pills over the collapsing header space.
 * Reduced motion snaps between the two states instead of interpolating, like the reference's
 * prefers-reduced-motion branch. Two compatible modes:
 * - Pinned bars: Home (`TopAppBarLayout`), the main lists and album/artist detail (plain
 *   `AppBarLayout`) pin their toolbar, fade the title and let the rows pass under the bar by
 *   dropping the Material scrolling-view behavior and reserving the measured header height as
 *   top padding (the padding scrolls away as the list moves).
 * - Collapsing bars (`R.id.app_bar` with `CollapsingToolbarLayout`, Top Tracks / Recently
 *   Added / playlist detail / search) keep their collapse behaviour and pinned toolbar; the
 *   action pills and the content title (`R.id.title` / `R.id.subtitle`) are driven with the
 *   same progress formula.
 */
fun styleAuroraHeaderScroll(root: View) {
    if (!Preferences.isAuroraAppearance) return
    val pinnedRoot = root.findViewById<View>(R.id.appBarLayout)
    val appBar = (pinnedRoot ?: root.findViewById<View>(R.id.app_bar)) as? AppBarLayout ?: return
    val collapsing = pinnedRoot == null
    val toolbar =
        (appBar as? TopAppBarLayout)?.toolbar
            ?: appBar.findViewById<MaterialToolbar>(R.id.toolbar)
            ?: return
    // Home scrolls in the NestedScrollView, list screens in recycler_view, detail screens in
    // recyclerView and the play-info detail in scrollView.
    val scrollView =
        root.findViewById<View>(R.id.container)
            ?: root.findViewById<View>(R.id.recycler_view)
            ?: root.findViewById<View>(R.id.recyclerView)
            ?: root.findViewById<View>(R.id.scrollView)
            ?: return
    if (scrollView.getTag(R.id.aurora_header_scroll_styled) == true) return
    scrollView.setTag(R.id.aurora_header_scroll_styled, true)
    val context = root.context
    val density = context.resources.displayMetrics.density
    val circleSize = (AuroraDesign.floatingCircleSize.value * density).roundToInt()
    // Keep the reference's 8 dp gap between adjacent circles: the action view is wider than the
    // painted circle, which the drawable centers inside the bounds.
    val actionWidth = circleSize + (8f * density).roundToInt()
    val threshold = 6f * density
    val range = 28f * density

    // Keep the actions visible instead of scrolling the whole bar away (floating state).
    // Collapsing bars already pin their toolbar, so their flags stay untouched.
    if (!collapsing) {
        if (appBar is TopAppBarLayout) {
            appBar.pinWhenScrolled()
        } else {
            toolbar.updateLayoutParams<AppBarLayout.LayoutParams> { scrollFlags = SCROLL_FLAG_NO_SCROLL }
        }
    }

    val titleViews = toolbar.children.filterIsInstance<TextView>().toMutableList()
    if (collapsing) {
        root.findViewById<TextView>(R.id.title)?.let(titleViews::add)
        root.findViewById<TextView>(R.id.subtitle)?.let(titleViews::add)
    }
    val actionViews = mutableListOf<View>()
    val originalBackgrounds = mutableListOf<Drawable?>()
    val floatingBackgrounds = mutableListOf<Drawable>()

    fun currentActions(): List<View> =
        toolbar.children
            .flatMap { child ->
                when (child) {
                    is ActionMenuView -> child.children
                    is ImageButton -> sequenceOf(child)
                    else -> emptySequence()
                }
            }.toList()

    // The Aurora app bar is 58 dp high, so a 56 dp painted action leaves the shared hairline gap
    // while matching the detail-header circles and the single AuroraDesign.floatingCircleSize token.
    fun sizeFloatingAction(view: View) {
        // AppCompat's overflow button ships asymmetric start/end padding (6/10 dp) and action
        // items inherit menu padding; either pushes the icon off the painted circle's centre.
        // Every Aurora action is icon-only, so drop the inherited padding before centring it.
        if (view.paddingStart != 0 || view.paddingTop != 0 || view.paddingEnd != 0 || view.paddingBottom != 0) {
            view.setPadding(0, 0, 0, 0)
        }
        if (view.minimumWidth != actionWidth) view.minimumWidth = actionWidth
        if (view.minimumHeight != circleSize) view.minimumHeight = circleSize
        val params = view.layoutParams ?: return
        if (params.width != actionWidth || params.height != circleSize) {
            params.width = actionWidth
            params.height = circleSize
            view.layoutParams = params
        }
    }

    // Menus are often inflated or invalidated after this styling runs (cold start, onResume),
    // which replaces the action views; re-register whenever the current set differs.
    fun syncActions() {
        val current = currentActions()
        current.forEach(::sizeFloatingAction)
        if (current == actionViews) return
        actionViews.forEachIndexed { index, view ->
            if (view !in current) view.background = originalBackgrounds[index]
        }
        val kept = current.associateWith { view -> actionViews.indexOf(view) }
        val newOriginals = current.map { view -> kept[view]?.takeIf { it >= 0 }?.let(originalBackgrounds::get) ?: view.background }
        val newFloating = current.map { view -> kept[view]?.takeIf { it >= 0 }?.let(floatingBackgrounds::get) ?: auroraFloatingActionDrawable(density) }
        actionViews.clear()
        actionViews += current
        originalBackgrounds.clear()
        originalBackgrounds += newOriginals
        floatingBackgrounds.clear()
        floatingBackgrounds += newFloating
    }
    syncActions()
    // Simple pinned bars do not move, so AppBarLayout.ScrollingViewBehavior cannot overlay the
    // content: its overlap ratio is derived from the app-bar scroll range, which is zero here.
    // Let the scrolling view fill the screen instead and reserve the measured header height as
    // top padding. The padding scrolls away and the rows pass under the transparent bar (H1).
    var overlayPinnedHeader = false
    if (!collapsing) {
        val params = scrollView.layoutParams as? CoordinatorLayout.LayoutParams
        if (params?.behavior is AppBarLayout.ScrollingViewBehavior) {
            params.behavior = null
            (scrollView as? ViewGroup)?.clipToPadding = false
            // The app bar is declared before the list on Home/play info; keep the pills on top.
            appBar.translationZ = 1f
            overlayPinnedHeader = true
        }
    }

    var reducedMotion = isAuroraReducedMotion(context)
    val motionObserver =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reducedMotion = isAuroraReducedMotion(context)
            }
        }

    var lastBlurRadius = -1f

    fun applyPinnedHeaderSpace(): Boolean {
        if (!overlayPinnedHeader) return false
        val headerHeight = appBar.height
        if (headerHeight <= 0 || scrollView.paddingTop == headerHeight) return false
        val recyclerView = scrollView as? RecyclerView
        val wasAtTop = recyclerView != null && recyclerView.computeVerticalScrollOffset() <= 0
        scrollView.updatePadding(top = headerHeight)
        if (recyclerView != null && wasAtTop) {
            // A RecyclerView already laid out keeps its first child anchored to the old pixel
            // offset when padding changes, which leaves the list scrolled by the new padding
            // (the Playlists shortcut header overlapped the status bar). Snap back to the top
            // so the first row starts below the header and the title stays visible.
            recyclerView.scrollToPosition(0)
            return true
        }
        return false
    }

    fun apply() {
        if (applyPinnedHeaderSpace()) scrollView.post { apply() }
        // View.computeVerticalScrollOffset is protected; RecyclerView exposes it publicly,
        // while Home's NestedScrollView reports its position through scrollY.
        val offset =
            when (scrollView) {
                is RecyclerView -> scrollView.computeVerticalScrollOffset()
                else -> scrollView.scrollY
            }.toFloat()
        var progress = ((offset - threshold) / range).coerceIn(0f, 1f)
        if (reducedMotion) progress = if (progress > .02f) 1f else 0f
        val floating = progress > .01f
        // Screens whose current level labels the screen (Folders) keep the toolbar title
        // readable while scrolling instead of fading it with the content. Read it on every
        // pass: the screen sets the tag after its own view is created, which can be later
        // than the activity-wide styling pass.
        val keepTitleVisible = appBar.getTag(R.id.aurora_keep_title_visible) == true

        if (keepTitleVisible) {
            titleViews.forEach { title ->
                title.alpha = 1f
                if (!collapsing) title.translationY = 0f
                title.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lastBlurRadius != 0f) {
                lastBlurRadius = 0f
                titleViews.forEach { title -> title.setRenderEffect(null) }
            }
        } else {
            titleViews.forEach { title ->
                title.alpha = 1f - progress
                if (!collapsing) title.translationY = -8f * density * progress
                title.importantForAccessibility =
                    if (progress >= .55f) View.IMPORTANT_FOR_ACCESSIBILITY_NO else View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val blurRadius = if (!reducedMotion && progress > .12f) 4f * density * progress else 0f
                if (abs(blurRadius - lastBlurRadius) >= .5f) {
                    lastBlurRadius = blurRadius
                    titleViews.forEach { title ->
                        title.setRenderEffect(
                            if (blurRadius > 0f) {
                                RenderEffect.createBlurEffect(blurRadius, blurRadius, Shader.TileMode.CLAMP)
                            } else {
                                null
                            },
                        )
                    }
                }
            }
        }
        syncActions()
        actionViews.forEachIndexed { index, action ->
            action.background = if (floating) floatingBackgrounds[index] else originalBackgrounds[index]
            action.elevation = if (floating) 2f * density else 0f
        }
        if (!collapsing) appBar.translationZ = 1f
    }

    val motionSettingsUri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
    context.contentResolver.registerContentObserver(motionSettingsUri, false, motionObserver)
    scrollView.addOnAttachStateChangeListener(
        object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                // Re-register after a detach that cleared the marker, so reduced-motion
                // updates keep working for a re-attached, already-styled view.
                if (view.getTag(R.id.aurora_header_scroll_styled) != true) {
                    view.setTag(R.id.aurora_header_scroll_styled, true)
                    context.contentResolver.registerContentObserver(motionSettingsUri, false, motionObserver)
                    view.post { apply() }
                }
            }

            override fun onViewDetachedFromWindow(view: View) {
                context.contentResolver.unregisterContentObserver(motionObserver)
                view.setTag(R.id.aurora_header_scroll_styled, null)
            }
        },
    )

    scrollView.setOnScrollChangeListener { _, _, _, _, _ -> apply() }
    // A late menu inflation lays the toolbar out again; restyle the new action views.
    toolbar.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> toolbar.post { apply() } }
    // Keep the reserved header space in sync with the measured app-bar height (rotation,
    // insets) and with fragment padding resets (grid/view-type changes).
    appBar.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> appBar.post { apply() } }
    scrollView.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
        if (overlayPinnedHeader && view.paddingTop != appBar.height) view.post { apply() }
    }
    appBar.post { apply() }
}

internal fun isAuroraReducedMotion(context: Context): Boolean = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

private fun auroraFloatingActionDrawable(density: Float): RippleDrawable {
    // No backdrop blur is available for View content; the translucent fill plus stroke is the
    // native equivalent of the reference pill (documented approximation).
    val pill = AuroraFloatingCircleDrawable(density)
    return RippleDrawable(ColorStateList.valueOf(0x1FFFFFFF), pill, null)
}

/**
 * Draws the shared floating circle centered in the action bounds, so the painted diameter equals
 * `AuroraDesign.floatingCircleSize` while the wider action view keeps an 8 dp gap between circles.
 */
private class AuroraFloatingCircleDrawable(
    density: Float,
) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xC716161A.toInt() }
    private val stroke =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = density.coerceAtLeast(1f)
            color = 0x17FFFFFF
        }

    override fun draw(canvas: Canvas) {
        val radius = minOf(bounds.width(), bounds.height()) / 2f
        if (radius <= 0f) return
        canvas.drawCircle(bounds.exactCenterX(), bounds.exactCenterY(), radius, fill)
        canvas.drawCircle(bounds.exactCenterX(), bounds.exactCenterY(), radius, stroke)
    }

    override fun getOutline(outline: Outline) {
        val radius = (minOf(bounds.width(), bounds.height()) / 2f).toInt().coerceAtLeast(0)
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        outline.setOval(cx - radius, cy - radius, cx + radius, cy + radius)
    }

    override fun setAlpha(alpha: Int) {
        fill.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fill.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
