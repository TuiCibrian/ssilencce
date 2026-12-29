package com.ssilencce.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified

/**
 * Applies the Customize UI text scale to every Material typography role. A scale of 1 returns the
 * original instance so untouched installations do not allocate or change metrics.
 */
fun scaledTypography(
    base: Typography,
    scale: Float,
): Typography {
    if (scale == 1f) return base
    return Typography(
        displayLarge = base.displayLarge.scaled(scale),
        displayMedium = base.displayMedium.scaled(scale),
        displaySmall = base.displaySmall.scaled(scale),
        headlineLarge = base.headlineLarge.scaled(scale),
        headlineMedium = base.headlineMedium.scaled(scale),
        headlineSmall = base.headlineSmall.scaled(scale),
        titleLarge = base.titleLarge.scaled(scale),
        titleMedium = base.titleMedium.scaled(scale),
        titleSmall = base.titleSmall.scaled(scale),
        bodyLarge = base.bodyLarge.scaled(scale),
        bodyMedium = base.bodyMedium.scaled(scale),
        bodySmall = base.bodySmall.scaled(scale),
        labelLarge = base.labelLarge.scaled(scale),
        labelMedium = base.labelMedium.scaled(scale),
        labelSmall = base.labelSmall.scaled(scale),
    )
}

private fun TextStyle.scaled(scale: Float): TextStyle =
    copy(
        fontSize = if (fontSize.isSpecified) fontSize * scale else fontSize,
        lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight,
    )

/**
 * Builds Material shapes from the single Customize UI corner radius while keeping the relative
 * steps of the default Material scale. The 12 dp default yields the original 4/8/12/16/28 dp.
 */
fun uiCustomizationShapes(cornerRadiusDp: Int): Shapes =
    Shapes(
        extraSmall = RoundedCornerShape((cornerRadiusDp - 8).coerceAtLeast(0).dp),
        small = RoundedCornerShape((cornerRadiusDp - 4).coerceAtLeast(0).dp),
        medium = RoundedCornerShape(cornerRadiusDp.dp),
        large = RoundedCornerShape((cornerRadiusDp + 4).dp),
        extraLarge = RoundedCornerShape((cornerRadiusDp + 16).dp),
    )
