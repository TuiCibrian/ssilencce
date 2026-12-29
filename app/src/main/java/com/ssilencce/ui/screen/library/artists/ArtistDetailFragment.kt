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

package com.ssilencce.ui.screen.library.artists

import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.appcompat.widget.PopupMenu
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.doOnPreDraw
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil3.request.crossfade
import com.google.android.material.transition.MaterialArcMotion
import com.google.android.material.transition.MaterialContainerTransform
import com.ssilencce.R
import com.ssilencce.coil.artistImage
import com.ssilencce.core.model.ArtistAlbumGrouping
import com.ssilencce.core.model.ArtistAlbumGroupingPolicy
import com.ssilencce.core.model.library.PlayAllScreenType
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.core.sort.AlbumSortMode
import com.ssilencce.core.sort.SongSortMode
import com.ssilencce.core.sort.SortMode
import com.ssilencce.data.mapper.searchFilter
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.Song
import com.ssilencce.data.remote.lastfm.model.LastFmArtist
import com.ssilencce.databinding.FragmentArtistDetailBinding
import com.ssilencce.extensions.applyHorizontalWindowInsets
import com.ssilencce.extensions.defaultGridColumns
import com.ssilencce.extensions.dp
import com.ssilencce.extensions.materialSharedAxis
import com.ssilencce.extensions.media.artistInfo
import com.ssilencce.extensions.media.displayName
import com.ssilencce.extensions.navigation.albumDetailArgs
import com.ssilencce.extensions.navigation.artistDetailArgs
import com.ssilencce.extensions.navigation.asFragmentExtras
import com.ssilencce.extensions.navigation.playInfoArgs
import com.ssilencce.extensions.navigation.searchArgs
import com.ssilencce.extensions.plurals
import com.ssilencce.extensions.resources.removeHorizontalMarginIfRequired
import com.ssilencce.extensions.resources.setupStatusBarForeground
import com.ssilencce.extensions.resources.surfaceColor
import com.ssilencce.extensions.setSupportActionBar
import com.ssilencce.ui.IAlbumCallback
import com.ssilencce.ui.IArtistCallback
import com.ssilencce.ui.ISongCallback
import com.ssilencce.ui.adapters.HeaderAdapter
import com.ssilencce.ui.adapters.HorizontalListAdapter
import com.ssilencce.ui.adapters.SectionHeaderAdapter
import com.ssilencce.ui.adapters.WikiAdapter
import com.ssilencce.ui.adapters.album.SimpleAlbumAdapter
import com.ssilencce.ui.adapters.artist.ArtistAdapter
import com.ssilencce.ui.adapters.song.SimpleSongAdapter
import com.ssilencce.ui.component.base.AbsMainActivityFragment
import com.ssilencce.ui.component.base.QuickSearchHost
import com.ssilencce.ui.component.base.QuickSearchState
import com.ssilencce.ui.component.base.matchesDetailQuery
import com.ssilencce.ui.component.compose.library.LibraryPlayAllHeaderSpec
import com.ssilencce.ui.component.compose.library.bindLibraryPlayAllHeader
import com.ssilencce.ui.component.menu.ArtistImageMenu
import com.ssilencce.ui.component.menu.onAlbumsMenu
import com.ssilencce.ui.component.menu.onArtistMenu
import com.ssilencce.ui.component.menu.onArtistsMenu
import com.ssilencce.ui.component.menu.onSongMenu
import com.ssilencce.ui.component.menu.onSongsMenu
import com.ssilencce.ui.screen.library.playAllFromHeader
import com.ssilencce.util.Preferences
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import java.util.Locale

/**
 * @author Christians M. A. (mardous)
 */
