package com.ssilencce.core.palette

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import androidx.core.graphics.scale
import androidx.palette.graphics.Palette
import com.kyant.m3color.quantize.QuantizerCelebi
import com.kyant.m3color.score.Score
import com.ssilencce.core.model.PaletteColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

object PaletteProcessor {
    private const val RESIZE_BITMAP_AREA = 150 * 150
    private const val MINIMUM_IMAGE_FRACTION = 0.002f
    private const val MIN_CHROMATIC_SATURATION = 0.12f
    private const val BLACK_MAX_LIGHTNESS = 0.08f
    private const val WHITE_MIN_LIGHTNESS = 0.90f
    private const val MAX_SUGGESTED_COLORS = 6

    /**
     * Accent color used by Material You / widget theming. The background is not used here; callers
     * that need the player backdrop use [getPaletteColor].
     */
    fun getVibrantColor(bitmap: Bitmap): Int {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return Color.DKGRAY
        val bitmapPixels = IntArray(width * height)
        bitmap.getPixels(bitmapPixels, 0, width, 0, 0, width, height)
        return Score.score(QuantizerCelebi.quantize(bitmapPixels, 128)).firstOrNull()
            ?: averageColor(bitmap)
    }

    /**
     * Extracts the effective player palette.
     *
     * The background is the most representative cover color (population-weighted, with a preference
     * for chromatic swatches) darkened until white text meets WCAG AA. The same color is used by the
     * Now Playing backdrop, the legacy player styles that tint their surface and the notification.
     */
    suspend fun getPaletteColor(
        context: Context,
        bitmap: Bitmap,
        colorAccuracy: Boolean = true,
    ): PaletteColor =
        withContext(Dispatchers.Default) {
            try {
                if (bitmap.isRecycled) {
                    return@withContext PaletteColor.errorColor(context)
                }

                val requestedSize = if (colorAccuracy) 64 else 16
                val workingBitmap = scaledBitmap(bitmap, requestedSize)
                if (workingBitmap.width <= 0 || workingBitmap.height <= 0) {
                    if (workingBitmap !== bitmap) workingBitmap.recycle()
                    return@withContext PaletteColor.errorColor(context)
                }

                val palette =
                    Palette
                        .from(workingBitmap)
                        .clearFilters()
                        .resizeBitmapArea(RESIZE_BITMAP_AREA)
                        .generate()
                val representative =
                    representativeColor(palette)
                        ?: averageColor(workingBitmap)
                val effective = PlayerBackgroundColor.effectivePalette(representative)
                val accent =
                    palette.vibrantSwatch?.rgb
                        ?: getVibrantColor(workingBitmap)

                if (workingBitmap !== bitmap) {
                    workingBitmap.recycle()
                }

                PaletteColor(
                    backgroundColor = effective.backgroundColor,
                    primaryColor = accent,
                    primaryTextColor = effective.primaryTextColor,
                    secondaryTextColor = effective.secondaryTextColor,
                )
            } catch (t: Throwable) {
                Log.e("PaletteProcessor", "Failed to extract palette colors from bitmap", t)
                PaletteColor.errorColor(context)
            }
        }

    /**
     * Up to [MAX_SUGGESTED_COLORS] cover colors for the background picker, ordered by how well they
     * represent the artwork (population weighted by saturation).
     */
    suspend fun getSuggestedColors(
        bitmap: Bitmap,
        count: Int = MAX_SUGGESTED_COLORS,
    ): List<Int> =
        withContext(Dispatchers.Default) {
            if (bitmap.isRecycled || count <= 0) return@withContext emptyList()
            val workingBitmap = scaledBitmap(bitmap, 64)
            try {
                val palette =
                    Palette
                        .from(workingBitmap)
                        .clearFilters()
                        .resizeBitmapArea(RESIZE_BITMAP_AREA)
                        .generate()
                val sorted =
                    palette.swatches.sortedByDescending { swatch ->
                        swatch.population * (0.35f + 0.65f * swatch.hsl[1])
                    }
                val colors = LinkedHashSet<Int>()
                sorted.forEach { colors += it.rgb }
                palette.dominantSwatch?.let { colors += it.rgb }
                palette.vibrantSwatch?.let { colors += it.rgb }
                colors.take(count)
            } catch (t: Throwable) {
                Log.e("PaletteProcessor", "Failed to extract suggested colors", t)
                emptyList()
            } finally {
                if (workingBitmap !== bitmap) workingBitmap.recycle()
            }
        }

    private fun representativeColor(palette: Palette): Int? {
        val swatches = palette.swatches
        if (swatches.isEmpty()) return palette.dominantSwatch?.rgb

        val totalPopulation = swatches.sumOf { it.population }.coerceAtLeast(1)
        val meaningful =
            swatches.filter {
                it.population / totalPopulation.toFloat() >= MINIMUM_IMAGE_FRACTION
            }
        val pool = meaningful.ifEmpty { swatches }
        val chromatic =
            pool.filter {
                !isWhiteOrBlack(it.hsl) && it.hsl[1] >= MIN_CHROMATIC_SATURATION
            }
        val ranked =
            (chromatic.ifEmpty { pool }).maxByOrNull { swatch ->
                swatch.population * (0.35f + 0.65f * swatch.hsl[1])
            }
        return ranked?.rgb ?: palette.dominantSwatch?.rgb
    }

    private fun scaledBitmap(
        bitmap: Bitmap,
        requestedSize: Int,
    ): Bitmap =
        if (bitmap.width > requestedSize || bitmap.height > requestedSize) {
            bitmap.scale(requestedSize, requestedSize)
        } else {
            bitmap
        }

    private fun averageColor(bitmap: Bitmap): Int {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return Color.DKGRAY
        val stepX = max(1, width / 16)
        val stepY = max(1, height / 16)
        var red = 0L
        var green = 0L
        var blue = 0L
        var samples = 0
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val color = bitmap.getPixel(x, y)
                if (Color.alpha(color) >= 32) {
                    red += Color.red(color)
                    green += Color.green(color)
                    blue += Color.blue(color)
                    samples++
                }
                x += stepX
            }
            y += stepY
        }
        if (samples == 0) return Color.DKGRAY
        return Color.rgb(
            (red / samples).toInt(),
            (green / samples).toInt(),
            (blue / samples).toInt(),
        )
    }

    private fun isWhiteOrBlack(hsl: FloatArray): Boolean = hsl[2] <= BLACK_MAX_LIGHTNESS || hsl[2] >= WHITE_MIN_LIGHTNESS
}
