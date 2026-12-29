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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.ssilencce.core.model.edits.EditBackground
import com.ssilencce.core.model.edits.EditFormat
import com.ssilencce.core.model.edits.EditTemplate
import com.ssilencce.core.model.edits.EditTextAlignment
import com.ssilencce.core.model.edits.EditTextSize
import com.ssilencce.core.model.edits.ImageEdit
import com.ssilencce.core.model.profile.RecapPageContent
import kotlin.math.roundToInt

/** Everything the image editor needs. Callers preload the bitmaps and the palette off the main thread. */
data class ImageEditCardSpec(
    val template: EditTemplate,
    val format: EditFormat,
    val background: EditBackground,
    val lines: List<String>,
    val title: String,
    val artist: String,
    val caption: String,
    val showTitle: Boolean,
    val showArtist: Boolean,
    val textSize: EditTextSize,
    val textAlignment: EditTextAlignment,
    val cover: ImageBitmap?,
    val blurredCover: ImageBitmap?,
    val galleryImage: ImageBitmap?,
    val paletteColor: Int?,
    val appName: String,
    val appMark: ImageBitmap?,
    val recapPage: RecapPageContent? = null,
    val recapCovers: Map<Long, ImageBitmap> = emptyMap(),
    val recapArtistImages: Map<String, ImageBitmap> = emptyMap(),
    /** Skips the background so the card can be overlaid on the song video. */
    val transparentBackdrop: Boolean = false,
    /** Active line of the Karaoke template (ignored by the other templates). */
    val karaokeLine: Int = 0,
    /** Fill of the active line's palette bar, from 0 to 1. */
    val karaokeProgress: Float = 1f,
    /** Rotation of the Cover loop segmented ring, in degrees. */
    val coverLoopRotation: Float = 0f,
    /** Scale of the circular cover inside its fixed clip, from 1 upwards. */
    val coverLoopZoom: Float = 1f,
)

private val DARK_TOP = Color(0xFF1D1B22)
private val DARK_BOTTOM = Color(0xFF09080B)
private const val MARGIN_FRACTION = .078f

/**
 * Draws one image edit at the current [DrawScope] size. Every measurement is a fraction of that
 * size and the [TextMeasurer] must use density 1, so the exact same code renders the scaled
 * preview and the full resolution 1080 px PNG through [ShareCardRenderer].
 */
fun DrawScope.drawImageEditCard(
    spec: ImageEditCardSpec,
    textMeasurer: TextMeasurer,
) {
    val width = size.width
    val height = size.height
    if (width <= 0f || height <= 0f) return

    if (!spec.transparentBackdrop) {
        drawEditBackdrop(spec, width, height)
    }
    when (spec.template) {
        EditTemplate.Card -> {
            drawCardTemplate(spec, textMeasurer)
        }

        EditTemplate.Karaoke -> {
            drawKaraokeTemplate(spec, textMeasurer)
        }

        EditTemplate.CoverLoop -> {
            drawCoverLoopTemplate(spec, textMeasurer)
        }

        EditTemplate.Minimal -> {
            drawMinimalTemplate(spec, textMeasurer)
        }

        EditTemplate.Recap -> {
            val page = spec.recapPage
            if (page != null) {
                drawProfileRecapPage(
                    spec =
                        ProfileRecapPageSpec(
                            content = page,
                            appName = spec.appName,
                            covers = spec.recapCovers,
                            artistImages = spec.recapArtistImages,
                        ),
                    textMeasurer = textMeasurer,
                )
            } else {
                drawMinimalTemplate(spec, textMeasurer)
            }
        }
    }
}

private fun DrawScope.drawEditBackdrop(
    spec: ImageEditCardSpec,
    width: Float,
    height: Float,
) {
    when (spec.background) {
        EditBackground.CoverBlur -> {
            val cover = spec.blurredCover ?: spec.cover
            if (cover != null) {
                drawImageFill(cover, width, height, FilterQuality.Low)
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = .50f),
                        .45f to Color.Black.copy(alpha = .68f),
                        1f to Color.Black.copy(alpha = .88f),
                    ),
                )
            } else {
                drawPlainDark(width, height)
            }
        }

        EditBackground.Palette -> {
            val base = spec.paletteColor?.let { Color(it) } ?: DARK_TOP
            drawRect(
                Brush.verticalGradient(
                    listOf(lerp(base, Color.White, .08f), base, lerp(base, Color.Black, .48f)),
                ),
            )
            drawSoftHighlight(width, height)
        }

        EditBackground.Solid -> {
            val base = spec.paletteColor?.let { Color(it) } ?: Color(0xFF17151C)
            drawRect(lerp(base, Color.Black, .58f))
        }

        EditBackground.Gallery -> {
            val gallery = spec.galleryImage
            if (gallery != null) {
                drawImageFill(gallery, width, height, FilterQuality.Medium)
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = .38f),
                        .50f to Color.Black.copy(alpha = .55f),
                        1f to Color.Black.copy(alpha = .84f),
                    ),
                )
            } else {
                drawEditBackdrop(spec.copy(background = EditBackground.CoverBlur), width, height)
            }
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

