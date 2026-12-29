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

package com.ssilencce.ui.screen.queue

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.ssilencce.R
import com.ssilencce.extensions.getShareSongIntent
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.navigation.songDetailArgs
import com.ssilencce.extensions.toChooser
import com.ssilencce.ui.IScrollHelper
import com.ssilencce.ui.component.base.AbsMainActivityFragment
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.AuroraSheetSurface
import com.ssilencce.ui.dialogs.playlists.AddToPlaylistDialog
import com.ssilencce.ui.dialogs.songs.DeleteSongsDialog
import com.ssilencce.ui.screen.MainActivity
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.theme.SsilencceTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class QueueFragment : AuroraSheetDialogFragment() {
    private val playerViewModel: PlayerViewModel by activityViewModel()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        super.onCreateDialog(savedInstanceState).apply {
            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }

    @Composable
    override fun SheetContent() {
        AuroraSheetSurface {
            QueueScreen(
                contentVisible = true,
                initialQueueId = arguments?.getString(ARG_QUEUE_ID),
                onAddToPlaylistClick = { songs ->
                    AddToPlaylistDialog
                        .create(songs)
                        .show(childFragmentManager, "ADD_TO_PLAYLIST")
                },
                onDeleteSongClick = { song ->
                    DeleteSongsDialog
                        .create(song)
                        .show(childFragmentManager, "DELETE_SONGS")
                },
                onShareClick = { song ->
                    startActivity(
                        requireContext()
                            .getShareSongIntent(song)
                            .toChooser(getString(R.string.action_share)),
                    )
                },
                onDetailsClick = { song ->
                    findNavController()
                        .navigate(R.id.nav_song_details, songDetailArgs(song))
                },
                onCloseClick = null,
                scrollToCurrentTrack = null,
                followShellChrome = false,
            )
        }
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        // A queue opened for browsing must stay open even when the active playback queue is empty.
        if (arguments?.getString(ARG_QUEUE_ID) != null) return
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.queueFlow.collect { queue ->
                if (queue.isEmpty()) {
                    findNavController().navigateUp()
                }
            }
        }
    }

    companion object {
        const val ARG_QUEUE_ID = "queueId"
    }
}

class AuroraQueueFragment :
    AbsMainActivityFragment(),
    IScrollHelper {
    private val scrollToCurrentTrackRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun scrollToTop() {
        scrollToCurrentTrackRequests.tryEmit(Unit)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        createQueueView(
            onCloseClick = { findNavController().navigateUp() },
            scrollToCurrentTrack = scrollToCurrentTrackRequests,
            initialQueueId = arguments?.getString(QueueFragment.ARG_QUEUE_ID),
        )

    override fun onCreateMenu(
        menu: android.view.Menu,
        menuInflater: android.view.MenuInflater,
    ) {}

    override fun onMenuItemSelected(menuItem: android.view.MenuItem): Boolean = false
}

private fun Fragment.createQueueView(
    onCloseClick: (() -> Unit)? = null,
    scrollToCurrentTrack: SharedFlow<Unit>? = null,
    initialQueueId: String? = null,
): ComposeView =
    ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            SsilencceTheme {
                QueueScreen(
                    contentVisible = (activity as? MainActivity)?.isAuroraContentVisible != false,
                    initialQueueId = initialQueueId,
                    onAddToPlaylistClick = { songs ->
                        AddToPlaylistDialog
                            .create(songs)
                            .show(childFragmentManager, "ADD_TO_PLAYLIST")
                    },
                    onDeleteSongClick = { song ->
                        DeleteSongsDialog
                            .create(song)
                            .show(childFragmentManager, "DELETE_SONGS")
                    },
                    onShareClick = { song ->
                        startActivity(
                            requireContext()
                                .getShareSongIntent(song)
                                .toChooser(getString(R.string.action_share)),
                        )
                    },
                    onDetailsClick = { song ->
                        findNavController()
                            .navigate(R.id.nav_song_details, songDetailArgs(song))
                    },
                    onCloseClick = onCloseClick,
                    scrollToCurrentTrack = scrollToCurrentTrack,
                )
            }
        }
    }
