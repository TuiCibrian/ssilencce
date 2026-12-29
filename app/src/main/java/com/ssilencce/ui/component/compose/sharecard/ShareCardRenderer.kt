package com.ssilencce.ui.component.compose.sharecard

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * Renders Compose drawing code into a bitmap without a composition or a host window.
 *
 * The draw scope is pinned to density 1 and LTR, so callers design in plain pixels: the same
 * content renders the scaled on-screen preview and the full resolution PNG (for example 1080 px
 * wide) without duplicating layout code. Shared by the lyric card editor and reusable for the
 * profile card and recap pages.
 */
object ShareCardRenderer {
    /**
     * @param context used only to resolve the default font family; the application context is
     *   taken internally, so the call is safe off the main thread.
     * @param content draws the card. The receiver is a [DrawScope] whose size is exactly
     *   [width] x [height] in pixels; [TextMeasurer] is pinned to density 1 for the same reason.
     */
    fun render(
        context: Context,
        width: Int,
        height: Int,
        content: DrawScope.(TextMeasurer) -> Unit,
    ): Bitmap {
        require(width > 0 && height > 0) { "The share card needs a positive size" }
        val image = ImageBitmap(width, height)
        val measurer =
            TextMeasurer(
                defaultFontFamilyResolver = createFontFamilyResolver(context.applicationContext),
                defaultDensity = Density(1f),
                defaultLayoutDirection = LayoutDirection.Ltr,
            )
        CanvasDrawScope().draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(image),
            size = Size(width.toFloat(), height.toFloat()),
        ) {
            content(measurer)
        }
        return image.asAndroidBitmap()
    }
}
