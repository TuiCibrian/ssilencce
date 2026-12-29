package com.ssilencce.ui.screen.player.aurora

import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import com.ssilencce.R
import com.ssilencce.core.model.PaletteColor
import com.ssilencce.core.model.action.NowPlayingAction
import com.ssilencce.core.model.action.QuickAccessAction
import com.ssilencce.core.model.shuffle.ShuffleModeState
import com.ssilencce.core.model.theme.NowPlayingScreen
import com.ssilencce.core.model.video.SongVideoConfig
import com.ssilencce.core.model.video.SongVideoDisplayMode
import com.ssilencce.data.local.video.SongVideoStore
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.extensions.media.nowPlayingAlbumName
import com.ssilencce.extensions.media.nowPlayingTitle
import com.ssilencce.extensions.observeKeyAsState
import com.ssilencce.playback.RepeatPolicy
import com.ssilencce.playback.RepeatUiTab
import com.ssilencce.ui.component.compose.QuickAccessRow
import com.ssilencce.ui.component.compose.SeekCancelableSliderRow
import com.ssilencce.ui.component.compose.aurora.rememberAuroraMotionScale
import com.ssilencce.ui.component.compose.menu.LongPressMenuItem
import com.ssilencce.ui.component.compose.playagain.ScheduledRepeatChip
import com.ssilencce.ui.component.compose.playagain.ScheduledRepeatStepperModal
import com.ssilencce.ui.component.compose.playagain.ScheduledRepeatTarget
import com.ssilencce.ui.component.compose.rememberSeekCancelState
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import com.ssilencce.ui.component.views.MusicSlider
import com.ssilencce.ui.screen.player.PlayerGesturesController.GestureType
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.screen.player.RepeatOptionsModal
import com.ssilencce.ui.screen.player.VideoLyricsControlsBounds
import com.ssilencce.ui.screen.player.repeatIconRes
import com.ssilencce.ui.screen.player.repeatLabelRes
import com.ssilencce.ui.screen.player.video.VIDEO_CHROME_AUTO_HIDE_MS
import com.ssilencce.ui.screen.player.video.VIDEO_CHROME_FADE_MS
import com.ssilencce.ui.screen.player.video.VideoHiddenTapCatcher
import com.ssilencce.ui.screen.player.video.rememberAnimationsEnabled
import com.ssilencce.ui.screen.player.video.rememberTouchExplorationEnabled
import com.ssilencce.ui.screen.player.video.videoChromeTouchObserver
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.ANIMATE_PLAYER_CONTROL
import com.ssilencce.util.DISPLAY_ALBUM_TITLE
import com.ssilencce.util.DISPLAY_EXTRA_INFO
import com.ssilencce.util.ENABLE_SCROLLING_TEXT
import com.ssilencce.util.NOW_PLAYING_EXTRA_INFO
import com.ssilencce.util.NOW_PLAYING_QUICK_ACCESS
import com.ssilencce.util.PREFER_REMAINING_TIME
import com.ssilencce.util.Preferences
import com.ssilencce.util.SEEK_BAR_TOUCH_ONLY_ON_THUMB
import com.ssilencce.util.SONG_VIDEOS_ENABLED
import com.ssilencce.util.SONG_VIDEO_DISPLAY_MODE
import com.ssilencce.util.SQUIGGLY_SEEK_BAR
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs

