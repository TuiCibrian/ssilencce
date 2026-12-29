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

package com.ssilencce.ui.screen.library.search

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.snapshotFlow
import androidx.core.os.BundleCompat
import androidx.core.view.children
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView.AdapterDataObserver
import androidx.transition.TransitionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.chip.Chip
import com.ssilencce.R
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.data.SearchFilter
import com.ssilencce.data.local.room.PlaylistWithSongs
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.Genre
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.search.SearchQuery
import com.ssilencce.databinding.FragmentSearchBinding
import com.ssilencce.extensions.applyHorizontalWindowInsets
import com.ssilencce.extensions.dp
import com.ssilencce.extensions.hideSoftKeyboard
import com.ssilencce.extensions.isEmpty
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.materialSharedAxis
import com.ssilencce.extensions.navigation.albumDetailArgs
import com.ssilencce.extensions.navigation.artistDetailArgs
import com.ssilencce.extensions.navigation.asFragmentExtras
import com.ssilencce.extensions.navigation.genreDetailArgs
import com.ssilencce.extensions.navigation.playlistDetailArgs
import com.ssilencce.extensions.resources.focusAndShowKeyboard
import com.ssilencce.extensions.resources.reactionToKey
import com.ssilencce.extensions.resources.setupStatusBarForeground
import com.ssilencce.extensions.setSupportActionBar
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.ISearchCallback
import com.ssilencce.ui.adapters.SearchAdapter
import com.ssilencce.ui.component.base.AbsMainActivityFragment
import com.ssilencce.ui.component.base.FloatingChromePadding
import com.ssilencce.ui.component.base.SearchBackCallback
import com.ssilencce.ui.component.base.isImeVisible
import com.ssilencce.ui.component.menu.onAlbumMenu
import com.ssilencce.ui.component.menu.onArtistMenu
import com.ssilencce.ui.component.menu.onPlaylistMenu
import com.ssilencce.ui.component.menu.onSongMenu
import com.ssilencce.ui.component.menu.onSongsMenu
import com.ssilencce.ui.screen.MainActivity
import com.ssilencce.util.Preferences
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.viewmodel.ext.android.viewModel
import java.util.Locale

/**
 * @author Christians M. A. (mardous)
 */
