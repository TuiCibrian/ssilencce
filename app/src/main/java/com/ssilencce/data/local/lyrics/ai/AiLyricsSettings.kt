/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.data.local.lyrics.ai

import android.content.SharedPreferences
import androidx.core.content.edit
import com.ssilencce.util.AI_LYRICS_CORRECTION_BASE_URL
import com.ssilencce.util.AI_LYRICS_CORRECTION_ENABLED
import com.ssilencce.util.AI_LYRICS_CORRECTION_MODEL
import com.ssilencce.util.AI_LYRICS_CORRECTION_USE_TRANSCRIPTION_KEY
import com.ssilencce.util.AI_LYRICS_ENABLED
import com.ssilencce.util.AI_LYRICS_LANGUAGE
import com.ssilencce.util.AI_LYRICS_TRANSCRIPTION_BASE_URL
import com.ssilencce.util.AI_LYRICS_TRANSCRIPTION_MODEL
import com.ssilencce.util.AI_LYRICS_TRANSCRIPTION_PRESET
import java.util.Locale

enum class AiTranscriptionPreset(
    val storageValue: String,
) {
    Groq("groq"),
    OpenAi("openai"),
    Custom("custom"),
    ;

    companion object {
        fun fromStorage(value: String?): AiTranscriptionPreset {
            val normalized = value?.trim()?.lowercase(Locale.ROOT)
            return entries.firstOrNull { it.storageValue == normalized } ?: Groq
        }
    }
}

data class AiProviderDefaults(
    val transcriptionBaseUrl: String,
    val transcriptionModel: String,
    val correctionBaseUrl: String,
    val correctionModel: String,
)

/**
 * Default endpoints for the built-in presets. Models stay editable because provider catalogs
 * change (for example OpenAI retires `whisper-1` on 2027-02-26 while `gpt-transcribe` returns
 * text without timestamps).
 */
object AiLyricsDefaults {
    const val GROQ_BASE_URL = "https://api.groq.com/openai/v1"
    const val GROQ_TRANSCRIPTION_MODEL = "whisper-large-v3"
    const val GROQ_CORRECTION_MODEL = "llama-3.3-70b-versatile"
    const val OPENAI_BASE_URL = "https://api.openai.com/v1"
    const val OPENAI_TRANSCRIPTION_MODEL = "gpt-transcribe"
    const val OPENAI_CORRECTION_MODEL = "gpt-4o-mini"
    const val CLAUDE_BASE_URL = "https://api.anthropic.com/v1"
    const val CLAUDE_CORRECTION_MODEL = "claude-haiku-5-5"

    val groq: AiProviderDefaults =
        AiProviderDefaults(
            transcriptionBaseUrl = GROQ_BASE_URL,
            transcriptionModel = GROQ_TRANSCRIPTION_MODEL,
            correctionBaseUrl = GROQ_BASE_URL,
            correctionModel = GROQ_CORRECTION_MODEL,
        )

    val openAi: AiProviderDefaults =
        AiProviderDefaults(
            transcriptionBaseUrl = OPENAI_BASE_URL,
            transcriptionModel = OPENAI_TRANSCRIPTION_MODEL,
            correctionBaseUrl = OPENAI_BASE_URL,
            correctionModel = OPENAI_CORRECTION_MODEL,
        )

    val custom: AiProviderDefaults =
        AiProviderDefaults(
            transcriptionBaseUrl = "",
            transcriptionModel = "",
            correctionBaseUrl = "",
            correctionModel = "",
        )

    fun forPreset(preset: AiTranscriptionPreset): AiProviderDefaults =
        when (preset) {
            AiTranscriptionPreset.Groq -> groq
            AiTranscriptionPreset.OpenAi -> openAi
            AiTranscriptionPreset.Custom -> custom
        }
}

object AiLyricsLanguage {
    /** Null means Automatic; any other value is trimmed and lowercased. */
    fun normalize(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (trimmed.equals("auto", ignoreCase = true) || trimmed.equals("automatic", ignoreCase = true)) {
            return null
        }
        return trimmed.lowercase(Locale.ROOT)
    }
}

