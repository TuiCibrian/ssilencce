/*
 * Copyright (c) 2026 Christians MartA-nez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.playback

import android.content.SharedPreferences
import androidx.annotation.OptIn
import androidx.core.content.edit
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.ssilencce.data.local.repository.QueueNamePolicy
import com.ssilencce.data.local.room.NamedQueueDao
import com.ssilencce.data.local.room.NamedQueueEntity
import com.ssilencce.data.local.room.NamedQueueItemEntity
import com.ssilencce.data.local.room.QueueDao
import com.ssilencce.data.local.room.QueueEntity
import com.ssilencce.util.ACTIVE_NAMED_QUEUE_ID
import com.ssilencce.util.LEGACY_PLAYING_QUEUE_MIGRATED
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * One-shot migration of the pre-unification playing queue into a named queue.
 *
 * The migration prefers an existing named queue with the exact same ordered songs (so an earlier
 * saved queue keeps its name and source mapping) and otherwise creates "Recovered queue". The
 * active binding and the migration marker are written together, which makes a second run a no-op.
 */
@OptIn(UnstableApi::class)
class LegacyPlayingQueueMigration(
    private val queueDao: QueueDao,
    private val namedQueueDao: NamedQueueDao,
    private val preferences: SharedPreferences,
    private val playbackPreferences: SharedPreferences,
    private val recoveredQueueName: String,
) {
    private val mutex = Mutex()

    suspend fun migrateIfNeeded() =
        mutex.withLock {
            if (preferences.getBoolean(LEGACY_PLAYING_QUEUE_MIGRATED, false)) return@withLock

            val activeQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
            if (activeQueueId != null) {
                if (namedQueueDao.queue(activeQueueId) != null) {
                    markDone()
                    return@withLock
                }
                preferences.edit(commit = true) { remove(ACTIVE_NAMED_QUEUE_ID) }
            }

            val legacyItems = queueDao.savedItems().sortedBy { it.order }
            if (legacyItems.isEmpty()) {
                markDone()
                return@withLock
            }
            val legacyMediaIds = legacyItems.map { it.id }
            val savedQueues = namedQueueDao.queuesWithItems()
            val matchingQueue =
                savedQueues.firstOrNull { queue ->
                    queue.orderedItems().map { it.mediaId } == legacyMediaIds
                }
            val queueId =
                if (matchingQueue != null) {
                    val queue = matchingQueue.queue
                    val resumeIndex =
                        playbackPreferences
                            .getInt(PersistentStorage.LAST_INDEX, queue.resumeIndex)
                            .coerceIn(0, legacyMediaIds.lastIndex)
                    val resumePositionMs =
                        playbackPreferences
                            .getLong(PersistentStorage.POSITION_IN_TRACK, queue.resumePositionMs)
                            .coerceAtLeast(0L)
                    namedQueueDao.updateResumeState(
                        queueId = queue.id,
                        resumeIndex = resumeIndex,
                        resumePositionMs = resumePositionMs,
                        repeatMode = queue.repeatMode,
                        shuffleEnabled = queue.shuffleEnabled,
                        updatedAt = System.currentTimeMillis(),
                    )
                    queue.id
                } else {
                    createRecoveredQueue(legacyItems, savedQueues.map { it.queue.name })
                }
            preferences.edit(commit = true) {
                putString(ACTIVE_NAMED_QUEUE_ID, queueId)
                putBoolean(LEGACY_PLAYING_QUEUE_MIGRATED, true)
            }
        }

    private suspend fun createRecoveredQueue(
        legacyItems: List<QueueEntity>,
        existingNames: List<String>,
    ): String {
        val now = System.currentTimeMillis()
        val resumeIndex =
            playbackPreferences
                .getInt(PersistentStorage.LAST_INDEX, 0)
                .coerceIn(0, legacyItems.lastIndex)
        val queue =
            NamedQueueEntity(
                id = UUID.randomUUID().toString(),
                name = QueueNamePolicy.uniqueName(recoveredQueueName, existingNames),
                createdAt = now,
                updatedAt = now,
                resumeIndex = resumeIndex,
                resumePositionMs =
                    playbackPreferences
                        .getLong(PersistentStorage.POSITION_IN_TRACK, 0L)
                        .coerceAtLeast(0L),
                repeatMode = playbackPreferences.getInt(PersistentStorage.REPEAT_MODE, Player.REPEAT_MODE_OFF),
                shuffleEnabled = playbackPreferences.getBoolean(PersistentStorage.SHUFFLE_MODE, false),
            )
        namedQueueDao.saveQueue(
            queue = queue,
            items =
                legacyItems.mapIndexed { index, item ->
                    NamedQueueItemEntity(queueId = queue.id, order = index, mediaId = item.id)
                },
        )
        return queue.id
    }

    private fun markDone() {
        preferences.edit(commit = true) { putBoolean(LEGACY_PLAYING_QUEUE_MIGRATED, true) }
    }
}
