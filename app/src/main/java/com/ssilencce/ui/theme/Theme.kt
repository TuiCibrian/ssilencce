package com.ssilencce.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.ssilencce.R
import com.ssilencce.core.model.player.PlayerColorScheme
import com.ssilencce.core.model.theme.UiThemePreset
import com.ssilencce.extensions.observeKeyAsState
import com.ssilencce.util.ACCENT_COLOR
import com.ssilencce.util.AURORA_AMOLED_BLACK
import com.ssilencce.util.Preferences
import com.ssilencce.util.UI_CORNER_RADIUS
import com.ssilencce.util.UI_TEXT_SCALE

private val lightScheme =
    lightColorScheme(
        primary = primaryLight,
        onPrimary = onPrimaryLight,
        primaryContainer = primaryContainerLight,
        onPrimaryContainer = onPrimaryContainerLight,
        secondary = secondaryLight,
        onSecondary = onSecondaryLight,
        secondaryContainer = secondaryContainerLight,
        onSecondaryContainer = onSecondaryContainerLight,
        tertiary = tertiaryLight,
        onTertiary = onTertiaryLight,
        tertiaryContainer = tertiaryContainerLight,
        onTertiaryContainer = onTertiaryContainerLight,
        error = errorLight,
        onError = onErrorLight,
        errorContainer = errorContainerLight,
        onErrorContainer = onErrorContainerLight,
        background = backgroundLight,
        onBackground = onBackgroundLight,
        surface = surfaceLight,
        onSurface = onSurfaceLight,
        surfaceVariant = surfaceVariantLight,
        onSurfaceVariant = onSurfaceVariantLight,
        outline = outlineLight,
        outlineVariant = outlineVariantLight,
        scrim = scrimLight,
        inverseSurface = inverseSurfaceLight,
        inverseOnSurface = inverseOnSurfaceLight,
        inversePrimary = inversePrimaryLight,
        surfaceDim = surfaceDimLight,
        surfaceBright = surfaceBrightLight,
        surfaceContainerLowest = surfaceContainerLowestLight,
        surfaceContainerLow = surfaceContainerLowLight,
        surfaceContainer = surfaceContainerLight,
        surfaceContainerHigh = surfaceContainerHighLight,
        surfaceContainerHighest = surfaceContainerHighestLight,
    )

private val darkScheme =
    darkColorScheme(
        primary = primaryDark,
        onPrimary = onPrimaryDark,
        primaryContainer = primaryContainerDark,
        onPrimaryContainer = onPrimaryContainerDark,
        secondary = secondaryDark,
        onSecondary = onSecondaryDark,
        secondaryContainer = secondaryContainerDark,
        onSecondaryContainer = onSecondaryContainerDark,
        tertiary = tertiaryDark,
        onTertiary = onTertiaryDark,
        tertiaryContainer = tertiaryContainerDark,
        onTertiaryContainer = onTertiaryContainerDark,
        error = errorDark,
        onError = onErrorDark,
        errorContainer = errorContainerDark,
        onErrorContainer = onErrorContainerDark,
        background = backgroundDark,
        onBackground = onBackgroundDark,
        surface = surfaceDark,
        onSurface = onSurfaceDark,
        surfaceVariant = surfaceVariantDark,
        onSurfaceVariant = onSurfaceVariantDark,
        outline = outlineDark,
        outlineVariant = outlineVariantDark,
        scrim = scrimDark,
        inverseSurface = inverseSurfaceDark,
        inverseOnSurface = inverseOnSurfaceDark,
        inversePrimary = inversePrimaryDark,
        surfaceDim = surfaceDimDark,
        surfaceBright = surfaceBrightDark,
        surfaceContainerLowest = surfaceContainerLowestDark,
        surfaceContainerLow = surfaceContainerLowDark,
        surfaceContainer = surfaceContainerDark,
        surfaceContainerHigh = surfaceContainerHighDark,
        surfaceContainerHighest = surfaceContainerHighestDark,
    )

@Composable
fun SsilencceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    blackTheme: Boolean = Preferences.blackTheme,
    dynamicColor: Boolean = Preferences.isMaterialYouTheme,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val preferences = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val accentColor by preferences.observeKeyAsState(ACCENT_COLOR, 0)
    val amoledBackground by preferences.observeKeyAsState(AURORA_AMOLED_BLACK, false)
    val cornerRadiusDp by preferences.observeKeyAsState(UI_CORNER_RADIUS, UiThemePreset.DEFAULT_CORNER_RADIUS_DP)
    val textScale by preferences.observeKeyAsState(UI_TEXT_SCALE, UiThemePreset.DEFAULT_TEXT_SCALE)
    val auroraAccent =
        if (Preferences.isAuroraAppearance && accentColor != 0) {
            remember(accentColor) { AuroraAccent.palette(accentColor) }
        } else {
            null
        }
    var colorScheme =
        when {
            Preferences.isAuroraAppearance -> {
                auroraAccent?.let { remember(it) { auroraAccentColorScheme(it) } } ?: AuroraDesign.colors
            }

            accentColor != 0 -> {
                remember(accentColor, darkTheme) {
                    dynamicColorScheme(Color(accentColor), darkTheme, PaletteStyle.Content)
                }
            }

            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> {
                darkScheme
            }

            else -> {
                lightScheme
            }
        }

    if (!Preferences.isAuroraAppearance && darkTheme && blackTheme) {
        colorScheme =
            colorScheme.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceContainer = colorResource(R.color.surfaceContainerBlack),
                surfaceContainerLow = colorResource(R.color.surfaceContainerLowBlack),
                surfaceContainerLowest = colorResource(R.color.surfaceContainerLowestBlack),
            )
    } else if (Preferences.isAuroraAppearance && amoledBackground) {
        colorScheme =
            colorScheme.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceDim = Color.Black,
                surfaceContainerLowest = Color.Black,
            )
    }

    SideEffect { AuroraDesign.applyUiCustomization(amoledBackground, cornerRadiusDp.dp) }

    val baseTypography = if (Preferences.isAuroraAppearance && !Preferences.isCustomFont) defaultTypography else customTypography
    val typography = remember(baseTypography, textScale) { scaledTypography(baseTypography, textScale) }
    val shapes = remember(cornerRadiusDp) { uiCustomizationShapes(cornerRadiusDp) }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = shapes,
    ) {
        if (Preferences.isAuroraAppearance) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface, content = content)
        } else {
            content()
        }
    }
}

@Composable
fun PlayerTheme(
    playerColorScheme: PlayerColorScheme,
    content: @Composable () -> Unit,
) {
    val base = MaterialTheme.colorScheme

    val scheme =
        remember(playerColorScheme, base) {
            if (playerColorScheme.mode == PlayerColorScheme.Mode.AppTheme) {
                base
            } else {
                base.copy(
                    surface = playerColorScheme.surface,
                    primary = playerColorScheme.primary,
                    onPrimary = playerColorScheme.onPrimary,
                    onSurface = playerColorScheme.onSurface,
                    onSurfaceVariant = playerColorScheme.onSurfaceVariant,
                )
            }
        }

    MaterialTheme(
        colorScheme = scheme,
        typography = MaterialTheme.typography,
        content = content,
    )
}
