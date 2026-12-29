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

package com.ssilencce.ui.screen.imagecrop

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import com.ssilencce.R
import com.ssilencce.ui.component.feedback.AuroraFeedback

/**
 * Compose helper that chains a system image picker into [ImageCropActivity]. The returned lambda
 * opens the picker; cancelling either the picker or the crop editor leaves the previous image
 * untouched, and a crop load failure is reported in the caller's feedback host.
 * Set [legacyGetContent] for screens that historically used `GetContent` for images.
 */
@Composable
fun rememberImageCropPickerLauncher(
    spec: ImageCropSpec,
    legacyGetContent: Boolean = false,
    onResult: (Uri) -> Unit,
): () -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    val loadFailedMessage = stringResource(R.string.image_crop_load_failed)
    val cropLauncher =
        rememberLauncherForActivityResult(ImageCropContract()) { result ->
            when (result) {
                is ImageCropResult.Success -> currentOnResult(result.uri)
                ImageCropResult.LoadFailed -> AuroraFeedback.show(loadFailedMessage)
                ImageCropResult.Cancelled -> Unit
            }
        }
    val pickVisualMedia =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                cropLauncher.launch(ImageCropRequest(uri, spec))
            }
        }
    val getContent =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                cropLauncher.launch(ImageCropRequest(uri, spec))
            }
        }
    return {
        if (legacyGetContent) {
            getContent.launch("image/*")
        } else {
            pickVisualMedia.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
    }
}
