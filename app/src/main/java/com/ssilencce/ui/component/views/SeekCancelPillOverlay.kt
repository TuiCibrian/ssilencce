package com.ssilencce.ui.component.views

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.DrawableCompat
import com.ssilencce.R
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Floating "Release here to cancel" drop target shown while a seek drag is in progress.
 *
 * The pill is added as a non-clickable, non-focusable child of the activity content view so it is
 * never clipped by scrolling containers or constrained by the seek bar's own bounds. Because it
 * does not consume touch events, the active drag keeps receiving every pointer event; the seek
 * bar compares the pointer screen coordinates against [containsScreenPoint].
 */
internal class SeekCancelPillOverlay(
    context: Context,
) {
    private val appContext: Context = context.findActivity() ?: context
    private val density = appContext.resources.displayMetrics.density
    private val hitSlopPx = dp(HIT_SLOP_DP)
    private val iconDrawable =
        AppCompatResources.getDrawable(appContext, R.drawable.ic_close_24dp)?.let {
            DrawableCompat.wrap(it).mutate()
        }
    private val background =
        GradientDrawable().apply {
            cornerRadius = dp(CORNER_RADIUS_DP)
            setColor(INACTIVE_BACKGROUND)
            setStroke(dp(1f).roundToInt().coerceAtLeast(1), INACTIVE_STROKE)
        }
    private val pill =
        TextView(appContext).apply {
            text = appContext.getString(R.string.seek_release_to_cancel)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, TEXT_SIZE_SP)
            includeFontPadding = false
            maxLines = 1
            gravity = Gravity.CENTER_VERTICAL
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(PADDING_HORIZONTAL_DP).roundToInt(), dp(PADDING_VERTICAL_DP).roundToInt(), dp(PADDING_HORIZONTAL_DP).roundToInt(), dp(PADDING_VERTICAL_DP).roundToInt())
            compoundDrawablePadding = dp(ICON_GAP_DP).roundToInt()
            val iconSize = dp(ICON_SIZE_DP).roundToInt()
            iconDrawable?.setBounds(0, 0, iconSize, iconSize)
            setCompoundDrawablesRelative(iconDrawable, null, null, null)
            this.background = this@SeekCancelPillOverlay.background
            elevation = dp(ELEVATION_DP)
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    private val screenRect = Rect()

    init {
        setTargeted(false)
    }

    fun showAbove(anchor: View) {
        val content = anchor.findContentFrame() ?: return
        if (content.width <= 0 || content.height <= 0) return
        if (pill.parent !== content) {
            (pill.parent as? android.view.ViewGroup)?.removeView(pill)
            content.addView(
                pill,
                FrameLayout
                    .LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { gravity = Gravity.TOP or Gravity.START },
            )
        }
        val availableWidth = (content.width - content.paddingLeft - content.paddingRight).coerceAtLeast(1)
        val availableHeight = (content.height - content.paddingTop - content.paddingBottom).coerceAtLeast(1)
        pill.measure(
            View.MeasureSpec.makeMeasureSpec(availableWidth, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        val pillWidth = pill.measuredWidth.coerceAtMost(availableWidth)
        val pillHeight = pill.measuredHeight
        val anchorLocation = IntArray(2)
        anchor.getLocationInWindow(anchorLocation)
        val contentLocation = IntArray(2)
        content.getLocationInWindow(contentLocation)
        val anchorLeft = anchorLocation[0] - contentLocation[0] - content.paddingLeft
        val anchorTop = anchorLocation[1] - contentLocation[1] - content.paddingTop
        val margin = dp(EDGE_MARGIN_DP).roundToInt()
        val overlap = dp(ROW_OVERLAP_DP).roundToInt()
        val left =
            (anchorLeft + anchor.width / 2f - pillWidth / 2f)
                .roundToInt()
                .coerceIn(margin, max(margin, availableWidth - pillWidth - margin))
        val top =
            (anchorTop - pillHeight + overlap)
                .coerceIn(margin, max(margin, availableHeight - pillHeight - margin))
        pill.layoutParams =
            FrameLayout.LayoutParams(pillWidth, pillHeight).apply {
                gravity = Gravity.TOP or Gravity.START
                leftMargin = left
                topMargin = top
            }
        pill.visibility = View.VISIBLE
        val contentScreen = IntArray(2)
        content.getLocationOnScreen(contentScreen)
        val screenLeft = contentScreen[0] + content.paddingLeft + left
        val screenTop = contentScreen[1] + content.paddingTop + top
        screenRect.set(screenLeft, screenTop, screenLeft + pillWidth, screenTop + pillHeight)
    }

    fun containsScreenPoint(
        rawX: Float,
        rawY: Float,
    ): Boolean =
        pill.parent != null &&
            rawX >= screenRect.left - hitSlopPx &&
            rawX <= screenRect.right + hitSlopPx &&
            rawY >= screenRect.top - hitSlopPx &&
            rawY <= screenRect.bottom + hitSlopPx

    fun setTargeted(value: Boolean) {
        background.setColor(if (value) ACTIVE_BACKGROUND else INACTIVE_BACKGROUND)
        background.setStroke(
            dp(1f).roundToInt().coerceAtLeast(1),
            if (value) Color.TRANSPARENT else INACTIVE_STROKE,
        )
        val foreground = if (value) ACTIVE_FOREGROUND else INACTIVE_FOREGROUND
        pill.setTextColor(foreground)
        iconDrawable?.let { DrawableCompat.setTint(it, foreground) }
    }

    fun hide() {
        pill.visibility = View.GONE
        (pill.parent as? android.view.ViewGroup)?.removeView(pill)
        screenRect.setEmpty()
        setTargeted(false)
    }

    private fun Context.findActivity(): Activity? {
        var current: Context? = this
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return current as? Activity
    }

    private fun View.findContentFrame(): FrameLayout? {
        val activity = context.findActivity()
        val content = activity?.findViewById<View>(android.R.id.content) as? FrameLayout
        if (content != null) return content
        return (rootView as? FrameLayout)?.takeIf { it !== this }
    }

    private fun dp(value: Float): Float = value * density

    private companion object {
        const val PADDING_HORIZONTAL_DP = 10f
        const val PADDING_VERTICAL_DP = 3f
        const val ICON_SIZE_DP = 12f
        const val ICON_GAP_DP = 4f
        const val CORNER_RADIUS_DP = 14f
        const val ELEVATION_DP = 6f
        const val TEXT_SIZE_SP = 12f
        const val ROW_OVERLAP_DP = 10f
        const val EDGE_MARGIN_DP = 8f
        const val HIT_SLOP_DP = 4f
        val INACTIVE_BACKGROUND = Color.parseColor("#E6101010")
        const val INACTIVE_STROKE = 0x33FFFFFF
        const val INACTIVE_FOREGROUND = Color.WHITE
        const val ACTIVE_BACKGROUND = Color.WHITE
        val ACTIVE_FOREGROUND = Color.parseColor("#FF101010")
    }
}

internal fun View.performSeekCancelFeedback() {
    val feedback =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
    performHapticFeedback(feedback)
}
