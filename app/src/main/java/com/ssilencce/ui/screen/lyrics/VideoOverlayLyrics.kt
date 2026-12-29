package com.ssilencce.ui.screen.lyrics

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import com.ssilencce.R
import com.ssilencce.core.model.action.QuickAccessAction
import com.ssilencce.core.model.lyrics.LyricsViewSettings
import com.ssilencce.core.model.lyrics.LyricsViewState
import com.ssilencce.core.model.theme.NowPlayingScreen
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.lyrics.SyncedLyrics
import com.ssilencce.extensions.media.nowPlayingTitle
import com.ssilencce.extensions.observeKeyAsState
import com.ssilencce.ui.component.compose.AnimatedEqBars
import com.ssilencce.ui.component.compose.aurora.rememberAuroraMotionScale
import com.ssilencce.ui.component.compose.lyrics.lyricsSelectionHighlight
import com.ssilencce.ui.component.compose.lyrics.rememberLyricsSelectionColor
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.screen.player.VideoLyricsControlsBounds
import com.ssilencce.ui.screen.player.aurora.songVideoIconShadow
import com.ssilencce.ui.screen.player.video.VideoPlaybackToggleButton
import com.ssilencce.ui.screen.player.video.VideoThinSeekBar
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.ANIMATE_PLAYER_CONTROL
import com.ssilencce.util.NOW_PLAYING_QUICK_ACCESS
import com.ssilencce.util.Preferences
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private val ONE_LINE_CURRENT_SIZE = 30.sp
private val NAV_CURRENT_SIZE = 26.sp
private val NAV_SIDE_SIZE = 17.sp
private val ONE_LINE_TRANSLATION_SIZE = 16.sp
private val NAV_TRANSLATION_SIZE = 14.sp
private val NAV_SIDE_ALPHA = .86f
private val NAV_FAR_ALPHA = .70f
private const val VIDEO_TIGHT_SHADOW_ALPHA = .80f
private const val VIDEO_WIDE_SHADOW_ALPHA = .65f
private const val NAV_SECONDARY_TIGHT_SHADOW_ALPHA = .95f
private const val NAV_SECONDARY_WIDE_SHADOW_ALPHA = .82f
private val PLAIN_READING_SIZE = 20.sp
private val PLAIN_ALPHA = .88f
private val LYRIC_TAP_MIN_HEIGHT = 160.dp
private val HIDDEN_VIDEO_BAR_RESERVED_HEIGHT = 50.dp
private val LYRIC_HORIZONTAL_PADDING = 24.dp
private val LYRIC_POSITION_DURATION_MS = 250
private val NAVIGATION_TOP_GAP = 8.dp
private val NAVIGATION_TOP_FADE_HEIGHT = 32.dp

private data class VideoLyricsLabels(
    val openNavigation: String,
    val navigationState: String,
    val backToCurrent: String,
    val closeNavigation: String,
)

private data class VideoLyricShadows(
    val tight: Shadow,
    val wide: Shadow,
)

internal data class VideoLyricsTopLayout(
    val topClearance: Dp,
    val applyWindowInsets: Boolean,
)

private data class VideoLyricsPlacement(
    val leftPx: Float,
    val topPx: Float,
    val blockWidthDp: Dp,
    val maxHeightDp: Dp,
    val tapLeftPx: Float,
    val tapTopPx: Float,
    val tapWidthDp: Dp,
    val tapHeightDp: Dp,
)

@Composable
internal fun rememberVideoLyricsTopLayout(): VideoLyricsTopLayout {
    val context = LocalContext.current
    val preferences = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val quickAccessRaw by preferences.observeKeyAsState(NOW_PLAYING_QUICK_ACCESS, Preferences.quickAccessActionsRaw)
    val aurora = Preferences.isAuroraAppearance
    val screen = Preferences.nowPlayingScreen
    val hasQuickAccess = !aurora && QuickAccessAction.fromPreference(quickAccessRaw).isNotEmpty()
    val legacyTopToolbar =
        !aurora &&
            (
                screen == NowPlayingScreen.M3 ||
                    screen == NowPlayingScreen.Expressive ||
                    screen == NowPlayingScreen.FullCover ||
                    screen == NowPlayingScreen.Peek
            )
    val topClearance =
        when {
            legacyTopToolbar && hasQuickAccess -> 65.dp
            legacyTopToolbar -> 57.dp
            hasQuickAccess -> 65.dp
            else -> 1.dp
        }
    val rootHandlesInsets =
        !aurora &&
            screen != NowPlayingScreen.Gradient &&
            screen != NowPlayingScreen.FullCover
    return remember(topClearance, rootHandlesInsets) {
        VideoLyricsTopLayout(
            topClearance = topClearance,
            applyWindowInsets = !rootHandlesInsets,
        )
    }
}

internal fun LyricsUiState.hasDisplayableLyrics(): Boolean =
    when (this) {
        is LyricsUiState.Synced -> syncedLyrics.lines.any { it.content.content.isNotBlank() }
        is LyricsUiState.Plain -> lyrics.lines().any { it.isNotBlank() }
        else -> false
    }

@Composable
internal fun VideoLyricsVisibilityButton(
    showLyrics: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(if (showLyrics) R.string.action_show_lyrics else R.string.action_hide_lyrics)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier =
            modifier
                .size(AuroraDesign.floatingCircleSize)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = description,
                    onClick = onClick,
                ).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (showLyrics) R.drawable.ic_lyrics_outline_24dp else R.drawable.ic_lyrics_24dp),
            contentDescription = null,
            modifier = Modifier.size(26.dp).songVideoIconShadow(),
            tint = Color.White,
        )
    }
}

