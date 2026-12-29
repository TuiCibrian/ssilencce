package com.ssilencce.core.palette

import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import com.ssilencce.core.model.PaletteColor
import com.ssilencce.util.color.NotificationColorUtil

/**
 * Builds the effective Now Playing backdrop color from a cover swatch or a user-picked color.
 *
 * The player draws text, icons and the slider directly over the backdrop, so the background is
 * darkened until white content meets WCAG AA. Hue and saturation are preserved, which keeps the
 * color recognisable instead of turning light covers grey.
 */
object PlayerBackgroundColor {
    /** Maximum relative luminance of the backdrop. White text keeps ~8:1 contrast. */
    const val MAX_BACKGROUND_LUMINANCE = 0.08f

    private const val MIN_BACKGROUND_LIGHTNESS = 0.06f
    private const val MAX_CLAMP_STEPS = 32
    private const val CLAMP_FACTOR = 0.84f
    private const val SECONDARY_BLEND = 0.22f
    private const val MIN_TEXT_CONTRAST = 4.5f

    @ColorInt
    fun clampToReadableBackground(
        @ColorInt color: Int,
    ): Int {
        if (Color.alpha(color) == 0) return Color.BLACK
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        hsl[2] = hsl[2].coerceAtLeast(MIN_BACKGROUND_LIGHTNESS)
        var steps = 0
        while (ColorUtils.calculateLuminance(ColorUtils.HSLToColor(hsl)) > MAX_BACKGROUND_LUMINANCE &&
            steps < MAX_CLAMP_STEPS
        ) {
            hsl[2] *= CLAMP_FACTOR
            steps++
        }
        if (hsl[2] < MIN_BACKGROUND_LIGHTNESS) {
            hsl[2] = MIN_BACKGROUND_LIGHTNESS
        }
        return ColorUtils.HSLToColor(hsl) or OPAQUE_ALPHA
    }

    /**
     * Returns a complete [PaletteColor] for [color] with a foreground that meets WCAG AA against
     * the adjusted background.
     */
    fun effectivePalette(
        @ColorInt color: Int,
    ): PaletteColor {
        val background = clampToReadableBackground(color)
        val primary = if (ColorUtils.calculateLuminance(background) > 0.5) Color.BLACK else Color.WHITE
        val secondary = ColorUtils.blendARGB(primary, background, SECONDARY_BLEND)
        return PaletteColor(
            backgroundColor = background,
            primaryColor = background,
            primaryTextColor = ensureTextContrast(primary, background),
            secondaryTextColor = ensureTextContrast(secondary, background),
        )
    }

    /** Replaces the background of [palette] while keeping its accent color. */
    fun withBackground(
        palette: PaletteColor,
        @ColorInt color: Int,
    ): PaletteColor {
        val effective = effectivePalette(color)
        return PaletteColor(
            backgroundColor = effective.backgroundColor,
            primaryColor = palette.primaryColor,
            primaryTextColor = effective.primaryTextColor,
            secondaryTextColor = effective.secondaryTextColor,
        )
    }

    @ColorInt
    private fun ensureTextContrast(
        @ColorInt foreground: Int,
        @ColorInt background: Int,
    ): Int {
        if (NotificationColorUtil.calculateContrast(foreground, background) >= MIN_TEXT_CONTRAST) {
            return foreground
        }
        return if (ColorUtils.calculateLuminance(background) > 0.5) Color.BLACK else Color.WHITE
    }

    private const val OPAQUE_ALPHA = 0xFF shl 24
}
