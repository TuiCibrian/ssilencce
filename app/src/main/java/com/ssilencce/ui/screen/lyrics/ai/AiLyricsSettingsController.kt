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

package com.ssilencce.ui.screen.lyrics.ai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ssilencce.R
import com.ssilencce.data.local.lyrics.ai.AiCredentialKind
import com.ssilencce.data.local.lyrics.ai.AiCredentialStore
import com.ssilencce.data.local.lyrics.ai.AiLyricsDefaults
import com.ssilencce.data.local.lyrics.ai.AiLyricsSettings
import com.ssilencce.data.local.lyrics.ai.AiLyricsSettingsStore
import com.ssilencce.data.local.lyrics.ai.AiTranscriptionPreset
import com.ssilencce.data.local.lyrics.ai.AiUrlPolicy
import com.ssilencce.data.local.lyrics.ai.AiUrlValidation
import com.ssilencce.data.remote.ai.AiConnectionTester
import com.ssilencce.data.remote.ai.AiResult
import com.ssilencce.ui.component.feedback.AuroraFeedback
import com.ssilencce.util.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AiConnectionTestState {
    data object Idle : AiConnectionTestState

    data object Testing : AiConnectionTestState

    data class Done(
        val success: Boolean,
        val message: AiUiText,
    ) : AiConnectionTestState
}

/** Pending consent for [candidate], naming every active host that will receive data. */
data class AiConsentPrompt(
    val candidate: AiLyricsSettings,
    val transcriptionHost: String,
    val correctionHost: String?,
    val targets: List<String>,
)

/**
 * State holder of the AI lyrics settings screen.
 *
 * While AI lyrics are disabled, edits are stored immediately. While enabled, the stored settings
 * are only updated when every active base URL is valid and every active host has been consented
 * to; otherwise the edit stays in [settings] as a draft until the consent dialog is accepted or
 * the draft is reverted. API key inputs live only in memory and are never prefilled.
 */