@Composable
internal fun AuroraPlayerScreen(
    playerViewModel: PlayerViewModel,
    coverView: View,
    favorite: Boolean,
    lyricsVisible: Boolean,
    shown: Boolean,
    artistName: (Song) -> CharSequence,
    onAction: (NowPlayingAction) -> Unit,
    onQuickAccess: (QuickAccessAction) -> Unit,
    onSeekTo: () -> Unit,
    onEqualizer: () -> Unit,
    onDetails: () -> Unit,
    castAvailable: Boolean,
    instagramStoryAvailable: Boolean,
    hasSongVideo: (Song) -> Boolean,
    onOverflowItem: (Int) -> Unit,
    onShuffleOptions: () -> Unit,
    onExtraInfoOptions: () -> Unit,
    onGesture: (GestureType) -> Unit,
    navigationHeight: Dp,
    coverColor: PaletteColor?,
    modifier: Modifier = Modifier,
) {
    val song by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val playing by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
    val lyricsFullscreen by playerViewModel.lyricsFullscreen.collectAsStateWithLifecycle()
    val repeatSettings by playerViewModel.repeatSettingsFlow.collectAsStateWithLifecycle()
    val repeatTab by playerViewModel.repeatUiTabFlow.collectAsStateWithLifecycle()
    var showRepeatOptions by remember { mutableStateOf(false) }
    var playAgainEditTarget by remember { mutableStateOf<ScheduledRepeatTarget?>(null) }
    val shuffle by playerViewModel.shuffleModeFlow.collectAsStateWithLifecycle()
    val shuffleState by playerViewModel.shuffleStateFlow.collectAsStateWithLifecycle()
    val namedQueues by playerViewModel.namedQueuesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeNamedQueueId by playerViewModel.activeNamedQueueIdFlow.collectAsStateWithLifecycle()
    val playAgainCounts by playerViewModel.playAgainCountsFlow.collectAsStateWithLifecycle()
    val randomize = shuffleState == ShuffleModeState.Randomize
    val extraInfo by playerViewModel.extraInfoFlow.collectAsStateWithLifecycle()
    val duration by playerViewModel.durationFlow.collectAsStateWithLifecycle()
    val seekControlsAvailable = Preferences.isSeekControlsAvailable(duration)
    val context = LocalContext.current
    val preferences = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val videoDisplayModeRaw by preferences.observeKeyAsState(SONG_VIDEO_DISPLAY_MODE, "")
    val videoDisplayMode = remember(videoDisplayModeRaw) { SongVideoDisplayMode.fromPreference(videoDisplayModeRaw) }
    val songVideosEnabled by preferences.observeKeyAsState(SONG_VIDEOS_ENABLED, true)
    val videoRevision by SongVideoStore.revision.collectAsStateWithLifecycle()
    val songHasVideo =
        remember(song.id, song.data, videoRevision) {
            song != Song.emptySong && hasSongVideo(song)
        }
    val songVideoConfig =
        remember(song.id, song.data, videoRevision, context) {
            if (song.id > 0L) SongVideoStore.config(context, song.id) else SongVideoConfig.Default
        }
    val songDisplayMode =
        remember(songVideoConfig, videoDisplayMode) {
            songVideoConfig.effectiveDisplayMode(videoDisplayMode)
        }
    val songVideoOverride = remember(songVideoConfig) { songVideoConfig.requestedDisplayMode() }
    val fullscreenVideo =
        songVideosEnabled &&
            songVideoConfig.showVideo &&
            songDisplayMode == SongVideoDisplayMode.FullscreenBackground &&
            songHasVideo
    // Soft top/control-column gradients and text/icon shadows keep the chrome readable over the clip.
    val videoBackdrop = fullscreenVideo
    val scrimState = remember { SongVideoScrimState() }
    val scrimRootBounds = scrimState.rootBounds
    val scrimAnchorBounds = scrimState.anchorBounds
    val scrimMode = scrimState.mode
    LaunchedEffect(fullscreenVideo, scrimRootBounds, scrimAnchorBounds, scrimMode) {
        if (fullscreenVideo && scrimRootBounds.width > 0f && scrimAnchorBounds.width > 0f) {
            playerViewModel.setVideoLyricsControlsBounds(
                VideoLyricsControlsBounds(
                    rootWidth = scrimRootBounds.width,
                    rootHeight = scrimRootBounds.height,
                    blockLeft = scrimAnchorBounds.left - scrimRootBounds.left,
                    blockTop = scrimAnchorBounds.top - scrimRootBounds.top,
                    blockRight = scrimAnchorBounds.right - scrimRootBounds.left,
                    blockBottom = scrimAnchorBounds.bottom - scrimRootBounds.top,
                    rightColumn = scrimMode == SongVideoScrimMode.Landscape,
                ),
            )
        } else if (!fullscreenVideo) {
            playerViewModel.setVideoLyricsControlsBounds(null)
        }
    }
    val displayExtraInfo by preferences.observeKeyAsState(DISPLAY_EXTRA_INFO, Preferences.displayExtraInfo)
    val extraInfoFields by preferences.observeKeyAsState(NOW_PLAYING_EXTRA_INFO, "")
    val displayAlbumTitle by preferences.observeKeyAsState(DISPLAY_ALBUM_TITLE, Preferences.displayAlbumTitle)
    val quickAccessRaw by preferences.observeKeyAsState(NOW_PLAYING_QUICK_ACCESS, Preferences.quickAccessActionsRaw)
    val quickAccess =
        remember(quickAccessRaw) {
            QuickAccessAction
                .fromPreference(quickAccessRaw)
                // The equalizer already has a dedicated transport action in Aurora; never duplicate it.
                .filter { it != QuickAccessAction.Equalizer }
        }
    val marquee = rememberAuroraMotionScale(shown, ENABLE_SCROLLING_TEXT, preferenceDefault = false) > 0f
    LaunchedEffect(displayExtraInfo, extraInfoFields) { playerViewModel.generateExtraInfo() }
    val style = Preferences.nowPlayingScreen
    val compact = style == NowPlayingScreen.Peek || style == NowPlayingScreen.Plain
    val peek = style == NowPlayingScreen.Peek
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val backdrop = auroraBackdrop(coverColor)
    val videoTextShadow =
        remember {
            Shadow(
                color = Color.Black.copy(alpha = .9f),
                offset = Offset(0f, 2f),
                blurRadius = 6f,
            )
        }

    // Auto-hiding chrome over a fullscreen background video (option C): shown on entering and
    // on any tap/interaction, hidden after 4 s without interaction; never hidden while a menu,
    // sheet, dialog, seek drag or the lyrics navigation is open or with touch exploration on.
    val animationsEnabled = rememberAnimationsEnabled()
    val touchExplorationEnabled = rememberTouchExplorationEnabled()
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val lyricsNavigationActive by playerViewModel.videoLyricsNavigation.collectAsStateWithLifecycle()
    var videoControlsVisible by remember { mutableStateOf(true) }
    var videoChromeInteractionTick by remember { mutableIntStateOf(0) }
    var videoPointerDown by remember { mutableStateOf(false) }
    var videoSeeking by remember { mutableStateOf(false) }
    var overflowMenuExpanded by remember { mutableStateOf(false) }
    var controlsVisibleBeforeNavigation by remember { mutableStateOf(true) }
    var wasInLyricsNavigation by remember { mutableStateOf(false) }
    val currentVideoChromeInteraction by rememberUpdatedState {
        videoControlsVisible = true
        videoChromeInteractionTick += 1
    }
    DisposableEffect(playerViewModel) {
        onDispose {
            playerViewModel.setVideoChromeHidden(false)
            playerViewModel.setVideoLyricsNavigation(false)
            playerViewModel.setVideoLyricsControlsBounds(null)
        }
    }
    LaunchedEffect(fullscreenVideo, shown, song.id) {
        if (!lyricsNavigationActive) {
            videoControlsVisible = true
            videoChromeInteractionTick += 1
        }
    }
    LaunchedEffect(fullscreenVideo, videoControlsVisible) {
        playerViewModel.setVideoChromeHidden(fullscreenVideo && !videoControlsVisible)
    }
    LaunchedEffect(videoControlsVisible) {
        if (videoControlsVisible) videoPointerDown = false
    }
    LaunchedEffect(fullscreenVideo, lyricsNavigationActive) {
        if (lyricsNavigationActive) {
            if (!wasInLyricsNavigation) {
                controlsVisibleBeforeNavigation = videoControlsVisible
                wasInLyricsNavigation = true
            }
        } else if (wasInLyricsNavigation) {
            wasInLyricsNavigation = false
            if (fullscreenVideo) {
                videoControlsVisible = controlsVisibleBeforeNavigation
                videoChromeInteractionTick += 1
            }
        }
    }
    LaunchedEffect(fullscreenVideo, lyricsNavigationActive) {
        if (!fullscreenVideo) return@LaunchedEffect
        playerViewModel.videoChromeHideRequests.collect {
            if (videoControlsVisible && !lyricsNavigationActive) {
                videoControlsVisible = false
                videoChromeInteractionTick += 1
            }
        }
    }
    LaunchedEffect(fullscreenVideo) {
        if (!fullscreenVideo) return@LaunchedEffect
        playerViewModel.videoChromeInteraction.collect {
            videoControlsVisible = true
            videoChromeInteractionTick += 1
        }
    }
    val videoChromeBlocked =
        !shown ||
            !windowFocused ||
            videoSeeking ||
            videoPointerDown ||
            overflowMenuExpanded ||
            showRepeatOptions ||
            playAgainEditTarget != null ||
            lyricsNavigationActive
    val videoAutoHideActive = fullscreenVideo && !touchExplorationEnabled && !videoChromeBlocked
    LaunchedEffect(fullscreenVideo, videoAutoHideActive, videoControlsVisible, videoChromeInteractionTick, song.id) {
        if (!fullscreenVideo || !videoControlsVisible || !videoAutoHideActive) return@LaunchedEffect
        delay(VIDEO_CHROME_AUTO_HIDE_MS)
        videoControlsVisible = false
    }
    val videoChromeAlpha by animateFloatAsState(
        targetValue = if (!fullscreenVideo || (videoControlsVisible && !lyricsNavigationActive)) 1f else 0f,
        animationSpec = tween(durationMillis = if (animationsEnabled) VIDEO_CHROME_FADE_MS.toInt() else 0),
        label = "auroraVideoChromeAlpha",
    )

    val gestureCallback by rememberUpdatedState(onGesture)
    BoxWithConstraints(
        modifier
            .then(if (peek) Modifier.fillMaxWidth().heightIn(max = screenHeight) else Modifier.fillMaxSize())
            .songVideoScrimRoot(scrimState)
            .then(
                if (videoBackdrop) {
                    Modifier.songVideoBackdrop(scrimState, alpha = { videoChromeAlpha })
                } else {
                    Modifier.background(backdrop)
                },
            ).playerFlingGestures(Preferences.isSwipeAnywhere, Preferences.isSwipeUpQueue) { gesture ->
                currentVideoChromeInteraction()
                gestureCallback(gesture)
            }.videoChromeTouchObserver(
                enabled = fullscreenVideo,
                onInteraction = { currentVideoChromeInteraction() },
                onPointerPressedChanged = { videoPointerDown = it },
            ).windowInsetsPadding(if (peek) WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom) else WindowInsets.safeDrawing)
            .padding(bottom = navigationHeight),
    ) {
        val landscape = maxWidth > maxHeight
        val availableHeight = maxHeight
        if (fullscreenVideo) {
            Box(
                Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        detectTapGestures { onGesture(GestureType.Tap) }
                    },
            )
        }
        val cover: @Composable (Modifier) -> Unit = { coverModifier ->
            AndroidView(factory = { coverView }, modifier = coverModifier)
        }
        val metadata: @Composable (TextAlign) -> Unit = { align ->
            Text(
                song.nowPlayingTitle(),
                Modifier
                    .fillMaxWidth()
                    .then(if (marquee) Modifier.basicMarquee() else Modifier)
                    .semantics { heading() },
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = align,
                color = AuroraDesign.foreground,
            )
            Text(artistName(song).toString(), Modifier.fillMaxWidth().padding(top = 3.dp).then(if (marquee) Modifier.basicMarquee() else Modifier), fontSize = 15.sp, color = AuroraDesign.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = align)
            val scheduledRepeats = playAgainCounts[song.id.toString()] ?: 0
            if (scheduledRepeats > 0) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 7.dp),
                    horizontalArrangement = if (align == TextAlign.Start) Arrangement.Start else Arrangement.Center,
                ) {
                    ScheduledRepeatChip(
                        count = scheduledRepeats,
                        onLongClick = {
                            playAgainEditTarget =
                                ScheduledRepeatTarget(
                                    mediaId = song.id.toString(),
                                    title = song.nowPlayingTitle(),
                                    initialCount = scheduledRepeats,
                                )
                        },
                        onRemoveOne = { playerViewModel.removeScheduledRepeats(song.id.toString(), removeAll = false) },
                        onRemoveAll = { playerViewModel.removeScheduledRepeats(song.id.toString(), removeAll = true) },
                    )
                }
            }
            if (displayAlbumTitle && song.nowPlayingAlbumName().isNotBlank()) {
                Text(song.nowPlayingAlbumName(), Modifier.fillMaxWidth().padding(top = 2.dp).then(if (marquee) Modifier.basicMarquee() else Modifier), fontSize = 13.5.sp, color = AuroraDesign.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = align)
            }
        }
        val extras: @Composable () -> Unit = {
            if (displayExtraInfo && !extraInfo.isNullOrBlank()) {
                Text(
                    extraInfo.orEmpty(),
                    Modifier
                        .heightIn(min = 48.dp)
                        .combinedClickable(onClick = onExtraInfoOptions, onLongClick = onExtraInfoOptions)
                        .padding(top = 8.dp)
                        .then(if (marquee) Modifier.basicMarquee() else Modifier),
                    fontSize = 12.sp,
                    color = AuroraDesign.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (quickAccess.isNotEmpty()) {
                QuickAccessRow(
                    actions = quickAccess,
                    onAction = onQuickAccess,
                    modifier = Modifier.padding(top = 8.dp),
                    containerColor = AuroraDesign.glassStrong,
                    contentColor = Color.White,
                )
            }
        }
        val actionRow: @Composable () -> Unit = {
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .feedbackBottomChromeAnchor(enabled = shown && !lyricsFullscreen)
                    .padding(top = 6.dp),
            ) {
                val advancedRepeat = repeatTab == RepeatUiTab.Advanced
                // Seven 48 dp actions need 336 dp; on narrower panels the left group and the
                // repeat/shuffle group stack so no action is pushed off screen.
                val actionCount = if (advancedRepeat) 7 else 6
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    maxItemsInEachRow = if (maxWidth >= 48.dp * actionCount) Int.MAX_VALUE else 4,
                ) {
                    PlayerAction(
                        if (favorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_outline_24dp,
                        if (favorite) R.string.action_remove_from_favorites else R.string.action_add_to_favorites,
                        { onAction(NowPlayingAction.ToggleFavoriteState) },
                        tint = if (favorite) MaterialTheme.colorScheme.error else AuroraDesign.muted,
                        iconSize = 22,
                    )
                    PlayerAction(R.drawable.ic_info_24dp, R.string.action_details, onDetails, iconSize = 22)
                    PlayerAction(R.drawable.ic_playlist_add_24dp, R.string.action_add_to_playlist, { onAction(NowPlayingAction.AddToPlaylist) }, iconSize = 22)
                    Box {
                        PlayerAction(R.drawable.ic_more_vert_24dp, R.string.action_more, { overflowMenuExpanded = true }, iconSize = 22)
                        DropdownMenu(
                            expanded = overflowMenuExpanded,
                            onDismissRequest = { overflowMenuExpanded = false },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            val onItemClick: (Int) -> Unit = {
                                overflowMenuExpanded = false
                                onOverflowItem(it)
                            }
                            val overflowItem: @Composable (Int, Int, Int?, (Int) -> Unit) -> Unit =
                                { id, label, icon, onClick ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(label)) },
                                        leadingIcon =
                                            if (icon != null) {
                                                val iconRes = icon
                                                { Icon(painterResource(iconRes), null) }
                                            } else {
                                                null
                                            },
                                        onClick = { onClick(id) },
                                    )
                                }
                            if (castAvailable) {
                                overflowItem(R.id.action_cast, R.string.cast_device, R.drawable.ic_cast_24dp, onItemClick)
                            }
                            overflowItem(R.id.action_screencast, R.string.screencast_title, R.drawable.ic_screencast_24dp, onItemClick)
                            overflowItem(R.id.action_fullscreen_art, R.string.action_view_full_art, R.drawable.ic_open_in_full_24dp, onItemClick)
                            overflowItem(R.id.action_set_song_video, R.string.action_set_song_video, R.drawable.ic_song_video_24dp, onItemClick)
                            if (songHasVideo) {
                                overflowItem(R.id.action_remove_song_video, R.string.action_remove_song_video, null, onItemClick)
                                overflowItem(
                                    R.id.action_song_video_visibility,
                                    if (songVideoConfig.showVideo) {
                                        R.string.action_song_video_show_cover
                                    } else {
                                        R.string.action_song_video_show_video
                                    },
                                    null,
                                    onItemClick,
                                )
                                overflowItem(
                                    R.id.action_song_video_adjust,
                                    R.string.action_song_video_adjust,
                                    R.drawable.ic_song_video_24dp,
                                    onItemClick,
                                )
                                overflowItem(
                                    R.id.action_song_video_song_display,
                                    when (songVideoOverride) {
                                        null -> {
                                            if (videoDisplayMode == SongVideoDisplayMode.FullscreenBackground) {
                                                R.string.action_song_video_song_cover
                                            } else {
                                                R.string.action_song_video_song_fullscreen
                                            }
                                        }

                                        SongVideoDisplayMode.FullscreenBackground -> {
                                            R.string.action_song_video_song_cover
                                        }

                                        SongVideoDisplayMode.InCover -> {
                                            R.string.action_song_video_song_default
                                        }
                                    },
                                    null,
                                    onItemClick,
                                )
                            }
                            overflowItem(
                                R.id.action_song_video_display,
                                if (videoDisplayMode == SongVideoDisplayMode.FullscreenBackground) {
                                    R.string.action_song_video_display_cover
                                } else {
                                    R.string.action_song_video_display_fullscreen
                                },
                                R.drawable.ic_song_video_24dp,
                                onItemClick,
                            )
                            if (song != Song.emptySong) {
                                overflowItem(R.id.action_create_edit, R.string.edit_create_title, R.drawable.ic_edit_24dp, onItemClick)
                            }
                            overflowItem(R.id.action_background_color, R.string.background_color_title, R.drawable.ic_palette_24dp, onItemClick)
                            overflowItem(R.id.action_show_lyrics, if (lyricsVisible) R.string.action_hide_lyrics else R.string.action_show_lyrics, if (lyricsVisible) R.drawable.ic_lyrics_24dp else R.drawable.ic_lyrics_outline_24dp, onItemClick)
                            overflowItem(R.id.action_lyrics_editor, R.string.action_lyrics_editor, R.drawable.ic_edit_note_24dp, onItemClick)
                            overflowItem(R.id.action_sleep_timer, R.string.action_sleep_timer, R.drawable.ic_timer_24dp, onItemClick)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        namedQueues.firstOrNull { it.id == activeNamedQueueId }?.name
                                            ?: stringResource(R.string.queue_label),
                                    )
                                },
                                leadingIcon = { Icon(painterResource(R.drawable.ic_queue_24dp), null) },
                                onClick = {
                                    overflowMenuExpanded = false
                                    onOverflowItem(R.id.action_playing_queue)
                                },
                            )
                            overflowItem(R.id.action_seek_to, R.string.seek_to_title, R.drawable.ic_seek_time_24dp, onItemClick)
                            overflowItem(R.id.action_song_notes, R.string.action_song_notes, R.drawable.ic_edit_note_24dp, onItemClick)
                            LongPressMenuItem(
                                text = stringResource(R.string.play_again_action),
                                icon = painterResource(R.drawable.ic_play_again_24dp),
                                onLongClickLabel = stringResource(R.string.play_again_stepper_edit),
                                onClick = {
                                    overflowMenuExpanded = false
                                    onItemClick(R.id.action_play_again)
                                },
                                onLongClick = {
                                    overflowMenuExpanded = false
                                    playAgainEditTarget =
                                        ScheduledRepeatTarget(
                                            mediaId = song.id.toString(),
                                            title = song.nowPlayingTitle(),
                                            initialCount = playAgainCounts[song.id.toString()] ?: 0,
                                        )
                                },
                            )
                            overflowItem(R.id.action_pause_after_this_song, R.string.queue_action_pause_after_this_song, R.drawable.ic_pause_24dp, onItemClick)
                            overflowItem(R.id.action_load_next_and_pause, R.string.queue_action_load_next_and_pause, R.drawable.ic_next_24dp, onItemClick)
                            overflowItem(R.id.action_ab_repeat, R.string.ab_repeat, R.drawable.ic_repeat_24dp, onItemClick)
                            overflowItem(R.id.action_sound_settings, R.string.sound_settings, R.drawable.ic_volume_up_24dp, onItemClick)
                            HorizontalDivider(Modifier.padding(vertical = 4.dp), color = AuroraDesign.border)
                            overflowItem(R.id.action_go_to_album, R.string.action_go_to_album, null, onItemClick)
                            overflowItem(R.id.action_go_to_artist, R.string.action_go_to_artist, null, onItemClick)
                            overflowItem(R.id.action_go_to_genre, R.string.action_go_to_genre, null, onItemClick)
                            HorizontalDivider(Modifier.padding(vertical = 4.dp), color = AuroraDesign.border)
                            overflowItem(R.id.action_tag_editor, R.string.action_tag_editor, R.drawable.ic_edit_24dp, onItemClick)
                            overflowItem(R.id.action_web_search, R.string.web_search, R.drawable.ic_search_24dp, onItemClick)
                            overflowItem(R.id.action_share, R.string.action_share, R.drawable.ic_share_24dp, onItemClick)
                            overflowItem(R.id.action_share_now_playing, R.string.share_now_playing, R.drawable.ic_share_24dp, onItemClick)
                            if (instagramStoryAvailable) {
                                overflowItem(R.id.action_share_instagram_story, R.string.share_instagram_story, R.drawable.ic_share_24dp, onItemClick)
                            }
                            overflowItem(R.id.action_delete_from_device, R.string.action_delete_from_device, R.drawable.ic_delete_24dp, onItemClick)
                        }
                    }
                    if (advancedRepeat) {
                        PlayerAction(
                            repeatSettings.songEnd.repeatIconRes(),
                            R.string.repeat_song_end_title,
                            { showRepeatOptions = true },
                            tint =
                                if (repeatSettings.songEnd != RepeatPolicy.SongEnd.PlayNext) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    AuroraDesign.muted
                                },
                            iconSize = 24,
                            state =
                                stringResource(
                                    R.string.repeat_song_end_state,
                                    stringResource(repeatSettings.songEnd.repeatLabelRes()),
                                ),
                        )
                        PlayerAction(
                            repeatSettings.queueEnd.repeatIconRes(),
                            R.string.repeat_queue_end_title,
                            { showRepeatOptions = true },
                            tint =
                                if (repeatSettings.queueEnd == RepeatPolicy.QueueEnd.RepeatQueue) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    AuroraDesign.muted
                                },
                            iconSize = 24,
                            state =
                                stringResource(
                                    R.string.repeat_queue_end_state,
                                    stringResource(repeatSettings.queueEnd.repeatLabelRes()),
                                ),
                        )
                    } else {
                        PlayerAction(
                            repeatSettings.repeatIconRes(),
                            R.string.repeat_options_title,
                            { showRepeatOptions = true },
                            onLongClick = playerViewModel::cycleRepeatSongEnd,
                            tint = if (RepeatPolicy.isRepeatActive(repeatSettings)) MaterialTheme.colorScheme.primary else AuroraDesign.muted,
                            iconSize = 24,
                            state =
                                stringResource(
                                    R.string.repeat_options_summary,
                                    stringResource(repeatSettings.songEnd.repeatLabelRes()),
                                    stringResource(repeatSettings.queueEnd.repeatLabelRes()),
                                ),
                            longLabel = R.string.repeat_cycle_song_end,
                        )
                    }
                    PlayerAction(
                        when {
                            randomize -> R.drawable.ic_randomize_24dp
                            shuffle -> R.drawable.ic_shuffle_on_24dp
                            else -> R.drawable.ic_play_in_order_24dp
                        },
                        R.string.shuffle_mode_header,
                        onShuffleOptions,
                        tint = if (shuffle) MaterialTheme.colorScheme.primary else AuroraDesign.muted,
                        iconSize = 22,
                        state =
                            stringResource(
                                when {
                                    randomize -> R.string.randomize_on
                                    shuffle -> R.string.shuffle_on
                                    else -> R.string.shuffle_off
                                },
                            ),
                    )
                }
            }
        }
        val transport: @Composable () -> Unit = {
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                PlayerAction(R.drawable.ic_volume_up_24dp, R.string.sound_settings, { onAction(NowPlayingAction.SoundSettings) }, tint = AuroraDesign.foreground, iconSize = 24, size = AuroraDesign.floatingCircleSize)
                PlayerAction(if (style == NowPlayingScreen.M3) R.drawable.ic_previous_m3_24dp else R.drawable.ic_previous_24dp, R.string.action_previous, playerViewModel::seekToPrevious, if (seekControlsAvailable) playerViewModel::seekBack else null, tint = AuroraDesign.foreground, iconSize = 30, repeatOnHold = seekControlsAvailable, longLabel = if (seekControlsAvailable) R.string.action_seek_backward else null, size = AuroraDesign.floatingCircleSize)
                PlayPauseButton(playing, playerViewModel::togglePlayPause)
                PlayerAction(if (style == NowPlayingScreen.M3) R.drawable.ic_next_m3_24dp else R.drawable.ic_next_24dp, R.string.action_next, playerViewModel::seekToNext, if (seekControlsAvailable) playerViewModel::seekForward else null, tint = AuroraDesign.foreground, iconSize = 30, repeatOnHold = seekControlsAvailable, longLabel = if (seekControlsAvailable) R.string.action_seek_forward else null, size = AuroraDesign.floatingCircleSize)
                PlayerAction(R.drawable.ic_equalizer_24dp, R.string.equalizer_label, onEqualizer, tint = AuroraDesign.foreground, iconSize = 24, size = AuroraDesign.floatingCircleSize)
            }
        }
        val textStyle =
            if (videoBackdrop) {
                LocalTextStyle.current.copy(shadow = videoTextShadow)
            } else {
                LocalTextStyle.current
            }
        val chromeInactive = fullscreenVideo && (!videoControlsVisible || lyricsNavigationActive)
        CompositionLocalProvider(
            LocalTextStyle provides textStyle,
            LocalSongVideoBackdrop provides videoBackdrop,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = videoChromeAlpha }
                    .then(
                        if (chromeInactive) {
                            Modifier
                                .clearAndSetSemantics { }
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            awaitPointerEvent(PointerEventPass.Initial)
                                                .changes
                                                .forEach { it.consume() }
                                        }
                                    }
                                }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                if (peek) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .songVideoScrimAnchor(scrimState, SongVideoScrimMode.Peek)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp),
                    ) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            cover(Modifier.size(80.dp))
                            Column(Modifier.weight(1f)) { metadata(TextAlign.Start) }
                        }
                        extras()
                        actionRow()
                        PlayerProgress(playerViewModel, shown, playing, onSeekTo, onSeekingChanged = { videoSeeking = it })
                        transport()
                        Spacer(Modifier.height(8.dp))
                    }
                } else if (landscape) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            val side = minOf(maxWidth, maxHeight)
                            cover(Modifier.size(side))
                        }
                        Column(
                            Modifier
                                .weight(1f)
                                .songVideoScrimAnchor(scrimState, SongVideoScrimMode.Landscape)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            metadata(TextAlign.Center)
                            extras()
                            actionRow()
                            PlayerProgress(playerViewModel, shown, playing, onSeekTo, onSeekingChanged = { videoSeeking = it })
                            transport()
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            val side = minOf(maxWidth, maxHeight)
                            Box(Modifier.size(side)) {
                                cover(Modifier.fillMaxSize())
                                if (style == NowPlayingScreen.Gradient && !fullscreenVideo) {
                                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .48f)))))
                                }
                            }
                        }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = availableHeight * .62f)
                                .songVideoScrimAnchor(scrimState, SongVideoScrimMode.Portrait)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            metadata(if (compact) TextAlign.Start else TextAlign.Center)
                            extras()
                            actionRow()
                            PlayerProgress(playerViewModel, shown, playing, onSeekTo, onSeekingChanged = { videoSeeking = it })
                            transport()
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
        val hiddenVideoChrome = videoBackdrop && !videoControlsVisible && !lyricsNavigationActive
        if (hiddenVideoChrome) {
            VideoHiddenTapCatcher(
                onReveal = { currentVideoChromeInteraction() },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
    if (showRepeatOptions) {
        RepeatOptionsModal(
            state = repeatSettings,
            tab = repeatTab,
            onTabChange = playerViewModel::setRepeatUiTab,
            onPresetChange = playerViewModel::setRepeatPreset,
            onSongEndChange = playerViewModel::setRepeatSongEnd,
            onQueueEndChange = playerViewModel::setRepeatQueueEnd,
            onJumpToFirstQueueChange = playerViewModel::setRepeatJumpToFirstQueue,
            onResumeNextQueueChange = playerViewModel::setRepeatResumeNextQueue,
            onReshuffleOnRepeatChange = playerViewModel::setRepeatReshuffleOnRepeat,
            onDismissRequest = { showRepeatOptions = false },
        )
    }
    playAgainEditTarget?.let { target ->
        ScheduledRepeatStepperModal(
            target = target,
            onConfirm = { count ->
                playerViewModel.setScheduledRepeats(target.mediaId, count)
                playAgainEditTarget = null
            },
            onDismissRequest = { playAgainEditTarget = null },
        )
    }
}

@Composable
private fun PlayPauseButton(
    playing: Boolean,
    onClick: () -> Unit,
) {
    val description = stringResource(if (playing) R.string.action_pause else R.string.action_play)
    val iconShadow = LocalSongVideoBackdrop.current
    Box(
        Modifier
            .size(AuroraDesign.floatingCircleSize)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (playing) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp),
            contentDescription = null,
            modifier = Modifier.size(32.dp).then(if (iconShadow) Modifier.songVideoIconShadow() else Modifier),
            tint = Color.White,
        )
    }
}

