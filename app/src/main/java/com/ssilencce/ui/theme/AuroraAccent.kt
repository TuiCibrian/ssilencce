package com.ssilencce.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.kyant.m3color.hct.Hct
import com.kyant.m3color.scheme.SchemeContent

/**
 * Accent roles used by interactive controls while Aurora Glass is active.
 *
 * Aurora keeps every background, card and glass surface monochrome. Only the Material accent
 * roles that paint progress, selection and checked states are derived from the user accent.
 * Colors are resolved with the dark Material scheme (tone 80 primary) so they remain visible
 * over the near-black Aurora background, and every on-color is checked against WCAG AA.
 */
data class AuroraAccentPalette(
    val primary: Color,
    val onPrimary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
) {
    val primaryArgb: Int get() = primary.toArgb()
    val onPrimaryArgb: Int get() = onPrimary.toArgb()
    val secondaryContainerArgb: Int get() = secondaryContainer.toArgb()
    val onSecondaryContainerArgb: Int get() = onSecondaryContainer.toArgb()
}

object AuroraAccent {
    private const val MIN_TEXT_CONTRAST = 4.5
    private const val MIN_ACCENT_CONTRAST = 3.0
    private const val AURORA_BACKGROUND = 0xFF010101.toInt()

    private var cachedAccent = 0
    private var cachedPalette: AuroraAccentPalette? = null

    /** Resolves an ARGB accent, or returns null when [argb] is 0 (theme default). */
    fun palette(argb: Int): AuroraAccentPalette? {
        if (argb == 0) return null
        cachedPalette?.let { if (cachedAccent == argb) return it }
        return resolve(argb).also {
            cachedAccent = argb
            cachedPalette = it
        }
    }

    private fun resolve(argb: Int): AuroraAccentPalette {
        val scheme = SchemeContent(Hct.fromInt(argb), true, 0.0)
        val primary = accessiblePrimary(scheme.primary, scheme.onPrimary)
        val container = accessibleContainer(scheme.secondaryContainer, scheme.onSecondaryContainer)
        return AuroraAccentPalette(
            primary = Color(primary.first),
            onPrimary = Color(primary.second),
            secondaryContainer = Color(container.first),
            onSecondaryContainer = Color(container.second),
        )
    }

    /**
     * Enforces the AA on-color plus 3:1 visibility over the Aurora background. Material already
     * provides a passing pair for essentially every hue; the loop only guards degenerate accents
     * such as a pure mid-tone custom color.
     */
    private fun accessiblePrimary(
        fill: Int,
        on: Int,
    ): Pair<Int, Int> {
        if (isAccessible(fill, on)) return fill to on
        val hct = Hct.fromInt(fill)
        var tone = hct.tone.coerceAtLeast(50.0)
        while (tone <= 100.0) {
            val candidate = Hct.from(hct.hue, hct.chroma, tone).toInt()
            val candidateOn = bestOnColor(candidate)
            if (isAccessible(candidate, candidateOn)) return candidate to candidateOn
            tone += 2.0
        }
        return Color.White.toArgb() to Color.Black.toArgb()
    }

    /** Selected chips keep a dark tonal container; only the on-color needs AA. */
    private fun accessibleContainer(
        fill: Int,
        on: Int,
    ): Pair<Int, Int> {
        if (ColorUtils.calculateContrast(on, fill) >= MIN_TEXT_CONTRAST) return fill to on
        return fill to bestOnColor(fill)
    }

    private fun isAccessible(
        fill: Int,
        on: Int,
    ): Boolean =
        ColorUtils.calculateContrast(on, fill) >= MIN_TEXT_CONTRAST &&
            ColorUtils.calculateContrast(fill, AURORA_BACKGROUND) >= MIN_ACCENT_CONTRAST

    private fun bestOnColor(fill: Int): Int {
        val black = Color.Black.toArgb()
        val white = Color.White.toArgb()
        return if (ColorUtils.calculateContrast(black, fill) >= ColorUtils.calculateContrast(white, fill)) black else white
    }
}

/**
 * Builds the Aurora ColorScheme with only the interactive accent roles replaced. Backgrounds,
 * glass surfaces, outlines, text and error colors stay exactly as [AuroraDesign.colors].
 */
fun auroraAccentColorScheme(palette: AuroraAccentPalette): ColorScheme =
    AuroraDesign.colors.copy(
        primary = palette.primary,
        onPrimary = palette.onPrimary,
        secondaryContainer = palette.secondaryContainer,
        onSecondaryContainer = palette.onSecondaryContainer,
    )