/**
 * Lyrics drawn over an active Fullscreen background song video.
 *
 * One-line mode always shows only the current synced line (30sp ExtraBold white, -0.01em) plus
 * its translation when enabled, positioned in the measured free band above the visible player
 * controls (centered on screen while the chrome is auto-hidden) with a stronger double shadow.
 * Tapping the lyric or its full-width reserved area opens Navigation mode (full list, blurred
 * video, shared top-right lyrics controls without the fullscreen button, bottom play/pause +
 * title + thin progress, "Back to current line" pill). Blank active lines and the intro draw
 * nothing. Plain lyrics keep their scrollable block with the same shadow and placement.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun VideoOverlayLyrics(
    playerViewModel: PlayerViewModel,
    lyricsViewModel: LyricsViewModel,
    uiState: LyricsUiState,
    settings: LyricsViewSettings,
    translations: List<String?>,
    isPlaying: Boolean,
    isPowerSaveMode: Boolean,
    animateDecorations: Boolean,
    controlsHidden: Boolean,
    selectionMode: Boolean,
    selectedLineIds: Set<Long>,
    onLineLongPress: (SyncedLyrics.Line) -> Unit,
    onLineSelectionToggle: (SyncedLyrics.Line) -> Unit,
    onPlainLineLongClick: (Long) -> Unit,
    onPlainLineSelectionToggle: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    onEditClick: (Song) -> Unit,
    onSyncClick: (Song) -> Unit,
    modifier: Modifier = Modifier,
    applyWindowInsets: Boolean = true,
    bottomInset: Dp = 0.dp,
    onUserInteraction: () -> Unit = {},
) {
    val labels =
        VideoLyricsLabels(
            openNavigation = stringResource(R.string.lyrics_video_navigation_open),
            navigationState = stringResource(R.string.lyrics_video_navigation_state),
            backToCurrent = stringResource(R.string.lyrics_video_back_to_current),
            closeNavigation = stringResource(R.string.lyrics_video_close_navigation),
        )
    val topLayout = rememberVideoLyricsTopLayout()
    var navigation by rememberSaveable { mutableStateOf(false) }
    val hasLineLyrics = uiState.hasDisplayableLyrics()

    LaunchedEffect(uiState.id) {
        navigation = false
    }
    LaunchedEffect(hasLineLyrics) {
        if (!hasLineLyrics) navigation = false
    }
    LaunchedEffect(selectionMode) {
        if (selectionMode && hasLineLyrics) navigation = true
    }
    LaunchedEffect(navigation, hasLineLyrics) {
        playerViewModel.setVideoLyricsNavigation(navigation && hasLineLyrics)
    }
    DisposableEffect(playerViewModel) {
        onDispose { playerViewModel.setVideoLyricsNavigation(false) }
    }
    BackHandler(enabled = navigation && !selectionMode) {
        navigation = false
    }

    val insetModifier =
        if (applyWindowInsets) {
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = bottomInset)
        } else {
            Modifier.padding(bottom = bottomInset)
        }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val rootWidthPx = constraints.maxWidth.toFloat()
        val rootHeightPx = constraints.maxHeight.toFloat()
        val controlsBounds by playerViewModel.videoLyricsControlsBounds.collectAsStateWithLifecycle()
        when (uiState) {
            is LyricsUiState.Synced -> {
                if (!hasLineLyrics) {
                    VideoLyricsStatusPill(
                        uiState = LyricsUiState.Empty(uiState.id),
                        isPlaying = isPlaying,
                        animateDecorations = animateDecorations,
                        modifier = Modifier.fillMaxSize().then(insetModifier),
                    )
                } else {
                    SyncedVideoLyrics(
                        playerViewModel = playerViewModel,
                        lyricsViewModel = lyricsViewModel,
                        uiState = uiState,
                        settings = settings,
                        translations = translations,
                        isPlaying = isPlaying,
                        isPowerSaveMode = isPowerSaveMode,
                        animateDecorations = animateDecorations,
                        controlsHidden = controlsHidden,
                        controlsBounds = controlsBounds,
                        topLayout = topLayout,
                        rootWidthPx = rootWidthPx,
                        rootHeightPx = rootHeightPx,
                        navigation = navigation,
                        selectionMode = selectionMode,
                        selectedLineIds = selectedLineIds,
                        labels = labels,
                        onLineLongPress = onLineLongPress,
                        onLineSelectionToggle = onLineSelectionToggle,
                        onSeekTo = onSeekTo,
                        onEditClick = onEditClick,
                        onSyncClick = onSyncClick,
                        onEnterNavigation = { navigation = true },
                        onCloseNavigation = { navigation = false },
                        onUserInteraction = onUserInteraction,
                        insetModifier = insetModifier,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            is LyricsUiState.Plain -> {
                PlainVideoLyrics(
                    playerViewModel = playerViewModel,
                    lyricsViewModel = lyricsViewModel,
                    uiState = uiState,
                    settings = settings,
                    translations = translations,
                    isPlaying = isPlaying,
                    controlsHidden = controlsHidden,
                    controlsBounds = controlsBounds,
                    topLayout = topLayout,
                    rootWidthPx = rootWidthPx,
                    rootHeightPx = rootHeightPx,
                    navigation = navigation,
                    selectionMode = selectionMode,
                    selectedLineIds = selectedLineIds,
                    labels = labels,
                    onEnterNavigation = { navigation = true },
                    onCloseNavigation = { navigation = false },
                    onPlainLineLongClick = onPlainLineLongClick,
                    onPlainLineSelectionToggle = onPlainLineSelectionToggle,
                    onEditClick = onEditClick,
                    onSyncClick = onSyncClick,
                    onUserInteraction = onUserInteraction,
                    insetModifier = insetModifier,
                    bottomInset = bottomInset,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> {
                VideoLyricsStatusPill(
                    uiState = uiState,
                    isPlaying = isPlaying,
                    animateDecorations = animateDecorations,
                    modifier = Modifier.fillMaxSize().then(insetModifier),
                )
            }
        }
    }
}

@Composable
private fun SyncedVideoLyrics(
    playerViewModel: PlayerViewModel,
    lyricsViewModel: LyricsViewModel,
    uiState: LyricsUiState.Synced,
    settings: LyricsViewSettings,
    translations: List<String?>,
    isPlaying: Boolean,
    isPowerSaveMode: Boolean,
    animateDecorations: Boolean,
    controlsHidden: Boolean,
    controlsBounds: VideoLyricsControlsBounds?,
    topLayout: VideoLyricsTopLayout,
    rootWidthPx: Float,
    rootHeightPx: Float,
    navigation: Boolean,
    selectionMode: Boolean,
    selectedLineIds: Set<Long>,
    labels: VideoLyricsLabels,
    onLineLongPress: (SyncedLyrics.Line) -> Unit,
    onLineSelectionToggle: (SyncedLyrics.Line) -> Unit,
    onSeekTo: (Long) -> Unit,
    onEditClick: (Song) -> Unit,
    onSyncClick: (Song) -> Unit,
    onEnterNavigation: () -> Unit,
    onCloseNavigation: () -> Unit,
    onUserInteraction: () -> Unit,
    insetModifier: Modifier,
    modifier: Modifier,
) {
    val lines = uiState.syncedLyrics.lines
    val lyricsViewState = remember(uiState.syncedLyrics) { LyricsViewState(uiState.syncedLyrics) }
    val playerPosition by playerViewModel.progressFlow.collectAsStateWithLifecycle()
    val playbackSpeed by playerViewModel.playbackSpeed.collectAsStateWithLifecycle()
    val smoothProgress by rememberSmoothPlaybackPosition(
        playerPosition = playerPosition,
        playbackSpeed = playbackSpeed,
        isPlaying = isPlaying && animateDecorations && !isPowerSaveMode,
    )
    LaunchedEffect(playerPosition, lyricsViewState) {
        lyricsViewState.updatePosition(smoothProgress)
    }
    val rawCurrentIndex = lyricsViewState.currentLineIndex
    val anchorIndex = anchorLineIndex(lines, rawCurrentIndex)
    val shadows = rememberVideoLyricsShadows()
    if (navigation) {
        SyncedNavigationLyrics(
            playerViewModel = playerViewModel,
            lyricsViewModel = lyricsViewModel,
            lines = lines,
            offset = uiState.syncedLyrics.offset,
            anchorIndex = anchorIndex,
            settings = settings,
            translations = translations,
            isPlaying = isPlaying,
            motionEnabled = rememberAuroraMotionScale(true, ANIMATE_PLAYER_CONTROL) > 0f,
            selectionMode = selectionMode,
            selectedLineIds = selectedLineIds,
            labels = labels,
            shadows = shadows,
            topLayout = topLayout,
            onLineLongPress = onLineLongPress,
            onLineSelectionToggle = onLineSelectionToggle,
            onSeekTo = onSeekTo,
            onEditClick = onEditClick,
            onSyncClick = onSyncClick,
            onCloseNavigation = onCloseNavigation,
            onUserInteraction = onUserInteraction,
            insetModifier = insetModifier,
            modifier = modifier,
        )
    } else {
        val currentLine = lines.getOrNull(rawCurrentIndex)?.takeIf { it.content.content.isNotBlank() }
        val currentText = currentLine?.content?.content.orEmpty()
        val translation =
            if (currentLine != null && settings.showTranslation) {
                translations.getOrNull(rawCurrentIndex)?.takeIf { it.isNotBlank() }
                    ?: currentLine.translation?.content?.takeIf { it.isNotBlank() }
            } else {
                null
            }
        val announcement =
            if (currentText.isBlank()) {
                null
            } else if (translation.isNullOrBlank()) {
                currentText
            } else {
                "$currentText. $translation"
            }
        SyncedOneLineLyrics(
            text = currentText,
            translation = translation,
            announcement = announcement,
            controlsHidden = controlsHidden,
            controlsBounds = controlsBounds,
            topLayout = topLayout,
            rootWidthPx = rootWidthPx,
            rootHeightPx = rootHeightPx,
            labels = labels,
            shadows = shadows,
            onEnterNavigation = onEnterNavigation,
            modifier = modifier,
        )
    }
}

@Composable
private fun SyncedOneLineLyrics(
    text: String,
    translation: String?,
    announcement: String?,
    controlsHidden: Boolean,
    controlsBounds: VideoLyricsControlsBounds?,
    topLayout: VideoLyricsTopLayout,
    rootWidthPx: Float,
    rootHeightPx: Float,
    labels: VideoLyricsLabels,
    shadows: VideoLyricShadows,
    onEnterNavigation: () -> Unit,
    modifier: Modifier,
) {
    var blockHeightPx by remember { mutableFloatStateOf(0f) }
    val placement =
        rememberVideoLyricsPlacement(
            rootWidthPx = rootWidthPx,
            rootHeightPx = rootHeightPx,
            blockHeightPx = blockHeightPx,
            controlsHidden = controlsHidden,
            controlsBounds = controlsBounds,
            topLayout = topLayout,
            limitMaxHeightWhenHidden = false,
        )
    val density = LocalDensity.current
    val interaction = remember { MutableInteractionSource() }
    Box(modifier) {
        Box(
            modifier =
                Modifier
                    .offset { IntOffset(placement.leftPx.roundToInt(), placement.topPx.roundToInt()) }
                    .width(placement.blockWidthDp)
                    .heightIn(max = placement.maxHeightDp)
                    .onSizeChanged { blockHeightPx = it.height.toFloat() }
                    .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = LYRIC_HORIZONTAL_PADDING),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (text.isNotBlank()) {
                    VideoLyricLine(
                        text = text,
                        fontSize = ONE_LINE_CURRENT_SIZE,
                        fontWeight = FontWeight.ExtraBold,
                        alpha = 1f,
                        shadows = shadows,
                        maxLines = 4,
                    )
                }
                if (!translation.isNullOrBlank()) {
                    VideoLyricLine(
                        text = translation,
                        fontSize = ONE_LINE_TRANSLATION_SIZE,
                        fontWeight = FontWeight.SemiBold,
                        alpha = .82f,
                        shadows = shadows,
                        maxLines = 3,
                    )
                }
            }
        }
        Box(
            modifier =
                Modifier
                    .offset { IntOffset(placement.tapLeftPx.roundToInt(), placement.tapTopPx.roundToInt()) }
                    .width(placement.tapWidthDp)
                    .height(placement.tapHeightDp)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClickLabel = labels.openNavigation,
                        role = Role.Button,
                        onClick = onEnterNavigation,
                    ).clearAndSetSemantics {
                        if (announcement != null) {
                            contentDescription = announcement
                            liveRegion = LiveRegionMode.Polite
                        }
                        role = Role.Button
                        onClick(label = labels.openNavigation) {
                            onEnterNavigation()
                            true
                        }
                    },
        )
    }
}

@Composable
private fun rememberVideoLyricsPlacement(
    rootWidthPx: Float,
    rootHeightPx: Float,
    blockHeightPx: Float,
    controlsHidden: Boolean,
    controlsBounds: VideoLyricsControlsBounds?,
    topLayout: VideoLyricsTopLayout,
    limitMaxHeightWhenHidden: Boolean,
    bottomInsetPx: Float = 0f,
): VideoLyricsPlacement {
    val density = LocalDensity.current
    val motionScale = rememberAuroraMotionScale(true, ANIMATE_PLAYER_CONTROL)
    val motionDuration =
        if (motionScale > 0f) {
            (LYRIC_POSITION_DURATION_MS * motionScale).roundToInt().coerceAtLeast(1)
        } else {
            0
        }
    val hiddenFraction by animateFloatAsState(
        targetValue = if (controlsHidden) 1f else 0f,
        animationSpec = tween(durationMillis = motionDuration),
        label = "videoLyricsChromePosition",
    )
    val rightColumn =
        controlsBounds?.rightColumn == true &&
            controlsBounds.blockLeft > rootWidthPx * 0.2f
    val plainLyrics = limitMaxHeightWhenHidden
    val safeDrawingPadding =
        if (topLayout.applyWindowInsets) {
            WindowInsets.safeDrawing.asPaddingValues()
        } else {
            null
        }
    val safeTopPx =
        with(density) { safeDrawingPadding?.calculateTopPadding()?.toPx() ?: 0f }
    val safeBottomPx =
        with(density) { safeDrawingPadding?.calculateBottomPadding()?.toPx() ?: 0f }
    val bottomSystemPx = bottomInsetPx + safeBottomPx
    val hiddenBarHeightPx = with(density) { HIDDEN_VIDEO_BAR_RESERVED_HEIGHT.toPx() }
    val topButtonBottomPx =
        safeTopPx +
            with(density) {
                topLayout.topClearance.toPx() +
                    AuroraDesign.floatingCircleSize.toPx() +
                    8.dp.toPx()
            }
    val minTapHeightPx = with(density) { LYRIC_TAP_MIN_HEIGHT.toPx() }
    val freeWidthPx =
        if (rightColumn) {
            controlsBounds!!.blockLeft.coerceIn(0f, rootWidthPx)
        } else {
            rootWidthPx
        }
    val freeBottomPx =
        if (rightColumn) {
            rootHeightPx
        } else {
            controlsBounds?.blockTop?.takeIf { it > 0f }?.coerceIn(0f, rootHeightPx) ?: rootHeightPx
        }
    val blockWidthPx =
        (if (rightColumn) freeWidthPx else rootWidthPx).coerceAtLeast(1f)
    val blockWidthDp = with(density) { blockWidthPx.toDp() }
    val visibleAllowedTopPx = if (rightColumn) 0f else topButtonBottomPx
    val visibleAllowedBottomPx =
        when {
            rightColumn && plainLyrics -> (rootHeightPx - bottomSystemPx).coerceAtLeast(0f)
            rightColumn -> rootHeightPx
            else -> freeBottomPx
        }
    val rawVisibleHeightPx = visibleAllowedBottomPx - visibleAllowedTopPx
    // Never collapse a real control overlap into a 1 px band: drop the decorative top
    // clearance first, keeping the lyric readable in the free area.
    val effectiveVisibleTopPx =
        if (rawVisibleHeightPx < minTapHeightPx) 0f else visibleAllowedTopPx
    val visibleAllowedHeightPx = (visibleAllowedBottomPx - effectiveVisibleTopPx).coerceAtLeast(1f)
    val desiredVisibleCenterYPx =
        when {
            rightColumn && plainLyrics -> visibleAllowedBottomPx / 2f
            rightColumn -> rootHeightPx / 2f
            else -> freeBottomPx / 2f
        }
    val visibleMinTopPx = effectiveVisibleTopPx
    val visibleMaxTopPx = (visibleAllowedBottomPx - blockHeightPx).coerceAtLeast(visibleMinTopPx)
    val visibleTopPx = (desiredVisibleCenterYPx - blockHeightPx / 2f).coerceIn(visibleMinTopPx, visibleMaxTopPx)
    val visibleCenterXPx = if (rightColumn) freeWidthPx / 2f else rootWidthPx / 2f
    val visibleLeftPx = (visibleCenterXPx - blockWidthPx / 2f).coerceAtLeast(0f)
    val hiddenAreaTopPx = safeTopPx
    val hiddenAreaBottomPx =
        (rootHeightPx - bottomSystemPx - hiddenBarHeightPx).coerceAtLeast(hiddenAreaTopPx + 1f)
    val hiddenAreaHeightPx = hiddenAreaBottomPx - hiddenAreaTopPx
    val hiddenTopPx =
        if (plainLyrics) {
            hiddenAreaTopPx + ((hiddenAreaHeightPx - blockHeightPx) / 2f).coerceAtLeast(0f)
        } else {
            ((rootHeightPx - blockHeightPx) / 2f).coerceAtLeast(0f)
        }
    val hiddenLeftPx = ((rootWidthPx - blockWidthPx) / 2f).coerceAtLeast(0f)
    val topPx = visibleTopPx + (hiddenTopPx - visibleTopPx) * hiddenFraction
    val leftPx = visibleLeftPx + (hiddenLeftPx - visibleLeftPx) * hiddenFraction
    val maxHeightPx =
        when {
            plainLyrics && controlsHidden -> hiddenAreaHeightPx.coerceAtLeast(minTapHeightPx)
            plainLyrics -> visibleAllowedHeightPx.coerceAtLeast(minTapHeightPx)
            else -> visibleAllowedHeightPx
        }
    val finalCenterY = topPx + blockHeightPx / 2f
    val tapHeightPx = max(blockHeightPx, minTapHeightPx)
    val tapTopPx = finalCenterY - tapHeightPx / 2f
    val confineTap = rightColumn && controlsBounds.freeAreaOnly
    val tapLeftPx = if (confineTap) leftPx else 0f
    val tapWidthPx = if (confineTap) blockWidthPx else rootWidthPx
    return VideoLyricsPlacement(
        leftPx = leftPx,
        topPx = topPx,
        blockWidthDp = blockWidthDp,
        maxHeightDp = with(density) { maxHeightPx.toDp() },
        tapLeftPx = tapLeftPx,
        tapTopPx = tapTopPx,
        tapWidthDp = with(density) { tapWidthPx.toDp() },
        tapHeightDp = with(density) { tapHeightPx.toDp() },
    )
}

@Composable
private fun SyncedNavigationLyrics(
    playerViewModel: PlayerViewModel,
    lyricsViewModel: LyricsViewModel,
    lines: List<SyncedLyrics.Line>,
    offset: Long,
    anchorIndex: Int,
    settings: LyricsViewSettings,
    translations: List<String?>,
    isPlaying: Boolean,
    motionEnabled: Boolean,
    selectionMode: Boolean,
    selectedLineIds: Set<Long>,
    labels: VideoLyricsLabels,
    shadows: VideoLyricShadows,
    topLayout: VideoLyricsTopLayout,
    onLineLongPress: (SyncedLyrics.Line) -> Unit,
    onLineSelectionToggle: (SyncedLyrics.Line) -> Unit,
    onSeekTo: (Long) -> Unit,
    onEditClick: (Song) -> Unit,
    onSyncClick: (Song) -> Unit,
    onCloseNavigation: () -> Unit,
    onUserInteraction: () -> Unit,
    insetModifier: Modifier,
    modifier: Modifier,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val selectionColor = rememberLyricsSelectionColor()
    // Non-current Navigation lines keep a stronger local shadow over bright video.
    val secondaryShadows =
        rememberVideoLyricsShadows(
            tightAlpha = NAV_SECONDARY_TIGHT_SHADOW_ALPHA,
            wideAlpha = NAV_SECONDARY_WIDE_SHADOW_ALPHA,
        )
    val density = LocalDensity.current
    val navTopPadding = videoNavigationListTopPadding(topLayout)
    var followCurrent by remember { mutableStateOf(true) }
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragged) {
        if (dragged) followCurrent = false
    }
    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .semantics { stateDescription = labels.navigationState },
        contentAlignment = Alignment.Center,
    ) {
        val centerOffset = (maxHeight * .38f).coerceAtLeast(64.dp)
        val anchorOffsetPx =
            with(density) { (centerOffset - navTopPadding).coerceAtLeast(0.dp).roundToPx() }
        val bottomBarHeight = 72.dp
        LaunchedEffect(anchorIndex, followCurrent) {
            if (followCurrent) {
                val itemIndex = anchorIndex + 1
                if (motionEnabled) {
                    listState.animateScrollToItem(itemIndex, -anchorOffsetPx)
                } else {
                    listState.scrollToItem(itemIndex, -anchorOffsetPx)
                }
            }
        }
        val activeLineVisible by remember(anchorIndex, listState) {
            derivedStateOf {
                val info = listState.layoutInfo
                val item =
                    info.visibleItemsInfo.firstOrNull { it.index == anchorIndex + 1 }
                        ?: return@derivedStateOf false
                item.offset >= info.viewportStartOffset && item.offset + item.size <= info.viewportEndOffset
            }
        }
        val scrolledAway by remember(activeLineVisible, listState) {
            derivedStateOf { !activeLineVisible && !listState.isScrollInProgress && !followCurrent }
        }
        val backToCurrent: () -> Unit = {
            onUserInteraction()
            followCurrent = true
            scope.launch {
                val itemIndex = anchorIndex + 1
                if (motionEnabled) {
                    listState.animateScrollToItem(itemIndex, -anchorOffsetPx)
                } else {
                    listState.scrollToItem(itemIndex, -anchorOffsetPx)
                }
            }
        }
        VideoNavigationLayout(
            playerViewModel = playerViewModel,
            lyricsViewModel = lyricsViewModel,
            isPlaying = isPlaying,
            labels = labels,
            shadows = shadows,
            topLayout = topLayout,
            onClose = onCloseNavigation,
            onEditClick = onEditClick,
            onSyncClick = onSyncClick,
            onUserInteraction = onUserInteraction,
            showBackToCurrent = scrolledAway,
            onBackToCurrent = backToCurrent,
            insetModifier = insetModifier,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().videoNavigationListFade(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "video_lyrics_nav_top_spacer") {
                    Spacer(Modifier.height(centerOffset))
                }
                itemsIndexed(lines, key = { _, line -> line.id }) { index, line ->
                    if (line.content.content.isNotBlank()) {
                        val distance = abs(index - anchorIndex)
                        val isCurrent = index == anchorIndex
                        val alpha =
                            when {
                                isCurrent -> 1f
                                distance == 1 -> NAV_SIDE_ALPHA
                                else -> NAV_FAR_ALPHA
                            }
                        val fontSize = if (isCurrent) NAV_CURRENT_SIZE else NAV_SIDE_SIZE
                        val fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold
                        val lineShadows = if (isCurrent) shadows else secondaryShadows
                        val isSelected = selectionMode && line.id in selectedLineIds
                        val translation =
                            if (settings.showTranslation) {
                                translations.getOrNull(index)?.takeIf { it.isNotBlank() }
                                    ?: line.translation?.content?.takeIf { it.isNotBlank() }
                            } else {
                                null
                            }
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .lyricsSelectionHighlight(isSelected, selectionColor)
                                    .combinedClickable(
                                        onClick = {
                                            onUserInteraction()
                                            if (selectionMode) {
                                                onLineSelectionToggle(line)
                                            } else {
                                                onSeekTo((line.start - offset).coerceAtLeast(0L))
                                            }
                                        },
                                        onLongClick = {
                                            onUserInteraction()
                                            if (!line.isEmpty) onLineLongPress(line)
                                        },
                                    ).padding(horizontal = 24.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            VideoLyricLine(
                                text = line.content.content,
                                fontSize = fontSize,
                                fontWeight = fontWeight,
                                alpha = alpha,
                                shadows = lineShadows,
                                shadowAlpha = if (isCurrent) alpha else 1f,
                            )
                            if (!translation.isNullOrBlank()) {
                                val translationAlpha = alpha * .8f
                                VideoLyricLine(
                                    text = translation,
                                    fontSize = NAV_TRANSLATION_SIZE,
                                    fontWeight = FontWeight.SemiBold,
                                    alpha = translationAlpha,
                                    shadows = lineShadows,
                                    modifier = Modifier.padding(top = 2.dp),
                                    shadowAlpha = if (isCurrent) translationAlpha else 1f,
                                )
                            }
                        }
                    }
                }
                item(key = "video_lyrics_nav_bottom_spacer") {
                    Spacer(Modifier.height(centerOffset + bottomBarHeight))
                }
            }
        }
    }
}

@Composable
private fun PlainVideoLyrics(
    playerViewModel: PlayerViewModel,
    lyricsViewModel: LyricsViewModel,
    uiState: LyricsUiState.Plain,
    settings: LyricsViewSettings,
    translations: List<String?>,
    isPlaying: Boolean,
    controlsHidden: Boolean,
    controlsBounds: VideoLyricsControlsBounds?,
    topLayout: VideoLyricsTopLayout,
    rootWidthPx: Float,
    rootHeightPx: Float,
    bottomInset: Dp,
    navigation: Boolean,
    selectionMode: Boolean,
    selectedLineIds: Set<Long>,
    labels: VideoLyricsLabels,
    onEnterNavigation: () -> Unit,
    onCloseNavigation: () -> Unit,
    onPlainLineLongClick: (Long) -> Unit,
    onPlainLineSelectionToggle: (Long) -> Unit,
    onEditClick: (Song) -> Unit,
    onSyncClick: (Song) -> Unit,
    onUserInteraction: () -> Unit,
    insetModifier: Modifier,
    modifier: Modifier,
) {
    val rawLines = remember(uiState.lyrics) { uiState.lyrics.lines() }
    if (rawLines.none { it.isNotBlank() }) {
        VideoLyricsStatusPill(
            uiState = LyricsUiState.Empty(uiState.id),
            isPlaying = isPlaying,
            animateDecorations = false,
            modifier = modifier.then(insetModifier),
        )
        return
    }
    val shadows = rememberVideoLyricsShadows()
    if (navigation) {
        val listState = rememberLazyListState()
        val selectionColor = rememberLyricsSelectionColor()
        VideoNavigationLayout(
            playerViewModel = playerViewModel,
            lyricsViewModel = lyricsViewModel,
            isPlaying = isPlaying,
            labels = labels,
            shadows = shadows,
            topLayout = topLayout,
            onClose = onCloseNavigation,
            onEditClick = onEditClick,
            onSyncClick = onSyncClick,
            onUserInteraction = onUserInteraction,
            showBackToCurrent = false,
            onBackToCurrent = {},
            insetModifier = insetModifier,
            modifier = modifier,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().videoNavigationListFade(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "video_plain_lyrics_nav_top_spacer") {
                    Spacer(Modifier.height((64.dp - videoNavigationListTopPadding(topLayout)).coerceAtLeast(0.dp)))
                }
                itemsIndexed(rawLines) { index, line ->
                    if (line.isNotBlank()) {
                        val lineId = index.toLong()
                        val isSelected = selectionMode && lineId in selectedLineIds
                        val translation =
                            if (settings.showTranslation) {
                                translations.getOrNull(index)?.takeIf { it.isNotBlank() }
                            } else {
                                null
                            }
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .lyricsSelectionHighlight(isSelected, selectionColor)
                                    .combinedClickable(
                                        onClick = {
                                            onUserInteraction()
                                            if (selectionMode) onPlainLineSelectionToggle(lineId)
                                        },
                                        onLongClick = {
                                            onUserInteraction()
                                            onPlainLineLongClick(lineId)
                                        },
                                    ).padding(horizontal = 24.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            VideoLyricLine(
                                text = line.trim(),
                                fontSize = PLAIN_READING_SIZE,
                                fontWeight = FontWeight.SemiBold,
                                alpha = PLAIN_ALPHA,
                                shadows = shadows,
                            )
                            if (!translation.isNullOrBlank()) {
                                VideoLyricLine(
                                    text = translation,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    alpha = .65f,
                                    shadows = shadows,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
                item(key = "video_plain_lyrics_nav_bottom_spacer") { Spacer(Modifier.height(120.dp)) }
            }
        }
    } else {
        val scrollState = rememberScrollState()
        var blockHeightPx by remember { mutableFloatStateOf(0f) }
        val density = LocalDensity.current
        val placement =
            rememberVideoLyricsPlacement(
                rootWidthPx = rootWidthPx,
                rootHeightPx = rootHeightPx,
                blockHeightPx = blockHeightPx,
                controlsHidden = controlsHidden,
                controlsBounds = controlsBounds,
                topLayout = topLayout,
                limitMaxHeightWhenHidden = true,
                bottomInsetPx = with(density) { bottomInset.toPx() },
            )
        val announcement = remember(rawLines) { rawLines.filter { it.isNotBlank() }.take(4).joinToString(" ") }
        Box(modifier) {
            Box(
                modifier =
                    Modifier
                        .offset { IntOffset(placement.leftPx.roundToInt(), placement.topPx.roundToInt()) }
                        .width(placement.blockWidthDp)
                        .heightIn(min = LYRIC_TAP_MIN_HEIGHT, max = placement.maxHeightDp)
                        .clipToBounds()
                        .pointerInput(Unit) {
                            detectTapGestures { onEnterNavigation() }
                        }.semantics {
                            if (announcement.isNotBlank()) contentDescription = announcement
                            role = Role.Button
                            onClick(label = labels.openNavigation) {
                                onEnterNavigation()
                                true
                            }
                        }.onSizeChanged { blockHeightPx = it.height.toFloat() },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    rawLines.forEachIndexed { index, line ->
                        if (line.isNotBlank()) {
                            val translation =
                                if (settings.showTranslation) {
                                    translations.getOrNull(index)?.takeIf { it.isNotBlank() }
                                } else {
                                    null
                                }
                            VideoLyricLine(
                                text = line.trim(),
                                fontSize = PLAIN_READING_SIZE,
                                fontWeight = FontWeight.SemiBold,
                                alpha = PLAIN_ALPHA,
                                shadows = shadows,
                            )
                            if (!translation.isNullOrBlank()) {
                                VideoLyricLine(
                                    text = translation,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    alpha = .65f,
                                    shadows = shadows,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoNavigationLayout(
    playerViewModel: PlayerViewModel,
    lyricsViewModel: LyricsViewModel,
    isPlaying: Boolean,
    labels: VideoLyricsLabels,
    shadows: VideoLyricShadows,
    topLayout: VideoLyricsTopLayout,
    onClose: () -> Unit,
    onEditClick: (Song) -> Unit,
    onSyncClick: (Song) -> Unit,
    onUserInteraction: () -> Unit,
    showBackToCurrent: Boolean,
    onBackToCurrent: () -> Unit,
    insetModifier: Modifier,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress by playerViewModel.progressFlow.collectAsStateWithLifecycle()
    val duration by playerViewModel.durationFlow.collectAsStateWithLifecycle()
    val song by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val title = song.nowPlayingTitle()
    Box(modifier.fillMaxSize()) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        val brush =
                            Brush.radialGradient(
                                colorStops =
                                    arrayOf(
                                        0f to Color.Black.copy(alpha = .10f),
                                        .55f to Color.Black.copy(alpha = .14f),
                                        1f to Color.Black.copy(alpha = .28f),
                                    ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = maxOf(size.width, size.height) * .62f,
                            )
                        drawRect(brush)
                    },
            )
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(120.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = .42f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(180.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black.copy(alpha = .58f),
                    ),
                ),
        )
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            event.changes.forEach { it.consume() }
                        }
                    }
                },
        )
        Box(Modifier.fillMaxSize().then(insetModifier)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = videoNavigationListTopPadding(topLayout), bottom = 52.dp),
            ) {
                content()
            }
            if (showBackToCurrent) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 76.dp)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = .55f))
                            .clickable(role = Role.Button) {
                                onBackToCurrent()
                            }.padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labels.backToCurrent,
                        color = Color.White,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(shadow = shadows.tight),
                    )
                }
            }
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                Column(Modifier.fillMaxWidth()) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VideoPlaybackToggleButton(
                                isPlaying = isPlaying,
                                onClick = {
                                    onUserInteraction()
                                    playerViewModel.togglePlayPause()
                                },
                            )
                            Text(
                                text = title,
                                modifier = Modifier.weight(1f).padding(start = 4.dp, end = 12.dp),
                                color = Color.White,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(shadow = shadows.tight),
                            )
                        }
                    }
                    Spacer(Modifier.fillMaxWidth().height(2.dp))
                }
                VideoThinSeekBar(
                    progress = progress.coerceAtLeast(0L),
                    duration = duration.coerceAtLeast(0L),
                    onSeek = playerViewModel::seekTo,
                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                )
            }
        }
        LyricsTopControls(
            lyricsViewModel = lyricsViewModel,
            playerViewModel = playerViewModel,
            layout = InlineLyricsLayout.Inline,
            onEditClick = onEditClick,
            onSyncClick = onSyncClick,
            onToggleFullscreen = {},
            onClose = onClose,
            overVideo = true,
            iconShadow = true,
            showFullscreenButton = false,
            closeContentDescriptionRes = R.string.lyrics_video_close_navigation,
            onInteraction = {},
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .lyricsTopControlsInsets(
                        topInset = topLayout.topClearance,
                        applyWindowInsets = topLayout.applyWindowInsets,
                    ),
        )
    }
}

@Composable
private fun VideoLyricLine(
    text: String,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    alpha: Float,
    shadows: VideoLyricShadows,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    shadowAlpha: Float = alpha,
) {
    val baseStyle =
        TextStyle(
            color = Color.White.copy(alpha = alpha),
            fontSize = fontSize,
            lineHeight = fontSize * 1.25f,
            fontWeight = fontWeight,
            letterSpacing = (-0.01).em,
            textAlign = TextAlign.Center,
        )
    // Translucency goes into the text and shadow colors: a graphicsLayer alpha would clip the
    // 26 dp wide shadow to the layer bounds on every translucent line. `shadowAlpha` keeps the
    // full-strength local shadow on dimmed non-current Navigation lines.
    val wideShadow = shadows.wide.copy(color = shadows.wide.color.copy(alpha = shadows.wide.color.alpha * shadowAlpha))
    val tightShadow = shadows.tight.copy(color = shadows.tight.color.copy(alpha = shadows.tight.color.alpha * shadowAlpha))
    Box(modifier) {
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth(),
            style = baseStyle.copy(shadow = wideShadow),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth(),
            style = baseStyle.copy(shadow = tightShadow),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VideoLyricsStatusPill(
    uiState: LyricsUiState,
    isPlaying: Boolean,
    animateDecorations: Boolean,
    modifier: Modifier = Modifier,
) {
    val shadows = rememberVideoLyricsShadows()
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (uiState) {
            is LyricsUiState.Loading -> {
                if (animateDecorations) {
                    CircularWavyProgressIndicator(color = Color.White)
                } else {
                    Text(
                        text = stringResource(R.string.lyrics_loading),
                        color = Color.White,
                        fontSize = 15.sp,
                        style = TextStyle(shadow = shadows.tight),
                    )
                }
            }

            is LyricsUiState.Instrumental -> {
                AnimatedEqBars(
                    color = Color.White,
                    isPlaying = isPlaying,
                    barCount = 5,
                    animate = animateDecorations,
                    modifier = Modifier.size(48.dp),
                )
            }

            else -> {
                Text(
                    text = stringResource(R.string.no_lyrics_found),
                    color = Color.White,
                    fontSize = 15.sp,
                    style = TextStyle(shadow = shadows.tight),
                )
            }
        }
    }
}

@Composable
private fun rememberVideoLyricsShadows(
    tightAlpha: Float = VIDEO_TIGHT_SHADOW_ALPHA,
    wideAlpha: Float = VIDEO_WIDE_SHADOW_ALPHA,
): VideoLyricShadows {
    val density = LocalDensity.current
    return remember(density, tightAlpha, wideAlpha) {
        val tight =
            Shadow(
                color = Color.Black.copy(alpha = tightAlpha),
                offset = Offset(0f, with(density) { 1.5.dp.toPx() }),
                blurRadius = with(density) { 4.dp.toPx() },
            )
        val wide =
            Shadow(
                color = Color.Black.copy(alpha = wideAlpha),
                offset = Offset(0f, with(density) { 2.5.dp.toPx() }),
                blurRadius = with(density) { 26.dp.toPx() },
            )
        VideoLyricShadows(tight = tight, wide = wide)
    }
}

private fun videoNavigationListTopPadding(topLayout: VideoLyricsTopLayout): Dp = topLayout.topClearance + AuroraDesign.floatingCircleSize + NAVIGATION_TOP_GAP

private fun Modifier.videoNavigationListFade(): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(
                brush =
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black),
                        startY = 0f,
                        endY = NAVIGATION_TOP_FADE_HEIGHT.toPx(),
                    ),
                blendMode = BlendMode.DstIn,
            )
        }

private fun anchorLineIndex(
    lines: List<SyncedLyrics.Line>,
    currentIndex: Int,
): Int {
    if (lines.isEmpty()) return 0
    if (currentIndex in lines.indices && lines[currentIndex].content.content.isNotBlank()) {
        return currentIndex
    }
    val safe = currentIndex.coerceIn(0, lines.lastIndex)
    for (index in safe downTo 0) {
        if (lines[index].content.content.isNotBlank()) return index
    }
    for (index in safe until lines.size) {
        if (lines[index].content.content.isNotBlank()) return index
    }
    return safe
}
