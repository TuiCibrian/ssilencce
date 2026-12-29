package com.ssilencce.core.model.theme

import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Result of reading a preset file or backup entry. Kept separate from
 * [UiThemePreset.validate] so callers can distinguish an unsupported preset from
 * an unreadable source without mutating any preference.
 */
sealed interface UiThemePresetReadResult {
    data class Valid(
        val preset: UiThemePreset,
    ) : UiThemePresetReadResult

    data class Invalid(
        val error: UiThemePresetError,
    ) : UiThemePresetReadResult

    data object Unreadable : UiThemePresetReadResult
}

/**
 * One serialization configuration for Customize UI export/import and the backup
 * archive, so a restored preset follows exactly the same validation rules.
 */
object UiThemePresetCodec {
    private val json =
        Json {
            prettyPrint = true
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

    fun encode(preset: UiThemePreset): String = json.encodeToString(preset)

    fun read(text: String?): UiThemePresetReadResult {
        if (text == null) return UiThemePresetReadResult.Unreadable
        if (text.isBlank()) return UiThemePresetReadResult.Invalid(UiThemePresetError.InvalidColors)
        return try {
            val preset = json.decodeFromString<UiThemePreset>(text)
            val error = preset.validate()
            if (error == null) {
                UiThemePresetReadResult.Valid(preset)
            } else {
                UiThemePresetReadResult.Invalid(error)
            }
        } catch (_: SerializationException) {
            UiThemePresetReadResult.Invalid(UiThemePresetError.InvalidColors)
        } catch (_: IllegalArgumentException) {
            UiThemePresetReadResult.Invalid(UiThemePresetError.InvalidColors)
        }
    }
}
