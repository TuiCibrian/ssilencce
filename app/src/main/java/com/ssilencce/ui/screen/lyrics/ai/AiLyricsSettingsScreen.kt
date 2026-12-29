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

import androidx.annotation.DrawableRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.data.local.lyrics.ai.AiLyricsSettings
import com.ssilencce.data.local.lyrics.ai.AiTranscriptionPreset
import com.ssilencce.data.local.lyrics.ai.AiUrlPolicy
import com.ssilencce.data.local.lyrics.ai.AiUrlValidation
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.AuroraSwitchRow
import com.ssilencce.ui.component.compose.floatingChromeBottomPadding

private enum class AiKeyField {
    Transcription,
    Correction,
}

@Composable
fun AiLyricsSettingsScreen(
    controller: AiLyricsSettingsController,
    onKeyFieldFocusChange: (Boolean) -> Unit,
) {
    val settings = controller.settings
    val showTranscriptionKeyInput = controller.showTranscriptionKeyInput
    val showCorrectionKeyInput = controller.showCorrectionKeyInput
    var focusedKeyField by remember { mutableStateOf<AiKeyField?>(null) }
    val anyKeyFieldFocused =
        (focusedKeyField == AiKeyField.Transcription && showTranscriptionKeyInput) ||
            (focusedKeyField == AiKeyField.Correction && showCorrectionKeyInput)

    LaunchedEffect(anyKeyFieldFocused) { onKeyFieldFocusChange(anyKeyFieldFocused) }
    DisposableEffect(Unit) {
        onDispose { onKeyFieldFocusChange(false) }
    }
    LaunchedEffect(showTranscriptionKeyInput) {
        if (!showTranscriptionKeyInput && focusedKeyField == AiKeyField.Transcription) {
            focusedKeyField = null
        }
    }
    LaunchedEffect(showCorrectionKeyInput) {
        if (!showCorrectionKeyInput && focusedKeyField == AiKeyField.Correction) {
            focusedKeyField = null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding =
            PaddingValues(
                start = 16.dp,
                top = 8.dp,
                end = 16.dp,
                bottom = floatingChromeBottomPadding(),
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            EnableCard(controller = controller)
        }
        item {
            TranscriptionCard(settings = settings, controller = controller)
        }
        item {
            ApiKeyCard(
                title = stringResource(R.string.ai_lyrics_key_header),
                host = hostOf(settings.transcriptionBaseUrl),
                saved = controller.transcriptionKeySaved,
                otherHost = controller.transcriptionKeyOtherHost,
                editing = controller.editingTranscriptionKey,
                input = controller.transcriptionKeyInput,
                busy = controller.keyOperationInProgress,
                onInputChange = controller::onTranscriptionKeyInputChange,
                onSave = controller::saveTranscriptionKey,
                onStartReplace = controller::startEditTranscriptionKey,
                onCancelReplace = controller::cancelEditTranscriptionKey,
                onRemove = controller::removeTranscriptionKey,
                onFocusChange = { focused ->
                    if (focused) {
                        focusedKeyField = AiKeyField.Transcription
                    } else if (focusedKeyField == AiKeyField.Transcription) {
                        focusedKeyField = null
                    }
                },
                testState = controller.transcriptionTest,
                onTest = controller::testTranscription,
            )
        }
        item {
            CorrectionCard(
                settings = settings,
                controller = controller,
                onCorrectionKeyFocusChange = { focused ->
                    if (focused) {
                        focusedKeyField = AiKeyField.Correction
                    } else if (focusedKeyField == AiKeyField.Correction) {
                        focusedKeyField = null
                    }
                },
            )
        }
    }

    controller.consentPrompt?.let { prompt ->
        ConsentDialog(
            prompt = prompt,
            onConfirm = controller::confirmConsent,
            onDismiss = controller::dismissConsent,
        )
    }
}

@Composable
private fun EnableCard(controller: AiLyricsSettingsController) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth()) {
            AuroraSwitchRow(
                title = stringResource(R.string.ai_lyrics_enable_title),
                summary = stringResource(R.string.ai_lyrics_enable_summary),
                checked = controller.settings.enabled,
                onCheckedChange = controller::onEnabledChange,
            )
            Text(
                text = stringResource(R.string.ai_lyrics_privacy_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun TranscriptionCard(
    settings: AiLyricsSettings,
    controller: AiLyricsSettingsController,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            SectionHeader(
                iconRes = R.drawable.ic_lyrics_24dp,
                title = stringResource(R.string.ai_lyrics_transcription_header),
            )
            Text(
                text = stringResource(R.string.ai_lyrics_preset_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp),
            )
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AiTranscriptionPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = settings.transcriptionPreset == preset,
                        onClick = { controller.onPresetSelected(preset) },
                        label = { Text(stringResource(preset.labelRes())) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            if (settings.transcriptionPreset == AiTranscriptionPreset.OpenAi) {
                InfoNote(
                    text = stringResource(R.string.ai_lyrics_openai_note),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BaseUrlField(
                    value = settings.transcriptionBaseUrl,
                    onValueChange = controller::onTranscriptionBaseUrlChange,
                    onCommitted = controller::onFieldCommitted,
                    validation = settings.transcriptionUrl,
                    enforceEmptyError = settings.enabled,
                    label = stringResource(R.string.ai_lyrics_base_url_title),
                )
                ModelField(
                    value = settings.transcriptionModel,
                    onValueChange = controller::onTranscriptionModelChange,
                    label = stringResource(R.string.ai_lyrics_model_title),
                )
                LanguageField(
                    value = settings.language.orEmpty(),
                    onValueChange = controller::onLanguageChange,
                )
            }
        }
    }
}

@Composable
private fun ApiKeyCard(
    title: String,
    host: String?,
    saved: Boolean,
    otherHost: Boolean,
    editing: Boolean,
    input: String,
    busy: Boolean,
    onInputChange: (String) -> Unit,
    onSave: () -> Unit,
    onStartReplace: () -> Unit,
    onCancelReplace: () -> Unit,
    onRemove: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    testState: AiConnectionTestState,
    onTest: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            SectionHeader(iconRes = R.drawable.ic_lock_24dp, title = title)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (host != null) {
                    Text(
                        text = stringResource(R.string.ai_lyrics_key_sent_only_to, host),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                KeyManagement(
                    saved = saved,
                    editing = editing,
                    otherHost = otherHost,
                    host = host,
                    input = input,
                    busy = busy,
                    onInputChange = onInputChange,
                    onSave = onSave,
                    onStartReplace = onStartReplace,
                    onCancelReplace = onCancelReplace,
                    onRemove = onRemove,
                    onFocusChange = onFocusChange,
                )
                TestConnectionBlock(state = testState, onTest = onTest)
            }
        }
    }
}

@Composable
private fun CorrectionCard(
    settings: AiLyricsSettings,
    controller: AiLyricsSettingsController,
    onCorrectionKeyFocusChange: (Boolean) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            SectionHeader(
                iconRes = R.drawable.ic_edit_note_24dp,
                title = stringResource(R.string.ai_lyrics_correction_title),
            )
            AuroraSwitchRow(
                title = stringResource(R.string.ai_lyrics_correction_enable_title),
                summary = stringResource(R.string.ai_lyrics_correction_enable_summary),
                checked = settings.correctionEnabled,
                onCheckedChange = controller::onCorrectionEnabledChange,
            )
            if (settings.correctionEnabled) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BaseUrlField(
                        value = settings.correctionBaseUrl,
                        onValueChange = controller::onCorrectionBaseUrlChange,
                        onCommitted = controller::onFieldCommitted,
                        validation = settings.correctionUrl,
                        enforceEmptyError = settings.enabled || settings.correctionEnabled,
                        label = stringResource(R.string.ai_lyrics_base_url_title),
                    )
                    ModelField(
                        value = settings.correctionModel,
                        onValueChange = controller::onCorrectionModelChange,
                        label = stringResource(R.string.ai_lyrics_model_title),
                    )
                    OutlinedButton(
                        onClick = controller::onCorrectionClaudePreset,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.ai_lyrics_correction_claude_preset))
                    }
                    Text(
                        text = stringResource(R.string.ai_lyrics_correction_claude_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AuroraSwitchRow(
                    title = stringResource(R.string.ai_lyrics_correction_use_transcription_key_title),
                    summary = stringResource(R.string.ai_lyrics_correction_use_transcription_key_summary),
                    checked = settings.correctionUsesTranscriptionKey,
                    onCheckedChange = controller::onCorrectionUseTranscriptionKeyChange,
                )
                if (settings.correctionUsesTranscriptionKey) {
                    val correctionHost = hostOf(settings.correctionBaseUrl)
                    if (correctionHost != null) {
                        val sharedText =
                            when {
                                controller.correctionKeySaved -> {
                                    stringResource(R.string.ai_lyrics_key_shared_saved, correctionHost)
                                }

                                controller.correctionKeyOtherHost -> {
                                    stringResource(R.string.ai_lyrics_key_shared_unavailable)
                                }

                                else -> {
                                    stringResource(R.string.ai_lyrics_key_shared_missing, correctionHost)
                                }
                            }
                        InfoNote(
                            text = sharedText,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            error = !controller.correctionKeySaved,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.ai_lyrics_correction_key_header),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        KeyManagement(
                            saved = controller.correctionKeySaved,
                            editing = controller.editingCorrectionKey,
                            otherHost = controller.correctionKeyOtherHost,
                            host = hostOf(settings.correctionBaseUrl),
                            input = controller.correctionKeyInput,
                            busy = controller.keyOperationInProgress,
                            onInputChange = controller::onCorrectionKeyInputChange,
                            onSave = controller::saveCorrectionKey,
                            onStartReplace = controller::startEditCorrectionKey,
                            onCancelReplace = controller::cancelEditCorrectionKey,
                            onRemove = controller::removeCorrectionKey,
                            onFocusChange = onCorrectionKeyFocusChange,
                        )
                    }
                }
                TestConnectionBlock(
                    state = controller.correctionTest,
                    onTest = controller::testCorrection,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun KeyManagement(
    saved: Boolean,
    editing: Boolean,
    otherHost: Boolean,
    host: String?,
    input: String,
    busy: Boolean,
    onInputChange: (String) -> Unit,
    onSave: () -> Unit,
    onStartReplace: () -> Unit,
    onCancelReplace: () -> Unit,
    onRemove: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (saved && !editing) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_lock_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_lyrics_key_saved),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (host != null) {
                        Text(
                            text = stringResource(R.string.ai_lyrics_key_saved_summary, host),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onStartReplace,
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.ai_lyrics_key_replace))
                }
                TextButton(
                    onClick = onRemove,
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.remove_action))
                }
            }
        } else {
            KeyInputField(
                value = input,
                onValueChange = onInputChange,
                onSave = onSave,
                onFocusChanged = onFocusChange,
                label = stringResource(R.string.ai_lyrics_key_input_label),
            )
            if (otherHost && host != null) {
                Text(
                    text = stringResource(R.string.ai_lyrics_key_other_host, host),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onSave,
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    if (busy) {
                        AuroraLoadingIndicator(
                            modifier = Modifier.size(18.dp),
                            size = 18.dp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.ai_lyrics_key_save))
                }
                if (saved && editing) {
                    TextButton(
                        onClick = onCancelReplace,
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyInputField(
    value: String,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    label: String,
) {
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier =
            Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                    if (state.isFocused != focused) {
                        focused = state.isFocused
                        onFocusChanged(state.isFocused)
                    }
                },
        label = { Text(label) },
        placeholder = { Text(stringResource(R.string.ai_lyrics_key_input_hint)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions =
            KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
        keyboardActions =
            KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    onSave()
                },
            ),
    )
}

@Composable
private fun BaseUrlField(
    value: String,
    onValueChange: (String) -> Unit,
    onCommitted: () -> Unit,
    validation: AiUrlValidation,
    enforceEmptyError: Boolean,
    label: String,
) {
    val errorRes =
        (validation as? AiUrlValidation.Invalid)
            ?.error
            ?.messageRes()
            ?.takeIf { value.isNotBlank() || enforceEmptyError }
    var wasFocused by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier =
            Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                    if (wasFocused && !state.isFocused) onCommitted()
                    wasFocused = state.isFocused
                },
        label = { Text(label) },
        isError = errorRes != null,
        supportingText =
            errorRes?.let { res ->
                {
                    Text(stringResource(res))
                }
            },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
    )
}

