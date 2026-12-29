package com.ssilencce.ui.screen.player.aurora

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.ssilencce.core.model.PaletteColor
import com.ssilencce.core.palette.PlayerBackgroundColor

/**
 * Soft, cover-tinted now-playing backdrop: the dominant cover color at the top fading into
 * near-black at the bottom, so every white/monochrome control stays readable. The palette is
 * cross-faded when the song changes instead of jumping.
 */
@Composable
internal fun auroraBackdrop(coverColor: PaletteColor?): Brush {
    val target = remember(coverColor) { backdropBase(coverColor?.backgroundColor) }
    val base by animateColorAsState(
        targetValue = target,
        animationSpec = tween(650),
        label = "auroraBackdrop",
    )
    return remember(base) {
        Brush.verticalGradient(
            0f to base,
            0.55f to lerp(Color.Black, base, .6f),
            1f to Color(0xFF060606),
        )
    }
}

private fun backdropBase(argb: Int?): Color {
    if (argb == null) return Color(0xFF1A1A1A)
    val color = Color(argb)
    val factor = (MAX_TOP_LUMINANCE / color.luminance().coerceAtLeast(.0001f)).coerceAtMost(1f)
    return lerp(Color.Black, color, factor)
}

/** Relative luminance ceiling for the brightest part of the gradient (white text stays legible). */
private const val MAX_TOP_LUMINANCE = PlayerBackgroundColor.MAX_BACKGROUND_LUMINANCE
