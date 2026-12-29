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

import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.transition.MaterialArcMotion
import com.google.android.material.transition.MaterialContainerTransform
import com.h6ah4i.android.widget.advrecyclerview.animator.RefactoredDefaultItemAnimator
import com.h6ah4i.android.widget.advrecyclerview.draggable.RecyclerViewDragDropManager
import com.h6ah4i.android.widget.advrecyclerview.utils.WrapperAdapterUtils
import com.ssilencce.R
import com.ssilencce.coil.playlistImage
import com.ssilencce.core.model.library.PlayAllScreenType
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.data.local.room.PlaylistEntity
import com.ssilencce.data.local.room.PlaylistWithSongs
import com.ssilencce.data.mapper.searchFilter
import com.ssilencce.data.mapper.toSongEntity
import com.ssilencce.data.mapper.toSongs
import com.ssilencce.data.mapper.toSongsEntity
import com.ssilencce.data.model.Song
import com.ssilencce.databinding.FragmentPlaylistDetailBinding
import com.ssilencce.extensions.applyHorizontalWindowInsets
import com.ssilencce.extensions.isNullOrEmpty
import com.ssilencce.extensions.materialSharedAxis
import com.ssilencce.extensions.media.isFavorites
import com.ssilencce.extensions.media.playlistInfo
import com.ssilencce.extensions.navigation.searchArgs
import com.ssilencce.extensions.resources.createFastScroller
import com.ssilencce.extensions.resources.removeHorizontalMarginIfRequired
import com.ssilencce.extensions.resources.surfaceColor
import com.ssilencce.extensions.setSupportActionBar
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.ISongCallback
import com.ssilencce.ui.adapters.song.PlaylistSongAdapter
import com.ssilencce.ui.component.base.AbsMainActivityFragment
import com.ssilencce.ui.component.base.QuickSearchHost
import com.ssilencce.ui.component.base.QuickSearchPolicy
import com.ssilencce.ui.component.base.QuickSearchState
import com.ssilencce.ui.component.base.matchesDetailQuery
import com.ssilencce.ui.component.compose.library.LibraryPlayAllHeaderSpec
import com.ssilencce.ui.component.compose.library.bindLibraryPlayAllHeader
import com.ssilencce.ui.component.menu.onPlaylistMenu
import com.ssilencce.ui.component.menu.onSongMenu
import com.ssilencce.ui.component.menu.onSongsMenu
import com.ssilencce.ui.dialogs.playlists.RemoveFromPlaylistDialog
import com.ssilencce.ui.screen.library.playAllFromHeader
import com.ssilencce.util.GhostMode
import com.ssilencce.util.Preferences
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

/**
 * @author Christians M. A. (mardous)
 */
