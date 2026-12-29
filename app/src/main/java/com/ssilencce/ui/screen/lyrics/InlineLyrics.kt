package com.ssilencce.ui.screen.lyrics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import com.ssilencce.R
import com.ssilencce.core.model.lyrics.LyricsViewSettings
import com.ssilencce.core.model.player.PlayerColorScheme
import com.ssilencce.core.model.video.SongVideoDisplayMode
import com.ssilencce.data.local.video.SongVideoStore
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.isPowerSaveMode
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.extensions.observeKeyAsState
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.ObserveAsEvent
import com.ssilencce.ui.component.compose.aurora.rememberAuroraMotionScale
import com.ssilencce.ui.component.compose.decoration.FadingEdges
import com.ssilencce.ui.component.compose.lyrics.LyricsSelectionSheet
import com.ssilencce.ui.screen.edits.ImageEditorDialogFragment
import com.ssilencce.ui.screen.lyrics.ai.AiLyricsReviewHost
import com.ssilencce.ui.screen.lyrics.card.LyricCardSheet
import com.ssilencce.ui.screen.player.MIN_AB_REPEAT_RANGE_MS
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.theme.PlayerTheme
import com.ssilencce.util.ANIMATE_PLAYER_CONTROL
import com.ssilencce.util.Preferences
import com.ssilencce.util.SONG_VIDEOS_ENABLED
import com.ssilencce.util.SONG_VIDEO_DISPLAY_MODE

internal enum class InlineLyricsLayout {
    Inline,
    Fullscreen,
}

private val LongSetSaver =
    Saver<Set<Long>, LongArray>(
        save = { it.toLongArray() },
        restore = { it.toSet() },
    )

// Inactive lines are deliberately muted; the active line is full white, larger and bolder.
private const val INACTIVE_LYRIC_ALPHA = .62f
private const val LEGACY_INACTIVE_LYRIC_ALPHA = .4f

// The control row floats on the screen's top-right corner (hosted by the player/fullscreen
// surface); the lyrics content keeps this clearance so the first line never runs under it.
private val LYRICS_CONTENT_TOP_PADDING = 72.dp

/**
 * Inline lyrics layer shown over the player's own backdrop. It owns the selection sheet and the
 * lyrics overflow actions that need selection state; the screen-corner top controls and their
 * source/translation dialogs live in [LyricsTopControls].
 */
