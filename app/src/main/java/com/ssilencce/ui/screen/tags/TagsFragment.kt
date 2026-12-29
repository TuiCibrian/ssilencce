/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.tags

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.navigation.fragment.findNavController
import com.ssilencce.R
import com.ssilencce.core.model.library.PlayAllMode
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.data.local.video.SongVideoStore
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.materialSharedAxis
import com.ssilencce.ui.component.base.AbsMainActivityFragment
import com.ssilencce.ui.component.menu.newPopupMenu
import com.ssilencce.ui.component.menu.onSongMenu
import com.ssilencce.ui.screen.library.playAllFromHeader
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.util.Preferences
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * Hosts the Tags section (run-12 fw3): custom user text tags found in the
 * library grouped by tag name -> distinct values with song counts -> songs.
 * Extends [AbsMainActivityFragment] so MediaStore changes invalidate and
 * incrementally refresh the shared extra-tags index.
 */
class TagsFragment : AbsMainActivityFragment(0) {
    private val viewModel: TagsViewModel by viewModel()

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SsilencceTheme {
                    TagsRoute(
                        viewModel = viewModel,
                        onBack = { navigateBack() },
                        onSongClick = { song -> playSong(song) },
                        onSongMenu = { song, x, y -> showSongMenu(song, x, y) },
                        onPlayAll = { songs, tag, value, mode -> playAll(songs, tag, value, mode) },
                    )
                }
            }
        }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        materialSharedAxis(view)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        viewModel.onMediaContentChanged()
    }

    override fun onCreateMenu(
        menu: Menu,
        menuInflater: MenuInflater,
    ) = Unit

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false

    private fun navigateBack() {
        if (!viewModel.navigateBack()) {
            findNavController().navigateUp()
        }
    }

    private fun playSong(song: Song) {
        val state = viewModel.state.value
        val tag = state.selectedTag ?: return
        val value = state.selectedValue ?: return
        val songs = state.selectedValueSongs
        val position = songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        if (songs.isEmpty()) return
        playerViewModel.openSongs(
            position,
            songs,
            Preferences.songClickAction,
            queueSource(tag, value),
        )
    }

    private fun playAll(
        songs: List<Song>,
        tag: String,
        value: String,
        mode: PlayAllMode,
    ) {
        if (songs.isEmpty()) return
        playerViewModel.playAllFromHeader(songs, queueSource(tag, value), mode)
    }

    /**
     * The normal song menu (`menu_item_song`) anchored at the row position,
     * mirroring `SongAdapter`'s preparation and Play handling.
     */
    private fun showSongMenu(
        song: Song,
        x: Int,
        y: Int,
    ) {
        val state = viewModel.state.value
        val tag = state.selectedTag ?: return
        val value = state.selectedValue ?: return
        val groupSongs = state.selectedValueSongs
        val decor = requireActivity().window.decorView as? ViewGroup ?: return
        val anchor =
            View(requireContext()).apply {
                layoutParams =
                    FrameLayout.LayoutParams(1, 1).apply {
                        leftMargin = x.coerceAtLeast(0)
                        topMargin = y.coerceAtLeast(0)
                    }
            }
        decor.addView(anchor)
        val popup =
            newPopupMenu(anchor, R.menu.menu_item_song) { menu ->
                menu.findItem(R.id.action_play)?.isVisible =
                    !Preferences.songClickAction.isAbleToPlay || Preferences.playOptionAlwaysVisible
                menu.findItem(R.id.action_remove_from_history)?.isVisible = false
                val context = requireContext()
                val hasVideo = runCatching { SongVideoStore.hasVideo(context, song.id) }.getOrDefault(false)
                menu.findItem(R.id.action_remove_song_video)?.isVisible = hasVideo
                menu.findItem(R.id.action_song_video_visibility)?.apply {
                    isVisible = hasVideo
                    if (hasVideo && SongVideoStore.isConfigLoaded()) {
                        setTitle(
                            if (SongVideoStore.config(context, song.id).showVideo) {
                                R.string.action_song_video_show_cover
                            } else {
                                R.string.action_song_video_show_video
                            },
                        )
                    }
                }
                menu.findItem(R.id.action_song_video_adjust)?.isVisible = hasVideo
            }
        popup.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_play) {
                val position = groupSongs.indexOf(song).coerceAtLeast(0)
                playerViewModel.openSongs(
                    position,
                    groupSongs,
                    Preferences.playOptionClickBehavior,
                    queueSource(tag, value),
                )
                true
            } else {
                song.onSongMenu(this, item)
            }
        }
        popup.setOnDismissListener { runCatching { decor.removeView(anchor) } }
        popup.show()
    }

    private fun queueSource(
        tag: String,
        value: String,
    ): QueueSource =
        QueueSource.smartList(
            "Tags_${tag}_${value.hashCode()}",
            getString(R.string.tags_play_all_source, tag, value),
        )
}
