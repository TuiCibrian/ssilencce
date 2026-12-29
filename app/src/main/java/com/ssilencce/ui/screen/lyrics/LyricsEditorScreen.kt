/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

@file:SuppressLint("LocalContextGetResourceValueCall")

package com.ssilencce.ui.screen.lyrics

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FlexibleBottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.data.local.lyrics.ai.AiAlignmentOrigin
import com.ssilencce.data.local.lyrics.ai.AiRequestKind
import com.ssilencce.data.local.lyrics.ai.AiSongAlignmentState
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.lyrics.LyricsMode
import com.ssilencce.data.model.lyrics.LyricsSource
import com.ssilencce.data.model.lyrics.LyricsSourceChoice
import com.ssilencce.data.model.lyrics.LyricsSourceSelection
import com.ssilencce.data.model.lyrics.RawLyrics
import com.ssilencce.data.model.network.NetworkFeature
import com.ssilencce.extensions.files.getDocumentDisplayName
import com.ssilencce.extensions.hasR
import com.ssilencce.extensions.media.displayArtistName
import com.ssilencce.extensions.media.isArtistNameUnknown
import com.ssilencce.extensions.openUrl
import com.ssilencce.extensions.showToast
import com.ssilencce.extensions.webSearch
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.ButtonGroup
import com.ssilencce.ui.component.compose.MediaImage
import com.ssilencce.ui.component.compose.ObserveAsEvent
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.ui.component.compose.container.ConfirmModal
import com.ssilencce.ui.component.compose.floatingChromeBottomPadding
import com.ssilencce.ui.component.compose.menu.MenuItem
import com.ssilencce.ui.component.compose.menu.OverflowMenu
import com.ssilencce.ui.component.compose.menu.TopAppBarMenu
import com.ssilencce.ui.component.feedback.AuroraFeedback
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.ui.screen.lyrics.ai.AiMeteredConfirmationModal
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinActivityViewModel
import java.io.File
import kotlin.time.Duration.Companion.milliseconds

private val SnapshotMapSaver =
    Saver<SnapshotStateMap<LyricsSource, String>, Bundle>(
        save = { map ->
            Bundle().also { bundle ->
                map.forEach { (key, value) -> bundle.putString(key.name, value) }
            }
        },
        restore = { bundle ->
            mutableStateMapOf<LyricsSource, String>().also { map ->
                for (key in bundle.keySet()) {
                    val source = LyricsSource.entries.firstOrNull { it.name == key }
                    if (source != null) {
                        map[source] = bundle.getString(key).orEmpty()
                    }
                }
            }
        },
    )

private fun TextFieldState.setContent(content: String?) {
    edit { replace(0, length, content.orEmpty()) }
}

enum class LyricsEditorResult {
    NoChanges,
    Failed,
    Success,
}

private enum class LyricsEditorMode {
    Edit,
    Sync,
}

