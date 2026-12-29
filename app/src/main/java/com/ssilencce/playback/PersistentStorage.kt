package com.ssilencce.playback

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.core.content.edit
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.session.MediaSession.MediaItemsWithStartPosition
import com.ssilencce.core.SsilencceDatabase
import com.ssilencce.core.model.shuffle.ShuffleBehavior
import com.ssilencce.core.model.shuffle.ShuffleModeState
import com.ssilencce.data.local.repository.Repository
import com.ssilencce.data.local.room.NamedQueueDao
import com.ssilencce.data.local.room.QueueDao
import com.ssilencce.playback.ImprovedShuffleOrder.SerializedOrder
import com.ssilencce.playback.notification.NotificationArtworkPolicy
import com.ssilencce.util.ACTIVE_NAMED_QUEUE_ID
import com.ssilencce.util.Preferences
import com.ssilencce.util.REPEAT_LOAD_NEXT_AND_PAUSE_ACTIVE
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

typealias RestorationListener = (MediaItemsWithStartPosition, ShuffleOrder?) -> Unit

@UnstableApi
@OptIn(ExperimentalAtomicApi::class)
class PersistentStorage(
    context: Context,
    private val coroutineScope: CoroutineScope,
    private val player: AdvancedForwardingPlayer,
) : KoinComponent {
    // Synchronization lock for listener sets
    private val lock = Any()

    private val queueDao: QueueDao by inject()
    private val namedQueueDao: NamedQueueDao by inject()
    private val database: SsilencceDatabase by inject()
    private val legacyQueueMigration: LegacyPlayingQueueMigration by inject()
    private val repository: Repository by inject()
    private val appPreferences: android.content.SharedPreferences by inject()
    private val preferences = context.getSharedPreferences(PREFERENCE_NAME, Context.MODE_PRIVATE)

    // A main-loop turn coalesces all player changes it produces into one immediate commit.
    private var scheduledPersistJob: Job? = null
    private var pendingPlaylistSave = false
    private var finished = false

    // Set when a named-queue switch starts. Saves that still see the old timeline are skipped
    // instead of being attributed to the newly bound queue.
    private var expectedNamedQueueMediaIds: List<String>? = null
    private var expectedNamedQueueId: String? = null
    private var expectedNamedQueueTimelineApplied = false

    /**
     * The service's playback intent (true from an active play through buffering and transient
     * audio-focus loss), so session recovery never mistakes a buffering/focus gap for a user pause
     * and never auto-resumes a deliberate pause. Falls back to the live player state.
     */
    var playbackIntentActive: (() -> Boolean)? = null

    private val simpleListeners = LinkedHashSet<Runnable>()
    private val mediaItemsListeners = LinkedHashSet<RestorationListener>()

    val wasPlaying: Boolean
        get() = preferences.getBoolean(WAS_PLAYING, false)

    fun expectNamedQueueSwitch(
        queueId: String,
        mediaIds: List<String>,
    ) {
        expectedNamedQueueId = queueId
        expectedNamedQueueMediaIds = mediaIds
        expectedNamedQueueTimelineApplied = false
    }

    fun markNamedQueueSwitchApplied() {
        if (expectedNamedQueueId != null) expectedNamedQueueTimelineApplied = true
    }

    fun cancelNamedQueueSwitch() {
        expectedNamedQueueId = null
        expectedNamedQueueMediaIds = null
        expectedNamedQueueTimelineApplied = false
    }

    /**
     * Saves the current player state into a named queue before a switch replaces the timeline.
     * Reads the player on main and writes one transactional item/resume update.
     */
    fun saveNamedQueueState(queueId: String): Deferred<Unit> {
        val snapshot =
            QueueStateSnapshot(
                mediaIds = player.mediaItems.map { it.mediaId },
                namedQueueId = queueId,
                repeatMode = player.repeatMode,
                shuffleEnabled = player.shuffleModeEnabled,
                resumeIndex = player.currentMediaItemIndex,
                resumePositionMs = player.currentPosition,
                savePlaylist = true,
                updatedAt = System.currentTimeMillis(),
            )
        return PlaybackStateWriter.persistNamedQueue(namedQueueDao, snapshot)
    }

    // Atomic reference for restoration state management
    private var state = AtomicReference(RestorationState.Awaiting)
    val restorationState get() = state.load()

    /**
     * Represents the internal state of playback restoration.
     */
    enum class RestorationState(
        val isRestored: Boolean = false,
    ) {
        Awaiting(false), // Not started yet
        Restoring(false), // Currently restoring
        Restored(true), // Completed (either failed or successful)
    }

    /**
     * Adds a listener that will run once restoration is completed.
     * If restoration is already done, the listener runs immediately.
     */
    fun waitForRestoration(listener: Runnable) {
        if (restorationState.isRestored) {
            listener.run()
        } else {
            synchronized(lock) {
                simpleListeners.add(listener)
            }
        }
    }

    /**
     * Adds a listener that will receive the restored media items once available.
     * Ignored if restoration has already completed.
     */
    fun waitForMediaItems(listener: RestorationListener) {
        if (!restorationState.isRestored) {
            synchronized(lock) {
                mediaItemsListeners.add(listener)
            }
        }
    }

    /**
     * Restores the last known player state:
     * - Reads saved playlist and playback state from disk.
     * - Reconstructs MediaItems using Repository.
     * - Applies repeat/shuffle modes and playback position.
     * - Notifies all waiting listeners once complete.
     */
    fun restoreState(callback: RestorationListener) =
        coroutineScope.launch(Dispatchers.IO) {
            try {
                // Drain queued snapshots before reading or migrating anything durable.
                PlaybackStateWriter.awaitPendingWrites()
                legacyQueueMigration.migrateIfNeeded()
                // Ensure player is empty before restoring
                val emptyTimeline = withContext(Dispatchers.Main) { player.currentTimeline.isEmpty }

                // Only one restoration allowed
                val movedToRestoringState = state.compareAndSet(RestorationState.Awaiting, RestorationState.Restoring)
                if (movedToRestoringState && emptyTimeline) {
                    val activeNamedQueueId = appPreferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
                    val activeNamedQueue = activeNamedQueueId?.let { namedQueueDao.queue(it) }
                    if (activeNamedQueueId != null && activeNamedQueue == null) {
                        // A stale binding must never pair an old timeline with a missing queue id.
                        appPreferences.edit(commit = true) { remove(ACTIVE_NAMED_QUEUE_ID) }
                    }
                    // The active named queue is the authoritative snapshot shown by the app. The
                    // legacy QueueEntity table is only the fallback when no named queue is bound.
                    val savedQueueItems =
                        if (activeNamedQueue != null) {
                            namedQueueDao
                                .items(activeNamedQueue.id)
                                .sortedBy { it.order }
                                .map { it.mediaId to it.order }
                        } else {
                            queueDao.savedItems().map { it.id to it.order }
                        }
                    var startPosition =
                        if (activeNamedQueue != null) {
                            activeNamedQueue.resumeIndex
                        } else {
                            preferences.getInt(LAST_INDEX, C.INDEX_UNSET)
                        }
                    var startPositionMs =
                        if (activeNamedQueue != null) {
                            activeNamedQueue.resumePositionMs.coerceAtLeast(0L)
                        } else {
                            preferences.getLong(POSITION_IN_TRACK, C.TIME_UNSET)
                        }
                    val repeatMode =
                        if (activeNamedQueue != null) {
                            activeNamedQueue.repeatMode
                        } else {
                            preferences.getInt(REPEAT_MODE, Player.REPEAT_MODE_OFF)
                        }
                    val queueScopedPrefsMatch =
                        !preferences.contains(PLAYBACK_STATE_QUEUE_ID) ||
                            preferences.getString(PLAYBACK_STATE_QUEUE_ID, null) == activeNamedQueueId
                    val shuffleState =
                        if (activeNamedQueue != null && !queueScopedPrefsMatch) {
                            if (activeNamedQueue.shuffleEnabled) {
                                ShuffleModeState.Shuffle
                            } else {
                                ShuffleModeState.Off
                            }
                        } else {
                            ShuffleModeState.fromValue(preferences.getString(SHUFFLE_STATE, null))
                                ?: if (preferences.getBoolean(SHUFFLE_MODE, false)) {
                                    ShuffleModeState.Shuffle
                                } else {
                                    ShuffleModeState.Off
                                }
                        }

                    // Load saved queue rows
                    val savedMediaItems =
                        savedQueueItems.map { (mediaId, order) ->
                            MediaItem
                                .Builder()
                                .setMediaId(mediaId)
                                .setMediaMetadata(
                                    MediaMetadata
                                        .Builder()
                                        .setExtras(
                                            Bundle().apply {
                                                putInt("original_index", order)
                                            },
                                        ).build(),
                                ).build()
                        }

                    // Resolve valid items from repository
                    val restoredMediaItems =
                        repository
                            .songsByMediaItems(savedMediaItems)
                            .let { (songs, _) ->
                                NotificationArtworkPolicy.apply(songs.toMediaItems())
                            }

                    // Restored items keep saved order minus unresolved entries. Map every
                    // saved position to its restored position (or -1) so the resume index and
                    // the shuffle order follow the same occurrence-aware compaction.
                    val savedToRestored = IntArray(savedMediaItems.size) { -1 }
                    var restoredPointer = 0
                    savedMediaItems.forEachIndexed { savedIndex, savedItem ->
                        if (restoredMediaItems.getOrNull(restoredPointer)?.mediaId == savedItem.mediaId) {
                            savedToRestored[savedIndex] = restoredPointer
                            restoredPointer++
                        }
                    }
                    val mappingComplete = restoredPointer == restoredMediaItems.size

                    // Build session state object
                    val items =
                        if (restoredMediaItems.isNotEmpty()) {
                            val currentPositionIsSaved =
                                mappingComplete && startPosition in savedToRestored.indices
                            val mappedStartPosition =
                                if (currentPositionIsSaved) savedToRestored[startPosition] else -1
                            if (mappedStartPosition >= 0) {
                                startPosition = mappedStartPosition
                            } else {
                                // The saved current item is gone: resume at the item that took
                                // its place, and never seek into an unrelated replacement track.
                                var replacementPosition = 0
                                if (currentPositionIsSaved) {
                                    for (savedIndex in 0 until startPosition) {
                                        if (savedToRestored[savedIndex] >= 0) replacementPosition++
                                    }
                                }
                                startPosition = replacementPosition.coerceIn(0, restoredMediaItems.lastIndex)
                                startPositionMs = 0L
                            }

                            MediaItemsWithStartPosition(
                                restoredMediaItems,
                                startPosition,
                                startPositionMs,
                            )
                        } else {
                            // No items found, return an empty session state
                            MediaItemsWithStartPosition(
                                emptyList(),
                                C.INDEX_UNSET,
                                C.TIME_UNSET,
                            )
                        }

                    // Load serialized shuffle order. A global key from another queue (mismatched
                    // scoped queue id) is never applied to this snapshot.
                    var shuffleOrderDecodeFailed = false
                    val serializedOrder =
                        (if (queueScopedPrefsMatch) preferences.getString(SHUFFLE_ORDER, null) else null)
                            ?.let {
                                try {
                                    SerializedOrder.serializedFromJson(it)
                                } catch (e: SerializationException) {
                                    Log.e(TAG, "Couldn't deserialize saved shuffle order: $it", e)
                                    shuffleOrderDecodeFailed = true
                                    preferences.edit(commit = true) { putString(SHUFFLE_ORDER, null) }
                                    null
                                }
                            }

                    val shuffleOrder =
                        if (shuffleState == ShuffleModeState.Randomize) {
                            // Randomize has no fixed order to restore; the saved improved order is
                            // stale and must not come back when the user later selects Shuffle.
                            if (serializedOrder != null) {
                                Log.i(TAG, "Discarding fixed shuffle order while randomize is active")
                                preferences.edit(commit = true) { putString(SHUFFLE_ORDER, null) }
                            }
                            RandomizeShuffleOrder(
                                length = items.mediaItems.size,
                                belowCurrentOnly = Preferences.shuffleBehavior == ShuffleBehavior.BelowCurrent,
                            )
                        } else if (shuffleState == ShuffleModeState.Shuffle) {
                            val restoredOrder =
                                when {
                                    shuffleOrderDecodeFailed -> {
                                        null
                                    }

                                    items.mediaItems.isEmpty() -> {
                                        // Preserve the previous empty-queue behavior: no saved order
                                        // or an empty saved order keeps shuffle enabled.
                                        if (serializedOrder == null) {
                                            ShuffleOrder.UnshuffledShuffleOrder(0)
                                        } else if (serializedOrder.data != null && serializedOrder.data.isEmpty()) {
                                            serializedOrder.toShuffleOrder()
                                        } else {
                                            null
                                        }
                                    }

                                    serializedOrder == null -> {
                                        ShuffleOrder.UnshuffledShuffleOrder(items.mediaItems.size)
                                    }

                                    serializedOrder.data == null -> {
                                        serializedOrder.toShuffleOrder(
                                            firstIndex = items.startIndex,
                                            length = items.mediaItems.size,
                                        )
                                    }

                                    serializedOrder.data.size == savedMediaItems.size -> {
                                        serializedOrder.remap(savedToRestored)?.toShuffleOrder()
                                    }

                                    else -> {
                                        null
                                    }
                                }
                            if (restoredOrder == null && !shuffleOrderDecodeFailed) {
                                Log.e(TAG, "Previous shuffle order is no longer valid")
                                preferences.edit(commit = true) { putString(SHUFFLE_ORDER, null) }
                            }
                            restoredOrder
                        } else {
                            if (serializedOrder != null) {
                                Log.e(TAG, "Found orphan shuffle order")
                                preferences.edit(commit = true) { putString(SHUFFLE_ORDER, null) }
                            }
                            null
                        }

                    withContext(Dispatchers.Main) {
                        // The old single repeat mode is migrated once into the two-axis settings;
                        // afterwards the pair is the only source of truth for the engine mode.
                        // The legacy load-next flag lived in the main preferences file, while the
                        // legacy Media3 mode lived in this playback-state file.
                        Preferences.initializeRepeatSettings(
                            legacyRepeatMode = repeatMode.takeIf { preferences.contains(REPEAT_MODE) },
                            legacyLoadNextAndPause =
                                appPreferences.getBoolean(REPEAT_LOAD_NEXT_AND_PAUSE_ACTIVE, false),
                        )
                        // Apply repeat/shuffle modes on main thread
                        player.repeatMode = RepeatPolicy.media3RepeatMode(Preferences.repeatState)
                        player.shuffleModeEnabled = shuffleState.isEnabled && shuffleOrder != null

                        dispatchItems(callback, items, shuffleOrder)
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "State restoration failed", t)
                dispatchItems(
                    callback = callback,
                    items = MediaItemsWithStartPosition(emptyList(), C.INDEX_UNSET, C.TIME_UNSET),
                    shuffleOrder = null,
                )
            } finally {
                // Always mark as restored to unblock future listeners
                state.store(RestorationState.Restored)
            }
        }

    /**
     * Saves the current playback state to disk on the next main-loop turn. No timer sits between
     * a user commit and persistence, while every player event produced in the same commit (bulk
     * moves, shuffle + timeline) still collapses into one write. Drag frames never call this.
     */
    fun saveState(savePlaylist: Boolean = false) {
        // Avoid writing while restoring
        if (finished || restorationState == RestorationState.Restoring) {
            return
        }
        pendingPlaylistSave = pendingPlaylistSave || savePlaylist
        if (scheduledPersistJob?.isActive == true) return
        scheduledPersistJob =
            coroutineScope.launch {
                if (!finished && restorationState != RestorationState.Restoring) {
                    persistCurrentState(pendingPlaylistSave)
                }
            }
    }

    /**
     * Marks the in-memory paused flag false immediately; the following snapshot (or [finish])
     * commits WAS_PLAYING=false durably. A pause must not leave a queued debounce that could
     * resume a paused queue after service death.
     */
    fun markNotPlaying() {
        if (finished) return
        preferences.edit {
            putBoolean(WAS_PLAYING, false)
        }
        // A pause must not discard a queue edit whose coalesced save has not run yet.
        if (pendingPlaylistSave && restorationState != RestorationState.Restoring) {
            saveState(savePlaylist = true)
        }
    }

    /**
     * Writes the current snapshot immediately instead of waiting for the coalesced save. Used
     * when a user closes playback from the notification and the started service may stop right
     * after, so queue/position do not depend on a pending main-loop turn.
     */
    fun persistStateNow() {
        if (finished || restorationState == RestorationState.Restoring) return
        scheduledPersistJob?.cancel()
        scheduledPersistJob = null
        pendingPlaylistSave = false
        persistCurrentState(savePlaylist = true)
    }

    /**
     * Captures the live player state synchronously (call on Main) and returns the durable writer
     * completion. Explicit queue commands await it before reporting success.
     */
    fun persistStateNowAsync(savePlaylist: Boolean = true): Deferred<Unit> {
        if (finished || restorationState == RestorationState.Restoring) {
            return CompletableDeferred(Unit).also { it.complete(Unit) }
        }
        scheduledPersistJob?.cancel()
        scheduledPersistJob = null
        pendingPlaylistSave = false
        return persistCurrentState(savePlaylist)
    }

    fun finish() {
        if (finished) return
        scheduledPersistJob?.cancel()
        scheduledPersistJob = null
        if (restorationState.isRestored || pendingPlaylistSave) {
            pendingPlaylistSave = false
            if (restorationState != RestorationState.Restoring) {
                persistCurrentState(savePlaylist = true)
            }
        }
        finished = true
    }

    private fun persistCurrentState(savePlaylist: Boolean): Deferred<Unit> {
        if (savePlaylist) pendingPlaylistSave = false
        val activeNamedQueueId = appPreferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
        val mediaIds = player.mediaItems.map { it.mediaId }
        val expectedIds = expectedNamedQueueMediaIds
        val expectedQueueId = expectedNamedQueueId
        // Once the target binding is active, a committed target timeline may legitimately differ
        // from the expected ids after an immediate user edit. Before that commit, a differing
        // timeline is still the departing queue and must not be attributed to the target.
        val namedQueueIdsMatch =
            expectedIds == null ||
                (
                    expectedQueueId == activeNamedQueueId &&
                        (expectedNamedQueueTimelineApplied || expectedIds == mediaIds)
                )
        if (expectedIds != null && namedQueueIdsMatch) {
            expectedNamedQueueId = null
            expectedNamedQueueMediaIds = null
            expectedNamedQueueTimelineApplied = false
        }
        val snapshot =
            QueueStateSnapshot(
                mediaIds = mediaIds,
                namedQueueId = activeNamedQueueId.takeIf { namedQueueIdsMatch },
                resumeIndex = player.currentMediaItemIndex,
                resumePositionMs = player.currentPosition,
                repeatMode = player.repeatMode,
                shuffleEnabled = player.shuffleModeEnabled,
                savePlaylist = savePlaylist,
                updatedAt = System.currentTimeMillis(),
            )
        val shuffleState = currentShuffleState()
        val shuffleOrder =
            if (shuffleState == ShuffleModeState.Shuffle) {
                (player.exoPlayer.shuffleOrder as? ImprovedShuffleOrder)?.let {
                    SerializedOrder.serializedFromOrder(it).toString()
                }
            } else {
                null
            }
        val playbackState =
            PlaybackStatePreferences(
                repeatMode = snapshot.repeatMode,
                shuffleEnabled = snapshot.shuffleEnabled,
                shuffleState = shuffleState.value,
                shuffleOrder = shuffleOrder,
                lastIndex = snapshot.resumeIndex,
                positionInTrack = snapshot.resumePositionMs,
                wasPlaying = playbackIntentActive?.invoke() ?: player.isPlaying,
                queueId = snapshot.namedQueueId,
            )
        return PlaybackStateWriter.persist(
            queueDao = queueDao,
            namedQueueDao = namedQueueDao,
            database = database,
            snapshot = snapshot,
            playbackPreferences = preferences,
            playbackState = playbackState,
        )
    }

    /**
     * The state implied by the live player: a randomize order means randomize, any other enabled
     * shuffle mode is the standard fixed shuffle order.
     */
    private fun currentShuffleState(): ShuffleModeState =
        when {
            !player.shuffleModeEnabled -> ShuffleModeState.Off
            player.exoPlayer.shuffleOrder is RandomizeShuffleOrder -> ShuffleModeState.Randomize
            else -> ShuffleModeState.Shuffle
        }

    private suspend fun dispatchItems(
        callback: RestorationListener,
        items: MediaItemsWithStartPosition,
        shuffleOrder: ShuffleOrder?,
    ) {
        withContext(Dispatchers.Main) {
            synchronized(lock) {
                if (!mediaItemsListeners.contains(callback)) {
                    callback(items, shuffleOrder)
                }

                mediaItemsListeners.forEach { it(items, null) }
                mediaItemsListeners.clear()

                simpleListeners.forEach { it.run() }
                simpleListeners.clear()
            }
        }
    }

    companion object {
        private const val TAG = "PersistentStorage"
        const val PREFERENCE_NAME = "playback_state"

        const val REPEAT_MODE = "repeat_mode"
        const val SHUFFLE_MODE = "shuffle_mode"
        const val SHUFFLE_STATE = "shuffle_state"
        const val SHUFFLE_ORDER = "shuffle_order"
        const val POSITION_IN_TRACK = "position_in_track"
        const val LAST_INDEX = "last_index"
        const val WAS_PLAYING = "was_playing"
        const val PLAYBACK_STATE_QUEUE_ID = "queue_id"
    }
}