private fun DrawScope.drawCardTemplate(
    spec: ImageEditCardSpec,
    textMeasurer: TextMeasurer,
) {
    val width = size.width
    val height = size.height
    val margin = width * MARGIN_FRACTION
    val scale = spec.textSize.scale
    val align = spec.textAlignment.toTextAlign()

    val headerTop = height * .062f
    val markSize = width * .048f
    drawAppHeader(spec, textMeasurer, margin, headerTop, markSize, width, centered = false)

    val footerBottom = height - height * .062f
    val coverSide = width * .108f
    val coverTop = footerBottom - coverSide
    val dividerY = coverTop - height * .04f
    val lines = visibleLines(spec)
    drawCardFooter(
        spec = spec,
        textMeasurer = textMeasurer,
        margin = margin,
        width = width,
        coverTop = coverTop,
        coverSide = coverSide,
        dividerY = dividerY,
        align = align,
        scale = scale,
        showText = lines.isNotEmpty(),
    )

    val lyricsTop = headerTop + markSize + height * .075f
    val lyricsBottom = dividerY - height * .035f
    if (lines.isEmpty()) {
        drawBigTitleFallback(spec, textMeasurer, margin, width, lyricsTop, lyricsBottom, align, scale)
    } else {
        drawCenteredLyricBlock(
            spec = spec,
            textMeasurer = textMeasurer,
            margin = margin,
            width = width,
            regionTop = lyricsTop,
            regionBottom = lyricsBottom,
            align = align,
            scale = scale,
            maxFontSize = width * (if (spec.format == EditFormat.Story) .074f else .066f) * scale,
            minFontSize = width * .030f,
        )
    }
}

private fun DrawScope.drawCardFooter(
    spec: ImageEditCardSpec,
    textMeasurer: TextMeasurer,
    margin: Float,
    width: Float,
    coverTop: Float,
    coverSide: Float,
    dividerY: Float,
    align: TextAlign,
    scale: Float,
    showText: Boolean,
) {
    drawLine(
        color = Color.White.copy(alpha = .18f),
        start = Offset(margin, dividerY),
        end = Offset(width - margin, dividerY),
        strokeWidth = width * .0014f,
    )

    drawRoundedCover(spec, margin, coverTop, coverSide)
    if (!showText) return

    val textX = margin + coverSide + width * .028f
    val textWidth = (width - margin - textX).coerceAtLeast(1f)
    val titleLayout =
        if (spec.showTitle) {
            textMeasurer.measureTextBlock(
                text = spec.title.ifBlank { spec.appName },
                fontSize = width * .030f * scale,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxWidth = textWidth,
                maxLines = 1,
                align = align,
            )
        } else {
            null
        }
    val artistLayout =
        if (spec.showArtist && spec.artist.isNotBlank()) {
            textMeasurer.measureTextBlock(
                text = spec.artist,
                fontSize = width * .024f * scale,
                fontWeight = FontWeight.Normal,
                color = Color.White.copy(alpha = .70f),
                maxWidth = textWidth,
                maxLines = 1,
                align = align,
            )
        } else {
            null
        }
    val gap = width * .012f
    val textBlock =
        (titleLayout?.size?.height?.toFloat() ?: 0f) +
            (artistLayout?.let { it.size.height + gap } ?: 0f)
    if (textBlock == 0f) return
    var textTop = coverTop + (coverSide - textBlock) / 2f
    titleLayout?.let { layout ->
        drawText(layout, topLeft = Offset(textX, textTop), color = Color.White)
        textTop += layout.size.height
    }
    artistLayout?.let { layout ->
        drawText(layout, topLeft = Offset(textX, textTop + gap), color = Color.White.copy(alpha = .70f))
    }
}

