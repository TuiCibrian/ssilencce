/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ssilencce.ui.screen.library.songs

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.core.content.edit
import androidx.recyclerview.widget.GridLayoutManager
import com.ssilencce.R
import com.ssilencce.core.model.GridViewType
import com.ssilencce.core.model.library.PlayAllScreenType
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.core.sort.SongSortMode
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.media.displayArtistName
import com.ssilencce.ui.ISongCallback
import com.ssilencce.ui.adapters.song.SongAdapter
import com.ssilencce.ui.component.base.AbsRecyclerViewCustomGridSizeFragment
import com.ssilencce.ui.component.base.QuickSearchable
import com.ssilencce.ui.component.base.matchesQuickSearch
import com.ssilencce.ui.component.compose.library.LibraryPlayAllHeaderSpec
import com.ssilencce.ui.component.menu.onSongMenu
import com.ssilencce.ui.component.menu.onSongsMenu
import com.ssilencce.ui.screen.library.ReloadType
import com.ssilencce.ui.screen.library.playAllFromHeader
import com.ssilencce.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class SongListFragment :
    AbsRecyclerViewCustomGridSizeFragment<SongAdapter, GridLayoutManager>(),
    ISongCallback,
    QuickSearchable {
    override val titleRes: Int = R.string.songs_label
    override val supportsPlayAllHeader: Boolean = true
    override val emptyMessageRes: Int
        get() = R.string.no_songs_label

    override val playAllHeaderSpec: LibraryPlayAllHeaderSpec?
        get() =
            adapter?.dataSet?.takeIf { it.isNotEmpty() }?.let { songs ->
                LibraryPlayAllHeaderSpec(
                    songCount = songs.size,
                    sourceName = getString(R.string.queue_source_all_songs),
                    mode = Preferences.playAllMode(PlayAllScreenType.SongsList),
                    onModeSelected = { mode ->
                        Preferences.setPlayAllMode(PlayAllScreenType.SongsList, mode)
                        refreshPlayAllHeader()
                    },
                    onPlay = {
                        playerViewModel.playAllFromHeader(
                            songs = songs,
                            source = currentQueueSource(),
                            mode = Preferences.playAllMode(PlayAllScreenType.SongsList),
                        )
                    },
                )
            }

    private var allSongs: List<Song> = emptyList()
    override var quickSearchQuery: String = ""

    override val defaultGridSize: Int
        get() =
            if (isLandscape) {
                resources.getInteger(R.integer.default_list_columns_land)
            } else {
                resources.getInteger(R.integer.default_list_columns)
            }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        libraryViewModel.getSongs().observe(viewLifecycleOwner) { songs ->
            allSongs = songs
            applyQuickSearch()
        }
    }

    override fun onQuickSearch(query: String) {
        quickSearchQuery = query
        applyQuickSearch()
    }

    private fun applyQuickSearch() {
        adapter?.dataSet =
            if (quickSearchQuery.isBlank()) {
                allSongs
            } else {
                allSongs.filter { song ->
                    listOf(song.title, song.albumName, song.displayArtistName()).matchesQuickSearch(quickSearchQuery)
                }
            }
    }

    private fun currentQueueSource(): QueueSource = QueueSource.allSongs(getString(R.string.queue_source_all_songs))

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Songs)
    }

    override fun onPause() {
        super.onPause()
        adapter?.actionMode?.finish()
    }

    override fun createLayoutManager(): GridLayoutManager = GridLayoutManager(activity, gridSize)

    override fun createAdapter(): SongAdapter {
        notifyLayoutResChanged(itemLayoutRes)
        val dataSet = adapter?.dataSet ?: ArrayList()
        return SongAdapter(
            activity = mainActivity,
            dataSet = dataSet,
            itemLayoutRes = itemLayoutRes,
            sortMode = SongSortMode.AllSongs,
            callback = this,
        ).also { it.queueSource = currentQueueSource() }
    }

    override fun songMenuItemClick(
        song: Song,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>?,
    ): Boolean = song.onSongMenu(this, menuItem)

    override fun songsMenuItemClick(
        songs: List<Song>,
        menuItem: MenuItem,
    ) {
        songs.onSongsMenu(this, menuItem, currentQueueSource())
    }

    override fun getSavedViewType(): GridViewType =
        GridViewType.entries.firstOrNull {
            it.name == sharedPreferences.getString(VIEW_TYPE, null)
        } ?: GridViewType.Normal

    override fun saveViewType(viewType: GridViewType) {
        sharedPreferences.edit { putString(VIEW_TYPE, viewType.name) }
    }

    override fun getSavedGridSize(): Int = sharedPreferences.getInt(GRID_SIZE, defaultGridSize)

    override fun saveGridSize(newGridSize: Int) {
        sharedPreferences.edit { putInt(GRID_SIZE, newGridSize) }
    }

    override fun onGridSizeChanged(
        isLand: Boolean,
        gridColumns: Int,
    ) {
        layoutManager?.spanCount = gridColumns
        adapter?.notifyDataSetChanged()
    }

    override fun onCreateMenu(
        menu: Menu,
        inflater: MenuInflater,
    ) {
        super.onCreateMenu(menu, inflater)
        SongSortMode.AllSongs.createMenu(menu)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        if (SongSortMode.AllSongs.sortItemSelected(item)) {
            libraryViewModel.forceReload(ReloadType.Songs)
            return true
        }
        return super.onMenuItemSelected(item)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Songs)
    }

    companion object {
        private const val VIEW_TYPE = "songs_view_type"
        private const val GRID_SIZE = "songs_grid_size"
    }
}
