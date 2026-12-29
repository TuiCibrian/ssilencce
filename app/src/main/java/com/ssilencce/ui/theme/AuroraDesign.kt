package com.ssilencce.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AuroraDesign {
    /**
     * Shared diameter of every floating Aurora glass circle. It is the largest existing glass
     * circle (the detail-header action buttons) and fits the 58 dp Aurora app bar.
     * Keep in sync with `@dimen/aurora_floating_circle_size` for View/XML surfaces.
     */
    val floatingCircleSize = 56.dp

    /** Base Aurora surface, kept for the ColorScheme built at startup. */
    private val backgroundBase = Color(0xFF010101)

    /**
     * Customize UI tokens. They are snapshot state so every draw/composition that reads them
     * updates in place when the user changes a value; both default to the original look.
     */
    var amoledBackground by mutableStateOf(false)
        private set

    var cornerRadius by mutableStateOf(12.dp)
        private set

    val background: Color
        get() = if (amoledBackground) Color.Black else backgroundBase

    val foreground = Color(0xFFEBEBEB)
    val secondary = Color(0xFFC4C4C4)
    val muted = Color(0xFFA5A5A5)
    val border = Color.White.copy(alpha = .095f)
    val glass = Color(0x9E060608)
    val glassStrong = Color(0xE0050507)

    val colors =
        darkColorScheme(
            primary = Color.White,
            onPrimary = Color(0xFF020202),
            primaryContainer = Color(0xFF181818),
            onPrimaryContainer = foreground,
            secondary = secondary,
            onSecondary = backgroundBase,
            secondaryContainer = Color(0xFF0F0F0F),
            onSecondaryContainer = foreground,
            tertiary = secondary,
            onTertiary = backgroundBase,
            tertiaryContainer = Color(0xFF0F0F0F),
            onTertiaryContainer = foreground,
            background = backgroundBase,
            onBackground = foreground,
            surface = Color(0xFF020202),
            onSurface = foreground,
            surfaceVariant = Color(0xFF0F0F0F),
            onSurfaceVariant = muted,
            surfaceDim = Color(0xFF020202),
            surfaceBright = Color(0xFF181818),
            surfaceContainerLowest = Color(0xFF020202),
            surfaceContainerLow = Color(0xFF040404),
            surfaceContainer = Color(0xFF090909),
            surfaceContainerHigh = Color(0xFF0F0F0F),
            surfaceContainerHighest = Color(0xFF181818),
            outline = Color(0xFF7A7A7A),
            outlineVariant = border,
            inverseSurface = foreground,
            inverseOnSurface = backgroundBase,
            inversePrimary = backgroundBase,
            error = Color(0xFFFF6B6B),
            onError = backgroundBase,
            errorContainer = Color(0xFF3B1111),
            onErrorContainer = Color(0xFFFFDAD6),
        )

    fun applyUiCustomization(
        amoled: Boolean,
        corner: Dp,
    ) {
        amoledBackground = amoled
        cornerRadius = corner
    }
}
