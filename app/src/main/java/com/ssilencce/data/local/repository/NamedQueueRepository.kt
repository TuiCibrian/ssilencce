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

package com.ssilencce.data.local.repository

import androidx.room.withTransaction
import com.ssilencce.core.SsilencceDatabase
import com.ssilencce.data.local.room.NamedQueueDao
import com.ssilencce.data.local.room.NamedQueueEntity
import com.ssilencce.data.local.room.NamedQueueItemEntity
import com.ssilencce.data.local.room.NamedQueueSummary
import com.ssilencce.data.local.room.NamedQueueWithItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

class NamedQueueLimitException(
    val limit: Int = QueueNamePolicy.MAX_NAMED_QUEUES,
) : IllegalStateException("Named queue limit reached: $limit")

class NamedQueueNameException(
    val error: QueueNamePolicy.Error,
) : IllegalArgumentException("Invalid named queue name: $error")

data class NamedQueueRenameResult(
    val name: String,
    val replacedQueueId: String?,
)

data class NamedQueueCreateResult(
    val queue: NamedQueueEntity,
    val evictedQueueId: String? = null,
    val evictedQueueName: String? = null,
)

data class NamedQueueAutoCreateResult(
    val queue: NamedQueueEntity,
    val replacedExisting: Boolean = false,
    val evictedQueueId: String? = null,
)

data class PlaylistQueueUpdate(
    val queueId: String,
    val addedMediaIds: List<String>,
    val removedMediaIds: List<String>,
)

data class NamedQueueMergeResult(
    val targetName: String,
    val addedCount: Int,
    val skippedCount: Int,
)

data class NamedQueueSnapshot(
    val mediaIds: List<String>,
    val resumeIndex: Int,
    val resumePositionMs: Long,
    val repeatMode: Int,
    val shuffleEnabled: Boolean,
) {
    val isEmpty: Boolean
        get() = mediaIds.isEmpty()
}

/**
 * Single writer for named queues. The active playback queue stays in [com.ssilencce.data.local.room.QueueEntity];
 * named queues are user-created snapshots that can be loaded into it.
 */
