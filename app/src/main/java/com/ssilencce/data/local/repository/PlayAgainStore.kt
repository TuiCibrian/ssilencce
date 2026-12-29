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
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json

/**
 * Persists scheduled "Play again" repeats as queue id -> media id -> remaining plays.
 *
 * The counters belong to the named queue they were scheduled on, so switching queues keeps each
 * counter with its own queue. A plain JSON document in the default preferences avoids a Room
 * migration; it is included in the Settings backup and in every named-queue backup entry.
 */
class PlayAgainStore(
    private val preferences: SharedPreferences,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    private val lock = Any()
    private val _countsFlow = MutableStateFlow<Map<String, Map<String, Int>>>(emptyMap())
    val countsFlow: StateFlow<Map<String, Map<String, Int>>> = _countsFlow.asStateFlow()

    private val preferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY) {
                synchronized(lock) { _countsFlow.value = readDocument() }
            }
        }

    init {
        synchronized(lock) { _countsFlow.value = readDocument() }
        preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
    }

    /** Adds one scheduled play. Returns the resulting counter. */
    fun add(
        queueId: String,
        mediaId: String,
    ): Int =
        update { document ->
            val queue = document.getOrPut(queueId) { mutableMapOf() }
            val next = ((queue[mediaId] ?: 0) + 1).coerceAtMost(MAX_REPEATS)
            queue[mediaId] = next
            next
        }

    /** Sets the exact scheduled play count for a row (0 removes it). Returns the clamped count. */
    fun setCount(
        queueId: String,
        mediaId: String,
        count: Int,
    ): Int {
        val normalized = count.coerceIn(0, MAX_REPEATS)
        return update { document ->
            val queue = document[queueId]
            if (normalized == 0) {
                queue?.remove(mediaId)
            } else {
                document.getOrPut(queueId) { mutableMapOf() }[mediaId] = normalized
            }
            normalized
        }
    }

    /** Removes one scheduled play. Returns the resulting counter. */
    fun removeOne(
        queueId: String,
        mediaId: String,
    ): Int =
        update { document ->
            val queue = document[queueId] ?: return@update 0
            val next = (queue[mediaId] ?: 0) - 1
            if (next > 0) {
                queue[mediaId] = next
            } else {
                queue.remove(mediaId)
            }
            next.coerceAtLeast(0)
        }

    /** Consumes one scheduled play. Returns true when a repeat was actually pending. */
    fun consume(
        queueId: String,
        mediaId: String,
    ): Boolean =
        update { document ->
            val queue = document[queueId] ?: return@update false
            val current = queue[mediaId] ?: return@update false
            if (current <= 1) {
                queue.remove(mediaId)
            } else {
                queue[mediaId] = current - 1
            }
            true
        }

    fun remove(
        queueId: String,
        mediaId: String,
    ) {
        update { document ->
            document[queueId]?.remove(mediaId) != null
        }
    }

    fun removeMediaIds(
        queueId: String,
        mediaIds: Collection<String>,
    ) {
        if (mediaIds.isEmpty()) return
        update { document ->
            document[queueId]?.keys?.removeAll(mediaIds.toSet()) == true
        }
    }

    fun clearQueue(queueId: String) {
        update { document -> document.remove(queueId) != null }
    }

    fun countsFor(queueId: String): Map<String, Int> = _countsFlow.value[queueId].orEmpty()

    /** Replaces the counters of a restored queue with the values stored in its backup entry. */
    fun replaceQueue(
        queueId: String,
        counts: Map<String, Int>,
    ) {
        val normalized =
            counts
                .filterValues { it > 0 }
                .mapValues { (_, count) -> count.coerceAtMost(MAX_REPEATS) }
        update { document ->
            if (normalized.isEmpty()) {
                document.remove(queueId) != null
            } else {
                document[queueId] = normalized.toMutableMap()
                true
            }
        }
    }

    fun clearOthers(keepQueueId: String) {
        update { document -> document.keys.retainAll(setOf(keepQueueId)) }
    }

    /** Drops counters whose media item no longer belongs to the queue. */
    fun retain(
        queueId: String,
        mediaIds: Collection<String>,
    ) {
        val keep = mediaIds.toHashSet()
        update { document ->
            val queue = document[queueId] ?: return@update false
            queue.keys.retainAll(keep)
        }
    }

    /** Copies the counters of [fromQueueId] into [toQueueId] ("Save as" keeps pending plays). */
    fun copy(
        fromQueueId: String,
        toQueueId: String,
    ) {
        if (fromQueueId == toQueueId) return
        update { document ->
            val source = document[fromQueueId]?.toMutableMap() ?: mutableMapOf()
            if (document[toQueueId] == source) return@update false
            document[toQueueId] = source
            true
        }
    }

    private fun <T> update(transform: (MutableMap<String, MutableMap<String, Int>>) -> T): T =
        synchronized(lock) {
            val previous = _countsFlow.value
            val document = previous.toMutableDocument()
            val result = transform(document)
            val cleaned =
                document
                    .mapValues { (_, queue) -> queue.toMap() }
                    .filterValues { it.isNotEmpty() }
            if (cleaned != previous) {
                _countsFlow.value = cleaned
                preferences.edit { putString(KEY, json.encodeToString(cleaned)) }
            }
            result
        }

    private fun readDocument(): Map<String, Map<String, Int>> =
        runCatching {
            preferences.getString(KEY, null)?.let { raw ->
                json.decodeFromString<Map<String, Map<String, Int>>>(raw)
            } ?: emptyMap()
        }.getOrDefault(emptyMap())

    private fun Map<String, Map<String, Int>>.toMutableDocument(): MutableMap<String, MutableMap<String, Int>> =
        entries.associateTo(mutableMapOf<String, MutableMap<String, Int>>()) { (queueId, counts) ->
            queueId to counts.toMutableMap()
        }

    companion object {
        const val MAX_REPEATS = 99
        private const val KEY = "play_again_repeats"
    }
}
