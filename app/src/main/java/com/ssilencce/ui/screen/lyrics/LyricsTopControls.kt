package com.ssilencce.ui.screen.lyrics

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.data.local.lyrics.ai.AiAlignmentOrigin
import com.ssilencce.data.local.lyrics.ai.AiSongTranscriptionState
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.lyrics.LyricsSourceChoice
import com.ssilencce.data.model.lyrics.LyricsSourceSelection
import com.ssilencce.extensions.files.getDocumentDisplayName
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.screen.lyrics.translation.LyricsTranslationEditorDialog
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.screen.player.aurora.songVideoIconShadow
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences

private const val SUBTLE_CONTROL_ALPHA = .6f
private val SUBTLE_CONTROL_TARGET = AuroraDesign.floatingCircleSize
private val SUBTLE_CONTROL_ICON = 24.dp
private val SUBTLE_CONTROL_GAP = 12.dp

/**
 * Screen placement of the lyrics top controls: the 1 dp top / 4 dp end inset used by the
 * Home/Profile floating header circles. [applyWindowInsets] adds the safe-drawing top and
 * horizontal insets for roots that do not consume them (Aurora and Gradient); the classic player
 * roots already pad themselves from the system bars, so their hosts pass `false`.
 */
@Composable
internal fun Modifier.lyricsTopControlsInsets(
    topInset: Dp = 1.dp,
    applyWindowInsets: Boolean = true,
): Modifier =
    if (applyWindowInsets) {
        windowInsetsPadding(
            WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            ),
        ).padding(top = topInset, end = 4.dp)
    } else {
        padding(top = topInset, end = 4.dp)
    }

/**
 * Screen-level lyrics top controls. Both the inline Now Playing lyrics and the fullscreen lyrics
 * host this same row at the top-right corner of the screen (the caller places it and applies the
 * status bar / horizontal insets). It owns the overflow menu and the dialogs it opens so the
 * lyrics layer itself no longer depends on where the row is anchored.
 */
@Composable
internal fun LyricsTopControls(
    lyricsViewModel: LyricsViewModel,
    playerViewModel: PlayerViewModel,
    layout: InlineLyricsLayout,
    onEditClick: (Song) -> Unit,
    onSyncClick: (Song) -> Unit,
    onToggleFullscreen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    iconShadow: Boolean = false,
    overVideo: Boolean = false,
    showFullscreenButton: Boolean = true,
    @StringRes closeContentDescriptionRes: Int = R.string.action_hide_lyrics,
    onInteraction: () -> Unit = { playerViewModel.noteVideoChromeInteraction() },
) {
    val context = LocalContext.current
    val uiState by lyricsViewModel.lyricsUiState.collectAsStateWithLifecycle()
    val song by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val lyricsSourceSelection by lyricsViewModel.lyricsSourceSelection.collectAsStateWithLifecycle()
    val settingsFlow =
        if (layout == InlineLyricsLayout.Fullscreen) {
            lyricsViewModel.fullLyricsViewSettings
        } else {
            lyricsViewModel.playerLyricsViewSettings
        }
    val settings by settingsFlow.collectAsStateWithLifecycle()
    val aiStates by lyricsViewModel.aiLyricsStates.collectAsStateWithLifecycle()
    val aiConfigured by lyricsViewModel.aiLyricsConfigured.collectAsStateWithLifecycle()
    val aiRunning = (aiStates[song.id] as? AiSongTranscriptionState.Running) != null
    val showAiTranscribe =
        song != Song.emptySong &&
            uiState.id == song.id &&
            uiState is LyricsUiState.Empty &&
            aiConfigured
    val plainUiState = uiState as? LyricsUiState.Plain
    val showAiAlign =
        song != Song.emptySong &&
            uiState.id == song.id &&
            plainUiState != null &&
            aiConfigured

    var menuExpanded by remember { mutableStateOf(false) }
    var showSourceDialog by rememberSaveable { mutableStateOf(false) }
    var showTranslationEditor by rememberSaveable { mutableStateOf(false) }

    val selectableLines = remember(uiState) { uiState.selectableLines() }
    val originalLines = remember(uiState) { uiState.originalLines() }

    val lyricsFilePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val fileName = context.getDocumentDisplayName(uri)
            if (fileName != null &&
                !fileName.endsWith(".lrc", ignoreCase = true) &&
                !fileName.endsWith(".ttml", ignoreCase = true)
            ) {
                context.showToast(R.string.lyrics_source_invalid_file)
                return@rememberLauncherForActivityResult
            }
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            lyricsViewModel.setLyricsSourceSelection(
                song,
                LyricsSourceSelection(
                    source = LyricsSourceChoice.File,
                    fileUri = uri.toString(),
                    fileName = fileName ?: uri.lastPathSegment,
                ),
            )
        }

    InlineLyricsControls(
        layout = layout,
        hasSelectableLines = selectableLines.isNotEmpty(),
        hasTranslatableLines = originalLines.any { it.isNotBlank() },
        hasSong = song != Song.emptySong,
        showTranslation = settings.showTranslation,
        showAiTranscribe = showAiTranscribe,
        aiRunning = aiRunning,
        onAiTranscribeClick = { lyricsViewModel.requestAiTranscription(song) },
        onAiCancelClick = { lyricsViewModel.cancelAiTranscription(song.id) },
        showAiAlign = showAiAlign,
        onAiAlignClick = {
            val plain = plainUiState
            if (plain != null) {
                lyricsViewModel.requestAiAlignment(
                    song = song,
                    lyrics = plain.lyrics,
                    source = plain.source,
                    origin = AiAlignmentOrigin.LyricsMenu,
                )
                onSyncClick(song)
            }
        },
        onInteraction = onInteraction,
        onEditClick = { onEditClick(song) },
        onSourceClick = { showSourceDialog = true },
        onTranslationClick = { showTranslationEditor = true },
        onToggleTranslation = { lyricsViewModel.setShowTranslation(!settings.showTranslation) },
        onSelectLinesClick = { lyricsViewModel.requestLineSelection() },
        onToggleFullscreen = onToggleFullscreen,
        onClose = onClose,
        onSyncClick = { onSyncClick(song) },
        modifier = modifier,
        iconShadow = iconShadow,
        overVideo = overVideo,
        showFullscreenButton = showFullscreenButton,
        closeContentDescription = stringResource(closeContentDescriptionRes),
    )

    if (showSourceDialog && song != Song.emptySong) {
        LyricsSourceDialog(
            selection = lyricsSourceSelection,
            onDismissRequest = { showSourceDialog = false },
            onSourceSelected = { choice ->
                showSourceDialog = false
                lyricsViewModel.setLyricsSourceSelection(
                    song = song,
                    selection = lyricsSourceSelection.copy(source = choice),
                )
            },
            onPickFile = {
                showSourceDialog = false
                lyricsFilePicker.launch(arrayOf("*/*"))
            },
        )
    }

    LyricsTranslationEditorHost(
        lyricsViewModel = lyricsViewModel,
        song = song,
        originalLines = originalLines,
        visible = showTranslationEditor,
        onDismiss = { showTranslationEditor = false },
    )
}