private fun Modifier.playerFlingGestures(
    anywhere: Boolean,
    queue: Boolean,
    onGesture: (GestureType) -> Unit,
): Modifier =
    pointerInput(anywhere, queue) {
        if (!anywhere && !queue) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            var handledByChild = false
            var multiplePointers = false
            var last = down
            do {
                val event = awaitPointerEvent(PointerEventPass.Final)
                multiplePointers = multiplePointers || event.changes.size > 1
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.position != change.previousPosition && change.isConsumed) handledByChild = true
                last = change
            } while (last.pressed)
            val distance = last.position - down.position
            val elapsed = (last.uptimeMillis - down.uptimeMillis).coerceAtLeast(1)
            val threshold = viewConfiguration.touchSlop * 4
            if (!handledByChild && !multiplePointers && distance.getDistance() / elapsed * 1000 > 300.dp.toPx()) {
                when {
                    anywhere && abs(distance.x) > threshold && abs(distance.x) > abs(distance.y) -> {
                        onGesture(GestureType.Fling(if (distance.x < 0) GestureType.Fling.DIRECTION_LEFT else GestureType.Fling.DIRECTION_RIGHT))
                    }

                    queue && distance.y < -threshold && abs(distance.y) > abs(distance.x) -> {
                        onGesture(GestureType.Fling(GestureType.Fling.DIRECTION_UP))
                    }
                }
            }
        }
    }

