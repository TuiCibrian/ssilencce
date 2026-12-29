package com.ssilencce.core.model.theme

import kotlinx.serialization.Serializable
import java.util.Locale

/**
 * Serializable UI theme preset shared by the Customize UI screen and the backup feature.
 *
 * Colors use `#RRGGBB` strings so exported files stay readable. [Rounded] cover shape keeps the
 * per-screen cover radius preference, exactly like the app before this preset existed.
 */
@Serializable
data class UiThemePreset(
    val version: Int,
    val format: String = FORMAT,
    val auroraColors: List<String> = DEFAULT_AURORA_COLORS,
    val auroraIntensity: Float = DEFAULT_AURORA_INTENSITY,
    val auroraMotion: Boolean = true,
    val accentColor: String? = null,
    val amoledBackground: Boolean = false,
    val cornerRadiusDp: Int = DEFAULT_CORNER_RADIUS_DP,
    val coverShape: String = CoverShape.DEFAULT_KEY,
    val textScale: Float = DEFAULT_TEXT_SCALE,
) {
    fun auroraColorInts(): List<Int> = auroraColors.mapNotNull(UiThemePreset::parseHexColor)

    fun resolvedAccentColor(): Int = accentColor?.let(UiThemePreset::parseHexColor) ?: 0

    fun resolvedCoverShape(): CoverShape = CoverShape.fromPreferenceValue(coverShape)

    /** Returns null when the whole preset is safe to apply, or the first failed rule. */
    fun validate(): UiThemePresetError? {
        if (format != FORMAT) return UiThemePresetError.InvalidFormat
        if (version != CURRENT_VERSION) return UiThemePresetError.UnsupportedVersion
        if (auroraColors.size !in 2..3) return UiThemePresetError.InvalidColors
        if (auroraColors.any { parseHexColor(it) == null }) return UiThemePresetError.InvalidColors
        if (!auroraIntensity.isFinite() || auroraIntensity !in 0f..1f) return UiThemePresetError.InvalidIntensity
        if (accentColor != null && (accentColor.isBlank() || parseHexColor(accentColor) == null)) {
            return UiThemePresetError.InvalidColors
        }
        if (cornerRadiusDp !in 0..MAX_CORNER_RADIUS_DP) return UiThemePresetError.InvalidCornerRadius
        if (CoverShape.entries.none { it.preferenceValue == coverShape }) return UiThemePresetError.InvalidCoverShape
        if (!textScale.isFinite() || textScale !in MIN_TEXT_SCALE..MAX_TEXT_SCALE) {
            return UiThemePresetError.InvalidTextScale
        }
        return null
    }

    companion object {
        const val FORMAT = "ssilencce-theme"
        const val CURRENT_VERSION = 1
        const val FILE_SUFFIX = ".ssilencce-theme.json"
        const val DEFAULT_AURORA_INTENSITY = 1f
        const val DEFAULT_CORNER_RADIUS_DP = 12
        const val MIN_CORNER_RADIUS_DP = 0
        const val MAX_CORNER_RADIUS_DP = 32
        const val DEFAULT_TEXT_SCALE = 1f
        const val MIN_TEXT_SCALE = .9f
        const val MAX_TEXT_SCALE = 1.2f
        const val DEFAULT_COLOR = "#FFFFFF"

        val DEFAULT_AURORA_COLORS = listOf(DEFAULT_COLOR, DEFAULT_COLOR)

        fun default(): UiThemePreset = UiThemePreset(version = CURRENT_VERSION)

        fun parseHexColor(value: String): Int? {
            if (!HEX_COLOR.matches(value)) return null
            return (0xFF000000.toInt() or value.substring(1).toInt(16))
        }

        fun toHexColor(color: Int): String = String.format(Locale.ROOT, "#%06X", 0xFFFFFF and color)
    }
}

enum class UiThemePresetError {
    InvalidFormat,
    UnsupportedVersion,
    InvalidColors,
    InvalidIntensity,
    InvalidCornerRadius,
    InvalidCoverShape,
    InvalidTextScale,
}

private val HEX_COLOR = Regex("^#[0-9A-Fa-f]{6}$")
