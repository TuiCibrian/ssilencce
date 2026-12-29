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

package com.ssilencce.ui.dialogs.playlists

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ssilencce.R
import com.ssilencce.data.local.room.PlaylistEntity
import com.ssilencce.data.local.room.PlaylistWithSongs
import com.ssilencce.extensions.EXTRA_PLAYLISTS
import com.ssilencce.extensions.extraNotNull
import com.ssilencce.extensions.toHtml
import com.ssilencce.extensions.withArgs
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.ConfirmModal
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.util.ShortcutEntityType
import com.ssilencce.util.ShortcutHelper
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class DeletePlaylistDialog : AuroraModalDialogFragment() {
    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val playlists: List<PlaylistEntity> by extraNotNull(EXTRA_PLAYLISTS)

    @Composable
    override fun ModalContent() {
        val multiple = playlists.size > 1
        ConfirmModal(
            title =
                stringResource(
                    if (multiple) R.string.delete_playlists_title else R.string.delete_playlist_title,
                ),
            message =
                if (multiple) {
                    stringResource(R.string.delete_x_playlists, playlists.size).toHtml().toString()
                } else {
                    stringResource(R.string.delete_playlist_x, playlists[0].playlistName).toHtml().toString()
                },
            confirmLabel = stringResource(R.string.delete_action),
            dismissLabel = stringResource(R.string.action_cancel),
            destructive = true,
            onConfirm = {
                playlists.forEach { playlist ->
                    ShortcutHelper.remove(
                        requireContext(),
                        ShortcutEntityType.Playlist,
                        playlist.playListId.toString(),
                    )
                }
                libraryViewModel.deletePlaylists(playlists)
                dismissAllowingStateLoss()
            },
            onDismissRequest = { dismissAllowingStateLoss() },
        )
    }

    companion object {
        fun create(playlist: PlaylistWithSongs): DeletePlaylistDialog = create(listOf(playlist))

        fun create(playlists: List<PlaylistWithSongs>): DeletePlaylistDialog {
            val playlistEntities = playlists.map { it.playlistEntity }
            return DeletePlaylistDialog().withArgs {
                putParcelableArrayList(EXTRA_PLAYLISTS, ArrayList(playlistEntities))
            }
        }
    }
}