class SearchFragment :
    AbsMainActivityFragment(R.layout.fragment_search),
    View.OnClickListener,
    MaterialButtonToggleGroup.OnButtonCheckedListener,
    ISearchCallback {
    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    private val viewModel by viewModel<SearchViewModel>()

    private lateinit var searchAdapter: SearchAdapter
    private lateinit var voiceSearchLauncher: ActivityResultLauncher<Intent>

    private fun applyContentBottomPadding() {
        val binding = _binding ?: return
        val host = (if (isAdded && view != null) activity as? MainActivity else null) ?: return
        val resources = binding.root.resources
        val imeBottomInset = host.imeBottomInset
        FloatingChromePadding.applyToContent(
            recyclerView = binding.recyclerView,
            resources = resources,
            navigationHeightWithInsets = host.navigationHeightWithInsets,
            margin = libraryViewModel.getMiniPlayerMargin().value,
            searchAccessoryHeight = host.bottomSearchAccessoryHeight,
            imeBottomInset = imeBottomInset,
            imeClearance = if (imeBottomInset > 0) 8.dp(resources) else 0,
        )
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSearchBinding.bind(view)
        setSupportActionBar(binding.toolbar)
        materialSharedAxis(view)
        view.applyHorizontalWindowInsets()

        setupRecyclerView()

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            viewModel.searchFilter.collect { searchFilter ->
                if (searchFilter != null) {
                    val compatibleModes = searchFilter.getCompatibleModes().map { it.buttonId }

                    binding.modeButtonGroup.children
                        .map { it as MaterialButton }
                        .filter { !compatibleModes.contains(it.id) }
                        .forEach { it.isVisible = false }
                    binding.modeButtonGroup.isSelectionRequired = true
                    binding.modeButtonGroup.check(compatibleModes.first())

                    binding.searchView.hint = searchFilter.getName()
                    binding.filterScrollView.isVisible = searchFilter.getCompatibleModes().size > 1
                }
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            viewModel.searchResult.collect { result ->
                searchAdapter.dataSet = result
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            viewModel.queueFlow.collectLatest { request ->
                val source =
                    request.query?.takeIf { it.isNotBlank() }?.let { query ->
                        QueueSource.search(query, getString(R.string.queue_source_search, query))
                    } ?: QueueSource.allSongs(getString(R.string.queue_source_all_songs))
                playerViewModel.openSongs(request.position, request.songs, request.behavior, source)
                if (!request.behavior.isAbleToPlay) {
                    showToast(R.string.added_title_to_playing_queue)
                }
            }
        }

        // Observe playlists-related changes
        libraryViewModel.getPlaylists().observe(viewLifecycleOwner) {
            viewModel.refresh()
        }

        binding.appBar.setupStatusBarForeground()
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
        binding.voiceSearch.setOnClickListener(this)
        binding.clearText.setOnClickListener(this)
        binding.clearSearchHistory.setOnClickListener {
            Preferences.clearSearchHistory()
            renderSearchHistory()
        }
        binding.modeButtonGroup.addOnButtonCheckedListener(this)
        binding.searchView.apply {
            reactionToKey(KeyEvent.KEYCODE_ENTER) {
                commitSearchQuery()
                hideSoftKeyboard()
            }
            doAfterTextChanged {
                search(it?.toString())
            }
            setOnLongClickListener {
                findNavController().navigate(R.id.nav_ghost_search)
                true
            }
            focusAndShowKeyboard()
        }

        libraryViewModel.getMiniPlayerMargin().observe(viewLifecycleOwner) {
            applyContentBottomPadding()
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            snapshotFlow {
                val host = if (isAdded && view != null) activity as? MainActivity else null
                if (host != null && _binding != null) host.searchFieldBottomInset else null
            }.collect { inset ->
                if (inset != null) applyContentBottomPadding()
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            SearchBackCallback(
                fragment = this,
                fieldVisible = {
                    (if (isAdded) activity as? MainActivity else null)?.isSearchSurfaceVisible ?: true
                },
                imeVisible = { _binding?.searchView?.isImeVisible() ?: false },
                hasQuery = { !_binding?.searchView?.text.isNullOrEmpty() },
                clearQuery = { _binding?.searchView?.text?.clear() },
                hideIme = { hideSoftKeyboard() },
            ),
        )

        voiceSearchLauncher =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                if (it.resultCode == Activity.RESULT_OK && it.data != null) {
                    val result = it.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    val newQuery = result?.get(0)
                    binding.searchView.setText(newQuery, TextView.BufferType.EDITABLE)
                }
            }

        if (savedInstanceState == null) {
            val filterMode =
                arguments?.let {
                    BundleCompat.getSerializable(it, MODE, SearchQuery.FilterMode::class.java)
                }
            binding.modeButtonGroup.check(filterMode?.buttonId ?: View.NO_ID)
            binding.searchView.setText(arguments?.getString(QUERY))
            viewModel.updateFilter(
                arguments?.let {
                    BundleCompat.getParcelable(it, FILTER, SearchFilter::class.java)
                },
            )
        }
        renderSearchHistory()
    }

    private val adapterDataObserver =
        object : AdapterDataObserver() {
            override fun onChanged() {
                super.onChanged()
                val isEmpty = searchAdapter.isEmpty
                if (!isEmpty) {
                    binding.recyclerView.scheduleLayoutAnimation()
                }
                binding.empty.isVisible = isEmpty && !binding.searchHistoryScroll.isVisible
            }
        }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupRecyclerView() {
        searchAdapter =
            SearchAdapter(requireActivity(), emptyList(), this).apply {
                registerAdapterDataObserver(adapterDataObserver)
            }
        binding.recyclerView.apply {
            layoutAnimation =
                AnimationUtils
                    .loadLayoutAnimation(context, R.anim.layout_animation_fall_down)
                    .apply { animation.duration = resources.getInteger(R.integer.short_anim_time).toLong() }
            layoutManager = LinearLayoutManager(activity)
            adapter = searchAdapter
        }
    }

    override fun onClick(view: View) {
        when (view) {
            binding.voiceSearch -> startVoiceSearch()
            binding.clearText -> binding.searchView.text?.clear()
        }
    }

    override fun onButtonChecked(
        group: MaterialButtonToggleGroup,
        checkedId: Int,
        isChecked: Boolean,
    ) {
        val searchMode =
            SearchQuery.FilterMode.entries
                .firstOrNull { it.buttonId == group.checkedButtonId }
        viewModel.updateQuery(mode = searchMode)
    }

    override fun onCreateMenu(
        menu: Menu,
        menuInflater: MenuInflater,
    ) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean =
        when (menuItem.itemId) {
            android.R.id.home -> {
                findNavController().navigateUp()
                true
            }

            else -> {
                false
            }
        }

    override fun songClick(
        song: Song,
        results: List<Any>,
    ) {
        commitSearchQuery()
        viewModel.songClick(song, results)
    }

    override fun songMenuItemClick(
        song: Song,
        menuItem: MenuItem,
    ): Boolean = song.onSongMenu(this, menuItem)

    override fun albumClick(
        album: Album,
        sharedElements: Array<Pair<View, String>>,
    ) {
        commitSearchQuery()
        findNavController().navigate(
            R.id.nav_album_detail,
            albumDetailArgs(album.id),
            null,
            sharedElements.asFragmentExtras(),
        )
    }

    override fun albumMenuItemClick(
        album: Album,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>,
    ): Boolean = album.onAlbumMenu(this, menuItem)

    override fun artistClick(
        artist: Artist,
        sharedElements: Array<Pair<View, String>>,
    ) {
        commitSearchQuery()
        findNavController().navigate(
            R.id.nav_artist_detail,
            artistDetailArgs(artist),
            null,
            sharedElements.asFragmentExtras(),
        )
    }

    override fun artistMenuItemClick(
        artist: Artist,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>,
    ): Boolean = artist.onArtistMenu(this, menuItem)

    override fun playlistClick(playlist: PlaylistWithSongs) {
        commitSearchQuery()
        findNavController().navigate(R.id.nav_playlist_detail, playlistDetailArgs(playlist.playlistEntity.playListId))
    }

    override fun playlistMenuItemClick(
        playlist: PlaylistWithSongs,
        menuItem: MenuItem,
    ): Boolean = playlist.onPlaylistMenu(this, menuItem)

    override fun onMultipleItemAction(
        menuItem: MenuItem,
        selection: List<Song>,
    ) {
        selection.onSongsMenu(this, menuItem, currentSearchSource())
    }

    private fun currentSearchSource(): QueueSource? {
        val query =
            binding.searchView.text
                ?.toString()
                ?.trim()
                .orEmpty()
        return query
            .takeIf { it.isNotBlank() }
            ?.let { QueueSource.search(it, getString(R.string.queue_source_search, it)) }
    }

    override fun genreClick(genre: Genre) {
        commitSearchQuery()
        findNavController().navigate(R.id.nav_genre_detail, genreDetailArgs(genre))
    }

    private fun search(query: String?) {
        if (query == null) return
        TransitionManager.beginDelayedTransition(binding.appBar)
        binding.voiceSearch.isGone = query.isNotEmpty()
        binding.clearText.isVisible = query.isNotEmpty()
        viewModel.updateQuery(query = query)
        updateSearchHistoryVisibility()
    }

    private fun commitSearchQuery() {
        val query =
            binding.searchView.text
                ?.toString()
                ?.trim()
                .orEmpty()
        if (query.isEmpty()) return
        Preferences.addSearchHistory(query)
        renderSearchHistory()
    }

    private fun renderSearchHistory() {
        val queries = Preferences.searchHistory()
        binding.searchHistoryGroup.removeAllViews()
        queries.forEach { query ->
            val chip =
                Chip(requireContext()).apply {
                    text = query
                    isCheckable = false
                    setCloseIconResource(R.drawable.ic_close_24dp)
                    closeIconContentDescription = getString(R.string.clear_action)
                    isCloseIconVisible = true
                    setOnClickListener {
                        binding.searchView.setText(query)
                        binding.searchView.setSelection(query.length)
                    }
                    setOnCloseIconClickListener {
                        Preferences.removeSearchHistory(query)
                        renderSearchHistory()
                    }
                }
            binding.searchHistoryGroup.addView(chip)
        }
        updateSearchHistoryVisibility()
    }

    private fun updateSearchHistoryVisibility() {
        val showHistory =
            binding.searchView.text.isNullOrEmpty() && binding.searchHistoryGroup.childCount > 0
        binding.searchHistoryScroll.isVisible = showHistory
        binding.empty.isVisible = !showHistory && searchAdapter.isEmpty
    }

    private fun startVoiceSearch() {
        val intent =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_hint))
            }
        try {
            voiceSearchLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            e.printStackTrace()
            showToast(R.string.speech_not_supported)
        }
    }

    private fun hideSoftKeyboard() {
        activity?.hideSoftKeyboard()
        binding.searchView.clearFocus()
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        viewModel.refresh()
    }

    override fun onArtistImageChanged() {
        if (::searchAdapter.isInitialized) {
            searchAdapter.notifyDataSetChanged()
        }
    }

    override fun onDestroyView() {
        hideSoftKeyboard()
        super.onDestroyView()
        searchAdapter.unregisterAdapterDataObserver(adapterDataObserver)
        binding.modeButtonGroup.removeOnButtonCheckedListener(this)
        binding.searchView.setOnKeyListener(null)
        _binding = null
    }

    override fun onPause() {
        super.onPause()
        searchAdapter.actionMode?.finish()
    }

    companion object {
        const val MODE = "mode"
        private const val FILTER = "filter"
        private const val QUERY = "query"
    }
}