private fun DrawScope.drawCenteredLyricBlock(
    spec: ImageEditCardSpec,
    textMeasurer: TextMeasurer,
    margin: Float,
    width: Float,
    regionTop: Float,
    regionBottom: Float,
    align: TextAlign,
    scale: Float,
    maxFontSize: Float,
    minFontSize: Float,
    includeCaption: Boolean = true,
) {
    val availableWidth = width - margin * 2f
    val regionHeight = (regionBottom - regionTop).coerceAtLeast(0f)
    val captionLayout = if (includeCaption) measureCaption(spec, textMeasurer, availableWidth, width, align, scale) else null
    val captionGap = width * .022f
    val captionHeight = captionLayout?.let { it.size.height + captionGap } ?: 0f
    val lyrics = visibleLines(spec)
    val joined = lyrics.joinToString("\n")
    var fontSize = maxFontSize
    var layout = measureLyrics(textMeasurer, joined, fontSize, availableWidth, align)
    while (fontSize > minFontSize && layout.size.height > regionHeight - captionHeight) {
        fontSize = (fontSize - width * .0025f).coerceAtLeast(minFontSize)
        layout = measureLyrics(textMeasurer, joined, fontSize, availableWidth, align)
    }

    val blockHeight = layout.size.height + captionHeight
    val top = regionTop + ((regionHeight - blockHeight) / 2f).coerceAtLeast(0f)
    drawText(layout, topLeft = Offset(margin, top), color = Color.White)
    captionLayout?.let { caption ->
        drawText(
            textLayoutResult = caption,
            topLeft = Offset(margin, top + layout.size.height + captionGap),
            color = Color.White.copy(alpha = .74f),
        )
    }
}

private fun DrawScope.drawBigTitleFallback(
    spec: ImageEditCardSpec,
    textMeasurer: TextMeasurer,
    margin: Float,
    width: Float,
    regionTop: Float,
    regionBottom: Float,
    align: TextAlign,
    scale: Float,
) {
    if (!spec.showTitle && !spec.showArtist) return
    val availableWidth = width - margin * 2f
    val titleLayout =
        if (spec.showTitle) {
            textMeasurer.measureTextBlock(
                text = spec.title.ifBlank { spec.appName },
                fontSize = width * .058f * scale,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxWidth = availableWidth,
                maxLines = 3,
                align = align,
            )
        } else {
            null
        }
    val artistLayout =
        if (spec.showArtist && spec.artist.isNotBlank()) {
            textMeasurer.measureTextBlock(
                text = spec.artist,
                fontSize = width * .030f * scale,
                fontWeight = FontWeight.Normal,
                color = Color.White.copy(alpha = .72f),
                maxWidth = availableWidth,
                maxLines = 2,
                align = align,
            )
        } else {
            null
        }
    val gap = width * .022f
    val blockHeight = (titleLayout?.size?.height?.toFloat() ?: 0f) + (artistLayout?.let { it.size.height + gap } ?: 0f)
    val top = regionTop + ((regionBottom - regionTop - blockHeight) / 2f).coerceAtLeast(0f)
    titleLayout?.let { layout ->
        drawText(layout, topLeft = Offset(margin, top), color = Color.White)
    }
    artistLayout?.let { layout ->
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(margin, top + (titleLayout?.size?.height ?: 0) + gap),
            color = Color.White.copy(alpha = .72f),
        )
    }
}

