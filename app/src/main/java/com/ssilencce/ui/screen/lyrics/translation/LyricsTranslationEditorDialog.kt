package com.ssilencce.ui.screen.lyrics.translation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ssilencce.R
import com.ssilencce.data.model.lyrics.LyricsTranslationDocument
import com.ssilencce.data.model.lyrics.LyricsTranslationLanguages
import com.ssilencce.ui.component.compose.ObserveAsEvent
import com.ssilencce.ui.component.compose.container.AuroraChoiceRow
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.AuroraSectionHeader
import com.ssilencce.ui.component.compose.container.AuroraSheet
import com.ssilencce.ui.component.compose.container.AuroraSwitchRow
import com.ssilencce.ui.component.feedback.AuroraFeedbackWindowHost
import com.ssilencce.ui.screen.lyrics.LyricsTranslationEvent
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import kotlinx.coroutines.flow.Flow

/**
 * Full-screen manual translation editor: one field per original line, an explicit paste-a-block
 * helper, target-language selection and, on GMS flavors, the confirmed on-device auto translation.
 */
@Composable
internal fun LyricsTranslationEditorDialog(
    songTitle: String,
    originalLines: List<String>,
    language: String,
    defaultLanguage: String,
    usingDefaultLanguage: Boolean,
    document: LyricsTranslationDocument?,
    autoAvailable: Boolean,
    busy: Boolean,
    eventFlow: Flow<LyricsTranslationEvent>,
    onDismiss: () -> Unit,
    onLanguageChange: (String?) -> Unit,
    onSave: (List<String>) -> Unit,
    onRequestAuto: () -> Unit,
    onConfirmDownload: (Boolean) -> Unit,
) {
    val aurora = Preferences.isAuroraAppearance
    val background = if (aurora) AuroraDesign.background else MaterialTheme.colorScheme.surface
    val fields = remember { mutableStateListOf<String>() }
    val editableIndices = remember(originalLines) { originalLines.indices.filter { originalLines[it].isNotBlank() } }
    val resolved =
        remember(document, language, originalLines) {
            document
                ?.takeIf { it.language == language }
                ?.resolvedTranslations(originalLines)
                .orEmpty()
        }

    var showPasteDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDownload by remember { mutableStateOf<LyricsTranslationEvent.ModelDownloadRequired?>(null) }

    ObserveAsEvent(eventFlow) { event ->
        if (event is LyricsTranslationEvent.ModelDownloadRequired) {
            pendingDownload = event
        }
    }

    LaunchedEffect(resolved, editableIndices) {
        fields.clear()
        editableIndices.forEach { index -> fields.add(resolved.getOrNull(index).orEmpty()) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = background,
        ) {
            Box(Modifier.fillMaxSize()) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close_24dp),
                                contentDescription = stringResource(R.string.action_cancel),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.lyrics_translation_title),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.semantics { heading() },
                            )
                            if (songTitle.isNotBlank()) {
                                Text(
                                    text = songTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                val translations = MutableList(originalLines.size) { "" }
                                editableIndices.forEachIndexed { localIndex, originalIndex ->
                                    translations[originalIndex] = fields.getOrNull(localIndex).orEmpty()
                                }
                                onSave(translations)
                            },
                            enabled = !busy,
                        ) {
                            Text(stringResource(R.string.lyrics_translation_save))
                        }
                    }

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(onClick = { showLanguageDialog = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_language_24dp),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text =
                                    LyricsTranslationLanguages.displayName(language),
                                maxLines = 1,
                            )
                        }
                        OutlinedButton(onClick = { showPasteDialog = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_content_paste_24dp),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(R.string.lyrics_translation_paste_block))
                        }
                        if (autoAvailable) {
                            OutlinedButton(
                                onClick = onRequestAuto,
                                enabled = !busy && editableIndices.isNotEmpty(),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_translate_24dp),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(stringResource(R.string.lyrics_translation_auto))
                            }
                        }
                        TextButton(
                            onClick = { fields.indices.forEach { fields[it] = "" } },
                            enabled = !busy,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete_24dp),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(R.string.lyrics_translation_clear))
                        }
                    }

                    if (busy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = stringResource(R.string.lyrics_translation_translating),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    } else {
                        HorizontalDivider()
                    }

                    if (editableIndices.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.lyrics_translation_no_lyrics),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        val listState = rememberLazyListState()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f),
                            contentPadding =
                                androidx.compose.foundation.layout.PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 24.dp,
                                ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                count = editableIndices.size,
                                key = { editableIndices[it] },
                            ) { localIndex ->
                                val originalIndex = editableIndices[localIndex]
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = originalLines[originalIndex],
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedTextField(
                                        value = fields.getOrNull(localIndex).orEmpty(),
                                        onValueChange = { value ->
                                            if (localIndex < fields.size) fields[localIndex] = value
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        placeholder = { Text(stringResource(R.string.lyrics_translation_field_hint)) },
                                        minLines = 1,
                                        maxLines = 4,
                                    )
                                }
                            }
                        }
                    }
                }
                AuroraFeedbackWindowHost(modifier = Modifier.matchParentSize(), useWindowBaseline = true)
            }
        }
    }

    if (showPasteDialog) {
        PasteTranslationDialog(
            onDismiss = { showPasteDialog = false },
            onApply = { block ->
                val pasted =
                    block
                        .replace("\r\n", "\n")
                        .replace('\r', '\n')
                        .split('\n')
                        .map { it.trimEnd() }
                        .dropLastWhile { it.isEmpty() }
                editableIndices.indices.forEach { localIndex ->
                    if (localIndex < fields.size) {
                        fields[localIndex] = pasted.getOrNull(localIndex).orEmpty()
                    }
                }
                showPasteDialog = false
            },
        )
    }

    if (showLanguageDialog) {
        TranslationLanguageDialog(
            currentLanguage = language,
            defaultLanguage = defaultLanguage,
            usingDefaultLanguage = usingDefaultLanguage,
            onDismiss = { showLanguageDialog = false },
            onSelect = { selected ->
                showLanguageDialog = false
                onLanguageChange(selected)
            },
        )
    }

    pendingDownload?.let { download ->
        val languageName = LyricsTranslationLanguages.displayName(download.language)
        var wifiOnly by remember(download.language) { mutableStateOf(Preferences.lyricsTranslationWifiOnly) }
        AuroraModal(
            title = stringResource(R.string.lyrics_translation_download_title),
            onDismissRequest = { pendingDownload = null },
            supportingText =
                stringResource(
                    R.string.lyrics_translation_download_message,
                    languageName,
                    download.approxSizeMb,
                ),
            dismissLabel = stringResource(R.string.action_cancel),
            confirmLabel = stringResource(R.string.lyrics_translation_download_confirm),
            onDismiss = { pendingDownload = null },
            onConfirm = {
                pendingDownload = null
                onConfirmDownload(wifiOnly)
            },
        ) {
            AuroraSwitchRow(
                title = stringResource(R.string.lyrics_translation_wifi_only),
                checked = wifiOnly,
                onCheckedChange = { wifiOnly = it },
            )
        }
    }
}

