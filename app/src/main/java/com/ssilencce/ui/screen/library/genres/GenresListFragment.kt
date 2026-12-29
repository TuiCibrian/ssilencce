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
import com.ssilencce.core.sort.GenreSortMode
import com.ssilencce.data.model.Genre
import com.ssilencce.extensions.navigation.genreDetailArgs
import com.ssilencce.ui.IGenreCallback
import com.ssilencce.ui.adapters.GenreAdapter
import com.ssilencce.ui.component.base.AbsRecyclerViewCustomGridSizeFragment
import com.ssilencce.ui.component.base.QuickSearchable
import com.ssilencce.ui.component.base.matchesQuickSearch
import com.ssilencce.ui.screen.library.LibraryPickContract
import com.ssilencce.ui.screen.library.ReloadType
import com.ssilencce.ui.screen.library.isPickMode
import com.ssilencce.ui.screen.library.pickContext

class GenresListFragment :
    AbsRecyclerViewCustomGridSizeFragment<GenreAdapter, GridLayoutManager>(),
    IGenreCallback,
    QuickSearchable {
    override val titleRes: Int = R.string.genres_label
    override val emptyMessageRes: Int = R.string.no_genres_label

    private var allGenres: List<Genre> = emptyList()
    override var quickSearchQuery: String = ""

    /** Pick mode (run-12 fw2): taps toggle the multi-selection instead of navigating. */
    private val isPickMode: Boolean
        get() = arguments.isPickMode()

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
        return GenreAdapter(dataSet, itemLayoutRes, this).apply {
            pickMode = isPickMode
            onPickSelectionChanged = { activity?.invalidateOptionsMenu() }
        }
    }

    /** Returns the picked genre names to the caller and pops back. */
    private fun confirmGenrePick() {
        val values =
            adapter
                ?.pickSelection()
                ?.map { it.name }
                ?.filter { it.isNotBlank() }
                .orEmpty()
        if (values.isEmpty()) return
        parentFragmentManager.setFragmentResult(
            LibraryPickContract.RESULT_REQUEST_KEY,
            LibraryPickContract.pickResult(
                context = arguments.pickContext(),
                values = values,
            ),
        )
        findNavController().popBackStack()
    }

    override fun genreClick(genre: Genre) {
        if (isPickMode) return
        findNavController().navigate(R.id.nav_genre_detail, genreDetailArgs(genre))
    }

    override fun onPrepareMenu(menu: Menu) {
        super.onPrepareMenu(menu)
        menu.findItem(LibraryPickContract.PICK_CONFIRM_ITEM_ID)?.isEnabled =
            (adapter?.pickSelection()?.size ?: 0) > 0
    }

    override fun onCreateMenu(
        menu: Menu,
        inflater: MenuInflater,
    ) {
        super.onCreateMenu(menu, inflater)
        GenreSortMode.AllGenres.createMenu(menu)
        if (isPickMode) {
            with(LibraryPickContract) { menu.addPickConfirmItem(getString(R.string.downloads_pick_confirm)) }
        }
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        if (item.itemId == LibraryPickContract.PICK_CONFIRM_ITEM_ID) {
            confirmGenrePick()
            return true
        }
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