@Immutable
sealed class LyricsEditorUiState(
    open val isLoading: Boolean,
) {
    data object Disposed : LyricsEditorUiState(false)

    data class Visible(
        override val isLoading: Boolean,
        val lyrics: Map<LyricsSource, RawLyrics?> = emptyMap(),
    ) : LyricsEditorUiState(isLoading) {
        fun getLyricsContent(source: LyricsSource) = lyrics[source]?.lyrics.orEmpty()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsEditorScreen(
    song: Song,
    startInSync: Boolean = false,
    viewModel: LyricsViewModel = koinActivityViewModel(),
    playerViewModel: PlayerViewModel = koinActivityViewModel(),
    onBackClick: () -> Unit,
) {
    val context = LocalContext.current
    val chromePadding = floatingChromeBottomPadding()
    val imePadding = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val bottomPadding = maxOf(chromePadding, imePadding)
    val clipboard = LocalClipboard.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val coroutineScope = rememberCoroutineScope()
    val textFieldState = rememberTextFieldState()
    val focusRequester = remember { FocusRequester() }
    val lyricsSyncState = rememberLyricsSyncState()

    val permissionRequestLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartIntentSenderForResult(),
        ) { result ->
            if (result.resultCode != Activity.RESULT_OK) {
                onBackClick()
            }
        }

    LaunchedEffect(Unit) {
        delay(500.milliseconds) // Wait until the editor is fully visible
        viewModel.preparePermissionRequest(song)
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.disposeEditorContent()
        }
    }

    fun requestWritePermissions(uris: Collection<Uri>) {
        if (uris.isNotEmpty() && hasR()) {
            val contentResolver = context.contentResolver
            val missingPerms =
                uris.filterNot { uri ->
                    context.checkUriPermission(
                        uri,
                        Process.myPid(),
                        Process.myUid(),
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    ) == PackageManager.PERMISSION_GRANTED
                }
            if (missingPerms.isNotEmpty()) {
                val pendingIntent = MediaStore.createWriteRequest(contentResolver, missingPerms)
                permissionRequestLauncher.launch(IntentSenderRequest.Builder(pendingIntent).build())
            }
        }
    }

    var showNoConnectionDialog by remember { mutableStateOf(false) }
    var showManualSearchDialog by remember { mutableStateOf(false) }
    var showLyricsDownloadDialog by remember { mutableStateOf(false) }
    var showLyricsSearchDialog by remember { mutableStateOf(false) }
    var downloadedLyricsForSelector by rememberSaveable { mutableStateOf<RawLyrics.Remote?>(null) }

    ObserveAsEvent(viewModel.saveEvent) { saveResult ->
        val toastMessage =
            when (saveResult) {
                LyricsEditorResult.NoChanges -> context.getString(R.string.there_are_no_changes_to_save)
                LyricsEditorResult.Failed -> context.getString(R.string.could_not_save_some_changes)
                LyricsEditorResult.Success -> context.getString(R.string.changes_saved_successfully)
            }
        context.showToast(toastMessage)
    }

    ObserveAsEvent(viewModel.aiLyricsMessage) { messageRes ->
        context.showToast(messageRes)
    }

    ObserveAsEvent(viewModel.downloadEvent) { downloadedLyrics ->
        if (downloadedLyrics.hasBoth) {
            downloadedLyricsForSelector = downloadedLyrics
        } else if (downloadedLyrics.hasPlain) {
            textFieldState.setContent(downloadedLyrics.plain?.lyrics)
        } else if (downloadedLyrics.hasSynced) {
            textFieldState.setContent(downloadedLyrics.synced?.lyrics)
        } else {
            showManualSearchDialog = true
        }
    }

    ObserveAsEvent(viewModel.permissionRequestEvent) { uris ->
        requestWritePermissions(uris)
    }

    LaunchedEffect(Unit) {
        viewModel.loadEditorContent(song)
    }

    val isLyricsDownloadEnabled by viewModel.lyricsDownloadEnabled.collectAsStateWithLifecycle()
    val aiConfigured by viewModel.aiLyricsConfigured.collectAsStateWithLifecycle()
    val alignmentStates by viewModel.aiLyricsAlignmentStates.collectAsStateWithLifecycle()
    val pendingAiMetered by viewModel.aiLyricsPendingMetered.collectAsStateWithLifecycle()

    val uiState by viewModel.lyricsEditorUiState.collectAsStateWithLifecycle()
    val editedContent = rememberSaveable(saver = SnapshotMapSaver) { mutableStateMapOf() }
    var selectedSource by rememberSaveable { mutableStateOf(LyricsSource.Embedded) }
    val isFileSource by remember { derivedStateOf { selectedSource == LyricsSource.File } }
    var editorMode by rememberSaveable {
        mutableStateOf(if (startInSync) LyricsEditorMode.Sync else LyricsEditorMode.Edit)
    }
    var pendingLrcExport by rememberSaveable { mutableStateOf<String?>(null) }

    val playerPosition by playerViewModel.progressFlow.collectAsStateWithLifecycle()
    val playerIsPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val playbackSpeed by playerViewModel.playbackSpeed.collectAsStateWithLifecycle()
    val isCurrentSong = currentSong.id == song.id
    val tapReactionMs = remember { Preferences.lyricsTapReactionMs }
    var syncSpeed by rememberSaveable { mutableStateOf(1f) }
    var speedBeforeSync by rememberSaveable { mutableStateOf(-1f) }

    fun selectMode(mode: LyricsEditorMode) {
        if (mode == editorMode) {
            return
        }
        if (mode == LyricsEditorMode.Sync) {
            lyricsSyncState.setContent(textFieldState.text.toString())
        }
        editorMode = mode
    }

    LaunchedEffect(editorMode, syncSpeed, isCurrentSong) {
        if (editorMode == LyricsEditorMode.Sync && isCurrentSong) {
            if (speedBeforeSync <= 0f) {
                speedBeforeSync = playerViewModel.playbackSpeed.value
            }
            playerViewModel.setTransientPlaybackSpeed(syncSpeed)
        } else if (editorMode == LyricsEditorMode.Edit && speedBeforeSync > 0f) {
            speedBeforeSync = -1f
        }
    }

    DisposableEffect(speedBeforeSync) {
        val speedToRestore = speedBeforeSync
        onDispose {
            if (speedToRestore > 0f) {
                playerViewModel.setTransientPlaybackSpeed(speedToRestore)
            }
        }
    }

    val createLrcLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            val lrc = pendingLrcExport
            pendingLrcExport = null
            if (uri != null && lrc != null) {
                coroutineScope.launch {
                    val success =
                        withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
                                    output.write(lrc.toByteArray(Charsets.UTF_8))
                                } != null
                            }.getOrDefault(false)
                        }
                    if (success) {
                        runCatching {
                            context.contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION,
                            )
                        }
                        context.showToast(R.string.lyrics_sync_file_saved)
                        viewModel.setLyricsSourceSelection(
                            song,
                            LyricsSourceSelection(
                                source = LyricsSourceChoice.File,
                                fileUri = uri.toString(),
                                fileName = context.getDocumentDisplayName(uri) ?: uri.lastPathSegment,
                            ),
                        )
                    } else {
                        context.showToast(R.string.lyrics_sync_file_failed)
                    }
                }
            }
        }

    LaunchedEffect(isFileSource) {
        if (isFileSource) {
            editorMode = LyricsEditorMode.Edit
        }
    }

    var lastSource by rememberSaveable { mutableStateOf(selectedSource) }
    LaunchedEffect(selectedSource) {
        if (selectedSource != lastSource) {
            lastSource = selectedSource
            if (editorMode == LyricsEditorMode.Sync) {
                editorMode = LyricsEditorMode.Edit
            }
        }
    }

    val alignmentState = alignmentStates[song.id]
    var appliedAlignmentRevision by rememberSaveable(song.id) { mutableStateOf(-1L) }

    LaunchedEffect(alignmentState, editorMode) {
        val source: LyricsSource
        val lyricsText: String
        when (val state = alignmentState) {
            is AiSongAlignmentState.Running -> {
                source = state.source
                lyricsText = state.lyricsText
            }

            is AiSongAlignmentState.Error -> {
                if (editorMode != LyricsEditorMode.Sync) return@LaunchedEffect
                source = state.source
                lyricsText = state.lyricsText
            }

            else -> {
                return@LaunchedEffect
            }
        }
        if (source != selectedSource) {
            lastSource = source
            selectedSource = source
            editedContent[source] = lyricsText
            textFieldState.setContent(lyricsText)
        }
        if (lyricsSyncState.sourceContent != lyricsText) {
            lyricsSyncState.setContent(lyricsText)
        }
    }

    LaunchedEffect(alignmentState) {
        val review = alignmentState as? AiSongAlignmentState.Review ?: return@LaunchedEffect
        if (review.songId != song.id || review.revision == appliedAlignmentRevision) return@LaunchedEffect
        lastSource = review.source
        selectedSource = review.source
        editedContent[review.source] = review.lyricsText
        textFieldState.setContent(review.lyricsText)
        lyricsSyncState.applyAligned(review.lyricsText, review.lines)
        editorMode = LyricsEditorMode.Sync
        appliedAlignmentRevision = review.revision
        viewModel.consumeAiAlignmentReview(song.id, review.revision)
        AuroraFeedback.show(R.string.ai_align_done, long = true)
    }

    LaunchedEffect(uiState, selectedSource) {
        uiState.let {
            if (it is LyricsEditorUiState.Visible && it.lyrics.isNotEmpty()) {
                textFieldState.setContent(
                    editedContent.getOrPut(selectedSource) {
                        it.getLyricsContent(selectedSource)
                    },
                )
            }
        }
    }

    LaunchedEffect(textFieldState.text) {
        if (editedContent.containsKey(selectedSource)) {
            editedContent[selectedSource] = textFieldState.text.toString()
        }
    }

    // Entering the editor from the lyrics selection sheet opens Sync mode directly; keep the
    // stamping state in step with the loaded lyrics until the user starts stamping.
    LaunchedEffect(startInSync, textFieldState.text) {
        if (startInSync) {
            lyricsSyncState.setContent(textFieldState.text.toString())
        }
    }

    if (downloadedLyricsForSelector != null) {
        LyricsSelectorDialog(
            onDismissRequest = {
                downloadedLyricsForSelector = null
            },
            onModeSelected = {
                when (it) {
                    LyricsMode.Plain -> {
                        textFieldState.setContent(downloadedLyricsForSelector?.plain?.lyrics)
                    }

                    LyricsMode.Synced -> {
                        textFieldState.setContent(downloadedLyricsForSelector?.synced?.lyrics)
                    }
                }
                downloadedLyricsForSelector = null
            },
        )
    }

    if (showManualSearchDialog) {
        ConfirmModal(
            title = stringResource(R.string.download_lyrics),
            message = stringResource(R.string.cannot_download_lyrics),
            confirmLabel = stringResource(R.string.yes),
            dismissLabel = stringResource(R.string.close_action),
            onConfirm = {
                context.openUrl(viewModel.getSearchUrl(song))
                showManualSearchDialog = false
            },
            onDismissRequest = { showManualSearchDialog = false },
        )
    }

    if (showNoConnectionDialog) {
        ConfirmModal(
            title = stringResource(R.string.connection_unavailable),
            confirmLabel = stringResource(R.string.close_action),
            dismissLabel = null,
            onConfirm = { showNoConnectionDialog = false },
            onDismissRequest = { showNoConnectionDialog = false },
        )
    }

    if (showLyricsDownloadDialog) {
        LyricsSearchDialog(
            song = song,
            title = stringResource(R.string.download_lyrics),
            onSearchClick = { title, artist ->
                viewModel.downloadLyrics(song, title, artist)
                showLyricsDownloadDialog = false
            },
            onDismissRequest = { showLyricsDownloadDialog = false },
        )
    }

    if (showLyricsSearchDialog) {
        LyricsSearchDialog(
            song = song,
            title = stringResource(R.string.search_lyrics),
            onSearchClick = { title, artist ->
                val searchSuffix = context.getString(R.string.lyrics).lowercase()
                if (artist.isArtistNameUnknown()) {
                    context.webSearch(title, searchSuffix)
                } else {
                    context.webSearch(title, artist, searchSuffix)
                }
                showLyricsSearchDialog = false
            },
            onDismissRequest = { showLyricsSearchDialog = false },
        )
    }

    fun saveContent() {
        viewModel.saveLyrics(song, editedContent)
    }

    fun downloadLyrics() {
        if (NetworkFeature.isOnline(ignoreWifiSetting = true)) {
            showLyricsDownloadDialog = true
        } else {
            showNoConnectionDialog = true
        }
    }

    fun undoChanges() {
        uiState.let {
            if (it is LyricsEditorUiState.Visible) {
                textFieldState.setContent(it.getLyricsContent(selectedSource))
            }
        }
    }

    fun selectAllText() {
        focusRequester.requestFocus()
        keyboardController?.show()
        textFieldState.edit {
            selectAll()
        }
    }

    fun pasteFromClipboard() {
        coroutineScope.launch {
            val currentEntry = clipboard.getClipEntry()
            if (currentEntry != null && currentEntry.clipData.itemCount > 0) {
                if (currentEntry.clipData.description.getMimeType(0) == "text/plain") {
                    textFieldState.edit {
                        replace(0, length, currentEntry.clipData.getItemAt(0).text)
                    }
                }
            }
        }
    }

    fun exportSyncedLyricsFile(lrc: String) {
        coroutineScope.launch {
            val savedDirectly =
                withContext(Dispatchers.IO) {
                    runCatching {
                        val songFile = File(song.data)
                        val parent = songFile.parentFile ?: return@runCatching false
                        File(parent, "${songFile.nameWithoutExtension}.lrc").writeText(lrc)
                        true
                    }.getOrDefault(false)
                }
            if (savedDirectly) {
                context.showToast(R.string.lyrics_sync_file_saved)
                viewModel.onLyricsFileSaved(song)
            } else {
                pendingLrcExport = lrc
                val baseName = File(song.data).nameWithoutExtension.ifBlank { song.title }
                createLrcLauncher.launch("$baseName.lrc")
            }
        }
    }

    fun saveSyncedLyricsInSource(
        lrc: String,
        source: LyricsSource,
    ) {
        if (source == LyricsSource.File) {
            exportSyncedLyricsFile(lrc)
            return
        }
        editedContent[source] = lrc
        if (selectedSource == source) {
            textFieldState.setContent(lrc)
        }
        viewModel.saveLyrics(song, mapOf(source to lrc))
    }

    fun alignmentLyricsText(): String =
        lyricsSyncState.sourceContent.ifBlank {
            lyricsSyncState.lines.joinToString("\n") { it.text }
        }

    val editorModeSelector: @Composable () -> Unit = {
        if (!isFileSource) {
            ButtonGroup(
                onSelected = { selectMode(it) },
                buttonItems = LyricsEditorMode.entries,
                buttonStateResolver = { it == editorMode },
                buttonTextResolver = { mode ->
                    stringResource(
                        if (mode == LyricsEditorMode.Edit) {
                            R.string.lyrics_edit_mode
                        } else {
                            R.string.lyrics_sync_mode
                        },
                    )
                },
                buttonIconResolver = { mode, isChecked ->
                    if (isChecked) {
                        painterResource(
                            if (mode == LyricsEditorMode.Edit) {
                                R.drawable.ic_edit_24dp
                            } else {
                                R.drawable.ic_timer_24dp
                            },
                        )
                    } else {
                        null
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val visibleAlignmentState =
        when (val state = alignmentState) {
            is AiSongAlignmentState.Error -> state.takeIf { it.source == selectedSource }
            else -> state
        }
    val alignmentMetered =
        pendingAiMetered?.takeIf {
            it.songId == song.id && it.kind == AiRequestKind.Alignment
        }
    if (alignmentMetered != null) {
        AiMeteredConfirmationModal(
            metered = alignmentMetered,
            onConfirm = { viewModel.confirmAiMeteredStart() },
            onCancel = { viewModel.cancelAiMeteredStart() },
        )
    }

    Scaffold(
        modifier = Modifier.padding(bottom = bottomPadding),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        containerColor = if (Preferences.isAuroraAppearance) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back_24dp),
                            contentDescription = stringResource(R.string.back_action),
                        )
                    }
                },
                actions = {
                    if (Preferences.isAuroraAppearance && editorMode == LyricsEditorMode.Edit && !isFileSource) {
                        TopAppBarMenu(
                            items =
                                listOf(
                                    MenuItem.Button.DropDown(
                                        text = stringResource(R.string.aurora_lyrics_sync),
                                        icon = painterResource(R.drawable.ic_timer_24dp),
                                        onClick = { selectMode(LyricsEditorMode.Sync) },
                                    ),
                                    MenuItem.Button.DropDown(
                                        text = stringResource(R.string.aurora_lyrics_qr) + " · " + stringResource(R.string.aurora_future_title),
                                        icon = painterResource(R.drawable.ic_share_24dp),
                                        enabled = false,
                                        onClick = {},
                                    ),
                                ),
                        )
                    }
                    if (isLandscape && editorMode == LyricsEditorMode.Edit) {
                        TopAppBarMenu(
                            showItemIcons = true,
                            items =
                                listOf(
                                    MenuItem.Button.Action(
                                        text = stringResource(R.string.action_save),
                                        icon = painterResource(R.drawable.ic_save_24dp),
                                        enabled = !uiState.isLoading && !isFileSource,
                                        onClick = { saveContent() },
                                    ),
                                    MenuItem.Button.Action(
                                        text = stringResource(R.string.download_lyrics),
                                        icon = painterResource(R.drawable.ic_download_24dp),
                                        enabled = !uiState.isLoading && !isFileSource,
                                        visible = isLyricsDownloadEnabled,
                                        onClick = { downloadLyrics() },
                                    ),
                                    MenuItem.Button.DropDown(
                                        text = stringResource(R.string.search_lyrics),
                                        icon = painterResource(R.drawable.ic_search_24dp),
                                        onClick = { showLyricsSearchDialog = true },
                                    ),
                                    MenuItem.Button.DropDown(
                                        text = stringResource(android.R.string.paste),
                                        icon = painterResource(R.drawable.ic_content_paste_24dp),
                                        onClick = { pasteFromClipboard() },
                                    ),
                                    MenuItem.Button.DropDown(
                                        text = stringResource(R.string.select_all_title),
                                        icon = painterResource(R.drawable.ic_select_all_24dp),
                                        onClick = { selectAllText() },
                                    ),
                                    MenuItem.Button.DropDown(
                                        text = stringResource(R.string.undo_changes),
                                        icon = painterResource(R.drawable.ic_restart_alt_24dp),
                                        dangerous = true,
                                        onClick = { undoChanges() },
                                    ),
                                ),
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (!isLandscape && editorMode == LyricsEditorMode.Edit) {
                LyricsEditorBottomBar(
                    enabled = !uiState.isLoading && !isFileSource,
                    downloadEnabled = isLyricsDownloadEnabled,
                    onSearchClick = { showLyricsSearchDialog = true },
                    onDownloadClick = { downloadLyrics() },
                    onSelectAllClick = { selectAllText() },
                    onPasteClick = { pasteFromClipboard() },
                    onUndoChangesClick = { undoChanges() },
                    onSaveClick = { saveContent() },
                )
            }
        },
    ) { paddingValues ->
        if (isLandscape) {
            Row(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                ) {
                    LyricsEditorHeader(
                        song = song,
                        isLoading = uiState.isLoading,
                    )

                    LyricsSourceSelector(
                        enabled = !uiState.isLoading,
                        selectedSource = selectedSource,
                        onSourceSelected = { selectedSource = it },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    editorModeSelector()

                    LyricsFileNotice(
                        isFileSource = isFileSource,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (editorMode == LyricsEditorMode.Edit) {
                    OutlinedTextField(
                        state = textFieldState,
                        readOnly = isFileSource,
                        placeholder = {
                            Text(stringResource(R.string.write_lyrics_here))
                        },
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .focusRequester(focusRequester),
                    )
                } else {
                    LyricsSyncEditor(
                        state = lyricsSyncState,
                        currentPosition = if (isCurrentSong) playerPosition.coerceAtLeast(0L) else 0L,
                        isPlaying = playerIsPlaying,
                        isCurrentSong = isCurrentSong,
                        playbackSpeed = playbackSpeed,
                        tapReactionMs = tapReactionMs,
                        onTogglePlayPause = { playerViewModel.togglePlayPause() },
                        onSeekTo = { playerViewModel.seekTo(it) },
                        onPlaybackSpeedChange = { speed ->
                            syncSpeed = speed
                            playerViewModel.setTransientPlaybackSpeed(speed)
                        },
                        onCancel = {
                            lyricsSyncState.reload()
                            viewModel.dismissAiAlignmentError(song.id)
                            selectMode(LyricsEditorMode.Edit)
                        },
                        onSaveEmbedded = { saveSyncedLyricsInSource(it, LyricsSource.Embedded) },
                        onSaveDownloaded = { saveSyncedLyricsInSource(it, LyricsSource.Downloaded) },
                        onExportFile = { exportSyncedLyricsFile(it) },
                        aiConfigured = aiConfigured,
                        aiAlignmentState = visibleAlignmentState,
                        preferredSource = selectedSource,
                        onAiSyncClick = {
                            viewModel.requestAiAlignment(
                                song = song,
                                lyrics = alignmentLyricsText(),
                                source = selectedSource,
                                origin = AiAlignmentOrigin.SyncEditor,
                            )
                        },
                        onAiCancelClick = { viewModel.cancelAiAlignment(song.id) },
                        onAiRetryClick = {
                            viewModel.requestAiAlignment(
                                song = song,
                                lyrics = alignmentLyricsText(),
                                source = selectedSource,
                                origin = AiAlignmentOrigin.SyncEditor,
                            )
                        },
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                    )
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(top = 8.dp, bottom = 16.dp),
            ) {
                if (editorMode == LyricsEditorMode.Sync) {
                    LyricsSyncEditor(
                        state = lyricsSyncState,
                        currentPosition = if (isCurrentSong) playerPosition.coerceAtLeast(0L) else 0L,
                        isPlaying = playerIsPlaying,
                        isCurrentSong = isCurrentSong,
                        playbackSpeed = playbackSpeed,
                        tapReactionMs = tapReactionMs,
                        onTogglePlayPause = { playerViewModel.togglePlayPause() },
                        onSeekTo = { playerViewModel.seekTo(it) },
                        onPlaybackSpeedChange = { speed ->
                            syncSpeed = speed
                            playerViewModel.setTransientPlaybackSpeed(speed)
                        },
                        onCancel = {
                            lyricsSyncState.reload()
                            viewModel.dismissAiAlignmentError(song.id)
                            selectMode(LyricsEditorMode.Edit)
                        },
                        onSaveEmbedded = { saveSyncedLyricsInSource(it, LyricsSource.Embedded) },
                        onSaveDownloaded = { saveSyncedLyricsInSource(it, LyricsSource.Downloaded) },
                        onExportFile = { exportSyncedLyricsFile(it) },
                        aiConfigured = aiConfigured,
                        aiAlignmentState = visibleAlignmentState,
                        preferredSource = selectedSource,
                        onAiSyncClick = {
                            viewModel.requestAiAlignment(
                                song = song,
                                lyrics = alignmentLyricsText(),
                                source = selectedSource,
                                origin = AiAlignmentOrigin.SyncEditor,
                            )
                        },
                        onAiCancelClick = { viewModel.cancelAiAlignment(song.id) },
                        onAiRetryClick = {
                            viewModel.requestAiAlignment(
                                song = song,
                                lyrics = alignmentLyricsText(),
                                source = selectedSource,
                                origin = AiAlignmentOrigin.SyncEditor,
                            )
                        },
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        leadingContent = {
                            // In portrait Sync mode the song header and selectors scroll with the
                            // sync editor so compact viewports, large fonts and the IME never
                            // squeeze the lyric rows and Save button out of the window.
                            Column(
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                LyricsEditorHeader(
                                    song = song,
                                    isLoading = uiState.isLoading,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                LyricsSourceSelector(
                                    enabled = !uiState.isLoading,
                                    selectedSource = selectedSource,
                                    onSourceSelected = { selectedSource = it },
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                if (!isFileSource) {
                                    editorModeSelector()
                                }
                            }
                        },
                    )
                } else {
                    LyricsEditorHeader(
                        song = song,
                        isLoading = uiState.isLoading,
                        modifier =
                            Modifier
                                .padding(horizontal = 16.dp),
                    )

                    LyricsSourceSelector(
                        enabled = !uiState.isLoading,
                        selectedSource = selectedSource,
                        onSourceSelected = { selectedSource = it },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    if (!isFileSource) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            editorModeSelector()
                        }
                    }

                    OutlinedTextField(
                        state = textFieldState,
                        readOnly = isFileSource,
                        placeholder = {
                            Text(stringResource(R.string.write_lyrics_here))
                        },
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .focusRequester(focusRequester),
                    )

                    LyricsFileNotice(
                        isFileSource = isFileSource,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun LyricsSelectorDialog(
    onDismissRequest: () -> Unit,
    onModeSelected: (LyricsMode) -> Unit,
) {
    var selectedMode by remember { mutableStateOf(LyricsMode.Plain) }
    ChoiceModal(
        title = stringResource(R.string.choose_lyrics),
        options =
            LyricsMode.entries.map { mode ->
                AuroraChoiceOption(
                    key = mode.name,
                    label = stringResource(mode.titleRes),
                )
            },
        selectedKeys = setOf(selectedMode.name),
        onSelect = { option ->
            selectedMode = LyricsMode.entries.first { it.name == option.key }
        },
        onDismissRequest = onDismissRequest,
        confirmLabel = stringResource(android.R.string.ok),
        onConfirm = { onModeSelected(selectedMode) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsSearchDialog(
    song: Song,
    title: String,
    onSearchClick: (title: String, artist: String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var searchTitle by remember { mutableStateOf(song.title) }
    var searchArtist by remember { mutableStateOf(song.artistName) }

    AuroraModal(
        title = title,
        onDismissRequest = onDismissRequest,
        dismissLabel = stringResource(android.R.string.cancel),
        confirmLabel = stringResource(R.string.continue_action),
        onConfirm = {
            onSearchClick(
                searchTitle.ifEmpty { song.title },
                searchArtist.ifEmpty { song.artistName },
            )
        },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        ) {
            OutlinedTextField(
                value = searchTitle,
                onValueChange = { searchTitle = it },
                label = { Text(stringResource(R.string.title)) },
                placeholder = { Text(song.title) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = searchArtist,
                onValueChange = { searchArtist = it },
                label = { Text(stringResource(R.string.artist)) },
                placeholder = { Text(song.artistName) },
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                    ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LyricsSourceSelector(
    selectedSource: LyricsSource,
    onSourceSelected: (LyricsSource) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    ButtonGroup(
        onSelected = onSourceSelected,
        buttonItems = LyricsSource.entries,
        buttonStateResolver = { source -> source == selectedSource },
        buttonTextResolver = { source -> stringResource(source.titleRes) },
        buttonIconResolver = { source, isChecked ->
            if (isChecked) {
                when (source) {
                    LyricsSource.Embedded -> painterResource(R.drawable.ic_audio_file_24dp)
                    LyricsSource.Downloaded -> painterResource(R.drawable.ic_download_24dp)
                    LyricsSource.File -> painterResource(R.drawable.ic_file_open_24dp)
                }
            } else {
                null
            }
        },
        enabled = enabled,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsEditorHeader(
    song: Song,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
        configuration.smallestScreenWidthDp >= 600
    ) {
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MediaImage(
                model = song,
                modifier =
                    Modifier
                        .size(148.dp)
                        .clip(MaterialTheme.shapes.medium),
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = song.title,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.displayArtistName(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isLoading) {
                LinearWavyProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaImage(
                model = song,
                modifier =
                    Modifier
                        .size(72.dp)
                        .clip(MaterialTheme.shapes.small),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.displayArtistName(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isLoading) {
                AuroraLoadingIndicator(size = 24.dp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LyricsEditorBottomBar(
    enabled: Boolean,
    downloadEnabled: Boolean,
    onSearchClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onPasteClick: () -> Unit,
    onSaveClick: () -> Unit,
    onUndoChangesClick: () -> Unit,
    onSelectAllClick: () -> Unit,
) {
    FlexibleBottomAppBar {
        IconButton(
            onClick = onSearchClick,
            enabled = enabled,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search_24dp),
                contentDescription = stringResource(R.string.search_lyrics),
            )
        }
        IconButton(
            onClick = onDownloadClick,
            enabled = enabled && downloadEnabled,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_download_24dp),
                contentDescription = stringResource(R.string.download_lyrics),
            )
        }
        FilledIconButton(
            onClick = onSaveClick,
            shapes =
                IconButtonDefaults.shapes(
                    shape = IconButtonDefaults.smallSquareShape,
                    pressedShape = IconButtonDefaults.smallPressedShape,
                ),
            enabled = enabled,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_save_24dp),
                contentDescription = stringResource(R.string.action_save),
            )
        }
        IconButton(
            onClick = onPasteClick,
            enabled = enabled,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_content_paste_24dp),
                contentDescription = stringResource(android.R.string.paste),
            )
        }
        OverflowMenu(
            enabled = enabled,
            items =
                listOf(
                    MenuItem.Button.DropDown(
                        text = stringResource(R.string.select_all_title),
                        icon = painterResource(R.drawable.ic_select_all_24dp),
                        onClick = { onSelectAllClick() },
                    ),
                    MenuItem.Button.DropDown(
                        text = stringResource(R.string.undo_changes),
                        icon = painterResource(R.drawable.ic_restart_alt_24dp),
                        dangerous = true,
                        onClick = { onUndoChangesClick() },
                    ),
                ),
        )
    }
}

@Composable
fun ColumnScope.LyricsFileNotice(
    isFileSource: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = isFileSource,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.cannot_edit_lyrics_file),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}
