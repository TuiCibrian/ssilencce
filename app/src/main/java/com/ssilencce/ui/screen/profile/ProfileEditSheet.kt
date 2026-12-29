/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.profile

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ssilencce.R
import com.ssilencce.data.local.profile.UserProfileStore
import com.ssilencce.data.model.UserProfile
import com.ssilencce.ui.component.compose.container.AuroraSheet
import com.ssilencce.ui.component.compose.profile.ProfileAvatar
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import com.ssilencce.ui.screen.imagecrop.ImageCropPresets
import com.ssilencce.ui.screen.imagecrop.rememberImageCropPickerLauncher

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditSheet(
    profile: UserProfile,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (username: String, bio: String, avatar: Uri?, removeAvatar: Boolean) -> Unit,
) {
    var username by remember(profile.username) { mutableStateOf(profile.username) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var pickedAvatar by remember { mutableStateOf<Uri?>(null) }
    var removeAvatar by remember { mutableStateOf(false) }
    val photoPicker =
        rememberImageCropPickerLauncher(
            spec = ImageCropPresets.Avatar,
            onResult = { uri ->
                pickedAvatar = uri
                removeAvatar = false
            },
        )

    AuroraSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.profile_edit),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (pickedAvatar != null) {
                    AsyncImage(
                        model = pickedAvatar,
                        contentDescription = stringResource(R.string.profile_avatar_content_description),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(80.dp).clip(CircleShape),
                    )
                } else {
                    ProfileAvatar(
                        profile = if (removeAvatar) profile.copy(avatarPath = null) else profile,
                        size = 80.dp,
                    )
                }
                Column(
                    modifier = Modifier.padding(start = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = { photoPicker() },
                        enabled = !saving,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_image_24dp),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.profile_change_photo),
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    if (profile.hasAvatar || pickedAvatar != null) {
                        TextButton(
                            onClick = {
                                pickedAvatar = null
                                removeAvatar = true
                            },
                            enabled = !saving,
                        ) {
                            Text(stringResource(R.string.profile_remove_photo))
                        }
                    }
                }
            }
            OutlinedTextField(
                value = username,
                onValueChange = { value ->
                    if (value.length <= UserProfileStore.MAX_USERNAME_CHARS) {
                        username = value
                    }
                },
                label = { Text(stringResource(R.string.profile_username)) },
                singleLine = true,
                enabled = !saving,
                keyboardOptions =
                    androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = ImeAction.Next,
                    ),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { value ->
                    if (value.length <= UserProfileStore.MAX_BIO_CHARS) {
                        bio = value
                    }
                },
                label = { Text(stringResource(R.string.profile_bio)) },
                minLines = 3,
                maxLines = 5,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.profile_edit_local_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth().feedbackBottomChromeAnchor(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !saving,
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Spacer(Modifier.size(8.dp))
                Button(
                    onClick = {
                        onSave(username, bio, pickedAvatar, removeAvatar)
                    },
                    enabled = !saving,
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}
