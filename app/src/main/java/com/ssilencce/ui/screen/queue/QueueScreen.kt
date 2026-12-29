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

package com.ssilencce.ui.screen.queue

import android.annotation.SuppressLint
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.withoutVisualEffect
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TonalToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import com.ssilencce.R
import com.ssilencce.core.model.action.QueueClearingBehavior
import com.ssilencce.core.model.shuffle.ShuffleModeState
import com.ssilencce.data.local.repository.QueueNamePolicy
import com.ssilencce.data.local.room.NamedQueueSummary
import com.ssilencce.data.model.NamedQueueBrowser
import com.ssilencce.data.model.QueueSong
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.extensions.media.displayAlbumName
import com.ssilencce.extensions.media.displayArtistName
import com.ssilencce.extensions.media.displayTitle
import com.ssilencce.extensions.media.nowPlayingArtistName
import com.ssilencce.extensions.media.nowPlayingTitle
import com.ssilencce.extensions.media.songCountStr
import com.ssilencce.extensions.media.songInfo
import com.ssilencce.extensions.media.songsDurationStr
import com.ssilencce.extensions.observeKeyAsState
import com.ssilencce.extensions.showToast
import com.ssilencce.extensions.utilities.buildInfoString
import com.ssilencce.playback.QueueBatchMovePolicy
import com.ssilencce.playback.QueueReshufflePolicy
import com.ssilencce.playback.RepeatPolicy
import com.ssilencce.ui.component.base.AbsSlidingMusicPanelActivity
import com.ssilencce.ui.component.compose.AnimatedEqBars
import com.ssilencce.ui.component.compose.AuroraEmptyState
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.MediaImage
import com.ssilencce.ui.component.compose.ObserveAsEvent
import com.ssilencce.ui.component.compose.QuickSearchBar
import com.ssilencce.ui.component.compose.SmallHeader
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraSheet
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.ui.component.compose.container.ConfirmModal
import com.ssilencce.ui.component.compose.container.InputModal
import com.ssilencce.ui.component.compose.floatingChromeBottomPadding
import com.ssilencce.ui.component.compose.floatingChromeStackOffset
import com.ssilencce.ui.component.compose.menu.LongPressMenuItem
import com.ssilencce.ui.component.compose.menu.MenuDefaults
import com.ssilencce.ui.component.compose.menu.MenuItem
import com.ssilencce.ui.component.compose.menu.OverflowMenu
import com.ssilencce.ui.component.compose.playagain.ScheduledRepeatBadge
import com.ssilencce.ui.component.compose.playagain.ScheduledRepeatBadgeSize
import com.ssilencce.ui.component.compose.playagain.ScheduledRepeatStepperModal
import com.ssilencce.ui.component.compose.playagain.ScheduledRepeatTarget
import com.ssilencce.ui.component.compose.searchPillChromeOffset
import com.ssilencce.ui.component.feedback.AuroraSnackbarHost
import com.ssilencce.ui.component.feedback.FeedbackChromeAnchors
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.screen.player.QUEUE_DEBOUNCE
import com.ssilencce.ui.screen.player.RepeatModeIcon
import com.ssilencce.ui.screen.player.RepeatOptionsModal
import com.ssilencce.ui.screen.player.repeatIconRes
import com.ssilencce.ui.screen.player.repeatLabelRes
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.ui.theme.auroraContentSwapTween
import com.ssilencce.util.ACTIVE_NAMED_QUEUE_ID
import com.ssilencce.util.LOCKED_QUEUE
import com.ssilencce.util.Preferences
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import my.nanihadesuka.compose.LazyColumnScrollbar
import my.nanihadesuka.compose.ScrollbarSettings
import org.koin.compose.viewmodel.koinActivityViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import sh.calvin.reorderable.rememberScroller
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

// Aurora queue captions render over the moving ribbon; the shared muted and
// secondary tokens miss 4.5:1 on its worst crest. Queue-scoped grays keep the
// hierarchy (artist brighter than album) without touching AuroraDesign, the
// same approach as the tab-label fix.
private val AuroraQueueCaptionColor = Color(0xFFD0D0D0)
private val AuroraQueueArtistColor = Color(0xFFDCDCDC)
private val QueueCompactRowHeight = 28.dp
private val QueueListTopPadding = 8.dp
private const val QUEUE_COMPACT_ANIM_MS = 180L
private const val QUEUE_DROP_REVEAL_DELAY_MS = 220L
private const val QUEUE_DROP_REVEAL_ORDER_WAIT_MS = 1200L

private data class ViewedQueueRows(
    val songs: List<QueueSong>,
    val indexByKey: Map<Pair<Long, Int>, Int>,
    val resumeIndex: Int,
)

/**
 * Current block-drag callbacks read by the stable list-level pointer detector. The detector runs
 * in a `pointerInput` remembered on the `LazyColumn` (never on a disposable row), so every value it
 * needs comes from the latest composition through [rememberUpdatedState] instead of a stale
 * closure captured when the gesture began.
 */
private class QueueBlockDragHost(
    val handleKeyAt: (windowPoint: Offset) -> Pair<Long, Int>?,
    val onStart: (key: Pair<Long, Int>, pointerY: Float, downY: Float) -> Boolean,
    val onDrag: (dragAmount: Offset, pointerY: Float) -> Unit,
    val onEnd: (pointerY: Float) -> Unit,
    val onCancel: () -> Unit,
)

/**
 * Visual order held by the queue while a drag is in progress or after a drop.
 *
 * Equality is identity on purpose: two identical songs can be swapped without changing [Song]
 * equality, but their row keys moved and the list still has to be laid out again. Remember keys
 * compare with equals, so a plain [List] snapshot would keep the previous indexed rows and the
 * reorderable library would wait for a layout that never arrives. Deriving the visible list from
 * this single snapshot keeps the preview order and its row identities in one place.
 */
private class ReorderPreview(
    songs: List<QueueSong>,
) : List<QueueSong> by songs

