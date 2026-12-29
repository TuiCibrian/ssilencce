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

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL
import com.ssilencce.R
import com.ssilencce.core.model.GridViewType
import com.ssilencce.core.model.action.isPresent
import com.ssilencce.core.model.filesystem.FileSystemItem
import com.ssilencce.core.model.filesystem.FileSystemQuery
import com.ssilencce.core.model.library.PlayAllScreenType
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.core.sort.FileSortMode
import com.ssilencce.data.model.Folder
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.files.getCanonicalPathSafe
import com.ssilencce.extensions.media.displayArtistName
import com.ssilencce.extensions.navigation.folderDetailArgs
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.IBackConsumer
import com.ssilencce.ui.IFileCallback
import com.ssilencce.ui.adapters.FileAdapter
import com.ssilencce.ui.component.base.AbsRecyclerViewCustomGridSizeFragment
import com.ssilencce.ui.component.base.QuickSearchable
import com.ssilencce.ui.component.base.matchesQuickSearch
import com.ssilencce.ui.component.compose.library.LibraryPlayAllHeader
import com.ssilencce.ui.component.compose.library.LibraryPlayAllHeaderSpec
import com.ssilencce.ui.component.menu.onSongMenu
import com.ssilencce.ui.component.menu.onSongsMenu
import com.ssilencce.ui.screen.library.ReloadType
import com.ssilencce.ui.screen.library.playAllFromHeader
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.util.GhostMode
import com.ssilencce.util.Preferences
import kotlinx.coroutines.launch
import java.io.File

