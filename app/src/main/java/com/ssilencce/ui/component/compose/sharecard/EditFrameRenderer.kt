package com.ssilencce.ui.component.compose.sharecard

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * Draws image-edit cards into existing bitmaps. Both the MP4 overlay and the GIF exporter use it,
 * so their frames are the exact same drawing as the live preview and the PNG export.
 *
 * The renderer may be used off the main thread. Create one per export and keep it on one thread:
 * the [TextMeasurer] keeps caches that are not shared with other renderers.
 */
class EditFrameRenderer(
    context: Context,
    val width: Int,
    val height: Int,
) {
    private val measurer =
        TextMeasurer(
            defaultFontFamilyResolver = createFontFamilyResolver(context.applicationContext),
            defaultDensity = Density(1f),
            defaultLayoutDirection = LayoutDirection.Ltr,
        )
    private val drawSize = Size(width.toFloat(), height.toFloat())

    fun createBitmap(): Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

    /**
     * Renders [spec] into [bitmap]. [clear] must be true when the card can contain transparent
     * pixels (the song-video overlay), so the previous frame does not show through.
     */
    fun render(
        bitmap: Bitmap,
        spec: ImageEditCardSpec,
        clear: Boolean = false,
    ) {
        require(bitmap.width == width && bitmap.height == height) {
            "The frame bitmap must be ${width}x$height"
        }
        if (clear) {
            bitmap.eraseColor(0)
        }
        val image: ImageBitmap = bitmap.asImageBitmap()
        CanvasDrawScope().draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(image),
            size = drawSize,
        ) {
            drawImageEditCard(spec, measurer)
        }
    }
}