class NamedQueueRepository(
    private val dao: NamedQueueDao,
    private val database: SsilencceDatabase,
    private val orderStore: NamedQueueOrderStore,
) {
    private val mutex = Mutex()

    fun summariesFlow(): Flow<List<NamedQueueSummary>> =
        combine(dao.summariesFlow(), orderStore.orderFlow) { summaries, order ->
            NamedQueueOrderPolicy.applyOrder(summaries, order)
        }

    suspend fun summaries(): List<NamedQueueSummary> = dao.summaries()

    /**
     * Stable list order used by the queue-end chain: manual order first, then queues that appeared
     * outside the order document (created before the store existed or restored by a backup).
     */
    suspend fun orderedQueueIds(): List<String> {
        val summaries = dao.summaries()
        orderStore.retainAll(summaries.map { it.id })
        return NamedQueueOrderPolicy.applyOrder(summaries, orderStore.order()).map { it.id }
    }

    /** Commits one drag-and-drop result. Unknown ids are dropped; omitted queues stay at the end. */
    suspend fun reorder(orderedIds: List<String>) =
        mutex.withLock {
            val existing = dao.summaries()
            val existingIds = existing.mapTo(HashSet()) { it.id }
            val requested = orderedIds.filter { it in existingIds }.distinct()
            val remaining =
                NamedQueueOrderPolicy
                    .applyOrder(existing, orderStore.order())
                    .map { it.id }
                    .filterNot { it in requested }
            orderStore.replace(requested + remaining)
        }

    suspend fun queue(queueId: String): NamedQueueWithItems? =
        dao.queue(queueId)?.let { queue ->
            NamedQueueWithItems(queue, dao.items(queueId))
        }

    /**
     * Re-creates a queue snapshot captured before a delete. Used by the Undo action of the shared
     * feedback host; the queue is restored as a saved queue, never re-activated.
     */
    suspend fun restore(snapshot: NamedQueueWithItems): Boolean =
        mutex.withLock {
            if (dao.queue(snapshot.queue.id) != null) return@withLock false
            if (!QueueNamePolicy.canCreate(dao.queues().size)) return@withLock false
            dao.saveQueue(snapshot.queue, snapshot.items)
            publishManualOrder()
            true
        }

    suspend fun create(
        requestedName: String,
        snapshot: NamedQueueSnapshot,
        deleteLeastRecentWhenFull: Boolean = false,
        protectedQueueId: String? = null,
    ): NamedQueueCreateResult =
        mutex.withLock {
            val result =
                database.withTransaction {
                    val existing = dao.queues()
                    var evicted: NamedQueueEntity? = null
                    if (!QueueNamePolicy.canCreate(existing.size)) {
                        if (!deleteLeastRecentWhenFull) {
                            throw NamedQueueLimitException()
                        }
                        evicted =
                            NamedQueueMaintenancePolicy.leastRecentlyUsed(
                                queues = existing,
                                protectedQueueId = protectedQueueId,
                            ) ?: throw NamedQueueLimitException()
                        dao.deleteQueueWithItems(evicted.id)
                    }
                    val remainingNames =
                        existing
                            .filterNot { it.id == evicted?.id }
                            .map { it.name }
                    val name =
                        QueueNamePolicy.uniqueName(
                            validatedName(requestedName),
                            remainingNames,
                        )
                    val now = System.currentTimeMillis()
                    val entity =
                        NamedQueueEntity(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            createdAt = now,
                            updatedAt = now,
                            resumeIndex = snapshot.resumeIndex,
                            resumePositionMs = snapshot.resumePositionMs,
                            repeatMode = snapshot.repeatMode,
                            shuffleEnabled = snapshot.shuffleEnabled,
                        )
                    dao.saveQueue(entity, snapshot.toItems(entity.id))
                    NamedQueueCreateResult(
                        queue = entity,
                        evictedQueueId = evicted?.id,
                        evictedQueueName = evicted?.name,
                    )
                }
            publishManualOrder()
            result
        }

    /**
     * Creates the named queue an automatic playback start asks for.
     *
     * A queue with the same name already exists -> its content/resume state is replaced and it is
     * reused (the user decision for same-name sources). Otherwise the least recently used queue is
     * evicted when the hard limit is reached. The outgoing active queue is protected from eviction.
     */
    suspend fun createOrReplaceByName(
        requestedName: String,
        snapshot: NamedQueueSnapshot,
        protectedQueueId: String? = null,
    ): NamedQueueAutoCreateResult =
        mutex.withLock {
            val result =
                database.withTransaction {
                    val existing = dao.queues()
                    val baseName =
                        QueueNamePolicy
                            .normalize(requestedName)
                            .take(QueueNamePolicy.MAX_NAME_LENGTH)
                    val sameName =
                        existing.firstOrNull {
                            it.name.equals(baseName, ignoreCase = true)
                        }
                    if (sameName != null) {
                        val updated =
                            sameName.copy(
                                updatedAt = System.currentTimeMillis(),
                                resumeIndex = snapshot.resumeIndex,
                                resumePositionMs = snapshot.resumePositionMs,
                                repeatMode = snapshot.repeatMode,
                                shuffleEnabled = snapshot.shuffleEnabled,
                            )
                        dao.saveQueue(updated, snapshot.toItems(sameName.id))
                        return@withTransaction NamedQueueAutoCreateResult(
                            queue = updated,
                            replacedExisting = true,
                        )
                    }
                    var evicted: NamedQueueEntity? = null
                    if (!QueueNamePolicy.canCreate(existing.size)) {
                        evicted =
                            NamedQueueMaintenancePolicy.leastRecentlyUsed(
                                queues = existing,
                                protectedQueueId = protectedQueueId,
                            ) ?: throw NamedQueueLimitException()
                        dao.deleteQueueWithItems(evicted.id)
                    }
                    val remainingNames =
                        existing
                            .filterNot { it.id == evicted?.id }
                            .map { it.name }
                    val name = QueueNamePolicy.uniqueName(baseName, remainingNames)
                    val now = System.currentTimeMillis()
                    val entity =
                        NamedQueueEntity(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            createdAt = now,
                            updatedAt = now,
                            resumeIndex = snapshot.resumeIndex,
                            resumePositionMs = snapshot.resumePositionMs,
                            repeatMode = snapshot.repeatMode,
                            shuffleEnabled = snapshot.shuffleEnabled,
                        )
                    dao.saveQueue(entity, snapshot.toItems(entity.id))
                    NamedQueueAutoCreateResult(
                        queue = entity,
                        evictedQueueId = evicted?.id,
                    )
                }
            publishManualOrder()
            result
        }

    /**
     * Applies a playlist content change to every queue whose source is that playlist. Added songs
     * are appended once; removed songs disappear unless they are the currently playing item.
     * Reordering is intentionally not propagated: passing the full playlist again adds nothing.
     */
    suspend fun updatePlaylistQueues(
        queueIds: Collection<String>,
        addedMediaIds: List<String>,
        removedMediaIds: List<String>,
        protectedMediaId: String?,
    ): List<PlaylistQueueUpdate> =
        mutex.withLock {
            database.withTransaction {
                val added = addedMediaIds.distinct()
                val removed = removedMediaIds.distinct()
                queueIds.distinct().mapNotNull { queueId ->
                    val queue = dao.queue(queueId) ?: return@mapNotNull null
                    val items = dao.items(queueId).sortedBy { it.order }.map { it.mediaId }
                    val removedHere = mutableListOf<String>()
                    var updated =
                        if (removed.isEmpty()) {
                            items
                        } else {
                            val removeSet = removed.toHashSet()
                            items.filterNot { mediaId ->
                                (mediaId in removeSet && mediaId != protectedMediaId).also { removedFromQueue ->
                                    if (removedFromQueue) removedHere += mediaId
                                }
                            }
                        }
                    val addedHere = mutableListOf<String>()
                    if (added.isNotEmpty()) {
                        val seen = updated.toHashSet()
                        added.forEach { mediaId ->
                            if (seen.add(mediaId)) {
                                updated += mediaId
                                addedHere += mediaId
                            }
                        }
                    }
                    if (updated == items) return@mapNotNull null
                    val previousResumeMediaId = items.getOrNull(queue.resumeIndex)
                    val mappedResumeIndex =
                        previousResumeMediaId?.let { updated.indexOf(it) }?.takeIf { it >= 0 }
                    val resumeIndex =
                        mappedResumeIndex
                            ?: queue.resumeIndex.coerceIn(0, (updated.size - 1).coerceAtLeast(0))
                    dao.replaceItemsAndResume(
                        queueId = queueId,
                        items =
                            updated.mapIndexed { index, mediaId ->
                                NamedQueueItemEntity(queueId = queueId, order = index, mediaId = mediaId)
                            },
                        resumeIndex = resumeIndex,
                        resumePositionMs = queue.resumePositionMs,
                        repeatMode = queue.repeatMode,
                        shuffleEnabled = queue.shuffleEnabled,
                        updatedAt = System.currentTimeMillis(),
                    )
                    PlaylistQueueUpdate(
                        queueId = queueId,
                        addedMediaIds = addedHere,
                        removedMediaIds = removedHere,
                    )
                }
            }
        }

    /**
     * Appends the songs of [sourceQueueId] to [targetQueueId]. Both saved queues must exist and
     * differ. The target keeps its name and resume state; only its item list grows. The source
     * queue is kept. Duplicate skipping compares media ids.
     */
    suspend fun merge(
        sourceQueueId: String,
        targetQueueId: String,
        skipDuplicates: Boolean,
    ): NamedQueueMergeResult? =
        mutex.withLock {
            database.withTransaction {
                if (sourceQueueId == targetQueueId) return@withTransaction null
                val source = dao.queue(sourceQueueId) ?: return@withTransaction null
                val target = dao.queue(targetQueueId) ?: return@withTransaction null
                val targetMediaIds =
                    dao.items(targetQueueId).sortedBy { it.order }.map { it.mediaId }
                val sourceMediaIds =
                    dao.items(sourceQueueId).sortedBy { it.order }.map { it.mediaId }
                val mergedMediaIds =
                    NamedQueueMaintenancePolicy.mergeMediaIds(
                        targetMediaIds = targetMediaIds,
                        sourceMediaIds = sourceMediaIds,
                        skipDuplicates = skipDuplicates,
                    )
                if (mergedMediaIds == targetMediaIds) {
                    return@withTransaction NamedQueueMergeResult(
                        targetName = target.name,
                        addedCount = 0,
                        skippedCount = sourceMediaIds.size,
                    )
                }
                val addedCount = mergedMediaIds.size - targetMediaIds.size
                dao.replaceItemsAndResume(
                    queueId = targetQueueId,
                    items =
                        mergedMediaIds.mapIndexed { index, mediaId ->
                            NamedQueueItemEntity(queueId = targetQueueId, order = index, mediaId = mediaId)
                        },
                    resumeIndex = target.resumeIndex,
                    resumePositionMs = target.resumePositionMs,
                    repeatMode = target.repeatMode,
                    shuffleEnabled = target.shuffleEnabled,
                    updatedAt = System.currentTimeMillis(),
                )
                NamedQueueMergeResult(
                    targetName = target.name,
                    addedCount = addedCount,
                    skippedCount = sourceMediaIds.size - addedCount,
                )
            }
        }

    /**
     * Replaces an existing named queue snapshot by id. The requested name is intentionally not
     * applied: the existing queue keeps its stored name and only its snapshot/resume state is
     * overwritten. Active playback queue state is untouched.
     */
    suspend fun replace(
        queueId: String,
        snapshot: NamedQueueSnapshot,
    ): NamedQueueEntity? =
        mutex.withLock {
            val existing = dao.queue(queueId) ?: return@withLock null
            val updated =
                existing.copy(
                    updatedAt = System.currentTimeMillis(),
                    resumeIndex = snapshot.resumeIndex,
                    resumePositionMs = snapshot.resumePositionMs,
                    repeatMode = snapshot.repeatMode,
                    shuffleEnabled = snapshot.shuffleEnabled,
                )
            dao.saveQueue(updated, snapshot.toItems(queueId))
            updated
        }

    suspend fun update(
        queueId: String,
        snapshot: NamedQueueSnapshot,
    ) {
        val existing = dao.queue(queueId) ?: return
        dao.saveQueue(
            existing.copy(
                updatedAt = System.currentTimeMillis(),
                resumeIndex = snapshot.resumeIndex,
                resumePositionMs = snapshot.resumePositionMs,
                repeatMode = snapshot.repeatMode,
                shuffleEnabled = snapshot.shuffleEnabled,
            ),
            snapshot.toItems(queueId),
        )
    }

    /**
     * Moves one stored item of a saved queue. Indices address the persisted `order` column, which
     * is also the queue index shown while browsing the queue. The stored resume item follows its
     * media id; the queue is never activated by this edit.
     */
    suspend fun moveItem(
        queueId: String,
        fromIndex: Int,
        toIndex: Int,
    ): Boolean =
        mutex.withLock {
            database.withTransaction {
                val queue = dao.queue(queueId) ?: return@withTransaction false
                val items = dao.items(queueId).sortedBy { it.order }
                if (fromIndex !in items.indices ||
                    toIndex !in items.indices ||
                    fromIndex == toIndex
                ) {
                    return@withTransaction false
                }
                val mediaIds = items.mapTo(ArrayList(items.size)) { it.mediaId }
                mediaIds.add(toIndex, mediaIds.removeAt(fromIndex))
                writeItemOrder(queue, items, mediaIds)
                true
            }
        }

    /**
     * Moves one stored item directly after the queue's resume item (the song playback would resume
     * at), keeping every other row in the same relative order. A row at or directly after the
     * resume item is already next and returns false. The queue is never activated by this edit.
     */
    suspend fun moveItemAfterResume(
        queueId: String,
        fromIndex: Int,
    ): Boolean =
        mutex.withLock {
            database.withTransaction {
                val queue = dao.queue(queueId) ?: return@withTransaction false
                val items = dao.items(queueId).sortedBy { it.order }
                if (fromIndex !in items.indices) return@withTransaction false
                val resumeIndex = queue.resumeIndex.coerceIn(0, items.lastIndex)
                if (fromIndex == resumeIndex) return@withTransaction false
                val targetIndex =
                    if (fromIndex < resumeIndex) {
                        resumeIndex
                    } else {
                        (resumeIndex + 1).coerceAtMost(items.lastIndex)
                    }
                if (targetIndex == fromIndex) return@withTransaction false
                val mediaIds = items.mapTo(ArrayList(items.size)) { it.mediaId }
                mediaIds.add(targetIndex, mediaIds.removeAt(fromIndex))
                writeItemOrder(queue, items, mediaIds)
                true
            }
        }

    /** Removes one stored item of a saved queue without touching the active playback timeline. */
    suspend fun removeItem(
        queueId: String,
        index: Int,
    ): Boolean =
        mutex.withLock {
            database.withTransaction {
                val queue = dao.queue(queueId) ?: return@withTransaction false
                val items = dao.items(queueId).sortedBy { it.order }
                if (index !in items.indices) return@withTransaction false
                val mediaIds = items.mapTo(ArrayList(items.size - 1)) { it.mediaId }
                mediaIds.removeAt(index)
                writeItemOrder(queue, items, mediaIds)
                true
            }
        }

    /** Re-inserts an item at its previous stored index (undo of [removeItem]). */
    suspend fun insertItem(
        queueId: String,
        index: Int,
        mediaId: String,
    ): Boolean =
        mutex.withLock {
            database.withTransaction {
                val queue = dao.queue(queueId) ?: return@withTransaction false
                val items = dao.items(queueId).sortedBy { it.order }
                if (index !in 0..items.size) return@withTransaction false
                val mediaIds = items.mapTo(ArrayList(items.size + 1)) { it.mediaId }
                mediaIds.add(index, mediaId)
                writeItemOrder(queue, items, mediaIds)
                true
            }
        }

    /** Removes every item of a saved queue; the queue itself (and its name) stays. */
    suspend fun clearItems(queueId: String): Boolean =
        mutex.withLock {
            database.withTransaction {
                val queue = dao.queue(queueId) ?: return@withTransaction false
                val items = dao.items(queueId).sortedBy { it.order }
                if (items.isEmpty()) return@withTransaction false
                writeItemOrder(queue, items, emptyList())
                true
            }
        }

    private suspend fun writeItemOrder(
        queue: NamedQueueEntity,
        previousItems: List<NamedQueueItemEntity>,
        mediaIds: List<String>,
    ) {
        val previousResumeMediaId = previousItems.getOrNull(queue.resumeIndex)?.mediaId
        val resumeIndex =
            previousResumeMediaId
                ?.let { mediaId -> mediaIds.indexOf(mediaId).takeIf { it >= 0 } }
                ?: queue.resumeIndex.coerceIn(0, (mediaIds.size - 1).coerceAtLeast(0))
        dao.replaceItemsAndResume(
            queueId = queue.id,
            items =
                mediaIds.mapIndexed { index, mediaId ->
                    NamedQueueItemEntity(queueId = queue.id, order = index, mediaId = mediaId)
                },
            resumeIndex = resumeIndex,
            resumePositionMs = queue.resumePositionMs,
            repeatMode = queue.repeatMode,
            shuffleEnabled = queue.shuffleEnabled,
            updatedAt = System.currentTimeMillis(),
        )
    }

    /**
     * Normal rename keeps the source queue. When [replaceQueueId] points at another queue,
     * Replace deletes the selected target and renames the source queue to the requested name.
     * Everything runs in one Room transaction. With [uniqueSuffixOnDuplicate] off, a name used by
     * another queue is rejected with [QueueNamePolicy.Error.Duplicate] instead of gaining a
     * numeric suffix.
     */
    suspend fun rename(
        queueId: String,
        requestedName: String,
        replaceQueueId: String? = null,
        uniqueSuffixOnDuplicate: Boolean = true,
    ): NamedQueueRenameResult? =
        mutex.withLock {
            val result =
                database.withTransaction {
                    val source = dao.queue(queueId) ?: return@withTransaction null
                    val base = validatedName(requestedName)
                    val target =
                        replaceQueueId
                            ?.takeIf { it != queueId }
                            ?.let { dao.queue(it) }
                    if (target != null) {
                        dao.deleteQueueWithItems(target.id)
                    }
                    val otherNames =
                        dao
                            .queues()
                            .filterNot { it.id == queueId }
                            .map { it.name }
                    val name =
                        if (uniqueSuffixOnDuplicate) {
                            QueueNamePolicy.uniqueName(base, otherNames)
                        } else {
                            when (val validation = QueueNamePolicy.validate(base, otherNames)) {
                                is QueueNamePolicy.Validation.Valid -> {
                                    validation.name
                                }

                                is QueueNamePolicy.Validation.Invalid -> {
                                    throw NamedQueueNameException(validation.error)
                                }
                            }
                        }
                    if (name != source.name) {
                        dao.renameQueue(queueId, name, System.currentTimeMillis())
                    }
                    NamedQueueRenameResult(name, target?.id)
                }
            result?.replacedQueueId?.let(orderStore::remove)
            result
        }

    suspend fun delete(queueId: String) {
        dao.deleteQueueWithItems(queueId)
        orderStore.remove(queueId)
    }

    /**
     * A queue that reached its end and handed playback to the next queue must start from the top
     * the next time it is visited; keeping its last (finished) position would make it end again
     * immediately.
     */
    suspend fun resetResume(queueId: String) {
        val queue = dao.queue(queueId) ?: return
        dao.updateResumeState(
            queueId = queueId,
            resumeIndex = 0,
            resumePositionMs = 0L,
            repeatMode = queue.repeatMode,
            shuffleEnabled = queue.shuffleEnabled,
            updatedAt = queue.updatedAt,
        )
    }

    suspend fun deleteOthers(activeQueueId: String) {
        dao
            .queues()
            .filterNot { it.id == activeQueueId }
            .forEach { dao.deleteQueueWithItems(it.id) }
        orderStore.retainAll(listOf(activeQueueId))
    }

    /**
     * Seeds/prunes the order document from the current queue set after a create/evict. Existing
     * manual positions stay, and every id that was not listed yet (including a just-created queue)
     * is appended in the DAO's deterministic creation order.
     */
    private suspend fun publishManualOrder() {
        val summaries = dao.summaries()
        orderStore.replace(
            NamedQueueOrderPolicy
                .applyOrder(summaries, orderStore.order())
                .map { it.id },
        )
    }

    private fun validatedName(requested: String): String {
        val name = requested.trim()
        if (name.isBlank()) throw NamedQueueNameException(QueueNamePolicy.Error.Blank)
        if (name.length > QueueNamePolicy.MAX_NAME_LENGTH) {
            throw NamedQueueNameException(QueueNamePolicy.Error.TooLong)
        }
        return name
    }

    private fun NamedQueueSnapshot.toItems(queueId: String): List<NamedQueueItemEntity> =
        mediaIds.mapIndexed { index, mediaId ->
            NamedQueueItemEntity(queueId = queueId, order = index, mediaId = mediaId)
        }
}