class ArtistDetailFragment :
    AbsMainActivityFragment(R.layout.fragment_artist_detail),
    IAlbumCallback,
    IArtistCallback,
    ISongCallback {
    private val arguments by navArgs<ArtistDetailFragmentArgs>()
    private val detailViewModel by viewModel<ArtistDetailViewModel> {
        parametersOf(arguments.artistId, arguments.artistName, arguments.composerName)
    }

    private var _binding: FragmentArtistDetailBinding? = null
    private val binding get() = _binding!!

    private lateinit var headerAdapter: HeaderAdapter
    private lateinit var albumHeaderAdapter: SectionHeaderAdapter
    private lateinit var albumGridAdapter: SimpleAlbumAdapter
    private lateinit var albumHorizontalAdapter: HorizontalListAdapter
    private lateinit var appearanceHeaderAdapter: SectionHeaderAdapter
    private lateinit var appearanceGridAdapter: SimpleAlbumAdapter
    private lateinit var appearanceHorizontalAdapter: HorizontalListAdapter
    private lateinit var songHeaderAdapter: SectionHeaderAdapter
    private lateinit var songAdapter: SimpleSongAdapter
    private lateinit var similarArtistAdapter: HorizontalListAdapter
    private lateinit var wikiAdapter: WikiAdapter
    private lateinit var concatAdapter: ConcatAdapter

    private var lang: String? = null
    private var biography: String? = null

    private var allSongs: List<Song> = emptyList()
    private var albumGrouping: ArtistAlbumGrouping = ArtistAlbumGrouping(emptyList(), emptyList())
    private var concatShowsAlbums = false
    private var concatShowsAppearances = false
    private var concatHorizontal = false
    private var quickSearchQuery: String = ""
    private var quickSearchHost: QuickSearchHost? = null
    private val playAllHeaderState = mutableStateOf<LibraryPlayAllHeaderSpec?>(null)

    private val isAlbumArtist: Boolean
        get() = !arguments.artistName.isNullOrEmpty()

    private val isComposer: Boolean
        get() = !arguments.composerName.isNullOrEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedElementEnterTransition =
            MaterialContainerTransform().apply {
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
        _binding = FragmentArtistDetailBinding.bind(view)
        setSupportActionBar(binding.toolbar, "")
        materialSharedAxis(view, prepareTransition = false)

        view.applyHorizontalWindowInsets()

        binding.appBarLayout.setupStatusBarForeground()

        postponeEnterTransition()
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

        detailViewModel.getArtistDetail().observe(viewLifecycleOwner) { result ->
            view.doOnPreDraw {
                startPostponedEnterTransition()
            }
            showArtist(result)
        }

        detailViewModel.loadArtistDetail()
    }

    private fun getArtist() = detailViewModel.getArtist()

    private fun currentQueueSource(): QueueSource? {
        val artist = getArtist()
        if (artist == Artist.empty) return null
        val name = artist.displayName()
        return when {
            isComposer -> QueueSource.composer(name, name)
            isAlbumArtist -> QueueSource.albumArtist(name, name)
            artist.id > 0 -> QueueSource.artist(artist.id, name)
            else -> QueueSource(QueueSource.Type.Artist, name, identifier = name)
        }
    }

    private fun createSongAdapter() {
        val itemLayoutRes =
            if (Preferences.compactArtistSongView) {
                R.layout.item_song
            } else {
                R.layout.item_song_detailed
            }
        songAdapter =
            SimpleSongAdapter(
                context = requireActivity(),
                songs = getArtist().sortedSongs,
                layoutRes = itemLayoutRes,
                sortMode = SongSortMode.ArtistSongs,
                callback = this,
            ).also { it.queueSource = currentQueueSource() }
    }

    private fun setupRecyclerView() {
        // Header
        headerAdapter =
            HeaderAdapter { headerBinding ->
                headerBinding.image.transitionName =
                    when {
                        isComposer -> arguments.composerName
                        isAlbumArtist -> arguments.artistName
                        else -> arguments.artistId.toString()
                    }
                headerBinding.image.removeHorizontalMarginIfRequired()
                headerBinding.image.artistImage(getArtist()) { crossfade(false) }

                headerBinding.title.text = getArtist().displayName()
                headerBinding.subtitle.text = getArtist().artistInfo(requireContext())

                headerBinding.playAllHeader?.bindLibraryPlayAllHeader(playAllHeaderState)
            }

        // Grid albums
        albumHeaderAdapter =
            SectionHeaderAdapter(getString(R.string.albums_label)) {
                createSortOrderMenu(it, AlbumSortMode.ArtistAlbums)
            }
        albumGridAdapter =
            SimpleAlbumAdapter(
                requireActivity(),
                albumGrouping.albums,
                R.layout.item_album,
                callback = this,
                showSongCount = true,
            )
        appearanceHeaderAdapter =
            SectionHeaderAdapter(getString(R.string.appears_on)) {
                createSortOrderMenu(it, AlbumSortMode.ArtistAlbums)
            }
        appearanceGridAdapter =
            SimpleAlbumAdapter(
                requireActivity(),
                albumGrouping.appearances,
                R.layout.item_album,
                callback = this,
                showSongCount = true,
            )

        // Horizontal albums
        val horizontalAlbumAdapter =
            SimpleAlbumAdapter(
                requireActivity(),
                albumGrouping.albums,
                R.layout.item_image_text,
                callback = this,
                showSongCount = true,
            )
        albumHorizontalAdapter =
            HorizontalListAdapter("", horizontalAlbumAdapter) {
                createSortOrderMenu(it, AlbumSortMode.ArtistAlbums)
            }
        val horizontalAppearanceAdapter =
            SimpleAlbumAdapter(
                requireActivity(),
                albumGrouping.appearances,
                R.layout.item_image_text,
                callback = this,
                showSongCount = true,
            )
        appearanceHorizontalAdapter =
            HorizontalListAdapter(getString(R.string.appears_on), horizontalAppearanceAdapter) {
                createSortOrderMenu(it, AlbumSortMode.ArtistAlbums)
            }

        // Songs
        songHeaderAdapter =
            SectionHeaderAdapter(getString(R.string.songs_label)) {
                createSortOrderMenu(it, SongSortMode.ArtistSongs)
            }
        createSongAdapter()

        // Similar artists
        val similarAdapter =
            ArtistAdapter(
                activity = requireActivity(),
                dataSet = emptyList(),
                itemLayoutRes = R.layout.item_artist,
                callback = this,
            )
        similarArtistAdapter = HorizontalListAdapter(getString(R.string.similar_artists), similarAdapter)

        // Wiki
        wikiAdapter = WikiAdapter()

        val spanCount = defaultGridColumns()
        val layoutManager = GridLayoutManager(requireContext(), spanCount)
        layoutManager.spanSizeLookup =
            object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int {
                    val adapterAndPosition = concatAdapter.getWrappedAdapterAndPosition(position)
                    val adapter = adapterAndPosition.first
                    return if ((adapter == albumGridAdapter || adapter == appearanceGridAdapter) && !concatHorizontal) {
                        1
                    } else {
                        spanCount
                    }
                }
            }

        updateConcatAdapter()
        binding.recyclerView.layoutManager = layoutManager
    }

    private fun updateConcatAdapter() {
        concatHorizontal = Preferences.horizontalArtistAlbums
        concatShowsAlbums = albumGrouping.albums.isNotEmpty()
        concatShowsAppearances = albumGrouping.appearances.isNotEmpty()
        val config =
            ConcatAdapter.Config
                .Builder()
                .setStableIdMode(ConcatAdapter.Config.StableIdMode.ISOLATED_STABLE_IDS)
                .build()

        val adapters = mutableListOf<RecyclerView.Adapter<*>>()
        adapters.add(headerAdapter)

        if (concatHorizontal) {
            if (concatShowsAlbums) {
                adapters.add(albumHorizontalAdapter)
            }
            if (concatShowsAppearances) {
                adapters.add(appearanceHorizontalAdapter)
            }
        } else {
            if (concatShowsAlbums) {
                adapters.add(albumHeaderAdapter)
                adapters.add(albumGridAdapter)
            }
            if (concatShowsAppearances) {
                adapters.add(appearanceHeaderAdapter)
                adapters.add(appearanceGridAdapter)
            }
        }

        adapters.add(songHeaderAdapter)
        adapters.add(songAdapter)
        adapters.add(similarArtistAdapter)
        adapters.add(wikiAdapter)

        concatAdapter = ConcatAdapter(config, adapters)
        if (_binding != null) {
            binding.recyclerView.adapter = concatAdapter
        }
    }

    private fun refreshConcatAdapterIfNeeded() {
        val showsAlbums = albumGrouping.albums.isNotEmpty()
        val showsAppearances = albumGrouping.appearances.isNotEmpty()
        if (concatShowsAlbums != showsAlbums ||
            concatShowsAppearances != showsAppearances ||
            concatHorizontal != Preferences.horizontalArtistAlbums
        ) {
            updateConcatAdapter()
        }
    }

    private fun createSortOrderMenu(
        view: View,
        sortMode: SortMode,
    ) {
        val popupMenu =
            PopupMenu(view.context, view).apply {
                sortMode.createMenu(menu, hasSubMenu = false)
                setOnMenuItemClickListener { item ->
                    if (sortMode.sortItemSelected(item)) {
                        detailViewModel.loadArtistDetail()
                        true
                    } else {
                        false
                    }
                }
            }
        popupMenu.show()
    }

    private fun showArtist(artist: Artist) {
        if (artist == Artist.empty || artist.songCount == 0) {
            findNavController().navigateUp()
            return
        }

        albumGrouping = ArtistAlbumGroupingPolicy.group(artist)
        val albumText = plurals(R.plurals.albums, albumGrouping.albums.size)

        headerAdapter.notifyItemChanged(0)
        activity?.invalidateOptionsMenu()
        if (!isComposer) {
            loadBiography(artist.name)
        }

        allSongs = artist.sortedSongs
        updatePlayAllHeader()
        applyQuickSearch()

        albumHeaderAdapter.updateTitle(albumText)
        albumGridAdapter.dataSet = albumGrouping.albums

        albumHorizontalAdapter.updateTitle(albumText)
        (albumHorizontalAdapter.innerAdapter as SimpleAlbumAdapter).dataSet = albumGrouping.albums

        appearanceHeaderAdapter.updateTitle(getString(R.string.appears_on))
        appearanceGridAdapter.dataSet = albumGrouping.appearances
        appearanceHorizontalAdapter.updateTitle(getString(R.string.appears_on))
        (appearanceHorizontalAdapter.innerAdapter as SimpleAlbumAdapter).dataSet = albumGrouping.appearances

        updateAlbumsVisibility()
        refreshConcatAdapterIfNeeded()

        if (artist.isAlbumArtist) {
            loadSimilarArtists(artist)
        }
    }

    private fun visibleSongs(): List<Song> =
        if (quickSearchQuery.isBlank() || !::songAdapter.isInitialized) {
            allSongs
        } else {
            songAdapter.dataSet
        }

    private val playAllScreenType: PlayAllScreenType
        get() =
            when {
                isComposer -> PlayAllScreenType.ComposerDetail
                isAlbumArtist -> PlayAllScreenType.AlbumArtistDetail
                else -> PlayAllScreenType.ArtistDetail
            }

    private fun updatePlayAllHeader() {
        val artist = getArtist()
        playAllHeaderState.value =
            if (artist == Artist.empty || allSongs.isEmpty()) {
                null
            } else {
                LibraryPlayAllHeaderSpec(
                    songCount = allSongs.size,
                    sourceName = artist.displayName(),
                    mode = Preferences.playAllMode(playAllScreenType),
                    onModeSelected = { mode ->
                        Preferences.setPlayAllMode(playAllScreenType, mode)
                        updatePlayAllHeader()
                    },
                    onPlay = {
                        playerViewModel.playAllFromHeader(
                            songs = visibleSongs(),
                            source = currentQueueSource(),
                            mode = Preferences.playAllMode(playAllScreenType),
                        )
                    },
                )
            }
    }

    private fun applyQuickSearch() {
        if (!::songAdapter.isInitialized) return
        songAdapter.dataSet = allSongs.filter { it.matchesDetailQuery(quickSearchQuery) }
        updateSongHeader()
    }

    private fun updateSongHeader() {
        val artist = getArtist()
        songHeaderAdapter.updateTitle(
            if (allSongs.isNotEmpty() && quickSearchQuery.isNotBlank() && songAdapter.dataSet.isEmpty()) {
                getString(R.string.quick_search_empty)
            } else {
                plurals(R.plurals.songs, artist.songCount)
            },
        )
    }

    private fun updateAlbumsVisibility() {
        val hasAlbums = albumGrouping.albums.isNotEmpty()
        val hasAppearances = albumGrouping.appearances.isNotEmpty()
        val horizontal = Preferences.horizontalArtistAlbums
        albumHorizontalAdapter.setVisible(hasAlbums && horizontal)
        albumHeaderAdapter.setVisible(hasAlbums && !horizontal)
        appearanceHorizontalAdapter.setVisible(hasAppearances && horizontal)
        appearanceHeaderAdapter.setVisible(hasAppearances && !horizontal)
    }

    private fun loadBiography(
        name: String,
        lang: String? = Locale.getDefault().language,
    ) {
        this.biography = null
        this.lang = lang
        detailViewModel.getArtistBio(name, lang, null).observe(viewLifecycleOwner) { lastFmArtist ->
            if (lastFmArtist != null) {
                artistInfo(lastFmArtist)
            }
        }
    }

    private fun artistInfo(lastFmArtist: LastFmArtist?) {
        if (lastFmArtist?.artist?.bio != null) {
            val bioContent = lastFmArtist.artist.bio.content
            if (bioContent != null && bioContent.trim().isNotEmpty()) {
                biography = bioContent
                wikiAdapter.update(getString(R.string.about_x_title, getArtist().displayName()), biography)
            }
        }

        // If the "lang" parameter is set and no biography is given, retry with default language
        if (biography == null && lang != null) {
            loadBiography(getArtist().name, null)
        }
    }

    private fun loadSimilarArtists(artist: Artist) {
        detailViewModel.getSimilarArtists(artist).observe(viewLifecycleOwner) { artists ->
            similarArtists(artists)
        }
    }

    private fun similarArtists(artists: List<Artist>) {
        if (artists.isNotEmpty()) {
            similarArtistAdapter.setVisible(true)
            (similarArtistAdapter.innerAdapter as ArtistAdapter).dataSet = artists
        } else {
            similarArtistAdapter.setVisible(false)
        }
    }

    override fun albumClick(
        album: Album,
        sharedElements: Array<Pair<View, String>>?,
    ) {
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
        sharedElements: Array<Pair<View, String>>?,
    ): Boolean = false

    override fun albumsMenuItemClick(
        albums: List<Album>,
        menuItem: MenuItem,
    ) {
        albums.onAlbumsMenu(this, menuItem)
    }

    override fun artistClick(
        artist: Artist,
        sharedElements: Array<Pair<View, String>>?,
    ) {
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
        sharedElements: Array<Pair<View, String>>?,
    ): Boolean =
        if (isAdded && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            artist.onArtistMenu(this, menuItem)
        } else {
            false
        }

    override fun artistsMenuItemClick(
        artists: List<Artist>,
        menuItem: MenuItem,
    ) {
        artists.onArtistsMenu(this, menuItem)
    }

    override fun songMenuItemClick(
        song: Song,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>?,
    ): Boolean {
        if (menuItem.itemId == R.id.action_go_to_artist) {
            return true
        }
        return song.onSongMenu(this, menuItem)
    }

    override fun songsMenuItemClick(
        songs: List<Song>,
        menuItem: MenuItem,
    ) {
        songs.onSongsMenu(this, menuItem, currentQueueSource())
    }

    override fun onCreateMenu(
        menu: Menu,
        menuInflater: MenuInflater,
    ) {
        menuInflater.inflate(R.menu.menu_artist_detail, menu)
        menu.findItem(R.id.action_horizontal_albums)?.isChecked = Preferences.horizontalArtistAlbums
        menu.findItem(R.id.action_ignore_singles)?.isChecked = Preferences.ignoreSingles
        menu.findItem(R.id.action_toggle_compact_song_view)?.isChecked = Preferences.compactArtistSongView
        if (isComposer) {
            menu.findItem(R.id.action_tag_editor)?.isVisible = false
            menu.findItem(R.id.action_play_info)?.isVisible = false
        }
        ArtistImageMenu.prepare(menu, getArtist())
    }

    override fun onPrepareMenu(menu: Menu) {
        super.onPrepareMenu(menu)
        ArtistImageMenu.prepare(menu, getArtist())
    }

    override fun onArtistImageChanged() {
        activity?.invalidateOptionsMenu()
        if (_binding != null && ::headerAdapter.isInitialized) {
            headerAdapter.notifyItemChanged(0)
        }
        if (::similarArtistAdapter.isInitialized) {
            (similarArtistAdapter.innerAdapter as? ArtistAdapter)?.notifyDataSetChanged()
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean =
        when (menuItem.itemId) {
            android.R.id.home -> {
                findNavController().navigateUp()
                true
            }

            R.id.action_search -> {
                goToSearch()
                true
            }

            R.id.action_play_info -> {
                goToPlayInfo()
                true
            }

            R.id.action_horizontal_albums -> {
                val isChecked = !menuItem.isChecked
                Preferences.horizontalArtistAlbums = isChecked
                menuItem.isChecked = isChecked
                updateAlbumsVisibility()
                updateConcatAdapter()
                true
            }

            R.id.action_ignore_singles -> {
                val isChecked = !menuItem.isChecked
                Preferences.ignoreSingles = isChecked
                menuItem.isChecked = isChecked
                detailViewModel.loadArtistDetail()
                true
            }

            R.id.action_toggle_compact_song_view -> {
                val isChecked = !menuItem.isChecked
                Preferences.compactArtistSongView = isChecked
                menuItem.isChecked = isChecked
                createSongAdapter()
                updateConcatAdapter()
                applyQuickSearch()
                true
            }

            else -> {
                getArtist().onArtistMenu(this, menuItem)
            }
        }

    private fun goToSearch() {
        findNavController().navigate(R.id.nav_search, searchArgs(getArtist().searchFilter(requireContext())))
    }

    private fun goToPlayInfo() {
        findNavController().navigate(R.id.nav_play_info, playInfoArgs(getArtist()))
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        detailViewModel.loadArtistDetail()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        QuickSearchState.save(outState, quickSearchQuery)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        quickSearchHost = null
        binding.recyclerView.layoutManager = null
        binding.recyclerView.adapter = null
        super.onDestroyView()
        _binding = null
    }
}