data class AiLyricsSettings(
    val enabled: Boolean = false,
    val transcriptionPreset: AiTranscriptionPreset = AiTranscriptionPreset.Groq,
    val transcriptionBaseUrl: String = AiLyricsDefaults.GROQ_BASE_URL,
    val transcriptionModel: String = AiLyricsDefaults.GROQ_TRANSCRIPTION_MODEL,
    val language: String? = null,
    val correctionEnabled: Boolean = false,
    val correctionBaseUrl: String = AiLyricsDefaults.GROQ_BASE_URL,
    val correctionModel: String = AiLyricsDefaults.GROQ_CORRECTION_MODEL,
    val correctionUsesTranscriptionKey: Boolean = true,
) {
    val languageCode: String?
        get() = AiLyricsLanguage.normalize(language)

    val transcriptionUrl: AiUrlValidation
        get() = AiUrlPolicy.validate(transcriptionBaseUrl)

    val correctionUrl: AiUrlValidation
        get() = AiUrlPolicy.validate(correctionBaseUrl)

    /** Trims fields and strips trailing slashes, keeping field values as typed by the user. */
    fun normalized(): AiLyricsSettings =
        copy(
            transcriptionBaseUrl = AiUrlPolicy.trimForStorage(transcriptionBaseUrl),
            transcriptionModel = transcriptionModel.trim(),
            language = AiLyricsLanguage.normalize(language),
            correctionBaseUrl = AiUrlPolicy.trimForStorage(correctionBaseUrl),
            correctionModel = correctionModel.trim(),
        )

    /**
     * Selecting Groq or OpenAI fills that provider's defaults. Switching to Custom keeps the
     * current base URL and model so the user can edit them.
     */
    fun applyPreset(preset: AiTranscriptionPreset): AiLyricsSettings {
        if (preset == AiTranscriptionPreset.Custom) return copy(transcriptionPreset = preset)
        val defaults = AiLyricsDefaults.forPreset(preset)
        return copy(
            transcriptionPreset = preset,
            transcriptionBaseUrl = defaults.transcriptionBaseUrl,
            transcriptionModel = defaults.transcriptionModel,
            correctionBaseUrl = defaults.correctionBaseUrl,
            correctionModel = defaults.correctionModel,
        )
    }

    fun isCorrectionKeyReady(credentialStore: AiCredentialStore): Boolean {
        if (!enabled || !correctionEnabled) return false
        val origin = (correctionUrl as? AiUrlValidation.Valid)?.origin ?: return false
        val kind = if (correctionUsesTranscriptionKey) AiCredentialKind.Transcription else AiCredentialKind.Correction
        return credentialStore.readKeyForOrigin(kind, origin) != null
    }

    fun isTranscriptionKeyReady(credentialStore: AiCredentialStore): Boolean {
        if (!enabled) return false
        val origin = (transcriptionUrl as? AiUrlValidation.Valid)?.origin ?: return false
        return credentialStore.readKeyForOrigin(AiCredentialKind.Transcription, origin) != null
    }
}

class AiLyricsSettingsStore(
    private val preferences: SharedPreferences,
) {
    fun load(): AiLyricsSettings {
        val preset = AiTranscriptionPreset.fromStorage(preferences.getString(AI_LYRICS_TRANSCRIPTION_PRESET, null))
        val defaults = AiLyricsDefaults.forPreset(preset)
        val language = AiLyricsLanguage.normalize(preferences.getString(AI_LYRICS_LANGUAGE, null))
        return AiLyricsSettings(
            enabled = preferences.getBoolean(AI_LYRICS_ENABLED, false),
            transcriptionPreset = preset,
            transcriptionBaseUrl =
                preferences.getString(AI_LYRICS_TRANSCRIPTION_BASE_URL, null)
                    ?: defaults.transcriptionBaseUrl,
            transcriptionModel =
                preferences.getString(AI_LYRICS_TRANSCRIPTION_MODEL, null)
                    ?: defaults.transcriptionModel,
            language = language,
            correctionEnabled = preferences.getBoolean(AI_LYRICS_CORRECTION_ENABLED, false),
            correctionBaseUrl =
                preferences.getString(AI_LYRICS_CORRECTION_BASE_URL, null)
                    ?: defaults.correctionBaseUrl,
            correctionModel =
                preferences.getString(AI_LYRICS_CORRECTION_MODEL, null)
                    ?: defaults.correctionModel,
            correctionUsesTranscriptionKey =
                preferences.getBoolean(AI_LYRICS_CORRECTION_USE_TRANSCRIPTION_KEY, true),
        )
    }

    fun save(settings: AiLyricsSettings): Boolean {
        val normalized = settings.normalized()
        val language = normalized.language
        preferences.edit {
            putBoolean(AI_LYRICS_ENABLED, normalized.enabled)
            putString(AI_LYRICS_TRANSCRIPTION_PRESET, normalized.transcriptionPreset.storageValue)
            putString(AI_LYRICS_TRANSCRIPTION_BASE_URL, normalized.transcriptionBaseUrl)
            putString(AI_LYRICS_TRANSCRIPTION_MODEL, normalized.transcriptionModel)
            if (language == null) {
                remove(AI_LYRICS_LANGUAGE)
            } else {
                putString(AI_LYRICS_LANGUAGE, language)
            }
            putBoolean(AI_LYRICS_CORRECTION_ENABLED, normalized.correctionEnabled)
            putString(AI_LYRICS_CORRECTION_BASE_URL, normalized.correctionBaseUrl)
            putString(AI_LYRICS_CORRECTION_MODEL, normalized.correctionModel)
            putBoolean(AI_LYRICS_CORRECTION_USE_TRANSCRIPTION_KEY, normalized.correctionUsesTranscriptionKey)
        }
        return true
    }

    fun update(transform: (AiLyricsSettings) -> AiLyricsSettings): AiLyricsSettings {
        val updated = transform(load()).normalized()
        save(updated)
        return updated
    }

    fun setTranscriptionPreset(preset: AiTranscriptionPreset): AiLyricsSettings = update { it.applyPreset(preset) }
}