private fun DrawScope.drawKaraokeTemplate(
    spec: ImageEditCardSpec,
    textMeasurer: TextMeasurer,
) {
    val width = size.width
    val height = size.height
    val margin = width * MARGIN_FRACTION
    val scale = spec.textSize.scale
    val align = spec.textAlignment.toTextAlign()

    val headerTop = height * .062f
    drawAppHeader(spec, textMeasurer, margin, headerTop, width * .048f, width, centered = false)

    val lines = visibleLines(spec)
    val regionTop = height * .225f
    val regionBottom = height * .665f
    if (lines.isEmpty()) {
        drawBigTitleFallback(spec, textMeasurer, margin, width, regionTop, regionBottom, align, scale)
        drawCaptionAt(spec, textMeasurer, margin, width, height * .842f, align, scale, .82f)
        return
    }
    drawKaraokeLines(spec, textMeasurer, margin, width, regionTop, regionBottom, align, scale)

    val titleY = height * .745f
    val artistY = height * .792f
    val captionY = height * .842f
    var drawn = false
    if (spec.showTitle) {
        val titleLayout =
            textMeasurer.measureTextBlock(
                text = spec.title.ifBlank { spec.appName },
                fontSize = width * .036f * scale,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxWidth = width - margin * 2f,
                maxLines = 1,
                align = align,
            )
        drawText(titleLayout, topLeft = Offset(margin, titleY), color = Color.White)
        drawn = true
    }
    if (spec.showArtist && spec.artist.isNotBlank()) {
        val artistLayout =
            textMeasurer.measureTextBlock(
                text = spec.artist,
                fontSize = width * .026f * scale,
                fontWeight = FontWeight.Normal,
                color = Color.White.copy(alpha = .72f),
                maxWidth = width - margin * 2f,
                maxLines = 1,
                align = align,
            )
        drawText(artistLayout, topLeft = Offset(margin, artistY), color = Color.White.copy(alpha = .72f))
        drawn = true
    }
    drawCaptionAt(spec, textMeasurer, margin, width, captionY, align, scale, if (drawn) .74f else .82f)
}

private fun DrawScope.drawKaraokeLines(
    spec: ImageEditCardSpec,
    textMeasurer: TextMeasurer,
    margin: Float,
    width: Float,
    regionTop: Float,
    regionBottom: Float,
    align: TextAlign,
    scale: Float,
) {
    val lines = visibleLines(spec)
    val availableWidth = width - margin * 2f
    val regionHeight = (regionBottom - regionTop).coerceAtLeast(0f)
    val lineHeightFactor = 1.38f
    var fontSize = width * .062f * scale
    val minFontSize = width * .028f
    while (fontSize > minFontSize && lines.size * fontSize * lineHeightFactor > regionHeight) {
        fontSize = (fontSize - width * .0025f).coerceAtLeast(minFontSize)
    }
    val lineHeight = fontSize * lineHeightFactor
    val blockHeight = lines.size * lineHeight
    val startY = regionTop + ((regionHeight - blockHeight) / 2f).coerceAtLeast(0f)
    val accent = accentColor(spec)
    val activeIndex = spec.karaokeLine.coerceIn(0, lines.lastIndex)
    val activeProgress = spec.karaokeProgress.coerceIn(0f, 1f)
    lines.forEachIndexed { index, line ->
        val active = index == activeIndex
        val layout =
            textMeasurer.measureTextBlock(
                text = line,
                fontSize = fontSize,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = if (active) accent else Color.White.copy(alpha = .82f),
                maxWidth = availableWidth,
                maxLines = 1,
                align = align,
            )
        val y = startY + index * lineHeight
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(margin, y),
            color = if (active) accent else Color.White.copy(alpha = .82f),
        )
        if (active && activeProgress > 0f) {
            val barWidth =
                minOf(
                    availableWidth * .30f,
                    layout.size.width
                        .toFloat()
                        .coerceAtLeast(width * .10f),
                ) * activeProgress
            val barX =
                when (spec.textAlignment) {
                    EditTextAlignment.Start -> margin
                    EditTextAlignment.Center -> margin + (availableWidth - barWidth) / 2f
                    EditTextAlignment.End -> margin + availableWidth - barWidth
                }
            drawRoundRect(
                color = accent,
                topLeft = Offset(barX, y + fontSize * 1.12f),
                size = Size(barWidth, width * .004f),
                cornerRadius = CornerRadius(width * .002f),
            )
        }
    }
}