private tailrec fun Context.findSlidingMusicPanelActivity(): AbsSlidingMusicPanelActivity? =
    when (this) {
        is AbsSlidingMusicPanelActivity -> this
        is ContextWrapper -> baseContext.findSlidingMusicPanelActivity()
        else -> null
    }

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(
    onAddToPlaylistClick: (List<Song>) -> Unit,
    onDeleteSongClick: (Song) -> Unit,
    onShareClick: (Song) -> Unit,
    onDetailsClick: (Song) -> Unit,
    initialQueueId: String? = null,
    playerViewModel: PlayerViewModel = koinActivityViewModel(),
    contentVisible: Boolean = true,
    onCloseClick: (() -> Unit)? = null,
    scrollToCurrentTrack: SharedFlow<Unit>? = null,
    followShellChrome: Boolean = true,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val rootView = LocalView.current.rootView
    var queueBottomWindow by remember { mutableFloatStateOf(0f) }
    val hapticFeedback = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
    val coroutineScope = rememberCoroutineScope()

    val themeColors = MaterialTheme.colorScheme
    val aurora = Preferences.isAuroraAppearance
    val bottomPadding = floatingChromeBottomPadding()
    // nav-shell makes navigationHeightWithInsets snapshot-state backed; the shell pill reads the
    // frame-synchronised IME height in the layout phase (see searchPillChromeOffset), while a
    // dialog-hosted legacy queue keeps its own window tween.
    val panelActivity = remember(context) { context.findSlidingMusicPanelActivity() }
    val navigationBottom =
        with(LocalDensity.current) {
            (panelActivity?.navigationHeightWithInsets ?: 0).toDp()
        }
    // The queue renders both as an edge-to-edge destination and inside a resizing bottom sheet.
    // The window that owns the field reports the IME inset; when the sheet window resizes, this
    // is zero and the pinned field already sits at the resized content bottom.
    val imeBottom = with(density) { WindowInsets.ime.getBottom(this).toDp() }
    val imeVisible = imeBottom > 0.dp
    // Only the dialog-hosted path uses this tween now; the shell destination pins the pill from
    // the same frame value as the mini-player peek.
    val searchBottomPadding by
        animateDpAsState(
            targetValue =
                if (aurora) {
                    maxOf(navigationBottom, imeBottom) + 8.dp
                } else {
                    maxOf(8.dp, imeBottom + 8.dp)
                },
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        )

    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
    val isQueueEnded by playerViewModel.isQueueEndedFlow.collectAsStateWithLifecycle()
    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val position by playerViewModel.positionFlow.collectAsStateWithLifecycle()
    val playQueue by playerViewModel.queueFlow.collectAsStateWithLifecycle()
    val namedQueues by playerViewModel.namedQueuesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeNamedQueueId by playerViewModel.activeNamedQueueIdFlow.collectAsStateWithLifecycle()
    val queueTimelineQueueId by playerViewModel.queueTimelineQueueIdFlow.collectAsStateWithLifecycle()
    val playAgainCounts by playerViewModel.playAgainCountsFlow.collectAsStateWithLifecycle()
    val allPlayAgainCounts by
        playerViewModel.allPlayAgainCountsFlow.collectAsStateWithLifecycle(initialValue = emptyMap())
    val repeatSettings by playerViewModel.repeatSettingsFlow.collectAsStateWithLifecycle()
    val repeatTab by playerViewModel.repeatUiTabFlow.collectAsStateWithLifecycle()
    val shuffleMode by playerViewModel.shuffleModeFlow.collectAsStateWithLifecycle()
    val shuffleState by playerViewModel.shuffleStateFlow.collectAsStateWithLifecycle()
    val randomize = shuffleState == ShuffleModeState.Randomize
    val activeNamedQueueName = namedQueues.firstOrNull { it.id == activeNamedQueueId }?.name

    // The queue screen shows either the live playback queue or, after picking another saved
    // queue in the title selector, that saved queue in place. Playback keeps running untouched
    // until a song of the shown queue is tapped.
    var viewedQueueId by rememberSaveable { mutableStateOf(initialQueueId) }
    var viewedQueueRevision by remember { mutableStateOf(0) }
    var viewedBrowser by remember { mutableStateOf<NamedQueueBrowser?>(null) }
    var viewedEntriesQueueId by remember { mutableStateOf<String?>(null) }
    // A song tap on a shown saved queue always plays its stored order (shuffle off), so the
    // already-shown stored rows bridge the pending switch key-for-key and the tapped row is
    // highlighted immediately.
    var viewedTapQueueId by remember { mutableStateOf<String?>(null) }
    var viewedTapRowIndex by remember { mutableStateOf<Int?>(null) }
    val viewedQueueSummary = namedQueues.firstOrNull { it.id == viewedQueueId }
    val viewingActiveQueue = viewedQueueId == null || viewedQueueId == activeNamedQueueId
    // The active queue id can change in preferences before the playback timeline arrives. Until
    // the queue flow carries that id, rendering playQueue would show the departed queue's rows.
    val activeTimelinePending = viewingActiveQueue && queueTimelineQueueId != activeNamedQueueId
    val displayedQueueName = if (viewingActiveQueue) activeNamedQueueName else viewedQueueSummary?.name

    LaunchedEffect(
        viewedQueueId,
        viewingActiveQueue,
        activeTimelinePending,
        viewedQueueSummary?.updatedAt,
        viewedQueueRevision,
    ) {
        val queueId = viewedQueueId
        if (queueId == null) {
            viewedBrowser = null
            viewedEntriesQueueId = null
            return@LaunchedEffect
        }
        if (viewingActiveQueue) {
            // Keep the browsed snapshot while the accepted timeline is still pending so an
            // unshuffled resume bridges on the same rows; drop it once the active timeline takes
            // over (or when there is nothing to bridge).
            if (!activeTimelinePending) {
                viewedBrowser = null
                viewedEntriesQueueId = null
            }
            return@LaunchedEffect
        }
        val loaded = playerViewModel.loadNamedQueueBrowser(queueId)
        viewedBrowser = loaded
        viewedEntriesQueueId = queueId
    }

    // A deleted (or evicted) shown queue falls back to the normal playing view. Wait until the
    // summaries have loaded so opening a queue by id is not cancelled by the initial empty flow.
    LaunchedEffect(namedQueues, viewedQueueId, activeNamedQueueId) {
        val queueId = viewedQueueId ?: return@LaunchedEffect
        if (namedQueues.isNotEmpty() &&
            queueId != activeNamedQueueId &&
            namedQueues.none { it.id == queueId }
        ) {
            viewedQueueId = null
        }
    }

    // Once a browsed queue is the accepted active queue, stop pinning the view to that id so a
    // later active switch (chain next, library play-all, new queue) follows the active timeline
    // instead of keeping the old browsed snapshot on screen.
    LaunchedEffect(activeNamedQueueId, viewedQueueId, activeTimelinePending) {
        val shownQueueId = viewedQueueId ?: return@LaunchedEffect
        if (!activeTimelinePending && shownQueueId == activeNamedQueueId) {
            viewedQueueId = null
            viewedTapQueueId = null
            viewedTapRowIndex = null
        }
    }

    // Never render rows that belong to the previously shown queue while the next load is running.
    val viewedRowsSource = viewedBrowser.takeIf { viewedEntriesQueueId == viewedQueueId }
    val viewedQueueRows =
        remember(viewedRowsSource) {
            val entries = viewedRowsSource?.entries.orEmpty()
            val occurrences = HashMap<Long, Int>()
            val songs = ArrayList<QueueSong>(entries.size)
            val indexByKey = HashMap<Pair<Long, Int>, Int>()
            entries.forEach { entry ->
                val occurrence = occurrences.getOrDefault(entry.song.id, 0)
                occurrences[entry.song.id] = occurrence + 1
                val key = entry.song.id to occurrence
                songs += QueueSong(key, entry.song)
                indexByKey[key] = entry.queueIndex
            }
            ViewedQueueRows(songs, indexByKey, viewedRowsSource?.resumeIndex ?: 0)
        }
    // An unshuffled browsed queue will resolve to exactly its stored order; keep those rows as
    // the bridge until the accepted active timeline replaces them key-for-key. A shuffled target
    // produces a different playback order, so it waits behind the loading state instead of
    // showing the stored preview or the departed queue's rows.
    val viewedTapActivation =
        viewedTapQueueId != null && viewedTapQueueId == activeNamedQueueId
    val viewedBridgeRows =
        viewingActiveQueue &&
            activeTimelinePending &&
            viewedRowsSource != null &&
            (viewedBrowser?.shuffleEnabled == false || viewedTapActivation)
    val displayQueue: List<QueueSong> =
        when {
            viewingActiveQueue && activeTimelinePending && !viewedBridgeRows -> emptyList()
            viewingActiveQueue && activeTimelinePending -> viewedQueueRows.songs
            viewingActiveQueue -> playQueue
            else -> viewedQueueRows.songs
        }
    val displayQueueDuration = remember(displayQueue) { displayQueue.songsDurationStr() }
    val displayedQueueLoading =
        if (viewingActiveQueue) {
            activeTimelinePending && !viewedBridgeRows
        } else {
            viewedRowsSource == null
        }
    // Identity of the queue that is on screen. The drag preview belongs to this identity: a
    // switch must hide the previous queue's preview on its very first composition, before the
    // shown-queue effect runs.
    val shownQueueIdentity = if (viewingActiveQueue) activeNamedQueueId else viewedQueueId
    val selectionActionLabel = stringResource(R.string.select_songs_title)
    val reorderLabel = stringResource(R.string.reorder_action)
    val notPlayingLabel = stringResource(R.string.queue_not_playing)

    val queueLocked by sharedPreferences.observeKeyAsState(LOCKED_QUEUE, false)

    var shouldLocateCurrentTrackOnUpdate by remember { mutableStateOf(false) }
    var showLocateCurrentTrack by remember { mutableStateOf(false) }
    var showQueuesManager by remember { mutableStateOf(false) }
    var showRemoveQueueDialog by remember { mutableStateOf(false) }
    var showRenameQueueDialog by remember { mutableStateOf(false) }
    var showRepeatOptions by remember { mutableStateOf(false) }
    var playAgainEditTarget by remember { mutableStateOf<ScheduledRepeatTarget?>(null) }
    var queueQuery by remember { mutableStateOf("") }
    var queueSearchOrigin by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var pendingSearchRestore by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Key of the row currently being reordered. Non-null while the drag gesture owns the row;
    // the final queue position is resolved on drop from the finger position over the rendered
    // rows, because neither the last crossed target nor the last mirrored swap is necessarily
    // the slot where the row is released.
    var reorderInfo by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    var swipeRemovalPendingKeys by remember { mutableStateOf<Set<Pair<Long, Int>>>(emptySet()) }
    // NeverEqualPolicy is kept so a re-assignment of the same preview still invalidates; the
    // wrapper's identity equality is what keeps duplicate-row swaps visible to remember().
    var reorderingQueue by remember { mutableStateOf<ReorderPreview?>(null, neverEqualPolicy()) }
    // Order captured when the gesture started. The drop is resolved against this order and the
    // current row keys, so a preview or playback emission mid-drag cannot shift the commit.
    var reorderOrigin by remember { mutableStateOf<List<QueueSong>?>(null, neverEqualPolicy()) }
    var reorderQueueIdentity by remember { mutableStateOf<String?>(null) }
    // The preview never crosses a shown-queue change: while the identity differs it is not used
    // for rendering or for actions, even before the identity effect clears it.
    val previewQueue = reorderingQueue?.takeIf { reorderQueueIdentity == shownQueueIdentity }
    // A committed preview stays visible until the player/Room publishes the move. Until the
    // published rows carry the preview's song sequence every stored/player index still describes
    // the previous order, so row actions and incompatible gesture starts are gated (the same
    // bounded window that already gates swipe); the 2 s fallback releases a failed move.
    val queueIndexActionsPending =
        activeTimelinePending ||
            (previewQueue != null && reorderInfo == null && displayQueue != previewQueue)
    // Shown queue position frozen for the drag: a track transition mid-drag must not move the
    // highlighted row (its inset changes the item height and with it every drag target).
    var reorderCurrentIndex by remember { mutableIntStateOf(-1) }
    // Pointer position in the LazyColumn viewport, tracked on the Initial pass so no child
    // gesture can consume it before it is read.
    var dragPointerViewportY by remember { mutableStateOf(Float.NaN) }
    // Viewport Y of the pointer-down that began the current press, before the drag detector's
    // touch-slop movement. Paired with touchSlop it names the drag anchor position the picked
    // compact row must follow: the drag detector only reports movement past the slop.
    var dragPressViewportY by remember { mutableStateOf(Float.NaN) }
    // True while any finger is down on the list. Layout values that feed the reorderable state
    // are frozen for that whole window, including the pre-fling/slop part of a handle drag.
    var listPointerDown by remember { mutableStateOf(false) }
    // Handle currently held down. Suppresses the row long-press (selection) that would otherwise
    // fire after 500 ms of a stationary handle press and cancel the pending drag.
    var pressedHandleKey by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    var selectedKeys by remember { mutableStateOf<Set<Pair<Long, Int>>>(emptySet()) }
    var blockDropTarget by remember { mutableStateOf<Int?>(null) }
    var blockDragActive by remember { mutableStateOf(false) }
    var blockDragDelta by remember { mutableStateOf(Offset.Zero) }
    var blockDragPointerY by remember { mutableStateOf(0f) }
    var blockDragScrollY by remember { mutableStateOf(0f) }
    // Layout anchor for block drags: the grabbed row's pre-compaction slot and the grab
    // compensation that centers its compact surface under the finger.
    var blockDragAnchorKey by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    var blockDragAnchorInitialTop by remember { mutableStateOf(0f) }
    var blockDragGrabExtraPx by remember { mutableStateOf(0f) }
    // Viewport height captured at block-drag start: bounds the floating preview rows around the
    // anchor without reading list layout info during composition.
    var blockDragViewportHeightPx by remember { mutableStateOf(0f) }
    // Window-coordinate bounds of every composed row drag handle. Updated in layout (not Compose
    // state, so scrolling never recomposes the screen) and removed when the row leaves composition;
    // the stable list-level block detector hit-tests pointer-down against it.
    val blockDragHandleBounds = remember { HashMap<Pair<Long, Int>, Rect>() }
    val listCoordinatesRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
    // Single-row drag grab compensation and start pointer (for the zero-movement release guard).
    var dragGrabCompensationPx by remember { mutableStateOf(0f) }
    var singleDragStartPointerY by remember { mutableStateOf(Float.NaN) }
    val compactAnchorJobRef = remember { arrayOfNulls<Job>(1) }
    val reorderGestureActive = reorderInfo != null || blockDragActive
    val queueCompactDrag = reorderGestureActive
    // Clip overflowing full-row content only while the compact height transition runs; outside
    // the transition the row surface stays unclipped so the repeat badge can draw past the corner.
    var compactDragTransition by remember { mutableStateOf(false) }
    var compactDragTransitionInitialized by remember { mutableStateOf(false) }
    // Hold-time source read by the single-row reorderable scroller; block drags use their own loop.
    val edgeHoldTracker = remember { QueueEdgeHoldTracker() }
    var dropRevealToken by remember { mutableIntStateOf(0) }
    var dropRevealRequest by remember { mutableStateOf<QueueDropReveal?>(null) }
    LaunchedEffect(queueCompactDrag) {
        if (!queueCompactDrag) edgeHoldTracker.reset()
        if (!compactDragTransitionInitialized) {
            compactDragTransitionInitialized = true
            return@LaunchedEffect
        }
        compactDragTransition = true
        delay((QUEUE_COMPACT_ANIM_MS + 20L).milliseconds)
        compactDragTransition = false
    }
    // The reorderable library owns a state remembered on its scroll padding. Recreating that
    // state cancels a gesture, so keep every layout input stable from the first touch until the
    // drag (or plain scroll) ends.
    val holdLayoutStable = listPointerDown || reorderGestureActive
    val compactRowHeightPx =
        with(density) {
            QueueCompactRowHeight.toPx() + if (aurora) 1.dp.toPx() else 0f
        }
    val compactHandleCenterPx = with(density) { (QueueCompactRowHeight / 2f).toPx() }
    // LazyListItemInfo.offset is relative to the list content start (it omits contentPadding top);
    // pointer coordinates and the row bounds helpers use the LazyColumn viewport, so item geometry
    // compared with pointer positions adds this inset.
    val queueListTopPaddingPx = with(density) { QueueListTopPadding.toPx() }
    val touchSlopPx = LocalViewConfiguration.current.touchSlop

    fun dragAnchorPointerY(): Float = if (dragPressViewportY.isFinite()) dragPressViewportY + touchSlopPx else dragPointerViewportY
    val queueKeys = remember(displayQueue) { displayQueue.mapTo(HashSet()) { it.key } }
    // Player-queue index per row key. The visual reorder list changes the composable index during a
    // drag, but player actions and the current-song highlight must keep using the queue position.
    // Derived from the key order, not the song list: duplicate rows can permute without any change
    // in Song equality.
    val queueKeyOrder = remember(playQueue) { playQueue.map { it.key } }
    val queueIndexByKey =
        remember(queueKeyOrder) {
            queueKeyOrder.withIndex().associate { (index, key) -> key to index }
        }
    // Row key -> stored queue index for a shown saved queue (identical to the row index while every
    // media id resolves, but it keeps the stored slot when an earlier media id is missing).
    val displayQueueIndexByKey =
        if (viewingActiveQueue && !viewedBridgeRows) queueIndexByKey else viewedQueueRows.indexByKey
    // While bridging an unshuffled browsed resume the active position still describes the
    // departed queue; use the browsed saved row until the accepted timeline arrives.
    val activeDisplayPosition =
        if (viewedBridgeRows) {
            if (viewedTapActivation) {
                viewedTapRowIndex ?: viewedQueueRows.resumeIndex
            } else {
                viewedQueueRows.resumeIndex
            }
        } else {
            position.current
        }
    // The same "current" row the Play next action moves a row after: the live playback position
    // for the active queue, or the stored resume row for a shown non-active saved queue.
    val queueRowCurrentIndex = if (viewingActiveQueue) activeDisplayPosition else viewedQueueRows.resumeIndex

    val selectionMode = selectedKeys.isNotEmpty()
    val selectionEnabled = !activeTimelinePending && !queueLocked && queueQuery.isBlank()
    val selectedEffectiveIndices =
        remember(displayQueue, selectedKeys) {
            if (selectedKeys.isEmpty()) {
                emptyList()
            } else {
                displayQueue.withIndex().filter { it.value.key in selectedKeys }.map { it.index }
            }
        }
    val selectionBarVisible = selectionMode && selectionEnabled && displayQueue.isNotEmpty()

    val locatePillLift by animateDpAsState(
        targetValue = if (showLocateCurrentTrack) 80.dp else 0.dp,
        animationSpec = tween(200),
    )
    // Keep the last row reachable above the keyboard while the queue search field is focused.
    val keyboardListPadding = if (imeVisible) imeBottom + 72.dp else 0.dp

    // The bottom content padding moves with the locate pill, the search accessory and the
    // keyboard. While a row drag owns the pointer that padding must not move: a layout shift
    // under a stationary finger retargets every row and makes the drop land somewhere else.
    // Freeze the last laid out value for the gesture and resume following the live value after it.
    val liveQueueContentBottom =
        maxOf(
            if (aurora) {
                (bottomPadding - 8.dp).coerceAtLeast(0.dp) + locatePillLift
            } else {
                16.dp + 56.dp + locatePillLift
            },
            keyboardListPadding,
        )
    var frozenQueueContentBottom by remember { mutableStateOf(liveQueueContentBottom) }
    SideEffect {
        if (!holdLayoutStable) frozenQueueContentBottom = liveQueueContentBottom
    }
    val queueContentBottom =
        if (holdLayoutStable) frozenQueueContentBottom else liveQueueContentBottom

    // The LazyColumn is drawn under the floating mini player, the queue search pill and the
    // navigation bar, but LazyListState reports the raw viewport that extends behind that chrome.
    // The reorderable library and the block-drag edge loop both derive their scroll zones from that
    // viewport, so their bottom trigger ends up behind the overlays: a handle can never reach it and
    // the list never auto-scrolls (the row just stops at the last on-screen target). Raise the
    // trigger to the unobstructed content edge, matching the list's base bottom content padding.
    // Keep the value stable during a drag; the animated locate-pill padding must not retrigger the
    // reorderable state (that would cancel the gesture).
    val queueEdgeBottomInset =
        if (aurora) {
            // Shared chrome padding carries a 16 dp tap margin; the queue keeps 8 dp.
            (bottomPadding - 8.dp).coerceAtLeast(0.dp)
        } else {
            // Non-Aurora list content baseline: 16 dp locate gap + 56 dp search pill.
            72.dp
        }
    // rememberReorderableLazyListState recreates its whole state (and cancels the active
    // gesture) whenever scrollThresholdPadding changes. The live inset follows the animated
    // shell margin, so a navigation/peek animation during a drag used to kill the drag. Keep
    // the last non-drag inset for the duration of the gesture.
    var frozenReorderBottomInset by remember { mutableStateOf(queueEdgeBottomInset) }
    SideEffect {
        if (!holdLayoutStable) frozenReorderBottomInset = queueEdgeBottomInset
    }
    val queueReorderPadding =
        remember(frozenReorderBottomInset) {
            PaddingValues(bottom = frozenReorderBottomInset)
        }

    // During a drag the query is always blank, so the unfiltered list is used directly instead of
    // wrapping every row in IndexedValue on every preview swap; a 1000+ row queue stays cheap.
    val queueSource = previewQueue ?: displayQueue
    val filteredQueue =
        remember(displayQueue, previewQueue, queueQuery) {
            if (queueQuery.isBlank()) {
                null
            } else {
                queueSource
                    .withIndex()
                    .filter { (_, song) ->
                        song.title.contains(queueQuery, ignoreCase = true) ||
                            song.displayArtistName().contains(queueQuery, ignoreCase = true) ||
                            song.albumName.contains(queueQuery, ignoreCase = true)
                    }.toList()
            }
        }
    val visibleQueueSongs: List<QueueSong> = filteredQueue?.map { it.value } ?: queueSource
    val visibleQueueIndices: List<Int>? = filteredQueue?.map { it.index }

    val queueContentOffset = (if (aurora) 1 else 0) + (if (selectionBarVisible) 1 else 0)
    val currentSelectedKeys by rememberUpdatedState(selectedKeys)
    val listState =
        rememberLazyListState(
            if (aurora || !viewingActiveQueue) 0 else position.current.coerceAtLeast(0),
        )
    // The reorderable single-row scroller runs a loop while scrolling; the provider adds hold-time
    // acceleration to the library's own proximity multiplier without recomposing the screen.
    val reorderScroller =
        rememberScroller(
            scrollableState = listState,
            pixelAmountProvider = {
                val viewportBasedSpeed =
                    listState.layoutInfo.viewportSize.height
                        .toFloat() * 0.05f
                viewportBasedSpeed * edgeHoldTracker.multiplier(SystemClock.uptimeMillis())
            },
        )

    fun cancelCompactAnchorScroll() {
        compactAnchorJobRef[0]?.cancel()
        compactAnchorJobRef[0] = null
    }

    fun clearCompactDragAnchor() {
        cancelCompactAnchorScroll()
        dragGrabCompensationPx = 0f
        singleDragStartPointerY = Float.NaN
        dragPressViewportY = Float.NaN
        blockDragAnchorKey = null
        blockDragAnchorInitialTop = 0f
        blockDragGrabExtraPx = 0f
        blockDragViewportHeightPx = 0f
    }

    // The compact transition shrinks every row above the picked row; scrolling backward by the
    // same total reduction over the same 180 ms curve keeps the picked row's viewport slot fixed
    // so the surrounding rows compact around the finger instead of jumping under it.
    fun startCompactAnchorScroll(anchorKey: Pair<Long, Int>) {
        cancelCompactAnchorScroll()
        val queueRows =
            listState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
                val key = info.key as? Pair<Long, Int> ?: return@mapNotNull null
                QueueDragRow(
                    key = key,
                    top = info.offset.toFloat(),
                    bottom = (info.offset + info.size).toFloat(),
                )
            }
        val shift = compactDragAnchorShiftPx(queueRows, anchorKey, compactRowHeightPx)
        if (shift <= 0.5f) return
        compactAnchorJobRef[0] =
            coroutineScope.launch {
                listState.animateScrollBy(
                    value = -shift,
                    animationSpec =
                        tween(
                            durationMillis = QUEUE_COMPACT_ANIM_MS.toInt(),
                            easing = FastOutSlowInEasing,
                        ),
                )
            }
    }

    // One subtle transition for every shown-queue change: a short list fade driven in the draw
    // phase (no per-frame recomposition), no slide and no scroll fling. Rows keep animateItem for
    // in-queue edits (drag, swipe removal and the commit window after a drop) but not for a
    // whole-list swap, which used to slide every matching row to its new position.
    val queueSwapAlpha = remember { Animatable(1f) }
    var previousShownQueueIdentity by remember { mutableStateOf<String?>(null) }
    var hasSeenShownQueueIdentity by remember { mutableStateOf(false) }
    var pendingQueueSwapFade by remember { mutableStateOf(false) }
    var queueSwapRunning by remember { mutableStateOf(false) }
    var queueSwapFadeToken by remember { mutableStateOf(0) }
    var queueActivationInitialized by remember { mutableStateOf(false) }
    var suppressNextQueueAutoLocate by remember { mutableStateOf(false) }
    // Every switch/activation bumps this epoch, so each one gets its own bounded guard window.
    var queueAutoLocateGuardEpoch by remember { mutableStateOf(0) }
    var queueRowEditsAnimating by remember { mutableStateOf(false) }
    var queueRowEditEpoch by remember { mutableStateOf(0) }
    // The identity change is visible in composition before its effect runs. Deriving it here keeps
    // the first composition of the new queue's rows fade-only even when a post-drop hold or a
    // pending swipe removal from the previous queue is still active.
    val shownQueueIdentityChanged =
        hasSeenShownQueueIdentity && previousShownQueueIdentity != shownQueueIdentity
    val queueSwapAnimating = pendingQueueSwapFade || queueSwapRunning || shownQueueIdentityChanged
    // A shown-queue change replaces the item count under the existing scroll position. If the
    // first layout of the new queue still carries a deep (or beyond-the-end) position, the lazy
    // measure policy springs that correction back and feeds it to the overscroll effect, which
    // draws the Android 12+ stretch arc (a curved white line at the edge) while the fade runs.
    // Resetting in a SideEffect lands before that first layout, so a switch never produces a
    // scroll-back delta at all; the post-frame scrollToItem(0) the fade effects used to issue
    // ran after the measure that drew the arc.
    var scrollResetIdentity by remember { mutableStateOf<String?>(null) }
    var hasScrollResetIdentity by remember { mutableStateOf(false) }
    SideEffect {
        if (shownQueueIdentityChanged &&
            (!hasScrollResetIdentity || scrollResetIdentity != shownQueueIdentity)
        ) {
            hasScrollResetIdentity = true
            scrollResetIdentity = shownQueueIdentity
            listState.requestScrollToItem(0)
        }
    }
    // No overscroll visual may fire on a queue switch either: while a swap (or a browsed-queue
    // activation, whose identity does not change) is fading, the platform stretch/glow effect
    // keeps handling scroll events but does not draw. Outside the fade the user's own overscroll
    // behaves exactly as before.
    val queueOverscrollEffect = rememberOverscrollEffect()
    val visibleQueueOverscrollEffect =
        remember(queueOverscrollEffect, queueSwapAnimating) {
            if (queueSwapAnimating) {
                queueOverscrollEffect?.withoutVisualEffect()
            } else {
                queueOverscrollEffect
            }
        }
    // Placement animation belongs to in-queue edits only. A shown-queue swap disables it from the
    // first recomposition, so rows of the new queue never slide in from the previous queue slots.
    val queueRowsAnimatePlacement =
        !queueSwapAnimating &&
            (
                queueRowEditsAnimating ||
                    reorderInfo != null ||
                    reorderingQueue != null ||
                    blockDragActive ||
                    swipeRemovalPendingKeys.isNotEmpty()
            )

    fun holdQueueRowAnimation() {
        queueRowEditsAnimating = true
        queueRowEditEpoch++
    }

    fun requestDropReveal(
        key: Pair<Long, Int>,
        originOrder: List<Pair<Long, Int>> = emptyList(),
    ) {
        dropRevealToken++
        dropRevealRequest = QueueDropReveal(dropRevealToken, key, originOrder)
    }

    fun suppressQueueAutoLocate() {
        suppressNextQueueAutoLocate = true
        queueAutoLocateGuardEpoch++
    }

    fun clearReorderPreview() {
        reorderingQueue = null
        reorderOrigin = null
        reorderQueueIdentity = null
    }

    // Keep the dropped row fully visible once its compact row expanded back to full height. The
    // expansion is a 180 ms height animation; after it settles, scroll minimally only when the
    // row ended up hidden under the floating chrome or above the top edge. The queue move is
    // published asynchronously, so the effect reads the latest order and (for block drops)
    // waits for it to leave the pre-drop snapshot before resolving the destination slot.
    val latestReorderGestureActive by rememberUpdatedState(reorderGestureActive)
    val revealPreviewQueue by rememberUpdatedState(previewQueue)
    val revealDisplayQueue by rememberUpdatedState(displayQueue)
    val revealQueueContentOffset by rememberUpdatedState(queueContentOffset)
    val revealQueueContentBottom by rememberUpdatedState(queueContentBottom)
    LaunchedEffect(dropRevealRequest) {
        val request = dropRevealRequest ?: return@LaunchedEffect
        delay(QUEUE_DROP_REVEAL_DELAY_MS.milliseconds)
        if (latestReorderGestureActive) return@LaunchedEffect
        var source = revealPreviewQueue ?: revealDisplayQueue
        if (request.originOrder.isNotEmpty() && source.map { it.key } == request.originOrder) {
            val updated =
                withTimeoutOrNull(QUEUE_DROP_REVEAL_ORDER_WAIT_MS.milliseconds) {
                    snapshotFlow { revealPreviewQueue ?: revealDisplayQueue }
                        .first { queue -> queue.map { it.key } != request.originOrder }
                }
            if (updated != null) source = updated
        }
        val layout = listState.layoutInfo
        val viewportHeight = layout.viewportSize.height
        if (viewportHeight <= 0) return@LaunchedEffect
        val topMarginPx = with(density) { 8.dp.toPx() }
        val bottomLimitPx = viewportHeight - with(density) { revealQueueContentBottom.toPx() }
        val item = layout.visibleItemsInfo.firstOrNull { it.key == request.key }
        if (item != null) {
            val marginPx = with(density) { 8.dp.toPx() }
            val delta =
                when {
                    item.offset < topMarginPx -> {
                        item.offset - topMarginPx - marginPx
                    }

                    item.offset + item.size > bottomLimitPx -> {
                        (item.offset + item.size) - bottomLimitPx + marginPx
                    }

                    else -> {
                        0f
                    }
                }
            if (delta != 0f) {
                listState.animateScrollBy(delta, tween(durationMillis = 160, easing = FastOutSlowInEasing))
            }
        } else {
            val index = source.indexOfFirst { it.key == request.key }
            if (index >= 0) {
                val offsetPx = with(density) { 8.dp.roundToPx() }
                listState.animateScrollToItem(index + revealQueueContentOffset, scrollOffset = -offsetPx)
            }
        }
    }

    LaunchedEffect(shownQueueIdentity) {
        queueSearchOrigin = null
        pendingSearchRestore = null
        dropRevealRequest = null
        edgeHoldTracker.reset()

        val previous = previousShownQueueIdentity
        val seen = hasSeenShownQueueIdentity
        previousShownQueueIdentity = shownQueueIdentity
        hasSeenShownQueueIdentity = true
        // null is a valid identity (no active named queue), so the first real identity must still
        // fade; only the very first composition is initialization.
        if (!seen || previous == shownQueueIdentity) return@LaunchedEffect
        suppressQueueAutoLocate()
        // Animation holds and drag previews belong to the queue that was being edited.
        queueRowEditsAnimating = false
        clearReorderPreview()
        selectedKeys = emptySet()
        viewedTapQueueId = null
        viewedTapRowIndex = null
        reorderInfo = null
        reorderCurrentIndex = -1
        clearCompactDragAnchor()
        if (displayedQueueLoading) {
            // Browsing a saved queue: wait for its rows below, otherwise only the loading state
            // would fade and the rows would pop in at full opacity.
            pendingQueueSwapFade = true
        } else {
            pendingQueueSwapFade = false
            val token = ++queueSwapFadeToken
            queueSwapRunning = true
            queueSwapAlpha.snapTo(0f)
            // No scrollToItem(0) here: the SideEffect above already reset the position before
            // the new queue's first layout, and scrolling again after that layout is what used
            // to let the beyond-the-end correction draw the overscroll arc during the fade.
            queueSwapAlpha.animateTo(1f, auroraContentSwapTween())
            if (token == queueSwapFadeToken) queueSwapRunning = false
        }
    }

    LaunchedEffect(displayedQueueLoading) {
        if (displayedQueueLoading || !pendingQueueSwapFade) return@LaunchedEffect
        pendingQueueSwapFade = false
        val token = ++queueSwapFadeToken
        queueSwapRunning = true
        queueSwapAlpha.snapTo(0f)
        queueSwapAlpha.animateTo(1f, auroraContentSwapTween())
        if (token == queueSwapFadeToken) queueSwapRunning = false
    }

    // Activating a browsed queue rebuilds the header (Not playing + Resume -> live controls) and
    // dims every row before the current one. Fade that change too, but keep the list position:
    // the tapped row is already on screen and resetting it would be the reported scroll jump.
    LaunchedEffect(viewingActiveQueue) {
        if (!queueActivationInitialized) {
            queueActivationInitialized = true
            return@LaunchedEffect
        }
        if (!viewingActiveQueue) return@LaunchedEffect
        suppressQueueAutoLocate()
        if (displayedQueueLoading) {
            // Wait for the accepted timeline; the loading state clears when it arrives.
            pendingQueueSwapFade = true
            return@LaunchedEffect
        }
        if (pendingQueueSwapFade || queueSwapRunning) return@LaunchedEffect
        val token = ++queueSwapFadeToken
        queueSwapRunning = true
        queueSwapAlpha.snapTo(0f)
        queueSwapAlpha.animateTo(1f, auroraContentSwapTween())
        if (token == queueSwapFadeToken) queueSwapRunning = false
    }

    // A switch changes the current index/length, so the guard stays active while the position
    // flow catches up. Keying the reset on the epoch restarts the full window for every switch:
    // a rapid second switch is not covered only by the remainder of the first timer. The captured
    // epoch is compared again after the delay so a stale continuation can never clear a newer
    // switch's guard when both run in the same dispatch turn.
    LaunchedEffect(queueAutoLocateGuardEpoch) {
        val epoch = queueAutoLocateGuardEpoch
        if (epoch == 0) return@LaunchedEffect
        delay(1200.milliseconds)
        if (epoch == queueAutoLocateGuardEpoch) {
            suppressNextQueueAutoLocate = false
        }
    }

    LaunchedEffect(queueRowEditEpoch) {
        if (queueRowEditEpoch == 0) return@LaunchedEffect
        delay(500.milliseconds)
        queueRowEditsAnimating = false
    }

    // The drag handle callbacks live in a pointerInput coroutine that Compose does not restart
    // when the row recomposes, so plain composition values captured there can be several queue
    // changes old. Every value the drop needs is read through a stable State instead; this is what
    // keeps the second and later reorders from committing the index of an older queue order.
    val latestDisplayQueue by rememberUpdatedState(displayQueue)
    val latestViewingActiveQueue by rememberUpdatedState(viewingActiveQueue)
    val latestViewedQueueId by rememberUpdatedState(viewedQueueId)
    val latestShownQueueIdentity by rememberUpdatedState(shownQueueIdentity)
    val latestDisplayQueueIndexByKey by rememberUpdatedState(displayQueueIndexByKey)
    val latestPositionIndex by rememberUpdatedState(position.current)

    fun commitQueueReorder(draggedKey: Pair<Long, Int>) {
        val origin = reorderOrigin
        val preview = reorderingQueue
        if (queueQuery.isNotBlank() ||
            origin == null ||
            preview == null ||
            reorderQueueIdentity != latestShownQueueIdentity
        ) {
            clearReorderPreview()
            return
        }
        val originKeys = origin.map { it.key }
        val originIds = origin.map { it.id }
        val previewKeys = preview.map { it.key }
        val fromIndex = originKeys.indexOf(draggedKey)
        if (fromIndex < 0 || latestDisplayQueue.map { it.id } != originIds) {
            // The queue changed under the gesture (or the row is gone): never commit indices
            // that belong to a different order. Media ids, not row keys, identify the order:
            // duplicate rows can swap occurrence keys without changing the queue.
            clearReorderPreview()
            return
        }
        // Resolve the slot from the stationary rows under the release finger. The dragged row is
        // drawn translated with the finger, so its own layout slot is not where it is seen; the
        // stationary row under the finger names the position the row is dropped into. Stationary
        // rows keep their relative order, so their index in the pre-drag order is the final
        // position: before a row above, after a row below, exactly like a list move.
        val rows =
            listState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
                val key = info.key as? Pair<Long, Int> ?: return@mapNotNull null
                if (key !in previewKeys) return@mapNotNull null
                QueueDragRow(
                    key = key,
                    top = info.offset.toFloat() + queueListTopPaddingPx,
                    bottom = (info.offset + info.size).toFloat() + queueListTopPaddingPx,
                )
            }
        val viewportHeight =
            listState.layoutInfo.viewportSize.height
                .toFloat()
        val contentBottom =
            viewportHeight - with(density) { frozenReorderBottomInset.toPx() }
        // A release behind the floating chrome cannot target a row the user cannot see; clamp
        // to the last row above the unobstructed content edge.
        // The compact row is centered under the finger, so the finger sits at the compact
        // handle's center while the stationary slots use their own compact geometry. Map the
        // pointer back into that compact slot frame before resolving the drop target.
        val currentPreviewIndex = previewKeys.indexOf(draggedKey)
        val noPointerMove =
            currentPreviewIndex == fromIndex &&
                dragPointerViewportY.isFinite() &&
                singleDragStartPointerY.isFinite() &&
                abs(dragPointerViewportY - singleDragStartPointerY) <= 0.5f
        val rawPointerY =
            if (dragPointerViewportY.isNaN()) {
                Float.NaN
            } else {
                dragPointerViewportY - dragGrabCompensationPx
            }
        val dropPointerY =
            if (rawPointerY.isNaN()) {
                rawPointerY
            } else {
                rawPointerY.coerceAtMost((contentBottom - 1f).coerceAtLeast(0f))
            }
        val finalIndex =
            if (noPointerMove) {
                currentPreviewIndex
            } else {
                resolveQueueDropIndex(
                    originOrder = originKeys,
                    previewOrder = previewKeys,
                    draggedKey = draggedKey,
                    rows = rows,
                    pointerY = dropPointerY,
                ) ?: fromIndex
            }
        if (finalIndex !in origin.indices) {
            clearReorderPreview()
            return
        }
        if (finalIndex == fromIndex && preview.indexOfFirst { it.key == draggedKey } == fromIndex) {
            clearReorderPreview()
            return
        }
        if (latestViewingActiveQueue) {
            if (finalIndex != fromIndex) {
                playerViewModel.moveSong(fromIndex, finalIndex)
            }
        } else {
            val savedQueueId = latestViewedQueueId
            val indexByKey = latestDisplayQueueIndexByKey
            val fromStored = indexByKey[draggedKey]
            val toStored = origin.getOrNull(finalIndex)?.let { indexByKey[it.key] }
            if (savedQueueId == null || fromStored == null || toStored == null || fromStored == toStored) {
                clearReorderPreview()
                return
            }
            coroutineScope.launch {
                if (playerViewModel.moveNamedQueueItem(savedQueueId, fromStored, toStored)) {
                    viewedQueueRevision++
                }
            }
        }
        // Keep the committed order on screen until the queue publishes the move; the fallback
        // below releases a preview whose move never arrives.
        reorderingQueue =
            ReorderPreview(
                origin.toMutableList().apply {
                    add(finalIndex, removeAt(fromIndex))
                },
            )
        requestDropReveal(draggedKey)
    }

    // A filtered list can be shorter than the viewport, so scrolling right after the query is
    // cleared would clamp back to the top. Wait until the unfiltered rows have been laid out,
    // then re-apply the position captured when the search started.
    val searchRestoreItemCount = displayQueue.size + queueContentOffset
    LaunchedEffect(pendingSearchRestore, queueQuery, searchRestoreItemCount) {
        val origin = pendingSearchRestore ?: return@LaunchedEffect
        if (queueQuery.isNotEmpty()) return@LaunchedEffect
        if (searchRestoreItemCount == 0) {
            pendingSearchRestore = null
            return@LaunchedEffect
        }
        snapshotFlow { listState.layoutInfo.totalItemsCount }
            .first { it >= searchRestoreItemCount }
        listState.scrollToItem(
            origin.first.coerceIn(0, searchRestoreItemCount - 1),
            origin.second,
        )
        pendingSearchRestore = null
    }

    // Same Back contract as the other search surfaces: hide the IME, then clear the queue query,
    // then let the host dismiss the queue. The handler stays disabled otherwise so Back keeps
    // closing the queue as before. The list position from before the search is restored when the
    // query is cleared, matching the library quick search.
    fun updateQueueQuery(value: String) {
        val wasSearching = queueQuery.isNotEmpty()
        val isSearching = value.isNotEmpty()
        if (!wasSearching && isSearching) {
            // A restore still waiting for the unfiltered layout is superseded by the new search.
            pendingSearchRestore = null
            queueSearchOrigin = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }
        queueQuery = value
        if (wasSearching && !isSearching) {
            pendingSearchRestore = queueSearchOrigin
            queueSearchOrigin = null
        }
    }
    BackHandler(enabled = displayQueue.isNotEmpty() && (imeVisible || queueQuery.isNotEmpty())) {
        if (imeVisible) {
            keyboardController?.hide()
            focusManager.clearFocus()
        } else {
            updateQueueQuery("")
        }
    }

    val reorderableListState =
        rememberReorderableLazyListState(
            lazyListState = listState,
            scrollThresholdPadding = queueReorderPadding,
            scroller = reorderScroller,
        ) { from, to ->
            if (queueQuery.isNotBlank() || queueLocked) return@rememberReorderableLazyListState
            // ReorderableItem is keyed by QueueSong.key. Resolve both ends against the list that
            // is currently rendered: the player-queue indices are stale as soon as the first swap
            // has been applied to reorderingQueue, and using them again makes the visual list and
            // the lazy list drift apart (the reported jump/flicker).
            val currentQueue = reorderingQueue ?: displayQueue
            val fromIndex = currentQueue.indexOfFirst { it.key == from.key }
            val toIndex = currentQueue.indexOfFirst { it.key == to.key }
            if (fromIndex < 0 || toIndex < 0 || fromIndex == toIndex) {
                return@rememberReorderableLazyListState
            }
            val draggedSong = currentQueue[fromIndex]
            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            // A swap is an intentional reorder movement; stop the pickup anchor scroll so it
            // cannot fight the preview reorder.
            cancelCompactAnchorScroll()

            if (latestViewingActiveQueue && currentSelectedKeys.size >= 2 && draggedSong.key in currentSelectedKeys) {
                // Multi-row drags normally use the block pointer below; keep this branch defensive.
                val targetIndex = displayQueue.indexOfFirst { it.key == to.key }
                val selectedIndices =
                    displayQueue
                        .withIndex()
                        .filter { it.value.key in currentSelectedKeys }
                        .map { it.index }
                blockDropTarget =
                    targetIndex.takeIf {
                        it >= 0 && !QueueBatchMovePolicy.isDropInsideSelection(selectedIndices, it)
                    }
                reorderInfo = null
                reorderingQueue = null
                reorderOrigin = null
                reorderQueueIdentity = null
            } else {
                if (reorderInfo != draggedSong.key) {
                    if (draggedSong.key !in queueKeys) {
                        return@rememberReorderableLazyListState
                    }
                    reorderInfo = draggedSong.key
                }
                reorderingQueue =
                    ReorderPreview(
                        currentQueue.toMutableList().apply {
                            add(toIndex, removeAt(fromIndex))
                        },
                    )
            }
        }

    fun toggleHapticFeedback(checked: Boolean) {
        if (checked) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOn)
        } else {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOff)
        }
    }

    fun toggleSelection(key: Pair<Long, Int>) {
        selectedKeys = if (key in selectedKeys) selectedKeys - key else selectedKeys + key
    }

    fun clearSelection() {
        selectedKeys = emptySet()
        blockDropTarget = null
        blockDragActive = false
        blockDragDelta = Offset.Zero
        blockDragPointerY = 0f
        blockDragScrollY = 0f
        clearCompactDragAnchor()
        clearReorderPreview()
        reorderInfo = null
        reorderCurrentIndex = -1
        dragPointerViewportY = Float.NaN
        edgeHoldTracker.reset()
    }

    fun updateBlockDropTarget(pointerY: Float): Int? {
        val rows =
            listState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
                val key = info.key as? Pair<Long, Int> ?: return@mapNotNull null
                if (key !in queueKeys) return@mapNotNull null
                QueueDragRow(
                    key = key,
                    top = info.offset.toFloat() + queueListTopPaddingPx,
                    bottom = (info.offset + info.size).toFloat() + queueListTopPaddingPx,
                )
            }
        val target =
            findBlockDropTarget(
                playQueue = playQueue,
                selectedKeys = selectedKeys,
                rows = rows,
                draggedCenterY = pointerY - blockDragGrabExtraPx,
            )
        blockDropTarget = target
        return target
    }

    fun startBlockDrag(
        key: Pair<Long, Int>,
        pointerY: Float,
        downY: Float,
    ): Boolean {
        if (!viewingActiveQueue ||
            queueLocked ||
            queueQuery.isNotBlank() ||
            queueIndexActionsPending ||
            selectedKeys.size < 2 ||
            key !in selectedKeys
        ) {
            return false
        }
        val sourceItem =
            listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return false
        val anchorTop = sourceItem.offset.toFloat() + queueListTopPaddingPx
        val anchorBottom = (sourceItem.offset + sourceItem.size).toFloat() + queueListTopPaddingPx
        val anchorPointerY = if (downY.isFinite()) downY + touchSlopPx else pointerY
        cancelCompactAnchorScroll()
        blockDragAnchorKey = key
        blockDragAnchorInitialTop = anchorTop
        blockDragGrabExtraPx =
            compactDragGrabCompensationPx(
                rowTop = anchorTop,
                rowBottom = anchorBottom,
                pointerY = anchorPointerY,
                compactHandleCenterPx = compactHandleCenterPx,
            )
        blockDragViewportHeightPx =
            listState.layoutInfo.viewportSize.height
                .toFloat()
        blockDragActive = true
        blockDragDelta = Offset.Zero
        blockDragPointerY = pointerY
        blockDragScrollY = 0f
        blockDropTarget = null
        reorderInfo = null
        reorderingQueue = null
        dragGrabCompensationPx = 0f
        startCompactAnchorScroll(key)
        hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        return true
    }

    fun dragBlockDrag(
        dragAmount: Offset,
        pointerY: Float,
    ) {
        if (!blockDragActive) return
        blockDragDelta += dragAmount
        blockDragPointerY = pointerY
        updateBlockDropTarget(pointerY)
    }

    fun endBlockDrag(pointerY: Float) {
        val active = blockDragActive
        val target =
            if (active && (blockDragDelta != Offset.Zero || blockDragScrollY != 0f)) {
                blockDragPointerY = pointerY
                updateBlockDropTarget(pointerY)
            } else {
                null
            }
        clearCompactDragAnchor()
        if (target != null) {
            val blockAnchorKey = displayQueue.firstOrNull { it.key in selectedKeys }?.key
            holdQueueRowAnimation()
            playerViewModel.moveQueueBlock(selectedKeys, target)
            if (blockAnchorKey != null) {
                requestDropReveal(blockAnchorKey, displayQueue.map { it.key })
            }
            clearSelection()
        }
        blockDropTarget = null
        blockDragActive = false
        blockDragDelta = Offset.Zero
        blockDragPointerY = 0f
        blockDragScrollY = 0f
        blockDragViewportHeightPx = 0f
        hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
    }

    fun cancelBlockDrag() {
        clearCompactDragAnchor()
        blockDropTarget = null
        blockDragActive = false
        blockDragDelta = Offset.Zero
        blockDragPointerY = 0f
        blockDragScrollY = 0f
        blockDragViewportHeightPx = 0f
    }

    // The selected rows stay in the lazy list as invisible compact placeholders (so compaction,
    // anchor scroll and drop-target geometry keep using the real layout), while the floating
    // overlay draws the dragged block pinned to the finger. The preview only composes rows that
    // can be visible in the viewport around the anchor, keeping long selections cheap.
    val blockDragOverlayRows =
        remember(
            blockDragActive,
            blockDragAnchorKey,
            displayQueue,
            selectedKeys,
            compactRowHeightPx,
            blockDragViewportHeightPx,
            activeDisplayPosition,
            viewingActiveQueue,
            queueIndexByKey,
        ) {
            val anchorKey = blockDragAnchorKey
            if (!blockDragActive || anchorKey == null) {
                emptyList()
            } else {
                val anchorIndex = displayQueue.indexOfFirst { it.key == anchorKey }
                if (anchorIndex < 0) {
                    emptyList()
                } else {
                    val maxRowDistance =
                        blockDragPreviewRowDistance(blockDragViewportHeightPx, compactRowHeightPx)
                    displayQueue.withIndex().mapNotNull { (index, song) ->
                        if (song.key !in selectedKeys) return@mapNotNull null
                        val indexDelta = index - anchorIndex
                        if (abs(indexDelta) > maxRowDistance) return@mapNotNull null
                        val effectiveIndex = queueIndexByKey[song.key] ?: index
                        val isCurrentSong = viewingActiveQueue && effectiveIndex == activeDisplayPosition
                        QueueBlockDragOverlayRow(
                            key = song.key,
                            song = song,
                            offsetFromAnchorPx = blockDragPreviewOffsetPx(indexDelta, compactRowHeightPx),
                            isCurrentSong = isCurrentSong,
                            alpha =
                                if (!viewingActiveQueue || isCurrentSong || effectiveIndex >= activeDisplayPosition) {
                                    1f
                                } else {
                                    .5f
                                },
                        )
                    }
                }
            }
        }
    val blockDragHost by
        rememberUpdatedState(
            QueueBlockDragHost(
                handleKeyAt = { windowPoint ->
                    if (!viewingActiveQueue ||
                        queueLocked ||
                        queueQuery.isNotBlank() ||
                        queueIndexActionsPending ||
                        selectedKeys.size < 2
                    ) {
                        null
                    } else {
                        blockDragHandleBounds.entries
                            .firstOrNull { (key, bounds) -> key in selectedKeys && bounds.contains(windowPoint) }
                            ?.key
                    }
                },
                onStart = { key, pointerY, downY -> startBlockDrag(key, pointerY, downY) },
                onDrag = { dragAmount, pointerY -> dragBlockDrag(dragAmount, pointerY) },
                onEnd = { pointerY -> endBlockDrag(pointerY) },
                onCancel = { cancelBlockDrag() },
            ),
        )

    LaunchedEffect(queueLocked, queueQuery) {
        if (queueLocked || queueQuery.isNotBlank()) clearSelection()
    }

    fun removeQueueSong(
        index: Int,
        song: Song,
        key: Pair<Long, Int>,
    ) {
        val savedQueueId = viewedQueueId
        if (!viewingActiveQueue && savedQueueId != null) {
            // The shown saved queue is addressed by its stored order index, which can differ from
            // the displayed row index when missing songs were skipped.
            val storedIndex = viewedQueueRows.indexByKey[key] ?: return
            // Gate only the row being removed until its own undo snackbar resolves, so a second
            // row can be swiped immediately.
            swipeRemovalPendingKeys = swipeRemovalPendingKeys + key
            coroutineScope.launch {
                val removed = playerViewModel.removeNamedQueueItem(savedQueueId, storedIndex)
                if (removed) {
                    viewedQueueRevision++
                    val result =
                        snackbarHostState.showSnackbar(
                            message = context.getString(R.string.queue_song_removed, song.displayTitle()),
                            actionLabel = context.getString(R.string.undo_action),
                            duration = SnackbarDuration.Short,
                        )
                    if (result == SnackbarResult.ActionPerformed) {
                        playerViewModel.insertNamedQueueItem(savedQueueId, storedIndex, song.id.toString())
                        viewedQueueRevision++
                    }
                }
                swipeRemovalPendingKeys = swipeRemovalPendingKeys - key
            }
        } else {
            // Gate only the row being removed until its own undo snackbar resolves, so a second row
            // can be swiped immediately.
            swipeRemovalPendingKeys = swipeRemovalPendingKeys + key
            playerViewModel.removePosition(index)
            coroutineScope.launch {
                val result =
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.queue_song_removed, song.displayTitle()),
                        actionLabel = context.getString(R.string.undo_action),
                        duration = SnackbarDuration.Short,
                    )
                if (result == SnackbarResult.ActionPerformed) {
                    playerViewModel.restoreRemovedPosition(index, song)
                }
                swipeRemovalPendingKeys = swipeRemovalPendingKeys - key
            }
        }
    }

    fun playNextQueueSong(songKey: Pair<Long, Int>) {
        if (viewingActiveQueue) {
            val effectiveIndex = queueIndexByKey[songKey] ?: return
            playerViewModel.playItemAfterCurrent(effectiveIndex)
        } else {
            val savedQueueId = viewedQueueId ?: return
            // Play next addresses the stored queue order; resolve the displayed row key through
            // NamedQueueBrowserEntry.queueIndex instead of trusting the displayed row index.
            val storedIndex = viewedQueueRows.indexByKey[songKey] ?: return
            coroutineScope.launch {
                if (playerViewModel.playNextNamedQueueItem(savedQueueId, storedIndex)) {
                    viewedQueueRevision++
                }
            }
        }
    }

    LaunchedEffect(displayQueue) {
        val existingKeys = displayQueue.mapTo(HashSet()) { it.key }
        selectedKeys = selectedKeys.intersect(existingKeys)
        blockDropTarget = null
        blockDragActive = false
        blockDragDelta = Offset.Zero
        blockDragPointerY = 0f
        blockDragScrollY = 0f
        delay(QUEUE_DEBOUNCE.milliseconds)
        if (reorderInfo == null) {
            clearReorderPreview()
        }
    }

    // Release the committed visual hold as soon as the published rows carry the preview's song
    // sequence: from that point every stored/player index resolves the same row. An order that
    // differs only between identical songs resolves every index to an equivalent row, so song
    // equality is enough here and no key map is needed.
    LaunchedEffect(displayQueue, previewQueue, reorderInfo) {
        val preview = previewQueue ?: return@LaunchedEffect
        if (reorderInfo == null && displayQueue == preview) {
            clearReorderPreview()
        }
    }

    // The queue flow normally publishes the moved order and clears the visual list above. This
    // bounded fallback releases a visual order whose player move failed, so swipe and a following
    // drag cannot stay gated forever. A new drag cancels the wait because reorderInfo becomes set;
    // the timeout is generous enough for a large queue lookup on a slow device.
    LaunchedEffect(reorderingQueue, reorderInfo) {
        if (reorderingQueue != null && reorderInfo == null) {
            delay(2000.milliseconds)
            clearReorderPreview()
        }
    }

    // Block drags keep the list's touch scrolling disabled so the pointer owns the gesture, but a
    // lift near either edge still scrolls the list smoothly. The selected rows compensate the
    // scrolled distance so the block stays under the finger. The bottom edge is the unobstructed
    // content edge, not the raw viewport bottom hidden under the mini player/search/navigation
    // chrome, so the trigger stays reachable by the last visible row. Speed is frame-rate
    // independent and accelerates with edge proximity and continuous hold time.
    LaunchedEffect(blockDragActive) {
        if (!blockDragActive) return@LaunchedEffect
        val edge = with(density) { QueueEdgeAutoScrollPolicy.EDGE_ZONE_DP.dp.toPx() }
        val baseSpeedPxPerSecond =
            with(density) { QueueEdgeAutoScrollPolicy.BLOCK_DRAG_BASE_SPEED_DP_PER_SECOND.dp.toPx() }
        val bottomChrome = with(density) { queueEdgeBottomInset.toPx() }
        var holdDirection = 0
        var holdStartNanos = 0L
        var lastFrameNanos = 0L
        while (blockDragActive) {
            val frameNanos = withFrameNanos { it }
            if (!blockDragActive) break
            val viewportHeight =
                listState.layoutInfo.viewportSize.height
                    .toFloat()
            val contentBottom = (viewportHeight - bottomChrome).coerceAtLeast(edge)
            val distance =
                when {
                    blockDragPointerY < edge -> blockDragPointerY - edge
                    blockDragPointerY > contentBottom - edge -> blockDragPointerY - (contentBottom - edge)
                    else -> 0f
                }
            if (distance != 0f && viewportHeight > 0f) {
                val direction = if (distance < 0f) -1 else 1
                if (direction != holdDirection) {
                    holdDirection = direction
                    holdStartNanos = frameNanos
                }
                val frameDeltaSeconds =
                    if (lastFrameNanos == 0L) {
                        0f
                    } else {
                        ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    }
                val holdMs = ((frameNanos - holdStartNanos) / 1_000_000L).coerceAtLeast(0L)
                val speed =
                    QueueEdgeAutoScrollPolicy.speedPxPerSecond(
                        baseSpeedPxPerSecond = baseSpeedPxPerSecond,
                        distancePx = abs(distance),
                        edgeZonePx = edge,
                        holdMs = holdMs,
                    )
                val delta = direction.toFloat() * speed * frameDeltaSeconds
                if (delta != 0f) {
                    val scrolled = listState.scrollBy(delta)
                    blockDragScrollY += scrolled
                }
            } else {
                holdDirection = 0
                holdStartNanos = 0L
            }
            lastFrameNanos = frameNanos
        }
    }

    // While a block drag owns the pointer the rows keep compacting and edge-scrolling under a
    // stationary finger. Refresh the drop target from every layout pass; the floating preview is
    // positioned from the pointer alone, so the drag stays valid even when the anchor row's layout
    // slot has scrolled out of composition.
    LaunchedEffect(blockDragActive) {
        if (!blockDragActive) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo }.collect {
            if (!blockDragActive) return@collect
            updateBlockDropTarget(blockDragPointerY)
        }
    }

    LaunchedEffect(viewingActiveQueue, position, playQueue, queueQuery, activeTimelinePending) {
        if (!viewingActiveQueue || activeTimelinePending) return@LaunchedEffect
        // The queue just changed: its position flow still describes the previous timeline for a
        // moment, so following it here would scroll the freshly shown list (the reported fling).
        if (suppressNextQueueAutoLocate) return@LaunchedEffect
        delay(QUEUE_DEBOUNCE.milliseconds)
        // Locating the new current track scrolls the list; doing that under a drag pointer
        // retargets the rows and moves the drag onto another slot.
        if (reorderInfo == null && !blockDragActive &&
            queueQuery.isBlank() && position.current in playQueue.indices && (
                shouldLocateCurrentTrackOnUpdate ||
                    (position.previous in playQueue.indices && listState.firstVisibleItemIndex == position.previous + queueContentOffset)
            )
        ) {
            listState.animateScrollToItem(position.current + queueContentOffset)
            if (shouldLocateCurrentTrackOnUpdate) {
                shouldLocateCurrentTrackOnUpdate = false
            }
        }
    }

    LaunchedEffect(listState, viewingActiveQueue, position.current, playQueue.size, activeTimelinePending) {
        if (!viewingActiveQueue || activeTimelinePending) {
            showLocateCurrentTrack = false
            return@LaunchedEffect
        }
        snapshotFlow { listState.layoutInfo.visibleItemsInfo }
            .collect { itemInfos ->
                showLocateCurrentTrack = position.current in playQueue.indices && itemInfos.none { it.index == position.current + queueContentOffset }
            }
    }

    val scrollRequestIndex by rememberUpdatedState(position.current)
    val scrollRequestOffset by rememberUpdatedState(queueContentOffset)
    val scrollRequestQuery by rememberUpdatedState(queueQuery)
    val scrollRequestActiveQueue by rememberUpdatedState(viewingActiveQueue)
    LaunchedEffect(scrollToCurrentTrack) {
        val requests = scrollToCurrentTrack ?: return@LaunchedEffect
        requests.collect {
            if (reorderInfo == null && !blockDragActive && scrollRequestActiveQueue) {
                if (scrollRequestQuery.isBlank() && scrollRequestIndex in playQueue.indices) {
                    listState.animateScrollToItem(scrollRequestIndex + scrollRequestOffset)
                }
            }
        }
    }

    val header: @Composable ColumnScope.() -> Unit = {
        BottomSheetDefaults.DragHandle(
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )

        if (viewingActiveQueue && playQueue.isNotEmpty()) {
            SmallHeader(
                title = currentSong.nowPlayingTitle(),
                subtitle = currentSong.nowPlayingArtistName(),
                imageModel = currentSong,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
            )
        }

        Spacer(Modifier.height(16.dp))

        if (!viewingActiveQueue) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
            ) {
                Text(
                    text = notPlayingLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = themeColors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { viewedQueueId?.let(playerViewModel::switchToNamedQueue) },
                    enabled = displayQueue.isNotEmpty(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_play_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.queue_resume_selected))
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
            ) {
                TonalToggleButton(
                    checked = shuffleMode,
                    onCheckedChange = { checked ->
                        toggleHapticFeedback(checked)
                        shouldLocateCurrentTrackOnUpdate = true
                        playerViewModel.toggleShuffleMode()
                    },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        painter =
                            painterResource(
                                when {
                                    randomize -> R.drawable.ic_randomize_24dp
                                    shuffleMode -> R.drawable.ic_shuffle_on_24dp
                                    else -> R.drawable.ic_play_in_order_24dp
                                },
                            ),
                        contentDescription = stringResource(R.string.action_toggle_shuffle),
                    )
                }

                TonalToggleButton(
                    checked = RepeatPolicy.isRepeatActive(repeatSettings),
                    onCheckedChange = { checked ->
                        toggleHapticFeedback(checked)
                        showRepeatOptions = true
                    },
                    shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
                    modifier = Modifier.weight(1f),
                ) {
                    RepeatModeIcon(
                        state = repeatSettings,
                        tint = LocalContentColor.current,
                        contentDescription =
                            stringResource(
                                R.string.repeat_options_summary,
                                stringResource(repeatSettings.songEnd.repeatLabelRes()),
                                stringResource(repeatSettings.queueEnd.repeatLabelRes()),
                            ),
                    )
                }

                TonalToggleButton(
                    checked = queueLocked,
                    onCheckedChange = { checked ->
                        toggleHapticFeedback(checked)
                        // TODO migrate to DataStore Preferences
                        sharedPreferences.edit {
                            putBoolean(LOCKED_QUEUE, checked)
                        }
                    },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        painter =
                            if (queueLocked) {
                                painterResource(R.drawable.ic_lock_24dp)
                            } else {
                                painterResource(R.drawable.ic_lock_open_24dp)
                            },
                        contentDescription = stringResource(R.string.action_toggle_queue_lock),
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier =
                Modifier
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(themeColors.surfaceContainerLowest.copy(alpha = .6f))
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.aurora_queues_title),
                        onClick = { showQueuesManager = true },
                    ).padding(vertical = 12.dp)
                    .padding(start = 16.dp, end = 8.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_queue_24dp),
                tint = themeColors.secondary,
                contentDescription = null,
            )

            Column(Modifier.weight(1f)) {
                Text(
                    text = displayedQueueName ?: stringResource(R.string.queue_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = themeColors.secondary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )

                Text(
                    text =
                        if (displayedQueueLoading) {
                            stringResource(R.string.queue_timeline_loading)
                        } else {
                            buildString {
                                if (!viewingActiveQueue) {
                                    append(notPlayingLabel)
                                    append(" · ")
                                }
                                append(
                                    buildInfoString(
                                        displayQueue.songCountStr(context),
                                        displayQueue.songsDurationStr(),
                                    ),
                                )
                            }
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = themeColors.onSurfaceVariant,
                )
            }

            OverflowMenu(
                items =
                    listOf(
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_queue_24dp),
                            text = stringResource(R.string.aurora_queues_title),
                            onClick = { showQueuesManager = true },
                        ),
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_edit_24dp),
                            text = stringResource(R.string.named_queue_rename_title),
                            visible =
                                if (viewingActiveQueue) {
                                    activeNamedQueueId != null
                                } else {
                                    viewedQueueSummary != null
                                },
                            onClick = { showRenameQueueDialog = true },
                        ),
                        MenuItem.Button.DropDown(
                            icon = painterResource(repeatSettings.repeatIconRes()),
                            text =
                                stringResource(
                                    R.string.repeat_options_summary,
                                    stringResource(repeatSettings.songEnd.repeatLabelRes()),
                                    stringResource(repeatSettings.queueEnd.repeatLabelRes()),
                                ),
                            visible = viewingActiveQueue,
                            onClick = { showRepeatOptions = true },
                        ),
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_shuffle_on_24dp),
                            text = stringResource(R.string.reshuffle_queue),
                            enabled =
                                QueueReshufflePolicy.canReshuffle(
                                    shuffleEnabled = shuffleMode,
                                    mediaItemCount = displayQueue.size,
                                    randomize = randomize,
                                ),
                            visible = viewingActiveQueue && displayQueue.isNotEmpty(),
                            onClick = playerViewModel::reshuffleQueue,
                        ),
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_playlist_add_24dp),
                            text = stringResource(R.string.action_add_to_playlist),
                            onClick = { onAddToPlaylistClick(displayQueue) },
                        ),
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_clear_all_24dp),
                            text = stringResource(R.string.clear_queue),
                            dangerous = true,
                            onClick = {
                                val savedQueueId = viewedQueueId
                                if (viewingActiveQueue || savedQueueId == null) {
                                    playerViewModel.clearQueue()
                                } else {
                                    coroutineScope.launch {
                                        if (playerViewModel.clearNamedQueueItems(savedQueueId)) {
                                            viewedQueueRevision++
                                        }
                                    }
                                }
                            },
                        ),
                    ),
                colors = MenuDefaults.dropDownMenuColors(themeColors.surfaceContainerHigh),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(
                    if (aurora) {
                        // The search pill anchors to the full navigation height (+ insets) itself,
                        // so the screen no longer reserves the bottom bars as padding.
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    } else {
                        Modifier.wrapContentHeight()
                    },
                ),
    ) {
        if (!aurora) header()
        Box(
            (if (aurora) Modifier.weight(1f) else Modifier).onGloballyPositioned { coordinates ->
                queueBottomWindow = coordinates.boundsInWindow().bottom
            },
        ) {
            if (!aurora) {
                if (displayedQueueLoading) {
                    AuroraLoadingIndicator(
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else if (displayQueue.isEmpty()) {
                    AuroraEmptyState(
                        title =
                            stringResource(
                                if (viewingActiveQueue) {
                                    R.string.queue_empty_title
                                } else {
                                    R.string.named_queue_empty
                                },
                            ),
                        subtitle = if (viewingActiveQueue) stringResource(R.string.aurora_empty_queue) else null,
                        iconRes = R.drawable.ic_queue_24dp,
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    )
                }
            }
            LazyColumnScrollbar(
                state = listState,
                settings =
                    ScrollbarSettings(
                        hideDelayMillis = 3000,
                        thumbMaxLength = 0.1f,
                        thumbSelectedColor = themeColors.primary,
                        thumbUnselectedColor = themeColors.primary,
                    ),
            ) {
                LazyColumn(
                    state = listState,
                    // Aurora clears the mini player plus the bottom search accessory (both are
                    // part of the library mini-player margin) around the pinned search pill. The
                    // shared padding already carries a 16 dp tap margin; the queue keeps only 8 dp
                    // so the last row sits just above the floating chrome.
                    contentPadding =
                        PaddingValues(start = 8.dp, end = 8.dp, top = QueueListTopPadding) +
                            PaddingValues(bottom = queueContentBottom),
                    // Visual suppression only while a queue swap/activation fade runs (see
                    // visibleQueueOverscrollEffect); the user's own overscroll is untouched.
                    overscrollEffect = visibleQueueOverscrollEffect,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            // One short list fade for a shown-queue change, drawn without
                            // recomposing the screen on every animation frame.
                            .graphicsLayer { alpha = queueSwapAlpha.value }
                            .onGloballyPositioned { coordinates ->
                                listCoordinatesRef[0] = coordinates
                            }.pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event =
                                            awaitPointerEvent(PointerEventPass.Initial)
                                        val pressed = event.changes.any { it.pressed }
                                        val wasPointerDown = listPointerDown
                                        val change =
                                            event.changes.firstOrNull { it.pressed }
                                                ?: event.changes.firstOrNull()
                                        if (change != null && pressed && !wasPointerDown) {
                                            dragPressViewportY = change.position.y
                                        }
                                        if (listPointerDown != pressed) {
                                            listPointerDown = pressed
                                        }
                                        if (change != null &&
                                            (pressed || wasPointerDown || reorderInfo != null || blockDragActive)
                                        ) {
                                            dragPointerViewportY = change.position.y
                                        }
                                        if (reorderInfo != null) {
                                            val pointerY = dragPointerViewportY
                                            val viewportHeight =
                                                listState.layoutInfo.viewportSize.height
                                                    .toFloat()
                                            if (viewportHeight > 0f && !pointerY.isNaN()) {
                                                val contentBottom =
                                                    viewportHeight - with(density) { frozenReorderBottomInset.toPx() }
                                                val edgeZone =
                                                    with(density) {
                                                        QueueEdgeAutoScrollPolicy.EDGE_ZONE_DP.dp.toPx()
                                                    }
                                                val edgeDirection =
                                                    when {
                                                        pointerY < edgeZone -> -1
                                                        pointerY > contentBottom - edgeZone -> 1
                                                        else -> 0
                                                    }
                                                edgeHoldTracker.update(
                                                    edgeDirection = edgeDirection,
                                                    nowMs = SystemClock.uptimeMillis(),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            // Multi-select block drag detector lives on the stable list node, not on
                            // the row's handle: edge auto-scroll can move the anchor row's layout
                            // slot out of the viewport, and disposing its row must not cancel the
                            // gesture. The hit test only arms when the press lands on the handle of
                            // a selected row. Once slop is crossed the detector owns the pointer and
                            // finishes only on release or a real cancel.
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val downEvent =
                                            awaitPointerEvent(PointerEventPass.Initial)
                                        val down =
                                            downEvent.changes.firstOrNull { it.changedToDown() }
                                                ?: continue
                                        val listCoordinates = listCoordinatesRef[0] ?: continue
                                        val windowPoint = listCoordinates.localToWindow(down.position)
                                        val key = blockDragHost.handleKeyAt(windowPoint) ?: continue
                                        val pointerId = down.id
                                        val downY = down.position.y
                                        val touchSlop = viewConfiguration.touchSlop
                                        var started = false
                                        var canceled = false
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change =
                                                event.changes.firstOrNull { it.id == pointerId }
                                            if (change == null) {
                                                if (started) canceled = true
                                                break
                                            }
                                            if (change.isConsumed) {
                                                if (started) canceled = true
                                                break
                                            }
                                            if (!change.pressed) {
                                                if (started) {
                                                    change.consume()
                                                    blockDragHost.onEnd(change.position.y)
                                                }
                                                break
                                            }
                                            if (!started) {
                                                val total = change.position - down.position
                                                val distance = total.getDistance()
                                                if (distance > touchSlop) {
                                                    val overSlop =
                                                        total * ((distance - touchSlop) / distance)
                                                    if (!blockDragHost.onStart(key, change.position.y, downY)) {
                                                        break
                                                    }
                                                    started = true
                                                    change.consume()
                                                    if (overSlop != Offset.Zero) {
                                                        blockDragHost.onDrag(overSlop, change.position.y)
                                                    }
                                                }
                                            } else {
                                                val dragAmount = change.position - change.previousPosition
                                                change.consume()
                                                blockDragHost.onDrag(dragAmount, change.position.y)
                                            }
                                        }
                                        if (started && canceled) {
                                            blockDragHost.onCancel()
                                        }
                                    }
                                }
                            },
                    userScrollEnabled = !blockDragActive,
                ) {
                    if (aurora) {
                        item(key = "aurora_queue_header") {
                            AuroraQueueHeader(
                                queueSize = displayQueue.size,
                                queuePosition = activeDisplayPosition,
                                isPlaying = isPlaying,
                                durationText = displayQueueDuration,
                                queueName = displayedQueueName,
                                viewingActiveQueue = viewingActiveQueue,
                                loading = displayedQueueLoading,
                                notPlayingLabel = notPlayingLabel,
                                songCountText = displayQueue.songCountStr(context),
                                queueLocked = queueLocked,
                                shuffleMode = shuffleMode,
                                randomize = randomize,
                                repeatSettings = repeatSettings,
                                onCloseClick =
                                    onCloseClick?.let { close ->
                                        {
                                            if (viewingActiveQueue && activeNamedQueueName != null) {
                                                showRemoveQueueDialog = true
                                            } else {
                                                close()
                                            }
                                        }
                                    },
                                onOpenQueuesManager = { showQueuesManager = true },
                                onRenameActiveQueue = { showRenameQueueDialog = true },
                                onResumeQueue = {
                                    viewedQueueId?.let(playerViewModel::switchToNamedQueue)
                                },
                                onReshuffleQueue = playerViewModel::reshuffleQueue,
                                onTogglePlayPause = playerViewModel::togglePlayPause,
                                onToggleQueueLock = { checked ->
                                    toggleHapticFeedback(checked)
                                    // TODO migrate to DataStore Preferences
                                    sharedPreferences.edit {
                                        putBoolean(LOCKED_QUEUE, checked)
                                    }
                                },
                                onToggleShuffle = {
                                    toggleHapticFeedback(!shuffleMode)
                                    shouldLocateCurrentTrackOnUpdate = true
                                    playerViewModel.toggleShuffleMode()
                                },
                                onOpenRepeatOptions = { showRepeatOptions = true },
                                onAddToPlaylist = { onAddToPlaylistClick(displayQueue) },
                                onClearQueue = {
                                    val savedQueueId = viewedQueueId
                                    if (viewingActiveQueue || savedQueueId == null) {
                                        playerViewModel.clearQueue()
                                    } else {
                                        coroutineScope.launch {
                                            if (playerViewModel.clearNamedQueueItems(savedQueueId)) {
                                                viewedQueueRevision++
                                            }
                                        }
                                    }
                                },
                            )
                        }
                        if (displayedQueueLoading || displayQueue.isEmpty()) {
                            item(key = "aurora_empty_queue") {
                                if (displayedQueueLoading) {
                                    // Centre the bounded indicator in a full-width box instead
                                    // of passing fillMaxWidth() to it: AuroraLoadingIndicator
                                    // appends size(32.dp) after the caller modifier, and
                                    // Modifier.size coerces into the fillMaxWidth min
                                    // constraints, which stretched the canvas (and the M3 arc,
                                    // whose diameter derives from canvas width) to full width.
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AuroraLoadingIndicator()
                                    }
                                } else {
                                    AuroraEmptyState(
                                        title =
                                            stringResource(
                                                if (viewingActiveQueue) {
                                                    R.string.queue_empty_title
                                                } else {
                                                    R.string.named_queue_empty
                                                },
                                            ),
                                        subtitle = if (viewingActiveQueue) stringResource(R.string.aurora_empty_queue) else null,
                                        iconRes = R.drawable.ic_queue_24dp,
                                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (selectionBarVisible) {
                        item(key = "queue_selection_bar") {
                            QueueSelectionBar(
                                selectedCount = selectedKeys.size,
                                totalCount = displayQueue.size,
                                showMoveHint = viewingActiveQueue,
                                onSelectAll = {
                                    selectedKeys = displayQueue.mapTo(linkedSetOf()) { it.key }
                                },
                                onCancel = { clearSelection() },
                            )
                        }
                    }
                    itemsIndexed(
                        items = visibleQueueSongs,
                        key = { _, song -> song.key },
                    ) { displayedIndex, song ->
                        val index = visibleQueueIndices?.getOrNull(displayedIndex) ?: displayedIndex
                        val scheduledRepeats =
                            if (viewingActiveQueue) {
                                playAgainCounts[song.id.toString()] ?: 0
                            } else {
                                viewedQueueId?.let { allPlayAgainCounts[it]?.get(song.id.toString()) } ?: 0
                            }
                        val isSelected = song.key in selectedKeys
                        val blockDraggingThisRow = blockDragActive && isSelected
                        val singleRowCompensationPx =
                            if (!blockDragActive && reorderInfo == song.key) {
                                dragGrabCompensationPx
                            } else {
                                0f
                            }
                        // ReorderableItem owns the gesture for single rows: translationY via
                        // graphicsLayer, raised z-index, neighbour animateItem placeholders,
                        // midpoint swap threshold, per-swap offset rebase and edge auto-scroll.
                        // The callback above only mirrors each swap into the visual list.
                        ReorderableItem(
                            reorderableListState,
                            key = song.key,
                            modifier =
                                if (blockDraggingThisRow) {
                                    // Keep the selected rows in layout as invisible compact
                                    // placeholders: their slots still drive compaction, anchor
                                    // scroll and drop-target hit testing, while the floating
                                    // QueueBlockDragOverlay draws the block pinned to the finger.
                                    // This also keeps the block visible when edge auto-scroll
                                    // disposes the rows' layout slots out of the viewport.
                                    Modifier.graphicsLayer { alpha = 0f }
                                } else {
                                    Modifier
                                },
                            animateItemModifier =
                                if (queueRowsAnimatePlacement && !blockDraggingThisRow) {
                                    // Block-dragged rows are already pinned by their graphicsLayer
                                    // compensation; an item placement animation on top of it lags
                                    // the compaction layout shift and makes the block bounce.
                                    Modifier.animateItem(
                                        fadeInSpec = null,
                                        placementSpec = tween(220),
                                        fadeOutSpec = tween(180),
                                    )
                                } else {
                                    Modifier
                                },
                        ) { isDragging ->
                            DisposableEffect(song.key) {
                                onDispose { blockDragHandleBounds.remove(song.key) }
                            }
                            // Player semantics use the queue index, never the temporary visual
                            // index: during a reorder the display list is already permuted while
                            // the player queue is still unchanged.
                            val effectiveIndex = displayQueueIndexByKey[song.key] ?: index
                            // Track transitions must not move the highlight (and its inset) while
                            // a drag owns the finger; freeze the row that was current at start.
                            val highlightedIndex =
                                if (reorderInfo != null && reorderCurrentIndex >= 0) {
                                    reorderCurrentIndex
                                } else {
                                    activeDisplayPosition
                                }
                            val isCurrentSong = viewingActiveQueue && effectiveIndex == highlightedIndex
                            val isDropTarget = blockDropTarget == effectiveIndex

                            val alpha by animateFloatAsState(
                                targetValue =
                                    if (isDragging ||
                                        !viewingActiveQueue ||
                                        isCurrentSong ||
                                        effectiveIndex >= highlightedIndex
                                    ) {
                                        1f
                                    } else {
                                        .5f
                                    },
                                // The queue swap fades the whole list once; per-row dim springs would
                                // otherwise keep the old/new highlight wave running for 400 ms.
                                animationSpec = if (queueSwapAnimating) snap() else spring(),
                            )
                            val color by animateColorAsState(
                                targetValue =
                                    if (aurora) {
                                        if (isCurrentSong) Color.White.copy(alpha = .06f) else Color.Transparent
                                    } else if (isCurrentSong) {
                                        themeColors.primaryContainer
                                    } else {
                                        themeColors.surfaceContainer
                                    },
                                animationSpec = if (queueSwapAnimating) snap() else tween(400),
                            )
                            val contentColor by animateColorAsState(
                                targetValue =
                                    if (isCurrentSong) {
                                        themeColors.onPrimaryContainer
                                    } else {
                                        themeColors.onSurfaceVariant
                                    },
                                animationSpec = if (queueSwapAnimating) snap() else tween(400),
                            )
                            val cornerRadius by animateDpAsState(
                                targetValue = AuroraDesign.cornerRadius,
                                animationSpec = if (queueSwapAnimating) snap() else tween(400),
                            )
                            val imageCornerRadius by animateDpAsState(
                                targetValue =
                                    if (aurora) {
                                        3.dp
                                    } else if (isPlaying && isCurrentSong) {
                                        50.dp
                                    } else {
                                        8.dp
                                    },
                                animationSpec = if (queueSwapAnimating) snap() else tween(400),
                            )

                            val isDragEnabled =
                                !queueLocked &&
                                    queueQuery.isBlank() &&
                                    !queueIndexActionsPending &&
                                    (
                                        !selectionMode ||
                                            (
                                                viewingActiveQueue &&
                                                    isSelected &&
                                                    selectedKeys.size >= 2
                                            )
                                    )
                            val blockDragActiveForSelection =
                                viewingActiveQueue &&
                                    selectionMode &&
                                    isSelected &&
                                    selectedKeys.size >= 2 &&
                                    !queueIndexActionsPending
                            // The block-drag gesture detector lives on the stable LazyColumn
                            // pointer input above; the handle only records its window bounds for
                            // the hit test and tracks the press so long-press does not fire.
                            val blockDragHandleBoundsTracker =
                                Modifier.onGloballyPositioned { coordinates ->
                                    blockDragHandleBounds[song.key] = coordinates.boundsInWindow()
                                }
                            // Tracks a press that starts on the handle so the row's long-press
                            // (selection) cannot fire while the user is holding the handle before
                            // moving. The tracker never consumes, so the drag detector still owns
                            // the gesture. The held key is released with the finger, otherwise the
                            // row would keep its swipe/long-press gated after a plain handle press.
                            val handlePressTracker =
                                Modifier.pointerInput(song.key) {
                                    try {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val downEvent =
                                                    awaitPointerEvent(PointerEventPass.Initial)
                                                if (downEvent.changes.none { it.changedToDown() }) {
                                                    continue
                                                }
                                                pressedHandleKey = song.key
                                                do {
                                                    val event =
                                                        awaitPointerEvent(PointerEventPass.Initial)
                                                } while (event.changes.any { it.pressed })
                                                if (pressedHandleKey == song.key) {
                                                    pressedHandleKey = null
                                                }
                                            }
                                        }
                                    } finally {
                                        if (pressedHandleKey == song.key) {
                                            pressedHandleKey = null
                                        }
                                    }
                                }
                            val dragHandleModifier =
                                when {
                                    blockDragActiveForSelection -> {
                                        handlePressTracker.then(blockDragHandleBoundsTracker)
                                    }

                                    isDragEnabled -> {
                                        Modifier
                                            .draggableHandle(
                                                onDragStarted = {
                                                    hapticFeedback.performHapticFeedback(
                                                        HapticFeedbackType.GestureThresholdActivate,
                                                    )
                                                    edgeHoldTracker.reset()
                                                    // Read the queue through the update-state
                                                    // holders: this callback survives row
                                                    // recompositions and must see the order that is
                                                    // on screen now, not the one from composition
                                                    // time. A preview left by a drop whose queue
                                                    // move has already been acknowledged is kept as
                                                    // the starting order when it still contains the
                                                    // same rows, so the next drag does not visibly
                                                    // snap back to the previous order.
                                                    val liveQueue = latestDisplayQueue
                                                    val pendingPreview =
                                                        reorderingQueue?.takeIf { preview ->
                                                            reorderInfo == null &&
                                                                preview.mapTo(HashSet()) { it.key } ==
                                                                liveQueue.mapTo(HashSet()) { it.key }
                                                        }
                                                    val source = pendingPreview ?: liveQueue
                                                    if (source.any { it.key == song.key }) {
                                                        val anchorItem =
                                                            listState.layoutInfo.visibleItemsInfo.firstOrNull {
                                                                it.key == song.key
                                                            }
                                                        val anchorTop =
                                                            anchorItem?.offset?.toFloat()?.plus(
                                                                queueListTopPaddingPx,
                                                            ) ?: 0f
                                                        val anchorBottom =
                                                            anchorItem?.let {
                                                                (it.offset + it.size).toFloat() +
                                                                    queueListTopPaddingPx
                                                            } ?: anchorTop
                                                        val pointerY = dragPointerViewportY
                                                        cancelCompactAnchorScroll()
                                                        reorderInfo = song.key
                                                        reorderingQueue = ReorderPreview(source)
                                                        reorderOrigin = source
                                                        reorderQueueIdentity = latestShownQueueIdentity
                                                        reorderCurrentIndex = latestPositionIndex
                                                        dragGrabCompensationPx =
                                                            if (anchorItem != null) {
                                                                compactDragGrabCompensationPx(
                                                                    rowTop = anchorTop,
                                                                    rowBottom = anchorBottom,
                                                                    pointerY = dragAnchorPointerY(),
                                                                    compactHandleCenterPx = compactHandleCenterPx,
                                                                )
                                                            } else {
                                                                0f
                                                            }
                                                        singleDragStartPointerY =
                                                            if (pointerY.isFinite()) pointerY else Float.NaN
                                                        if (anchorItem != null) {
                                                            startCompactAnchorScroll(song.key)
                                                        }
                                                        dragPointerViewportY = Float.NaN
                                                    }
                                                },
                                                onDragStopped = {
                                                    holdQueueRowAnimation()
                                                    hapticFeedback.performHapticFeedback(
                                                        HapticFeedbackType.GestureEnd,
                                                    )
                                                    edgeHoldTracker.reset()
                                                    val draggedKey = reorderInfo
                                                    reorderInfo = null
                                                    reorderCurrentIndex = -1
                                                    if (draggedKey != null) {
                                                        // Commits once, from the finger position at
                                                        // release over the currently rendered rows.
                                                        commitQueueReorder(draggedKey)
                                                    }
                                                    cancelCompactAnchorScroll()
                                                    dragGrabCompensationPx = 0f
                                                    singleDragStartPointerY = Float.NaN
                                                    dragPressViewportY = Float.NaN
                                                },
                                            ).then(handlePressTracker)
                                            .then(blockDragHandleBoundsTracker)
                                    }

                                    else -> {
                                        Modifier
                                            .semantics { disabled() }
                                            .then(handlePressTracker)
                                            .then(blockDragHandleBoundsTracker)
                                    }
                                }

                            val rowLongPressAction =
                                rememberUpdatedState(
                                    newValue = {
                                        // A selection would clear the committed preview and enable a
                                        // block drag whose indices still describe the old order.
                                        if (selectionEnabled && !queueIndexActionsPending) {
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.GestureThresholdActivate,
                                            )
                                            if (selectionMode) {
                                                toggleSelection(song.key)
                                            } else {
                                                selectedKeys = setOf(song.key)
                                                clearReorderPreview()
                                                reorderInfo = null
                                                reorderCurrentIndex = -1
                                                blockDropTarget = null
                                            }
                                        }
                                    },
                                )

                            val swipeEnabled =
                                !selectionMode &&
                                    !activeTimelinePending &&
                                    !queueLocked &&
                                    queueQuery.isBlank() &&
                                    !blockDragActive &&
                                    pressedHandleKey != song.key &&
                                    reorderInfo == null &&
                                    reorderingQueue == null &&
                                    song.key !in swipeRemovalPendingKeys
                            // The swipe row resolves the live queue index when the gesture
                            // finishes, so a reorder that moved this song never removes the song
                            // that took its visual slot.
                            val currentSwipeIndex by rememberUpdatedState(effectiveIndex)
                            val rowColor =
                                when {
                                    isDropTarget -> {
                                        if (aurora) themeColors.primary.copy(alpha = .18f) else themeColors.secondaryContainer
                                    }

                                    isSelected -> {
                                        if (aurora) themeColors.primary.copy(alpha = .12f) else themeColors.primaryContainer
                                    }

                                    else -> {
                                        color
                                    }
                                }
                            val rowBorder =
                                when {
                                    isDropTarget -> {
                                        BorderStroke(1.dp, themeColors.primary)
                                    }

                                    // The playing row keeps a full-accent stroke over the shared
                                    // selected background so it remains distinguishable while
                                    // also selected.
                                    isSelected && isCurrentSong -> {
                                        BorderStroke(2.dp, themeColors.primary)
                                    }

                                    isSelected -> {
                                        BorderStroke(1.dp, themeColors.primary.copy(alpha = .6f))
                                    }

                                    isDragging || blockDraggingThisRow -> {
                                        BorderStroke(1.dp, if (aurora) AuroraDesign.border else themeColors.outlineVariant)
                                    }

                                    aurora && isCurrentSong -> {
                                        BorderStroke(1.dp, Color.White.copy(alpha = .85f))
                                    }

                                    else -> {
                                        null
                                    }
                                }
                            val rowModifier =
                                (
                                    // Every full-height row keeps the same outer inset/margins so
                                    // the selected surface matches the playing card and selecting
                                    // a row never changes its measured height (which would shift
                                    // rows under the finger during a drag). Compact drag rows keep
                                    // their uniform one-line height.
                                    if (!queueCompactDrag) {
                                        Modifier.padding(horizontal = 6.dp).padding(top = 6.dp, bottom = 4.dp)
                                    } else {
                                        Modifier
                                    }
                                ).combinedClickable(
                                    enabled = !queueIndexActionsPending,
                                    role = Role.Button,
                                    onClick = {
                                        if (selectionMode) {
                                            toggleSelection(song.key)
                                        } else if (queueIndexActionsPending) {
                                            // The committed preview is ahead of the published
                                            // queue; {playSongAt(index)} would resolve the row
                                            // that now occupies the old slot.
                                        } else if (viewingActiveQueue && isCurrentSong) {
                                            playerViewModel.togglePlayPause()
                                        } else if (viewingActiveQueue) {
                                            playerViewModel.playSongAt(effectiveIndex)
                                        } else {
                                            viewedQueueId?.let { queueId ->
                                                viewedQueueRows.indexByKey[song.key]?.let { storedIndex ->
                                                    viewedTapQueueId = queueId
                                                    viewedTapRowIndex = storedIndex
                                                    playerViewModel.playNamedQueueSong(queueId, storedIndex)
                                                }
                                            }
                                        }
                                    },
                                    onLongClick = {
                                        // A press held on the drag handle must start/keep a drag,
                                        // not switch the queue into selection mode after 500 ms.
                                        if (pressedHandleKey != song.key) {
                                            rowLongPressAction.value()
                                        }
                                    },
                                ).semantics {
                                    selected = isSelected
                                    if (selectionEnabled) {
                                        onLongClick(label = selectionActionLabel) {
                                            rowLongPressAction.value()
                                            true
                                        }
                                    }
                                }
                            QueueSwipeRow(
                                rowKey = song.key,
                                enabled = swipeEnabled,
                                cornerRadius = cornerRadius,
                                onRemove = { removeQueueSong(currentSwipeIndex, song, song.key) },
                            ) {
                                val liftedRowColor =
                                    if (aurora) AuroraDesign.glassStrong else themeColors.surfaceContainerHigh
                                val draggingVisual = isDragging || blockDraggingThisRow
                                Column(
                                    Modifier
                                        // The compensation layer wraps the transition clip and size
                                        // animation: inside the clip the dragged content would slide
                                        // out of its own compact row once the height settles.
                                        .then(
                                            if (singleRowCompensationPx != 0f) {
                                                Modifier.graphicsLayer { translationY = singleRowCompensationPx }
                                            } else {
                                                Modifier
                                            },
                                        ).then(if (compactDragTransition) Modifier.clipToBounds() else Modifier)
                                        .animateContentSize(
                                            animationSpec =
                                                tween(
                                                    durationMillis = QUEUE_COMPACT_ANIM_MS.toInt(),
                                                    easing = FastOutSlowInEasing,
                                                ),
                                            alignment = Alignment.TopCenter,
                                        ).then(if (aurora) Modifier.alpha(alpha) else Modifier),
                                ) {
                                    // The row surface deliberately does not clip its children so the
                                    // scheduled-repeat badge centred on the cover corner can draw
                                    // outside the cover/row bounds without changing the row height.
                                    QueueRowSurface(
                                        shape = RoundedCornerShape(cornerRadius),
                                        color =
                                            when {
                                                draggingVisual -> liftedRowColor
                                                aurora -> rowColor
                                                isSelected || isDropTarget -> rowColor
                                                else -> rowColor.copy(alpha = rowColor.alpha * alpha)
                                            },
                                        contentColor = if (aurora) themeColors.onSurface else contentColor.copy(alpha),
                                        border = rowBorder,
                                        shadowElevation = if (draggingVisual) 6.dp else 0.dp,
                                        modifier = rowModifier,
                                    ) {
                                        if (aurora) {
                                            // Reference row: left reorder handle, 46 dp cover,
                                            // three-line meta, duration and compact overflow.
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .padding(end = if (queueCompactDrag) 12.dp else 6.dp),
                                            ) {
                                                // The handle stays the first child in both layouts so its
                                                // drag pointer node is never disposed when rows compact.
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .width(48.dp)
                                                            .height(if (queueCompactDrag) QueueCompactRowHeight else 48.dp)
                                                            .then(dragHandleModifier)
                                                            .semantics { contentDescription = reorderLabel },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_drag_handle_24dp),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(20.dp),
                                                        tint = if (isCurrentSong) Color.White else AuroraDesign.muted,
                                                    )
                                                }

                                                if (queueCompactDrag) {
                                                    Text(
                                                        text = if (isCurrentSong) song.nowPlayingTitle() else song.displayTitle(),
                                                        fontSize = 14.5.sp,
                                                        fontWeight = if (isCurrentSong) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = if (isCurrentSong) Color.White else AuroraDesign.foreground,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                                    )
                                                } else {
                                                    Box(Modifier.size(46.dp)) {
                                                        Box(
                                                            modifier =
                                                                Modifier
                                                                    .fillMaxSize()
                                                                    .clip(RoundedCornerShape(3.dp))
                                                                    .border(1.dp, AuroraDesign.border, RoundedCornerShape(3.dp)),
                                                        ) {
                                                            MediaImage(model = song, modifier = Modifier.fillMaxSize())
                                                        }
                                                        ScheduledRepeatBadge(
                                                            count = scheduledRepeats,
                                                            modifier =
                                                                Modifier
                                                                    .align(Alignment.TopEnd)
                                                                    .offset(
                                                                        x = ScheduledRepeatBadgeSize / 2,
                                                                        y = -(ScheduledRepeatBadgeSize / 2),
                                                                    ),
                                                        )
                                                    }

                                                    Spacer(Modifier.width(9.dp))

                                                    Column(Modifier.weight(1f)) {
                                                        Text(
                                                            text = if (isCurrentSong) song.nowPlayingTitle() else song.displayTitle(),
                                                            fontSize = 14.5.sp,
                                                            fontWeight = if (isCurrentSong) FontWeight.SemiBold else FontWeight.Medium,
                                                            color = if (isCurrentSong) Color.White else AuroraDesign.foreground,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )

                                                        Text(
                                                            text = song.displayArtistName(),
                                                            modifier = Modifier.padding(top = 1.dp),
                                                            fontSize = 12.5.sp,
                                                            color = AuroraQueueArtistColor,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )

                                                        if (song.albumName.isNotBlank()) {
                                                            Text(
                                                                text = song.displayAlbumName(),
                                                                fontSize = 12.5.sp,
                                                                color = AuroraQueueCaptionColor,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    }

                                                    Spacer(Modifier.width(6.dp))

                                                    Text(
                                                        text = song.duration.asReadableDuration(),
                                                        fontSize = 12.5.sp,
                                                        color = if (isCurrentSong) Color.White else AuroraQueueCaptionColor,
                                                        maxLines = 1,
                                                    )

                                                    AuroraQueueItemMenu(
                                                        itemIndex = effectiveIndex,
                                                        queueIndex = queueRowCurrentIndex,
                                                        activeQueue = viewingActiveQueue,
                                                        isCurrentSong = isCurrentSong,
                                                        indexActionsEnabled = !queueIndexActionsPending,
                                                        hasNextSong =
                                                            viewingActiveQueue &&
                                                                position.current + 1 < playQueue.size,
                                                        onPlayAgainClick = {
                                                            playerViewModel.schedulePlayAgain(song.id.toString())
                                                        },
                                                        onPlayAgainLongClick = {
                                                            playAgainEditTarget =
                                                                ScheduledRepeatTarget(
                                                                    mediaId = song.id.toString(),
                                                                    title = song.displayTitle(),
                                                                    initialCount = scheduledRepeats,
                                                                )
                                                        },
                                                        onPauseAfterThisSongClick = {
                                                            playerViewModel.pauseAfterQueueItem(effectiveIndex)
                                                        },
                                                        onPlayNextClick = {
                                                            playNextQueueSong(song.key)
                                                        },
                                                        onLoadNextAndPauseClick = {
                                                            playerViewModel.loadNextSongAndPause()
                                                        },
                                                        onRemoveFromQueueClick = {
                                                            if (viewingActiveQueue) {
                                                                playerViewModel.removePosition(effectiveIndex)
                                                            } else {
                                                                val savedQueueId = viewedQueueId
                                                                val storedIndex = viewedQueueRows.indexByKey[song.key]
                                                                if (savedQueueId != null && storedIndex != null) {
                                                                    coroutineScope.launch {
                                                                        if (
                                                                            playerViewModel.removeNamedQueueItem(
                                                                                savedQueueId,
                                                                                storedIndex,
                                                                            )
                                                                        ) {
                                                                            viewedQueueRevision++
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        onAddToPlaylistClick = {
                                                            onAddToPlaylistClick(listOf(song))
                                                        },
                                                        onShareClick = {
                                                            onShareClick(song)
                                                        },
                                                        onDeleteFromDeviceClick = {
                                                            onDeleteSongClick(song)
                                                        },
                                                        onDetailsClick = {
                                                            onDetailsClick(song)
                                                        },
                                                    )
                                                }
                                            }
                                        } else {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .then(
                                                            if (queueCompactDrag) {
                                                                Modifier.height(QueueCompactRowHeight)
                                                            } else {
                                                                Modifier
                                                            },
                                                        ).padding(
                                                            horizontal = 8.dp,
                                                            vertical = if (queueCompactDrag) 0.dp else 8.dp,
                                                        ),
                                            ) {
                                                if (queueCompactDrag) {
                                                    Text(
                                                        text = if (isCurrentSong) song.nowPlayingTitle() else song.displayTitle(),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        overflow = TextOverflow.Ellipsis,
                                                        maxLines = 1,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                } else {
                                                    Box(Modifier.size(48.dp)) {
                                                        Box(
                                                            modifier =
                                                                Modifier
                                                                    .fillMaxSize()
                                                                    .clip(RoundedCornerShape(imageCornerRadius)),
                                                        ) {
                                                            Crossfade(
                                                                targetState = isPlaying && isCurrentSong,
                                                                modifier = Modifier.fillMaxSize(),
                                                            ) { isPlayingSong ->
                                                                if (isPlayingSong) {
                                                                    Box(
                                                                        contentAlignment = Alignment.Center,
                                                                        modifier =
                                                                            Modifier
                                                                                .fillMaxSize()
                                                                                .background(themeColors.primary),
                                                                    ) {
                                                                        AnimatedEqBars(
                                                                            color = themeColors.onPrimary,
                                                                            isPlaying = isPlaying,
                                                                            modifier = Modifier.size(16.dp),
                                                                        )
                                                                    }
                                                                } else {
                                                                    MediaImage(
                                                                        model = song,
                                                                        modifier = Modifier.fillMaxSize(),
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        ScheduledRepeatBadge(
                                                            count = scheduledRepeats,
                                                            modifier =
                                                                Modifier
                                                                    .align(Alignment.TopEnd)
                                                                    .offset(
                                                                        x = ScheduledRepeatBadgeSize / 2,
                                                                        y = -(ScheduledRepeatBadgeSize / 2),
                                                                    ),
                                                        )
                                                    }

                                                    Spacer(Modifier.width(16.dp))

                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Text(
                                                            text = if (isCurrentSong) song.nowPlayingTitle() else song.displayTitle(),
                                                            style = MaterialTheme.typography.titleMedium,
                                                            overflow = TextOverflow.Ellipsis,
                                                            maxLines = 1,
                                                        )

                                                        Text(
                                                            text = song.songInfo(),
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = contentColor.copy(alpha = 0.8f),
                                                            overflow = TextOverflow.Ellipsis,
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }

                                                Spacer(Modifier.width(8.dp))

                                                if (!queueLocked && queueQuery.isBlank()) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_drag_handle_24dp),
                                                        contentDescription = stringResource(R.string.reorder_action),
                                                        modifier =
                                                            Modifier
                                                                .size(if (queueCompactDrag) 28.dp else 48.dp)
                                                                .then(dragHandleModifier),
                                                    )
                                                }

                                                if (!queueCompactDrag) {
                                                    Spacer(Modifier.width(8.dp))

                                                    QueueItemMenu(
                                                        itemIndex = effectiveIndex,
                                                        queueIndex = queueRowCurrentIndex,
                                                        activeQueue = viewingActiveQueue,
                                                        indexActionsEnabled = !queueIndexActionsPending,
                                                        hasNextSong =
                                                            viewingActiveQueue &&
                                                                position.current + 1 < playQueue.size,
                                                        onPlayAgainClick = {
                                                            playerViewModel.schedulePlayAgain(song.id.toString())
                                                        },
                                                        onPlayAgainLongClick = {
                                                            playAgainEditTarget =
                                                                ScheduledRepeatTarget(
                                                                    mediaId = song.id.toString(),
                                                                    title = song.displayTitle(),
                                                                    initialCount = scheduledRepeats,
                                                                )
                                                        },
                                                        onPauseAfterThisSongClick = {
                                                            playerViewModel.pauseAfterQueueItem(effectiveIndex)
                                                        },
                                                        onPlayNextClick = {
                                                            playNextQueueSong(song.key)
                                                        },
                                                        onLoadNextAndPauseClick = {
                                                            playerViewModel.loadNextSongAndPause()
                                                        },
                                                        onRemoveFromQueueClick = {
                                                            if (viewingActiveQueue) {
                                                                playerViewModel.removePosition(effectiveIndex)
                                                            } else {
                                                                val savedQueueId = viewedQueueId
                                                                val storedIndex = viewedQueueRows.indexByKey[song.key]
                                                                if (savedQueueId != null && storedIndex != null) {
                                                                    coroutineScope.launch {
                                                                        if (
                                                                            playerViewModel.removeNamedQueueItem(
                                                                                savedQueueId,
                                                                                storedIndex,
                                                                            )
                                                                        ) {
                                                                            viewedQueueRevision++
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        onAddToPlaylistClick = {
                                                            onAddToPlaylistClick(listOf(song))
                                                        },
                                                        onShareClick = {
                                                            onShareClick(song)
                                                        },
                                                        onDeleteFromDeviceClick = {
                                                            onDeleteSongClick(song)
                                                        },
                                                        onDetailsClick = {
                                                            onDetailsClick(song)
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (aurora && !isCurrentSong) {
                                        HorizontalDivider(color = AuroraDesign.border)
                                    }
                                }
                            }
                        }
                    }
                    if (visibleQueueSongs.isEmpty() && displayQueue.isNotEmpty()) {
                        item(key = "queue_search_empty") {
                            Text(
                                text = stringResource(R.string.named_queue_search_empty),
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                color = themeColors.onSurfaceVariant,
                            )
                        }
                    }
                    if (viewingActiveQueue && isQueueEnded && playQueue.isNotEmpty()) {
                        item(key = "queue_end_footer") {
                            QueueEndFooter(
                                onReplay = playerViewModel::replayQueue,
                                onClear = {
                                    playerViewModel.clearQueue(QueueClearingBehavior.RemoveAllSongs)
                                },
                            )
                        }
                    }
                }
            }

            if (blockDragActive && blockDragOverlayRows.isNotEmpty()) {
                QueueBlockDragOverlay(
                    rows = blockDragOverlayRows,
                    anchorTopPx = {
                        blockDragAnchorVisualTopPx(
                            anchorInitialTopPx = blockDragAnchorInitialTop,
                            dragDeltaYPx = blockDragDelta.y,
                            grabExtraPx = blockDragGrabExtraPx,
                        )
                    },
                    aurora = aurora,
                    modifier = Modifier.matchParentSize().clipToBounds(),
                )
            }

            if (!displayedQueueLoading && displayQueue.isNotEmpty()) {
                QuickSearchBar(
                    query = queueQuery,
                    onQueryChange = { updateQueueQuery(it) },
                    placeholder = stringResource(R.string.aurora_queue_search),
                    anchorBottomChrome = true,
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .then(
                                if (followShellChrome) {
                                    // Shell destination: the pill and the mini player read the
                                    // same frame-synchronised IME height, so they move as one
                                    // block with the keyboard (no local tween).
                                    Modifier.searchPillChromeOffset()
                                } else {
                                    // Dialog-hosted queue: its own window owns the IME inset and
                                    // the shell chrome sits behind the scrim.
                                    Modifier.padding(bottom = searchBottomPadding)
                                },
                            ),
                )
            }

            AuroraSnackbarHost(
                hostState = snackbarHostState,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp)
                        .offset {
                            val anchorTop = FeedbackChromeAnchors.topEdgePx(rootView)
                            val gap = 8.dp.roundToPx()
                            val target =
                                if (anchorTop != null && queueBottomWindow > 0f && anchorTop < queueBottomWindow) {
                                    (queueBottomWindow - anchorTop).roundToInt() + gap
                                } else {
                                    (if (aurora) bottomPadding + 8.dp else 88.dp).roundToPx()
                                }
                            IntOffset(0, -target)
                        },
            )

            androidx.compose.animation.AnimatedVisibility(
                visible =
                    viewingActiveQueue &&
                        showLocateCurrentTrack &&
                        queueQuery.isBlank() &&
                        position.current in playQueue.indices,
                enter = fadeIn(auroraContentSwapTween()),
                exit = fadeOut(auroraContentSwapTween()),
                modifier =
                    Modifier
                        .align(if (aurora) Alignment.BottomEnd else Alignment.BottomCenter)
                        .then(
                            if (followShellChrome) {
                                Modifier.floatingChromeStackOffset(gap = 8.dp)
                            } else {
                                // Dialog-hosted queue: sit 8 dp above the dialog's own 48 dp search pill.
                                Modifier.padding(bottom = searchBottomPadding + 48.dp + 8.dp)
                            },
                        ).padding(end = if (aurora) 16.dp else 0.dp),
            ) {
                if (aurora) {
                    Surface(
                        modifier =
                            Modifier.feedbackBottomChromeAnchor().clickable(
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.go_to_current_track),
                                onClick = {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(position.current + queueContentOffset)
                                    }
                                },
                            ),
                        shape = RoundedCornerShape(50),
                        color = AuroraDesign.glass,
                        contentColor = AuroraDesign.foreground,
                        border = BorderStroke(1.dp, AuroraDesign.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_my_location_24dp),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.queue_locate_current),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = .02.em,
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                listState.animateScrollToItem(position.current + queueContentOffset)
                            }
                        },
                        contentPadding = ButtonDefaults.MediumContentPadding,
                        modifier = Modifier.feedbackBottomChromeAnchor(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_recenter_24dp),
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.go_to_current_track))
                    }
                }
            }
        }
    }

    val renameQueueId = if (viewingActiveQueue) activeNamedQueueId else viewedQueueId
    val renameQueueName = if (viewingActiveQueue) activeNamedQueueName else viewedQueueSummary?.name
    if (showRenameQueueDialog && renameQueueId != null && renameQueueName != null) {
        QueueNameDialog(
            title = stringResource(R.string.named_queue_rename_title),
            initialName = renameQueueName,
            onConfirm = { name ->
                showRenameQueueDialog = false
                playerViewModel.renameNamedQueueStrict(renameQueueId, name)
            },
            onDismiss = { showRenameQueueDialog = false },
        )
    }

    if (showRemoveQueueDialog && viewingActiveQueue && activeNamedQueueName != null) {
        ConfirmModal(
            title = stringResource(R.string.aurora_queue_remove_current_title, activeNamedQueueName),
            message = stringResource(R.string.aurora_queue_remove_current_message),
            confirmLabel = stringResource(R.string.remove_action),
            destructive = true,
            onConfirm = {
                showRemoveQueueDialog = false
                playerViewModel.removeActiveNamedQueue()
            },
            onDismissRequest = { showRemoveQueueDialog = false },
        )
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

    if (showQueuesManager) {
        AuroraQueuesManagerDialog(
            queues = namedQueues,
            activeQueueId = activeNamedQueueId,
            selectedQueueId = if (viewingActiveQueue) activeNamedQueueId else viewedQueueId,
            onDismiss = { showQueuesManager = false },
            onSelectQueue = { queueId ->
                showQueuesManager = false
                queueQuery = ""
                queueSearchOrigin = null
                pendingSearchRestore = null
                clearSelection()
                viewedTapQueueId = null
                viewedTapRowIndex = null
                viewedQueueId = queueId.takeUnless { it == activeNamedQueueId }
            },
            onReorder = playerViewModel::reorderNamedQueues,
            onChainFirst = playerViewModel::switchToFirstNamedQueue,
            onChainPrevious = playerViewModel::switchToPreviousNamedQueue,
            onChainNext = playerViewModel::switchToNextNamedQueue,
            onSaveCurrent = playerViewModel::saveCurrentQueueAs,
            onRename = playerViewModel::renameNamedQueue,
            onDelete = playerViewModel::deleteNamedQueue,
            onRemoveOthers = playerViewModel::deleteOtherNamedQueues,
            onMerge = playerViewModel::mergeNamedQueues,
        )
    }

    ObserveAsEvent(playerViewModel.namedQueueMessage) { message ->
        context.showToast(
            context.getString(message.messageRes, *message.formatArgs.toTypedArray()),
        )
    }
}

// Multi-drag selection bar: count plus explicit select-all/cancel actions.
@Composable
private fun QueueSelectionBar(
    selectedCount: Int,
    totalCount: Int,
    showMoveHint: Boolean,
    onSelectAll: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        shape = RoundedCornerShape(AuroraDesign.cornerRadius),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.queue_selection_count, selectedCount),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onSelectAll, enabled = selectedCount < totalCount) {
                    Text(stringResource(R.string.queue_select_all))
                }
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.queue_selection_cancel))
                }
            }
            if (showMoveHint && selectedCount < 2) {
                Text(
                    text = stringResource(R.string.queue_selection_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

// Reference .queue-head/.q-controls: queue selector (X removes the active saved queue)
// and the playback/queue controls. Every control is backed by real queue data or is
// explicitly disabled (save queue).
@Composable
private fun AuroraQueueHeader(
    queueSize: Int,
    queuePosition: Int,
    isPlaying: Boolean,
    durationText: String,
    queueName: String?,
    viewingActiveQueue: Boolean,
    loading: Boolean,
    notPlayingLabel: String,
    songCountText: String,
    queueLocked: Boolean,
    shuffleMode: Boolean,
    randomize: Boolean,
    repeatSettings: RepeatPolicy.State,
    onCloseClick: (() -> Unit)?,
    onOpenQueuesManager: () -> Unit,
    onRenameActiveQueue: () -> Unit,
    onResumeQueue: () -> Unit,
    onReshuffleQueue: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleQueueLock: (Boolean) -> Unit,
    onToggleShuffle: () -> Unit,
    onOpenRepeatOptions: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onClearQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 6.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(AuroraDesign.glass)
                        .border(1.dp, AuroraDesign.border, RoundedCornerShape(11.dp))
                        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.aurora_queues_title), onClick = onOpenQueuesManager)
                        .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = queueName ?: stringResource(R.string.queue_label),
                    modifier = Modifier.weight(1f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AuroraDesign.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!viewingActiveQueue) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = notPlayingLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AuroraDesign.foreground,
                        maxLines = 1,
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = .10f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard_arrow_down_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = AuroraDesign.secondary,
                )
            }
            if (onCloseClick != null) {
                Box(
                    modifier =
                        Modifier
                            .size(AuroraDesign.floatingCircleSize)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onCloseClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close_24dp),
                        contentDescription =
                            stringResource(
                                if (viewingActiveQueue && queueName != null) {
                                    R.string.aurora_queue_remove
                                } else {
                                    R.string.aurora_queue_close
                                },
                            ),
                        modifier = Modifier.size(24.dp),
                        tint = AuroraDesign.secondary,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = if (viewingActiveQueue) onTogglePlayPause else onResumeQueue,
                enabled = queueSize > 0,
            ) {
                Icon(
                    painter =
                        painterResource(
                            if (viewingActiveQueue && isPlaying) {
                                R.drawable.ic_pause_24dp
                            } else {
                                R.drawable.ic_play_24dp
                            },
                        ),
                    contentDescription =
                        stringResource(
                            when {
                                !viewingActiveQueue -> R.string.queue_resume_selected
                                isPlaying -> R.string.action_pause
                                else -> R.string.action_play
                            },
                        ),
                    modifier = Modifier.size(24.dp),
                    tint = Color.White,
                )
            }

            IconToggleButton(
                checked = queueLocked,
                onCheckedChange = onToggleQueueLock,
                colors =
                    IconButtonDefaults.iconToggleButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = AuroraDesign.muted,
                        checkedContainerColor = Color.Transparent,
                        checkedContentColor = if (Preferences.isAuroraAppearance) MaterialTheme.colorScheme.primary else Color.White,
                    ),
            ) {
                Icon(
                    painter = painterResource(if (queueLocked) R.drawable.ic_lock_24dp else R.drawable.ic_lock_open_24dp),
                    contentDescription = stringResource(R.string.action_toggle_queue_lock),
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                if (loading) {
                    Text(
                        text = stringResource(R.string.queue_timeline_loading),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AuroraDesign.foreground,
                    )
                } else {
                    Text(
                        text =
                            if (viewingActiveQueue) {
                                "${(queuePosition + 1).coerceIn(0, queueSize)} / $queueSize"
                            } else {
                                songCountText
                            },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AuroraDesign.foreground,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_timer_24dp),
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = AuroraQueueCaptionColor,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(text = durationText, fontSize = 12.sp, color = AuroraQueueCaptionColor)
                    }
                }
            }

            IconButton(onClick = onOpenQueuesManager) {
                Icon(
                    painter = painterResource(R.drawable.ic_save_24dp),
                    contentDescription = stringResource(R.string.aurora_queue_save),
                    modifier = Modifier.size(22.dp),
                )
            }

            OverflowMenu(
                items =
                    listOf(
                        MenuItem.Button.DropDown(
                            icon =
                                painterResource(
                                    when {
                                        randomize -> R.drawable.ic_randomize_24dp
                                        shuffleMode -> R.drawable.ic_shuffle_on_24dp
                                        else -> R.drawable.ic_play_in_order_24dp
                                    },
                                ),
                            text =
                                stringResource(
                                    when {
                                        randomize -> R.string.randomize_on
                                        shuffleMode -> R.string.shuffle_on
                                        else -> R.string.shuffle_off
                                    },
                                ),
                            visible = viewingActiveQueue,
                            onClick = onToggleShuffle,
                        ),
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_shuffle_on_24dp),
                            text = stringResource(R.string.reshuffle_queue),
                            enabled =
                                QueueReshufflePolicy.canReshuffle(
                                    shuffleEnabled = shuffleMode,
                                    mediaItemCount = queueSize,
                                    randomize = randomize,
                                ),
                            visible = viewingActiveQueue && queueSize > 0,
                            onClick = onReshuffleQueue,
                        ),
                        MenuItem.Button.DropDown(
                            icon = painterResource(repeatSettings.repeatIconRes()),
                            text =
                                stringResource(
                                    R.string.repeat_options_summary,
                                    stringResource(repeatSettings.songEnd.repeatLabelRes()),
                                    stringResource(repeatSettings.queueEnd.repeatLabelRes()),
                                ),
                            visible = viewingActiveQueue,
                            onClick = onOpenRepeatOptions,
                        ),
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_edit_24dp),
                            text = stringResource(R.string.named_queue_rename_title),
                            visible = queueName != null,
                            enabled = queueName != null,
                            onClick = onRenameActiveQueue,
                        ),
                        MenuItem.Divider,
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_playlist_add_24dp),
                            text = stringResource(R.string.action_add_to_playlist),
                            onClick = onAddToPlaylist,
                        ),
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_clear_all_24dp),
                            text = stringResource(R.string.clear_queue),
                            dangerous = true,
                            onClick = onClearQueue,
                        ),
                    ),
                colors = MenuDefaults.dropDownMenuColors(MaterialTheme.colorScheme.surfaceContainerHigh),
            )
        }

        HorizontalDivider(color = AuroraDesign.border)
    }
}

