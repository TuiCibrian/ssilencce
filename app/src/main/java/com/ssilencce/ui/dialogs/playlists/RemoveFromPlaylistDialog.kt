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
import com.ssilencce.data.local.room.SongEntity
import com.ssilencce.extensions.EXTRA_SONGS
import com.ssilencce.extensions.extraNotNull
import com.ssilencce.extensions.toHtml
import com.ssilencce.extensions.withArgs
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.ConfirmModal
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.util.TagWebsiteFilter
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class RemoveFromPlaylistDialog : AuroraModalDialogFragment() {
    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val songs: List<SongEntity> by extraNotNull(EXTRA_SONGS)

    @Composable
    override fun ModalContent() {
        val multiple = songs.size > 1
        ConfirmModal(
            title =
                stringResource(
                    if (multiple) {
                        R.string.remove_songs_from_playlist_title
                    } else {
                        R.string.remove_song_from_playlist_title
                    },
                ),
            message =
                if (multiple) {
                    stringResource(R.string.remove_x_songs_from_playlist, songs.size).toHtml().toString()
                } else {
                    stringResource(
                        R.string.remove_song_x_from_playlist,
                        TagWebsiteFilter.forEverywhere(songs[0].title) ?: songs[0].title,
                    ).toHtml().toString()
                },
            confirmLabel = stringResource(R.string.remove_action),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                libraryViewModel.deleteSongsInPlaylist(songs)
                dismissAllowingStateLoss()
            },
            onDismissRequest = { dismissAllowingStateLoss() },
        )
    }

    companion object {
        fun create(song: SongEntity) = create(listOf(song))

        fun create(songs: List<SongEntity>) =
            RemoveFromPlaylistDialog().withArgs {
                putParcelableArrayList(EXTRA_SONGS, ArrayList(songs))
            }
    }
}
