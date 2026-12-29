package com.ssilencce.ui.component.compose.sharecard

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Output sizes of the share card: a 4:5 feed post and a 9:16 story. */
enum class ShareCardAspect(
    val width: Int,
    val height: Int,
) {
    Post(1080, 1350),
    Story(1080, 1920),
}

/** Background treatment of the lyric card. */
enum class ShareCardBackground {
    CoverBlur,
    Palette,
    Dark,
}

/** Everything the lyric card needs. Callers preload images and the palette off the main thread. */
data class LyricShareCardSpec(
    val aspect: ShareCardAspect,
    val background: ShareCardBackground,
    val lines: List<String>,
    val truncationNote: String?,
    val title: String,
    val artist: String,
    val cover: ImageBitmap?,
    val blurredCover: ImageBitmap?,
    val paletteColor: Int?,
    val appName: String,
    val appMark: ImageBitmap?,
)

const val LYRIC_CARD_MAX_LINES = 6

private val DARK_TOP = Color(0xFF1D1B22)
private val DARK_BOTTOM = Color(0xFF09080B)
private const val MARGIN_FRACTION = .078f

/**
 * Draws the lyric card at the current [DrawScope] size. All measurements are fractions of that
 * size and the [TextMeasurer] must use density 1, so this exact code renders both the scaled
 * preview and the full resolution PNG.
 */
fun DrawScope.drawLyricShareCard(
    spec: LyricShareCardSpec,
    textMeasurer: TextMeasurer,
) {
    val width = size.width
    val height = size.height
    if (width <= 0f || height <= 0f) return

    drawCardBackdrop(spec, width, height)

    val margin = width * MARGIN_FRACTION
    val headerTop = height * .062f
    val markSize = width * .048f
    val appNameLayout = drawCardHeader(spec, textMeasurer, margin, headerTop, markSize, width)

    val footerBottom = height - height * .062f
    val coverSide = width * .108f
    val coverTop = footerBottom - coverSide
    val dividerY = coverTop - height * .04f
    drawFooter(spec, textMeasurer, margin, width, coverTop, coverSide, dividerY)

    val lyricsTop = headerTop + maxOf(markSize, appNameLayout?.size?.height?.toFloat() ?: 0f) + height * .075f
    val lyricsBottom = dividerY - height * .035f
    drawLyrics(spec, textMeasurer, margin, width, lyricsTop, lyricsBottom)
}

private fun DrawScope.drawCardBackdrop(
    spec: LyricShareCardSpec,
    width: Float,
    height: Float,
) {
    when (spec.background) {
        ShareCardBackground.CoverBlur -> {
            val cover = spec.blurredCover ?: spec.cover
            if (cover != null) {
                drawImageFill(cover, width, height, FilterQuality.Low)
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = .52f),
                        .45f to Color.Black.copy(alpha = .70f),
                        1f to Color.Black.copy(alpha = .88f),
                    ),
                )
            } else {
                drawPlainDark(width, height)
            }
        }

        ShareCardBackground.Palette -> {
            val base = spec.paletteColor?.let { Color(it) } ?: DARK_TOP
            drawRect(
                Brush.verticalGradient(
                    listOf(lerp(base, Color.White, .05f), base, lerp(base, Color.Black, .38f)),
                ),
            )
            drawSoftHighlight(width, height)
        }

        ShareCardBackground.Dark -> {
            drawPlainDark(width, height)
        }
    }
}

private fun DrawScope.drawPlainDark(
    width: Float,
    height: Float,
) {
    drawRect(Brush.verticalGradient(listOf(DARK_TOP, DARK_BOTTOM)))
    drawSoftHighlight(width, height)
}

private fun DrawScope.drawSoftHighlight(
    width: Float,
    height: Float,
) {
    drawRect(
        Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = .09f), Color.Transparent),
            center = Offset(width * .88f, height * .04f),
            radius = width * .85f,
        ),
    )
}

