/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ssilencce.ui.screen.library.folders

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.ssilencce.R
import com.ssilencce.core.model.library.PlayAllScreenType
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.core.sort.SongSortMode
import com.ssilencce.data.mapper.searchFilter
import com.ssilencce.data.model.Folder
import com.ssilencce.data.model.Song
import com.ssilencce.databinding.FragmentDetailListBinding
import com.ssilencce.extensions.applyHorizontalWindowInsets
import com.ssilencce.extensions.materialSharedAxis
import com.ssilencce.extensions.navigation.searchArgs
import com.ssilencce.extensions.setSupportActionBar
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.ISongCallback
import com.ssilencce.ui.adapters.song.SongAdapter
import com.ssilencce.ui.component.base.AbsMainActivityFragment
import com.ssilencce.ui.component.base.QuickSearchHost
import com.ssilencce.ui.component.base.QuickSearchPolicy
import com.ssilencce.ui.component.base.QuickSearchState
import com.ssilencce.ui.component.base.matchesDetailQuery
import com.ssilencce.ui.component.compose.library.LibraryPlayAllHeaderSpec
import com.ssilencce.ui.component.compose.library.bindLibraryPlayAllHeader
import com.ssilencce.ui.component.menu.onSongMenu
import com.ssilencce.ui.component.menu.onSongsMenu
import com.ssilencce.ui.component.menu.showAddShortcutDialog
import com.ssilencce.ui.screen.library.playAllFromHeader
import com.ssilencce.util.GhostMode
import com.ssilencce.util.Preferences
import com.ssilencce.util.ShortcutEntityType
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

