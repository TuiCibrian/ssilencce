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

package com.ssilencce.ui.screen.download

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.ssilencce.R
import com.ssilencce.core.model.shuffle.OpenShuffleMode
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.getOnBackPressedDispatcher
import com.ssilencce.extensions.materialSharedAxis
import com.ssilencce.ui.screen.library.DownloadsPickTarget
import com.ssilencce.ui.screen.library.LibraryPickContract
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.theme.SsilencceTheme
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * Hosts the Downloads flow. Follows the GhostSearch shape: a plain Fragment
 * with a ComposeView, the activity-scoped [PlayerViewModel] for Recent playback
 * and for pausing the main player during a version preview.
 */
class DownloadsFragment : Fragment() {
    private val viewModel: DownloadsViewModel by viewModel()
    private val playerViewModel: PlayerViewModel by activityViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DownloadShareLinks.consume()?.let { handleSharedLink(it) }
        // SPEC-4: also collect offered links live, so a share arriving while
        // this page is already on screen is handled without recreation.
        lifecycleScope.launch {
            DownloadShareLinks.links.collect { link ->
                if (DownloadShareLinks.consumeOffer(link)) handleSharedLink(link)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        DownloadShareLinks.consume()?.let { handleSharedLink(it) }
    }

    private fun handleSharedLink(link: String) {
        viewModel.onLinkTextChange(link)
        viewModel.submitLink(link)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SsilencceTheme {
                    DownloadsRoute(
                        viewModel = viewModel,
                        onBack = { getOnBackPressedDispatcher().onBackPressed() },
                        onOpenSettings = { findNavController().navigate(R.id.nav_settings) },
                        onPlaySong = { song -> play(song) },
                        onPauseForPreview = {
                            if (playerViewModel.isPlaying) playerViewModel.togglePlayPause()
                        },
                        onBrowseLibrary = ::browseLibrary,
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
        // Library picker result (run-12 fw2): delivered on return from the
        // picker; Back from the picker sets no result, so nothing changes.
        parentFragmentManager.setFragmentResultListener(
            LibraryPickContract.RESULT_REQUEST_KEY,
            viewLifecycleOwner,
        ) { _, result ->
            viewModel.applyLibraryPick(
                context = result.getString(LibraryPickContract.RESULT_CONTEXT).orEmpty(),
                values = result.getStringArray(LibraryPickContract.RESULT_VALUES)?.toList().orEmpty(),
                albumArtist = result.getString(LibraryPickContract.RESULT_ALBUM_ARTIST),
                albumYear = result.getInt(LibraryPickContract.RESULT_ALBUM_YEAR, 0),
                albumGenre = result.getString(LibraryPickContract.RESULT_ALBUM_GENRE),
                albumCoverUri = result.getString(LibraryPickContract.RESULT_ALBUM_COVER_URI),
            )
        }
    }

    /** Opens the library section for [target] in pick mode (run-12 fw2). */
    private fun browseLibrary(
        target: DownloadsPickTarget,
        context: String,
    ) {
        val destination =
            when (target) {
                DownloadsPickTarget.Artist -> R.id.nav_artists
                DownloadsPickTarget.AlbumArtist -> R.id.nav_album_artists
                DownloadsPickTarget.Album -> R.id.nav_albums
                DownloadsPickTarget.Genre -> R.id.nav_genres
            }
        val args =
            Bundle().apply {
                putBoolean(LibraryPickContract.ARG_PICK_MODE, true)
                putString(LibraryPickContract.ARG_PICK_CONTEXT, context)
            }
        findNavController().navigate(
            destination,
            args,
            NavOptions.Builder().setLaunchSingleTop(true).build(),
        )
    }

    private fun play(song: Song) {
        playerViewModel.openQueue(
            queue = listOf(song),
            position = 0,
            shuffleMode = OpenShuffleMode.Off,
        )
    }
}
