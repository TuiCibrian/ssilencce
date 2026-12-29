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
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.ssilencce.R
import com.ssilencce.data.local.room.PlaylistEntity
import com.ssilencce.extensions.extraNotNull
import com.ssilencce.extensions.media.isFavorites
import com.ssilencce.extensions.showToast
import com.ssilencce.extensions.withArgs
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.screen.imagecrop.ImageCropContract
import com.ssilencce.ui.screen.imagecrop.ImageCropPresets
import com.ssilencce.ui.screen.imagecrop.ImageCropRequest
import com.ssilencce.ui.screen.imagecrop.ImageCropResult
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.ui.screen.library.ReloadType
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * @author SifouByte
 */
class EditPlaylistDialog : AuroraModalDialogFragment() {
    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val playlistEntity: PlaylistEntity by extraNotNull(EXTRA_PLAYLIST)

    private var playlistName by mutableStateOf("")
    private var playlistDescription by mutableStateOf("")
    private var selectedImageUri: String? by mutableStateOf(null)
    private var nameError: String? by mutableStateOf(null)
    private var coverActionsVisible by mutableStateOf(false)

    private val favorites: Boolean
        get() = playlistEntity.isFavorites(requireContext())

    private val imageCropLauncher =
        registerForActivityResult(ImageCropContract()) { result ->
            when (result) {
                is ImageCropResult.Success -> selectedImageUri = result.uri.toString()
                ImageCropResult.LoadFailed -> showToast(R.string.image_crop_load_failed)
                ImageCropResult.Cancelled -> Unit
            }
        }
    private val pickMedia =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let {
                imageCropLauncher.launch(ImageCropRequest(it, ImageCropPresets.PlaylistCover))
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        playlistName = playlistEntity.playlistName
        playlistDescription = playlistEntity.description.orEmpty()
        selectedImageUri = playlistEntity.customCoverUri
        parentFragmentManager.setFragmentResultListener(AlbumCoverPickerDialog.REQUEST_KEY, this) { _, result ->
            result.getString(AlbumCoverPickerDialog.EXTRA_COVER_URI)?.let { coverUri ->
                selectedImageUri = coverUri
            }
        }
    }

    @Composable
    override fun ModalContent() {
        val isFavorites = favorites
        PlaylistEditorModal(
            title = stringResource(R.string.action_edit_playlist),
            message = null,
            name = playlistName,
            onNameChange = {
                playlistName = it
                nameError = null
            },
            nameEnabled = !isFavorites,
            nameError = nameError,
            description = playlistDescription,
            onDescriptionChange = { playlistDescription = it },
            coverModel =
                selectedImageUri
                    ?: if (isFavorites) R.drawable.playlist_cover_favorites else null,
            onCoverClick = { coverActionsVisible = true },
            confirmLabel = stringResource(R.string.action_save),
            onConfirm = { save() },
            onDismiss = { dismissAllowingStateLoss() },
        )
        if (coverActionsVisible) {
            PlaylistCoverActionModal(
                hasCustomImage = !selectedImageUri.isNullOrEmpty(),
                onChooseImage = {
                    pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onUseAlbumCover = { AlbumCoverPickerDialog.show(this) },
                onRemoveCover = { selectedImageUri = null },
                onDismiss = { coverActionsVisible = false },
            )
        }
    }

    private fun save() {
        val name = playlistName.trim()
        if (name.isEmpty()) {
            nameError = getString(R.string.playlist_name_cannot_be_empty)
            return
        }
        val description = playlistDescription.trim()
        libraryViewModel.updatePlaylist(
            playlist = playlistEntity,
            newName = name,
            newImageUri = selectedImageUri,
            newDescription = description.ifEmpty { null },
        )
        libraryViewModel.forceReload(ReloadType.Playlists)
        showToast(R.string.playlist_updated)
        dismissAllowingStateLoss()
    }

    companion object {
        private const val EXTRA_PLAYLIST = "extra_playlist"

        fun create(playlist: PlaylistEntity) = EditPlaylistDialog().withArgs { putParcelable(EXTRA_PLAYLIST, playlist) }
    }
}
