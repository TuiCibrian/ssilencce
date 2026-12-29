/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssilencce.core.model.library.PlayAllMode
import com.ssilencce.core.sort.SongSortMode
import com.ssilencce.data.local.tags.ExtraTagsIndex
import com.ssilencce.data.model.Song
import com.ssilencce.util.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private const val TAG_BUILD_CANCEL_CHECK = 32

data class TagValueSongs(
    val value: String,
    val songs: List<Song>,
)

data class TagNameSongs(
    val name: String,
    val values: List<TagValueSongs>,
    val songCount: Int,
)

enum class TagsLevel {
    Names,
    Values,
    Songs,
}

data class TagsUiState(
    val loading: Boolean = true,
    val names: List<TagNameSongs> = emptyList(),
    val selectedTag: String? = null,
    val selectedValue: String? = null,
    val playAllMode: PlayAllMode = PlayAllMode.Off,
) {
    val level: TagsLevel
        get() =
            when {
                selectedTag == null -> TagsLevel.Names
                selectedValue == null -> TagsLevel.Values
                else -> TagsLevel.Songs
            }

    val selectedTagGroup: TagNameSongs?
        get() = names.firstOrNull { it.name == selectedTag }

    val selectedValueSongs: List<Song>
        get() =
            selectedTagGroup
                ?.values
                ?.firstOrNull { it.value == selectedValue }
                ?.songs
                .orEmpty()
}

/**
 * Loads the shared [ExtraTagsIndex] snapshot while the Tags section is open
 * and groups custom tags by name -> distinct value (with song count) -> songs.
 * The index refresh is incremental (only changed files are re-read).
 */
class TagsViewModel(
    private val extraTagsIndex: ExtraTagsIndex,
) : ViewModel() {
    private val _state = MutableStateFlow(TagsUiState())
    val state: StateFlow<TagsUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var reloadRequested = false

    init {
        refresh()
    }

    fun refresh() {
        if (loadJob?.isActive == true) {
            reloadRequested = true
            return
        }
        loadJob =
            viewModelScope.launch {
                do {
                    reloadRequested = false
                    _state.update { it.copy(loading = true) }
                    try {
                        val groups =
                            withContext(Dispatchers.Default) {
                                val refreshed = extraTagsIndex.refreshWithSongs()
                                buildGroups(refreshed.snapshot, refreshed.songs)
                            }
                        _state.update { current ->
                            val selectedTag =
                                current.selectedTag?.takeIf { tag -> groups.any { it.name == tag } }
                            val selectedValue =
                                current.selectedValue?.takeIf { value ->
                                    groups
                                        .firstOrNull { it.name == selectedTag }
                                        ?.values
                                        ?.any { it.value == value } == true
                                }
                            val mode =
                                if (selectedTag != null && selectedValue != null) {
                                    Preferences.tagPlayAllMode(selectedTag, selectedValue)
                                } else {
                                    PlayAllMode.Off
                                }
                            current.copy(
                                loading = false,
                                names = groups,
                                selectedTag = selectedTag,
                                selectedValue = selectedValue,
                                playAllMode = mode,
                            )
                        }
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        _state.update { it.copy(loading = false) }
                    }
                } while (reloadRequested)
            }
    }

    fun onMediaContentChanged() {
        refresh()
    }

    fun openTag(name: String) {
        val current = _state.value
        if (current.names.none { it.name == name }) return
        _state.value =
            current.copy(
                selectedTag = name,
                selectedValue = null,
                playAllMode = PlayAllMode.Off,
            )
    }

    fun openValue(value: String) {
        val current = _state.value
        val tag = current.selectedTag ?: return
        val exists =
            current.names
                .firstOrNull { it.name == tag }
                ?.values
                ?.any { it.value == value } == true
        if (!exists) return
        _state.value =
            current.copy(
                selectedValue = value,
                playAllMode = Preferences.tagPlayAllMode(tag, value),
            )
    }

    fun navigateBack(): Boolean {
        val current = _state.value
        return when {
            current.selectedValue != null -> {
                _state.value =
                    current.copy(
                        selectedValue = null,
                        playAllMode = PlayAllMode.Off,
                    )
                true
            }

            current.selectedTag != null -> {
                _state.value =
                    current.copy(
                        selectedTag = null,
                        selectedValue = null,
                        playAllMode = PlayAllMode.Off,
                    )
                true
            }

            else -> {
                false
            }
        }
    }

    fun onModeSelected(mode: PlayAllMode) {
        val current = _state.value
        val tag = current.selectedTag ?: return
        val value = current.selectedValue ?: return
        Preferences.setTagPlayAllMode(tag, value, mode)
        _state.value = current.copy(playAllMode = mode)
    }

    private suspend fun buildGroups(
        snapshot: ExtraTagsIndex.Snapshot,
        songs: List<Song>,
    ): List<TagNameSongs> {
        val songById = songs.associateBy { it.id }
        val groups = HashMap<String, HashMap<String, MutableSet<Long>>>()
        var entryIndex = 0
        snapshot.entries.values.forEach { entry ->
            if (entryIndex++ % TAG_BUILD_CANCEL_CHECK == 0) {
                currentCoroutineContext().ensureActive()
            }
            entry.customTags.forEach { (name, values) ->
                val valueMap = groups.getOrPut(name) { HashMap() }
                values.forEach { value ->
                    valueMap.getOrPut(value) { HashSet() }.add(entry.songId)
                }
            }
        }
        val sortedEntries =
            groups.entries.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.key })
        val result = ArrayList<TagNameSongs>(sortedEntries.size)
        sortedEntries.forEachIndexed { index, (name, valueMap) ->
            if (index % TAG_BUILD_CANCEL_CHECK == 0) {
                currentCoroutineContext().ensureActive()
            }
            val values =
                valueMap.entries
                    .mapNotNull { (value, ids) ->
                        val matching =
                            ids
                                .mapNotNull { songById[it] }
                                .let { list -> with(SongSortMode.AllSongs) { list.sorted() } }
                        if (matching.isEmpty()) null else TagValueSongs(value, matching)
                    }.sortedWith(
                        compareByDescending<TagValueSongs> { it.songs.size }
                            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.value },
                    )
            val songCount =
                values
                    .flatMap { value -> value.songs.map { it.id } }
                    .toSet()
                    .size
            result += TagNameSongs(name = name, values = values, songCount = songCount)
        }
        return result
            .filter { it.values.isNotEmpty() }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name.lowercase(Locale.ROOT) })
    }
}
