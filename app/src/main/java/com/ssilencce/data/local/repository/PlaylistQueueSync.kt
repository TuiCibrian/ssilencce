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

import android.content.SharedPreferences
import android.util.Log
import com.ssilencce.util.ACTIVE_NAMED_QUEUE_ID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps playlist-sourced named queues aligned with their playlist.
 *
 * The database update is independent of playback so it also works while the playback service is
 * not running. When it is running and the active named queue is one of the affected queues, the
 * attached [Handler] mirrors the same add/remove operations into the live player timeline without
 * interrupting playback (the persistence layer then writes the final timeline back).
 */
class PlaylistQueueSync(
    private val namedQueueRepository: NamedQueueRepository,
    private val queueSourceStore: QueueSourceStore,
    private val playAgainStore: PlayAgainStore,
    private val preferences: SharedPreferences,
) {
    interface Handler {
        suspend fun activeMediaId(): String?

        suspend fun applyTimelineChange(
            addedMediaIds: List<String>,
            removedMediaIds: List<String>,
        )
    }

    private val mutex = Mutex()

    @Volatile
    private var handler: Handler? = null

    fun attach(handler: Handler) {
        this.handler = handler
    }

    fun detach(handler: Handler) {
        if (this.handler === handler) this.handler = null
    }

    /**
     * @param playlistId playlist whose songs changed.
     * @param includeFavoritesSource also update queues started from the Favorites smart list, which
     * is backed by the same Favorites playlist.
     */
    suspend fun onPlaylistSongsChanged(
        playlistId: Long,
        addedSongIds: List<Long>,
        removedSongIds: List<Long>,
        includeFavoritesSource: Boolean = false,
    ) {
        if (addedSongIds.isEmpty() && removedSongIds.isEmpty()) return
        try {
            mutex.withLock {
                val queueIds =
                    buildList {
                        addAll(queueSourceStore.queueIdsForPlaylist(playlistId))
                        if (includeFavoritesSource) addAll(queueSourceStore.queueIdsForFavorites())
                    }.distinct()
                if (queueIds.isEmpty()) return
                val activeQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
                val playingMediaId =
                    runCatching { handler?.activeMediaId() }
                        .onFailure { Log.e(TAG, "Could not read the active media id", it) }
                        .getOrNull()
                val updates =
                    namedQueueRepository.updatePlaylistQueues(
                        queueIds = queueIds,
                        addedMediaIds = addedSongIds.map { it.toString() },
                        removedMediaIds = removedSongIds.map { it.toString() },
                        protectedMediaId = playingMediaId,
                    )
                if (removedSongIds.isNotEmpty()) {
                    updates.forEach { update ->
                        playAgainStore.removeMediaIds(update.queueId, update.removedMediaIds)
                    }
                }
                val activeUpdate = updates.firstOrNull { it.queueId == activeQueueId } ?: return
                if (activeUpdate.addedMediaIds.isEmpty() && activeUpdate.removedMediaIds.isEmpty()) {
                    return
                }
                runCatching {
                    handler?.applyTimelineChange(
                        addedMediaIds = activeUpdate.addedMediaIds,
                        removedMediaIds = activeUpdate.removedMediaIds,
                    )
                }.onFailure { Log.e(TAG, "Could not apply the playlist change to the timeline", it) }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            // The playlist mutation already happened; a queue-sync failure must not fail it.
            Log.e(TAG, "Could not sync playlist queues", error)
        }
    }

    private companion object {
        private const val TAG = "PlaylistQueueSync"
    }
}
