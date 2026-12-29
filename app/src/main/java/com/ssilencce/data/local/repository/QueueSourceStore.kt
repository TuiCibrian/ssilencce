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
import androidx.core.content.edit
import com.ssilencce.core.model.queue.QueueSource
import kotlinx.serialization.json.Json

/**
 * Persists the mapping named queue id -> [QueueSource] as a single JSON document in preferences.
 *
 * A Room table would force a schema migration for optional metadata, so this stays outside the
 * database. The document is small (at most one entry per saved queue); it is decoded on demand so
 * a settings restore that replaces SharedPreferences is always reflected.
 */
class QueueSourceStore(
    private val preferences: SharedPreferences,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    private val lock = Any()

    fun get(queueId: String): QueueSource? = synchronized(lock) { entries()[queueId] }

    fun put(
        queueId: String,
        source: QueueSource,
    ) {
        synchronized(lock) {
            val entries = entries()
            if (entries[queueId] == source) return
            entries[queueId] = source
            persist(entries)
        }
    }

    fun copy(
        fromQueueId: String,
        toQueueId: String,
    ) {
        synchronized(lock) {
            val entries = entries()
            val source = entries[fromQueueId] ?: return
            if (entries[toQueueId] == source) return
            entries[toQueueId] = source
            persist(entries)
        }
    }

    fun remove(queueId: String) = removeAll(listOf(queueId))

    fun removeAll(queueIds: Collection<String>) {
        synchronized(lock) {
            if (queueIds.isEmpty()) return
            val entries = entries()
            if (entries.keys.removeAll(queueIds.toSet())) persist(entries)
        }
    }

    /** Keeps only mappings whose queue still exists. */
    fun retainAll(queueIds: Collection<String>) {
        synchronized(lock) {
            val entries = entries()
            val keep = queueIds.toHashSet()
            if (entries.keys.retainAll(keep)) persist(entries)
        }
    }

    fun queueIdsForSource(sourceKey: String): List<String> =
        synchronized(lock) {
            entries().filterValues { it.key == sourceKey }.keys.toList()
        }

    fun queueIdsForPlaylist(playlistId: Long): List<String> {
        val key = QueueSource.playlist(playlistId, "").key
        return queueIdsForSource(key)
    }

    fun queueIdsForFavorites(): List<String> = queueIdsForSource(QueueSource.favorites("").key)

    private fun entries(): MutableMap<String, QueueSource> =
        runCatching {
            preferences.getString(KEY, null)?.let { raw ->
                json.decodeFromString<Map<String, QueueSource>>(raw).toMutableMap()
            } ?: mutableMapOf()
        }.onFailure {
            Log.e(TAG, "Could not read queue source store", it)
        }.getOrDefault(mutableMapOf())

    private fun persist(entries: Map<String, QueueSource>) {
        preferences.edit { putString(KEY, json.encodeToString(entries)) }
    }

    companion object {
        private const val TAG = "QueueSourceStore"
        private const val KEY = "named_queue_sources"
    }
}
