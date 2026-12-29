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

package com.ssilencce.coil.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlin.math.ceil
import kotlin.math.roundToInt

internal object MergedImageUtils {
    private const val PARTS = 3
    private const val DEGREES = 9f

    /** The final image is cropped to this fraction of the working canvas. */
    private const val CROP_RATIO = 0.625f
    private const val SHIFT_RATIO = 50f / 1600f
    private const val CORNER_RADIUS_RATIO = 0.1f

    /** Side of one album-art tile that is drawn into a [targetSize] mosaic. */
    fun tilePixelsFor(targetSize: Int): Int = (workingSizeFor(targetSize) / PARTS).coerceAtLeast(1)

    fun cornerRadiusFor(tileSize: Int): Float = (tileSize * CORNER_RADIUS_RATIO).coerceAtLeast(1f)

    fun joinImages(
        list: List<Bitmap>,
        targetSize: Int,
    ): Bitmap {
        require(list.isNotEmpty()) { "A mosaic needs at least one image" }
        val workingSize = workingSizeFor(targetSize)
        val arranged = arrangeBitmaps(list)
        val mergedImage = create(arranged, workingSize, PARTS)
        return rotate(mergedImage, workingSize, DEGREES, targetSize)
    }

    /**
     * The rotated collage is cropped to the central [CROP_RATIO] of the working canvas; building
     * it at 1 / [CROP_RATIO] of the final size keeps every tile at its natural resolution without
     * the old fixed 1600 px canvas.
     */
    private fun workingSizeFor(targetSize: Int): Int = ceil(targetSize.coerceAtLeast(1) / CROP_RATIO).toInt()

    private fun arrangeBitmaps(list: List<Bitmap>): List<Bitmap> =
        when {
            list.size == 1 -> {
                val item = list[0]
                listOf(item, item, item, item, item, item, item, item, item)
            }

            list.size == 2 -> {
                val item1 = list[0]
                val item2 = list[1]
                listOf(item1, item2, item1, item2, item1, item2, item1, item2, item1)
            }

            list.size == 3 -> {
                val item1 = list[0]
                val item2 = list[1]
                val item3 = list[2]
                listOf(item1, item2, item3, item3, item1, item2, item2, item3, item1)
            }

            list.size == 4 -> {
                val item1 = list[0]
                val item2 = list[1]
                val item3 = list[2]
                val item4 = list[3]
                listOf(item1, item2, item3, item4, item1, item2, item3, item4, item1)
            }

            list.size < 9 -> { // 5 to 8
                val item1 = list[0]
                val item2 = list[1]
                val item3 = list[2]
                val item4 = list[3]
                val item5 = list[4]
                listOf(item1, item2, item3, item4, item5, item2, item3, item4, item1)
            }

            else -> {
                list
            } // case 9
        }

    private fun create(
        images: List<Bitmap>,
        imageSize: Int,
        parts: Int,
    ): Bitmap {
        val result = createBitmap(imageSize, imageSize)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val onePartSize = (imageSize / parts).coerceAtLeast(1)
        val shift = (imageSize * SHIFT_RATIO).roundToInt()

        images.forEachIndexed { i, bitmap ->
            val bit = bitmap.scale(onePartSize, onePartSize)
            canvas.drawBitmap(
                bit,
                (onePartSize * (i % parts)).toFloat() + (i % 3) * shift,
                (onePartSize * (i / parts)).toFloat() + (i / 3) * shift,
                paint,
            )
            if (bit !== bitmap) bit.recycle()
        }
        return result
    }

    private fun rotate(
        bitmap: Bitmap,
        imageSize: Int,
        degrees: Float,
        targetSize: Int,
    ): Bitmap {
        // Draw the rotated grid straight into the final square instead of allocating the rotated
        // bounding box (which is ~1.4x larger) and then cropping it.
        val result = createBitmap(targetSize, targetSize)
        val canvas = Canvas(result)
        val matrix = Matrix()
        matrix.postRotate(degrees, imageSize / 2f, imageSize / 2f)
        val cropStart = (imageSize - targetSize) / 2f
        matrix.postTranslate(-cropStart, -cropStart)
        canvas.drawBitmap(
            bitmap,
            matrix,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
        bitmap.recycle()
        return result
    }
}