private fun DrawScope.drawCoverLoopTemplate(
    spec: ImageEditCardSpec,
    textMeasurer: TextMeasurer,
) {
    val width = size.width
    val height = size.height
    val margin = width * MARGIN_FRACTION
    val scale = spec.textSize.scale
    val align = spec.textAlignment.toTextAlign()
    val square = spec.format == EditFormat.Square
    val portrait = spec.format == EditFormat.Portrait

    drawAppHeader(
        spec = spec,
        textMeasurer = textMeasurer,
        margin = margin,
        top = height * .055f,
        markSize = width * .044f,
        width = width,
        centered = true,
    )

    val centerY =
        height *
            if (square) {
                .36f
            } else if (portrait) {
                .38f
            } else {
                .40f
            }
    val radius =
        when {
            square -> minOf(width * .31f, height * .30f)
            portrait -> width * .30f
            else -> minOf(width * .31f, height * .30f)
        }
    drawCoverLoop(spec, width / 2f, centerY, radius)

    val lines = visibleLines(spec).take(3)
    val firstLineY =
        height *
            if (square) {
                .70f
            } else if (portrait) {
                .66f
            } else {
                .62f
            }
    val lineGap = height * .035f
    lines.forEachIndexed { index, line ->
        val layout =
            textMeasurer.measureTextBlock(
                text = line,
                fontSize = width * .030f * scale,
                fontWeight = FontWeight.Medium,
                color = if (index == 0) accentColor(spec) else Color.White.copy(alpha = .78f),
                maxWidth = width - margin * 2f,
                maxLines = 1,
                align = align,
            )
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(margin, firstLineY + index * lineGap),
            color = if (index == 0) accentColor(spec) else Color.White.copy(alpha = .78f),
        )
    }

    val titleY =
        height *
            if (square) {
                .825f
            } else if (portrait) {
                .77f
            } else {
                .752f
            }
    val artistY =
        height *
            if (square) {
                .862f
            } else if (portrait) {
                .81f
            } else {
                .798f
            }
    val captionY =
        height *
            if (square) {
                .908f
            } else if (portrait) {
                .855f
            } else {
                .845f
            }
    if (spec.showTitle) {
        val titleLayout =
            textMeasurer.measureTextBlock(
                text = spec.title.ifBlank { spec.appName },
                fontSize = width * .034f * scale,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxWidth = width - margin * 2f,
                maxLines = 1,
                align = align,
            )
        drawText(titleLayout, topLeft = Offset(margin, titleY), color = Color.White)
    }
    if (spec.showArtist && spec.artist.isNotBlank()) {
        val artistLayout =
            textMeasurer.measureTextBlock(
                text = spec.artist,
                fontSize = width * .025f * scale,
                fontWeight = FontWeight.Normal,
                color = Color.White.copy(alpha = .72f),
                maxWidth = width - margin * 2f,
                maxLines = 1,
                align = align,
            )
        drawText(artistLayout, topLeft = Offset(margin, artistY), color = Color.White.copy(alpha = .72f))
    }
    drawCaptionAt(spec, textMeasurer, margin, width, captionY, align, scale, .74f)
}

private fun DrawScope.drawCoverLoop(
    spec: ImageEditCardSpec,
    centerX: Float,
    centerY: Float,
    radius: Float,
) {
    val accent = accentColor(spec)
    val ringRadius = radius * 1.10f
    val segments = 30
    val segmentSweep = 360f / segments
    val gap = 4.4f
    val rotation = spec.coverLoopRotation
    for (index in 0 until segments) {
        drawArc(
            color = if (index % 2 == 0) accent.copy(alpha = .86f) else Color.White.copy(alpha = .20f),
            startAngle = index * segmentSweep + rotation,
            sweepAngle = segmentSweep - gap,
            useCenter = false,
            topLeft = Offset(centerX - ringRadius, centerY - ringRadius),
            size = Size(ringRadius * 2f, ringRadius * 2f),
            style = Stroke(width = size.width * .0045f, cap = StrokeCap.Round),
        )
    }
    drawCircle(
        color = Color.White.copy(alpha = .12f),
        radius = radius,
        center = Offset(centerX, centerY),
        style = Stroke(width = size.width * .0016f),
    )

    val coverPath =
        Path().apply {
            addOval(Rect(centerX - radius, centerY - radius, centerX + radius, centerY + radius))
        }
    clipPath(coverPath) {
        val cover = spec.cover
        if (cover != null) {
            val coverHalf = radius * spec.coverLoopZoom.coerceIn(1f, 1.2f)
            drawImageSquareFill(
                cover,
                centerX - coverHalf,
                centerY - coverHalf,
                coverHalf * 2f,
                FilterQuality.Medium,
            )
        } else {
            drawRect(
                color = Color.White.copy(alpha = .08f),
                topLeft = Offset(centerX - radius, centerY - radius),
                size = Size(radius * 2f, radius * 2f),
            )
            spec.appMark?.let { mark ->
                val markSide = radius * .7f
                drawImage(
                    image = mark,
                    dstOffset = IntOffset((centerX - markSide / 2f).roundToInt(), (centerY - markSide / 2f).roundToInt()),
                    dstSize = IntSize(markSide.roundToInt(), markSide.roundToInt()),
                    alpha = .45f,
                )
            }
        }
    }

    drawCircle(
        color = Color.Black.copy(alpha = .55f),
        radius = radius * .16f,
        center = Offset(centerX, centerY),
    )
    drawCircle(
        color = accent.copy(alpha = .85f),
        radius = radius * .16f,
        center = Offset(centerX, centerY),
        style = Stroke(width = size.width * .0022f),
    )
    drawCircle(
        color = Color.Black.copy(alpha = .82f),
        radius = radius * .035f,
        center = Offset(centerX, centerY),
    )
}

