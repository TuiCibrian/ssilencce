/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

package com.ssilencce.data.local.repository

import android.content.SharedPreferences
import androidx.core.content.edit
import com.ssilencce.data.local.room.NamedQueueSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json

/**
 * Persists the user's manual order of saved queues as a JSON list of queue ids.
 *
 * The queue table keeps its own creation/LRU timestamps; this document only decides the order in
 * which queues are listed and chained. A missing id is ignored, and ids of deleted/evicted queues
 * are pruned by [retainAll] whenever the repository mutates the queue set.
 */
class NamedQueueOrderStore(
    private val preferences: SharedPreferences,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    private val lock = Any()
    private val _orderFlow = MutableStateFlow(readOrder())
    val orderFlow: StateFlow<List<String>> = _orderFlow.asStateFlow()

    private val preferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY) {
                synchronized(lock) { _orderFlow.value = readOrder() }
            }
        }

    init {
        preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
    }

    fun order(): List<String> = _orderFlow.value

    fun remove(queueId: String) = update { current -> current.filterNot { it == queueId } }

    fun retainAll(queueIds: Collection<String>) {
        val keep = queueIds.toHashSet()
        update { current -> current.filter { it in keep } }
    }

    fun replace(queueIds: List<String>) = update { queueIds.distinct() }

    private fun update(transform: (List<String>) -> List<String>): Boolean =
        synchronized(lock) {
            val current = _orderFlow.value
            val next = transform(current).distinct()
            if (next == current) return@synchronized false
            _orderFlow.value = next
            preferences.edit { putString(KEY, json.encodeToString(next)) }
            true
        }

    private fun readOrder(): List<String> =
        runCatching {
            preferences.getString(KEY, null)?.let { raw ->
                json.decodeFromString<List<String>>(raw)
            } ?: emptyList()
        }.getOrDefault(emptyList())

    companion object {
        private const val KEY = "named_queue_order"
    }
}

/** Applies the persisted id order on top of a DAO summary list without changing summary data. */
object NamedQueueOrderPolicy {
    fun applyOrder(
        summaries: List<NamedQueueSummary>,
        order: List<String>,
    ): List<NamedQueueSummary> {
        if (summaries.isEmpty()) return summaries
        if (order.isEmpty()) return summaries
        val byId = summaries.associateBy { it.id }
        val result = ArrayList<NamedQueueSummary>(summaries.size)
        val seen = HashSet<String>(summaries.size)
        order.forEach { queueId ->
            byId[queueId]?.let { summary ->
                if (seen.add(summary.id)) result.add(summary)
            }
        }
        summaries.forEach { summary ->
            if (seen.add(summary.id)) result.add(summary)
        }
        return result
    }
}