/**
 * Owns the translation editor window so both the screen-corner row and the line-selection sheet
 * can open the same editor without keeping a second copy of the dialog state.
 */
@Composable
internal fun LyricsTranslationEditorHost(
    lyricsViewModel: LyricsViewModel,
    song: Song,
    originalLines: List<String>,
    visible: Boolean,
    onDismiss: () -> Unit,
) {
    if (!visible || song == Song.emptySong) return
    val translationDocument by lyricsViewModel.translationDocument.collectAsStateWithLifecycle()
    val translationLanguage by lyricsViewModel.translationLanguage.collectAsStateWithLifecycle()
    val translationDefaultLanguage by lyricsViewModel.translationDefaultLanguage.collectAsStateWithLifecycle()
    val translationUsingDefaultLanguage by lyricsViewModel.translationLanguageIsDefault.collectAsStateWithLifecycle()
    val translationBusy by lyricsViewModel.translationBusy.collectAsStateWithLifecycle()
    LyricsTranslationEditorDialog(
        songTitle = song.title,
        originalLines = originalLines,
        language = translationLanguage,
        defaultLanguage = translationDefaultLanguage,
        usingDefaultLanguage = translationUsingDefaultLanguage,
        document = translationDocument?.takeIf { it.songId == song.id },
        autoAvailable = lyricsViewModel.translationEngineAvailable,
        busy = translationBusy,
        eventFlow = lyricsViewModel.translationEvent,
        onDismiss = onDismiss,
        onLanguageChange = { language -> lyricsViewModel.setTranslationLanguage(language) },
        onSave = { translations ->
            lyricsViewModel.saveTranslation(
                songId = song.id,
                language = translationLanguage,
                originalLines = originalLines,
                translations = translations,
            )
            onDismiss()
        },
        onRequestAuto = {
            lyricsViewModel.requestAutoTranslation(
                songId = song.id,
                language = translationLanguage,
                originalLines = originalLines,
            )
        },
        onConfirmDownload = { wifiOnly -> lyricsViewModel.confirmAutoTranslation(wifiOnly) },
    )
}

