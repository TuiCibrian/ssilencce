package com.ssilencce.ui.theme

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.ssilencce.R
import com.ssilencce.util.Preferences
import kotlin.math.abs

/**
 * Fades and blurs the library play-all row as it scrolls away under the floating Aurora header,
 * using the same threshold, fade and blur treatment as [styleAuroraHeaderScroll]. The row itself
 * keeps scrolling with its list, so the fixed title and breadcrumb stay readable while the card
 * disappears smoothly instead of colliding with the header pills. Below API 31 (no RenderEffect)
 * only the fade runs; reduced motion snaps between the two states.
 */
class AuroraPlayAllHeaderFade(
    private val recyclerView: RecyclerView,
    private val targetProvider: () -> View?,
) : RecyclerView.OnScrollListener() {
    private val density = recyclerView.resources.displayMetrics.density
    private val aurora = Preferences.isAuroraAppearance
    private val reducedMotion = isAuroraReducedMotion(recyclerView.context)
    private var currentTarget: View? = null
    private var lastBlurRadius = -1f
    private var installed = false

    fun install() {
        installed = true
        recyclerView.addOnScrollListener(this)
        // The first layout may restore a scrolled position; apply once the header exists.
        recyclerView.post { if (installed) apply() }
    }

    fun uninstall() {
        installed = false
        recyclerView.removeOnScrollListener(this)
        reset()
    }

    /** Re-applies alpha/blur after the owner replaces the header content or resets the scroll. */
    fun refresh() {
        if (!installed) return
        recyclerView.post { if (installed) apply() }
    }

    override fun onScrolled(
        recyclerView: RecyclerView,
        dx: Int,
        dy: Int,
    ) {
        if (dx != 0 || dy != 0) apply()
    }

    private fun apply() {
        if (!installed || !aurora) return
        val target = targetProvider()?.takeIf { it.getTag(R.id.play_all_header_view) == true }
        if (target !== currentTarget) {
            reset()
            currentTarget = target
        }
        val view = target ?: return
        val offset = recyclerView.computeVerticalScrollOffset().toFloat()
        val threshold = 4f * density
        val range = view.height.takeIf { it > 0 }?.toFloat() ?: (72f * density)
        var progress = ((offset - threshold) / range).coerceIn(0f, 1f)
        if (reducedMotion) progress = if (progress > .02f) 1f else 0f
        view.alpha = 1f - progress
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blurRadius = if (!reducedMotion && progress > .12f) 4f * density * progress else 0f
            if (abs(blurRadius - lastBlurRadius) >= .5f) {
                lastBlurRadius = blurRadius
                view.setRenderEffect(
                    if (blurRadius > 0f) {
                        RenderEffect.createBlurEffect(blurRadius, blurRadius, Shader.TileMode.CLAMP)
                    } else {
                        null
                    },
                )
            }
        }
    }

    private fun reset() {
        currentTarget?.alpha = 1f
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) currentTarget?.setRenderEffect(null)
        currentTarget = null
        lastBlurRadius = -1f
    }
}