class FoldersListFragment :
    AbsRecyclerViewCustomGridSizeFragment<FileAdapter, GridLayoutManager>(),
    IFileCallback,
    IBackConsumer,
    QuickSearchable {
    override val titleRes: Int = R.string.folders_label

    private var allFiles: List<FileSystemItem> = emptyList()
    override var quickSearchQuery: String = ""

    private val breadcrumbs = mutableStateOf<List<FileSystemQuery.Breadcrumb>>(emptyList())
    private val scrollPositions = mutableMapOf<String, Int>()
    private var pendingScrollPosition: Int? = null

    private val playAllState = mutableStateOf<FolderPlayAllTarget?>(null)
    private val playAllModeState = mutableStateOf(Preferences.playAllMode(PlayAllScreenType.FoldersRoot))
    private var playAllView: ComposeView? = null

    override val fadesPlayAllHeader: Boolean = true

    override val defaultGridSize: Int
        get() =
            if (isLandscape) {
                resources.getInteger(R.integer.default_list_columns_land)
            } else {
                resources.getInteger(R.integer.default_list_columns)
            }

    override val maxGridSize: Int
        get() =
            if (isLandscape) {
                resources.getInteger(R.integer.default_grid_columns_land)
            } else {
                resources.getInteger(R.integer.default_grid_columns)
            }

    override val maxGridSizeForList: Int
        get() = gridSize

    override val itemLayoutRes: Int
        get() = R.layout.item_list

    private val sortMode: FileSortMode
        get() = if (isFlatView) FileSortMode.AllFolders else FileSortMode.AllFiles

    private val fileSystem: FileSystemQuery?
        get() = libraryViewModel.getFileSystem().value

    private val isFlatView: Boolean
        get() = fileSystem?.isFlatView == true

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        // The folder level names the screen while scrolling; the Aurora header keeps this title
        // readable instead of fading it with the list (AuroraHeaderScroll).
        view.findViewById<View>(R.id.appBarLayout)?.setTag(R.id.aurora_keep_title_visible, true)
        setupBreadcrumbs()
        libraryViewModel.getFileSystem().observe(viewLifecycleOwner) { fileSystem ->
            showFolders(fileSystem)
        }
    }

    override fun handleBackPress(): Boolean {
        val handledBackPress =
            fileSystem?.let {
                if (it.canGoUp) {
                    navigateToHierarchyPath(it.parentPath.orEmpty())
                    true
                } else {
                    false
                }
            }
        return handledBackPress == true
    }

    override fun onResume() {
        super.onResume()
        toolbar.menu.findItem(R.id.action_hierarchy_view)?.isChecked = Preferences.hierarchyFolderView
        playAllModeState.value = Preferences.playAllMode(PlayAllScreenType.FoldersRoot)
        libraryViewModel.forceReload(ReloadType.Folders)
    }

    private fun currentFolderSource(): QueueSource? {
        val fileSystem = fileSystem ?: return null
        val path = fileSystem.path
        return if (fileSystem.isFlatView || path.isNullOrBlank()) {
            QueueSource.allSongs(getString(R.string.queue_source_all_songs))
        } else {
            QueueSource.folder(path, fileSystem.name ?: File(path).name.ifBlank { path })
        }
    }

    override fun createLayoutManager(): GridLayoutManager =
        GridLayoutManager(requireActivity(), gridSize).apply {
            spanSizeLookup =
                object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(position: Int): Int = if (adapter?.isHeaderPosition(position) == true) spanCount else 1
                }
        }

    override fun createAdapter(): FileAdapter {
        notifyLayoutResChanged(itemLayoutRes)
        val dataSet = adapter?.files ?: ArrayList()
        val headerView = createPlayAllHeaderView().also { playAllView = it }
        return FileAdapter(
            activity = mainActivity,
            files = dataSet,
            itemLayoutRes = itemLayoutRes,
            sortMode = sortMode,
            songClickBehavior = Preferences.songClickAction,
            playOptionAlwaysVisible = Preferences.playOptionAlwaysVisible,
            callback = this,
            headerView = headerView.takeIf { playAllState.value != null && quickSearchQuery.isBlank() && allFiles.isNotEmpty() },
        )
    }

    private fun createPlayAllHeaderView(): ComposeView =
        ComposeView(requireContext()).apply {
            setTag(R.id.play_all_header_view, true)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SsilencceTheme {
                    val target = playAllState.value
                    if (target != null) {
                        LibraryPlayAllHeader(
                            spec =
                                LibraryPlayAllHeaderSpec(
                                    songCount = target.songCount,
                                    sourceName = target.name,
                                    includeSubfolders = true,
                                    // Aurora shows the level as the fixed title; legacy has no
                                    // level title, so the card keeps the source name.
                                    showSourceName = !Preferences.isAuroraAppearance,
                                    mode = playAllModeState.value,
                                    onModeSelected = { mode ->
                                        Preferences.setPlayAllMode(PlayAllScreenType.FoldersRoot, mode)
                                        playAllModeState.value = mode
                                    },
                                    onPlay = { playFolder(target) },
                                ),
                            modifier =
                                Modifier
                                    .padding(start = 16.dp, end = 8.dp),
                        )
                    }
                }
            }
        }

    /**
     * The header is only meaningful for one concrete folder level: a real folder path, or the
     * virtual root when it maps to a single folder. Flat view and multi-root roots keep none.
     */
    private fun playAllTarget(fileSystem: FileSystemQuery): FolderPlayAllTarget? {
        if (fileSystem.isFlatView) return null
        val path = fileSystem.path
        if (!path.isNullOrBlank()) {
            return FolderPlayAllTarget(
                path = path,
                name = fileSystem.name ?: File(path).name.ifBlank { path },
                songCount = fileSystem.totalSongCount,
            ).takeIf { it.songCount > 0 }
        }
        val singleRoot = fileSystem.children.singleOrNull() as? Folder ?: return null
        return FolderPlayAllTarget(singleRoot.filePath, singleRoot.fileName, singleRoot.totalSongCount)
            .takeIf { it.songCount > 0 }
    }

    private fun updatePlayAllHeader() {
        val show = playAllState.value != null && quickSearchQuery.isBlank() && allFiles.isNotEmpty()
        adapter?.headerView = playAllView?.takeIf { show }
        refreshPlayAllHeaderFade()
    }

    private fun playFolder(target: FolderPlayAllTarget) {
        viewLifecycleOwner.lifecycleScope.launch {
            val songs = libraryViewModel.songsByFolder(target.path, includeSubfolders = true)
            if (songs.isEmpty()) return@launch
            val source = QueueSource.folder(target.path, target.name)
            playerViewModel.playAllFromHeader(
                songs = songs,
                source = source,
                mode = Preferences.playAllMode(PlayAllScreenType.FoldersRoot),
            )
        }
    }

    override fun fileClick(file: FileSystemItem) {
        when (file) {
            is Song -> {
                libraryViewModel
                    .listSongsFromFiles(
                        song = file,
                        files = fileSystem?.getSortedChildren(FileSortMode.AllFiles),
                    ).observe(viewLifecycleOwner) { (songs, position) ->
                        playerViewModel.openSongs(position, songs, Preferences.songClickAction, currentFolderSource())
                        if (adapter?.songClickBehavior?.isAbleToPlay == false) {
                            showToast(R.string.added_title_to_playing_queue)
                        }
                    }
            }

            else -> {
                if (Preferences.hierarchyFolderView) {
                    navigateToHierarchyPath(file.filePath)
                } else if (file is Folder) {
                    findNavController().navigate(R.id.nav_folder_detail, folderDetailArgs(file))
                }
            }
        }
    }

    override fun fileMenuItemClick(
        file: FileSystemItem,
        menuItem: MenuItem,
    ): Boolean {
        val recursiveActions = Preferences.recursiveFolderActions
        return when (file) {
            is Folder -> {
                when (menuItem.itemId) {
                    R.id.action_blacklist -> {
                        ExcludeFolderDialog.show(this, file.filePath, file.fileName)
                    }

                    R.id.action_ghost_folder -> {
                        addGhostFolder(file.filePath)
                    }

                    R.id.action_folder_info -> {
                        FolderInfoDialog.show(this, file.filePath)
                    }

                    R.id.action_rename_folder -> {
                        FolderNameDialog.showRename(this, file.filePath, file.fileName)
                    }

                    R.id.action_set_as_start_directory -> {
                        val startDirectory = File(file.filePath)
                        Preferences.startDirectory = startDirectory
                        showToast(getString(R.string.start_directory_set, startDirectory.name))
                    }

                    R.id.action_scan -> {
                        libraryViewModel
                            .scanPaths(requireContext(), arrayOf(file.filePath))
                            .observe(viewLifecycleOwner) {
                                showToast(R.string.scan_finished)
                            }
                    }

                    R.id.action_equalizer -> {
                        findNavController().navigate(R.id.nav_equalizer)
                    }

                    else -> {
                        if (isFlatView) {
                            file.songs.onSongsMenu(this, menuItem, currentFolderSource())
                        } else {
                            val isRecursive = recursiveActions.isPresent(menuItem.itemId)
                            libraryViewModel
                                .songs(
                                    listOf(file),
                                    includeFolders = true,
                                    deepListing = isRecursive,
                                ).observe(viewLifecycleOwner) {
                                    it.onSongsMenu(this, menuItem, currentFolderSource())
                                }
                        }
                    }
                }
                true
            }

            is Song -> {
                when (menuItem.itemId) {
                    R.id.action_play -> {
                        libraryViewModel
                            .listSongsFromFiles(
                                song = file,
                                files = fileSystem?.getSortedChildren(FileSortMode.AllFiles),
                            ).observe(viewLifecycleOwner) { (songs, position) ->
                                playerViewModel.openSongs(
                                    position = position,
                                    songs = songs,
                                    behavior = Preferences.playOptionClickBehavior,
                                    source = currentFolderSource(),
                                )
                            }
                        true
                    }

                    else -> {
                        file.onSongMenu(this, menuItem)
                    }
                }
            }

            else -> {
                false
            }
        }
    }

    override fun filesMenuItemClick(
        selection: List<FileSystemItem>,
        menuItem: MenuItem,
    ): Boolean {
        if (isFlatView) {
            libraryViewModel.songs(selection).observe(viewLifecycleOwner) {
                it.onSongsMenu(this, menuItem, currentFolderSource())
            }
        } else {
            libraryViewModel
                .songs(
                    selection,
                    includeFolders = true,
                    deepListing = Preferences.recursiveFolderActions.isPresent(menuItem.itemId),
                ).observe(viewLifecycleOwner) { songs ->
                    songs.onSongsMenu(this, menuItem, currentFolderSource())
                }
        }
        return true
    }

    private fun addGhostFolder(path: String) {
        if (GhostMode.addFolder(path)) {
            showToast(R.string.ghost_folder_added)
            libraryViewModel.reloadAll()
        } else {
            showToast(R.string.ghost_folder_already_added)
        }
    }

    override fun onCreateMenu(
        menu: Menu,
        inflater: MenuInflater,
    ) {
        super.onCreateMenu(menu, inflater)
        inflater.inflate(R.menu.menu_folders, menu)
        menu.removeItem(R.id.action_view_type)
        menu.findItem(R.id.action_hierarchy_view)?.isChecked = Preferences.hierarchyFolderView
        updateFolderActionVisibility(menu, fileSystem)
    }

    private fun updateFolderActionVisibility(
        menu: Menu,
        fileSystem: FileSystemQuery?,
    ) {
        val hasFolder =
            fileSystem != null && !fileSystem.isFlatView && !fileSystem.isStorageRoot && fileSystem.path != null
        menu.findItem(R.id.action_set_as_start_directory)?.isVisible = hasFolder
        menu.findItem(R.id.action_go_to_start_directory)?.isVisible = fileSystem?.isFlatView == false
        menu.findItem(R.id.action_create_folder)?.isVisible =
            fileSystem != null && !fileSystem.isFlatView && fileSystem.path != null
        menu.findItem(R.id.action_folder_info)?.isVisible = hasFolder
        menu.findItem(R.id.action_exclude_folder)?.isVisible = hasFolder
        menu.findItem(R.id.action_ghost_folder)?.isVisible = hasFolder
    }

    override fun onPrepareMenu(menu: Menu) {
        super.onPrepareMenu(menu)
        sortMode.createMenu(menu)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        if (sortMode.sortItemSelected(item)) {
            libraryViewModel.forceReload(ReloadType.Folders)
            return true
        }
        when (item.itemId) {
            R.id.action_hierarchy_view -> {
                val isChecked = !item.isChecked
                Preferences.hierarchyFolderView = isChecked
                item.isChecked = isChecked
                pendingScrollPosition = 0
                libraryViewModel.forceReload(ReloadType.Folders)
                return true
            }

            R.id.action_set_as_start_directory -> {
                fileSystem?.let { currentFileSystem ->
                    val currentPath = currentFileSystem.path
                    if (currentPath != null) {
                        val startDirectory = File(currentPath)
                        Preferences.startDirectory = startDirectory
                        showToast(getString(R.string.start_directory_set, currentFileSystem.name))
                    }
                }
                return true
            }

            R.id.action_create_folder -> {
                fileSystem?.path?.let { currentPath ->
                    FolderNameDialog.showCreate(this, currentPath)
                }
                return true
            }

            R.id.action_folder_info -> {
                fileSystem?.path?.let { currentPath ->
                    FolderInfoDialog.show(this, currentPath)
                }
                return true
            }

            R.id.action_exclude_folder -> {
                fileSystem?.let { currentFileSystem ->
                    val currentPath = currentFileSystem.path
                    if (currentPath != null) {
                        ExcludeFolderDialog.show(
                            this,
                            currentPath,
                            currentFileSystem.name ?: currentPath,
                        )
                    }
                }
                return true
            }

            R.id.action_ghost_folder -> {
                fileSystem?.path?.let { addGhostFolder(it) }
                return true
            }

            R.id.action_go_to_start_directory -> {
                navigateToHierarchyPath(Preferences.startDirectory.getCanonicalPathSafe())
                return true
            }

            else -> {
                return super.onMenuItemSelected(item)
            }
        }
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Folders)
    }

    override fun onQuickSearch(query: String) {
        quickSearchQuery = query
        applyQuickSearch()
    }

    private fun applyQuickSearch() {
        val files =
            if (quickSearchQuery.isBlank()) {
                allFiles
            } else {
                allFiles.filter { file -> file.matchesQuickSearch(quickSearchQuery) }
            }
        adapter?.submitList(files, sortMode)
        updatePlayAllHeader()
    }

    private fun FileSystemItem.matchesQuickSearch(query: String): Boolean =
        when (this) {
            is Song -> listOf(title, albumName, displayArtistName(), fileName).matchesQuickSearch(query)
            else -> listOf(fileName).matchesQuickSearch(query)
        }

    private fun showFolders(fileSystem: FileSystemQuery) {
        updateFolderActionVisibility(toolbar.menu, fileSystem)
        toolbar.title =
            if (Preferences.isAuroraAppearance) {
                fileSystem.name?.takeIf { it.isNotBlank() } ?: getString(titleRes)
            } else {
                getString(titleRes)
            }
        breadcrumbs.value = if (fileSystem.isFlatView) emptyList() else fileSystem.breadcrumbs
        allFiles = fileSystem.getNavigableChildren(sortMode)
        playAllState.value = playAllTarget(fileSystem)
        applyQuickSearch()
        val scrollPosition = pendingScrollPosition
        if (scrollPosition != null) {
            pendingScrollPosition = null
            recyclerView.post { layoutManager?.scrollToPosition(scrollPosition) }
        }
    }

    private fun setupBreadcrumbs() {
        val appBar = requireView().findViewById<AppBarLayout>(R.id.appBarLayout) ?: return
        val composeView =
            ComposeView(requireContext()).apply {
                layoutParams =
                    AppBarLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    )
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    SsilencceTheme {
                        // Aurora names the current level in the toolbar title, so the bar keeps
                        // its ancestors; the legacy header keeps the full path unchanged.
                        val aurora = Preferences.isAuroraAppearance
                        val crumbs = if (aurora) breadcrumbs.value.dropLast(1) else breadcrumbs.value
                        if (crumbs.isNotEmpty()) {
                            FolderBreadcrumbBar(
                                breadcrumbs = crumbs,
                                onCrumbClick = { crumb -> navigateToHierarchyPath(crumb.path) },
                                currentIsLast = !aurora,
                            )
                        }
                    }
                }
            }
        appBar.addView(composeView)
        pinAuroraHeader(appBar)
    }

    /**
     * The current folder name and its ancestors are the screen title, so the whole app bar must
     * stay put while the list scrolls. The Aurora scroll styling already stops the toolbar from
     * scrolling; pinning every child and clearing a saved offset also covers a hierarchy change
     * that happens while the header was partly collapsed.
     */
    private fun pinAuroraHeader(appBar: AppBarLayout) {
        if (!Preferences.isAuroraAppearance) return
        for (index in 0 until appBar.childCount) {
            val child = appBar.getChildAt(index)
            val params = child.layoutParams as? AppBarLayout.LayoutParams ?: continue
            if (params.scrollFlags != SCROLL_FLAG_NO_SCROLL) {
                params.scrollFlags = SCROLL_FLAG_NO_SCROLL
                child.layoutParams = params
            }
        }
        appBar.setExpanded(true, false)
    }

    private fun navigateToHierarchyPath(path: String) {
        rememberScrollPosition()
        pendingScrollPosition = scrollPositions[scrollKey(path)] ?: 0
        libraryViewModel.navigateToPath(path, hierarchyView = true)
    }

    private fun rememberScrollPosition() {
        val currentFileSystem = fileSystem ?: return
        val currentLayoutManager = layoutManager ?: return
        val position = currentLayoutManager.findFirstVisibleItemPosition()
        if (position != RecyclerView.NO_POSITION) {
            scrollPositions[scrollKey(currentFileSystem.path)] = position
        }
    }

    private fun scrollKey(path: String?): String = path.orEmpty()

    override fun onDestroyView() {
        playAllView = null
        super.onDestroyView()
    }

    override fun getSavedViewType(): GridViewType = GridViewType.Normal

    override fun saveViewType(viewType: GridViewType) {}

    override fun getSavedGridSize(): Int = sharedPreferences.getInt(FOLDERS_GRID_SIZE_KEY, defaultGridSize)

    override fun saveGridSize(newGridSize: Int) {
        sharedPreferences.edit {
            putInt(FOLDERS_GRID_SIZE_KEY, newGridSize)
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
        private const val FOLDERS_GRID_SIZE_KEY = "folders_grid_size"
    }
}

/** Folder played by the "Play all" header, including every subfolder below it. */
private data class FolderPlayAllTarget(
    val path: String,
    val name: String,
    val songCount: Int,
)
