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

package com.ssilencce.ui.screen.library.albums

import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.appcompat.widget.PopupMenu
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.doOnPreDraw
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil3.request.crossfade
import com.google.android.material.transition.MaterialArcMotion
import com.google.android.material.transition.MaterialContainerTransform
import com.ssilencce.R
import com.ssilencce.coil.albumImage
import com.ssilencce.core.model.library.PlayAllScreenType
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.core.model.sort.SortKey
import com.ssilencce.core.sort.AlbumSortMode
import com.ssilencce.core.sort.SongSortMode
import com.ssilencce.core.sort.SortMode
import com.ssilencce.data.mapper.searchFilter
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Song
import com.ssilencce.data.remote.lastfm.model.LastFmAlbum
import com.ssilencce.databinding.FragmentAlbumDetailBinding
import com.ssilencce.extensions.applyHorizontalWindowInsets
import com.ssilencce.extensions.dp
import com.ssilencce.extensions.materialSharedAxis
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.extensions.media.displayArtistName
import com.ssilencce.extensions.media.displayName
import com.ssilencce.extensions.media.isArtistNameUnknown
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
import com.ssilencce.extensions.utilities.buildInfoString
import com.ssilencce.ui.IAlbumCallback
import com.ssilencce.ui.ISongCallback
import com.ssilencce.ui.adapters.HeaderAdapter
import com.ssilencce.ui.adapters.HorizontalListAdapter
import com.ssilencce.ui.adapters.SectionHeaderAdapter
import com.ssilencce.ui.adapters.WikiAdapter
import com.ssilencce.ui.adapters.album.AlbumAdapter
import com.ssilencce.ui.adapters.song.SimpleSongAdapter
import com.ssilencce.ui.component.base.AbsMainActivityFragment
import com.ssilencce.ui.component.base.QuickSearchHost
import com.ssilencce.ui.component.base.QuickSearchState
import com.ssilencce.ui.component.base.matchesDetailQuery
import com.ssilencce.ui.component.compose.library.LibraryPlayAllHeaderSpec
import com.ssilencce.ui.component.compose.library.bindLibraryPlayAllHeader
import com.ssilencce.ui.component.menu.onAlbumMenu
import com.ssilencce.ui.component.menu.onAlbumsMenu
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
class AlbumDetailFragment :
    AbsMainActivityFragment(R.layout.fragment_album_detail),
    ISongCallback,
    IAlbumCallback {
    private val arguments by navArgs<AlbumDetailFragmentArgs>()
    private val detailViewModel by viewModel<AlbumDetailViewModel> {
        parametersOf(arguments.albumId)
    }

    private var _binding: FragmentAlbumDetailBinding? = null
    private val binding get() = _binding!!

    private lateinit var headerAdapter: HeaderAdapter
    private lateinit var songHeaderAdapter: SectionHeaderAdapter
    private val songSectionAdapters = mutableListOf<SectionHeaderAdapter?>()
    private val songAdapters = mutableListOf<SimpleSongAdapter>()
    private var songGroups: List<Pair<String?, List<Song>>> = emptyList()
    private lateinit var moreAlbumsAdapter: HorizontalListAdapter
    private lateinit var wikiAdapter: WikiAdapter
    private lateinit var concatAdapter: ConcatAdapter

    private var albumArtistExists = false
    private var lang: String? = null
    private var biography: String? = null

    private var allSongs: List<Song> = emptyList()
    private var quickSearchQuery: String = ""
    private var quickSearchHost: QuickSearchHost? = null
    private val playAllHeaderState = mutableStateOf<LibraryPlayAllHeaderSpec?>(null)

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
        _binding = FragmentAlbumDetailBinding.bind(view)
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

        detailViewModel.getAlbumDetail().observe(viewLifecycleOwner) { album ->
            view.doOnPreDraw {
                startPostponedEnterTransition()
            }
            albumArtistExists = !album.albumArtistName.isNullOrEmpty()
            showAlbum(album)
        }

        detailViewModel.loadAlbumDetail()
    }

    private fun getAlbum(): Album = detailViewModel.getAlbum()

    private fun currentQueueSource(): QueueSource? =
        getAlbum()
            .takeUnless { it == Album.empty }
            ?.let { QueueSource.album(it.id, it.displayName()) }

    private fun createSongAdapters() {
        val itemLayoutRes =
            if (Preferences.compactAlbumSongView) {
                R.layout.item_song
            } else {
                R.layout.item_song_detailed
            }
        songSectionAdapters.clear()
        songAdapters.clear()
        songGroups = buildSongGroups(allSongs)
        songGroups.forEach { (title, songs) ->
            songSectionAdapters.add(title?.let { SectionHeaderAdapter(it) })
            songAdapters.add(
                SimpleSongAdapter(
                    context = requireActivity(),
                    songs = songs,
                    layoutRes = itemLayoutRes,
                    sortMode = SongSortMode.AlbumSongs,
                    callback = this,
                ).also { it.queueSource = currentQueueSource() },
            )
        }
    }

    /**
     * Multi-disc albums are grouped per disc so the list can show a section header for each
     * disc. Other sort orders keep a single flat list without disc headers.
     */
    private fun buildSongGroups(songs: List<Song>): List<Pair<String?, List<Song>>> {
        if (SongSortMode.AlbumSongs.selectedKey != SortKey.Track) {
            return listOf(null to songs)
        }
        val discs = songs.map { it.discNumber.coerceAtLeast(1) }.distinct()
        if (discs.size <= 1) {
            return listOf(null to songs)
        }
        return songs
            .groupBy { it.discNumber.coerceAtLeast(1) }
            .toSortedMap()
            .map { (disc, discSongs) -> getString(R.string.disc_x, disc) to discSongs }
    }

    private fun setupRecyclerView() {
        headerAdapter =
            HeaderAdapter { headerBinding ->
                headerBinding.image.transitionName = arguments.albumId.toString()
                headerBinding.image.removeHorizontalMarginIfRequired()
                headerBinding.image.albumImage(getAlbum()) { crossfade(false) }

                headerBinding.title.text = getAlbum().displayName()

                val artistName = if (albumArtistExists) getAlbum().albumArtistName else getAlbum().artistName
                headerBinding.subtitle.setOnClickListener { goToArtist() }
                headerBinding.subtitle.text =
                    buildInfoString(
                        artistName?.displayArtistName(),
                        getAlbum().year.takeIf { it > 0 },
                        getAlbum().duration.asReadableDuration(readableFormat = true).takeIf { Preferences.showAlbumDuration },
                    )
                headerBinding.playAllHeader?.bindLibraryPlayAllHeader(playAllHeaderState)
            }

        songHeaderAdapter =
            SectionHeaderAdapter(getString(R.string.songs_label)) {
                createSortOrderMenu(it, SongSortMode.AlbumSongs) {
                    detailViewModel.loadAlbumDetail()
                }
            }
        createSongAdapters()

        val albumAdapter = AlbumAdapter(requireActivity(), emptyList(), R.layout.item_image, callback = this)
        moreAlbumsAdapter =
            HorizontalListAdapter("", albumAdapter) {
                createSortOrderMenu(it, AlbumSortMode.SimilarAlbums) {
                    loadSimilarContent(getAlbum())
                }
            }

        wikiAdapter = WikiAdapter()

        updateConcatAdapter()
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
    }

    private fun updateConcatAdapter() {
        val adapters = mutableListOf<RecyclerView.Adapter<out RecyclerView.ViewHolder>>()
        adapters.add(headerAdapter)
        adapters.add(songHeaderAdapter)
        songAdapters.forEachIndexed { index, songAdapter ->
            songSectionAdapters.getOrNull(index)?.let { adapters.add(it) }
            adapters.add(songAdapter)
        }
        adapters.add(moreAlbumsAdapter)
        adapters.add(wikiAdapter)
        concatAdapter = ConcatAdapter(*adapters.toTypedArray())
        binding.recyclerView.adapter = concatAdapter
    }

    private fun createSortOrderMenu(
        view: View,
        sortMode: SortMode,
        onChanged: () -> Unit,
    ) {
        val popupMenu =
            PopupMenu(view.context, view).apply {
                sortMode.createMenu(menu, hasSubMenu = false)
                setOnMenuItemClickListener { item ->
                    if (sortMode.sortItemSelected(item)) {
                        onChanged()
                        true
                    } else {
                        false
                    }
                }
            }
        popupMenu.show()
    }

    private fun showAlbum(album: Album) {
        if (album == Album.empty || album.songs.isEmpty()) {
            findNavController().navigateUp()
            return
        }

        headerAdapter.notifyItemChanged(0)

        allSongs = album.songs
        createSongAdapters()
        updateConcatAdapter()
        updatePlayAllHeader()
        applyQuickSearch()
        loadSimilarContent(album)
        loadWiki(album)
    }

    private fun visibleSongs(): List<Song> =
        if (quickSearchQuery.isBlank() || songAdapters.isEmpty()) {
            allSongs
        } else {
            songAdapters.flatMap { it.dataSet }
        }

    private fun updatePlayAllHeader() {
        val album = getAlbum()
        playAllHeaderState.value =
            if (album == Album.empty || allSongs.isEmpty()) {
                null
            } else {
                LibraryPlayAllHeaderSpec(
                    songCount = allSongs.size,
                    sourceName = album.displayName(),
                    mode = Preferences.playAllMode(PlayAllScreenType.AlbumDetail),
                    onModeSelected = { mode ->
                        Preferences.setPlayAllMode(PlayAllScreenType.AlbumDetail, mode)
                        updatePlayAllHeader()
                    },
                    onPlay = {
                        playerViewModel.playAllFromHeader(
                            songs = visibleSongs(),
                            source = currentQueueSource(),
                            mode = Preferences.playAllMode(PlayAllScreenType.AlbumDetail),
                        )
                    },
                )
            }
    }

    private fun applyQuickSearch() {
        if (songAdapters.isEmpty()) return
        songGroups.forEachIndexed { index, (_, songs) ->
            val filtered = songs.filter { it.matchesDetailQuery(quickSearchQuery) }
            songAdapters[index].dataSet = filtered
            songSectionAdapters[index]?.setVisible(filtered.isNotEmpty())
        }
        updateSongHeader()
    }

    private fun updateSongHeader() {
        val album = getAlbum()
        songHeaderAdapter.updateTitle(
            if (allSongs.isNotEmpty() && quickSearchQuery.isNotBlank() && songAdapters.all { it.dataSet.isEmpty() }) {
                getString(R.string.quick_search_empty)
            } else {
                buildInfoString(
                    plurals(R.plurals.songs, album.songCount),
                    album.songCount.takeIf { it > 1 }?.toString(),
                )
            },
        )
    }

    private fun loadSimilarContent(album: Album) {
        detailViewModel.getSimilarAlbums(album).observe(viewLifecycleOwner) {
            moreAlbums(it)
        }
    }

    private fun loadWiki(
        album: Album,
        lang: String? = Locale.getDefault().language,
    ) {
        this.biography = null
        this.lang = lang
        detailViewModel.getAlbumWiki(album, lang).observe(viewLifecycleOwner) { lastFmAlbum ->
            if (lastFmAlbum != null) {
                aboutAlbum(lastFmAlbum)
            }
        }
    }

    private fun moreAlbums(albums: List<Album>) {
        if (albums.isNotEmpty()) {
            val title =
                if (getAlbum().isArtistNameUnknown()) {
                    getString(R.string.label_more_from_artist)
                } else {
                    getString(
                        R.string.label_more_from_x,
                        getAlbum().displayArtistName(),
                    )
                }

            moreAlbumsAdapter.setVisible(true)
            moreAlbumsAdapter.updateTitle(title)
            (moreAlbumsAdapter.innerAdapter as AlbumAdapter).dataSet = albums
        } else {
            moreAlbumsAdapter.setVisible(false)
        }
    }

    private fun aboutAlbum(lastFmAlbum: LastFmAlbum) {
        val albumValue = lastFmAlbum.album
        if (albumValue != null) {
            if (!albumValue.wiki?.content.isNullOrEmpty()) {
                biography = albumValue.wiki.content
                wikiAdapter.update(getString(R.string.about_x_title, getAlbum().displayName()), biography)
            }
        }

        // If the "lang" parameter is set and no biography is given, retry with default language
        if (biography == null && lang != null) {
            loadWiki(getAlbum(), null)
        }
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

    override fun onCreateMenu(
        menu: Menu,
        menuInflater: MenuInflater,
    ) {
        menuInflater.inflate(R.menu.menu_album_detail, menu)
        menu
            .findItem(R.id.action_toggle_compact_song_view)
            ?.isChecked = Preferences.compactAlbumSongView
        menu
            .findItem(R.id.action_show_album_duration)
            ?.isChecked = Preferences.showAlbumDuration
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

            R.id.action_toggle_compact_song_view -> {
                val isChecked = !menuItem.isChecked
                Preferences.compactAlbumSongView = isChecked
                menuItem.isChecked = isChecked
                createSongAdapters()
                updateConcatAdapter()
                applyQuickSearch()
                true
            }

            R.id.action_show_album_duration -> {
                val isChecked = !menuItem.isChecked
                Preferences.showAlbumDuration = isChecked
                menuItem.isChecked = isChecked
                detailViewModel.loadAlbumDetail()
                true
            }

            else -> {
                getAlbum().onAlbumMenu(this, menuItem)
            }
        }

    private fun goToArtist() {
        if (albumArtistExists) {
            findNavController().navigate(R.id.nav_artist_detail, artistDetailArgs(-1, getAlbum().albumArtistName))
        } else {
            findNavController().navigate(R.id.nav_artist_detail, artistDetailArgs(getAlbum().artistId, null))
        }
    }

    private fun goToSearch() {
        findNavController().navigate(R.id.nav_search, searchArgs(getAlbum().searchFilter(requireContext())))
    }

    private fun goToPlayInfo() {
        findNavController().navigate(R.id.nav_play_info, playInfoArgs(getAlbum()))
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        detailViewModel.loadAlbumDetail()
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
