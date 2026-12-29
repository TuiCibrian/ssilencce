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

package com.ssilencce.ui.screen.library.playlists

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.core.content.edit
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.ssilencce.R
import com.ssilencce.core.model.GridViewType
import com.ssilencce.core.sort.PlaylistSortMode
import com.ssilencce.data.local.room.PlaylistWithSongs
import com.ssilencce.data.model.ContentType
import com.ssilencce.extensions.navigation.detailArgs
import com.ssilencce.extensions.navigation.playlistDetailArgs
import com.ssilencce.ui.IPlaylistCallback
import com.ssilencce.ui.adapters.PlaylistAdapter
import com.ssilencce.ui.adapters.PlaylistHeaderItem
import com.ssilencce.ui.component.base.AbsRecyclerViewCustomGridSizeFragment
import com.ssilencce.ui.component.base.QuickSearchable
import com.ssilencce.ui.component.base.matchesQuickSearch
import com.ssilencce.ui.component.menu.onPlaylistMenu
import com.ssilencce.ui.component.menu.onPlaylistsMenu
import com.ssilencce.ui.dialogs.playlists.CreatePlaylistDialog
import com.ssilencce.ui.dialogs.playlists.ImportPlaylistDialog
import com.ssilencce.ui.screen.library.ReloadType
import com.ssilencce.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class PlaylistListFragment :
    AbsRecyclerViewCustomGridSizeFragment<PlaylistAdapter, GridLayoutManager>(),
    IPlaylistCallback,
    QuickSearchable {
    override val titleRes: Int = R.string.playlists_label
    override val emptyMessageRes: Int
        get() = R.string.no_device_playlists

    private var allPlaylists: List<PlaylistWithSongs> = emptyList()
    override var quickSearchQuery: String = ""

    override val maxGridSize: Int
        get() =
            if (isLandscape) {
                resources.getInteger(R.integer.max_playlist_columns_land)
            } else {
                resources.getInteger(R.integer.max_playlist_columns)
            }

    override val itemLayoutRes: Int
        get() =
            if (isGridMode) {
                R.layout.item_playlist
            } else {
                R.layout.item_list
            }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        libraryViewModel.getPlaylists().observe(viewLifecycleOwner) { playlists ->
            allPlaylists = playlists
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
                allPlaylists
            } else {
                allPlaylists.filter { playlist ->
                    listOf(playlist.playlistEntity.playlistName).matchesQuickSearch(quickSearchQuery)
                }
            }
        adapter?.showEmptyState = allPlaylists.isEmpty()
    }

    private fun onHeaderClick(item: PlaylistHeaderItem) {
        when (item) {
            PlaylistHeaderItem.AllSongs -> {
                if (Preferences.isAuroraAppearance) {
                    mainActivity.navigateAuroraDestination(R.id.nav_songs)
                } else {
                    findNavController().navigate(R.id.nav_songs)
                }
            }

            else -> {
                item.contentType?.let { contentType ->
                    findNavController().navigate(R.id.nav_detail_list, detailArgs(contentType))
                }
            }
        }
    }

    private fun showNewPlaylistDialog() {
        CreatePlaylistDialog()
            .show(childFragmentManager, "NEW_PLAYLIST")
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Playlists)
    }

    override fun createLayoutManager(): GridLayoutManager =
        GridLayoutManager(requireContext(), gridSize).apply {
            spanSizeLookup =
                object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(position: Int): Int = if (adapter?.isHeaderPosition(position) == true) spanCount else 1
                }
        }

    override fun createAdapter(): PlaylistAdapter {
        notifyLayoutResChanged(itemLayoutRes)
        val dataSet = adapter?.dataSet ?: ArrayList()
        return PlaylistAdapter(
            mainActivity,
            dataSet,
            itemLayoutRes,
            this,
            onHeaderClick = ::onHeaderClick,
            onNewPlaylist = ::showNewPlaylistDialog,
        ).apply {
            showEmptyState = allPlaylists.isEmpty()
        }
    }

    override fun playlistClick(playlist: PlaylistWithSongs) {
        findNavController().navigate(R.id.nav_playlist_detail, playlistDetailArgs(playlist.playlistEntity.playListId))
    }

    override fun playlistMenuItemClick(
        playlist: PlaylistWithSongs,
        menuItem: MenuItem,
    ): Boolean = playlist.onPlaylistMenu(this, menuItem)

    override fun playlistsMenuItemClick(
        playlists: List<PlaylistWithSongs>,
        menuItem: MenuItem,
    ) {
        playlists.onPlaylistsMenu(this, menuItem)
    }

    override fun onMediaContentChanged() {
        libraryViewModel.forceReload(ReloadType.Playlists)
    }

    override fun onFavoriteContentChanged() {
        libraryViewModel.forceReload(ReloadType.Playlists)
    }

    override fun onPause() {
        super.onPause()
        adapter?.actionMode?.finish()
    }

    override fun onCreateMenu(
        menu: Menu,
        inflater: MenuInflater,
    ) {
        super.onCreateMenu(menu, inflater)
        menu.removeItem(R.id.action_view_type)
        menu.add(0, R.id.action_new_playlist, 0, R.string.new_playlist_title)
        menu.add(0, R.id.action_import_playlist, 0, R.string.action_import_playlist)
        PlaylistSortMode.AllPlaylists.createMenu(menu)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        if (PlaylistSortMode.AllPlaylists.sortItemSelected(item)) {
            libraryViewModel.forceReload(ReloadType.Playlists)
            return true
        }
        return when (item.itemId) {
            R.id.action_new_playlist -> {
                CreatePlaylistDialog()
                    .show(childFragmentManager, "NEW_PLAYLIST")
                true
            }

            R.id.action_import_playlist -> {
                ImportPlaylistDialog().show(childFragmentManager, "IMPORT_PLAYLIST")
                true
            }

            else -> {
                super.onMenuItemSelected(item)
            }
        }
    }

    override fun getSavedViewType(): GridViewType = GridViewType.Normal

    override fun saveViewType(viewType: GridViewType) {}

    override fun getSavedGridSize(): Int = sharedPreferences.getInt(GRID_SIZE, defaultGridSize)

    override fun saveGridSize(newGridSize: Int) {
        sharedPreferences.edit { putInt(GRID_SIZE, newGridSize) }
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun onGridSizeChanged(
        isLand: Boolean,
        gridColumns: Int,
    ) {
        layoutManager?.spanCount = gridColumns
        adapter?.notifyDataSetChanged()
    }

    companion object {
        private const val GRID_SIZE = "playlists_grid_size"
    }
}