private fun DrawScope.drawMinimalTemplate(
    spec: ImageEditCardSpec,
    textMeasurer: TextMeasurer,
) {
    val width = size.width
    val height = size.height
    val margin = width * MARGIN_FRACTION
    val scale = spec.textSize.scale
    val align = spec.textAlignment.toTextAlign()

    val frameInset = width * .042f
    drawRect(
        color = Color.White.copy(alpha = .10f),
        topLeft = Offset(frameInset, frameInset),
        size = Size(width - frameInset * 2f, height - frameInset * 2f),
        style = Stroke(width = width * .0014f),
    )

    val appNameLayout =
        textMeasurer.measureTextBlock(
            text = spec.appName,
            fontSize = width * .022f,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = .66f),
            maxWidth = width - margin * 2f,
            maxLines = 1,
            align = TextAlign.Center,
            letterSpacing = width * .006f,
        )
    drawText(
        textLayoutResult = appNameLayout,
        topLeft = Offset(margin, height * .075f),
        color = Color.White.copy(alpha = .66f),
    )

    val lines = visibleLines(spec)
    val lyricsTop = height * .245f
    val lyricsBottom = height * .625f
    if (lines.isEmpty()) {
        drawBigTitleFallback(spec, textMeasurer, margin, width, lyricsTop, lyricsBottom, align, scale)
    } else {
        drawCenteredLyricBlock(
            spec = spec,
            textMeasurer = textMeasurer,
            margin = margin,
            width = width,
            regionTop = lyricsTop,
            regionBottom = lyricsBottom,
            align = align,
            scale = scale,
            maxFontSize = width * .050f * scale,
            minFontSize = width * .026f,
            includeCaption = false,
        )
    }

    val dividerY = height * .662f
    drawLine(
        color = Color.White.copy(alpha = .26f),
        start = Offset(width / 2f - width * .075f, dividerY),
        end = Offset(width / 2f + width * .075f, dividerY),
        strokeWidth = width * .0016f,
    )

    val captionY = height * .698f
    drawCaptionAt(spec, textMeasurer, margin, width, captionY, align, scale, .72f)

    if (lines.isNotEmpty()) {
        if (spec.showTitle) {
            val titleLayout =
                textMeasurer.measureTextBlock(
                    text = spec.title.ifBlank { spec.appName },
                    fontSize = width * .032f * scale,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxWidth = width - margin * 2f,
                    maxLines = 1,
                    align = align,
                )
            drawText(titleLayout, topLeft = Offset(margin, height * .802f), color = Color.White)
        }
        if (spec.showArtist && spec.artist.isNotBlank()) {
            val artistLayout =
                textMeasurer.measureTextBlock(
                    text = spec.artist,
                    fontSize = width * .024f * scale,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = .68f),
                    maxWidth = width - margin * 2f,
                    maxLines = 1,
                    align = align,
                )
            drawText(artistLayout, topLeft = Offset(margin, height * .842f), color = Color.White.copy(alpha = .68f))
        }
    }
}

private fun DrawScope.drawAppHeader(
    spec: ImageEditCardSpec,
    textMeasurer: TextMeasurer,
    margin: Float,
    top: Float,
    markSize: Float,
    width: Float,
    centered: Boolean,
) {
    if (spec.appName.isBlank()) return
    val nameLayout =
        textMeasurer.measureTextBlock(
            text = spec.appName,
            fontSize = width * .0245f,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = .74f),
            maxWidth = (width - margin * 2f).coerceAtLeast(1f),
            maxLines = 1,
            align = TextAlign.Start,
            letterSpacing = width * .0018f,
            fillWidth = false,
        )
    val gap = if (spec.appMark != null) width * .018f else 0f
    val contentWidth = (if (spec.appMark != null) markSize + gap else 0f) + nameLayout.size.width
    val startX = if (centered) (width - contentWidth) / 2f else margin
    var nameX = startX
    spec.appMark?.let { mark ->
        drawImage(
            image = mark,
            dstOffset = IntOffset(startX.roundToInt(), top.roundToInt()),
            dstSize = IntSize(markSize.roundToInt(), markSize.roundToInt()),
            alpha = .92f,
            filterQuality = FilterQuality.Medium,
        )
        nameX += markSize + gap
    }
    val y = top + (markSize - nameLayout.size.height) / 2f
    drawText(nameLayout, topLeft = Offset(nameX, y), color = Color.White.copy(alpha = .74f))
}

