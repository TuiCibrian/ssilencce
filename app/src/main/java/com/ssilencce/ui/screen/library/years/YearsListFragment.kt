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

package com.ssilencce.ui.screen.library.years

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
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.core.sort.YearSortMode
import com.ssilencce.data.model.ReleaseYear
import com.ssilencce.ui.IYearCallback
import com.ssilencce.ui.adapters.YearAdapter
import com.ssilencce.ui.component.base.AbsRecyclerViewCustomGridSizeFragment
import com.ssilencce.ui.component.base.QuickSearchable
import com.ssilencce.ui.component.base.matchesQuickSearch
import com.ssilencce.ui.component.menu.onSongsMenu
import com.ssilencce.ui.screen.library.ReloadType

class YearsListFragment :
    AbsRecyclerViewCustomGridSizeFragment<YearAdapter, GridLayoutManager>(),
    IYearCallback,
    QuickSearchable {
    override val titleRes: Int = R.string.release_years_label

    private var allYears: List<ReleaseYear> = emptyList()
    override var quickSearchQuery: String = ""

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        libraryViewModel.getYears().observe(viewLifecycleOwner) { releaseYears ->
            allYears = releaseYears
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
                allYears
            } else {
                allYears.filter { year ->
                    listOf(year.name).matchesQuickSearch(quickSearchQuery)
                }
            }
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Years)
    }

    override fun createLayoutManager(): GridLayoutManager = GridLayoutManager(requireActivity(), gridSize)

    override fun createAdapter(): YearAdapter {
        notifyLayoutResChanged(itemLayoutRes)
        val dataSet = adapter?.dataSet ?: ArrayList()
        return YearAdapter(mainActivity, dataSet, itemLayoutRes, this)
    }

    override fun yearClick(year: ReleaseYear) {
        findNavController().navigate(
            R.id.nav_year_detail,
            YearDetailFragmentArgs
                .Builder(year.year)
                .build()
                .toBundle(),
        )
    }

    override fun yearMenuItemClick(
        year: ReleaseYear,
        menuItem: MenuItem,
    ): Boolean = year.songs.onSongsMenu(this, menuItem, QueueSource.year(year.year, year.name))

    override fun yearsMenuItemClick(
        selection: List<ReleaseYear>,
        menuItem: MenuItem,
    ): Boolean {
        libraryViewModel.songs(selection).observe(viewLifecycleOwner) { songs ->
            songs.onSongsMenu(this@YearsListFragment, menuItem)
        }
        return true
    }

    override fun onCreateMenu(
        menu: Menu,
        inflater: MenuInflater,
    ) {
        super.onCreateMenu(menu, inflater)
        YearSortMode.AllYears.createMenu(menu)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        if (YearSortMode.AllYears.sortItemSelected(item)) {
            libraryViewModel.forceReload(ReloadType.Years)
            return true
        }
        return super.onMenuItemSelected(item)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Years)
    }

    override fun onPause() {
        super.onPause()
        adapter?.actionMode?.finish()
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

    @SuppressLint("NotifyDataSetChanged")
    override fun onGridSizeChanged(
        isLand: Boolean,
        gridColumns: Int,
    ) {
        layoutManager?.spanCount = gridColumns
        adapter?.notifyDataSetChanged()
    }

    companion object {
        private const val VIEW_TYPE = "years_view_type"
        private const val GRID_SIZE = "years_grid_size"
    }
}