class PlaylistDetailFragment :
    AbsMainActivityFragment(R.layout.fragment_playlist_detail),
    ISongCallback {
    private val arguments by navArgs<PlaylistDetailFragmentArgs>()
    private val detailViewModel by viewModel<PlaylistDetailViewModel> {
        parametersOf(arguments.playlistId)
    }

    private var _binding: FragmentPlaylistDetailBinding? = null
    private val binding get() = _binding!!

    private var playlist: PlaylistWithSongs = PlaylistWithSongs.Empty

    private var playlistSongAdapter: PlaylistSongAdapter? = null
    private var wrappedAdapter: RecyclerView.Adapter<*>? = null
    private var recyclerViewDragDropManager: RecyclerViewDragDropManager? = null
    private var allSongs: List<Song> = emptyList()
    private var songsLoaded = false
    private var quickSearchQuery: String = ""
    private var quickSearchHost: QuickSearchHost? = null
    private val playAllHeaderState = mutableStateOf<LibraryPlayAllHeaderSpec?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedElementEnterTransition =
            MaterialContainerTransform(requireContext(), true).apply {
                drawingViewId = R.id.fragment_container
                scrimColor = Color.TRANSPARENT
                setAllContainerColors(surfaceColor())
                setPathMotion(MaterialArcMotion())
            }
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentPlaylistDetailBinding.bind(view)

        binding.header.playAllHeader?.bindLibraryPlayAllHeader(playAllHeaderState)
        setupRecyclerView()

        materialSharedAxis(view)
        view.applyHorizontalWindowInsets()

        binding.header.image.removeHorizontalMarginIfRequired()

        setSupportActionBar(binding.toolbar)
        // binding.collapsingAppBarLayout.setupStatusBarScrim(requireContext())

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

        detailViewModel.getPlaylist().observe(viewLifecycleOwner) { playlistWithSongs ->
            playlist = playlistWithSongs
            playlistSongAdapter?.queueSource = currentQueueSource()
            binding.header.title.text = playlist.playlistEntity.playlistName
            val description = playlist.playlistEntity.description
            if (!description.isNullOrEmpty()) {
                binding.header.description.text = description
                binding.header.description.isVisible = true
            } else {
                binding.header.description.text = null
                binding.header.description.isGone = true
            }
            binding.collapsingAppBarLayout.title = playlist.playlistEntity.playlistName
            val visiblePlaylistSongs = GhostMode.filterSongEntities(playlist.songs)
            binding.header.subtitle.text = GhostMode.filterSongs(playlist.songs.toSongs()).playlistInfo(requireContext())
            binding.header.image.playlistImage(playlist.copy(songs = visiblePlaylistSongs))
            updatePlayAllHeader()
        }
        detailViewModel.getSongs().observe(viewLifecycleOwner) {
            binding.progressIndicator.hide()
            allSongs = it.toSongs()
            songsLoaded = true
            applyQuickSearch()
        }
        detailViewModel.playlistExists().observe(viewLifecycleOwner) {
            if (!it) {
                findNavController().navigateUp()
            }
        }
    }

    private fun applyQuickSearch() {
        val adapter = playlistSongAdapter ?: return
        val visibleSongs = GhostMode.filterSongs(allSongs)
        val hasHiddenSongs = visibleSongs.size != allSongs.size
        if (quickSearchQuery.isBlank()) {
            // Ghost filtering returns a new list whenever it is active, even when it hides
            // nothing. Keep the adapter on the exact allSongs instance that onPause persists in
            // that case; a filtered subset must never be draggable or saved.
            adapter.dataSet = if (hasHiddenSongs) visibleSongs else allSongs
            adapter.setLockDrag(Preferences.lockedPlaylists || hasHiddenSongs)
        } else {
            recyclerViewDragDropManager?.cancelDrag()
            adapter.setLockDrag(true)
            adapter.dataSet = visibleSongs.filter { it.matchesDetailQuery(quickSearchQuery) }
        }
        updateEmptyState()
        updatePlayAllHeader()
    }

    private fun updateEmptyState() {
        val visibleCount = playlistSongAdapter?.dataSet?.size ?: 0
        val noMatches = QuickSearchPolicy.isNoMatch(quickSearchQuery, GhostMode.filterSongs(allSongs).size, visibleCount)
        binding.empty.setText(if (noMatches) R.string.quick_search_empty else R.string.empty_label)
        binding.empty.isVisible = visibleCount == 0
    }

    private fun currentQueueSource(): QueueSource? =
        playlist.playlistEntity
            .takeUnless { it == PlaylistEntity.Empty }
            ?.let { QueueSource.playlist(it.playListId, it.playlistName) }

    private fun updatePlayAllHeader() {
        val entity = playlist.playlistEntity
        val visibleSongs = GhostMode.filterSongs(allSongs)
        playAllHeaderState.value =
            if (entity == PlaylistEntity.Empty || visibleSongs.isEmpty()) {
                null
            } else {
                LibraryPlayAllHeaderSpec(
                    songCount = visibleSongs.size,
                    sourceName = entity.playlistName,
                    mode = Preferences.playAllMode(PlayAllScreenType.PlaylistDetail),
                    onModeSelected = { mode ->
                        Preferences.setPlayAllMode(PlayAllScreenType.PlaylistDetail, mode)
                        updatePlayAllHeader()
                    },
                    onPlay = {
                        playerViewModel.playAllFromHeader(
                            songs = playlistSongAdapter?.dataSet.orEmpty(),
                            source = currentQueueSource(),
                            mode = Preferences.playAllMode(PlayAllScreenType.PlaylistDetail),
                        )
                    },
                )
            }
    }

    private fun setupRecyclerView() {
        playlistSongAdapter =
            PlaylistSongAdapter(
                activity = mainActivity,
                dataSet = emptyList(),
                itemLayoutRes = R.layout.item_list,
                isLockDrag = Preferences.lockedPlaylists,
                callback = this,
            )
        recyclerViewDragDropManager =
            RecyclerViewDragDropManager().also { dragDropManager ->
                wrappedAdapter = dragDropManager.createWrappedAdapter(playlistSongAdapter!!)
            }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = wrappedAdapter
        binding.recyclerView.itemAnimator = RefactoredDefaultItemAnimator()
        binding.recyclerView.createFastScroller()
        recyclerViewDragDropManager?.attachRecyclerView(binding.recyclerView)
        playlistSongAdapter!!.registerAdapterDataObserver(adapterDataObserver)
    }

    private val adapterDataObserver =
        object : RecyclerView.AdapterDataObserver() {
            override fun onChanged() {
                updateEmptyState()
            }
        }

    override fun onCreateMenu(
        menu: Menu,
        menuInflater: MenuInflater,
    ) {
        menuInflater.inflate(R.menu.menu_playlist_detail, menu)
    }

    override fun onPrepareMenu(menu: Menu) {
        playlist.let {
            if (it.playlistEntity.isFavorites(requireContext())) {
                menu.removeItem(R.id.action_delete_playlist)
            }
        }
        if (playlistSongAdapter?.isLockDrag == true) {
            menu
                .findItem(R.id.action_lock)
                ?.setIcon(R.drawable.ic_lock_24dp)
        } else {
            menu
                .findItem(R.id.action_lock)
                ?.setIcon(R.drawable.ic_lock_open_24dp)
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean =
        when (menuItem.itemId) {
            android.R.id.home -> {
                findNavController().navigateUp()
                true
            }

            R.id.action_search -> {
                findNavController().navigate(
                    R.id.nav_search,
                    searchArgs(playlist.playlistEntity.searchFilter(requireContext())),
                )
                true
            }

            R.id.action_lock -> {
                val lockedPlaylists = !Preferences.lockedPlaylists
                Preferences.lockedPlaylists = lockedPlaylists
                if (lockedPlaylists) {
                    menuItem.setIcon(R.drawable.ic_lock_24dp)
                    showToast(R.string.playlist_locked)
                } else {
                    menuItem.setIcon(R.drawable.ic_lock_open_24dp)
                    showToast(R.string.playlist_unlocked)
                }
                playlistSongAdapter?.setLockDrag(
                    lockedPlaylists ||
                        quickSearchQuery.isNotBlank() ||
                        GhostMode.filterSongs(allSongs).size != allSongs.size,
                )
                true
            }

            else -> {
                playlist.onPlaylistMenu(this, menuItem)
            }
        }

    override fun songMenuItemClick(
        song: Song,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>?,
    ): Boolean =
        when (menuItem.itemId) {
            R.id.action_remove_from_playlist -> {
                RemoveFromPlaylistDialog
                    .create(song.toSongEntity(playlist.playlistEntity.playListId))
                    .show(childFragmentManager, "REMOVE_FROM_PLAYLIST")
                true
            }

            else -> {
                song.onSongMenu(this, menuItem)
            }
        }

    override fun songsMenuItemClick(
        songs: List<Song>,
        menuItem: MenuItem,
    ) {
        when (menuItem.itemId) {
            R.id.action_remove_from_playlist -> {
                RemoveFromPlaylistDialog
                    .create(songs.toSongsEntity(playlist.playlistEntity))
                    .show(childFragmentManager, "REMOVE_FROM_PLAYLIST")
            }

            else -> {
                songs.onSongsMenu(this, menuItem, currentQueueSource())
            }
        }
    }

    override fun onPause() {
        recyclerViewDragDropManager?.cancelDrag()
        // Always persist the full playlist order, never the filtered adapter subset.
        if (songsLoaded) {
            playlistSongAdapter?.saveSongs(playlist.playlistEntity, allSongs)
        }
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        QuickSearchState.save(outState, quickSearchQuery)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        quickSearchHost = null
        playlistSongAdapter?.unregisterAdapterDataObserver(adapterDataObserver)

        recyclerViewDragDropManager?.release()
        recyclerViewDragDropManager = null

        binding.recyclerView.itemAnimator = null
        binding.recyclerView.adapter = null

        WrapperAdapterUtils.releaseAll(wrappedAdapter)
        wrappedAdapter = null
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "PlaylistDetail"
    }
}
