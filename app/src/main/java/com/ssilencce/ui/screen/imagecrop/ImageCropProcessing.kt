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

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.ssilencce.data.local.edits.ImageEditStore
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.roundToInt

/** Pan/zoom bounds shared by the preview and the exporter (pan is normalized to the crop box). */
internal object ImageCropGeometry {
    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 8f

    fun orientedSize(
        bitmapWidth: Int,
        bitmapHeight: Int,
        rotationQuarterTurns: Int,
    ): Pair<Int, Int> {
        val normalized = ((rotationQuarterTurns % 4) + 4) % 4
        return if (normalized % 2 == 0) bitmapWidth to bitmapHeight else bitmapHeight to bitmapWidth
    }

    fun maxPanNormalized(
        bitmapWidth: Int,
        bitmapHeight: Int,
        rotationQuarterTurns: Int,
        cropAspect: Float,
        zoom: Float,
    ): Pair<Float, Float> {
        val (rotatedWidth, rotatedHeight) =
            orientedSize(bitmapWidth, bitmapHeight, rotationQuarterTurns)
        if (rotatedWidth <= 0 || rotatedHeight <= 0) return 0f to 0f
        val aspect = cropAspect.takeIf { it.isFinite() && it > 0f } ?: 1f
        val clampedZoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        // Crop window normalized to width 1 and height 1 / aspect (scale-invariant).
        val baseScale = maxOf(1f / rotatedWidth, 1f / (aspect * rotatedHeight))
        val maxX = ((rotatedWidth * baseScale * clampedZoom - 1f) / 2f).coerceAtLeast(0f)
        val maxY = ((rotatedHeight * baseScale * clampedZoom * aspect - 1f) / 2f).coerceAtLeast(0f)
        return maxX to maxY
    }

    fun clampPan(
        panX: Float,
        panY: Float,
        bitmapWidth: Int,
        bitmapHeight: Int,
        rotationQuarterTurns: Int,
        cropAspect: Float,
        zoom: Float,
    ): Pair<Float, Float> {
        val (maxX, maxY) =
            maxPanNormalized(bitmapWidth, bitmapHeight, rotationQuarterTurns, cropAspect, zoom)
        return panX.coerceIn(-maxX, maxX) to panY.coerceIn(-maxY, maxY)
    }
}

/**
 * Bounded image loading and single crop/encode for the shared image editor. All methods are
 * blocking and must be called off the main thread.
 */
internal object ImageCropProcessor {
    private const val TAG = "ImageCropProcessor"
    private const val DEFAULT_QUALITY = 92
    private val FALLBACK_QUALITIES = intArrayOf(84, 76, 68, 60, 50, 40)
    private val FALLBACK_LIMIT_QUALITIES = intArrayOf(80, 65, 50)
    private const val CACHE_SUBDIR = ImageEditStore.CROP_CACHE_SUBDIR
    private const val CACHE_MAX_AGE_MS = 24L * 60L * 60L * 1000L
    private const val CACHE_MAX_FILES = 64
    private const val MAX_SAMPLE_SIZE = 1 shl 20

