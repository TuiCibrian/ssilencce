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

package com.ssilencce.ui.screen.library.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import com.ssilencce.R
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.data.local.profile.UserProfileStore
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.ContentType
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.Suggestion
import com.ssilencce.databinding.FragmentHomeBinding
import com.ssilencce.extensions.dp
import com.ssilencce.extensions.isNullOrEmpty
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.media.asNumberOfSongs
import com.ssilencce.extensions.navigation.albumDetailArgs
import com.ssilencce.extensions.navigation.artistDetailArgs
import com.ssilencce.extensions.navigation.asFragmentExtras
import com.ssilencce.extensions.navigation.detailArgs
import com.ssilencce.extensions.navigation.playlistDetailArgs
import com.ssilencce.extensions.resources.addPaddingRelative
import com.ssilencce.extensions.resources.destroyOnDetach
import com.ssilencce.extensions.resources.primaryColor
import com.ssilencce.extensions.resources.setupStatusBarForeground
import com.ssilencce.extensions.setSupportActionBar
import com.ssilencce.extensions.toHtml
import com.ssilencce.extensions.topLevelTransition
import com.ssilencce.ui.IAlbumCallback
import com.ssilencce.ui.IArtistCallback
import com.ssilencce.ui.IHomeCallback
import com.ssilencce.ui.IScrollHelper
import com.ssilencce.ui.ISongCallback
import com.ssilencce.ui.adapters.HomeAdapter
import com.ssilencce.ui.adapters.album.AlbumAdapter
import com.ssilencce.ui.adapters.artist.ArtistAdapter
import com.ssilencce.ui.adapters.song.SongAdapter
import com.ssilencce.ui.component.base.AbsMainActivityFragment
import com.ssilencce.ui.component.base.FloatingChromePadding
import com.ssilencce.ui.component.compose.aurora.AuroraHomeActions
import com.ssilencce.ui.component.menu.onAlbumMenu
import com.ssilencce.ui.component.menu.onAlbumsMenu
import com.ssilencce.ui.component.menu.onArtistMenu
import com.ssilencce.ui.component.menu.onArtistsMenu
import com.ssilencce.ui.component.menu.onSongMenu
import com.ssilencce.ui.component.menu.onSongsMenu
import com.ssilencce.ui.screen.library.ReloadType
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.util.Preferences
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import java.io.File

/**
 * @author Christians M. A. (mardous)
 */