@Composable
private fun PasteTranslationDialog(
    onDismiss: () -> Unit,
    onApply: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    AuroraModal(
        title = stringResource(R.string.lyrics_translation_paste_title),
        onDismissRequest = onDismiss,
        supportingText = stringResource(R.string.lyrics_translation_paste_hint),
        dismissLabel = stringResource(R.string.action_cancel),
        confirmLabel = stringResource(R.string.lyrics_translation_paste_apply),
        confirmEnabled = text.isNotBlank(),
        onDismiss = onDismiss,
        onConfirm = { onApply(text) },
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp)
                    .height(220.dp),
            placeholder = { Text(stringResource(R.string.lyrics_translation_field_hint)) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TranslationLanguageDialog(
    currentLanguage: String,
    defaultLanguage: String,
    usingDefaultLanguage: Boolean,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit,
) {
    val defaultLabel =
        stringResource(
            R.string.lyrics_translation_default_language,
            LyricsTranslationLanguages.displayName(defaultLanguage),
        )
    val languages = remember { LyricsTranslationLanguages.sortedByDisplayName() }
    var favorites by remember { mutableStateOf(Preferences.lyricsTranslationFavoriteLanguages) }
    val favoriteLanguages = favorites.filter { it in languages }
    val otherLanguages = languages.filter { it !in favorites }
    val toggleFavorite: (String) -> Unit = { code ->
        val updated = if (code in favorites) favorites - code else favorites + code
        Preferences.lyricsTranslationFavoriteLanguages = updated
        favorites = Preferences.lyricsTranslationFavoriteLanguages
    }
    AuroraSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.lyrics_translation_language_title),
    ) {
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .padding(bottom = 16.dp),
        ) {
            item(key = "default") {
                AuroraChoiceRow(
                    label = defaultLabel,
                    selected = usingDefaultLanguage,
                    onClick = { onSelect(null) },
                )
            }
            if (favoriteLanguages.isNotEmpty()) {
                item(key = "favorites_header") {
                    AuroraSectionHeader(stringResource(R.string.favorites_label))
                }
                items(favoriteLanguages.size, key = { "favorite_${favoriteLanguages[it]}" }) { index ->
                    val code = favoriteLanguages[index]
                    TranslationLanguageRow(
                        code = code,
                        selected = !usingDefaultLanguage && code == currentLanguage,
                        favorite = true,
                        onSelect = { onSelect(code) },
                        onToggleFavorite = { toggleFavorite(code) },
                    )
                }
            }
            if (otherLanguages.isNotEmpty()) {
                item(key = "all_languages_header") {
                    AuroraSectionHeader(stringResource(R.string.lyrics_translation_all_languages))
                }
                items(otherLanguages.size, key = { "language_${otherLanguages[it]}" }) { index ->
                    val code = otherLanguages[index]
                    TranslationLanguageRow(
                        code = code,
                        selected = !usingDefaultLanguage && code == currentLanguage,
                        favorite = false,
                        onSelect = { onSelect(code) },
                        onToggleFavorite = { toggleFavorite(code) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TranslationLanguageRow(
    code: String,
    selected: Boolean,
    favorite: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AuroraChoiceRow(
            label = LyricsTranslationLanguages.displayName(code),
            selected = selected,
            onClick = onSelect,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onToggleFavorite) {
            Icon(
                painter =
                    painterResource(
                        if (favorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_outline_24dp,
                    ),
                contentDescription =
                    stringResource(
                        if (favorite) {
                            R.string.lyrics_translation_favorite_remove
                        } else {
                            R.string.lyrics_translation_favorite_add
                        },
                    ),
                tint =
                    if (favorite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
    }
}