    fun decodeBounded(
        context: Context,
        uri: Uri,
        maxDimension: Int,
    ): Bitmap? {
        val resolver = context.applicationContext.contentResolver
        val limit = maxDimension.coerceAtLeast(64)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = decodeWithImageDecoder(resolver, uri, limit)
            if (decoded != null) return decoded
        }
        return decodeSampled(resolver, uri, limit)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeWithImageDecoder(
        resolver: ContentResolver,
        uri: Uri,
        limit: Int,
    ): Bitmap? =
        try {
            val source = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxSide = maxOf(info.size.width, info.size.height)
                val sampleSize = sampleSizeFor(maxSide, limit)
                if (sampleSize > 1) decoder.setTargetSampleSize(sampleSize)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "ImageDecoder could not decode $uri; falling back to BitmapFactory", t)
            null
        }

    private fun decodeSampled(
        resolver: ContentResolver,
        uri: Uri,
        limit: Int,
    ): Bitmap? {
        return try {
            val orientation = readExifOrientation(resolver, uri)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val boundsStream =
                resolver.openInputStream(uri)
                    ?: run {
                        Log.e(TAG, "Source returned no input stream for $uri")
                        return null
                    }
            boundsStream.use { input -> BitmapFactory.decodeStream(input, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                Log.e(TAG, "Could not read image bounds ${bounds.outWidth}x${bounds.outHeight} for $uri")
                return null
            }
            val sampleSize = sampleSizeFor(maxOf(bounds.outWidth, bounds.outHeight), limit)
            val options =
                BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            val decodeStream =
                resolver.openInputStream(uri)
                    ?: run {
                        Log.e(TAG, "Source returned no input stream to decode $uri")
                        return null
                    }
            val decoded = decodeStream.use { input -> BitmapFactory.decodeStream(input, null, options) }
            if (decoded == null) {
                Log.e(TAG, "BitmapFactory could not decode $uri (sample=$sampleSize)")
                return null
            }
            applyExifOrientation(decoded, orientation)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to decode the image $uri", t)
            null
        }
    }

    private fun sampleSizeFor(
        maxSide: Int,
        limit: Int,
    ): Int {
        var sampleSize = 1
        while (sampleSize < MAX_SAMPLE_SIZE && maxSide / sampleSize > limit) {
            sampleSize *= 2
        }
        return sampleSize
    }

    fun export(
        context: Context,
        bitmap: Bitmap,
        rotationQuarterTurns: Int,
        zoom: Float,
        panX: Float,
        panY: Float,
        cropAspect: Float,
        maxDimension: Int,
        maxBytes: Int?,
    ): File? {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        val rotation = ((rotationQuarterTurns % 4) + 4) % 4
        val aspect = cropAspect.takeIf { it.isFinite() && it > 0f } ?: 1f
        val maxDimensionSafe = maxDimension.coerceIn(16, 4096)
        val outWidth: Int
        val outHeight: Int
        if (aspect >= 1f) {
            outWidth = maxDimensionSafe
            outHeight = (maxDimensionSafe / aspect).roundToInt().coerceAtLeast(1)
        } else {
            outHeight = maxDimensionSafe
            outWidth = (maxDimensionSafe * aspect).roundToInt().coerceAtLeast(1)
        }
        val clampedZoom = zoom.coerceIn(ImageCropGeometry.MIN_ZOOM, ImageCropGeometry.MAX_ZOOM)
        val (clampedPanX, clampedPanY) =
            ImageCropGeometry.clampPan(
                panX = panX,
                panY = panY,
                bitmapWidth = bitmap.width,
                bitmapHeight = bitmap.height,
                rotationQuarterTurns = rotation,
                cropAspect = aspect,
                zoom = clampedZoom,
            )
        val (rotatedWidth, rotatedHeight) =
            ImageCropGeometry.orientedSize(bitmap.width, bitmap.height, rotation)
        // Preview-normalized crop window: width 1, height 1 / aspect.
        val cropWidth = 1f
        val cropHeight = 1f / aspect
        val baseScale = maxOf(cropWidth / rotatedWidth, cropHeight / rotatedHeight)
        val drawScale = baseScale * clampedZoom
        val panPxX = clampedPanX * cropWidth
        val panPxY = clampedPanY * cropHeight
        val matrix =
            Matrix().apply {
                postTranslate(-bitmap.width / 2f, -bitmap.height / 2f)
                postRotate(rotation * 90f)
                postScale(drawScale * outWidth / cropWidth, drawScale * outHeight / cropHeight)
                postTranslate(
                    (cropWidth / 2f + panPxX) * outWidth / cropWidth,
                    (cropHeight / 2f + panPxY) * outHeight / cropHeight,
                )
            }
        val output = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(output)
            canvas.drawColor(Color.BLACK)
            canvas.drawBitmap(
                bitmap,
                matrix,
                Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply { isAntiAlias = true },
            )
            val bytes = encodeToLimit(output, maxBytes) ?: return null
            if (bytes.isEmpty()) return null
            writeCacheFile(context, bytes)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to crop the image", t)
            null
        } finally {
            if (!output.isRecycled) output.recycle()
        }
    }

    private fun encodeToLimit(
        bitmap: Bitmap,
        maxBytes: Int?,
    ): ByteArray? {
        if (maxBytes == null || maxBytes <= 0) {
            return compressJpeg(bitmap, DEFAULT_QUALITY)
        }
        var current = bitmap
        var ownedCurrent = false
        try {
            val first = compressJpeg(current, DEFAULT_QUALITY) ?: return null
            if (first.size <= maxBytes) return first
            for (quality in FALLBACK_QUALITIES) {
                val bytes = compressJpeg(current, quality) ?: return null
                if (bytes.size <= maxBytes) return bytes
            }
            repeat(3) {
                val nextWidth = (current.width * 3 / 4).coerceAtLeast(1)
                val nextHeight = (current.height * 3 / 4).coerceAtLeast(1)
                if (nextWidth == current.width && nextHeight == current.height) return null
                val scaled = Bitmap.createScaledBitmap(current, nextWidth, nextHeight, true)
                if (ownedCurrent && scaled !== current && !current.isRecycled) {
                    current.recycle()
                }
                current = scaled
                ownedCurrent = true
                for (quality in FALLBACK_LIMIT_QUALITIES) {
                    val bytes = compressJpeg(current, quality) ?: return null
                    if (bytes.size <= maxBytes) return bytes
                }
            }
            return null
        } finally {
            if (ownedCurrent && !current.isRecycled) {
                current.recycle()
            }
        }
    }

    private fun compressJpeg(
        bitmap: Bitmap,
        quality: Int,
    ): ByteArray? =
        try {
            ByteArrayOutputStream().use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)) {
                    null
                } else {
                    output.toByteArray()
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to compress the cropped image", t)
            null
        }

    private fun writeCacheFile(
        context: Context,
        bytes: ByteArray,
    ): File? {
        val dir = File(context.cacheDir, CACHE_SUBDIR)
        if (!dir.isDirectory && !dir.mkdirs()) return null
        pruneOldCrops(dir)
        val file = File.createTempFile("crop_", ".jpg", dir)
        return try {
            file.writeBytes(bytes)
            if (file.length() > 0L) {
                file
            } else {
                file.delete()
                null
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to store the cropped image", t)
            file.delete()
            null
        }
    }

    private fun pruneOldCrops(dir: File) {
        val now = System.currentTimeMillis()
        val files = dir.listFiles()?.filter { it.isFile } ?: return
        files.forEach { file ->
            if (now - file.lastModified() > CACHE_MAX_AGE_MS) {
                file.delete()
            }
        }
        val remaining = dir.listFiles()?.filter { it.isFile }.orEmpty()
        if (remaining.size > CACHE_MAX_FILES) {
            remaining
                .sortedBy { it.lastModified() }
                .take(remaining.size - CACHE_MAX_FILES)
                .forEach { it.delete() }
        }
    }

    private fun readExifOrientation(
        resolver: ContentResolver,
        uri: Uri,
    ): Int =
        try {
            resolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

    private fun applyExifOrientation(
        bitmap: Bitmap,
        orientation: Int,
    ): Bitmap {
        val matrix =
            Matrix().apply {
                when (orientation) {
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> {
                        setScale(-1f, 1f)
                    }

                    ExifInterface.ORIENTATION_ROTATE_180 -> {
                        setRotate(180f)
                    }

                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                        setRotate(180f)
                        postScale(-1f, 1f)
                    }

                    ExifInterface.ORIENTATION_TRANSPOSE -> {
                        setRotate(90f)
                        postScale(-1f, 1f)
                    }

                    ExifInterface.ORIENTATION_ROTATE_90 -> {
                        setRotate(90f)
                    }

                    ExifInterface.ORIENTATION_TRANSVERSE -> {
                        setRotate(-90f)
                        postScale(-1f, 1f)
                    }

                    ExifInterface.ORIENTATION_ROTATE_270 -> {
                        setRotate(-90f)
                    }

                    else -> {
                        return bitmap
                    }
                }
            }
        return try {
            val oriented =
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (oriented !== bitmap && !bitmap.isRecycled) bitmap.recycle()
            oriented
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to apply EXIF orientation $orientation", t)
            bitmap
        }
    }
}