private fun DrawScope.drawCardHeader(
    spec: LyricShareCardSpec,
    textMeasurer: TextMeasurer,
    margin: Float,
    top: Float,
    markSize: Float,
    width: Float,
): TextLayoutResult? {
    spec.appMark?.let { mark ->
        drawImage(
            image = mark,
            dstOffset = IntOffset(margin.roundToInt(), top.roundToInt()),
            dstSize = IntSize(markSize.roundToInt(), markSize.roundToInt()),
            alpha = .92f,
            filterQuality = FilterQuality.Medium,
        )
    }
    if (spec.appName.isBlank()) return null
    val x = margin + if (spec.appMark != null) markSize + width * .018f else 0f
    val layout =
        textMeasurer.measureSingleLine(
            text = spec.appName,
            fontSize = width * .0245f,
            fontWeight = FontWeight.Medium,
            letterSpacing = width * .0018f,
            maxWidth = (width - margin - x).coerceAtLeast(1f),
        )
    val y = top + (markSize - layout.size.height) / 2f
    drawText(layout, topLeft = Offset(x, y), color = Color.White.copy(alpha = .74f))
    return layout
}

private fun DrawScope.drawLyrics(
    spec: LyricShareCardSpec,
    textMeasurer: TextMeasurer,
    margin: Float,
    width: Float,
    regionTop: Float,
    regionBottom: Float,
) {
    val lyrics = spec.lines.filter { it.isNotBlank() }.take(LYRIC_CARD_MAX_LINES)
    if (lyrics.isEmpty()) return

    val availableWidth = width - margin * 2f
    val regionHeight = (regionBottom - regionTop).coerceAtLeast(0f)
    val noteFontSize = width * .023f
    val noteGap = width * .022f
    val noteLayout =
        spec.truncationNote?.takeIf { it.isNotBlank() }?.let { note ->
            textMeasurer.measureSingleLine(
                text = note,
                fontSize = noteFontSize,
                fontWeight = FontWeight.Medium,
                maxWidth = availableWidth,
            )
        }
    val noteHeight = noteLayout?.let { it.size.height + noteGap } ?: 0f

    val joined = lyrics.joinToString("\n")
    val maxFontSize = width * if (spec.aspect == ShareCardAspect.Story) .078f else .062f
    val minFontSize = width * .030f
    val step = width * .0025f
    var fontSize = maxFontSize
    var layout = measureLyrics(textMeasurer, joined, fontSize, availableWidth)
    while (fontSize > minFontSize && layout.size.height > regionHeight - noteHeight) {
        fontSize = (fontSize - step).coerceAtLeast(minFontSize)
        layout = measureLyrics(textMeasurer, joined, fontSize, availableWidth)
    }

    val blockHeight = layout.size.height + noteHeight
    val top = regionTop + ((regionHeight - blockHeight) / 2f).coerceAtLeast(0f)
    drawText(layout, topLeft = Offset(margin, top), color = Color.White)
    noteLayout?.let { note ->
        drawText(
            textLayoutResult = note,
            topLeft = Offset(margin, top + layout.size.height + noteGap),
            color = Color.White.copy(alpha = .74f),
        )
    }
}

private fun measureLyrics(
    textMeasurer: TextMeasurer,
    text: String,
    fontSize: Float,
    maxWidth: Float,
): TextLayoutResult =
    textMeasurer.measure(
        text = text,
        style =
            TextStyle(
                color = Color.White,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.30f).sp,
                letterSpacing = (fontSize * -.012f).sp,
            ),
        overflow = TextOverflow.Ellipsis,
        maxLines = LYRIC_CARD_MAX_LINES * 4,
        constraints = Constraints(maxWidth = maxWidth.roundToInt().coerceAtLeast(1)),
    )