class HomeFragment :
    AbsMainActivityFragment(R.layout.fragment_home),
    View.OnClickListener,
    ISongCallback,
    IAlbumCallback,
    IArtistCallback,
    IHomeCallback,
    IScrollHelper {
    private var _binding: HomeBinding? = null
    private val binding get() = _binding!!

    private var homeAdapter: HomeAdapter? = null
    private var songCount by mutableIntStateOf(0)
    private var allSongs: List<Song> = emptyList()
    private var profileAvatarView: View? = null

    private val userProfileStore: UserProfileStore by inject()

    private val currentContent: SuggestedResult
        get() = libraryViewModel.getSuggestions().value ?: SuggestedResult.Idle

    private fun applyContentBottomPadding() {
        FloatingChromePadding.applyToContent(
            recyclerView = binding.recyclerView,
            resources = resources,
            navigationHeightWithInsets = mainActivity.navigationHeightWithInsets,
            margin = libraryViewModel.getMiniPlayerMargin().value,
            searchAccessoryHeight = mainActivity.bottomSearchAccessoryHeight,
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        val homeBinding = FragmentHomeBinding.bind(view)
        _binding = HomeBinding(homeBinding)
        binding.appBarLayout.setupStatusBarForeground()
        setSupportActionBar(binding.toolbar)
        topLevelTransition(view)

        setupTitle()
        setupListeners()
        setupAuroraActions(homeBinding)
        checkForMargins()

        homeAdapter =
            HomeAdapter(arrayListOf(), this).also {
                it.registerAdapterDataObserver(adapterDataObserver)
            }
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(activity)
            adapter = homeAdapter
            addPaddingRelative(bottom = 8.dp(resources))
            destroyOnDetach()
        }
        libraryViewModel.getMiniPlayerMargin().observe(viewLifecycleOwner) {
            applyContentBottomPadding()
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            snapshotFlow { mainActivity.navigationHeightWithInsets }.collect {
                applyContentBottomPadding()
            }
        }
        libraryViewModel
            .getSuggestions()
            .apply {
                observe(viewLifecycleOwner) { result ->
                    if (result.isLoading && homeAdapter.isNullOrEmpty) {
                        binding.progressIndicator.show()
                    } else {
                        binding.progressIndicator.hide()
                    }
                    homeAdapter?.dataSet = result.data
                }
            }.also { liveData ->
                if (liveData.value == SuggestedResult.Idle) {
                    libraryViewModel.forceReload(ReloadType.Suggestions)
                }
            }
        libraryViewModel.allSongs().observe(viewLifecycleOwner) { songs ->
            allSongs = songs
            songCount = songs.size
        }

        applyWindowInsetsFromView(view)
    }

    private val adapterDataObserver =
        object : RecyclerView.AdapterDataObserver() {
            override fun onChanged() {
                checkIsEmpty()
            }
        }

    private fun setupTitle() {
        if (Preferences.isAuroraAppearance) {
            binding.appBarLayout.toolbar.setNavigationIcon(R.drawable.ic_menu_24dp)
            binding.appBarLayout.toolbar.navigationContentDescription = getString(R.string.aurora_library_drawer)
            binding.appBarLayout.toolbar.setNavigationOnClickListener {
                mainActivity.showAuroraLibraryMenu()
            }
        } else {
            binding.appBarLayout.toolbar.setNavigationOnClickListener {
                findNavController().navigate(R.id.nav_search)
            }
        }
        val hexColor = String.format("#%06X", 0xFFFFFF and primaryColor())
        val appName = "ssile<font color=$hexColor>ncce</font>".toHtml()
        binding.appBarLayout.title = appName
    }

    private fun setupListeners() {
        binding.myTopTracks.setOnClickListener(this)
        binding.lastAdded.setOnClickListener(this)
        binding.history.setOnClickListener(this)
        binding.shuffleButton.setOnClickListener(this)
    }

    private fun setupAuroraActions(homeBinding: FragmentHomeBinding) {
        if (!Preferences.isAuroraAppearance) return
        val legacyActions = homeBinding.homeContent.absPlaylists.root
        legacyActions.visibility = View.GONE
        val container = legacyActions.parent as LinearLayout
        container.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        container.isFocusable = false
        container.isFocusableInTouchMode = false
        container.addView(
            ComposeView(requireContext()).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    SsilencceTheme {
                        AuroraHomeActions(
                            songCount.asNumberOfSongs(requireContext()),
                            { onClick(binding.myTopTracks) },
                            { onClick(binding.lastAdded) },
                            { onClick(binding.history) },
                            { onClick(binding.shuffleButton) },
                        )
                    }
                }
            },
            0,
        )
    }

    private fun checkIsEmpty() {
        binding.empty.isVisible = !currentContent.isLoading && homeAdapter.isNullOrEmpty
    }

    private fun checkForMargins() {
        checkForMargins(binding.recyclerView)
    }

    override fun onClick(view: View) {
        when (view) {
            binding.myTopTracks -> {
                findNavController().navigate(R.id.nav_detail_list, detailArgs(ContentType.TopTracks))
            }

            binding.lastAdded -> {
                findNavController().navigate(R.id.nav_detail_list, detailArgs(ContentType.RecentSongs))
            }

            binding.history -> {
                findNavController().navigate(R.id.nav_detail_list, detailArgs(ContentType.History))
            }

            binding.shuffleButton -> {
                playerViewModel.openAndShuffleQueue(
                    allSongs,
                    source = QueueSource.allSongs(getString(R.string.queue_source_all_songs)),
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkForMargins()
        loadProfileAvatar()
    }

    override fun onPause() {
        super.onPause()
        binding.recyclerView.stopScroll()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        homeAdapter?.unregisterAdapterDataObserver(adapterDataObserver)
        binding.recyclerView.adapter = null
        binding.recyclerView.layoutManager = null
        homeAdapter = null
        profileAvatarView = null
        _binding = null
    }

    override fun onMediaContentChanged() {
        libraryViewModel.forceReload(ReloadType.Suggestions)
    }

    override fun onArtistImageChanged() {
        homeAdapter?.notifyDataSetChanged()
    }

    override fun onFavoriteContentChanged() {
        libraryViewModel.forceReload(ReloadType.Suggestions)
    }

    @Suppress("UNCHECKED_CAST")
    override fun createSuggestionAdapter(suggestion: Suggestion): RecyclerView.Adapter<*> =
        when (suggestion.type) {
            ContentType.TopArtists,
            ContentType.RecentArtists,
            -> {
                ArtistAdapter(
                    activity = mainActivity,
                    dataSet = (suggestion.items as List<Artist>),
                    itemLayoutRes = if (Preferences.isAuroraAppearance) R.layout.item_artist_rail else R.layout.item_artist,
                    callback = this,
                )
            }

            ContentType.TopAlbums,
            ContentType.RecentAlbums,
            -> {
                AlbumAdapter(
                    activity = mainActivity,
                    dataSet = (suggestion.items as List<Album>),
                    itemLayoutRes = if (Preferences.isAuroraAppearance) R.layout.item_album else R.layout.item_album_gradient,
                    callback = this,
                )
            }

            ContentType.Favorites,
            ContentType.NotRecentlyPlayed,
            -> {
                SongAdapter(
                    activity = mainActivity,
                    dataSet = (suggestion.items as List<Song>),
                    itemLayoutRes = R.layout.item_image,
                    callback = this,
                ).also { it.queueSource = queueSourceFor(suggestion.type) }
            }

            else -> {
                throw IllegalArgumentException("Unexpected suggestion type: ${suggestion.type}")
            }
        }

    private fun queueSourceFor(type: ContentType): QueueSource =
        if (type == ContentType.Favorites) {
            QueueSource.favorites(getString(R.string.favorites_label))
        } else {
            QueueSource.smartList(type.name, getString(type.titleRes))
        }

    override fun suggestionClick(suggestion: Suggestion) {
        when (suggestion.type) {
            ContentType.Favorites -> {
                libraryViewModel.favoritePlaylist().observe(viewLifecycleOwner) {
                    findNavController().navigate(R.id.nav_playlist_detail, playlistDetailArgs(it.playListId))
                }
            }

            else -> {
                findNavController().navigate(R.id.nav_detail_list, detailArgs(suggestion.type))
            }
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
        songs.onSongsMenu(this, menuItem)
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
    ): Boolean = album.onAlbumMenu(this, menuItem)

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
    ): Boolean = artist.onArtistMenu(this, menuItem)

    override fun artistsMenuItemClick(
        artists: List<Artist>,
        menuItem: MenuItem,
    ) {
        artists.onArtistsMenu(this, menuItem)
    }

    override fun onCreateMenu(
        menu: Menu,
        menuInflater: MenuInflater,
    ) {
        menuInflater.inflate(R.menu.menu_library, menu)
        menu.removeItem(R.id.action_scan)
        menu.removeItem(R.id.action_equalizer)
        menu.removeItem(R.id.action_grid_size)
        menu.removeItem(R.id.action_view_type)
        menu.removeItem(R.id.action_sort_order)
        if (Preferences.isAuroraAppearance) {
            menu.findItem(R.id.action_settings).setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER)
            menu
                .add(Menu.NONE, R.id.action_search, Menu.NONE, R.string.search_label)
                .setIcon(R.drawable.ic_search_24dp)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        } else {
            menu.findItem(R.id.action_settings).setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
        }
        val profileItem =
            menu.add(Menu.NONE, R.id.action_profile, PROFILE_MENU_ORDER, R.string.profile_title)
        profileItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        val avatarView = LayoutInflater.from(requireContext()).inflate(R.layout.item_toolbar_profile_avatar, null)
        avatarView.contentDescription = getString(R.string.profile_title)
        avatarView.setOnClickListener {
            if (isAdded) {
                findNavController().navigate(R.id.nav_profile)
            }
        }
        profileItem.setActionView(avatarView)
        profileAvatarView = avatarView
        loadProfileAvatar()
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        if (menuItem.itemId == R.id.action_profile) {
            findNavController().navigate(R.id.nav_profile)
            return true
        }
        if (menuItem.itemId == R.id.action_search && Preferences.isAuroraAppearance) {
            mainActivity.navigateAuroraDestination(R.id.nav_search)
            return true
        }
        if (menuItem.itemId == R.id.action_settings) {
            findNavController().navigate(R.id.nav_settings)
            return true
        }
        return false
    }

    private fun loadProfileAvatar() {
        val host = profileAvatarView ?: return
        val image = host.findViewById<ImageView>(R.id.profileAvatarImage)
        val monogram = host.findViewById<TextView>(R.id.profileAvatarMonogram)
        val placeholder = host.findViewById<ImageView>(R.id.profileAvatarPlaceholder)
        viewLifecycleOwner.lifecycleScope.launch {
            val profile = userProfileStore.profile()
            if (!isAdded || profileAvatarView !== host) return@launch
            val avatarFile = profile.avatarPath?.let(::File)?.takeIf { it.isFile }
            if (avatarFile != null) {
                image.isVisible = true
                monogram.isVisible = false
                placeholder.isVisible = false
                image.load(avatarFile) {
                    memoryCacheKey("profile-toolbar-${profile.avatarUpdatedAt}")
                    diskCacheKey("profile-toolbar-${profile.avatarUpdatedAt}")
                }
            } else {
                image.setImageDrawable(null)
                image.isVisible = false
                val letter = profile.monogram
                monogram.text = letter
                monogram.isVisible = letter.isNotEmpty()
                placeholder.isVisible = letter.isEmpty()
            }
        }
    }

    override fun scrollToTop() {
        binding.container.scrollTo(0, 0)
        binding.appBarLayout.setExpanded(true)
    }

    private companion object {
        const val PROFILE_MENU_ORDER = 20
    }
}