@Composable
private fun QueueEndFooter(
    onReplay: () -> Unit,
    onClear: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.queue_ended_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.queue_ended_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onReplay,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_play_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.replay_action))
                }
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.weight(1f),
                    colors =
                        ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_clear_all_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.clear_queue))
                }
            }
        }
    }
}

// Real queues manager: saved queues are loaded from Room, the active one is marked, and
private data class QueueDuplicateRequest(
    val requestedName: String,
    val existing: NamedQueueSummary,
    val renameTarget: NamedQueueSummary?,
)

// save/rename/delete/switch are all backed by the named-queue repository.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuroraQueuesManagerDialog(
    queues: List<NamedQueueSummary>,
    activeQueueId: String?,
    selectedQueueId: String?,
    onDismiss: () -> Unit,
    onSelectQueue: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    onChainFirst: () -> Unit,
    onChainPrevious: () -> Unit,
    onChainNext: () -> Unit,
    onSaveCurrent: (String, String?) -> Unit,
    onRename: (String, String, String?) -> Unit,
    onDelete: (String) -> Unit,
    onRemoveOthers: () -> Unit,
    onMerge: (sourceQueueId: String, targetQueueId: String, skipDuplicates: Boolean) -> Unit,
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveDraftName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<NamedQueueSummary?>(null) }
    var renameDraftName by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<NamedQueueSummary?>(null) }
    var mergeSource by remember { mutableStateOf<NamedQueueSummary?>(null) }
    var showRemoveOthers by remember { mutableStateOf(false) }
    var duplicateRequest by remember { mutableStateOf<QueueDuplicateRequest?>(null) }
    var replaceRequest by remember { mutableStateOf<QueueDuplicateRequest?>(null) }
    var reorderingQueues by remember { mutableStateOf<List<NamedQueueSummary>?>(null) }
    var draggedQueueId by remember { mutableStateOf<String?>(null) }
    val hapticFeedback = LocalHapticFeedback.current
    val reorderLabel = stringResource(R.string.reorder_action)
    val visibleQueues = reorderingQueues ?: queues
    val listState = rememberLazyListState()
    val reorderableListState =
        rememberReorderableLazyListState(listState) { from, to ->
            val current = reorderingQueues ?: queues
            val fromIndex = current.indexOfFirst { it.id == from.key }
            val toIndex = current.indexOfFirst { it.id == to.key }
            if (fromIndex < 0 || toIndex < 0 || fromIndex == toIndex) {
                return@rememberReorderableLazyListState
            }
            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            reorderingQueues =
                current.toMutableList().apply {
                    add(toIndex, removeAt(fromIndex))
                }
        }

    LaunchedEffect(queues) {
        val local = reorderingQueues ?: return@LaunchedEffect
        if (local.map { it.id } == queues.map { it.id }) {
            reorderingQueues = null
        }
    }
    LaunchedEffect(reorderingQueues, draggedQueueId) {
        if (reorderingQueues != null && draggedQueueId == null) {
            delay(1500.milliseconds)
            reorderingQueues = null
        }
    }

    AuroraSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.aurora_queues_title),
    ) {
        Column {
            if (visibleQueues.isEmpty()) {
                AuroraEmptyState(
                    title = stringResource(R.string.named_queue_none),
                    subtitle = stringResource(R.string.named_queue_none_summary),
                    iconRes = R.drawable.ic_queue_24dp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                ) {
                    items(visibleQueues, key = { it.id }) { queue ->
                        ReorderableItem(
                            state = reorderableListState,
                            key = queue.id,
                            modifier =
                                Modifier.animateItem(
                                    fadeInSpec = null,
                                    placementSpec = tween(220),
                                    fadeOutSpec = tween(180),
                                ),
                        ) { isDragging ->
                            NamedQueueRow(
                                queue = queue,
                                active = queue.id == activeQueueId,
                                selected = queue.id == selectedQueueId,
                                dragging = isDragging,
                                mergeEnabled = visibleQueues.size > 1,
                                dragHandleModifier =
                                    Modifier.draggableHandle(
                                        onDragStarted = {
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.GestureThresholdActivate,
                                            )
                                            draggedQueueId = queue.id
                                            reorderingQueues = queues
                                        },
                                        onDragStopped = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                            onReorder(
                                                (reorderingQueues ?: queues).map { it.id },
                                            )
                                            draggedQueueId = null
                                        },
                                    ),
                                reorderLabel = reorderLabel,
                                onOpen = { onSelectQueue(queue.id) },
                                onMerge = { mergeSource = queue },
                                onRename = {
                                    renameDraftName = null
                                    renameTarget = queue
                                },
                                onDelete = { deleteTarget = queue },
                            )
                        }
                    }
                }
            }

            if (activeQueueId != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TextButton(
                        onClick = onChainFirst,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.named_queue_chain_first))
                    }
                    TextButton(
                        onClick = onChainPrevious,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.named_queue_chain_previous))
                    }
                    TextButton(
                        onClick = onChainNext,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.named_queue_chain_next))
                    }
                }
            }

            HorizontalDivider(color = AuroraDesign.border)

            TextButton(
                onClick = {
                    saveDraftName = ""
                    showSaveDialog = true
                },
                modifier =
                    Modifier
                        .feedbackBottomChromeAnchor()
                        .padding(start = 10.dp, end = 10.dp, top = 4.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_save_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.named_queue_save_current), fontWeight = FontWeight.SemiBold)
            }

            if (queues.size > 1) {
                TextButton(
                    onClick = { showRemoveOthers = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier =
                        Modifier
                            .feedbackBottomChromeAnchor()
                            .padding(start = 10.dp, end = 10.dp, bottom = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.named_queue_remove_others_title),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = .04.em,
                    )
                }
            }
        }
    }

    if (showSaveDialog) {
        QueueNameDialog(
            title = stringResource(R.string.named_queue_save_title),
            initialName = saveDraftName,
            onConfirm = { name ->
                showSaveDialog = false
                val existing = queues.firstOrNull { it.name.equals(name, ignoreCase = true) }
                if (existing != null) {
                    duplicateRequest =
                        QueueDuplicateRequest(
                            requestedName = name,
                            existing = existing,
                            renameTarget = null,
                        )
                } else {
                    onSaveCurrent(name, null)
                }
            },
            onDismiss = {
                showSaveDialog = false
                saveDraftName = ""
            },
        )
    }

    renameTarget?.let { queue ->
        QueueNameDialog(
            title = stringResource(R.string.named_queue_rename_title),
            initialName = renameDraftName ?: queue.name,
            onConfirm = { name ->
                val existing =
                    queues.firstOrNull {
                        it.id != queue.id && it.name.equals(name, ignoreCase = true)
                    }
                renameTarget = null
                renameDraftName = null
                if (existing != null) {
                    duplicateRequest =
                        QueueDuplicateRequest(
                            requestedName = name,
                            existing = existing,
                            renameTarget = queue,
                        )
                } else {
                    onRename(queue.id, name, null)
                }
            },
            onDismiss = {
                renameTarget = null
                renameDraftName = null
            },
        )
    }

    duplicateRequest?.let { request ->
        ChoiceModal(
            title = stringResource(R.string.named_queue_duplicate_title),
            supportingText = stringResource(R.string.named_queue_duplicate_message, request.requestedName),
            options =
                listOf(
                    AuroraChoiceOption(
                        key = "replace",
                        label = stringResource(R.string.named_queue_replace_existing),
                        iconRes = R.drawable.ic_sync_24dp,
                    ),
                    AuroraChoiceOption(
                        key = "rename",
                        label = stringResource(R.string.named_queue_rename),
                        iconRes = R.drawable.ic_edit_24dp,
                    ),
                    AuroraChoiceOption(
                        key = "keep",
                        label = stringResource(R.string.named_queue_keep_both),
                        iconRes = R.drawable.ic_save_24dp,
                    ),
                ),
            onDismissRequest = { duplicateRequest = null },
            onSelect = { option ->
                duplicateRequest = null
                when (option.key) {
                    "replace" -> {
                        replaceRequest = request
                    }

                    "rename" -> {
                        if (request.renameTarget == null) {
                            saveDraftName = request.requestedName
                            showSaveDialog = true
                        } else {
                            renameTarget = request.renameTarget
                            renameDraftName = request.requestedName
                        }
                    }

                    else -> {
                        if (request.renameTarget == null) {
                            onSaveCurrent(request.requestedName, null)
                        } else {
                            onRename(request.renameTarget.id, request.requestedName, null)
                        }
                    }
                }
            },
        )
    }

    replaceRequest?.let { request ->
        ConfirmModal(
            title = stringResource(R.string.named_queue_replace_title),
            message =
                stringResource(
                    if (request.renameTarget == null) {
                        R.string.named_queue_replace_message
                    } else {
                        R.string.named_queue_rename_replace_message
                    },
                    request.existing.name,
                ),
            confirmLabel = stringResource(R.string.named_queue_replace_action),
            onConfirm = {
                replaceRequest = null
                if (request.renameTarget == null) {
                    onSaveCurrent(request.requestedName, request.existing.id)
                } else {
                    onRename(request.renameTarget.id, request.requestedName, request.existing.id)
                }
            },
            onDismissRequest = { replaceRequest = null },
        )
    }

    deleteTarget?.let { queue ->
        ConfirmModal(
            title = stringResource(R.string.named_queue_delete_title),
            message = stringResource(R.string.named_queue_delete_message, queue.name),
            confirmLabel = stringResource(R.string.delete_action),
            destructive = true,
            onConfirm = {
                onDelete(queue.id)
                deleteTarget = null
            },
            onDismissRequest = { deleteTarget = null },
        )
    }

    if (showRemoveOthers) {
        ConfirmModal(
            title = stringResource(R.string.named_queue_remove_others_title),
            message = stringResource(R.string.named_queue_remove_others_message, (queues.size - 1).coerceAtLeast(0)),
            confirmLabel = stringResource(R.string.remove_action),
            destructive = true,
            onConfirm = {
                onRemoveOthers()
                showRemoveOthers = false
            },
            onDismissRequest = { showRemoveOthers = false },
        )
    }
    mergeSource?.let { source ->
        NamedQueueMergeDialog(
            source = source,
            targets = queues.filterNot { it.id == source.id },
            onDismiss = { mergeSource = null },
            onMerge = { targetQueueId, skipDuplicates ->
                mergeSource = null
                onMerge(source.id, targetQueueId, skipDuplicates)
            },
        )
    }
}