@Composable
private fun InlineLyricsControls(
    layout: InlineLyricsLayout,
    hasSelectableLines: Boolean,
    hasTranslatableLines: Boolean,
    hasSong: Boolean,
    showTranslation: Boolean,
    showAiTranscribe: Boolean,
    aiRunning: Boolean,
    onAiTranscribeClick: () -> Unit,
    onAiCancelClick: () -> Unit,
    showAiAlign: Boolean,
    onAiAlignClick: () -> Unit,
    onInteraction: () -> Unit = {},
    onEditClick: () -> Unit,
    onSourceClick: () -> Unit,
    onTranslationClick: () -> Unit,
    onToggleTranslation: () -> Unit,
    onSelectLinesClick: () -> Unit,
    onSyncClick: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onClose: () -> Unit,
    closeContentDescription: String,
    modifier: Modifier = Modifier,
    iconShadow: Boolean = false,
    overVideo: Boolean = false,
    showFullscreenButton: Boolean = true,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val fullscreen = layout == InlineLyricsLayout.Fullscreen
    val tint =
        when {
            // Over fullscreen video the legacy navigation controls must stay white like Aurora,
            // independent of the light/dark theme colors used by the no-video lyrics controls.
            overVideo || fullscreen || Preferences.isAuroraAppearance -> AuroraDesign.foreground

            else -> MaterialTheme.colorScheme.onSurface
        }.copy(alpha = SUBTLE_CONTROL_ALPHA)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(SUBTLE_CONTROL_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            SubtleOverlayButton(
                iconRes = R.drawable.ic_lyrics_more_24dp,
                contentDescription = stringResource(R.string.action_more),
                tint = tint,
                onClick = {
                    onInteraction()
                    menuExpanded = true
                },
                iconShadow = iconShadow,
            )
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = {
                    onInteraction()
                    menuExpanded = false
                },
            ) {
                val dismissAndRun: (() -> Unit) -> Unit = { action ->
                    onInteraction()
                    menuExpanded = false
                    action()
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_lyrics_editor)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_edit_note_24dp), null) },
                    enabled = hasSong,
                    onClick = { dismissAndRun(onEditClick) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.lyrics_sync_title)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_edit_24dp), null) },
                    enabled = hasSong,
                    onClick = { dismissAndRun(onSyncClick) },
                )
                if (showAiTranscribe) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (aiRunning) R.string.ai_lyrics_cancel else R.string.ai_lyrics_transcribe,
                                ),
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painterResource(
                                    if (aiRunning) R.drawable.ic_close_24dp else R.drawable.ic_mic_24dp,
                                ),
                                null,
                            )
                        },
                        enabled = hasSong,
                        onClick = { dismissAndRun(if (aiRunning) onAiCancelClick else onAiTranscribeClick) },
                    )
                }
                if (showAiAlign) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.ai_align_sync_with_ai)) },
                        leadingIcon = {
                            Icon(
                                painterResource(R.drawable.ic_sync_24dp),
                                null,
                            )
                        },
                        enabled = hasSong,
                        onClick = { dismissAndRun(onAiAlignClick) },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.lyrics_translation_edit)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_translate_24dp), null) },
                    enabled = hasSong && hasTranslatableLines,
                    onClick = { dismissAndRun(onTranslationClick) },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (showTranslation) {
                                    R.string.lyrics_translation_hide
                                } else {
                                    R.string.lyrics_translation_show
                                },
                            ),
                        )
                    },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_language_24dp), null) },
                    trailingIcon =
                        if (showTranslation) {
                            {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check_24dp),
                                    contentDescription = null,
                                )
                            }
                        } else {
                            null
                        },
                    enabled = hasTranslatableLines,
                    onClick = { dismissAndRun(onToggleTranslation) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.lyrics_source_title)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_tune_24dp), null) },
                    enabled = hasSong,
                    onClick = { dismissAndRun(onSourceClick) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.lyrics_select_lines)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_select_all_24dp), null) },
                    enabled = hasSelectableLines,
                    onClick = { dismissAndRun(onSelectLinesClick) },
                )
            }
        }
        if (showFullscreenButton) {
            SubtleOverlayButton(
                iconRes = if (fullscreen) R.drawable.ic_lyrics_collapse_24dp else R.drawable.ic_lyrics_expand_24dp,
                contentDescription =
                    stringResource(
                        if (fullscreen) R.string.lyrics_collapse_fullscreen else R.string.lyrics_expand_fullscreen,
                    ),
                tint = tint,
                onClick = {
                    onInteraction()
                    onToggleFullscreen()
                },
                iconShadow = iconShadow,
            )
        }
        SubtleOverlayButton(
            iconRes = R.drawable.ic_lyrics_close_24dp,
            contentDescription = closeContentDescription,
            tint = tint,
            onClick = {
                onInteraction()
                onClose()
            },
            iconShadow = iconShadow,
        )
    }
}

@Composable
private fun SubtleOverlayButton(
    iconRes: Int,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconShadow: Boolean = false,
) {
    Box(
        modifier =
            modifier
                .size(SUBTLE_CONTROL_TARGET)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(SUBTLE_CONTROL_ICON).then(if (iconShadow) Modifier.songVideoIconShadow() else Modifier),
            tint = tint,
        )
    }
}