@Composable
internal fun InlineLyricsLayer(
    lyricsViewModel: LyricsViewModel,
    playerViewModel: PlayerViewModel,
    layout: InlineLyricsLayout,
    settings: LyricsViewSettings,
    contentColor: Color,
    isPowerSaveMode: Boolean,
    animateDecorations: Boolean,
    inactiveTextAlpha: Float,
    onEditClick: (Song) -> Unit,
    onSyncClick: (Song) -> Unit,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = TextAlign.Center,
    videoLyrics: Boolean = false,
    videoControlsHidden: Boolean = false,
    videoApplyWindowInsets: Boolean = true,
    videoBottomInset: Dp = 0.dp,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val uiState by lyricsViewModel.lyricsUiState.collectAsStateWithLifecycle()
    val song by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
    val translationDocument by lyricsViewModel.translationDocument.collectAsStateWithLifecycle()
    val translationLanguage by lyricsViewModel.translationLanguage.collectAsStateWithLifecycle()
    val lyricsFullscreen by playerViewModel.lyricsFullscreen.collectAsStateWithLifecycle()

    ObserveAsEvent(lyricsViewModel.profileMessage) { messageRes ->
        context.showToast(messageRes)
    }

    ObserveAsEvent(lyricsViewModel.translationMessage) { messageRes ->
        context.showToast(messageRes)
    }

    ObserveAsEvent(lyricsViewModel.aiLyricsMessage) { messageRes ->
        context.showToast(messageRes)
    }

    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedLineIds by rememberSaveable(stateSaver = LongSetSaver) { mutableStateOf(emptySet<Long>()) }
    var showSelectionSheet by rememberSaveable { mutableStateOf(false) }
    var showRepeatPage by rememberSaveable { mutableStateOf(false) }
    var showTranslationEditor by rememberSaveable { mutableStateOf(false) }
    var cardLines by remember { mutableStateOf<List<String>?>(null) }

    val abRepeat by playerViewModel.abRepeat.collectAsStateWithLifecycle()
    val abRepeatStart by playerViewModel.abRepeatStart.collectAsStateWithLifecycle()
    val selectableLines = remember(uiState) { uiState.selectableLines() }
    val originalLines = remember(uiState) { uiState.originalLines() }
    val translationLines =
        remember(uiState, translationDocument, translationLanguage) {
            translationDocument
                ?.takeIf { it.language == translationLanguage && it.songId == uiState.id }
                ?.resolvedTranslations(originalLines)
                .orEmpty()
        }

    val lyricsOffset = (uiState as? LyricsUiState.Synced)?.syncedLyrics?.offset ?: 0L
    val selectedLinesInOrder = selectableLines.filter { it.id in selectedLineIds }
    val repeatStartMs = selectedLinesInOrder.firstOrNull()?.startMs?.let { (it - lyricsOffset).coerceAtLeast(0L) }
    val repeatEndMs = selectedLinesInOrder.lastOrNull()?.endMs?.let { (it - lyricsOffset).coerceAtLeast(0L) }
    val canRepeatSelection =
        repeatStartMs != null &&
            repeatEndMs != null &&
            repeatEndMs - repeatStartMs >= MIN_AB_REPEAT_RANGE_MS
    val canSetRepeatEnd =
        abRepeatStart?.let { start ->
            repeatEndMs != null && repeatEndMs - start >= MIN_AB_REPEAT_RANGE_MS
        } == true
    val plainLyrics = uiState is LyricsUiState.Plain

    LaunchedEffect(uiState) {
        selectionMode = false
        selectedLineIds = emptySet()
        showSelectionSheet = false
        showRepeatPage = false
        cardLines = null
    }

    // The "Select lyrics" action lives on the screen-corner row outside this layer. Only the
    // layer that matches the active layout reacts, so an inactive copy never opens its sheet.
    LaunchedEffect(lyricsViewModel, layout) {
        lyricsViewModel.lineSelectionRequests.collect {
            val isActiveLayout =
                (layout == InlineLyricsLayout.Fullscreen) == playerViewModel.isLyricsFullscreen
            if (isActiveLayout) {
                selectedLineIds = emptySet()
                selectionMode = true
                showRepeatPage = false
                showSelectionSheet = true
            }
        }
    }

    fun closeSelectionSheet() {
        showSelectionSheet = false
        showRepeatPage = false
    }

    fun toggleLine(lineId: Long) {
        val updated = if (lineId in selectedLineIds) selectedLineIds - lineId else selectedLineIds + lineId
        selectedLineIds = updated
        if (updated.isEmpty()) {
            selectionMode = false
            closeSelectionSheet()
        } else {
            selectionMode = true
        }
    }

    fun enterSelection(
        lineId: Long,
        openSheet: Boolean,
    ) {
        if (lineId !in selectedLineIds) {
            selectedLineIds = selectedLineIds + lineId
        }
        selectionMode = true
        if (openSheet) {
            showRepeatPage = false
            showSelectionSheet = true
        }
    }

    fun clearSelection() {
        selectedLineIds = emptySet()
        selectionMode = false
        closeSelectionSheet()
    }

    // Back leaves line selection first; the player panel itself is only left on a later back.
    BackHandler(enabled = selectionMode) {
        clearSelection()
    }

    fun selectedLyricsText(): String? =
        selectableLines
            .filter { it.id in selectedLineIds }
            .joinToString("\n") { it.text }
            .takeIf { it.isNotBlank() }

    val lyricsLabel = stringResource(R.string.lyrics)
    val shareChooserTitle = stringResource(R.string.action_share)

    fun copySelection() {
        val text = selectedLyricsText() ?: return
        context
            .getSystemService<ClipboardManager>()
            ?.setPrimaryClip(ClipData.newPlainText(lyricsLabel, text))
        context.showToast(R.string.lyrics_copied_to_clipboard)
        clearSelection()
    }

    fun shareSelection() {
        val text = selectedLyricsText() ?: return
        val subject =
            if (song == Song.emptySong) {
                lyricsLabel
            } else {
                "${song.title} - ${song.artistName}"
            }
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                putExtra(Intent.EXTRA_SUBJECT, subject)
            }
        runCatching {
            context.startActivity(Intent.createChooser(intent, shareChooserTitle))
        }
        clearSelection()
    }

    fun setFavoriteLine() {
        val text = selectedLyricsText() ?: return
        lyricsViewModel.setFavoriteLyricLine(song, text)
        clearSelection()
    }

    val fullscreen = layout == InlineLyricsLayout.Fullscreen
    val lyricsContentPadding =
        if (fullscreen) {
            PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = LYRICS_CONTENT_TOP_PADDING,
                bottom = 8.dp,
            )
        } else {
            PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = LYRICS_CONTENT_TOP_PADDING,
                bottom = 56.dp,
            )
        }
    val lyricsFadingEdges =
        if (fullscreen) {
            FadingEdges(top = 64.dp, bottom = 32.dp)
        } else {
            FadingEdges(top = 64.dp, bottom = 48.dp)
        }
    val onSeekToLyric: (Long) -> Unit = { position ->
        playerViewModel.seekTo(position)
        if (settings.resumeOnSeek) {
            playerViewModel.play()
        }
    }
    Box(modifier) {
        if (videoLyrics) {
            VideoOverlayLyrics(
                playerViewModel = playerViewModel,
                lyricsViewModel = lyricsViewModel,
                uiState = uiState,
                settings = settings,
                translations = translationLines,
                isPlaying = isPlaying,
                isPowerSaveMode = isPowerSaveMode,
                animateDecorations = animateDecorations,
                controlsHidden = videoControlsHidden,
                selectionMode = selectionMode,
                selectedLineIds = selectedLineIds,
                onLineLongPress = { line -> enterSelection(line.id, openSheet = true) },
                onLineSelectionToggle = { line -> toggleLine(line.id) },
                onPlainLineLongClick = { lineId -> enterSelection(lineId, openSheet = true) },
                onPlainLineSelectionToggle = { lineId -> toggleLine(lineId) },
                onSeekTo = onSeekToLyric,
                onEditClick = onEditClick,
                onSyncClick = onSyncClick,
                modifier = Modifier.fillMaxSize(),
                applyWindowInsets = videoApplyWindowInsets,
                bottomInset = videoBottomInset,
                onUserInteraction = { playerViewModel.noteVideoChromeInteraction() },
            )
        } else {
            InlineLyricsContent(
                lyricsViewModel = lyricsViewModel,
                song = song,
                playerViewModel = playerViewModel,
                uiState = uiState,
                settings = settings,
                contentPadding = lyricsContentPadding,
                fadingEdges = lyricsFadingEdges,
                contentColor = contentColor,
                textAlign = textAlign,
                isPlaying = isPlaying,
                isPowerSaveMode = isPowerSaveMode,
                animateDecorations = animateDecorations,
                inactiveTextAlpha = inactiveTextAlpha,
                showTranslation = settings.showTranslation,
                translations = translationLines,
                selectionMode = selectionMode,
                selectedLineIds = selectedLineIds,
                onLineLongPress = { line -> enterSelection(line.id, openSheet = true) },
                onLineSelectionToggle = { line -> toggleLine(line.id) },
                onPlainLineLongClick = { lineId -> enterSelection(lineId, openSheet = true) },
                onPlainLineSelectionToggle = { lineId -> toggleLine(lineId) },
                onSeekTo = onSeekToLyric,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    if (selectionMode && showSelectionSheet) {
        val rangeStart = repeatStartMs
        val rangeEnd = repeatEndMs
        LyricsSelectionSheet(
            selectedCount = selectedLineIds.size,
            showRepeatPage = showRepeatPage,
            plainLyrics = plainLyrics,
            canRepeatSelection = canRepeatSelection,
            canSetRepeatStart = rangeStart != null,
            canSetRepeatEnd = canSetRepeatEnd,
            abRepeatActive = abRepeat != null,
            hasSong = song != Song.emptySong,
            canTranslate = originalLines.any { it.isNotBlank() },
            onDismissRequest = {
                closeSelectionSheet()
                if (selectedLineIds.isEmpty()) selectionMode = false
            },
            onCloseSelection = { clearSelection() },
            onSelectAll = { selectedLineIds = selectableLines.map { it.id }.toSet() },
            onShowRepeatPage = { showRepeatPage = it },
            onSetFavoriteLine = { setFavoriteLine() },
            onShareAsCard = {
                cardLines = selectedLinesInOrder.map { it.text }.takeIf { it.isNotEmpty() }
                closeSelectionSheet()
            },
            onCreateEdit = {
                closeSelectionSheet()
                context.findFragmentActivity()?.supportFragmentManager?.let { fragmentManager ->
                    ImageEditorDialogFragment.show(
                        fragmentManager = fragmentManager,
                        song = song,
                        allLines = selectableLines.map { it.text },
                        selectedLines = selectedLinesInOrder.map { it.text },
                        lineStarts = selectableLines.lineStartsOrNull(),
                    )
                }
            },
            onCopy = { copySelection() },
            onShare = { shareSelection() },
            onTranslate = {
                clearSelection()
                showTranslationEditor = true
            },
            onEditLyrics = {
                clearSelection()
                onEditClick(song)
            },
            onSync = {
                clearSelection()
                onSyncClick(song)
            },
            onRepeatSelectedLines = {
                if (rangeStart != null && rangeEnd != null && canRepeatSelection) {
                    playerViewModel.setAbRepeat(rangeStart, rangeEnd)
                    context.showToast(
                        resources.getString(
                            R.string.ab_repeat_range_set,
                            rangeStart.asReadableDuration(),
                            rangeEnd.asReadableDuration(),
                        ),
                    )
                    clearSelection()
                }
            },
            onSetA = {
                if (rangeStart != null) {
                    playerViewModel.setAbRepeatStart(rangeStart)
                    context.showToast(
                        resources.getString(R.string.ab_repeat_point_a_set, rangeStart.asReadableDuration()),
                    )
                }
            },
            onSetB = {
                if (rangeEnd != null) {
                    if (playerViewModel.setAbRepeatEnd(rangeEnd)) {
                        val start = abRepeatStart ?: rangeStart
                        if (start != null) {
                            context.showToast(
                                resources.getString(
                                    R.string.ab_repeat_range_set,
                                    start.asReadableDuration(),
                                    rangeEnd.asReadableDuration(),
                                ),
                            )
                        }
                        clearSelection()
                    } else {
                        context.showToast(R.string.ab_repeat_too_close)
                    }
                }
            },
            onClearAbRepeat = {
                playerViewModel.clearAbRepeat()
                context.showToast(R.string.ab_repeat_cleared)
                clearSelection()
            },
        )
    }

    cardLines?.let { selectedLines ->
        LyricCardSheet(
            song = song,
            lines = selectedLines,
            onDismiss = { cardLines = null },
        )
    }

    LyricsTranslationEditorHost(
        lyricsViewModel = lyricsViewModel,
        song = song,
        originalLines = originalLines,
        visible = showTranslationEditor,
        onDismiss = { showTranslationEditor = false },
    )

    if ((layout == InlineLyricsLayout.Fullscreen) == lyricsFullscreen) {
        AiLyricsReviewHost(
            lyricsViewModel = lyricsViewModel,
            song = song,
        )
    }
}

/**
 * Compact lyrics shown in the cover area of the Now Playing screen.
 */
@Composable
fun CoverLyricsScreen(
    lyricsViewModel: LyricsViewModel,
    playerViewModel: PlayerViewModel,
    onEditClick: (Song) -> Unit,
    onSyncClick: (Song) -> Unit,
    modifier: Modifier = Modifier,
    contentVisible: Boolean = true,
) {
    val context = LocalContext.current
    val isPowerSaveMode = context.isPowerSaveMode()
    val fullscreen by playerViewModel.lyricsFullscreen.collectAsStateWithLifecycle()
    val visible = contentVisible && !fullscreen
    val animateDecorations =
        !Preferences.isAuroraAppearance ||
            rememberAuroraMotionScale(visible, ANIMATE_PLAYER_CONTROL) > 0f

    val lyricsViewSettings by lyricsViewModel.playerLyricsViewSettings.collectAsState()
    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsState(
        initial = PlayerColorScheme.themeColorScheme(context),
    )
    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val videoRevision by SongVideoStore.revision.collectAsStateWithLifecycle()
    val preferences = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val displayModeRaw by preferences.observeKeyAsState(SONG_VIDEO_DISPLAY_MODE, "")
    val songVideosEnabled by preferences.observeKeyAsState(SONG_VIDEOS_ENABLED, true)
    // Legacy themes switch inline lyrics to white over the dark video scrim, matching fullscreen
    // lyrics so active lines and muted lines stay WCAG AA over arbitrary video frames.
    val fullscreenVideoLyrics =
        remember(currentSong.id, currentSong.data, videoRevision, displayModeRaw, songVideosEnabled, context) {
            songVideosEnabled &&
                currentSong.id > 0L &&
                SongVideoStore.isFullscreenVideoActive(
                    context,
                    currentSong.id,
                    SongVideoDisplayMode.fromPreference(displayModeRaw),
                )
        }
    val whiteLyrics = Preferences.isAuroraAppearance || fullscreenVideoLyrics

    PlayerTheme(playerColorScheme) {
        // Over a fullscreen background video the video lyrics are hosted full-screen by
        // AbsPlayerFragment's over-video lyrics overlay so reading/karaoke/navigation fill the
        // whole player instead of only the cover area. Non-video inline lyrics stay here.
        if (!fullscreenVideoLyrics) {
            InlineLyricsLayer(
                lyricsViewModel = lyricsViewModel,
                playerViewModel = playerViewModel,
                layout = InlineLyricsLayout.Inline,
                settings = lyricsViewSettings,
                contentColor = if (whiteLyrics) Color.White else MaterialTheme.colorScheme.onSurface,
                isPowerSaveMode = isPowerSaveMode,
                animateDecorations = animateDecorations,
                inactiveTextAlpha =
                    if (whiteLyrics) {
                        INACTIVE_LYRIC_ALPHA
                    } else {
                        LEGACY_INACTIVE_LYRIC_ALPHA
                    },
                onEditClick = onEditClick,
                onSyncClick = onSyncClick,
                modifier = modifier.fillMaxSize(),
            )
        }
    }
}

private fun Context.findFragmentActivity(): FragmentActivity? {
    var current: Context? = this
    while (current != null) {
        if (current is FragmentActivity) return current
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}