@Composable
private fun NamedQueueRow(
    queue: NamedQueueSummary,
    active: Boolean,
    selected: Boolean,
    dragging: Boolean,
    mergeEnabled: Boolean,
    dragHandleModifier: Modifier,
    reorderLabel: String,
    onOpen: () -> Unit,
    onMerge: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { this.selected = selected }
                .clickable(enabled = !dragging, role = Role.Button, onClick = onOpen)
                .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(32.dp)
                    .then(dragHandleModifier)
                    .semantics { contentDescription = reorderLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_drag_handle_24dp),
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = AuroraDesign.muted,
            )
        }
        Box(
            modifier =
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (selected) Color.White else AuroraDesign.muted, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Color.White))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = queue.name,
                    fontSize = 15.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (active) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_play_24dp),
                        contentDescription = stringResource(R.string.named_queue_active),
                        modifier = Modifier.size(13.dp),
                        tint = Color.White,
                    )
                }
            }
            Text(
                text =
                    buildString {
                        append(stringResource(R.string.named_queue_items, queue.itemCount))
                        if (active) {
                            append(" · ")
                            append(stringResource(R.string.named_queue_active))
                        }
                    },
                fontSize = 12.sp,
                color = AuroraDesign.muted,
            )
        }
        IconButton(onClick = onMerge, enabled = !dragging && mergeEnabled) {
            Icon(
                painter = painterResource(R.drawable.ic_playlist_add_24dp),
                contentDescription = stringResource(R.string.named_queue_merge),
                modifier = Modifier.size(19.dp),
                tint = AuroraDesign.muted,
            )
        }
        IconButton(onClick = onRename, enabled = !dragging) {
            Icon(
                painter = painterResource(R.drawable.ic_edit_24dp),
                contentDescription = stringResource(R.string.named_queue_rename),
                modifier = Modifier.size(19.dp),
                tint = AuroraDesign.muted,
            )
        }
        IconButton(onClick = onDelete, enabled = !dragging) {
            Icon(
                painter = painterResource(R.drawable.ic_close_24dp),
                contentDescription = stringResource(R.string.named_queue_remove),
                modifier = Modifier.size(19.dp),
                tint = AuroraDesign.muted,
            )
        }
    }
}