class FolderDetailFragment :
    AbsMainActivityFragment(R.layout.fragment_detail_list),
    ISongCallback {
    private val arguments by navArgs<FolderDetailFragmentArgs>()
    private val detailViewModel: FolderDetailViewModel by viewModel {
        parametersOf(arguments.extraFolderPath)
    }

    private var _binding: FragmentDetailListBinding? = null
    private val binding get() = _binding!!

    private lateinit var songAdapter: SongAdapter
    private var allSongs: List<Song> = emptyList()
    private var quickSearchQuery: String = ""
    private var quickSearchHost: QuickSearchHost? = null
    private val playAllHeaderState = mutableStateOf<LibraryPlayAllHeaderSpec?>(null)

    private val folder: Folder
        get() = detailViewModel.getFolder().value ?: Folder.empty

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDetailListBinding.bind(view)
        materialSharedAxis(view)
        setSupportActionBar(binding.toolbar)
        // The folder name remains the fixed level label while the detail list scrolls.
        view.findViewById<View>(R.id.app_bar)?.setTag(R.id.aurora_keep_title_visible, true)
        if (Preferences.isAuroraAppearance) {
            // Aurora keeps the level name in the pinned toolbar. Disable the collapsing title
            // and hide the large header copy so the name is shown only once and cannot roll
            // away with the play-all row.
            binding.toolbar.title = null
            binding.collapsingAppBarLayout.title = null
            binding.collapsingAppBarLayout.isTitleEnabled = false
            binding.title.isGone = true
        }

        view.applyHorizontalWindowInsets()

        setupPlayAllHeader()
        setupRecyclerView()

        quickSearchQuery = QuickSearchState.restore(savedInstanceState)
        quickSearchHost =
            QuickSearchHost(
                fragment = this,
                bar = binding.quickSearchBar!!,
                recyclerView = binding.recyclerView,
                miniPlayerMargin = libraryViewModel.getMiniPlayerMargin(),
                barMargin = libraryViewModel.getFabMargin(),
                navigationHeightProvider = { mainActivity.navigationHeightWithInsets },
                queryProvider = { quickSearchQuery },
                onQueryChanged = { query ->
                    quickSearchQuery = query
                    applyQuickSearch()
                },
            ).also { it.setup() }

        detailViewModel.getFolder().observe(viewLifecycleOwner) {
            songAdapter.queueSource = currentQueueSource()
            if (Preferences.isAuroraAppearance) {
                binding.toolbar.title = it.fileName
            } else {
                binding.collapsingAppBarLayout.title = it.fileName
                binding.title.text = it.fileName
            }
            songs(it.songs)
        }
    }

    private fun setupPlayAllHeader() {
        binding.actions.isVisible = false
        binding.playAllHeader?.apply {
            isVisible = true
            bindLibraryPlayAllHeader(playAllHeaderState)
        }
    }

    private fun updatePlayAllHeader() {
        val currentFolder = folder
        playAllHeaderState.value =
            if (currentFolder == Folder.empty || currentFolder.filePath.isBlank() || currentFolder.totalSongCount == 0) {
                null
            } else {
                LibraryPlayAllHeaderSpec(
                    songCount = currentFolder.totalSongCount,
                    sourceName = currentFolder.fileName,
                    includeSubfolders = true,
                    // Aurora keeps the folder name in the collapsing title.
                    showSourceName = !Preferences.isAuroraAppearance,
                    mode = Preferences.playAllMode(PlayAllScreenType.FolderDetail),
                    onModeSelected = { mode ->
                        Preferences.setPlayAllMode(PlayAllScreenType.FolderDetail, mode)
                        updatePlayAllHeader()
                    },
                    onPlay = { playFolder(currentFolder) },
                )
            }
    }

    private fun playFolder(target: Folder) {
        viewLifecycleOwner.lifecycleScope.launch {
            val songs = libraryViewModel.songsByFolder(target.filePath, includeSubfolders = true)
            if (songs.isEmpty()) return@launch
            playerViewModel.playAllFromHeader(
                songs = songs,
                source = QueueSource.folder(target.filePath, target.fileName),
                mode = Preferences.playAllMode(PlayAllScreenType.FolderDetail),
            )
        }
    }

    private fun currentQueueSource(): QueueSource? =
        folder
            .takeUnless { it == Folder.empty || it.filePath.isBlank() }
            ?.let { QueueSource.folder(it.filePath, it.fileName) }

    private fun setupRecyclerView() {
        songAdapter =
            SongAdapter(
                activity = requireActivity(),
                dataSet = ArrayList(),
                itemLayoutRes = R.layout.item_list,
                sortMode = SongSortMode.FolderSongs,
                callback = this,
            )
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
        }
    }

    fun songs(songs: List<Song>) {
        allSongs = songs
        if (songs.isEmpty()) {
            findNavController().popBackStack()
            return
        }
        binding.progressIndicator.hide()
        binding.subtitle.isVisible = false
        updatePlayAllHeader()
        applyQuickSearch()
    }

    private fun applyQuickSearch() {
        songAdapter.dataSet =
            allSongs.filter { it.matchesDetailQuery(quickSearchQuery, includeFileName = true) }
        updateEmptyState()
    }

    private fun updateEmptyState() {
        val visibleCount = songAdapter.dataSet.size
        val noMatches = QuickSearchPolicy.isNoMatch(quickSearchQuery, allSongs.size, visibleCount)
        binding.empty.setText(if (noMatches) R.string.quick_search_empty else R.string.empty_label)
        binding.empty.isVisible = visibleCount == 0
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

    override fun onCreateMenu(
        menu: Menu,
        inflater: MenuInflater,
    ) {
        inflater.inflate(R.menu.menu_folder_detail, menu)
        SongSortMode.FolderSongs.createMenu(menu)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean =
        when {
            SongSortMode.FolderSongs.sortItemSelected(item) -> {
                detailViewModel.loadDetail()
                true
            }

            item.itemId == R.id.action_search -> {
                findNavController().navigate(
                    R.id.nav_search,
                    searchArgs(folder.searchFilter(requireContext())),
                )
                true
            }

            item.itemId == R.id.action_add_to_home -> {
                if (folder == Folder.empty) {
                    false
                } else {
                    showAddShortcutDialog(
                        fragment = this,
                        type = ShortcutEntityType.Folder,
                        id = folder.filePath.hashCode().toString(),
                        name = folder.fileName,
                        path = folder.filePath,
                    )
                    true
                }
            }

            item.itemId == R.id.action_folder_info -> {
                if (folder == Folder.empty) {
                    false
                } else {
                    FolderInfoDialog.show(this, folder.filePath)
                    true
                }
            }

            item.itemId == R.id.action_rename_folder -> {
                if (folder == Folder.empty) {
                    false
                } else {
                    FolderNameDialog.showRename(this, folder.filePath, folder.fileName)
                    true
                }
            }

            item.itemId == R.id.action_ghost_folder -> {
                if (folder == Folder.empty) {
                    false
                } else {
                    if (GhostMode.addFolder(folder.filePath)) {
                        showToast(R.string.ghost_folder_added)
                        libraryViewModel.reloadAll()
                        findNavController().navigateUp()
                    } else {
                        showToast(R.string.ghost_folder_already_added)
                    }
                    true
                }
            }

            item.itemId == R.id.action_exclude_folder -> {
                if (folder == Folder.empty) {
                    false
                } else {
                    ExcludeFolderDialog.show(this, folder.filePath, folder.fileName)
                    true
                }
            }

            item.itemId == android.R.id.home -> {
                findNavController().navigateUp()
                true
            }

            else -> {
                songAdapter.dataSet.onSongsMenu(this, item, currentQueueSource())
            }
        }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        detailViewModel.loadDetail()
    }

    /** Called by [FolderNameDialog] when this screen's folder was renamed; its path is now stale. */
    fun onFolderRenamed() {
        findNavController().navigateUp()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        QuickSearchState.save(outState, quickSearchQuery)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        quickSearchHost = null
        super.onDestroyView()
        _binding = null
    }
}
