/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ssilencce.R
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.AuroraModalContent

/** Form shared by the create and edit playlist modals. */
@Composable
internal fun PlaylistEditorModal(
    title: String,
    message: String?,
    name: String,
    onNameChange: (String) -> Unit,
    nameEnabled: Boolean,
    nameError: String?,
    description: String,
    onDescriptionChange: (String) -> Unit,
    coverModel: Any?,
    onCoverClick: () -> Unit,
    confirmLabel: String,
    confirmEnabled: Boolean = true,
    coverPlaceholderRes: Int = R.drawable.default_audio_art,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AuroraModalContent(
        title = title,
        onDismissRequest = onDismiss,
        supportingText = message,
        dismissLabel = stringResource(R.string.action_cancel),
        confirmLabel = confirmLabel,
        confirmEnabled = confirmEnabled,
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
        ) {
            PlaylistCoverPreview(
                coverModel = coverModel,
                placeholderRes = coverPlaceholderRes,
                onClick = onCoverClick,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = nameEnabled,
                label = { Text(stringResource(R.string.playlist_name_empty)) },
                singleLine = true,
                isError = nameError != null,
                supportingText =
                    nameError?.let {
                        { Text(it) }
                    },
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
            )
            OutlinedTextField(
                value = description,
                onValueChange = onDescriptionChange,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                label = { Text(stringResource(R.string.playlist_description_hint)) },
                minLines = 2,
                maxLines = 4,
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Default,
                    ),
            )
        }
    }
}

@Composable
private fun PlaylistCoverPreview(
    coverModel: Any?,
    placeholderRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .padding(vertical = 8.dp)
                .size(112.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
    ) {
        Surface(
            modifier = Modifier.matchParentSize(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            AsyncImage(
                model = coverModel,
                contentDescription = stringResource(R.string.playlist_cover_options),
                contentScale = ContentScale.Crop,
                placeholder = painterResource(placeholderRes),
                error = painterResource(placeholderRes),
                modifier = Modifier.matchParentSize(),
            )
        }
        FilledIconButton(
            onClick = onClick,
            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(36.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_image_24dp),
                contentDescription = stringResource(R.string.playlist_cover_options),
            )
        }
    }
}

/** Centered small action list for the playlist cover. */
@Composable
internal fun PlaylistCoverActionModal(
    hasCustomImage: Boolean,
    onChooseImage: () -> Unit,
    onUseAlbumCover: () -> Unit,
    onRemoveCover: () -> Unit,
    onDismiss: () -> Unit,
) {
    AuroraModal(
        title = stringResource(R.string.playlist_cover_options),
        onDismissRequest = onDismiss,
        dismissLabel = stringResource(R.string.action_cancel),
        onDismiss = onDismiss,
    ) {
        AuroraActionRow(
            label = stringResource(R.string.choose_cover_image),
            iconRes = R.drawable.ic_image_24dp,
            onClick = {
                onDismiss()
                onChooseImage()
            },
        )
        AuroraActionRow(
            label = stringResource(R.string.use_album_cover),
            iconRes = R.drawable.ic_album_24dp,
            onClick = {
                onDismiss()
                onUseAlbumCover()
            },
        )
        if (hasCustomImage) {
            AuroraActionRow(
                label = stringResource(R.string.remove_cover),
                iconRes = R.drawable.ic_remove_24dp,
                onClick = {
                    onDismiss()
                    onRemoveCover()
                },
            )
        }
    }
}