class AiLyricsSettingsController(
    private val settingsStore: AiLyricsSettingsStore,
    private val credentialStore: AiCredentialStore,
    private val connectionTester: AiConnectionTester,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var saved: AiLyricsSettings = settingsStore.load()

    var settings by mutableStateOf(saved)
        private set

    var consentPrompt by mutableStateOf<AiConsentPrompt?>(null)
        private set

    var transcriptionKeySaved by mutableStateOf(false)
        private set

    var transcriptionKeyOtherHost by mutableStateOf(false)
        private set

    var correctionKeySaved by mutableStateOf(false)
        private set

    var correctionKeyOtherHost by mutableStateOf(false)
        private set

    var transcriptionKeyInput by mutableStateOf("")
        private set

    var correctionKeyInput by mutableStateOf("")
        private set

    var editingTranscriptionKey by mutableStateOf(false)
        private set

    var editingCorrectionKey by mutableStateOf(false)
        private set

    var keyOperationInProgress by mutableStateOf(false)
        private set

    var transcriptionTest by mutableStateOf<AiConnectionTestState>(AiConnectionTestState.Idle)
        private set

    var correctionTest by mutableStateOf<AiConnectionTestState>(AiConnectionTestState.Idle)
        private set

    private var transcriptionTestGeneration = 0L
    private var correctionTestGeneration = 0L
    private var keyStatusGeneration = 0L
    private var keyStatusJob: Job? = null

    val showTranscriptionKeyInput: Boolean
        get() = !transcriptionKeySaved || editingTranscriptionKey

    val showCorrectionKeyInput: Boolean
        get() =
            settings.correctionEnabled &&
                !settings.correctionUsesTranscriptionKey &&
                (!correctionKeySaved || editingCorrectionKey)

    init {
        refreshKeyStatus()
    }

    fun close() {
        scope.cancel()
    }

    fun onTranscriptionBaseUrlChange(value: String) {
        val candidate = settings.copy(transcriptionBaseUrl = value)
        if (candidate == settings) return
        settings = candidate
        refreshKeyStatus(debounce = true)
        resetTranscriptionTest()
        autoPersist()
    }

    fun onTranscriptionModelChange(value: String) {
        if (value == settings.transcriptionModel) return
        settings = settings.copy(transcriptionModel = value)
        resetTranscriptionTest()
        autoPersist()
    }

    fun onLanguageChange(value: String) {
        if (value == settings.language.orEmpty()) return
        settings = settings.copy(language = value)
        autoPersist()
    }

    fun onPresetSelected(preset: AiTranscriptionPreset) {
        if (settings.transcriptionPreset == preset) return
        resetTranscriptionTest()
        applyCandidate(settings.applyPreset(preset))
    }

    fun onCorrectionBaseUrlChange(value: String) {
        val candidate = settings.copy(correctionBaseUrl = value)
        if (candidate == settings) return
        settings = candidate
        refreshKeyStatus(debounce = true)
        resetCorrectionTest()
        autoPersist()
    }

    fun onCorrectionModelChange(value: String) {
        if (value == settings.correctionModel) return
        settings = settings.copy(correctionModel = value)
        resetCorrectionTest()
        autoPersist()
    }

    fun onCorrectionUseTranscriptionKeyChange(value: Boolean) {
        if (value == settings.correctionUsesTranscriptionKey) return
        if (value) {
            editingCorrectionKey = false
            correctionKeyInput = ""
        }
        settings = settings.copy(correctionUsesTranscriptionKey = value)
        refreshKeyStatus()
        resetCorrectionTest()
        autoPersist()
    }

    fun onCorrectionClaudePreset() {
        val candidate =
            settings.copy(
                correctionBaseUrl = AiLyricsDefaults.CLAUDE_BASE_URL,
                correctionModel = AiLyricsDefaults.CLAUDE_CORRECTION_MODEL,
                correctionUsesTranscriptionKey = false,
            )
        if (candidate == settings) return
        editingCorrectionKey = false
        correctionKeyInput = ""
        resetCorrectionTest()
        applyCandidate(candidate)
    }

    fun onCorrectionEnabledChange(enabled: Boolean) {
        if (enabled == settings.correctionEnabled) return
        if (enabled) {
            val validUrl = AiUrlPolicy.validate(settings.correctionBaseUrl) is AiUrlValidation.Valid
            if (!validUrl) {
                AuroraFeedback.show(R.string.ai_lyrics_correction_invalid_url)
                return
            }
            if (settings.correctionModel.isBlank()) {
                AuroraFeedback.show(R.string.ai_lyrics_model_required)
                return
            }
        }
        resetCorrectionTest()
        applyCandidate(settings.copy(correctionEnabled = enabled))
    }

    fun onFieldCommitted() {
        if (settings.normalized() == saved) return
        if (!settings.enabled) {
            persist(settings)
            return
        }
        val endpoints = activeEndpoints(settings)
        if (!endpoints.valid) return
        val missing = endpoints.targets.filterNot { it in Preferences.aiLyricsConsentedTargets }
        if (missing.isEmpty()) {
            persist(settings)
            return
        }
        consentPrompt =
            AiConsentPrompt(
                candidate = settings,
                transcriptionHost = endpoints.transcriptionHost ?: return,
                correctionHost = endpoints.correctionHost,
                targets = endpoints.targets,
            )
    }

    fun onEnabledChange(enabled: Boolean) {
        if (enabled == settings.enabled) return
        if (!enabled) {
            consentPrompt = null
            settings = settings.copy(enabled = false)
            persist(settings)
            refreshKeyStatus()
            return
        }
        val candidate = settings.normalized().copy(enabled = true)
        val endpoints = activeEndpoints(candidate)
        if (!endpoints.valid) {
            AuroraFeedback.show(R.string.ai_lyrics_enable_invalid_url)
            return
        }
        if (candidate.transcriptionModel.isBlank()) {
            AuroraFeedback.show(R.string.ai_lyrics_model_required)
            return
        }
        if (candidate.correctionEnabled && candidate.correctionModel.isBlank()) {
            AuroraFeedback.show(R.string.ai_lyrics_model_required)
            return
        }
        resetTranscriptionTest()
        applyCandidate(candidate)
    }

    fun confirmConsent() {
        val prompt = consentPrompt ?: return
        consentPrompt = null
        Preferences.aiLyricsConsentedTargets = Preferences.aiLyricsConsentedTargets + prompt.targets
        persist(prompt.candidate)
        refreshKeyStatus()
    }

    fun dismissConsent() {
        if (consentPrompt == null) return
        consentPrompt = null
        settings = saved
        transcriptionKeyInput = ""
        correctionKeyInput = ""
        editingTranscriptionKey = false
        editingCorrectionKey = false
        refreshKeyStatus()
        resetTranscriptionTest()
        resetCorrectionTest()
    }

    fun onTranscriptionKeyInputChange(value: String) {
        transcriptionKeyInput = value.take(MAX_KEY_INPUT_LENGTH)
    }

    fun onCorrectionKeyInputChange(value: String) {
        correctionKeyInput = value.take(MAX_KEY_INPUT_LENGTH)
    }

    fun startEditTranscriptionKey() {
        transcriptionKeyInput = ""
        editingTranscriptionKey = true
    }

    fun cancelEditTranscriptionKey() {
        transcriptionKeyInput = ""
        editingTranscriptionKey = false
    }

    fun startEditCorrectionKey() {
        correctionKeyInput = ""
        editingCorrectionKey = true
    }

    fun cancelEditCorrectionKey() {
        correctionKeyInput = ""
        editingCorrectionKey = false
    }

    fun saveTranscriptionKey() {
        if (keyOperationInProgress) return
        val rawKey = transcriptionKeyInput.trim()
        if (rawKey.isEmpty()) {
            AuroraFeedback.show(R.string.ai_lyrics_key_empty)
            return
        }
        val urlError = (settings.transcriptionUrl as? AiUrlValidation.Invalid)?.error
        if (urlError != null) {
            AuroraFeedback.show(urlError.messageRes())
            return
        }
        if (!ensureCommittedForKeyAction()) return
        val baseUrl = settings.normalized().transcriptionBaseUrl
        keyOperationInProgress = true
        scope.launch {
            val ok =
                withContext(Dispatchers.IO) {
                    credentialStore.save(AiCredentialKind.Transcription, baseUrl, rawKey)
                }
            keyOperationInProgress = false
            if (ok) {
                transcriptionKeyInput = ""
                editingTranscriptionKey = false
                refreshKeyStatus()
                resetTranscriptionTest()
                AuroraFeedback.show(R.string.ai_lyrics_key_saved_toast)
            } else {
                AuroraFeedback.show(R.string.ai_lyrics_key_save_failed)
            }
        }
    }

    fun saveCorrectionKey() {
        if (keyOperationInProgress) return
        if (!settings.correctionEnabled || settings.correctionUsesTranscriptionKey) return
        val rawKey = correctionKeyInput.trim()
        if (rawKey.isEmpty()) {
            AuroraFeedback.show(R.string.ai_lyrics_key_empty)
            return
        }
        val urlError = (settings.correctionUrl as? AiUrlValidation.Invalid)?.error
        if (urlError != null) {
            AuroraFeedback.show(urlError.messageRes())
            return
        }
        if (!ensureCommittedForKeyAction()) return
        val baseUrl = settings.normalized().correctionBaseUrl
        keyOperationInProgress = true
        scope.launch {
            val ok =
                withContext(Dispatchers.IO) {
                    credentialStore.save(AiCredentialKind.Correction, baseUrl, rawKey)
                }
            keyOperationInProgress = false
            if (ok) {
                correctionKeyInput = ""
                editingCorrectionKey = false
                refreshKeyStatus()
                resetCorrectionTest()
                AuroraFeedback.show(R.string.ai_lyrics_key_saved_toast)
            } else {
                AuroraFeedback.show(R.string.ai_lyrics_key_save_failed)
            }
        }
    }

    fun removeTranscriptionKey() {
        if (keyOperationInProgress) return
        keyOperationInProgress = true
        scope.launch {
            val ok =
                withContext(Dispatchers.IO) {
                    credentialStore.clear(AiCredentialKind.Transcription)
                }
            keyOperationInProgress = false
            if (ok) {
                transcriptionKeyInput = ""
                editingTranscriptionKey = false
                refreshKeyStatus()
                resetTranscriptionTest()
                AuroraFeedback.show(R.string.ai_lyrics_key_removed)
            } else {
                AuroraFeedback.show(R.string.ai_lyrics_key_remove_failed)
            }
        }
    }

    fun removeCorrectionKey() {
        if (keyOperationInProgress) return
        keyOperationInProgress = true
        scope.launch {
            val ok =
                withContext(Dispatchers.IO) {
                    credentialStore.clear(AiCredentialKind.Correction)
                }
            keyOperationInProgress = false
            if (ok) {
                correctionKeyInput = ""
                editingCorrectionKey = false
                refreshKeyStatus()
                resetCorrectionTest()
                AuroraFeedback.show(R.string.ai_lyrics_key_removed)
            } else {
                AuroraFeedback.show(R.string.ai_lyrics_key_remove_failed)
            }
        }
    }

    fun testTranscription() {
        if (transcriptionTest == AiConnectionTestState.Testing) return
        val snapshot = settings.normalized()
        val generation = ++transcriptionTestGeneration
        transcriptionTest = AiConnectionTestState.Testing
        scope.launch {
            val result = connectionTester.testTranscription(snapshot)
            if (generation == transcriptionTestGeneration) {
                transcriptionTest = result.toTestState()
            }
        }
    }

    fun testCorrection() {
        if (correctionTest == AiConnectionTestState.Testing) return
        val snapshot = settings.normalized()
        val generation = ++correctionTestGeneration
        correctionTest = AiConnectionTestState.Testing
        scope.launch {
            val result = connectionTester.testCorrection(snapshot)
            if (generation == correctionTestGeneration) {
                correctionTest = result.toTestState()
            }
        }
    }

    private fun autoPersist() {
        val current = settings
        if (!current.enabled) {
            persist(current)
            return
        }
        val endpoints = activeEndpoints(current)
        if (!endpoints.valid) return
        val consented = Preferences.aiLyricsConsentedTargets
        if (endpoints.targets.any { it !in consented }) return
        persist(current)
    }

    private fun applyCandidate(candidate: AiLyricsSettings) {
        if (candidate == settings) return
        settings = candidate
        refreshKeyStatus()
        if (!candidate.enabled) {
            persist(candidate)
            return
        }
        val endpoints = activeEndpoints(candidate)
        if (!endpoints.valid) return
        val missing = endpoints.targets.filterNot { it in Preferences.aiLyricsConsentedTargets }
        if (missing.isEmpty()) {
            persist(candidate)
            return
        }
        consentPrompt =
            AiConsentPrompt(
                candidate = candidate,
                transcriptionHost = endpoints.transcriptionHost ?: return,
                correctionHost = endpoints.correctionHost,
                targets = endpoints.targets,
            )
    }

    private fun ensureCommittedForKeyAction(): Boolean {
        if (settings.normalized() == saved) return true
        if (!settings.enabled) {
            persist(settings)
            return true
        }
        val endpoints = activeEndpoints(settings)
        if (!endpoints.valid) return false
        val missing = endpoints.targets.filterNot { it in Preferences.aiLyricsConsentedTargets }
        if (missing.isNotEmpty()) {
            consentPrompt =
                AiConsentPrompt(
                    candidate = settings,
                    transcriptionHost = endpoints.transcriptionHost ?: return false,
                    correctionHost = endpoints.correctionHost,
                    targets = endpoints.targets,
                )
            return false
        }
        persist(settings)
        return true
    }

    private fun persist(settings: AiLyricsSettings) {
        settingsStore.save(settings)
        saved = settingsStore.load()
    }

    private fun refreshKeyStatus(debounce: Boolean = false) {
        val current = settings
        val generation = ++keyStatusGeneration
        keyStatusJob?.cancel()
        keyStatusJob =
            scope.launch {
                if (debounce) delay(KEY_STATUS_DEBOUNCE_MS)
                val status =
                    withContext(Dispatchers.IO) {
                        loadKeyStatus(current)
                    }
                if (generation != keyStatusGeneration) return@launch
                transcriptionKeySaved = status.transcriptionSaved
                transcriptionKeyOtherHost = status.transcriptionOtherHost
                correctionKeySaved = status.correctionSaved
                correctionKeyOtherHost = status.correctionOtherHost
            }
    }

    /** Runs on [Dispatchers.IO]: credential lookups decrypt through Android Keystore. */
    private fun loadKeyStatus(current: AiLyricsSettings): KeyStatusSnapshot {
        val transcriptionSaved =
            credentialStore.hasKey(AiCredentialKind.Transcription, current.transcriptionBaseUrl)
        val transcriptionOther =
            !transcriptionSaved && credentialStore.hasKey(AiCredentialKind.Transcription)
        val correctionKind =
            if (current.correctionUsesTranscriptionKey) {
                AiCredentialKind.Transcription
            } else {
                AiCredentialKind.Correction
            }
        val correctionSaved =
            credentialStore.hasKey(correctionKind, current.correctionBaseUrl)
        val correctionOther =
            !correctionSaved && credentialStore.hasKey(correctionKind)
        return KeyStatusSnapshot(
            transcriptionSaved = transcriptionSaved,
            transcriptionOtherHost = transcriptionOther,
            correctionSaved = correctionSaved,
            correctionOtherHost = correctionOther,
        )
    }

    private fun resetTranscriptionTest() {
        transcriptionTestGeneration++
        transcriptionTest = AiConnectionTestState.Idle
    }

    private fun resetCorrectionTest() {
        correctionTestGeneration++
        correctionTest = AiConnectionTestState.Idle
    }

    private fun activeEndpoints(settings: AiLyricsSettings): ActiveEndpoints {
        val transcription =
            AiUrlPolicy.validate(settings.transcriptionBaseUrl) as? AiUrlValidation.Valid
        val correction =
            if (settings.correctionEnabled) {
                AiUrlPolicy.validate(settings.correctionBaseUrl) as? AiUrlValidation.Valid
            } else {
                null
            }
        val targets =
            buildList {
                transcription?.host?.let { add("transcription:$it") }
                if (settings.correctionEnabled) {
                    correction?.host?.let { add("correction:$it") }
                }
            }
        val valid = transcription != null && (!settings.correctionEnabled || correction != null)
        return ActiveEndpoints(
            targets = targets,
            transcriptionHost = transcription?.host,
            correctionHost = correction?.host,
            valid = valid,
        )
    }

    private fun AiResult<Unit>.toTestState(): AiConnectionTestState =
        when (this) {
            is AiResult.Success -> {
                AiConnectionTestState.Done(
                    success = true,
                    message = AiUiText(R.string.ai_lyrics_test_ok),
                )
            }

            is AiResult.Failure -> {
                AiConnectionTestState.Done(
                    success = false,
                    message = error.toUiText(),
                )
            }
        }

    private data class ActiveEndpoints(
        val targets: List<String>,
        val transcriptionHost: String?,
        val correctionHost: String?,
        val valid: Boolean,
    )

    private data class KeyStatusSnapshot(
        val transcriptionSaved: Boolean,
        val transcriptionOtherHost: Boolean,
        val correctionSaved: Boolean,
        val correctionOtherHost: Boolean,
    )

    private companion object {
        const val MAX_KEY_INPUT_LENGTH = 4096
        const val KEY_STATUS_DEBOUNCE_MS = 300L
    }
}