private fun DrawScope.drawFooter(
    spec: LyricShareCardSpec,
    textMeasurer: TextMeasurer,
    margin: Float,
    width: Float,
    coverTop: Float,
    coverSide: Float,
    dividerY: Float,
) {
    drawLine(
        color = Color.White.copy(alpha = .18f),
        start = Offset(margin, dividerY),
        end = Offset(width - margin, dividerY),
        strokeWidth = width * .0014f,
    )

    drawSquareCover(spec, margin, coverTop, coverSide)

    val textX = margin + coverSide + width * .028f
    val textWidth = (width - margin - textX).coerceAtLeast(1f)
    val titleLayout =
        textMeasurer.measureSingleLine(
            text = spec.title.ifBlank { spec.appName },
            fontSize = width * .0295f,
            fontWeight = FontWeight.SemiBold,
            maxWidth = textWidth,
        )
    val artistLayout =
        spec.artist.takeIf { it.isNotBlank() }?.let { artist ->
            textMeasurer.measureSingleLine(
                text = artist,
                fontSize = width * .024f,
                fontWeight = FontWeight.Normal,
                maxWidth = textWidth,
            )
        }
    val gap = width * .012f
    val textBlock = titleLayout.size.height + (artistLayout?.let { it.size.height + gap } ?: 0f)
    val textTop = coverTop + (coverSide - textBlock) / 2f
    drawText(titleLayout, topLeft = Offset(textX, textTop), color = Color.White)
    artistLayout?.let { artist ->
        drawText(
            textLayoutResult = artist,
            topLeft = Offset(textX, textTop + titleLayout.size.height + gap),
            color = Color.White.copy(alpha = .70f),
        )
    }
}

private fun DrawScope.drawSquareCover(
    spec: LyricShareCardSpec,
    x: Float,
    y: Float,
    side: Float,
) {
    val path =
        Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(x, y, x + side, y + side),
                    cornerRadius = CornerRadius(side * .17f),
                ),
            )
        }
    clipPath(path) {
        val cover = spec.cover
        if (cover != null) {
            val srcSide = minOf(cover.width, cover.height).coerceAtLeast(1)
            drawImage(
                image = cover,
                srcOffset = IntOffset((cover.width - srcSide) / 2, (cover.height - srcSide) / 2),
                srcSize = IntSize(srcSide, srcSide),
                dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
                dstSize = IntSize(side.roundToInt(), side.roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
        } else {
            drawRect(
                color = Color.White.copy(alpha = .10f),
                topLeft = Offset(x, y),
                size = Size(side, side),
            )
            spec.appMark?.let { mark ->
                val markSide = side * .5f
                drawImage(
                    image = mark,
                    dstOffset = IntOffset((x + (side - markSide) / 2f).roundToInt(), (y + (side - markSide) / 2f).roundToInt()),
                    dstSize = IntSize(markSide.roundToInt(), markSide.roundToInt()),
                    alpha = .38f,
                )
            }
        }
    }
}

private fun DrawScope.drawImageFill(
    image: ImageBitmap,
    width: Float,
    height: Float,
    filterQuality: FilterQuality,
) {
    val imageRatio = image.width.toFloat() / image.height.coerceAtLeast(1)
    val targetRatio = width / height.coerceAtLeast(1f)
    val srcWidth: Int
    val srcHeight: Int
    if (imageRatio > targetRatio) {
        srcHeight = image.height
        srcWidth = (image.height * targetRatio).roundToInt().coerceAtMost(image.width)
    } else {
        srcWidth = image.width
        srcHeight = (image.width / targetRatio).roundToInt().coerceAtMost(image.height)
    }
    drawImage(
        image = image,
        srcOffset = IntOffset((image.width - srcWidth) / 2, (image.height - srcHeight) / 2),
        srcSize = IntSize(srcWidth.coerceAtLeast(1), srcHeight.coerceAtLeast(1)),
        dstOffset = IntOffset.Zero,
        dstSize = IntSize(width.roundToInt(), height.roundToInt()),
        filterQuality = filterQuality,
    )
}

private fun TextMeasurer.measureSingleLine(
    text: String,
    fontSize: Float,
    fontWeight: FontWeight,
    maxWidth: Float,
    letterSpacing: Float = 0f,
): TextLayoutResult =
    measure(
        text = text,
        style =
            TextStyle(
                color = Color.White,
                fontFamily = FontFamily.SansSerif,
                fontWeight = fontWeight,
                fontSize = fontSize.sp,
                letterSpacing = letterSpacing.sp,
            ),
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
        constraints = Constraints(maxWidth = maxWidth.roundToInt().coerceAtLeast(1)),
    )
