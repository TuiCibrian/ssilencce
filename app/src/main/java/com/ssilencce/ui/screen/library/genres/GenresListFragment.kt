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

package com.ssilencce.ui.screen.library.genres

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
import com.ssilencce.core.model.shuffle.GroupShuffleMode
import com.ssilencce.core.model.shuffle.ShuffleGroupEntity
import com.ssilencce.core.sort.GenreSortMode
import com.ssilencce.data.model.Genre
import com.ssilencce.extensions.navigation.genreDetailArgs
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.IGenreCallback
import com.ssilencce.ui.adapters.GenreAdapter
import com.ssilencce.ui.component.base.AbsRecyclerViewCustomGridSizeFragment
import com.ssilencce.ui.component.base.QuickSearchable
import com.ssilencce.ui.component.base.matchesQuickSearch
import com.ssilencce.ui.screen.library.ReloadType

class GenresListFragment :
    AbsRecyclerViewCustomGridSizeFragment<GenreAdapter, GridLayoutManager>(),
    IGenreCallback,
    QuickSearchable {
    override val titleRes: Int = R.string.genres_label
    override val isShuffleVisible: Boolean = true
    override val emptyMessageRes: Int = R.string.no_genres_label

    private var allGenres: List<Genre> = emptyList()
    override var quickSearchQuery: String = ""

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        libraryViewModel.getGenres().observe(viewLifecycleOwner) { genres ->
            allGenres = genres
            applyQuickSearch()
        }
    }

    override fun onQuickSearch(query: String) {
        quickSearchQuery = query
        applyQuickSearch()
    }

    override fun onShuffleClicked() {
        super.onShuffleClicked()
        val genres = adapter?.dataSet?.takeIf { it.isNotEmpty() } ?: return
        libraryViewModel.getGenreShuffleGroups(genres).observe(viewLifecycleOwner) { groups ->
            if (groups.isEmpty()) return@observe
            playerViewModel
                .openShuffle(
                    providers = groups,
                    mode = GroupShuffleMode.ByGroup,
                    entity = ShuffleGroupEntity.Genre,
                ).observe(viewLifecycleOwner) { success ->
                    if (success) {
                        showToast(R.string.genres_shuffle)
                    }
                }
        }
    }

    private fun applyQuickSearch() {
        adapter?.dataSet =
            if (quickSearchQuery.isBlank()) {
                allGenres
            } else {
                allGenres.filter { genre ->
                    listOf(genre.name).matchesQuickSearch(quickSearchQuery)
                }
            }
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Genres)
    }

    override fun createLayoutManager(): GridLayoutManager = GridLayoutManager(requireActivity(), gridSize)

    override fun createAdapter(): GenreAdapter {
        val itemLayoutRes = itemLayoutRes
        notifyLayoutResChanged(itemLayoutRes)
        val dataSet = adapter?.dataSet ?: ArrayList()
        return GenreAdapter(dataSet, itemLayoutRes, this)
    }

    override fun genreClick(genre: Genre) {
        findNavController().navigate(R.id.nav_genre_detail, genreDetailArgs(genre))
    }

    override fun onCreateMenu(
        menu: Menu,
        inflater: MenuInflater,
    ) {
        super.onCreateMenu(menu, inflater)
        GenreSortMode.AllGenres.createMenu(menu)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        if (GenreSortMode.AllGenres.sortItemSelected(item)) {
            libraryViewModel.forceReload(ReloadType.Genres)
            return true
        }
        return super.onMenuItemSelected(item)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Genres)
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
        sharedPreferences.edit {
            putInt(GRID_SIZE, newGridSize)
        }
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
        private const val VIEW_TYPE = "genres_view_type"
        private const val GRID_SIZE = "genres_grid_size"
    }
}
