package com.ssilencce.playback

import android.content.SharedPreferences
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.edit
import androidx.media3.common.util.UnstableApi
import androidx.room.withTransaction
import com.ssilencce.core.SsilencceDatabase
import com.ssilencce.data.local.room.NamedQueueDao
import com.ssilencce.data.local.room.NamedQueueItemEntity
import com.ssilencce.data.local.room.QueueDao
import com.ssilencce.data.local.room.QueueEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

internal data class PlaybackStatePreferences(
    val repeatMode: Int,
    val shuffleEnabled: Boolean,
    val shuffleState: String,
    val shuffleOrder: String?,
    val lastIndex: Int,
    val positionInTrack: Long,
    val wasPlaying: Boolean,
    val queueId: String?,
)

internal data class QueueStateSnapshot(
    val mediaIds: List<String>,
    val namedQueueId: String?,
    val resumeIndex: Int,
    val resumePositionMs: Long,
    val repeatMode: Int,
    val shuffleEnabled: Boolean,
    val savePlaylist: Boolean,
    val updatedAt: Long,
)

/**
 * Serial, application-owned queue/playback writes outlive service teardown without retaining or
 * reading a player. Every named-queue update, active-queue mirror and playback-state preference
 * commit runs in order on one IO worker; direct named-queue mutations that touch the active queue
 * can be submitted through [runOrdered] so they cannot race a pending snapshot.
 */
@OptIn(UnstableApi::class)
internal object PlaybackStateWriter {
    private class Write(
        val queueDao: QueueDao?,
        val namedQueueDao: NamedQueueDao?,
        val database: SsilencceDatabase?,
        val snapshot: QueueStateSnapshot?,
        val playbackPreferences: SharedPreferences?,
        val playbackState: PlaybackStatePreferences?,
        val action: (suspend () -> Unit)?,
        val completion: CompletableDeferred<Unit>?,
    )

    private val writes = Channel<Write>(Channel.UNLIMITED)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch {
            for (write in writes) {
                try {
                    write.action?.invoke()
                    write.snapshot?.let { snapshot -> applySnapshot(write, snapshot) }
                    val preferences = write.playbackPreferences
                    val state = write.playbackState
                    if (preferences != null && state != null) {
                        preferences.edit(commit = true) {
                            putInt(PersistentStorage.REPEAT_MODE, state.repeatMode)
                            putBoolean(PersistentStorage.SHUFFLE_MODE, state.shuffleEnabled)
                            putString(PersistentStorage.SHUFFLE_STATE, state.shuffleState)
                            putString(PersistentStorage.SHUFFLE_ORDER, state.shuffleOrder)
                            putInt(PersistentStorage.LAST_INDEX, state.lastIndex)
                            putLong(PersistentStorage.POSITION_IN_TRACK, state.positionInTrack)
                            putBoolean(PersistentStorage.WAS_PLAYING, state.wasPlaying)
                            if (state.queueId != null) {
                                putString(PersistentStorage.PLAYBACK_STATE_QUEUE_ID, state.queueId)
                            } else {
                                remove(PersistentStorage.PLAYBACK_STATE_QUEUE_ID)
                            }
                        }
                    }
                    write.completion?.complete(Unit)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (exception: Exception) {
                    Log.e("PlaybackStateWriter", "Failed to persist playback snapshot", exception)
                    write.completion?.completeExceptionally(exception)
                }
            }
        }
    }

    private suspend fun applySnapshot(
        write: Write,
        snapshot: QueueStateSnapshot,
    ) {
        val database = write.database
        if (database != null) {
            database.withTransaction { applySnapshotRows(write, snapshot) }
        } else {
            applySnapshotRows(write, snapshot)
        }
    }

    private suspend fun applySnapshotRows(
        write: Write,
        snapshot: QueueStateSnapshot,
    ) {
        snapshot.namedQueueId?.let { queueId ->
            val dao = requireNotNull(write.namedQueueDao)
            // A queue deleted while this snapshot was queued must not come back as orphan rows.
            if (dao.queue(queueId) != null) {
                if (snapshot.savePlaylist) {
                    dao.replaceItemsAndResume(
                        queueId = queueId,
                        items =
                            snapshot.mediaIds.mapIndexed { index, mediaId ->
                                NamedQueueItemEntity(queueId, index, mediaId)
                            },
                        resumeIndex = snapshot.resumeIndex,
                        resumePositionMs = snapshot.resumePositionMs,
                        repeatMode = snapshot.repeatMode,
                        shuffleEnabled = snapshot.shuffleEnabled,
                        updatedAt = snapshot.updatedAt,
                    )
                } else {
                    dao.updateResumeState(
                        queueId = queueId,
                        resumeIndex = snapshot.resumeIndex,
                        resumePositionMs = snapshot.resumePositionMs,
                        repeatMode = snapshot.repeatMode,
                        shuffleEnabled = snapshot.shuffleEnabled,
                        updatedAt = snapshot.updatedAt,
                    )
                }
            }
        }
        if (snapshot.savePlaylist) {
            write.queueDao?.replaceQueue(
                snapshot.mediaIds.mapIndexed { index, id -> QueueEntity(id, index) },
            )
        }
    }

    fun persist(
        queueDao: QueueDao,
        namedQueueDao: NamedQueueDao,
        database: SsilencceDatabase?,
        snapshot: QueueStateSnapshot,
        playbackPreferences: SharedPreferences? = null,
        playbackState: PlaybackStatePreferences? = null,
    ): Deferred<Unit> {
        val completion = CompletableDeferred<Unit>()
        check(
            writes
                .trySend(
                    Write(
                        queueDao = queueDao,
                        namedQueueDao = namedQueueDao,
                        database = database,
                        snapshot = snapshot,
                        playbackPreferences = playbackPreferences,
                        playbackState = playbackState,
                        action = null,
                        completion = completion,
                    ),
                ).isSuccess,
        )
        return completion
    }

    fun persistNamedQueue(
        namedQueueDao: NamedQueueDao,
        snapshot: QueueStateSnapshot,
    ): Deferred<Unit> {
        val completion = CompletableDeferred<Unit>()
        check(
            writes
                .trySend(
                    Write(
                        queueDao = null,
                        namedQueueDao = namedQueueDao,
                        database = null,
                        snapshot = snapshot,
                        playbackPreferences = null,
                        playbackState = null,
                        action = null,
                        completion = completion,
                    ),
                ).isSuccess,
        )
        return completion
    }

    /** Runs a direct repository mutation in the same serial order as queued snapshots. */
    suspend fun runOrdered(action: suspend () -> Unit) {
        val completion = CompletableDeferred<Unit>()
        check(
            writes
                .trySend(
                    Write(
                        queueDao = null,
                        namedQueueDao = null,
                        database = null,
                        snapshot = null,
                        playbackPreferences = null,
                        playbackState = null,
                        action = action,
                        completion = completion,
                    ),
                ).isSuccess,
        )
        completion.await()
    }

    suspend fun awaitPendingWrites() {
        runOrdered {}
    }
}
