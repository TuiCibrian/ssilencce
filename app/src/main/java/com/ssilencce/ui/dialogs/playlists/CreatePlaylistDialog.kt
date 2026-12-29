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

import android.net.Uri
import android.os.Bundle
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.ssilencce.R
import com.ssilencce.coil.DEFAULT_PLAYLIST_IMAGE
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.EXTRA_SONGS
import com.ssilencce.extensions.extraNotNull
import com.ssilencce.extensions.showToast
import com.ssilencce.extensions.withArgs
import com.ssilencce.ui.component.base.applyImeSafeWindow
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.screen.imagecrop.ImageCropContract
import com.ssilencce.ui.screen.imagecrop.ImageCropPresets
import com.ssilencce.ui.screen.imagecrop.ImageCropRequest
import com.ssilencce.ui.screen.imagecrop.ImageCropResult
import com.ssilencce.ui.screen.library.LibraryViewModel
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class CreatePlaylistDialog : AuroraModalDialogFragment() {
    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val songs: List<Song> by extraNotNull(EXTRA_SONGS, arrayListOf())

    private var playlistName by mutableStateOf("")
    private var playlistDescription by mutableStateOf("")
    private var selectedCoverUri: Uri? by mutableStateOf(null)
    private var nameError: String? by mutableStateOf(null)
    private var coverActionsVisible by mutableStateOf(false)
    private var creating by mutableStateOf(false)

    private var callback: PlaylistCreatedCallback? = null

    private val imageCropLauncher =
        registerForActivityResult(ImageCropContract()) { result ->
            when (result) {
                is ImageCropResult.Success -> selectedCoverUri = result.uri
                ImageCropResult.LoadFailed -> showToast(R.string.image_crop_load_failed)
                ImageCropResult.Cancelled -> Unit
            }
        }
    private val imagePickerLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                imageCropLauncher.launch(ImageCropRequest(uri, ImageCropPresets.PlaylistCover))
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        parentFragmentManager.setFragmentResultListener(AlbumCoverPickerDialog.REQUEST_KEY, this) { _, result ->
            result.getString(AlbumCoverPickerDialog.EXTRA_COVER_URI)?.let { coverUri ->
                selectedCoverUri = coverUri.toUri()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        applyImeSafeWindow()
    }

    @Composable
    override fun ModalContent() {
        val message =
            when (songs.size) {
                0 -> stringResource(R.string.create_a_playlist)
                1 -> stringResource(R.string.create_a_playlist_with_one_song)
                else -> stringResource(R.string.create_a_playlist_with_x_songs, songs.size)
            }
        PlaylistEditorModal(
            title = stringResource(R.string.new_playlist_title),
            message = message,
            name = playlistName,
            onNameChange = {
                playlistName = it
                nameError = null
            },
            nameEnabled = true,
            nameError = nameError,
            description = playlistDescription,
            onDescriptionChange = { playlistDescription = it },
            coverModel = selectedCoverUri?.toString(),
            coverPlaceholderRes = DEFAULT_PLAYLIST_IMAGE,
            onCoverClick = { coverActionsVisible = true },
            confirmLabel = stringResource(R.string.create_action),
            confirmEnabled = !creating,
            onConfirm = { createPlaylist() },
            onDismiss = { dismissAllowingStateLoss() },
        )
        if (coverActionsVisible) {
            PlaylistCoverActionModal(
                hasCustomImage = selectedCoverUri != null,
                onChooseImage = {
                    imagePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onUseAlbumCover = { AlbumCoverPickerDialog.show(this) },
                onRemoveCover = { selectedCoverUri = null },
                onDismiss = { coverActionsVisible = false },
            )
        }
    }

    private fun createPlaylist() {
        val playlistName = playlistName.trim()
        if (playlistName.isBlank()) {
            nameError = getString(R.string.playlist_name_cannot_be_empty)
            return
        }
        creating = true
        val description = playlistDescription.trim()
        val customCoverUri = selectedCoverUri?.toString()
        libraryViewModel
            .createCustomPlaylist(
                playlistName = playlistName,
                customCoverUri = customCoverUri,
                description = if (description.isEmpty()) null else description,
                songs = songs,
            ).observe(this) { result ->
                if (result.isWorking) {
                    return@observe
                }
                creating = false
                if (result.playlistCreated) {
                    showToast(getString(R.string.created_playlist_x, result.playlistName))
                    callback?.playlistCreated()
                    dismissAllowingStateLoss()
                } else {
                    showToast(getString(R.string.playlist_exists, result.playlistName))
                    nameError = getString(R.string.playlist_exists, result.playlistName)
                }
            }
    }

    fun callback(playlistCreatedCallback: PlaylistCreatedCallback) = apply { this.callback = playlistCreatedCallback }

    interface PlaylistCreatedCallback {
        fun playlistCreated()
    }

    companion object {
        fun create(song: Song) = create(listOf(song))

        fun create(songs: List<Song>? = null): CreatePlaylistDialog {
            if (songs.isNullOrEmpty()) {
                return CreatePlaylistDialog()
            }
            return CreatePlaylistDialog().withArgs {
                putParcelableArrayList(EXTRA_SONGS, ArrayList(songs))
            }
        }
    }
}