@Composable
private fun PlayerAction(
    icon: Int,
    label: Int,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    tint: Color = AuroraDesign.muted,
    iconSize: Int = 21,
    state: String? = null,
    repeatOnHold: Boolean = false,
    longLabel: Int? = null,
    size: Dp = 48.dp,
) {
    val description = stringResource(label)
    val longDescription = longLabel?.let { stringResource(it) }
    val iconShadow = LocalSongVideoBackdrop.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var holding by remember { mutableStateOf(false) }
    val holdAction by rememberUpdatedState(onLongClick)
    LaunchedEffect(pressed, holding) {
        if (!pressed) holding = false
        if (repeatOnHold && pressed && holding) {
            while (isActive) {
                delay(250)
                holdAction?.invoke()
            }
        }
    }
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = interaction,
                role = Role.Button,
                onClick = onClick,
                onLongClickLabel = longDescription,
                onLongClick =
                    onLongClick?.let {
                        {
                            it()
                            holding = repeatOnHold && pressed
                        }
                    },
            ).semantics {
                contentDescription = description
                if (state != null) stateDescription = state
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            null,
            Modifier.size(iconSize.dp).then(if (iconShadow) Modifier.songVideoIconShadow() else Modifier),
            tint = tint,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerProgress(
    viewModel: PlayerViewModel,
    shown: Boolean,
    playing: Boolean,
    onSeekTo: () -> Unit,
    onSeekingChanged: (Boolean) -> Unit = {},
) {
    val position = if (shown) viewModel.progressFlow.collectAsStateWithLifecycle().value else viewModel.progress
    val duration by viewModel.durationFlow.collectAsStateWithLifecycle()
    val motionScale = rememberAuroraMotionScale(shown, ANIMATE_PLAYER_CONTROL)
    val context = LocalContext.current
    val preferences = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val remaining by preferences.observeKeyAsState(PREFER_REMAINING_TIME, Preferences.preferRemainingTime)
    val squiggly by preferences.observeKeyAsState(SQUIGGLY_SEEK_BAR, Preferences.squigglySeekBar)
    val thumbOnly by preferences.observeKeyAsState(SEEK_BAR_TOUCH_ONLY_ON_THUMB, Preferences.seekBarTouchOnlyOnThumb)
    var seek by remember { mutableStateOf<Float?>(null) }
    val total = duration.coerceAtLeast(1L)
    val progress = seek ?: position.coerceAtLeast(0L).toFloat().coerceAtMost(total.toFloat())
    val accentColor = MaterialTheme.colorScheme.primary
    val accentArgb = accentColor.toArgb()
    val cancelState = rememberSeekCancelState()
    SeekCancelableSliderRow(state = cancelState, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                progress.toLong().asReadableDuration(),
                Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(onClickLabel = stringResource(R.string.seek_to_title), onClick = onSeekTo)
                    .wrapContentHeight(Alignment.CenterVertically),
                fontSize = 12.sp,
                color = AuroraDesign.secondary,
            )
            if (squiggly) {
                AndroidView(factory = {
                    MusicSlider(it).apply {
                        currentColor = accentArgb
                        touchOnlyOnThumb = Preferences.seekBarTouchOnlyOnThumb
                        setListener(
                            object : MusicSlider.Listener {
                                override fun onProgressChanged(
                                    slider: MusicSlider,
                                    progress: Int,
                                    fromUser: Boolean,
                                ) {
                                    if (fromUser) seek = progress.toFloat()
                                }

                                override fun onStartTrackingTouch(slider: MusicSlider) {
                                    onSeekingChanged(true)
                                }

                                override fun onStopTrackingTouch(slider: MusicSlider) {
                                    viewModel.seekTo(slider.value.toLong())
                                    seek = null
                                    onSeekingChanged(false)
                                }

                                override fun onSeekCancelled(slider: MusicSlider) {
                                    seek = null
                                    onSeekingChanged(false)
                                }
                            },
                        )
                    }
                }, update = { slider ->
                    slider.animateSquigglyProgress = motionScale > 0f && playing
                    slider.touchOnlyOnThumb = thumbOnly
                    slider.currentColor = accentArgb
                    slider.valueTo = total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                    if (!slider.isTrackingTouch) slider.value = progress.toInt()
                }, onRelease = {
                    it.setListener(null)
                    it.animateSquigglyProgress = false
                }, modifier = Modifier.weight(1f).height(48.dp))
            } else {
                // Bounded height so the thumb-only swallow overlays resolve fillMaxHeight()
                // to the 48 dp Slider touch area even inside the unbounded scrolling column.
                BoxWithConstraints(Modifier.weight(1f).height(48.dp)) {
                    Slider(
                        value = progress,
                        onValueChange = {
                            cancelState.onSeekStarted()
                            onSeekingChanged(true)
                            seek = it
                        },
                        onValueChangeFinished = {
                            val cancelled = cancelState.consumeCancel()
                            val target = seek
                            cancelState.hide()
                            seek = null
                            if (!cancelled) {
                                viewModel.seekTo((target ?: progress).toLong())
                            }
                            onSeekingChanged(false)
                        },
                        valueRange = 0f..total.toFloat(),
                        enabled = duration > 0,
                        modifier = Modifier.fillMaxWidth(),
                        thumb = { Box(Modifier.size(17.dp).background(accentColor, CircleShape)) },
                        track = { state ->
                            Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                                drawLine(Color(0xFF181818), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 4.dp.toPx(), StrokeCap.Round)
                                drawLine(accentColor, Offset(0f, size.height / 2), Offset(size.width * (state.value / total.toFloat()).coerceIn(0f, 1f), size.height / 2), 4.dp.toPx(), StrokeCap.Round)
                            }
                        },
                    )
                    if (thumbOnly && duration > 0) {
                        val fraction = (progress / total.toFloat()).coerceIn(0f, 1f)
                        val thumbCenter = 10.dp + (maxWidth - 20.dp) * fraction
                        val gap = 22.dp
                        val noInteraction = remember { MutableInteractionSource() }
                        Box(
                            Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight()
                                .width((thumbCenter - gap).coerceAtLeast(0.dp))
                                .clearAndSetSemantics { }
                                .clickable(interactionSource = noInteraction, indication = null, onClick = {}),
                        )
                        Box(
                            Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width((maxWidth - thumbCenter - gap).coerceAtLeast(0.dp))
                                .clearAndSetSemantics { }
                                .clickable(interactionSource = noInteraction, indication = null, onClick = {}),
                        )
                    }
                }
            }
            val timeDescription = stringResource(if (remaining) R.string.aurora_remaining_time else R.string.aurora_total_time)
            val toggleDescription = stringResource(if (remaining) R.string.aurora_total_time else R.string.aurora_remaining_time)
            val timeText = (if (remaining) "−" else "") + (if (remaining) total - progress.toLong() else duration).coerceAtLeast(0L).asReadableDuration()
            Text(
                timeText,
                Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .combinedClickable(onClick = { Preferences.preferRemainingTime = !remaining }, onClickLabel = toggleDescription)
                    .semantics { contentDescription = "$timeDescription $timeText" }
                    .wrapContentHeight(Alignment.CenterVertically),
                fontSize = 12.sp,
                color = AuroraDesign.secondary,
            )
        }
    }
}