private fun DrawScope.drawCaptionAt(
    spec: ImageEditCardSpec,
    textMeasurer: TextMeasurer,
    margin: Float,
    width: Float,
    top: Float,
    align: TextAlign,
    scale: Float,
    alpha: Float,
) {
    val captionLayout = measureCaption(spec, textMeasurer, width - margin * 2f, width, align, scale) ?: return
    drawText(
        textLayoutResult = captionLayout,
        topLeft = Offset(margin, top),
        color = Color.White.copy(alpha = alpha),
    )
}

private fun measureCaption(
    spec: ImageEditCardSpec,
    textMeasurer: TextMeasurer,
    availableWidth: Float,
    width: Float,
    align: TextAlign,
    scale: Float,
): TextLayoutResult? {
    val caption = spec.caption.trim()
    if (caption.isEmpty()) return null
    return textMeasurer.measureTextBlock(
        text = caption,
        fontSize = width * .023f * scale,
        fontWeight = FontWeight.Normal,
        color = Color.White.copy(alpha = .74f),
        maxWidth = availableWidth,
        maxLines = 2,
        align = align,
    )
}

private fun DrawScope.drawRoundedCover(
    spec: ImageEditCardSpec,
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
            drawImageSquareFill(cover, x, y, side, FilterQuality.Medium)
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

private fun DrawScope.drawImageSquareFill(
    image: ImageBitmap,
    x: Float,
    y: Float,
    side: Float,
    filterQuality: FilterQuality,
) {
    val srcSide = minOf(image.width, image.height).coerceAtLeast(1)
    drawImage(
        image = image,
        srcOffset = IntOffset((image.width - srcSide) / 2, (image.height - srcSide) / 2),
        srcSize = IntSize(srcSide, srcSide),
        dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
        dstSize = IntSize(side.roundToInt(), side.roundToInt()),
        filterQuality = filterQuality,
    )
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

private fun measureLyrics(
    textMeasurer: TextMeasurer,
    text: String,
    fontSize: Float,
    maxWidth: Float,
    align: TextAlign,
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
                textAlign = align,
            ),
        overflow = TextOverflow.Ellipsis,
        maxLines = ImageEdit.MAX_LINES * 4,
        constraints =
            Constraints(
                minWidth = maxWidth.roundToInt().coerceAtLeast(1),
                maxWidth = maxWidth.roundToInt().coerceAtLeast(1),
            ),
    )

private fun TextMeasurer.measureTextBlock(
    text: String,
    fontSize: Float,
    fontWeight: FontWeight,
    color: Color,
    maxWidth: Float,
    maxLines: Int,
    align: TextAlign,
    letterSpacing: Float = 0f,
    fillWidth: Boolean = true,
): TextLayoutResult {
    val width = maxWidth.roundToInt().coerceAtLeast(1)
    return measure(
        text = text,
        style =
            TextStyle(
                color = color,
                fontFamily = FontFamily.SansSerif,
                fontWeight = fontWeight,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.22f).sp,
                letterSpacing = letterSpacing.sp,
                textAlign = align,
            ),
        overflow = TextOverflow.Ellipsis,
        maxLines = maxLines,
        constraints =
            if (fillWidth) {
                Constraints(minWidth = width, maxWidth = width)
            } else {
                Constraints(maxWidth = width)
            },
    )
}

private fun visibleLines(spec: ImageEditCardSpec): List<String> =
    spec.lines
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .take(ImageEdit.MAX_LINES)

private fun accentColor(spec: ImageEditCardSpec): Color {
    val base = spec.paletteColor?.let { Color(it) } ?: Color.White
    return lerp(base, Color.White, .48f)
}

private fun EditTextAlignment.toTextAlign(): TextAlign =
    when (this) {
        EditTextAlignment.Start -> TextAlign.Start
        EditTextAlignment.Center -> TextAlign.Center
        EditTextAlignment.End -> TextAlign.End
    }