@Composable
private fun ModelField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    )
}

@Composable
private fun LanguageField(
    value: String,
    onValueChange: (String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.ai_lyrics_language_title)) },
        placeholder = { Text(stringResource(R.string.ai_lyrics_language_placeholder)) },
        supportingText = { Text(stringResource(R.string.ai_lyrics_language_summary)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
    )
}

@Composable
private fun TestConnectionBlock(
    state: AiConnectionTestState,
    onTest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedButton(
            onClick = onTest,
            enabled = state != AiConnectionTestState.Testing,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            if (state == AiConnectionTestState.Testing) {
                AuroraLoadingIndicator(
                    modifier = Modifier.size(18.dp),
                    size = 18.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.ai_lyrics_testing))
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_network_wifi_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.ai_lyrics_test_connection))
            }
        }
        if (state is AiConnectionTestState.Done) {
            val text = state.message.resolve()
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (state.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun SectionHeader(
    @DrawableRes iconRes: Int,
    title: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun InfoNote(
    text: String,
    modifier: Modifier = Modifier,
    error: Boolean = false,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color =
            if (error) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_info_24dp),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint =
                    if (error) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (error) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
    }
}

@Composable
private fun ConsentDialog(
    prompt: AiConsentPrompt,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val transcriptionLine = stringResource(R.string.ai_lyrics_consent_transcription, prompt.transcriptionHost)
    val correctionLine =
        prompt.correctionHost?.let { host ->
            stringResource(R.string.ai_lyrics_consent_correction, host)
        }
    val costLine = stringResource(R.string.ai_lyrics_consent_cost)
    val message = listOfNotNull(transcriptionLine, correctionLine, costLine).joinToString("\n\n")
    AuroraModal(
        title = stringResource(R.string.ai_lyrics_consent_title),
        supportingText = message,
        onDismissRequest = onDismiss,
        dismissLabel = stringResource(R.string.action_cancel),
        confirmLabel = stringResource(R.string.ai_lyrics_consent_confirm),
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

private fun hostOf(url: String): String? = (AiUrlPolicy.validate(url) as? AiUrlValidation.Valid)?.host
