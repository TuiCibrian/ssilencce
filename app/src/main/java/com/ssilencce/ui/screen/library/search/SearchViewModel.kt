package com.ssilencce.ui.screen.library.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssilencce.core.model.action.SongClickBehavior
import com.ssilencce.data.SearchFilter
import com.ssilencce.data.local.repository.Repository
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.search.SearchQuery
import com.ssilencce.extensions.media.indexOfSong
import com.ssilencce.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class SearchViewModel(
    private val repository: Repository,
) : ViewModel() {
    data class SearchQueueRequest(
        val songs: List<Song>,
        val position: Int,
        val behavior: SongClickBehavior,
        val query: String?,
    )

    private val searchQuery = MutableStateFlow(SearchQuery())

    private val _searchFilter = MutableStateFlow<SearchFilter?>(null)
    val searchFilter = _searchFilter.asStateFlow()

    private val _searchResult = MutableStateFlow<List<Any>>(emptyList())
    val searchResult = _searchResult.asStateFlow()

    private val _queueFlow = MutableSharedFlow<SearchQueueRequest>()
    val queueFlow = _queueFlow.asSharedFlow()

    init {
        @OptIn(FlowPreview::class)
        combine(searchQuery, searchFilter) { query, filter -> query to filter }
            .debounce(300)
            .distinctUntilChanged()
            .onEach { (query, filter) ->
                val result = repository.search(query, filter)
                _searchResult.value = result
            }.flowOn(Dispatchers.IO)
            .launchIn(viewModelScope)
    }

    fun updateFilter(filter: SearchFilter?) {
        _searchFilter.value = filter
    }

    fun updateQuery(
        mode: SearchQuery.FilterMode? = searchQuery.value.filterMode,
        query: String? = searchQuery.value.searched,
    ) {
        searchQuery.value = searchQuery.value.copy(filterMode = mode, searched = query)
    }

    fun songClick(
        song: Song,
        results: List<Any>,
    ) = viewModelScope.launch(Dispatchers.IO) {
        val songs =
            if (Preferences.playAllSongsWhenSearching) {
                repository.allSongs()
            } else {
                results.filterIsInstance<Song>()
            }
        val startPos =
            if (songs.size == 1) {
                if (songs.singleOrNull { it.id == song.id } != null) 0 else -1
            } else {
                songs.indexOfSong(song.id).coerceAtLeast(0)
            }
        if (startPos != -1) {
            _queueFlow.emit(
                SearchQueueRequest(
                    songs = songs,
                    position = startPos,
                    behavior = Preferences.songClickAction,
                    query = searchQuery.value.searched?.takeUnless { Preferences.playAllSongsWhenSearching },
                ),
            )
        }
    }

    fun refresh() {
        searchQuery.value = searchQuery.value.copy(timestamp = System.currentTimeMillis())
    }
}
