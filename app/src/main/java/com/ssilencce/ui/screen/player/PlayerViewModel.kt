package com.ssilencce.ui.screen.player

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import androidx.annotation.StringRes
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.liveData
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.ssilencce.R
import com.ssilencce.core.model.MediaEvent
import com.ssilencce.core.model.PaletteColor
import com.ssilencce.core.model.action.QueueClearingBehavior
import com.ssilencce.core.model.action.SongClickBehavior
import com.ssilencce.core.model.player.MetadataField
import com.ssilencce.core.model.player.PlayerColorScheme
import com.ssilencce.core.model.player.PlayerColorSchemeMode
import com.ssilencce.core.model.queue.QueueOpenAccepted
import com.ssilencce.core.model.queue.QueueSameSourceBehavior
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.core.model.shuffle.GroupShuffleMode
import com.ssilencce.core.model.shuffle.OpenShuffleMode
import com.ssilencce.core.model.shuffle.ShuffleGroupEntity
import com.ssilencce.core.model.shuffle.ShuffleModeState
import com.ssilencce.core.model.shuffle.ShuffleOperationState
import com.ssilencce.core.model.shuffle.SpecialShuffleMode
import com.ssilencce.data.SongProvider
import com.ssilencce.data.local.repository.NamedQueueCreateResult
import com.ssilencce.data.local.repository.NamedQueueLimitException
import com.ssilencce.data.local.repository.NamedQueueMaintenancePolicy
import com.ssilencce.data.local.repository.NamedQueueNameException
import com.ssilencce.data.local.repository.NamedQueueRepository
import com.ssilencce.data.local.repository.NamedQueueSnapshot
import com.ssilencce.data.local.repository.PlayAgainStore
import com.ssilencce.data.local.repository.QueueNamePolicy
import com.ssilencce.data.local.repository.QueueSourceStore
import com.ssilencce.data.local.repository.Repository
import com.ssilencce.data.local.room.NamedQueueEntity
import com.ssilencce.data.local.room.PlaylistEntity
import com.ssilencce.data.local.room.SongAppearanceDao
import com.ssilencce.data.local.room.SongAppearanceEntity
import com.ssilencce.data.local.room.SongPlaybackParamDao
import com.ssilencce.data.local.room.SongPlaybackParamEntity
import com.ssilencce.data.mapper.toSongs
import com.ssilencce.data.model.NamedQueueBrowser
import com.ssilencce.data.model.NamedQueueBrowserEntry
import com.ssilencce.data.model.QueuePosition
import com.ssilencce.data.model.QueueSong
import com.ssilencce.data.model.Song
import com.ssilencce.playback.NamedQueueChainPolicy
import com.ssilencce.playback.Playback
import com.ssilencce.playback.PlaybackStateWriter
import com.ssilencce.playback.ProgressObserver
import com.ssilencce.playback.QueueBatchMovePolicy
import com.ssilencce.playback.QueueReshufflePolicy
import com.ssilencce.playback.RepeatPolicy
import com.ssilencce.playback.RepeatUiTab
import com.ssilencce.playback.ShuffleStateHolder
import com.ssilencce.playback.getQueueItems
import com.ssilencce.playback.shuffle.ShuffleManager
import com.ssilencce.playback.toMediaItems
import com.ssilencce.ui.component.feedback.AuroraFeedback
import com.ssilencce.util.ACTIVE_NAMED_QUEUE_ID
import com.ssilencce.util.NOW_PLAYING_EXTRA_INFO
import com.ssilencce.util.Preferences
import com.ssilencce.util.REMEMBER_SHUFFLE_MODE
import com.ssilencce.util.REPEAT_JUMP_TO_FIRST_QUEUE
import com.ssilencce.util.REPEAT_QUEUE_END
import com.ssilencce.util.REPEAT_RESHUFFLE_ON_REPEAT
import com.ssilencce.util.REPEAT_RESUME_NEXT_QUEUE
import com.ssilencce.util.REPEAT_SONG_END
import com.ssilencce.util.REPEAT_UI_TAB
import com.ssilencce.util.TagWebsiteFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

const val QUEUE_DEBOUNCE = 100L

data class NamedQueueMessage(
    @StringRes val messageRes: Int,
    val formatArgs: List<Any> = emptyList(),
)

/**
 * Manual Now Playing background for one song. The song id keeps a value from the previous song
 * from being applied while the next one is loading.
 */
data class SongBackgroundColor(
    val songId: Long,
    val color: Int?,
)