@Composable
private fun QueueNameDialog(
    title: String,
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tooLongMessage = stringResource(R.string.named_queue_name_too_long, QueueNamePolicy.MAX_NAME_LENGTH)
    InputModal(
        title = title,
        onDismissRequest = onDismiss,
        onConfirm = onConfirm,
        initialValue = initialName,
        label = stringResource(R.string.named_queue_name_hint),
        maxLength = QueueNamePolicy.MAX_NAME_LENGTH,
        validation = { value -> if (value.length > QueueNamePolicy.MAX_NAME_LENGTH) tooLongMessage else null },
        confirmLabel = stringResource(R.string.action_save),
    )
}

// Compact reference overflow trigger (30 dp visual inside a 48 dp target); the
// menu items are the same real per-song actions as the dialog variant.
@Composable
private fun AuroraQueueItemMenu(
    itemIndex: Int,
    queueIndex: Int,
    activeQueue: Boolean,
    isCurrentSong: Boolean,
    indexActionsEnabled: Boolean,
    hasNextSong: Boolean,
    onPlayAgainClick: () -> Unit,
    onPlayAgainLongClick: () -> Unit,
    onPauseAfterThisSongClick: () -> Unit,
    onPlayNextClick: () -> Unit,
    onLoadNextAndPauseClick: () -> Unit,
    onRemoveFromQueueClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteFromDeviceClick: () -> Unit,
    onDetailsClick: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = { expanded = true }),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isCurrentSong) Color.White.copy(alpha = .10f) else MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(1.dp, if (isCurrentSong) Color.White.copy(alpha = .30f) else AuroraDesign.border, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert_24dp),
                contentDescription = stringResource(R.string.action_more),
                modifier = Modifier.size(16.dp),
                tint = if (isCurrentSong) Color.White else AuroraDesign.muted,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            val items =
                buildList {
                    if (activeQueue) {
                        add(
                            MenuItem.Button.DropDown(
                                icon = painterResource(R.drawable.ic_play_again_24dp),
                                text = stringResource(R.string.play_again_action),
                                onClick = onPlayAgainClick,
                                onLongClick = onPlayAgainLongClick,
                            ),
                        )
                        add(
                            MenuItem.Button.DropDown(
                                icon = painterResource(R.drawable.ic_stop_circle_24dp),
                                text = stringResource(R.string.queue_action_pause_after_this_song),
                                enabled = indexActionsEnabled && itemIndex >= queueIndex,
                                onClick = onPauseAfterThisSongClick,
                            ),
                        )
                    }
                    add(
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_queue_play_next_24dp),
                            text = stringResource(R.string.action_queue_next),
                            enabled = indexActionsEnabled && itemIndex != queueIndex,
                            onClick = onPlayNextClick,
                        ),
                    )
                    if (activeQueue) {
                        add(
                            MenuItem.Button.DropDown(
                                icon = painterResource(R.drawable.ic_next_24dp),
                                text = stringResource(R.string.queue_action_load_next_and_pause),
                                enabled = hasNextSong,
                                onClick = onLoadNextAndPauseClick,
                            ),
                        )
                    }
                    add(
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_remove_from_queue_24dp),
                            text = stringResource(R.string.action_remove_from_playing_queue),
                            enabled = indexActionsEnabled,
                            onClick = onRemoveFromQueueClick,
                        ),
                    )
                    add(
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_playlist_add_24dp),
                            text = stringResource(R.string.action_add_to_playlist),
                            onClick = onAddToPlaylistClick,
                        ),
                    )
                    add(
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_share_24dp),
                            text = stringResource(R.string.action_share),
                            onClick = onShareClick,
                        ),
                    )
                    add(
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_delete_24dp),
                            text = stringResource(R.string.action_delete_from_device),
                            onClick = onDeleteFromDeviceClick,
                        ),
                    )
                    add(
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_info_24dp),
                            text = stringResource(R.string.action_details),
                            onClick = onDetailsClick,
                        ),
                    )
                }
            items.forEach { item ->
                val longClick = item.onLongClick
                if (longClick != null) {
                    LongPressMenuItem(
                        text = item.text,
                        icon = item.icon,
                        onClick = {
                            item.onClick()
                            expanded = false
                        },
                        onLongClick = {
                            longClick()
                            expanded = false
                        },
                        enabled = item.enabled,
                        onLongClickLabel = stringResource(R.string.play_again_stepper_edit),
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text(item.text) },
                        leadingIcon = item.icon?.let { icon -> @Composable { Icon(painter = icon, contentDescription = null) } },
                        onClick = {
                            item.onClick()
                            expanded = false
                        },
                        enabled = item.enabled,
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueItemMenu(
    itemIndex: Int,
    queueIndex: Int,
    activeQueue: Boolean,
    indexActionsEnabled: Boolean,
    hasNextSong: Boolean,
    onPlayAgainClick: () -> Unit,
    onPlayAgainLongClick: () -> Unit,
    onPauseAfterThisSongClick: () -> Unit,
    onPlayNextClick: () -> Unit,
    onLoadNextAndPauseClick: () -> Unit,
    onRemoveFromQueueClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteFromDeviceClick: () -> Unit,
    onDetailsClick: () -> Unit,
) {
    OverflowMenu(
        items =
            buildList {
                if (activeQueue) {
                    add(
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_play_again_24dp),
                            text = stringResource(R.string.play_again_action),
                            onClick = onPlayAgainClick,
                            onLongClick = onPlayAgainLongClick,
                        ),
                    )
                    add(
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_stop_circle_24dp),
                            text = stringResource(R.string.queue_action_pause_after_this_song),
                            enabled = indexActionsEnabled && itemIndex >= queueIndex,
                            onClick = onPauseAfterThisSongClick,
                        ),
                    )
                }
                add(
                    MenuItem.Button.DropDown(
                        icon = painterResource(R.drawable.ic_queue_play_next_24dp),
                        text = stringResource(R.string.action_queue_next),
                        enabled = indexActionsEnabled && itemIndex != queueIndex,
                        onClick = onPlayNextClick,
                    ),
                )
                if (activeQueue) {
                    add(
                        MenuItem.Button.DropDown(
                            icon = painterResource(R.drawable.ic_next_24dp),
                            text = stringResource(R.string.queue_action_load_next_and_pause),
                            enabled = hasNextSong,
                            onClick = onLoadNextAndPauseClick,
                        ),
                    )
                }
                add(
                    MenuItem.Button.DropDown(
                        icon = painterResource(R.drawable.ic_remove_from_queue_24dp),
                        text = stringResource(R.string.action_remove_from_playing_queue),
                        enabled = indexActionsEnabled,
                        onClick = onRemoveFromQueueClick,
                    ),
                )
                add(
                    MenuItem.Button.DropDown(
                        icon = painterResource(R.drawable.ic_playlist_add_24dp),
                        text = stringResource(R.string.action_add_to_playlist),
                        onClick = onAddToPlaylistClick,
                    ),
                )
                add(
                    MenuItem.Button.DropDown(
                        icon = painterResource(R.drawable.ic_share_24dp),
                        text = stringResource(R.string.action_share),
                        onClick = onShareClick,
                    ),
                )
                add(
                    MenuItem.Button.DropDown(
                        icon = painterResource(R.drawable.ic_delete_24dp),
                        text = stringResource(R.string.action_delete_from_device),
                        onClick = onDeleteFromDeviceClick,
                    ),
                )
                add(
                    MenuItem.Button.DropDown(
                        icon = painterResource(R.drawable.ic_info_24dp),
                        text = stringResource(R.string.action_details),
                        onClick = onDetailsClick,
                    ),
                )
            },
        colors =
            MenuDefaults.dropDownMenuColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
    )
}

/**
 * Queue row surface with the same shape, background, border, shadow and content colour as a
 * Material 3 [Surface], but without clipping its children: the scheduled-repeat badge is centred
 * on the cover's top-right corner and must be allowed to draw outside the row bounds while the
 * row keeps its normal height.
 */
@Composable
private fun QueueRowSurface(
    shape: RoundedCornerShape,
    color: Color,
    contentColor: Color,
    border: BorderStroke?,
    shadowElevation: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier
                .then(if (shadowElevation > 0.dp) Modifier.shadow(shadowElevation, shape, clip = false) else Modifier)
                .then(if (border != null) Modifier.border(border, shape) else Modifier)
                .background(color = color, shape = shape),
        propagateMinConstraints = true,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}
