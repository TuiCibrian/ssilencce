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

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import com.ssilencce.coil.CustomPlaylistImageManager
import com.ssilencce.data.local.edits.ImageEditStore
import com.ssilencce.data.local.profile.UserProfileStore

/**
 * Aspect presets offered by the shared image crop editor. [Free] keeps the current oriented source
 * aspect ratio so the whole (or a freely panned/zoomed) image can be exported without forcing a
 * fixed ratio.
 */
enum class ImageCropAspect(
    val widthRatio: Int,
    val heightRatio: Int,
) {
    Free(0, 0),
    Square(1, 1),
    Ratio4x5(4, 5),
    Ratio16x9(16, 9),
    ;

    fun ratio(
        orientedWidth: Int,
        orientedHeight: Int,
    ): Float =
        when (this) {
            Free -> {
                if (orientedWidth > 0 && orientedHeight > 0) {
                    orientedWidth.toFloat() / orientedHeight.toFloat()
                } else {
                    1f
                }
            }

            else -> {
                widthRatio.toFloat() / heightRatio.toFloat()
            }
        }
}

/**
 * Output contract for one entry point. [maxDimension] is the longest side of the exported JPEG;
 * [maxBytes] adds an avatar-style size cap (lower qualities / a smaller fallback are used only
 * when needed). [circularPreview] masks the square preview as a circle for avatars while the
 * exported crop stays square.
 */
data class ImageCropSpec(
    val defaultAspect: ImageCropAspect,
    val maxDimension: Int,
    val maxBytes: Int? = null,
    val circularPreview: Boolean = false,
)

object ImageCropPresets {
    val Avatar =
        ImageCropSpec(
            defaultAspect = ImageCropAspect.Square,
            maxDimension = 512,
            maxBytes = UserProfileStore.MAX_AVATAR_BYTES,
            circularPreview = true,
        )

    val PlaylistCover =
        ImageCropSpec(
            defaultAspect = ImageCropAspect.Square,
            maxDimension = CustomPlaylistImageManager.PLAYLIST_COVER_SIZE,
        )

    val ArtistImage =
        ImageCropSpec(
            defaultAspect = ImageCropAspect.Square,
            maxDimension = 2048,
        )

    val TagCover =
        ImageCropSpec(
            defaultAspect = ImageCropAspect.Square,
            maxDimension = 1200,
        )

    val DownloadCover =
        ImageCropSpec(
            defaultAspect = ImageCropAspect.Square,
            maxDimension = 1024,
        )

    val LockScreenWallpaper =
        ImageCropSpec(
            defaultAspect = ImageCropAspect.Free,
            maxDimension = 2048,
        )

    /** Image-card gallery background: Free framing, 1600 px, JPEG 92 via the shared processor. */
    val EditBackground =
        ImageCropSpec(
            defaultAspect = ImageCropAspect.Free,
            maxDimension = ImageEditStore.MAX_IMAGE_SIZE,
        )
}

data class ImageCropRequest(
    val sourceUri: Uri,
    val spec: ImageCropSpec,
)

/**
 * Result of the shared crop editor. [LoadFailed] is delivered after the editor closes so the
 * caller's own feedback host reports the decode failure (a snackbar posted by the finishing crop
 * window would be released with it).
 */
sealed interface ImageCropResult {
    data class Success(
        val uri: Uri,
    ) : ImageCropResult

    data object Cancelled : ImageCropResult

    data object LoadFailed : ImageCropResult
}

class ImageCropContract : ActivityResultContract<ImageCropRequest, ImageCropResult>() {
    override fun createIntent(
        context: Context,
        input: ImageCropRequest,
    ): Intent = ImageCropActivity.intent(context, input.sourceUri, input.spec)

    override fun parseResult(
        resultCode: Int,
        intent: Intent?,
    ): ImageCropResult {
        val uri = intent?.data
        if (resultCode == Activity.RESULT_OK && uri != null) {
            return ImageCropResult.Success(uri)
        }
        if (intent?.getBooleanExtra(ImageCropActivity.EXTRA_LOAD_FAILED, false) == true) {
            return ImageCropResult.LoadFailed
        }
        return ImageCropResult.Cancelled
    }
}
