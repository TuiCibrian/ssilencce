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

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.theme.SsilencceTheme
import java.io.File

/**
 * Full-screen shared image crop/adjust editor. Returns a cache-file URI of the cropped JPEG on
 * Done; Cancel/back returns RESULT_CANCELED so the caller keeps its previous image.
 */
class ImageCropActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sourceUri =
            intent.data
                ?: intent.getStringExtra(EXTRA_SOURCE_URI)?.let { runCatching { Uri.parse(it) }.getOrNull() }
        if (sourceUri == null) {
            Log.w(TAG, "ImageCropActivity started without a source URI")
            finish()
            return
        }
        val maxDimension = intent.getIntExtra(EXTRA_MAX_DIMENSION, 2048).coerceIn(16, 4096)
        val maxBytes = intent.getIntExtra(EXTRA_MAX_BYTES, -1).takeIf { it > 0 }
        val defaultAspect =
            ImageCropAspect.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_DEFAULT_ASPECT) }
                ?: ImageCropAspect.Square
        val spec =
            ImageCropSpec(
                defaultAspect = defaultAspect,
                maxDimension = maxDimension,
                maxBytes = maxBytes,
                circularPreview = intent.getBooleanExtra(EXTRA_CIRCULAR_PREVIEW, false),
            )
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            SsilencceTheme {
                ImageCropScreen(
                    sourceUri = sourceUri,
                    spec = spec,
                    onDone = ::deliverResult,
                    onCancel = ::cancel,
                    onLoadFailed = ::cancelLoadFailed,
                    onError = ::showError,
                )
            }
        }
    }

    private fun deliverResult(file: File) {
        if (isFinishing || isDestroyed) return
        setResult(RESULT_OK, Intent().setData(Uri.fromFile(file)))
        finish()
    }

    private fun cancel() {
        if (isFinishing || isDestroyed) return
        setResult(RESULT_CANCELED)
        finish()
    }

    private fun cancelLoadFailed() {
        if (isFinishing || isDestroyed) return
        setResult(RESULT_CANCELED, Intent().putExtra(EXTRA_LOAD_FAILED, true))
        finish()
    }

    private fun showError(
        @StringRes messageRes: Int,
    ) {
        showToast(messageRes)
    }

    companion object {
        private const val TAG = "ImageCropProcessor"
        private const val EXTRA_SOURCE_URI = "image_crop_source_uri"
        private const val EXTRA_DEFAULT_ASPECT = "image_crop_default_aspect"
        private const val EXTRA_MAX_DIMENSION = "image_crop_max_dimension"
        private const val EXTRA_MAX_BYTES = "image_crop_max_bytes"
        private const val EXTRA_CIRCULAR_PREVIEW = "image_crop_circular_preview"
        internal const val EXTRA_LOAD_FAILED = "image_crop_load_failed"

        fun intent(
            context: Context,
            sourceUri: Uri,
            spec: ImageCropSpec,
        ): Intent =
            Intent(context, ImageCropActivity::class.java).apply {
                data = sourceUri
                clipData = ClipData.newRawUri("", sourceUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra(EXTRA_SOURCE_URI, sourceUri.toString())
                putExtra(EXTRA_DEFAULT_ASPECT, spec.defaultAspect.name)
                putExtra(EXTRA_MAX_DIMENSION, spec.maxDimension)
                putExtra(EXTRA_MAX_BYTES, spec.maxBytes ?: -1)
                putExtra(EXTRA_CIRCULAR_PREVIEW, spec.circularPreview)
            }
    }
}