@OptIn(FlowPreview::class)
@androidx.annotation.OptIn(UnstableApi::class)
class PlayerViewModel(
    private val context: Context,
    private val preferences: SharedPreferences,
    private val repository: Repository,
    private val namedQueueRepository: NamedQueueRepository,
    private val queueSourceStore: QueueSourceStore,
    private val playAgainStore: PlayAgainStore,
    private val songPlaybackParamDao: SongPlaybackParamDao,
    private val songAppearanceDao: SongAppearanceDao,
) : ViewModel(),
    Player.Listener {
    private val queueMutex = Mutex()
    private val progressObserver = ProgressObserver(intervalMs = 100)
    private val shuffleManager = ShuffleManager()
    private var mediaController: MediaController? = null

    private val _mediaEvent =
        MutableSharedFlow<MediaEvent>(
            replay = 0,
            extraBufferCapacity = 1,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
    val mediaEvent = _mediaEvent.asSharedFlow()

    private val _isPlayingFlow = MutableStateFlow(false)
    val isPlayingFlow = _isPlayingFlow.asStateFlow()
    val isPlaying get() = _isPlayingFlow.value

    private val _isQueueEndedFlow = MutableStateFlow(false)
    val isQueueEndedFlow = _isQueueEndedFlow.asStateFlow()
    val isQueueEnded get() = _isQueueEndedFlow.value

    private val _progressFlow = MutableStateFlow(C.TIME_UNSET)
    val progressFlow = _progressFlow.asStateFlow()
    val progress get() = progressFlow.value

    private val _durationFlow = MutableStateFlow(C.TIME_UNSET)
    val durationFlow = _durationFlow.asStateFlow()
    val duration get() = durationFlow.value

    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed = _playbackSpeed.asStateFlow()

    private val _abRepeat = MutableStateFlow<AbRepeatState?>(null)
    val abRepeat = _abRepeat.asStateFlow()

    private val _abRepeatStart = MutableStateFlow<Long?>(null)
    val abRepeatStart = _abRepeatStart.asStateFlow()

    private val _songPlaybackParams = MutableStateFlow<SongPlaybackParamEntity?>(null)
    val songPlaybackParams = _songPlaybackParams.asStateFlow()

    private val _songBackgroundColor = MutableStateFlow<SongBackgroundColor?>(null)
    val songBackgroundColor = _songBackgroundColor.asStateFlow()

    private val _songBackgroundPreview = MutableStateFlow<SongBackgroundColor?>(null)
    val songBackgroundPreview = _songBackgroundPreview.asStateFlow()

    private val _repeatModeFlow = MutableStateFlow(REPEAT_MODE_OFF)
    val repeatModeFlow = _repeatModeFlow.asStateFlow()
    val repeatMode get() = repeatModeFlow.value

    private val _repeatSettingsFlow = MutableStateFlow(Preferences.repeatState)
    val repeatSettingsFlow = _repeatSettingsFlow.asStateFlow()
    val repeatSettings get() = _repeatSettingsFlow.value

    private val _repeatUiTabFlow = MutableStateFlow(Preferences.repeatUiTab)
    val repeatUiTabFlow = _repeatUiTabFlow.asStateFlow()
    val repeatUiTab get() = _repeatUiTabFlow.value

    private val _repeatLoadNextPauseFlow =
        MutableStateFlow(Preferences.repeatSongEnd == RepeatPolicy.SongEnd.LoadNextAndPause)
    val repeatLoadNextPauseFlow = _repeatLoadNextPauseFlow.asStateFlow()
    val isRepeatLoadNextPauseActive get() = _repeatLoadNextPauseFlow.value

    private val _shuffleModeFlow = MutableStateFlow(false)
    val shuffleModeFlow = _shuffleModeFlow.asStateFlow()
    val shuffleModeEnabled get() = shuffleModeFlow.value

    private val _shuffleStateFlow = MutableStateFlow(ShuffleModeState.Off)
    val shuffleStateFlow = _shuffleStateFlow.asStateFlow()
    val shuffleState get() = _shuffleStateFlow.value

    private val _queueFlow = MutableStateFlow(emptyList<QueueSong>())
    val queueFlow = _queueFlow.asStateFlow()
    val queue get() = queueFlow.value

    private val _positionFlow = MutableStateFlow(QueuePosition.Undefined)
    val positionFlow = _positionFlow.asStateFlow()
    val position get() = positionFlow.value

    private val _currentSongFlow = MutableStateFlow(Song.emptySong)
    val currentSongFlow = _currentSongFlow.asStateFlow()
    val currentSong get() = currentSongFlow.value

    private val _lyricsFullscreen = MutableStateFlow(false)
    val lyricsFullscreen = _lyricsFullscreen.asStateFlow()
    val isLyricsFullscreen get() = _lyricsFullscreen.value

    fun setLyricsFullscreen(fullscreen: Boolean) {
        _lyricsFullscreen.value = fullscreen
    }

    /**
     * Shared state for Now Playing over a fullscreen background song video:
     * - [videoChromeHidden] is set by the active auto-hide controller (Aurora compose chrome or a
     *   legacy player) so the over-video lyric surfaces can switch to karaoke and the top-level
     *   lyrics controls can hide with the rest of the chrome;
     * - [videoLyricsNavigation] is set by the over-video lyrics surface while its navigation mode
     *   (full list, blurred video) is open so the player chrome hides and the video host blurs;
     * - [videoChromeInteraction] is emitted by Compose overlays that live outside the auto-hide
     *   surface (lyrics top controls, over-video lyric block) to restart its 4 s timer.
     */
    private val _videoChromeHidden = MutableStateFlow(false)
    val videoChromeHidden = _videoChromeHidden.asStateFlow()

    fun setVideoChromeHidden(hidden: Boolean) {
        if (_videoChromeHidden.value != hidden) {
            _videoChromeHidden.value = hidden
        }
    }

    private val _videoLyricsNavigation = MutableStateFlow(false)
    val videoLyricsNavigation = _videoLyricsNavigation.asStateFlow()

    fun setVideoLyricsNavigation(active: Boolean) {
        if (_videoLyricsNavigation.value != active) {
            _videoLyricsNavigation.value = active
        }
    }

    private val _videoChromeInteraction = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val videoChromeInteraction = _videoChromeInteraction.asSharedFlow()

    fun noteVideoChromeInteraction() {
        _videoChromeInteraction.tryEmit(Unit)
    }

    private val _videoChromeHideRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val videoChromeHideRequests = _videoChromeHideRequests.asSharedFlow()

    fun requestVideoChromeHide() {
        _videoChromeHideRequests.tryEmit(Unit)
    }

    private val _videoLyricsControlsBounds = MutableStateFlow<VideoLyricsControlsBounds?>(null)
    val videoLyricsControlsBounds = _videoLyricsControlsBounds.asStateFlow()

    fun setVideoLyricsControlsBounds(bounds: VideoLyricsControlsBounds?) {
        if (_videoLyricsControlsBounds.value != bounds) {
            _videoLyricsControlsBounds.value = bounds
        }
    }

    private val _nextSongFlow = MutableStateFlow(Song.emptySong)
    val nextSongFlow = _nextSongFlow.asStateFlow()
    val nextSong get() = nextSongFlow.value

    private val _colorScheme = MutableStateFlow(PlayerColorScheme.Unspecified)
    val colorSchemeFlow = _colorScheme.asStateFlow()
    val colorScheme get() = colorSchemeFlow.value

    private val _shuffleOperationState = MutableStateFlow(ShuffleOperationState())
    val shuffleOperationState = _shuffleOperationState.asStateFlow()

    private val _extraInfoFlow = MutableStateFlow<String?>(null)
    val extraInfoFlow = _extraInfoFlow.asStateFlow()

    private val _stopAfterPosition = Channel<Pair<String?, Boolean>>(Channel.BUFFERED)
    val stopAfterPosition = _stopAfterPosition.receiveAsFlow()

    private val _namedQueueMessage =
        MutableSharedFlow<NamedQueueMessage>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val namedQueueMessage = _namedQueueMessage.asSharedFlow()

    private val _queueMessage = MutableSharedFlow<Int>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val queueMessage = _queueMessage.asSharedFlow()

    private fun emitNamedQueueMessage(
        @StringRes messageRes: Int,
        vararg formatArgs: Any,
    ) {
        _namedQueueMessage.tryEmit(NamedQueueMessage(messageRes, formatArgs.toList()))
    }

    private val _appMessage =
        MutableSharedFlow<NamedQueueMessage>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val appMessage = _appMessage.asSharedFlow()

    private fun emitAppMessage(
        @StringRes messageRes: Int,
        vararg formatArgs: Any,
    ) {
        _appMessage.tryEmit(NamedQueueMessage(messageRes, formatArgs.toList()))
    }

    val namedQueuesFlow = namedQueueRepository.summariesFlow()

    private val _activeNamedQueueId = MutableStateFlow(preferences.getString(ACTIVE_NAMED_QUEUE_ID, null))
    val activeNamedQueueIdFlow = _activeNamedQueueId.asStateFlow()

    /**
     * Identifier of the named queue whose timeline produced [queueFlow]. It only advances when a
     * queue generation pass publishes a snapshot, so a preference change that precedes the
     * player timeline update never pairs the new queue id with rows of the previous queue.
     */
    private val _queueTimelineQueueId = MutableStateFlow(_activeNamedQueueId.value)
    val queueTimelineQueueIdFlow = _queueTimelineQueueId.asStateFlow()

    // A named-queue binding changed in preferences but the controller has not delivered the
    // matching timeline event yet. Queue generations wait for that event instead of tagging the
    // departing queue's rows with the new id.
    private var pendingQueueBinding = false

    /** Scheduled "Play again" counters of every saved queue, keyed by queue id then media id. */
    val allPlayAgainCountsFlow = playAgainStore.countsFlow

    /** Scheduled "Play again" counters of the active named queue, keyed by media id. */
    val playAgainCountsFlow =
        combine(playAgainStore.countsFlow, activeNamedQueueIdFlow) { counts, queueId ->
            if (queueId == null) emptyMap() else counts[queueId].orEmpty()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val repeatPreferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == REPEAT_SONG_END ||
                key == REPEAT_QUEUE_END ||
                key == REPEAT_JUMP_TO_FIRST_QUEUE ||
                key == REPEAT_RESUME_NEXT_QUEUE ||
                key == REPEAT_RESHUFFLE_ON_REPEAT
            ) {
                val state = Preferences.repeatState
                _repeatSettingsFlow.value = state
                _repeatLoadNextPauseFlow.value = state.songEnd == RepeatPolicy.SongEnd.LoadNextAndPause
                // Without a confirmed tab the compact/advanced layout follows the pair.
                _repeatUiTabFlow.value = Preferences.repeatUiTab
            }
            if (key == REPEAT_UI_TAB) {
                _repeatUiTabFlow.value = Preferences.repeatUiTab
            }
            if (key == ACTIVE_NAMED_QUEUE_ID) {
                val nextQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
                _activeNamedQueueId.value = nextQueueId
                pendingQueueBinding = nextQueueId != _queueTimelineQueueId.value
            }
        }

    init {
        preferences.registerOnSharedPreferenceChangeListener(repeatPreferenceListener)
    }

    private val internalJobs = mutableListOf<Job>()

    private data class PendingQueue(
        val queue: List<Song>,
        val position: Int,
        val startPlaying: Boolean,
        val shuffleMode: OpenShuffleMode,
        val source: QueueSource?,
        val startAtRequested: Boolean,
        val onQueueAccepted: ((QueueOpenAccepted) -> Unit)? = null,
    )

    private var pendingQueue: PendingQueue? = null
    private var queueRequestSequence = 0L

    override fun onCleared() {
        preferences.unregisterOnSharedPreferenceChangeListener(repeatPreferenceListener)
        progressObserver.stop()
        cancelInternalJobs()
    }

    fun setMediaController(mediaController: MediaController?) {
        if (this.mediaController == mediaController) return

        this.mediaController = mediaController
        cancelInternalJobs()
        _abRepeat.value = null
        _abRepeatStart.value = null
        _songPlaybackParams.value = null
        _songBackgroundColor.value = null
        _songBackgroundPreview.value = null

        if (mediaController != null) {
            _isPlayingFlow.value = mediaController.isPlaying
            _repeatModeFlow.value = mediaController.repeatMode
            _repeatSettingsFlow.value = Preferences.repeatState
            _repeatLoadNextPauseFlow.value =
                Preferences.repeatSongEnd == RepeatPolicy.SongEnd.LoadNextAndPause
            _shuffleModeFlow.value = mediaController.shuffleModeEnabled
            refreshSongPlaybackParams(mediaController.currentMediaItem)
            refreshSongBackgroundColor(mediaController.currentMediaItem?.mediaId?.toLongOrNull() ?: -1L)
            _shuffleStateFlow.value = resolveShuffleState(mediaController)

            // A reconnected controller can carry a different song or a position advanced while
            // paused in the background, when the progress observer is not running. Publish its
            // snapshot every time; contentDuration stays C.TIME_UNSET for an empty timeline or
            // an unknown duration.
            _progressFlow.value = mediaController.contentPosition
            _durationFlow.value = mediaController.contentDuration

            onGenerateQueue(mediaController)
            restoreAbRepeatState(mediaController)

            internalJobs +=
                mediaEvent
                    .filter { it == MediaEvent.MediaContentChanged }
                    .debounce(500.milliseconds)
                    .onEach { _ -> onGenerateQueue(mediaController, mediaContentChanged = true) }
                    .launchIn(viewModelScope)

            internalJobs +=
                combine(queueFlow, positionFlow)
                    { queue, position -> Pair(queue, position) }
                    .debounce(QUEUE_DEBOUNCE.milliseconds)
                    .onEach { (queue, position) ->
                        _currentSongFlow.value = queue.getOrElse(position.current) { Song.emptySong }
                        val nextIndex =
                            if (ShuffleStateHolder.state == ShuffleModeState.Randomize) {
                                // The randomize order picks the real next item; the queue list is
                                // the underlying timeline order.
                                mediaController.nextMediaItemIndex
                                    .takeIf { it in queue.indices }
                                    ?: position.next
                            } else {
                                position.next
                            }
                        _nextSongFlow.value = queue.getOrElse(nextIndex) { Song.emptySong }
                    }.launchIn(viewModelScope)

            internalJobs +=
                currentSongFlow
                    .debounce(500.milliseconds)
                    .distinctUntilChangedBy { it.id }
                    .onEach { song -> onGenerateExtraInfo(song) }
                    .launchIn(viewModelScope)

            internalJobs +=
                currentSongFlow
                    .distinctUntilChangedBy { it.id }
                    .onEach { song -> refreshSongBackgroundColor(song.id) }
                    .launchIn(viewModelScope)

            internalJobs +=
                isPlayingFlow
                    .onEach { isPlaying -> onSetIsPlaying(isPlaying) }
                    .launchIn(viewModelScope)

            // A launcher shortcut can start a cold activity before the controller connects.
            // Replay the deferred user action once the controller is available.
            pendingQueue?.let { pending ->
                pendingQueue = null
                openQueue(
                    pending.queue,
                    pending.position,
                    pending.startPlaying,
                    pending.shuffleMode,
                    pending.source,
                    pending.startAtRequested,
                    pending.onQueueAccepted,
                )
            }
        }
    }

    fun submitEvent(mediaEvent: MediaEvent) {
        _mediaEvent.tryEmit(mediaEvent)
    }

    private fun cancelInternalJobs() {
        internalJobs.forEach { it.cancel() }
        internalJobs.clear()
    }

    private fun onSetIsPlaying(isPlaying: Boolean) {
        if (isPlaying) {
            progressObserver.start {
                mediaController?.let { controller ->
                    _progressFlow.value = controller.contentPosition
                    _durationFlow.value = controller.contentDuration
                }
            }
        } else {
            progressObserver.stop()
        }
    }

    private fun resolveShuffleState(player: Player): ShuffleModeState =
        when {
            !player.shuffleModeEnabled -> ShuffleModeState.Off
            ShuffleStateHolder.state == ShuffleModeState.Randomize -> ShuffleModeState.Randomize
            else -> ShuffleModeState.Shuffle
        }

    fun onShuffleStateChanged(state: ShuffleModeState) {
        _shuffleStateFlow.value = state
        ShuffleStateHolder.update(state)
    }

    private fun onGenerateQueue(
        player: Player,
        mediaContentChanged: Boolean = false,
    ) = viewModelScope.launch {
        queueMutex.withLock {
            val activeQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
            if (pendingQueueBinding) return@withLock
            // Capture one timeline snapshot for this pass, immediately before reading
            // the queue, so removals and published flows refer to the same timeline.
            val queueTimeline = player.currentTimeline
            if (queueTimeline.isEmpty) {
                _queueFlow.value = emptyList()
                _queueTimelineQueueId.value = activeQueueId
                return@withLock
            }

            // Capture the player's current state.
            val shuffleState = resolveShuffleState(player)
            val shuffleModeEnabled = player.shuffleModeEnabled
            val shuffle = shuffleModeEnabled && shuffleState != ShuffleModeState.Randomize
            val playerIndex = player.currentMediaItemIndex

            val queueItems = player.getQueueItems(shuffle)

            val (mediaItems, indicesInTimeline, queuePositionIndex) =
                withContext(Dispatchers.Default) {
                    val mediaItems = ArrayList<MediaItem>(queueItems.size)
                    val indices = IntArray(queueItems.size)
                    var currentPos = -1

                    for (i in queueItems.indices) {
                        val (item, timelineIndex) = queueItems[i]
                        mediaItems.add(item)
                        indices[i] = timelineIndex
                        if (timelineIndex == playerIndex) {
                            currentPos = i
                        }
                    }
                    Triple(mediaItems, indices, currentPos)
                }

            val queuePosition =
                QueuePosition(
                    current = queuePositionIndex,
                    indicesInTimeline = indicesInTimeline,
                )

            // Retrieve existing songs for the given MediaItems and detect missing ones.
            val (songs, missingMediaItems) =
                withContext(IO) {
                    val result = repository.songsByMediaItems(mediaItems)

                    // Keep the published queue index-aligned with the player timeline: the
                    // repository omits MediaItems without a library row (stale extra-format
                    // entries, deleted files), and dropping those slots here while the position
                    // mapping still covers the whole timeline shifts every queue row, cover page
                    // and the current-song binding.
                    val resolvedSongs = result.first
                    val lastIndexByMediaId = HashMap<String, Int>(mediaItems.size)
                    mediaItems.forEachIndexed { itemIndex, item ->
                        lastIndexByMediaId[item.mediaId] = itemIndex
                    }
                    val occurrences = mutableMapOf<Long, Int>()
                    var resolvedIndex = 0
                    val queueSongs =
                        mediaItems.mapIndexed { index, mediaItem ->
                            val nextSong = resolvedSongs.getOrNull(resolvedIndex)
                            val matchesCurrent = nextSong != null && nextSong.id.toString() == mediaItem.mediaId
                            // The repository preserves item order. When the next resolved song
                            // belongs to a later MediaItem, this item has no library row; when it
                            // belongs to no later item, the MediaItem uses a tagged/external id.
                            val belongsToLaterItem =
                                nextSong != null &&
                                    (lastIndexByMediaId[nextSong.id.toString()] ?: -1) > index
                            val song =
                                when {
                                    nextSong == null -> {
                                        Song.emptySong
                                    }

                                    matchesCurrent || !belongsToLaterItem -> {
                                        resolvedIndex++
                                        nextSong
                                    }

                                    else -> {
                                        Song.emptySong
                                    }
                                }
                            val count = occurrences.getOrDefault(song.id, 0)
                            occurrences[song.id] = count + 1
                            QueueSong(key = song.id to count, song)
                        }
                    queueSongs to result.second
                }

            var stalePass = false
            if (mediaContentChanged && missingMediaItems.isNotEmpty()) {
                withContext(Dispatchers.Default) {
                    // Build a set of IDs representing missing (deleted) MediaItems.
                    val missingIds = missingMediaItems.mapTo(HashSet()) { it.mediaId }

                    // queueItems follows shuffle order when shuffle is enabled, so group
                    // missing items by their timeline index instead of their list position.
                    val missingTimelineIndices = BooleanArray(queueTimeline.windowCount)
                    for ((item, timelineIndex) in queueItems) {
                        if (item.mediaId in missingIds && timelineIndex in missingTimelineIndices.indices) {
                            missingTimelineIndices[timelineIndex] = true
                        }
                    }

                    // Identify contiguous ranges of missing timeline indices to remove them in batches.
                    val ranges = mutableListOf<IntRange>()
                    var start = -1

                    for (index in missingTimelineIndices.indices) {
                        if (missingTimelineIndices[index]) {
                            if (start == -1) {
                                // Beginning of a new missing range.
                                start = index
                            }
                        } else if (start != -1) {
                            // End of the current missing range.
                            ranges += (start until index)
                            start = -1
                        }
                    }
                    // If the last range extends to the end of the timeline, close it.
                    if (start != -1) ranges += (start until missingTimelineIndices.size)

                    withContext(Dispatchers.Main) {
                        if (player.currentTimeline !== queueTimeline ||
                            player.mediaItemCount != queueTimeline.windowCount
                        ) {
                            stalePass = true
                        } else {
                            // Remove ranges in reverse order to avoid index shifting issues.
                            for (range in ranges.asReversed()) {
                                player.removeMediaItems(range.first, range.last + 1)
                            }
                        }
                    }
                }
            }

            // A timeline, shuffle-order or queue-binding change during the IO lookup invalidated
            // this pass; only the pass that matches the settled player state may publish. Any of
            // those changes emits an event that queues the retry, so the list never renders an
            // intermediate order from a mid-switch timeline.
            val latestShuffleState = resolveShuffleState(player)
            val latestShuffle = player.shuffleModeEnabled && latestShuffleState != ShuffleModeState.Randomize
            val latestActiveQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
            val orderInputsChanged =
                player.currentTimeline !== queueTimeline ||
                    player.mediaItemCount != queueTimeline.windowCount ||
                    player.shuffleModeEnabled != shuffleModeEnabled ||
                    latestShuffleState != shuffleState ||
                    latestShuffle != shuffle ||
                    latestActiveQueueId != activeQueueId ||
                    pendingQueueBinding
            if (stalePass || orderInputsChanged) return@withLock

            if (mediaContentChanged && missingMediaItems.isNotEmpty()) {
                // The removed rows pointed at files that no longer resolve; their pending
                // "Play again" counters must not resurrect if the media id comes back.
                activeNamedQueueIdOrNull()?.let { queueId ->
                    playAgainStore.removeMediaIds(queueId, missingMediaItems.map { it.mediaId })
                }
            }

            // Update the queue with the valid songs and current positions.
            _queueFlow.value = songs
            _positionFlow.value = queuePosition
            _queueTimelineQueueId.value = activeQueueId
        }
    }

    /**
     * Settles the named-queue binding after a preference-only active-queue change that left the
     * live controller timeline untouched (Save current queue, or a rename replacing the active
     * queue). Those paths emit no timeline event, so publish the new binding immediately and
     * refresh the queue from the same live timeline instead of leaving a pending flag that never
     * clears.
     */
    private fun settleQueueBindingToLiveTimeline(
        player: Player?,
        queueId: String?,
    ) {
        val needsRefresh = pendingQueueBinding || _queueTimelineQueueId.value != queueId
        _queueTimelineQueueId.value = queueId
        pendingQueueBinding = false
        if (needsRefresh && player != null) {
            onGenerateQueue(player)
        }
    }

    private fun onGenerateExtraInfo(song: Song) =
        viewModelScope.launch(IO) {
            _extraInfoFlow.value =
                if (Preferences.displayExtraInfo) {
                    MetadataField
                        .getMetadataValue(
                            song = song,
                            fields =
                                Preferences.getExtraInfoContent(
                                    key = NOW_PLAYING_EXTRA_INFO,
                                    defaultContent = Preferences.getDefaultNowPlayingInfo(),
                                ),
                        )?.let { TagWebsiteFilter.forNowPlaying(it) }
                } else {
                    null
                }
        }

    override fun onEvents(
        player: Player,
        events: Player.Events,
    ) {
        val isPlayStateEvent =
            events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
            )
        val queueStructureChanged =
            events.containsAny(
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_POSITION_DISCONTINUITY,
            )
        if (isPlayStateEvent) {
            _isPlayingFlow.value = player.playWhenReady && player.isPlaying
            _isQueueEndedFlow.value =
                QueueEndPolicy.isEnded(
                    playbackStateEnded = player.playbackState == Player.STATE_ENDED,
                    mediaItemCount = player.mediaItemCount,
                )
            if (player.playbackState == Player.STATE_READY && !player.playWhenReady) {
                _progressFlow.value = player.contentPosition
                _durationFlow.value = player.contentDuration
            }
        }
        if (queueStructureChanged) {
            _isQueueEndedFlow.value = false
        }
        if (events.contains(Player.EVENT_REPEAT_MODE_CHANGED)) {
            _repeatModeFlow.value = player.repeatMode
            val state = Preferences.repeatState
            _repeatSettingsFlow.value = state
            _repeatLoadNextPauseFlow.value = state.songEnd == RepeatPolicy.SongEnd.LoadNextAndPause
        }
        if (events.contains(Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED)) {
            if (!events.contains(Player.EVENT_TIMELINE_CHANGED)) {
                onGenerateQueue(player)
            }
            _shuffleModeFlow.value = player.shuffleModeEnabled
            _shuffleStateFlow.value = resolveShuffleState(player)
        }
        if (events.contains(Player.EVENT_POSITION_DISCONTINUITY)) {
            if (!events.contains(Player.EVENT_TIMELINE_CHANGED)) {
                _positionFlow.value = position.setCurrentIndex(player.currentMediaItemIndex)
            }
            if (!player.playWhenReady) {
                _progressFlow.value = player.contentPosition
                _durationFlow.value = player.contentDuration
            }
        }
        if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            if (!events.contains(Player.EVENT_TIMELINE_CHANGED)) {
                _positionFlow.value = position.setCurrentIndex(player.currentMediaItemIndex)
            }
        }
        if (events.contains(Player.EVENT_TIMELINE_CHANGED)) {
            _shuffleStateFlow.value = resolveShuffleState(player)
            pendingQueueBinding = false
            onGenerateQueue(player)
        }
    }

    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
        _playbackSpeed.value = playbackParameters.speed
    }

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        // The service drops the loop on every song change; keep the menu/chip state in sync.
        _abRepeat.value = null
        _abRepeatStart.value = null
        refreshSongPlaybackParams(mediaItem)
    }

    private fun restoreAbRepeatState(controller: MediaController) =
        viewModelScope.launch {
            val result =
                try {
                    controller
                        .sendCustomCommand(
                            SessionCommand(Playback.GET_AB_REPEAT, Bundle.EMPTY),
                            Bundle.EMPTY,
                        ).await()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    return@launch
                }
            if (result.resultCode == SessionResult.RESULT_SUCCESS &&
                result.extras.getBoolean(Playback.EXTRA_AB_ACTIVE, false)
            ) {
                val startMs = result.extras.getLong(Playback.EXTRA_AB_START_MS, -1L)
                val endMs = result.extras.getLong(Playback.EXTRA_AB_END_MS, -1L)
                if (startMs >= 0L && endMs > startMs) {
                    _abRepeat.value = AbRepeatState(startMs, endMs)
                    _abRepeatStart.value = startMs
                }
            }
        }

    private fun refreshSongPlaybackParams(mediaItem: MediaItem?) {
        val songId = mediaItem?.mediaId?.toLongOrNull()
        if (songId == null) {
            _songPlaybackParams.value = null
            return
        }
        viewModelScope.launch {
            val params = withContext(IO) { songPlaybackParamDao.params(songId) }
            if (mediaController?.currentMediaItem?.mediaId?.toLongOrNull() == songId) {
                _songPlaybackParams.value = params
            }
        }
    }

    /**
     * Applies a playback speed to the active player without persisting it. Used by the lyrics sync
     * editor to slow the song down while stamping; the previous speed is restored on exit.
     */
    fun setTransientPlaybackSpeed(speed: Float) {
        val controller = mediaController ?: return
        if (!speed.isFinite() || speed <= 0f) return
        val current = controller.playbackParameters
        controller.playbackParameters = PlaybackParameters(speed, current.pitch)
    }

    fun setSongPlaybackParams(
        speed: Float,
        pitch: Float,
    ) = viewModelScope.launch {
        val controller = mediaController ?: return@launch
        val songId = controller.currentMediaItem?.mediaId?.toLongOrNull() ?: return@launch
        val params = SongPlaybackParamEntity(songId = songId, speed = speed, pitch = pitch)
        withContext(IO) { songPlaybackParamDao.upsert(params) }
        _songPlaybackParams.value = params
        controller.sendCustomCommand(
            SessionCommand(
                Playback.SET_SONG_PLAYBACK_PARAMS,
                Bundle().apply {
                    putLong(Playback.EXTRA_SONG_ID, songId)
                    putFloat(Playback.EXTRA_SONG_SPEED, speed)
                    putFloat(Playback.EXTRA_SONG_PITCH, pitch)
                },
            ),
            Bundle.EMPTY,
        )
    }

    fun resetSongPlaybackParams() =
        viewModelScope.launch {
            val controller = mediaController ?: return@launch
            val songId = controller.currentMediaItem?.mediaId?.toLongOrNull() ?: return@launch
            withContext(IO) { songPlaybackParamDao.delete(songId) }
            _songPlaybackParams.value = null
            controller.sendCustomCommand(
                SessionCommand(
                    Playback.RESET_SONG_PLAYBACK_PARAMS,
                    Bundle().apply { putLong(Playback.EXTRA_SONG_ID, songId) },
                ),
                Bundle.EMPTY,
            )
        }

    private fun refreshSongBackgroundColor(songId: Long) {
        if (songId <= 0L) {
            _songBackgroundColor.value = null
            return
        }
        viewModelScope.launch {
            val appearance = withContext(IO) { songAppearanceDao.appearance(songId) }
            if (currentSongFlow.value.id == songId) {
                _songBackgroundColor.value = SongBackgroundColor(songId, appearance?.backgroundColor)
            }
        }
    }

    fun songBackgroundColorFor(songId: Long): Int? = _songBackgroundColor.value?.takeIf { it.songId == songId }?.color

    fun songBackgroundPreviewFor(songId: Long): Int? = _songBackgroundPreview.value?.takeIf { it.songId == songId }?.color

    /** Stores (or removes with [color] = null) the manual backdrop for one song. */
    fun setSongBackgroundColor(
        songId: Long,
        color: Int?,
    ) {
        if (songId <= 0L) return
        // Update the visible state first so dismissing the picker never flashes the old color.
        if (currentSongFlow.value.id == songId) {
            _songBackgroundColor.value = SongBackgroundColor(songId, color)
        }
        _songBackgroundPreview.value = null
        viewModelScope.launch {
            withContext(IO) {
                if (color == null) {
                    songAppearanceDao.delete(songId)
                } else {
                    songAppearanceDao.upsert(SongAppearanceEntity(songId, color))
                }
            }
            Preferences.bumpSongAppearanceRevision()
            refreshNotificationAppearance()
        }
    }

    /** Live preview while the background picker is open; never persisted. */
    fun previewSongBackgroundColor(
        songId: Long,
        color: Int?,
    ) {
        _songBackgroundPreview.value =
            if (color == null) null else SongBackgroundColor(songId, color)
    }

    fun clearSongBackgroundPreview() {
        _songBackgroundPreview.value = null
    }

    private fun refreshNotificationAppearance() {
        val controller = mediaController ?: return
        viewModelScope.launch {
            runCatching {
                controller.sendCustomCommand(
                    SessionCommand(Playback.REFRESH_NOTIFICATION, Bundle.EMPTY),
                    Bundle.EMPTY,
                )
            }
        }
    }

    /**
     * Advances the player menu action through A → B → clear. The first call stages A, the second
     * arms the loop and a third (or the chip) clears it.
     */
    fun toggleAbRepeatPoint(): AbRepeatToggleResult {
        val controller = mediaController ?: return AbRepeatToggleResult.Unavailable
        if (_abRepeat.value != null) {
            clearAbRepeat()
            return AbRepeatToggleResult.Cleared
        }
        val position = controller.currentPosition.coerceAtLeast(0L)
        val start = _abRepeatStart.value
        if (start == null || position <= start) {
            _abRepeatStart.value = position
            return AbRepeatToggleResult.PointASet(position)
        }
        if (position - start < MIN_AB_REPEAT_RANGE_MS) {
            return AbRepeatToggleResult.TooClose
        }
        val end =
            controller.duration
                .takeIf { it > 0L }
                ?.let { position.coerceAtMost(it) }
                ?: position
        setAbRepeat(start, end)
        return AbRepeatToggleResult.RangeSet(start, end)
    }

    fun setAbRepeatStart(positionMs: Long) {
        if (positionMs < 0L) return
        clearAbRepeat()
        _abRepeatStart.value = positionMs
    }

    /**
     * Closes the A→B range at [positionMs]. Returns false when the range would be shorter than
     * [MIN_AB_REPEAT_RANGE_MS] or when no A point was staged.
     */
    fun setAbRepeatEnd(positionMs: Long): Boolean {
        val start = _abRepeatStart.value ?: return false
        if (positionMs - start < MIN_AB_REPEAT_RANGE_MS) return false
        setAbRepeat(start, positionMs)
        return true
    }

    fun setAbRepeat(
        startMs: Long,
        endMs: Long,
    ) {
        if (startMs < 0L || endMs - startMs < MIN_AB_REPEAT_RANGE_MS) return
        val controller = mediaController ?: return
        _abRepeatStart.value = startMs
        _abRepeat.value = AbRepeatState(startMs, endMs)
        controller.sendCustomCommand(
            SessionCommand(
                Playback.SET_AB_REPEAT,
                Bundle().apply {
                    putLong(Playback.EXTRA_AB_START_MS, startMs)
                    putLong(Playback.EXTRA_AB_END_MS, endMs)
                },
            ),
            Bundle.EMPTY,
        )
    }

    fun clearAbRepeat() {
        _abRepeat.value = null
        _abRepeatStart.value = null
        mediaController?.sendCustomCommand(
            SessionCommand(
                Playback.SET_AB_REPEAT,
                Bundle().apply { putLong(Playback.EXTRA_AB_END_MS, -1L) },
            ),
            Bundle.EMPTY,
        )
    }

    fun toggleFavorite() {
        mediaController?.sendCustomCommand(SessionCommand(Playback.TOGGLE_FAVORITE, Bundle.EMPTY), Bundle.EMPTY)
    }

    fun cycleRepeatMode() {
        mediaController?.sendCustomCommand(SessionCommand(Playback.CYCLE_REPEAT, Bundle.EMPTY), Bundle.EMPTY)
    }

    fun setRepeatSongEnd(mode: RepeatPolicy.SongEnd) {
        Preferences.repeatSongEnd = mode
    }

    /** Basic preset: both ends are written together so observers never see a mixed pair. */
    fun setRepeatPreset(
        songEnd: RepeatPolicy.SongEnd,
        queueEnd: RepeatPolicy.QueueEnd,
    ) {
        Preferences.setRepeatEnds(songEnd, queueEnd)
    }

    fun setRepeatQueueEnd(mode: RepeatPolicy.QueueEnd) {
        Preferences.repeatQueueEnd = mode
    }

    fun setRepeatJumpToFirstQueue(enabled: Boolean) {
        Preferences.repeatJumpToFirstQueue = enabled
    }

    fun setRepeatResumeNextQueue(enabled: Boolean) {
        Preferences.repeatResumeNextQueue = enabled
    }

    fun setRepeatReshuffleOnRepeat(enabled: Boolean) {
        Preferences.repeatReshuffleOnRepeat = enabled
    }

    /** Long-press shortcut: cycles the song-end choice without opening the sheet. */
    fun cycleRepeatSongEnd() {
        Preferences.repeatSongEnd = RepeatPolicy.SongEnd.next(repeatSettings.songEnd)
    }

    /** Persists the last confirmed repeat editor tab (Basic or Advanced). */
    fun setRepeatUiTab(tab: RepeatUiTab) {
        Preferences.repeatUiTab = tab
        _repeatUiTabFlow.value = tab
    }

    fun onRepeatLoadNextPauseChanged(active: Boolean) {
        _repeatLoadNextPauseFlow.value = active
    }

    fun toggleShuffleMode() {
        mediaController?.sendCustomCommand(SessionCommand(Playback.TOGGLE_SHUFFLE, Bundle.EMPTY), Bundle.EMPTY)
    }

    /** Direct shuffle choice from the shuffle modal; the service resolves the order. */
    fun setShuffleModeState(state: ShuffleModeState) {
        mediaController?.sendCustomCommand(
            SessionCommand(Playback.SET_SHUFFLE_STATE, Bundle.EMPTY),
            Bundle().apply { putString(Playback.EXTRA_SHUFFLE_STATE, state.value) },
        )
    }

    fun reshuffleQueue() =
        viewModelScope.launch {
            val controller = mediaController ?: return@launch
            if (controller.mediaItemCount == 0) {
                _queueMessage.tryEmit(R.string.reshuffle_queue_empty)
                return@launch
            }
            if (!QueueReshufflePolicy.canReshuffle(
                    shuffleEnabled = controller.shuffleModeEnabled,
                    mediaItemCount = controller.mediaItemCount,
                    randomize = shuffleState == ShuffleModeState.Randomize,
                )
            ) {
                _queueMessage.tryEmit(
                    if (shuffleState == ShuffleModeState.Randomize) {
                        R.string.reshuffle_queue_randomize
                    } else {
                        R.string.reshuffle_queue_shuffle_off
                    },
                )
                return@launch
            }
            val resultFuture =
                controller.sendCustomCommand(
                    SessionCommand(Playback.RESHUFFLE_QUEUE, Bundle.EMPTY),
                    Bundle.EMPTY,
                )
            val result =
                try {
                    resultFuture.await()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    SessionResult(SessionError.ERROR_UNKNOWN)
                }
            when (result.resultCode) {
                SessionResult.RESULT_SUCCESS -> _queueMessage.tryEmit(R.string.reshuffle_queue_done)
                SessionError.ERROR_INVALID_STATE -> _queueMessage.tryEmit(R.string.reshuffle_queue_shuffle_off)
                else -> _queueMessage.tryEmit(R.string.reshuffle_queue_failed)
            }
        }

    fun togglePlayPause() {
        mediaController?.let { controller ->
            if (isPlaying) {
                controller.pause()
            } else if (isAtEndedQueue(controller)) {
                restartCurrentItem(controller)
            } else {
                controller.play()
            }
        }
    }

    fun play() {
        mediaController?.let { controller ->
            if (isAtEndedQueue(controller)) {
                restartCurrentItem(controller)
            } else {
                controller.play()
            }
        }
    }

    fun replayQueue() {
        mediaController?.let { controller ->
            if (controller.mediaItemCount == 0) return
            // Logical queue position 0: with shuffle enabled this is the first item in the
            // current shuffled order, not necessarily timeline index 0.
            val firstIndex =
                QueueEndPolicy.replayTimelineIndex(
                    mappedFirstIndex = position.getIndexForPosition(0),
                    mediaItemCount = controller.mediaItemCount,
                )
            _isQueueEndedFlow.value = false
            controller.seekToDefaultPosition(firstIndex)
            controller.play()
        }
    }

    private fun isAtEndedQueue(controller: MediaController): Boolean =
        QueueEndPolicy.isEnded(
            playbackStateEnded = controller.playbackState == Player.STATE_ENDED,
            mediaItemCount = controller.mediaItemCount,
        )

    /**
     * Generic Play/toggle at an ended queue restarts the current (default) item, not the whole
     * queue. Footer Replay remains the action that restarts at logical queue position 0.
     */
    private fun restartCurrentItem(controller: MediaController) {
        if (controller.currentTimeline.isEmpty) return
        val index =
            QueueEndPolicy.restartTimelineIndex(
                mappedCurrentIndex = position.getIndexForPosition(position.current),
                mediaItemCount = controller.mediaItemCount,
                fallbackIndex = controller.currentMediaItemIndex,
            )
        if (!QueueEndPolicy.isValidTimelineIndex(index, controller.mediaItemCount)) return
        _isQueueEndedFlow.value = false
        controller.seekToDefaultPosition(index)
        controller.play()
    }

    fun confirmAudioFocus(requestId: String) =
        viewModelScope.launch {
            mediaController?.sendCustomCommand(
                SessionCommand(Playback.CONFIRM_AUDIO_FOCUS, Bundle.EMPTY),
                Bundle().apply { putString(Playback.EXTRA_AUDIO_FOCUS_REQUEST_ID, requestId) },
            )
        }

    fun cancelAudioFocus(requestId: String) =
        viewModelScope.launch {
            mediaController?.sendCustomCommand(
                SessionCommand(Playback.CANCEL_AUDIO_FOCUS, Bundle.EMPTY),
                Bundle().apply { putString(Playback.EXTRA_AUDIO_FOCUS_REQUEST_ID, requestId) },
            )
        }

    fun seekToNext() {
        mediaController?.let { controller ->
            if (!controller.hasNextMediaItem()) return
            _isQueueEndedFlow.value = false
            controller.seekToNext()
        }
    }

    fun seekToPrevious() {
        mediaController?.let { controller ->
            if (controller.currentMediaItemIndex == C.INDEX_UNSET) return
            _isQueueEndedFlow.value = false
            controller.seekToPrevious()
        }
    }

    fun seekForward() {
        mediaController?.let { controller ->
            if (controller.currentMediaItemIndex == C.INDEX_UNSET) return
            if (controller.playbackState == Player.STATE_ENDED) return
            if (!Preferences.isSeekControlsAvailable(controller.duration)) return
            val duration = controller.duration
            if (duration != C.TIME_UNSET && controller.currentPosition >= duration) return
            _isQueueEndedFlow.value = false
            controller.seekForward()
        }
    }

    fun seekBack() {
        mediaController?.let { controller ->
            if (controller.currentMediaItemIndex == C.INDEX_UNSET) return
            if (!Preferences.isSeekControlsAvailable(controller.duration)) return
            _isQueueEndedFlow.value = false
            controller.seekBack()
        }
    }

    fun seekTo(positionMillis: Long) {
        mediaController?.let { controller ->
            if (controller.playbackState == Player.STATE_ENDED &&
                controller.currentPosition == positionMillis
            ) {
                return
            }
            _isQueueEndedFlow.value = false
            controller.seekTo(positionMillis)
        }
    }

    fun generateExtraInfo() {
        onGenerateExtraInfo(currentSong)
    }

    fun playSongAt(newPosition: Int) {
        mediaController?.let { controller ->
            if (controller.currentTimeline.isEmpty) return
            val index = position.getIndexForPosition(newPosition)
            if (!QueueEndPolicy.isValidTimelineIndex(index, controller.mediaItemCount)) return
            _isQueueEndedFlow.value = false
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun playMediaId(
        mediaId: String,
        shuffleMode: Boolean = false,
    ) {
        mediaController?.let { controller ->
            // The timeline-change event drives the ended reset; do not clear it before an
            // effective media-item change is issued.
            controller.shuffleModeEnabled = shuffleMode
            controller.setMediaItem(
                MediaItem
                    .Builder()
                    .setMediaId(mediaId)
                    .build(),
                true,
            )
            controller.prepare()
            controller.play()
        }
    }

    /**
     * Starts or updates a source queue through the unified named-queue path.
     *
     * [startAtRequested] is the explicit single-song tap contract: the requested list (or single
     * song) replaces the source queue's content in the given order instead of merging with an
     * existing snapshot, and playback always starts at the requested song, playing, from 0. Other
     * entry points (play-all header, Play/Shuffle actions) keep the no-interruption rule for a
     * currently playing song that survives in the resulting queue.
     */
    fun openQueue(
        queue: List<Song>,
        position: Int = 0,
        startPlaying: Boolean = true,
        shuffleMode: OpenShuffleMode = OpenShuffleMode.Remember,
        source: QueueSource? = null,
        startAtRequested: Boolean = false,
        onQueueAccepted: ((QueueOpenAccepted) -> Unit)? = null,
    ) = viewModelScope.launch {
        val requestSequence = ++queueRequestSequence

        // A completed request is not success: only an actually applied timeline/activation may
        // report acceptance, and only while this request is still the newest one.
        fun notifyAccepted(queueId: String) {
            if (requestSequence == queueRequestSequence) {
                onQueueAccepted?.invoke(QueueOpenAccepted(queueId, source?.key))
            }
        }

        val controller = mediaController
        if (controller == null) {
            // Keep the last explicit request until setMediaController publishes a connection.
            if (requestSequence == queueRequestSequence) {
                pendingQueue =
                    PendingQueue(
                        queue,
                        position,
                        startPlaying,
                        shuffleMode,
                        source,
                        startAtRequested,
                        onQueueAccepted,
                    )
            }
            return@launch
        }
        var shuffleModeEnabled = controller.shuffleModeEnabled
        if (!preferences.getBoolean(REMEMBER_SHUFFLE_MODE, true)) {
            shuffleModeEnabled = false
        }
        val mediaItems = withContext(IO) { queue.toMediaItems() }
        if (requestSequence != queueRequestSequence) return@launch
        val resolvedShuffle =
            when (shuffleMode) {
                OpenShuffleMode.On -> true
                OpenShuffleMode.Off -> false
                OpenShuffleMode.Remember -> shuffleModeEnabled
            }
        if (mediaItems.isEmpty()) return@launch
        val targetIndex = position.coerceIn(mediaItems.indices)
        val targetMediaId = mediaItems[targetIndex].mediaId
        val activeQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
        val activeSource = activeQueueId?.let { queueId -> withContext(IO) { queueSourceStore.get(queueId) } }
        val sameActiveSource =
            source != null && activeQueueId != null && activeSource?.key == source.key
        val existingQueueId =
            when {
                sameActiveSource -> activeQueueId
                source != null -> withContext(IO) { sourceQueueId(source, activeQueueId) }
                else -> null
            }
        val existingQueue = existingQueueId?.let { queueId -> withContext(IO) { namedQueueRepository.queue(queueId) } }

        if (source != null && existingQueueId != null && existingQueue != null) {
            val sourceMediaIds = mediaItems.map { it.mediaId }
            // A single-song tap always plays the viewed list in its shown order: it neither
            // merges into an existing snapshot nor keeps another playing song over the tapped one.
            val merge = !startAtRequested && Preferences.queueSameSourceBehavior == QueueSameSourceBehavior.Merge
            val baseMediaIds =
                when {
                    !merge -> {
                        sourceMediaIds
                    }

                    existingQueueId == activeQueueId -> {
                        (0 until controller.mediaItemCount).map { controller.getMediaItemAt(it).mediaId }
                    }

                    else -> {
                        existingQueue.orderedItems().map { it.mediaId }
                    }
                }
            val targetMediaIds =
                if (merge) {
                    NamedQueueMaintenancePolicy.mergeMediaIds(
                        targetMediaIds = baseMediaIds,
                        sourceMediaIds = sourceMediaIds,
                        skipDuplicates = true,
                    )
                } else {
                    baseMediaIds
                }
            // Replace always rebuilds the queue from the source's current content, even when that
            // source is already active. Merge only appends missing source songs. Playback is kept
            // only when the song that is playing right now survives in the resulting queue; the
            // tapped song is not a substitute for that check.
            val currentMediaId = controller.currentMediaItem?.mediaId
            val preserveCurrentPlayback =
                !startAtRequested && currentMediaId != null && targetMediaIds.contains(currentMediaId)
            val startIndex =
                if (preserveCurrentPlayback) {
                    targetMediaIds.indexOf(currentMediaId)
                } else {
                    targetMediaIds
                        .indexOf(targetMediaId)
                        .takeIf { it >= 0 }
                        ?: targetIndex.coerceIn(0, (targetMediaIds.size - 1).coerceAtLeast(0))
                }
            val startPositionMs =
                if (preserveCurrentPlayback) controller.currentPosition.coerceAtLeast(0L) else 0L
            val shouldStartPlaying =
                if (preserveCurrentPlayback) controller.playWhenReady else startPlaying
            val snapshot =
                NamedQueueSnapshot(
                    mediaIds = targetMediaIds,
                    resumeIndex = startIndex,
                    resumePositionMs = startPositionMs,
                    repeatMode = controller.repeatMode,
                    shuffleEnabled = resolvedShuffle,
                )
            val updated = replaceActiveNamedQueueOrdered(existingQueueId, snapshot)
            if (updated == null) {
                emitNamedQueueMessage(R.string.named_queue_unavailable)
                return@launch
            }
            playAgainStore.retain(existingQueueId, targetMediaIds)
            withContext(IO) { queueSourceStore.put(existingQueueId, source) }
            if (existingQueueId == activeQueueId) {
                val applied =
                    applyActiveQueueTimeline(
                        controller = controller,
                        targetMediaIds = targetMediaIds,
                        startIndex = startIndex,
                        startPositionMs = startPositionMs,
                        startPlaying = shouldStartPlaying,
                        shuffleEnabled = resolvedShuffle,
                        preserveCurrentPlayback = preserveCurrentPlayback,
                    )
                if (!applied) {
                    emitNamedQueueMessage(R.string.named_queue_unavailable)
                } else {
                    notifyAccepted(existingQueueId)
                }
                return@launch
            }
            val activated =
                activateQueue(
                    controller = controller,
                    queueId = existingQueueId,
                    mediaIds = targetMediaIds,
                    startIndex = startIndex,
                    startPositionMs = startPositionMs,
                    repeatMode = snapshot.repeatMode,
                    shuffleEnabled = resolvedShuffle,
                    startPlaying = shouldStartPlaying,
                )
            if (!activated) {
                emitNamedQueueMessage(R.string.named_queue_unavailable)
            } else {
                notifyAccepted(existingQueueId)
            }
            return@launch
        }

        val queueName = source?.displayName ?: nextGenericQueueName()
        val snapshot =
            NamedQueueSnapshot(
                mediaIds = mediaItems.map { it.mediaId },
                resumeIndex = targetIndex,
                resumePositionMs = 0L,
                repeatMode = controller.repeatMode,
                shuffleEnabled = resolvedShuffle,
            )
        val created =
            withContext(IO) {
                runCatching {
                    namedQueueRepository.create(
                        requestedName = queueName,
                        snapshot = snapshot,
                        deleteLeastRecentWhenFull = Preferences.autoDeleteOldestNamedQueue,
                        protectedQueueId = activeQueueId,
                    )
                }.getOrNull()
            }
        if (requestSequence != queueRequestSequence) {
            created?.queue?.id?.let { queueId ->
                withContext(IO) { namedQueueRepository.delete(queueId) }
            }
            return@launch
        }
        if (created == null) {
            // Active-named invariant: if no queue could be created, the previous active queue,
            // its timeline and its playback intent stay exactly as they were. Never start an
            // unnamed playing queue as a fallback.
            emitAppMessage(R.string.named_queue_limit_reached, QueueNamePolicy.MAX_NAMED_QUEUES)
            return@launch
        }
        val createdQueue = created.queue
        withContext(IO) {
            if (source != null) {
                queueSourceStore.put(createdQueue.id, source)
            }
        }
        created.evictedQueueId?.let { evictedQueueId ->
            withContext(IO) { queueSourceStore.remove(evictedQueueId) }
            playAgainStore.clearQueue(evictedQueueId)
            emitAppMessage(R.string.named_queue_limit_evicted, QueueNamePolicy.MAX_NAMED_QUEUES)
        }
        val activated =
            activateQueue(
                controller = controller,
                queueId = createdQueue.id,
                mediaIds = snapshot.mediaIds,
                startIndex = createdQueue.resumeIndex,
                startPositionMs = createdQueue.resumePositionMs,
                repeatMode = createdQueue.repeatMode,
                shuffleEnabled = createdQueue.shuffleEnabled,
                startPlaying = startPlaying,
            )
        if (!activated) {
            withContext(IO) {
                queueSourceStore.remove(createdQueue.id)
                namedQueueRepository.delete(createdQueue.id)
            }
            emitNamedQueueMessage(R.string.named_queue_unavailable)
        } else {
            notifyAccepted(createdQueue.id)
        }
    }

    /**
     * Directly replaces a queue's snapshot. When it is the active queue, the mutation is ordered
     * through [PlaybackStateWriter] so an older queued playback snapshot cannot land after it.
     */
    private suspend fun replaceActiveNamedQueueOrdered(
        queueId: String,
        snapshot: NamedQueueSnapshot,
    ): NamedQueueEntity? =
        withContext(IO) {
            if (preferences.getString(ACTIVE_NAMED_QUEUE_ID, null) == queueId) {
                var result: NamedQueueEntity? = null
                PlaybackStateWriter.runOrdered {
                    result = namedQueueRepository.replace(queueId, snapshot)
                }
                result
            } else {
                namedQueueRepository.replace(queueId, snapshot)
            }
        }

    /** Queue that already owns [source], preferring the active binding and then the most recent. */
    private suspend fun sourceQueueId(
        source: QueueSource,
        activeQueueId: String?,
    ): String? {
        val candidateIds = queueSourceStore.queueIdsForSource(source.key)
        if (candidateIds.isEmpty()) return null
        val existingIds =
            candidateIds.filter { candidateId ->
                namedQueueRepository.queue(candidateId) != null
            }
        if (existingIds.isEmpty()) return null
        if (activeQueueId != null && activeQueueId in existingIds) return activeQueueId
        val summaries = namedQueueRepository.summaries()
        return existingIds
            .mapNotNull { candidateId -> summaries.firstOrNull { it.id == candidateId } }
            .maxByOrNull { it.updatedAt }
            ?.id
    }

    /**
     * Applies a source-derived queue to the already active timeline. Replace and Merge both end
     * with exactly [targetMediaIds]. When the currently playing item survives, items are
     * removed/moved/inserted around it so its identity, playhead and play/pause intent are kept;
     * otherwise the timeline is rebuilt and starts at the requested song. The named binding is
     * untouched because it is already the active queue.
     */
    private suspend fun applyActiveQueueTimeline(
        controller: MediaController,
        targetMediaIds: List<String>,
        startIndex: Int,
        startPositionMs: Long,
        startPlaying: Boolean,
        shuffleEnabled: Boolean,
        preserveCurrentPlayback: Boolean,
    ): Boolean {
        if (targetMediaIds.isEmpty()) return false
        if (targetMediaIds.size != targetMediaIds.toSet().size) return false
        val safeStartIndex = startIndex.coerceIn(0, targetMediaIds.lastIndex)
        if (!preserveCurrentPlayback) {
            val resolvedItems = resolveQueueMediaItems(targetMediaIds)
            if (resolvedItems.size != targetMediaIds.size) return false
            controller.shuffleModeEnabled = shuffleEnabled
            controller.setMediaItems(resolvedItems, safeStartIndex, startPositionMs)
            controller.playWhenReady = startPlaying
            if (startPlaying) controller.prepare()
            return true
        }

        val currentIds = (0 until controller.mediaItemCount).map { controller.getMediaItemAt(it).mediaId }
        if (currentIds == targetMediaIds) {
            controller.shuffleModeEnabled = shuffleEnabled
            controller.playWhenReady = startPlaying
            return true
        }

        val missingIds = targetMediaIds.filterNot { it in currentIds }
        val missingItems = if (missingIds.isEmpty()) emptyList() else resolveQueueMediaItems(missingIds)
        if (missingItems.size != missingIds.size) return false
        val missingById = missingItems.associateBy { it.mediaId }
        val targetSet = targetMediaIds.toHashSet()
        val playingIndex = controller.currentMediaItemIndex
        for (index in controller.mediaItemCount - 1 downTo 0) {
            if (index == playingIndex) continue
            if (controller.getMediaItemAt(index).mediaId !in targetSet) {
                controller.removeMediaItem(index)
            }
        }
        targetMediaIds.forEachIndexed { targetPosition, mediaId ->
            val found =
                (0 until controller.mediaItemCount).firstOrNull { index ->
                    controller.getMediaItemAt(index).mediaId == mediaId
                }
            if (found == null) {
                val item = missingById[mediaId] ?: return false
                controller.addMediaItem(targetPosition.coerceAtMost(controller.mediaItemCount), item)
            } else if (found != targetPosition) {
                controller.moveMediaItem(found, targetPosition)
            }
        }
        val playingMediaId = controller.currentMediaItem?.mediaId ?: return false
        val finalPlayingIndex = targetMediaIds.indexOf(playingMediaId)
        if (finalPlayingIndex < 0) return false
        controller.shuffleModeEnabled = shuffleEnabled
        controller.seekTo(finalPlayingIndex, startPositionMs)
        controller.playWhenReady = startPlaying
        return true
    }

    private suspend fun resolveQueueMediaItems(mediaIds: List<String>): List<MediaItem> =
        withContext(IO) {
            val requested =
                mediaIds.map { mediaId ->
                    MediaItem.Builder().setMediaId(mediaId).build()
                }
            val (songs, _) = repository.songsByMediaItems(requested)
            songs.toMediaItems()
        }

    private suspend fun activateQueue(
        controller: MediaController,
        queueId: String,
        mediaIds: List<String>,
        startIndex: Int,
        startPositionMs: Long,
        repeatMode: Int,
        shuffleEnabled: Boolean,
        startPlaying: Boolean,
    ): Boolean {
        val switched =
            switchToAutoCreatedQueue(
                controller = controller,
                queueId = queueId,
                mediaIds = mediaIds,
                startIndex = startIndex,
                startPositionMs = startPositionMs,
                repeatMode = repeatMode,
                shuffleEnabled = shuffleEnabled,
                startPlaying = startPlaying,
            )
        if (switched) {
            _activeNamedQueueId.value = queueId
            return true
        }
        // The session rejected the atomic switch (for example while casting): bind the queue and
        // fall back to the legacy in-place timeline replacement, so the previous queue is never
        // overwritten by the new timeline.
        val restoredItems = resolveQueueMediaItems(mediaIds)
        if (restoredItems.isEmpty()) return false
        preferences.edit { putString(ACTIVE_NAMED_QUEUE_ID, queueId) }
        _activeNamedQueueId.value = queueId
        controller.shuffleModeEnabled = shuffleEnabled
        controller.setMediaItems(
            restoredItems,
            startIndex.coerceIn(0, restoredItems.lastIndex),
            startPositionMs,
        )
        controller.playWhenReady = startPlaying
        controller.prepare()
        return true
    }

    private suspend fun switchToAutoCreatedQueue(
        controller: MediaController,
        queueId: String,
        mediaIds: List<String>,
        startIndex: Int,
        startPositionMs: Long,
        repeatMode: Int,
        shuffleEnabled: Boolean,
        startPlaying: Boolean,
    ): Boolean {
        val resultFuture =
            controller.sendCustomCommand(
                SessionCommand(
                    Playback.SWITCH_NAMED_QUEUE,
                    Bundle().apply {
                        putString("queueId", queueId)
                        putStringArrayList("mediaIds", ArrayList(mediaIds))
                        putInt("startIndex", startIndex)
                        putLong("startPositionMs", startPositionMs)
                        putInt("repeatMode", repeatMode)
                        putBoolean("shuffleEnabled", shuffleEnabled)
                        putBoolean("startPlaying", startPlaying)
                    },
                ),
                Bundle.EMPTY,
            )
        val result =
            try {
                resultFuture.await()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                SessionResult(SessionError.ERROR_UNKNOWN)
            }
        return result.resultCode == SessionResult.RESULT_SUCCESS &&
            result.extras.getBoolean("switched", false)
    }

    private suspend fun nextGenericQueueName(): String {
        val names = withContext(IO) { namedQueueRepository.summaries().map { it.name } }
        val template = context.getString(R.string.queue_source_generic)
        val prefix = template.substringBefore("%1\$d")
        val suffixPattern = Regex("^" + Regex.escape(prefix) + "(\\d+)$")
        val next =
            names
                .mapNotNull {
                    suffixPattern
                        .find(it)
                        ?.groupValues
                        ?.getOrNull(1)
                        ?.toIntOrNull()
                }.maxOrNull()
                ?.plus(1)
                ?: 1
        return context.getString(R.string.queue_source_generic, next)
    }

    fun openAndShuffleQueue(
        queue: List<Song>,
        source: QueueSource? = null,
    ) = openQueue(
        queue = queue,
        startPlaying = true,
        shuffleMode = OpenShuffleMode.On,
        source = source,
    )

    fun saveCurrentQueueAs(
        name: String,
        replaceQueueId: String? = null,
    ) = viewModelScope.launch {
        val controller = mediaController
        if (controller == null) {
            emitNamedQueueMessage(R.string.named_queue_no_playback)
            return@launch
        }
        val snapshot = controller.namedQueueSnapshot()
        if (snapshot.isEmpty) {
            emitNamedQueueMessage(R.string.named_queue_empty)
            return@launch
        }
        val previousActiveId = _activeNamedQueueId.value
        try {
            val result =
                withContext(IO) {
                    if (replaceQueueId != null) {
                        replaceActiveNamedQueueOrdered(replaceQueueId, snapshot)?.let { entity ->
                            NamedQueueCreateResult(entity)
                        }
                    } else {
                        namedQueueRepository.create(
                            requestedName = name,
                            snapshot = snapshot,
                            deleteLeastRecentWhenFull = Preferences.autoDeleteOldestNamedQueue,
                            protectedQueueId = _activeNamedQueueId.value,
                        )
                    }
                }
            if (result == null) {
                emitNamedQueueMessage(R.string.named_queue_unavailable)
                return@launch
            }
            val entity = result.queue
            if (result.evictedQueueId != null &&
                preferences.getString(ACTIVE_NAMED_QUEUE_ID, null) == result.evictedQueueId
            ) {
                preferences.edit { remove(ACTIVE_NAMED_QUEUE_ID) }
                _activeNamedQueueId.value = null
            }
            withContext(IO) {
                result.evictedQueueId?.let { queueSourceStore.remove(it) }
                if (previousActiveId != null && previousActiveId != entity.id) {
                    queueSourceStore.copy(previousActiveId, entity.id)
                }
            }
            result.evictedQueueId?.let { playAgainStore.clearQueue(it) }
            if (previousActiveId != null && previousActiveId != entity.id) {
                playAgainStore.copy(previousActiveId, entity.id)
            }
            playAgainStore.retain(entity.id, snapshot.mediaIds)
            preferences.edit { putString(ACTIVE_NAMED_QUEUE_ID, entity.id) }
            _activeNamedQueueId.value = entity.id
            settleQueueBindingToLiveTimeline(controller, entity.id)
            when {
                replaceQueueId != null -> {
                    emitNamedQueueMessage(R.string.named_queue_replaced, entity.name)
                }

                result.evictedQueueName != null -> {
                    emitNamedQueueMessage(
                        R.string.named_queue_saved_as_evicted,
                        entity.name,
                        result.evictedQueueName,
                    )
                }

                else -> {
                    emitNamedQueueMessage(R.string.named_queue_saved_as, entity.name)
                }
            }
        } catch (limit: NamedQueueLimitException) {
            emitNamedQueueMessage(R.string.named_queue_limit_reached, limit.limit)
        } catch (invalid: NamedQueueNameException) {
            emitNamedQueueNameError(invalid)
        }
    }

    fun switchToFirstNamedQueue() = chainToNamedQueue(NamedQueueChainPolicy.Direction.First)

    fun switchToPreviousNamedQueue() = chainToNamedQueue(NamedQueueChainPolicy.Direction.Previous)

    fun switchToNextNamedQueue() = chainToNamedQueue(NamedQueueChainPolicy.Direction.Next)

    private fun chainToNamedQueue(direction: NamedQueueChainPolicy.Direction) =
        viewModelScope.launch {
            val activeId =
                _activeNamedQueueId.value
                    ?: preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
            val controller = mediaController
            if (activeId == null || controller == null || controller.mediaItemCount == 0) {
                emitNamedQueueMessage(R.string.named_queue_chain_no_active)
                return@launch
            }
            val (activeQueue, orderedIds) =
                withContext(IO) {
                    namedQueueRepository.queue(activeId) to
                        namedQueueRepository.orderedQueueIds()
                }
            if (activeQueue == null) {
                emitNamedQueueMessage(R.string.named_queue_unavailable)
                return@launch
            }
            val namedMediaIds = activeQueue.orderedItems().map { it.mediaId }
            val timelineMediaIds =
                (0 until controller.mediaItemCount).map { index ->
                    controller.getMediaItemAt(index).mediaId
                }
            if (!NamedQueueChainPolicy.matchesTimeline(namedMediaIds, timelineMediaIds)) {
                emitNamedQueueMessage(R.string.named_queue_chain_not_current)
                return@launch
            }
            when (val result = NamedQueueChainPolicy.resolve(orderedIds, activeId, direction)) {
                is NamedQueueChainPolicy.Result.Target -> {
                    switchToNamedQueue(result.queueId)
                }

                NamedQueueChainPolicy.Result.Boundary -> {
                    emitNamedQueueMessage(
                        if (direction == NamedQueueChainPolicy.Direction.Previous) {
                            R.string.named_queue_chain_first_boundary
                        } else {
                            R.string.named_queue_chain_last_boundary
                        },
                    )
                }

                NamedQueueChainPolicy.Result.NoActive -> {
                    emitNamedQueueMessage(R.string.named_queue_chain_no_active)
                }
            }
        }

    fun switchToNamedQueue(queueId: String) {
        switchToNamedQueueInternal(queueId, null)
    }

    /**
     * Starts a browsed saved queue at the tapped row, keeping the active-named invariant.
     * [queueIndex] is the stored queue index; the switch rebuilds the player timeline in the saved
     * order and only seeks to that row, so the tapped song never becomes the first queue item.
     * A row tap plays the stored order that is being viewed, so shuffle is turned off instead of
     * re-applying the saved flag and reordering the list the user just tapped in.
     */
    fun playNamedQueueSong(
        queueId: String,
        queueIndex: Int,
    ) {
        switchToNamedQueueInternal(
            queueId = queueId,
            onResult = null,
            startIndexOverride = queueIndex,
            startPositionOverrideMs = 0L,
            emitLoadedMessage = false,
            shuffleEnabledOverride = false,
        )
    }

    /** Resolves a saved queue to playable rows and its resume index without touching playback. */
    suspend fun loadNamedQueueBrowser(queueId: String): NamedQueueBrowser =
        withContext(IO) {
            val queue =
                namedQueueRepository.queue(queueId)
                    ?: return@withContext NamedQueueBrowser(emptyList(), 0, false)
            val mediaIds = queue.orderedItems().map { it.mediaId }
            if (mediaIds.isEmpty()) {
                return@withContext NamedQueueBrowser(emptyList(), queue.queue.resumeIndex, queue.queue.shuffleEnabled)
            }
            val requestedItems =
                mediaIds.map { mediaId ->
                    MediaItem.Builder().setMediaId(mediaId).build()
                }
            val (songs, _) = repository.songsByMediaItems(requestedItems)
            val result = ArrayList<NamedQueueBrowserEntry>(songs.size)
            var songPointer = 0
            mediaIds.forEachIndexed { queueIndex, mediaId ->
                val song = songs.getOrNull(songPointer) ?: return@forEachIndexed
                if (song.id.toString() == mediaId) {
                    result += NamedQueueBrowserEntry(song, queueIndex)
                    songPointer++
                }
            }
            NamedQueueBrowser(result, queue.queue.resumeIndex, queue.queue.shuffleEnabled)
        }

    /** Persists the drag-and-drop order of the queue manager list. */
    fun reorderNamedQueues(orderedIds: List<String>) =
        viewModelScope.launch {
            withContext(IO) { namedQueueRepository.reorder(orderedIds) }
        }

    /** Moves one row inside a saved queue shown without activating it. */
    suspend fun moveNamedQueueItem(
        queueId: String,
        fromIndex: Int,
        toIndex: Int,
    ): Boolean = withContext(IO) { namedQueueRepository.moveItem(queueId, fromIndex, toIndex) }

    /** Moves one row of a shown saved queue directly after that queue's stored resume row. */
    suspend fun playNextNamedQueueItem(
        queueId: String,
        fromIndex: Int,
    ): Boolean = withContext(IO) { namedQueueRepository.moveItemAfterResume(queueId, fromIndex) }

    /** Removes one row from a saved queue shown without activating it. */
    suspend fun removeNamedQueueItem(
        queueId: String,
        index: Int,
    ): Boolean = withContext(IO) { namedQueueRepository.removeItem(queueId, index) }

    /** Restores a removed row at its previous index. */
    suspend fun insertNamedQueueItem(
        queueId: String,
        index: Int,
        mediaId: String,
    ): Boolean = withContext(IO) { namedQueueRepository.insertItem(queueId, index, mediaId) }

    /** Removes every row from a saved queue shown without activating it. */
    suspend fun clearNamedQueueItems(queueId: String): Boolean = withContext(IO) { namedQueueRepository.clearItems(queueId) }

    private fun switchToNamedQueueInternal(
        queueId: String,
        onResult: ((Boolean) -> Unit)?,
        playOnLoad: Boolean = true,
        startIndexOverride: Int? = null,
        startPositionOverrideMs: Long? = null,
        emitLoadedMessage: Boolean = true,
        shuffleEnabledOverride: Boolean? = null,
    ) = viewModelScope.launch {
        fun finish(success: Boolean) {
            onResult?.invoke(success)
        }

        try {
            val controller = mediaController
            if (controller == null) {
                emitNamedQueueMessage(R.string.named_queue_no_playback)
                finish(false)
                return@launch
            }
            val target = withContext(IO) { namedQueueRepository.queue(queueId) }
            if (target == null) {
                emitNamedQueueMessage(R.string.named_queue_unavailable)
                finish(false)
                return@launch
            }
            val targetItems = target.orderedItems()
            if (targetItems.isEmpty()) {
                emitNamedQueueMessage(R.string.named_queue_empty)
                finish(false)
                return@launch
            }

            // The service performs the save/switch atomically against the live player timeline.
            val resultFuture =
                controller.sendCustomCommand(
                    SessionCommand(
                        Playback.SWITCH_NAMED_QUEUE,
                        Bundle().apply {
                            putString("queueId", queueId)
                            putStringArrayList("mediaIds", ArrayList(targetItems.map { it.mediaId }))
                            putInt("startIndex", startIndexOverride ?: target.queue.resumeIndex)
                            putLong(
                                "startPositionMs",
                                startPositionOverrideMs ?: target.queue.resumePositionMs,
                            )
                            putInt("repeatMode", target.queue.repeatMode)
                            putBoolean(
                                "shuffleEnabled",
                                shuffleEnabledOverride ?: target.queue.shuffleEnabled,
                            )
                            putBoolean("playOnLoad", playOnLoad)
                        },
                    ),
                    Bundle.EMPTY,
                )
            val result =
                try {
                    resultFuture.await()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    SessionResult(SessionError.ERROR_UNKNOWN)
                }
            if (result.resultCode == SessionResult.RESULT_SUCCESS &&
                result.extras.getBoolean("switched", false)
            ) {
                _activeNamedQueueId.value = queueId
                if (emitLoadedMessage) {
                    emitNamedQueueMessage(R.string.named_queue_loaded)
                }
                finish(true)
            } else {
                emitNamedQueueMessage(R.string.named_queue_unavailable)
                finish(false)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            emitNamedQueueMessage(R.string.named_queue_unavailable)
            finish(false)
        }
    }

    fun renameNamedQueue(
        queueId: String,
        name: String,
        replaceQueueId: String? = null,
    ) = renameNamedQueueInternal(queueId, name, replaceQueueId, uniqueSuffixOnDuplicate = true)

    /** Header rename: rejects an existing name instead of silently adding a numeric suffix. */
    fun renameNamedQueueStrict(
        queueId: String,
        name: String,
    ) = renameNamedQueueInternal(queueId, name, replaceQueueId = null, uniqueSuffixOnDuplicate = false)

    private fun renameNamedQueueInternal(
        queueId: String,
        name: String,
        replaceQueueId: String?,
        uniqueSuffixOnDuplicate: Boolean,
    ) = viewModelScope.launch {
        try {
            val result =
                withContext(IO) {
                    namedQueueRepository.rename(
                        queueId = queueId,
                        requestedName = name,
                        replaceQueueId = replaceQueueId,
                        uniqueSuffixOnDuplicate = uniqueSuffixOnDuplicate,
                    )
                }
            if (result == null) {
                emitNamedQueueMessage(R.string.named_queue_unavailable)
            } else {
                if (replaceQueueId != null) {
                    withContext(IO) { queueSourceStore.remove(replaceQueueId) }
                    playAgainStore.clearQueue(replaceQueueId)
                }
                if (replaceQueueId != null && replaceQueueId == activeNamedQueueIdOrNull()) {
                    preferences.edit { remove(ACTIVE_NAMED_QUEUE_ID) }
                    _activeNamedQueueId.value = null
                    settleQueueBindingToLiveTimeline(mediaController, null)
                }
                emitNamedQueueMessage(R.string.named_queue_renamed_as, result.name)
            }
        } catch (invalid: NamedQueueNameException) {
            emitNamedQueueNameError(invalid)
        }
    }

    private fun emitNamedQueueNameError(error: NamedQueueNameException) {
        when (error.error) {
            QueueNamePolicy.Error.TooLong -> {
                emitNamedQueueMessage(
                    R.string.named_queue_name_too_long,
                    QueueNamePolicy.MAX_NAME_LENGTH,
                )
            }

            QueueNamePolicy.Error.Duplicate -> {
                emitNamedQueueMessage(R.string.named_queue_name_duplicate)
            }

            QueueNamePolicy.Error.Blank -> {
                emitNamedQueueMessage(R.string.named_queue_name_invalid)
            }
        }
    }

    /**
     * Removes a saved queue. Deleting the active queue hands playback to the most recently used
     * remaining queue, loaded paused at its saved song and position. When it was the last queue the
     * timeline is cleared and the media notification is dismissed so every queue surface shows its
     * empty state.
     */
    fun deleteNamedQueue(queueId: String) =
        viewModelScope.launch {
            val activeId =
                _activeNamedQueueId.value
                    ?: preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
            if (queueId == activeId) {
                removeActiveQueue(queueId)
            } else {
                val summary = withContext(IO) { namedQueueRepository.summaries().firstOrNull { it.id == queueId } }
                val snapshot = withContext(IO) { namedQueueRepository.queue(queueId) }
                withContext(IO) {
                    namedQueueRepository.delete(queueId)
                    queueSourceStore.remove(queueId)
                }
                playAgainStore.clearQueue(queueId)
                if (summary != null && snapshot != null) {
                    AuroraFeedback.showAction(R.string.named_queue_removed, summary.name) {
                        viewModelScope.launch(IO) {
                            namedQueueRepository.restore(snapshot)
                        }
                    }
                } else if (summary != null) {
                    AuroraFeedback.show(R.string.named_queue_removed, summary.name)
                }
            }
        }

    fun removeActiveNamedQueue() =
        viewModelScope.launch {
            val activeId =
                _activeNamedQueueId.value
                    ?: preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
                    ?: return@launch
            removeActiveQueue(activeId)
        }

    private suspend fun removeActiveQueue(activeId: String) {
        val queues = withContext(IO) { namedQueueRepository.summaries() }
        val removedName = queues.firstOrNull { it.id == activeId }?.name
        withContext(IO) {
            namedQueueRepository.delete(activeId)
            queueSourceStore.remove(activeId)
        }
        playAgainStore.clearQueue(activeId)
        preferences.edit { remove(ACTIVE_NAMED_QUEUE_ID) }
        _activeNamedQueueId.value = null
        if (removedName != null) {
            emitNamedQueueMessage(R.string.named_queue_removed, removedName)
        }
        val nextQueue = queues.filterNot { it.id == activeId }.maxByOrNull { it.updatedAt }
        if (nextQueue == null) {
            stopPlaybackAndClearQueue()
        } else {
            switchToNamedQueueInternal(
                queueId = nextQueue.id,
                onResult = { success ->
                    if (!success) {
                        viewModelScope.launch { stopPlaybackAndClearQueue() }
                    }
                },
                playOnLoad = false,
            )
        }
    }

    private suspend fun stopPlaybackAndClearQueue() {
        _isQueueEndedFlow.value = false
        val controller = mediaController ?: return
        controller.pause()
        controller.clearMediaItems()
        try {
            controller
                .sendCustomCommand(SessionCommand(Playback.CLOSE_NOTIFICATION, Bundle.EMPTY), Bundle.EMPTY)
                .await()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // The notification is already gone when the service does not accept the command.
        }
    }

    fun deleteOtherNamedQueues() =
        viewModelScope.launch {
            val activeQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null) ?: return@launch
            withContext(IO) { namedQueueRepository.deleteOthers(activeQueueId) }
            withContext(IO) { queueSourceStore.retainAll(listOf(activeQueueId)) }
            playAgainStore.clearOthers(activeQueueId)
        }

    fun mergeNamedQueues(
        sourceQueueId: String,
        targetQueueId: String,
        skipDuplicates: Boolean,
    ) = viewModelScope.launch {
        val result =
            withContext(IO) {
                namedQueueRepository.merge(
                    sourceQueueId = sourceQueueId,
                    targetQueueId = targetQueueId,
                    skipDuplicates = skipDuplicates,
                )
            }
        when {
            result == null -> {
                emitNamedQueueMessage(R.string.named_queue_merge_unavailable)
            }

            result.addedCount == 0 -> {
                emitNamedQueueMessage(R.string.named_queue_merge_no_changes, result.targetName)
            }

            else -> {
                emitNamedQueueMessage(
                    R.string.named_queue_merge_done,
                    result.targetName,
                    result.addedCount,
                )
            }
        }
    }

    private fun MediaController.namedQueueSnapshot(): NamedQueueSnapshot =
        NamedQueueSnapshot(
            mediaIds = (0 until mediaItemCount).map { getMediaItemAt(it).mediaId },
            resumeIndex = currentMediaItemIndex,
            resumePositionMs = currentPosition.coerceAtLeast(0L),
            repeatMode = repeatMode,
            shuffleEnabled = shuffleModeEnabled,
        )

    /**
     * Shuffle entry points replace the timeline without a source list, so they create a named
     * shuffle queue first. The outgoing queue is saved exactly; if creation is refused the old
     * queue/timeline stays active and the limit message is surfaced. The new queue is not bound
     * as active until the caller's player command succeeds.
     */
    private suspend fun createSessionQueueForShuffle(
        controller: MediaController,
        name: String,
        mediaItems: List<MediaItem>,
    ): String? {
        if (mediaItems.isEmpty()) return null
        val activeQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
        if (activeQueueId != null) {
            val outgoingSnapshot = controller.namedQueueSnapshot()
            withContext(IO) {
                PlaybackStateWriter.runOrdered {
                    namedQueueRepository.update(activeQueueId, outgoingSnapshot)
                }
            }
        }
        val snapshot =
            NamedQueueSnapshot(
                mediaIds = mediaItems.map { it.mediaId },
                resumeIndex = 0,
                resumePositionMs = 0L,
                repeatMode = controller.repeatMode,
                shuffleEnabled = true,
            )
        val created =
            withContext(IO) {
                runCatching {
                    namedQueueRepository.create(
                        requestedName = name,
                        snapshot = snapshot,
                        deleteLeastRecentWhenFull = Preferences.autoDeleteOldestNamedQueue,
                        protectedQueueId = activeQueueId,
                    )
                }.getOrNull()
            }
        if (created == null) {
            emitAppMessage(R.string.named_queue_limit_reached, QueueNamePolicy.MAX_NAMED_QUEUES)
            return null
        }
        created.evictedQueueId?.let { evictedQueueId ->
            withContext(IO) { queueSourceStore.remove(evictedQueueId) }
            playAgainStore.clearQueue(evictedQueueId)
            emitAppMessage(R.string.named_queue_limit_evicted, QueueNamePolicy.MAX_NAMED_QUEUES)
        }
        return created.queue.id
    }

    fun openShuffle(
        providers: List<SongProvider>,
        mode: GroupShuffleMode,
        entity: ShuffleGroupEntity,
    ) = liveData {
        val mediaItems =
            withContext(IO) {
                shuffleManager.shuffleByProvider(providers, mode, entity).toMediaItems()
            }
        if (mediaItems.isNotEmpty()) {
            mediaController?.let { controller ->
                val queueId =
                    createSessionQueueForShuffle(
                        controller = controller,
                        name = context.getString(R.string.shuffle_all_label),
                        mediaItems = mediaItems,
                    )
                if (queueId == null) {
                    emit(false)
                    return@liveData
                }
                val previousShuffleModeEnabled = controller.shuffleModeEnabled
                controller.shuffleModeEnabled = true
                val resultFuture =
                    controller.sendCustomCommand(
                        SessionCommand(Playback.SET_UNSHUFFLED_ORDER, Bundle.EMPTY),
                        Bundle.EMPTY,
                    )
                val result =
                    runCatching { resultFuture.await() }
                        .getOrDefault(SessionResult(SessionError.ERROR_UNKNOWN))
                if (result.resultCode == SessionResult.RESULT_SUCCESS) {
                    preferences.edit { putString(ACTIVE_NAMED_QUEUE_ID, queueId) }
                    _activeNamedQueueId.value = queueId
                    controller.setMediaItems(mediaItems)
                    controller.prepare()
                    controller.play()
                } else {
                    controller.shuffleModeEnabled = previousShuffleModeEnabled
                    withContext(IO) { namedQueueRepository.delete(queueId) }
                    emit(false)
                    return@liveData
                }
            }
            emit(true)
        } else {
            emit(false)
        }
    }

    /**
     * Orders one library source for the play-all header before its queue is opened. It never
     * touches the active queue, so a special mode chosen on Albums cannot reorder the playing
     * folder or playlist.
     */
    suspend fun orderSongsForPlayAll(
        songs: List<Song>,
        mode: SpecialShuffleMode,
    ): List<Song> = withContext(Dispatchers.Default) { shuffleManager.applySmartShuffle(songs, mode) }

    /**
     * Reorders only the current active queue. The playing item keeps its identity, playhead and
     * play/pause intent and becomes the first row; the remaining rows follow [mode]. No queue is
     * created, replaced or switched.
     */
    fun openSpecialShuffle(mode: SpecialShuffleMode) =
        viewModelScope.launch {
            if (!shuffleOperationState.value.isIdle) return@launch
            val controller = mediaController
            if (controller == null ||
                controller.mediaItemCount < 2 ||
                preferences.getString(ACTIVE_NAMED_QUEUE_ID, null) == null ||
                !controller.isCommandAvailable(Player.COMMAND_CHANGE_MEDIA_ITEMS)
            ) {
                _queueMessage.tryEmit(R.string.shuffle_mode_queue_reorder_failed)
                return@launch
            }
            _shuffleOperationState.value = ShuffleOperationState(mode, ShuffleOperationState.Status.InProgress)
            try {
                val itemCount = controller.mediaItemCount
                val mediaItems = (0 until itemCount).map { controller.getMediaItemAt(it) }
                val mediaIds = mediaItems.map { it.mediaId }
                val currentMediaId = controller.currentMediaItem?.mediaId
                val timelineSongs =
                    withContext(IO) {
                        val (resolvedSongs, _) = repository.songsByMediaItems(mediaItems)
                        val songsByMediaId = resolvedSongs.associateBy { it.id.toString() }
                        mediaItems.map { item -> songsByMediaId[item.mediaId] ?: Song.emptySong }
                    }
                val currentIds = (0 until controller.mediaItemCount).map { controller.getMediaItemAt(it).mediaId }
                if (currentIds != mediaIds || controller.currentMediaItem?.mediaId != currentMediaId) {
                    _queueMessage.tryEmit(R.string.shuffle_mode_queue_reorder_failed)
                    return@launch
                }
                val currentIndex =
                    controller.currentMediaItemIndex.takeIf { it in 0 until itemCount } ?: 0
                val targetOrder =
                    withContext(Dispatchers.Default) {
                        shuffleManager.orderActiveQueue(timelineSongs, currentIndex, mode)
                    }
                if (targetOrder.size != itemCount) {
                    _queueMessage.tryEmit(R.string.shuffle_mode_queue_reorder_failed)
                    return@launch
                }
                val moves = reorderMoves(targetOrder)
                if (moves.isEmpty() && !controller.shuffleModeEnabled) return@launch
                val applied = applyQueueOrderInPlace(controller, moves)
                _queueMessage.tryEmit(
                    if (applied) {
                        R.string.shuffle_mode_queue_reordered
                    } else {
                        R.string.shuffle_mode_queue_reorder_failed
                    },
                )
            } finally {
                _shuffleOperationState.value = ShuffleOperationState()
            }
        }

    private fun reorderMoves(targetOrder: List<Int>): List<QueueBatchMovePolicy.Move> {
        val current = MutableList(targetOrder.size) { it }
        val moves = mutableListOf<QueueBatchMovePolicy.Move>()
        targetOrder.forEachIndexed { targetIndex, originalIndex ->
            val fromIndex = current.indexOf(originalIndex)
            if (fromIndex != targetIndex) {
                moves += QueueBatchMovePolicy.Move(from = fromIndex, to = targetIndex)
                current.add(targetIndex, current.removeAt(fromIndex))
            }
        }
        return moves
    }

    private suspend fun applyQueueOrderInPlace(
        controller: MediaController,
        moves: List<QueueBatchMovePolicy.Move>,
    ): Boolean {
        // The criterion order is the play order; a live shuffle/randomize order would override
        // it. The service turns shuffle off and applies the moves in one command so the queue
        // list never renders the old shuffle order between two commands.
        val result =
            awaitCustomCommand(
                controller = controller,
                command =
                    SessionCommand(
                        Playback.MOVE_QUEUE_BLOCK,
                        Bundle().apply {
                            putIntArray(
                                Playback.EXTRA_MOVE_FROM_INDICES,
                                moves.map { it.from }.toIntArray(),
                            )
                            putIntArray(
                                Playback.EXTRA_MOVE_TO_INDICES,
                                moves.map { it.to }.toIntArray(),
                            )
                            putString(Playback.EXTRA_SHUFFLE_STATE, ShuffleModeState.Off.value)
                        },
                    ),
                extras = Bundle.EMPTY,
            )
        return result == SessionResult.RESULT_SUCCESS
    }

    private suspend fun awaitCustomCommand(
        controller: MediaController,
        command: SessionCommand,
        extras: Bundle,
    ): Int =
        try {
            controller.sendCustomCommand(command, extras).await().resultCode
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            SessionError.ERROR_UNKNOWN
        }

    fun openPlaylist(
        playlist: PlaylistEntity,
        startPlaying: Boolean = true,
        shuffleMode: OpenShuffleMode = OpenShuffleMode.Off,
    ) = viewModelScope.launch {
        val songs =
            withContext(IO) {
                repository.playlistSongs(playlist.playListId).toSongs()
            }
        openQueue(
            songs,
            startPlaying = startPlaying,
            shuffleMode = shuffleMode,
            source = QueueSource.playlist(playlist.playListId, playlist.playlistName),
        )
    }

    fun openSongs(
        position: Int,
        songs: List<Song>,
        behavior: SongClickBehavior,
        source: QueueSource? = null,
    ) {
        when (behavior) {
            SongClickBehavior.PlayWholeList -> {
                openQueue(
                    songs,
                    position,
                    shuffleMode = OpenShuffleMode.Off,
                    source = source,
                    startAtRequested = true,
                )
            }

            SongClickBehavior.PlayOnlyThisSong -> {
                val selectedSong = songs.getOrNull(position)
                if (selectedSong != null) {
                    openQueue(
                        listOf(selectedSong),
                        shuffleMode = OpenShuffleMode.Off,
                        source = source,
                        startAtRequested = true,
                    )
                }
            }

            SongClickBehavior.QueueNext -> {
                val selectedSong = songs.getOrNull(position)
                if (selectedSong != null) {
                    queueNext(selectedSong)
                }
            }

            SongClickBehavior.EnqueueAtEnd -> {
                val selectedSong = songs.getOrNull(position)
                if (selectedSong != null) {
                    enqueue(selectedSong)
                }
            }
        }
    }

    fun queueNext(song: Song) = addToActiveQueue(listOf(song), afterCurrent = true)

    fun queueNext(songs: List<Song>) = addToActiveQueue(songs, afterCurrent = true)

    fun enqueue(
        song: Song,
        toPosition: Int = -1,
    ) = addToActiveQueue(listOf(song), afterCurrent = false)

    fun enqueue(songs: List<Song>) = addToActiveQueue(songs, afterCurrent = false)

    /**
     * Add-to-queue and play-next always edit the active named queue. No queue is created; without
     * an active queue the request is ignored with a message. The requested songs form one unique
     * block in request order. Existing copies are moved instead of duplicated, unrequested songs
     * (including the current item) stay in place, and the current item is never removed: when it is
     * itself requested it is moved with moveMediaItem, keeping its identity, playhead and
     * play/pause intent.
     */
    private fun addToActiveQueue(
        songs: List<Song>,
        afterCurrent: Boolean,
    ) = viewModelScope.launch {
        val controller = mediaController
        if (controller == null) {
            _queueMessage.tryEmit(R.string.queue_action_unavailable)
            return@launch
        }
        val activeQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
        val activeQueue = activeQueueId?.let { queueId -> withContext(IO) { namedQueueRepository.queue(queueId) } }
        if (activeQueueId == null || activeQueue == null) {
            _queueMessage.tryEmit(R.string.queue_action_unavailable)
            return@launch
        }
        val requested = songs.distinctBy { it.id }
        if (requested.isEmpty()) return@launch
        val desiredIds = requested.map { it.id.toString() }
        val desiredSet = desiredIds.toHashSet()

        if (controller.currentTimeline.isEmpty) {
            val savedIds = activeQueue.orderedItems().map { it.mediaId }
            val savedCurrentIndex =
                if (savedIds.isEmpty()) {
                    -1
                } else {
                    activeQueue.queue.resumeIndex.coerceIn(0, savedIds.lastIndex)
                }
            val savedCurrentId = savedIds.getOrNull(savedCurrentIndex)
            val savedCurrentRequested = savedCurrentId != null && savedCurrentId in desiredSet
            val unrequestedIds = savedIds.filterNot { it in desiredSet }
            val finalIds =
                when {
                    !afterCurrent || savedCurrentIndex < 0 -> {
                        unrequestedIds + desiredIds
                    }

                    savedCurrentRequested -> {
                        val beforeCurrent =
                            savedIds.take(savedCurrentIndex).count { it !in desiredSet }
                        unrequestedIds.take(beforeCurrent) +
                            desiredIds +
                            unrequestedIds.drop(beforeCurrent)
                    }

                    else -> {
                        val beforeCurrent =
                            savedIds.take(savedCurrentIndex).count { it !in desiredSet }
                        unrequestedIds.take(beforeCurrent + 1) +
                            desiredIds +
                            unrequestedIds.drop(beforeCurrent + 1)
                    }
                }
            val resumeIndex =
                when {
                    savedCurrentId == null -> {
                        0
                    }

                    savedCurrentRequested -> {
                        val beforeCurrent =
                            savedIds.take(savedCurrentIndex).count { it !in desiredSet }
                        if (afterCurrent) {
                            beforeCurrent + desiredIds.indexOf(savedCurrentId)
                        } else {
                            unrequestedIds.size + desiredIds.indexOf(savedCurrentId)
                        }
                    }

                    else -> {
                        savedIds.take(savedCurrentIndex).count { it !in desiredSet }
                    }
                }.coerceIn(0, finalIds.lastIndex)
            val snapshot =
                NamedQueueSnapshot(
                    mediaIds = finalIds,
                    resumeIndex = resumeIndex,
                    resumePositionMs = activeQueue.queue.resumePositionMs,
                    repeatMode = activeQueue.queue.repeatMode,
                    shuffleEnabled = activeQueue.queue.shuffleEnabled,
                )
            val updated = replaceActiveNamedQueueOrdered(activeQueueId, snapshot)
            if (updated == null) {
                _queueMessage.tryEmit(R.string.named_queue_unavailable)
                return@launch
            }
            activateQueue(
                controller = controller,
                queueId = activeQueueId,
                mediaIds = finalIds,
                startIndex = resumeIndex,
                startPositionMs = snapshot.resumePositionMs,
                repeatMode = snapshot.repeatMode,
                shuffleEnabled = snapshot.shuffleEnabled,
                startPlaying = false,
            ).let { activated ->
                if (!activated) {
                    _queueMessage.tryEmit(R.string.named_queue_unavailable)
                }
            }
            return@launch
        }

        val currentIndex = controller.currentMediaItemIndex
        val currentRequestedId =
            controller.currentMediaItem
                ?.mediaId
                ?.takeIf { currentIndex in 0 until controller.mediaItemCount && it in desiredSet }

        // Reuse the queued MediaItem of a requested song when it is moved, so its extras survive.
        val existingItemsById = mutableMapOf<String, MediaItem>()
        for (index in 0 until controller.mediaItemCount) {
            val item = controller.getMediaItemAt(index)
            if (item.mediaId in desiredSet && item.mediaId !in existingItemsById) {
                existingItemsById[item.mediaId] = item
            }
        }

        // Remove every copy of the requested songs except the current occurrence. The current item
        // is never removed; it is moved below when the request itself includes it.
        var currentIndexAfterRemoval = currentIndex
        var timelineSizeAfterRemoval = controller.mediaItemCount
        for (index in controller.mediaItemCount - 1 downTo 0) {
            if (currentRequestedId != null && index == currentIndex) continue
            if (controller.getMediaItemAt(index).mediaId !in desiredSet) continue
            controller.removeMediaItem(index)
            timelineSizeAfterRemoval--
            if (currentIndexAfterRemoval >= 0 && index < currentIndexAfterRemoval) {
                currentIndexAfterRemoval--
            }
        }

        fun itemFor(mediaId: String): MediaItem =
            existingItemsById[mediaId]
                ?: requested.first { it.id.toString() == mediaId }.toMediaItem()

        when {
            currentRequestedId != null && afterCurrent -> {
                // Keep the current item in place and insert the rest of the requested block before
                // it, then move the current item into its requested slot. The block therefore
                // starts at the current item's position and keeps the requested order.
                val rest = desiredIds.filterNot { it == currentRequestedId }
                rest.forEachIndexed { offset, mediaId ->
                    controller.addMediaItem(currentIndexAfterRemoval + offset, itemFor(mediaId))
                }
                val targetIndex = currentIndexAfterRemoval + desiredIds.indexOf(currentRequestedId)
                val currentAfterInsert = currentIndexAfterRemoval + rest.size
                if (targetIndex != currentAfterInsert) {
                    controller.moveMediaItem(currentAfterInsert, targetIndex)
                }
            }

            currentRequestedId != null -> {
                // Add: append the rest of the block, then move the current item to its requested
                // slot inside that appended block.
                val rest = desiredIds.filterNot { it == currentRequestedId }
                rest.forEach { mediaId -> controller.addMediaItem(itemFor(mediaId)) }
                val unrequestedCount = timelineSizeAfterRemoval - 1
                val targetIndex = unrequestedCount + desiredIds.indexOf(currentRequestedId)
                if (targetIndex != currentIndexAfterRemoval) {
                    controller.moveMediaItem(currentIndexAfterRemoval, targetIndex)
                }
            }

            afterCurrent && currentIndexAfterRemoval >= 0 -> {
                // Play next: the whole block starts immediately after the current item.
                val insertAt = currentIndexAfterRemoval + 1
                desiredIds.forEachIndexed { offset, mediaId ->
                    controller.addMediaItem(insertAt + offset, itemFor(mediaId))
                }
            }

            else -> {
                // Add to queue (or play next without a current item): append the unique block.
                desiredIds.forEach { mediaId -> controller.addMediaItem(itemFor(mediaId)) }
            }
        }
    }

    fun clearQueue(behavior: QueueClearingBehavior = Preferences.clearQueueAction) {
        _isQueueEndedFlow.value = false
        val activeQueueId = activeNamedQueueIdOrNull()
        when (behavior) {
            QueueClearingBehavior.RemoveAllSongs -> {
                activeQueueId?.let { playAgainStore.clearQueue(it) }
                mediaController?.clearMediaItems()
            }

            QueueClearingBehavior.RemoveAllSongsExceptCurrentlyPlaying -> {
                mediaController?.let { controller ->
                    if (controller.mediaItemCount > 1) {
                        val currentItem = controller.currentMediaItemIndex
                        if (currentItem == C.INDEX_UNSET) return
                        activeQueueId?.let { queueId ->
                            playAgainStore.retain(
                                queueId,
                                listOfNotNull(controller.currentMediaItem?.mediaId),
                            )
                        }
                        if (currentItem == 0) {
                            controller.removeMediaItems(1, controller.mediaItemCount)
                        } else {
                            controller.removeMediaItems(0, currentItem)
                            if (controller.mediaItemCount > 1) {
                                controller.removeMediaItems(1, controller.mediaItemCount)
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * "Play again" schedules one extra play of [mediaId] at the end of its queue row. Pressing it
     * again increments the counter; no queue row is ever duplicated. The counter stays with the
     * active named queue and is consumed when the item actually ends.
     */
    fun schedulePlayAgain(mediaId: String) {
        val activeQueueId = activeNamedQueueIdOrNull()
        if (activeQueueId == null) {
            _queueMessage.tryEmit(R.string.queue_action_unavailable)
            return
        }
        playAgainStore.add(activeQueueId, mediaId)
    }

    fun schedulePlayAgainForCurrentSong() {
        val mediaId = mediaController?.currentMediaItem?.mediaId
        if (mediaId == null) {
            _queueMessage.tryEmit(R.string.queue_action_unavailable)
            return
        }
        schedulePlayAgain(mediaId)
    }

    fun removeScheduledRepeats(
        mediaId: String,
        removeAll: Boolean,
    ) {
        val activeQueueId = activeNamedQueueIdOrNull() ?: return
        if (removeAll) {
            playAgainStore.remove(activeQueueId, mediaId)
        } else {
            playAgainStore.removeOne(activeQueueId, mediaId)
        }
    }

    /** Sets the exact scheduled play count for [mediaId] in the active named queue (0 removes it). */
    fun setScheduledRepeats(
        mediaId: String,
        count: Int,
    ) {
        val activeQueueId = activeNamedQueueIdOrNull()
        if (activeQueueId == null) {
            _queueMessage.tryEmit(R.string.queue_action_unavailable)
            return
        }
        playAgainStore.setCount(activeQueueId, mediaId, count)
    }

    private fun activeNamedQueueIdOrNull(): String? = _activeNamedQueueId.value ?: preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)

    @androidx.annotation.OptIn(UnstableApi::class)
    fun stopAt(stopPosition: Int) =
        viewModelScope.launch {
            mediaController?.let { controller ->
                if (stopPosition >= 0 && stopPosition < controller.mediaItemCount) {
                    sendStopAtTimelineIndex(position.getIndexForPosition(stopPosition))
                }
            }
        }

    /**
     * Stop-after is meaningful for a song that may not be queued yet: pick its next occurrence at
     * or after the current item, or move/insert it directly after the current item and arm that
     * copy.
     */
    fun pauseAfterSong(song: Song) =
        viewModelScope.launch {
            val controller = mediaController
            if (controller == null) {
                _queueMessage.tryEmit(R.string.queue_action_unavailable)
                return@launch
            }
            if (controller.currentTimeline.isEmpty) {
                controller.addMediaItem(song.toMediaItem())
                controller.prepare()
                controller.pause()
                sendStopAtTimelineIndex(0)
                return@launch
            }
            val currentIndex = controller.currentMediaItemIndex.coerceAtLeast(0)
            val mediaId = song.id.toString()
            var stopIndex =
                (currentIndex until controller.mediaItemCount).firstOrNull { index ->
                    controller.getMediaItemAt(index).mediaId == mediaId
                }
            if (stopIndex == null) {
                // Make the selected song the next item so "pause after this song" is meaningful
                // even when the song was chosen from a library list.
                playAfterCurrentSong(song)
                stopIndex = controller.nextMediaItemIndex.takeIf { it != C.INDEX_UNSET }
            }
            if (stopIndex != null) {
                sendStopAtTimelineIndex(stopIndex)
            } else {
                _queueMessage.tryEmit(R.string.queue_action_no_next)
            }
        }

    /**
     * Stop-after for a specific queue row; duplicate songs keep their occurrence identity.
     */
    fun pauseAfterQueueItem(itemPosition: Int) =
        viewModelScope.launch {
            val controller = mediaController
            if (controller == null || itemPosition < 0 || itemPosition >= controller.mediaItemCount) {
                _queueMessage.tryEmit(R.string.queue_action_unavailable)
                return@launch
            }
            val timelineIndex = position.getIndexForPosition(itemPosition)
            if (timelineIndex == C.INDEX_UNSET) {
                _queueMessage.tryEmit(R.string.queue_action_unavailable)
                return@launch
            }
            sendStopAtTimelineIndex(timelineIndex)
        }

    private suspend fun sendStopAtTimelineIndex(index: Int) {
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        val title =
            controller
                .getMediaItemAt(index)
                .mediaMetadata.title
                ?.toString()
        val resultFuture =
            controller.sendCustomCommand(
                SessionCommand(
                    Playback.SET_STOP_POSITION,
                    Bundle().apply { putInt("index", index) },
                ),
                Bundle.EMPTY,
            )
        val result =
            runCatching { resultFuture.await() }
                .getOrDefault(SessionResult(SessionError.ERROR_UNKNOWN))
        if (result.resultCode == SessionResult.RESULT_SUCCESS) {
            val canceled = result.extras.getBoolean("canceled", false)
            _stopAfterPosition.send(title to canceled)
        } else {
            _stopAfterPosition.send(null to false)
        }
    }

    /**
     * Puts [song] right after the current item. An existing copy is moved instead of adding a
     * duplicate; a copy that already plays next is a no-op. A copy above the current item (already
     * played) is reinserted at the current item's timeline index so it lands immediately after it.
     */
    fun playAfterCurrentSong(song: Song): Boolean {
        val controller = mediaController
        if (controller == null) {
            _queueMessage.tryEmit(R.string.queue_action_unavailable)
            return false
        }
        val activeQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
        if (activeQueueId == null) {
            _queueMessage.tryEmit(R.string.queue_action_unavailable)
            return false
        }
        if (controller.currentTimeline.isEmpty) {
            addToActiveQueue(listOf(song), afterCurrent = true)
            return true
        }
        val mediaId = song.id.toString()
        val existingIndex =
            (0 until controller.mediaItemCount).firstOrNull { index ->
                controller.getMediaItemAt(index).mediaId == mediaId
            }
        val currentIndex = controller.currentMediaItemIndex
        val nextIndex = controller.nextMediaItemIndex
        if (existingIndex != null) {
            val displayCurrent = position.current
            val displayExisting = position.getPositionForIndex(existingIndex)
            val positionMatchesTimeline =
                currentIndex in 0 until controller.mediaItemCount &&
                    displayCurrent in 0 until controller.mediaItemCount &&
                    displayExisting in 0 until controller.mediaItemCount &&
                    position.getIndexForPosition(displayCurrent) == currentIndex &&
                    position.getIndexForPosition(displayExisting) == existingIndex
            if (existingIndex == currentIndex ||
                (positionMatchesTimeline && displayExisting == displayCurrent)
            ) {
                _queueMessage.tryEmit(R.string.queue_action_already_playing)
                return false
            }
            if (positionMatchesTimeline && displayExisting == position.next) {
                _queueMessage.tryEmit(R.string.queue_action_already_next)
                return false
            }
            val targetIndex =
                if (positionMatchesTimeline) {
                    // Put the existing copy directly after the current item in the displayed
                    // order, using displayed positions to pick the timeline insertion anchor.
                    val insertionPosition =
                        if (displayExisting > displayCurrent) displayCurrent + 1 else displayCurrent
                    position.getIndexForPosition(insertionPosition)
                } else {
                    when {
                        currentIndex != C.INDEX_UNSET && existingIndex < currentIndex -> currentIndex
                        nextIndex == C.INDEX_UNSET -> controller.mediaItemCount - 1
                        else -> nextIndex
                    }
                }
            if (targetIndex == C.INDEX_UNSET ||
                targetIndex !in 0 until controller.mediaItemCount ||
                targetIndex == existingIndex
            ) {
                _queueMessage.tryEmit(R.string.queue_action_already_next)
                return false
            }
            controller.moveMediaItem(existingIndex, targetIndex)
        } else {
            val targetIndex =
                if (nextIndex == C.INDEX_UNSET) controller.mediaItemCount else nextIndex
            controller.addMediaItem(targetIndex, song.toMediaItem())
        }
        return true
    }

    /**
     * Moves an effective queue row directly after the current item. Rows above the current item
     * (already played) are supported: removing a row before the current one shifts the current item
     * down by one, so inserting at the current item's timeline index puts the moved row immediately
     * after it. Rows below the current item insert at the next item's timeline index. The move
     * edits the live timeline in place, and the service persists the active named queue on the
     * timeline change.
     */
    fun playItemAfterCurrent(itemPosition: Int): Boolean {
        val controller = mediaController
        if (controller == null) {
            _queueMessage.tryEmit(R.string.queue_action_unavailable)
            return false
        }
        if (itemPosition == position.next) {
            _queueMessage.tryEmit(R.string.queue_action_already_next)
            return false
        }
        if (itemPosition == position.current) {
            _queueMessage.tryEmit(R.string.queue_action_already_playing)
            return false
        }
        val mediaItemCount = controller.mediaItemCount
        val fromIndex = position.getIndexForPosition(itemPosition)
        val displayCurrent = position.current
        val currentIndex = controller.currentMediaItemIndex
        if (fromIndex == C.INDEX_UNSET ||
            fromIndex !in 0 until mediaItemCount ||
            currentIndex !in 0 until mediaItemCount ||
            displayCurrent !in 0 until mediaItemCount
        ) {
            _queueMessage.tryEmit(R.string.queue_action_no_next)
            return false
        }
        // Decide above/below and the insertion anchor from displayed/effective positions. The
        // timeline target is the displayed row currently occupying the insertion slot: moving the
        // selected item to that timeline index makes ExoPlayer's shuffle-order update place it
        // directly after the current item while every other row keeps its relative order. With
        // normal playback or Randomize the displayed order is the timeline order, so this reduces
        // to the same current / next-item target as before.
        val insertionPosition =
            if (itemPosition > displayCurrent) {
                displayCurrent + 1
            } else {
                displayCurrent
            }
        val targetIndex = position.getIndexForPosition(insertionPosition)
        if (targetIndex == C.INDEX_UNSET || targetIndex !in 0 until mediaItemCount) {
            _queueMessage.tryEmit(R.string.queue_action_no_next)
            return false
        }
        if (targetIndex == fromIndex) {
            _queueMessage.tryEmit(R.string.queue_action_already_next)
            return false
        }
        controller.moveMediaItem(fromIndex, targetIndex)
        return true
    }

    /** Skips to the next timeline item and leaves it paused at position 0. */
    fun loadNextSongAndPause(): Boolean {
        val controller = mediaController
        if (controller == null) {
            _queueMessage.tryEmit(R.string.queue_action_unavailable)
            return false
        }
        val nextIndex = controller.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET) {
            _queueMessage.tryEmit(R.string.queue_action_no_next)
            return false
        }
        controller.pause()
        _isQueueEndedFlow.value = false
        controller.seekToDefaultPosition(nextIndex)
        return true
    }

    fun moveSong(
        fromPosition: Int,
        toPosition: Int,
    ) {
        mediaController?.moveMediaItem(
            position.getIndexForPosition(fromPosition),
            position.getIndexForPosition(toPosition),
        )
    }

    fun moveQueueBlock(
        selectedKeys: Set<Pair<Long, Int>>,
        targetEffectiveIndex: Int,
    ) = viewModelScope.launch {
        val controller = mediaController ?: return@launch
        val currentQueue = queue
        val selectedEffectiveIndices =
            currentQueue.withIndex().filter { it.value.key in selectedKeys }.map { it.index }
        if (selectedKeys.size < 2 ||
            selectedEffectiveIndices.size != selectedKeys.size ||
            targetEffectiveIndex !in currentQueue.indices ||
            QueueBatchMovePolicy.isDropInsideSelection(
                selectedEffectiveIndices,
                targetEffectiveIndex,
            )
        ) {
            _queueMessage.tryEmit(R.string.queue_move_failed)
            return@launch
        }

        // Resolve every effective/shuffled position to its original timeline index through
        // QueuePosition. Filtered visible positions are never used for the mutation.
        val timelineKeys = arrayOfNulls<Pair<Long, Int>>(currentQueue.size)
        currentQueue.forEachIndexed { effectiveIndex, song ->
            val timelineIndex = position.getIndexForPosition(effectiveIndex)
            if (timelineIndex in timelineKeys.indices) {
                timelineKeys[timelineIndex] = song.key
            }
        }
        if (timelineKeys.any { it == null }) {
            _queueMessage.tryEmit(R.string.queue_move_failed)
            return@launch
        }
        val selectedTimelineIndices =
            selectedEffectiveIndices
                .mapNotNull { effectiveIndex ->
                    position.getIndexForPosition(effectiveIndex).takeIf { it >= 0 }
                }.toSet()
        val targetTimelineIndex = position.getIndexForPosition(targetEffectiveIndex)
        if (selectedTimelineIndices.size < 2 || targetTimelineIndex < 0) {
            _queueMessage.tryEmit(R.string.queue_move_failed)
            return@launch
        }

        val plan =
            QueueBatchMovePolicy.move(
                timelineKeys = timelineKeys.map { requireNotNull(it) },
                selectedTimelineIndices = selectedTimelineIndices,
                targetTimelineIndex = targetTimelineIndex,
                dropAfter =
                    QueueBatchMovePolicy.isDropAfterSelection(
                        selectedEffectiveIndices,
                        targetEffectiveIndex,
                    ),
            )
        if (plan.moves.isEmpty()) return@launch

        val responseFuture =
            controller.sendCustomCommand(
                SessionCommand(
                    Playback.MOVE_QUEUE_BLOCK,
                    Bundle().apply {
                        putIntArray(
                            Playback.EXTRA_MOVE_FROM_INDICES,
                            plan.moves.map { it.from }.toIntArray(),
                        )
                        putIntArray(
                            Playback.EXTRA_MOVE_TO_INDICES,
                            plan.moves.map { it.to }.toIntArray(),
                        )
                    },
                ),
                Bundle.EMPTY,
            )
        val response =
            try {
                responseFuture.await()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                SessionResult(SessionError.ERROR_UNKNOWN)
            }
        if (response.resultCode != SessionResult.RESULT_SUCCESS) {
            _queueMessage.tryEmit(R.string.queue_move_failed)
        }
    }

    fun removePosition(positionToRemove: Int) {
        val controller = mediaController ?: return
        val timelineIndex = position.getIndexForPosition(positionToRemove)
        if (timelineIndex == C.INDEX_UNSET || timelineIndex !in 0 until controller.mediaItemCount) return
        val mediaId = controller.getMediaItemAt(timelineIndex).mediaId
        activeNamedQueueIdOrNull()?.let { playAgainStore.remove(it, mediaId) }
        controller.removeMediaItem(timelineIndex)
    }

    fun restoreRemovedPosition(
        positionToRestore: Int,
        song: Song,
    ) {
        mediaController?.let { controller ->
            val index = position.getIndexForPosition(positionToRestore)
            if (index == C.INDEX_UNSET) {
                controller.addMediaItem(song.toMediaItem())
            } else {
                controller.addMediaItem(index, song.toMediaItem())
            }
        }
    }

    fun restorePlayback() =
        viewModelScope.launch {
            mediaController?.let { controller ->
                if (!controller.playWhenReady) {
                    val resultFuture =
                        controller.sendCustomCommand(
                            SessionCommand(Playback.RESTORE_PLAYBACK, Bundle.EMPTY),
                            Bundle.EMPTY,
                        )
                    val result =
                        runCatching { resultFuture.await() }
                            .getOrDefault(SessionResult(SessionError.ERROR_UNKNOWN))
                    if (result.resultCode == SessionResult.RESULT_SUCCESS) {
                        controller.playWhenReady = true
                    }
                }
            }
        }

    /**
     * Shows a neutral scheme while the next song's palette is loading. Prevents the previous
     * song's color from being reused.
     */
    fun resetPlayerScheme(
        context: Context,
        mode: PlayerColorScheme.Mode,
    ) {
        _colorScheme.value = PlayerColorScheme.loadingColorScheme(context, mode)
    }

    fun generatePlayerScheme(
        context: Context,
        mode: PlayerColorScheme.Mode,
        color: PaletteColor,
    ) = viewModelScope.launch(Dispatchers.Default) {
        val currentScheme = colorScheme.mode.takeIf { it == PlayerColorSchemeMode.AppTheme }
        if (currentScheme == mode && colorScheme.appThemeToken.isValid(context)) {
            return@launch
        }

        val result =
            runCatching {
                PlayerColorScheme.autoColorScheme(context, color, mode)
            }
        if (result.isSuccess) {
            _colorScheme.value = result.getOrThrow()
        } else if (result.isFailure) {
            Log.e(TAG, "Failed to load color scheme", result.exceptionOrNull())
        }
    }

    companion object {
        private const val TAG = "PlayerViewModel"
    }
}

/**
 * Measured bounds (in root/window pixel coordinates) of the visible player controls block while
 * a fullscreen background video is active. [rightColumn] is true for the landscape side column.
 */
data class VideoLyricsControlsBounds(
    val rootWidth: Float,
    val rootHeight: Float,
    val blockLeft: Float,
    val blockTop: Float,
    val blockRight: Float,
    val blockBottom: Float,
    val rightColumn: Boolean,
    /**
     * Legacy side-column layouts confine the lyric and its tap area to the measured free band
     * beside the controls so they never overlap the XML controls column.
     */
    val freeAreaOnly: Boolean = false,
)
