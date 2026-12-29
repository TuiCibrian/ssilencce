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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import com.ssilencce.core.model.profile.RecapPageContent
import kotlin.math.roundToInt

/** Localized labels of the profile card, resolved by the Compose caller. */
data class ProfileShareCardLabels(
    val hours: String,
    val streak: String,
    val topSong: String,
    val topArtist: String,
    val topArtists: String,
    val noData: String,
) {
    companion object {
        val Empty = ProfileShareCardLabels("", "", "", "", "", "")
    }
}

/** Everything the 4:5 profile card needs. Images and text are prepared off the main thread. */
data class ProfileShareCardSpec(
    val name: String,
    val monogram: String,
    val bio: String,
    val hoursValue: String,
    val streakValue: String,
    val topSongTitle: String,
    val topSongArtist: String,
    val topArtist: String,
    val topArtists: List<String>,
    val avatar: ImageBitmap?,
    val appName: String,
    val labels: ProfileShareCardLabels,
    val topArtistImage: ImageBitmap? = null,
    val topArtistImages: List<ImageBitmap?> = emptyList(),
)

/**
 * Draws the shareable profile card at the current [DrawScope] size (1080 x 1350 for sharing and
 * a scaled preview). Measurements are fractions of the width, so the same code renders both.
 */
fun DrawScope.drawProfileShareCard(
    spec: ProfileShareCardSpec,
    textMeasurer: TextMeasurer,
) {
    val width = size.width
    val height = size.height
    if (width <= 0f || height <= 0f) return
    drawStoryBackdrop(width, height)

    val margin = width * .078f
    val avatarSide = width * .165f
    val avatarTop = height * .085f
    drawAvatar(spec, textMeasurer, margin, avatarTop, avatarSide)

    val textX = margin + avatarSide + width * .038f
    val textWidth = (width - margin - textX).coerceAtLeast(1f)
    val nameLayout =
        textMeasurer.measureStoryText(
            text = spec.name.ifBlank { spec.appName },
            fontSize = width * .056f,
            fontWeight = FontWeight.SemiBold,
            maxWidth = textWidth,
            maxLines = 2,
        )
    val bioLayout =
        spec.bio.takeIf { it.isNotBlank() }?.let {
            textMeasurer.measureStoryText(
                text = it,
                fontSize = width * .0225f,
                fontWeight = FontWeight.Normal,
                maxWidth = textWidth,
                maxLines = 2,
                color = Color.White.copy(alpha = .68f),
            )
        }
    val nameTop = avatarTop + (avatarSide - nameLayout.size.height - (bioLayout?.let { it.size.height + width * .012f } ?: 0f)) / 2f
    drawText(nameLayout, topLeft = Offset(textX, nameTop), color = Color.White)
    bioLayout?.let { bio ->
        drawText(
            textLayoutResult = bio,
            topLeft = Offset(textX, nameTop + nameLayout.size.height + width * .012f),
            color = Color.White.copy(alpha = .68f),
        )
    }

    val statsTop = avatarTop + avatarSide + height * .045f
    val statGap = width * .025f
    val statWidth = (width - margin * 2f - statGap) / 2f
    drawStatPanel(
        textMeasurer = textMeasurer,
        x = margin,
        y = statsTop,
        width = statWidth,
        label = spec.labels.hours,
        value = spec.hoursValue,
    )
    drawStatPanel(
        textMeasurer = textMeasurer,
        x = margin + statWidth + statGap,
        y = statsTop,
        width = statWidth,
        label = spec.labels.streak,
        value = spec.streakValue,
    )

    val dividerY = statsTop + height * .135f
    drawLine(
        color = Color.White.copy(alpha = .16f),
        start = Offset(margin, dividerY),
        end = Offset(width - margin, dividerY),
        strokeWidth = width * .0016f,
    )

    var cursorY = dividerY + height * .05f
    cursorY =
        drawInfoBlock(
            textMeasurer = textMeasurer,
            margin = margin,
            top = cursorY,
            width = width,
            label = spec.labels.topSong,
            title = spec.topSongTitle.ifBlank { spec.labels.noData },
            subtitle = spec.topSongArtist,
        )
    cursorY =
        drawInfoBlock(
            textMeasurer = textMeasurer,
            margin = margin,
            top = cursorY + height * .028f,
            width = width,
            label = spec.labels.topArtist,
            title = spec.topArtist.ifBlank { spec.labels.noData },
            subtitle = null,
            image = spec.topArtistImage,
            showImageSlot = true,
        )

    val artistsTop = cursorY + height * .035f
    textMeasurer
        .measureStoryText(
            text = spec.labels.topArtists,
            fontSize = width * .0225f,
            fontWeight = FontWeight.Medium,
            maxWidth = width - margin * 2f,
            maxLines = 1,
            letterSpacing = width * .002f,
            color = Color.White.copy(alpha = .55f),
        ).let { label ->
            drawText(label, topLeft = Offset(margin, artistsTop), color = Color.White.copy(alpha = .55f))
        }
    val topArtists = spec.topArtists.take(3)
    val artistAvatarSide = width * .040f
    val artistRowHeight = width * .060f
    var artistY = artistsTop + height * .035f
    topArtists.forEachIndexed { index, artist ->
        val centerY = artistY + artistRowHeight / 2f
        val rank =
            textMeasurer.measureStoryText(
                text = "${index + 1}",
                fontSize = width * .026f,
                fontWeight = FontWeight.SemiBold,
                maxWidth = width * .05f,
                maxLines = 1,
                color = Color.White.copy(alpha = .45f),
            )
        drawText(rank, topLeft = Offset(margin, centerY - rank.size.height / 2f), color = Color.White.copy(alpha = .45f))
        val avatarX = margin + width * .042f
        drawCircleImageOrPlaceholder(
            textMeasurer = textMeasurer,
            image = spec.topArtistImages.getOrNull(index),
            fallbackText = artist,
            x = avatarX,
            y = centerY - artistAvatarSide / 2f,
            side = artistAvatarSide,
        )
        val artistTextX = avatarX + artistAvatarSide + width * .014f
        val artistLayout =
            textMeasurer.measureStoryText(
                text = artist,
                fontSize = width * .030f,
                fontWeight = FontWeight.Medium,
                maxWidth = (width - margin - artistTextX).coerceAtLeast(width * .18f),
                maxLines = 1,
                align = TextAlign.Start,
            )
        drawText(artistLayout, topLeft = Offset(artistTextX, centerY - artistLayout.size.height / 2f), color = Color.White)
        artistY += artistRowHeight
    }

    val footerY = height - height * .055f
    val footerLayout =
        textMeasurer.measureStoryText(
            text = spec.appName,
            fontSize = width * .021f,
            fontWeight = FontWeight.Medium,
            maxWidth = width - margin * 2f,
            maxLines = 1,
            letterSpacing = width * .0016f,
            color = Color.White.copy(alpha = .55f),
        )
    drawText(footerLayout, topLeft = Offset(margin, footerY), color = Color.White.copy(alpha = .55f))
}

/**
 * One recap story page. The same spec renders the full-screen reader, the exported PNG and the
 * image-editor Recap template. [covers] maps album ids to pre-loaded cover bitmaps.
 */
data class ProfileRecapPageSpec(
    val content: RecapPageContent,
    val appName: String,
    val covers: Map<Long, ImageBitmap> = emptyMap(),
    val artistImages: Map<String, ImageBitmap> = emptyMap(),
)

fun DrawScope.drawProfileRecapPage(
    spec: ProfileRecapPageSpec,
    textMeasurer: TextMeasurer,
) {
    val width = size.width
    val height = size.height
    if (width <= 0f || height <= 0f) return
    drawStoryBackdrop(width, height)

    val margin = width * .09f
    val contentWidth = width - margin * 2f
    val appLayout =
        textMeasurer.measureStoryText(
            text = spec.appName,
            fontSize = width * .021f,
            fontWeight = FontWeight.Medium,
            maxWidth = contentWidth,
            maxLines = 1,
            letterSpacing = width * .0018f,
            color = Color.White.copy(alpha = .55f),
        )
    drawText(appLayout, topLeft = Offset(margin, height * .055f), color = Color.White.copy(alpha = .55f))
    val pageLayout =
        textMeasurer.measureStoryText(
            text = spec.content.pageLabel,
            fontSize = width * .020f,
            fontWeight = FontWeight.Medium,
            maxWidth = contentWidth,
            maxLines = 1,
            color = Color.White.copy(alpha = .45f),
        )
    drawText(
        pageLayout,
        topLeft = Offset(width - margin - pageLayout.size.width, height * .055f),
        color = Color.White.copy(alpha = .45f),
    )

    if (spec.content.rows.isEmpty()) {
        drawRecapTextPage(spec, textMeasurer, width, height, margin, contentWidth)
    } else {
        drawRecapListPage(spec, textMeasurer, width, height, margin, contentWidth)
    }
}

private fun DrawScope.drawRecapTextPage(
    spec: ProfileRecapPageSpec,
    textMeasurer: TextMeasurer,
    width: Float,
    height: Float,
    margin: Float,
    contentWidth: Float,
) {
    val content = spec.content
    val eyebrowLayout =
        textMeasurer.measureStoryText(
            text = content.eyebrow.uppercase(),
            fontSize = width * .023f,
            fontWeight = FontWeight.SemiBold,
            maxWidth = contentWidth,
            maxLines = 2,
            letterSpacing = width * .0045f,
            color = Color.White.copy(alpha = .62f),
        )
    val eyebrowTop = height * .19f
    drawCentered(eyebrowLayout, width, eyebrowTop, Color.White.copy(alpha = .62f))

    val regionTop = eyebrowTop + eyebrowLayout.size.height + height * .055f
    val regionBottom = height * .73f
    val headlineMax = width * .14f
    val headlineMin = width * .05f
    val headline =
        textMeasurer.measureFitting(
            text = content.headline,
            maxWidth = contentWidth,
            maxHeight = (regionBottom - regionTop) * .66f,
            maxFontSize = headlineMax,
            minFontSize = headlineMin,
            fontWeight = FontWeight.Bold,
            maxLines = 4,
        )
    val bodyLayout =
        content.body.takeIf { it.isNotBlank() }?.let {
            textMeasurer.measureStoryText(
                text = it,
                fontSize = width * .034f,
                fontWeight = FontWeight.Normal,
                maxWidth = contentWidth,
                maxLines = 5,
                color = Color.White.copy(alpha = .82f),
                lineHeightFactor = 1.35f,
            )
        }
    val detailLayout =
        content.detail?.takeIf { it.isNotBlank() }?.let {
            textMeasurer.measureStoryText(
                text = it,
                fontSize = width * .027f,
                fontWeight = FontWeight.Medium,
                maxWidth = contentWidth,
                maxLines = 3,
                color = Color.White.copy(alpha = .56f),
                lineHeightFactor = 1.3f,
            )
        }
    val gap = height * .028f
    val blockHeight =
        headline.size.height +
            (bodyLayout?.let { it.size.height + gap } ?: 0f) +
            (detailLayout?.let { it.size.height + gap * .6f } ?: 0f)
    var y = regionTop + ((regionBottom - regionTop - blockHeight) / 2f).coerceAtLeast(0f)
    drawCentered(headline, width, y, Color.White)
    y += headline.size.height
    bodyLayout?.let {
        y += gap
        drawCentered(it, width, y, Color.White.copy(alpha = .82f))
        y += it.size.height
    }
    detailLayout?.let {
        y += gap * .6f
        drawCentered(it, width, y, Color.White.copy(alpha = .56f))
    }
}

/**
 * List page: a small eyebrow, the period as the headline and up to five cover rows with title,
 * subtitle and a right-aligned play count.
 */
private fun DrawScope.drawRecapListPage(
    spec: ProfileRecapPageSpec,
    textMeasurer: TextMeasurer,
    width: Float,
    height: Float,
    margin: Float,
    contentWidth: Float,
) {
    val content = spec.content
    val eyebrowLayout =
        textMeasurer.measureStoryText(
            text = content.eyebrow.uppercase(),
            fontSize = width * .023f,
            fontWeight = FontWeight.SemiBold,
            maxWidth = contentWidth,
            maxLines = 2,
            letterSpacing = width * .0045f,
            color = Color.White.copy(alpha = .62f),
        )
    val eyebrowTop = height * .135f
    drawCentered(eyebrowLayout, width, eyebrowTop, Color.White.copy(alpha = .62f))

    val headlineTop = eyebrowTop + eyebrowLayout.size.height + height * .022f
    val headline =
        textMeasurer.measureFitting(
            text = content.headline,
            maxWidth = contentWidth,
            maxHeight = height * .13f,
            maxFontSize = width * .072f,
            minFontSize = width * .044f,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
        )
    drawCentered(headline, width, headlineTop, Color.White)
    var cursor = headlineTop + headline.size.height
    if (content.body.isNotBlank()) {
        val bodyLayout =
            textMeasurer.measureStoryText(
                text = content.body,
                fontSize = width * .029f,
                fontWeight = FontWeight.Normal,
                maxWidth = contentWidth,
                maxLines = 2,
                color = Color.White.copy(alpha = .78f),
            )
        cursor += height * .016f
        drawCentered(bodyLayout, width, cursor, Color.White.copy(alpha = .78f))
        cursor += bodyLayout.size.height
    }

    val rows = content.rows.take(RECAP_LIST_ROWS)
    val rowsTop = cursor + height * .04f
    val rowsBottom = height * .86f
    val rowHeight =
        ((rowsBottom - rowsTop) / rows.size)
            .coerceAtLeast(height * .06f)
            .coerceAtMost(height * .115f)
    val coverSide = minOf(rowHeight * .66f, width * .09f)
    rows.forEachIndexed { index, row ->
        val rowTop = rowsTop + index * rowHeight
        val centerY = rowTop + rowHeight / 2f
        val artistRef = row.artistImage
        val coverAlbumId = row.coverAlbumId?.takeIf { it > 0L }
        val hasImageSlot = artistRef != null || coverAlbumId != null
        if (hasImageSlot) {
            val image =
                if (artistRef != null) {
                    if (artistRef.name.isBlank()) null else spec.artistImages[profileArtistImageKey(artistRef.name)]
                } else {
                    coverAlbumId?.let { spec.covers[it] }
                }
            drawRecapRowCover(
                image = image,
                x = margin,
                y = centerY - coverSide / 2f,
                side = coverSide,
                circular = artistRef != null,
            )
        }
        val textX = if (hasImageSlot) margin + coverSide + width * .03f else margin
        val captionLayout =
            row.caption?.takeIf { it.isNotBlank() }?.let { caption ->
                textMeasurer.measureStoryText(
                    text = caption,
                    fontSize = width * .023f,
                    fontWeight = FontWeight.Medium,
                    maxWidth = width * .26f,
                    maxLines = 1,
                    color = Color.White.copy(alpha = .55f),
                    align = TextAlign.End,
                )
            }
        val captionWidth = captionLayout?.size?.width?.toFloat() ?: 0f
        val textMax =
            (width - margin - textX - captionWidth - (if (captionLayout != null) width * .02f else 0f))
                .coerceAtLeast(width * .18f)
        val titleLayout =
            textMeasurer.measureStoryText(
                text = row.title,
                fontSize = width * .034f,
                fontWeight = FontWeight.SemiBold,
                maxWidth = textMax,
                maxLines = 1,
                color = Color.White,
                align = TextAlign.Start,
            )
        val subtitleLayout =
            row.subtitle?.takeIf { it.isNotBlank() }?.let { subtitle ->
                textMeasurer.measureStoryText(
                    text = subtitle,
                    fontSize = width * .025f,
                    fontWeight = FontWeight.Normal,
                    maxWidth = textMax,
                    maxLines = 1,
                    color = Color.White.copy(alpha = .68f),
                    align = TextAlign.Start,
                )
            }
        val subtitleGap = width * .006f
        val blockHeight = titleLayout.size.height + (subtitleLayout?.let { it.size.height + subtitleGap } ?: 0f)
        var y = centerY - blockHeight / 2f
        drawText(titleLayout, topLeft = Offset(textX, y), color = Color.White)
        y += titleLayout.size.height
        subtitleLayout?.let { subtitle ->
            drawText(
                textLayoutResult = subtitle,
                topLeft = Offset(textX, y + subtitleGap),
                color = Color.White.copy(alpha = .68f),
            )
        }
        captionLayout?.let { caption ->
            drawText(
                textLayoutResult = caption,
                topLeft = Offset(width - margin - caption.size.width, centerY - caption.size.height / 2f),
                color = Color.White.copy(alpha = .55f),
            )
        }
    }
}

private fun DrawScope.drawRecapRowCover(
    image: ImageBitmap?,
    x: Float,
    y: Float,
    side: Float,
    circular: Boolean = false,
) {
    val path =
        Path().apply {
            if (circular) {
                addOval(Rect(x, y, x + side, y + side))
            } else {
                addRoundRect(
                    RoundRect(
                        rect = Rect(x, y, x + side, y + side),
                        cornerRadius = CornerRadius(side * .16f),
                    ),
                )
            }
        }
    clipPath(path) {
        if (image != null) {
            drawCroppedImage(image, x, y, side)
        } else {
            drawRect(
                color = Color.White.copy(alpha = .08f),
                topLeft = Offset(x, y),
                size = Size(side, side),
            )
            drawCircle(
                color = Color.White.copy(alpha = .18f),
                radius = side * .11f,
                center = Offset(x + side / 2f, y + side * .44f),
            )
            drawRect(
                color = Color.White.copy(alpha = .18f),
                topLeft = Offset(x + side * .58f, y + side * .22f),
                size = Size(side * .05f, side * .28f),
            )
        }
    }
}

private fun DrawScope.drawCroppedImage(
    image: ImageBitmap,
    x: Float,
    y: Float,
    side: Float,
) {
    val srcSide = minOf(image.width, image.height).coerceAtLeast(1)
    drawImage(
        image = image,
        srcOffset = IntOffset((image.width - srcSide) / 2, (image.height - srcSide) / 2),
        srcSize = IntSize(srcSide, srcSide),
        dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
        dstSize = IntSize(side.roundToInt(), side.roundToInt()),
        filterQuality = FilterQuality.Medium,
    )
}

private fun DrawScope.drawCircleImageOrPlaceholder(
    textMeasurer: TextMeasurer,
    image: ImageBitmap?,
    fallbackText: String,
    x: Float,
    y: Float,
    side: Float,
) {
    val path =
        Path().apply {
            addOval(Rect(x, y, x + side, y + side))
        }
    clipPath(path) {
        if (image != null) {
            drawCroppedImage(image, x, y, side)
        } else {
            drawRect(
                color = Color.White.copy(alpha = .10f),
                topLeft = Offset(x, y),
                size = Size(side, side),
            )
        }
    }
    if (image == null) {
        val letter = fallbackText.trim().firstOrNull()?.uppercase() ?: return
        val layout =
            textMeasurer.measureStoryText(
                text = letter,
                fontSize = side * .42f,
                fontWeight = FontWeight.SemiBold,
                maxWidth = side,
                maxLines = 1,
                color = Color.White.copy(alpha = .82f),
            )
        drawText(
            layout,
            topLeft = Offset(x + (side - layout.size.width) / 2f, y + (side - layout.size.height) / 2f),
            color = Color.White.copy(alpha = .82f),
        )
    }
}

private const val RECAP_LIST_ROWS = 5

private fun DrawScope.drawStoryBackdrop(
    width: Float,
    height: Float,
) {
    drawRect(Brush.verticalGradient(listOf(DARK_STORY_TOP, DARK_STORY_BOTTOM)))
    drawRect(
        Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = .10f), Color.Transparent),
            center = Offset(width * .85f, height * .06f),
            radius = width * .9f,
        ),
    )
    drawRect(
        Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = .05f), Color.Transparent),
            center = Offset(width * .08f, height * .92f),
            radius = width * .8f,
        ),
    )
}

private fun DrawScope.drawAvatar(
    spec: ProfileShareCardSpec,
    textMeasurer: TextMeasurer,
    x: Float,
    y: Float,
    side: Float,
) {
    val path =
        Path().apply {
            addOval(Rect(x, y, x + side, y + side))
        }
    clipPath(path) {
        val avatar = spec.avatar
        if (avatar != null) {
            val srcSide = minOf(avatar.width, avatar.height).coerceAtLeast(1)
            drawImage(
                image = avatar,
                srcOffset = IntOffset((avatar.width - srcSide) / 2, (avatar.height - srcSide) / 2),
                srcSize = IntSize(srcSide, srcSide),
                dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
                dstSize = IntSize(side.roundToInt(), side.roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
        } else {
            drawRect(color = Color.White.copy(alpha = .10f), topLeft = Offset(x, y), size = Size(side, side))
        }
    }
    if (spec.avatar == null) {
        val monogram =
            textMeasurer.measureStoryText(
                text = spec.monogram,
                fontSize = side * .40f,
                fontWeight = FontWeight.SemiBold,
                maxWidth = side,
                maxLines = 1,
                color = Color.White.copy(alpha = .82f),
            )
        drawText(
            monogram,
            topLeft =
                Offset(
                    x + (side - monogram.size.width) / 2f,
                    y + (side - monogram.size.height) / 2f,
                ),
            color = Color.White.copy(alpha = .82f),
        )
    }
}

private fun DrawScope.drawStatPanel(
    textMeasurer: TextMeasurer,
    x: Float,
    y: Float,
    width: Float,
    label: String,
    value: String,
) {
    val panelHeight = width * .36f
    val path =
        Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(x, y, x + width, y + panelHeight),
                    cornerRadius = CornerRadius(width * .09f),
                ),
            )
        }
    drawPath(path, color = Color.White.copy(alpha = .075f))
    drawPath(
        path,
        color = Color.White.copy(alpha = .10f),
        style = Stroke(width = 1.5f),
    )
    val labelLayout =
        textMeasurer.measureStoryText(
            text = label.uppercase(),
            fontSize = width * .050f,
            fontWeight = FontWeight.Medium,
            maxWidth = width * .86f,
            maxLines = 1,
            letterSpacing = width * .003f,
            color = Color.White.copy(alpha = .55f),
        )
    val valueLayout =
        textMeasurer.measureStoryText(
            text = value,
            fontSize = width * .095f,
            fontWeight = FontWeight.SemiBold,
            maxWidth = width * .86f,
            maxLines = 1,
        )
    val contentHeight = labelLayout.size.height + valueLayout.size.height + width * .025f
    val top = y + (panelHeight - contentHeight) / 2f
    drawText(labelLayout, topLeft = Offset(x + width * .07f, top), color = Color.White.copy(alpha = .55f))
    drawText(
        valueLayout,
        topLeft = Offset(x + width * .07f, top + labelLayout.size.height + width * .025f),
        color = Color.White,
    )
}

private fun DrawScope.drawInfoBlock(
    textMeasurer: TextMeasurer,
    margin: Float,
    top: Float,
    width: Float,
    label: String,
    title: String,
    subtitle: String?,
    image: ImageBitmap? = null,
    showImageSlot: Boolean = false,
): Float {
    val labelLayout =
        textMeasurer.measureStoryText(
            text = label.uppercase(),
            fontSize = width * .020f,
            fontWeight = FontWeight.Medium,
            maxWidth = width - margin * 2f,
            maxLines = 1,
            letterSpacing = width * .003f,
            color = Color.White.copy(alpha = .50f),
        )
    var y = top
    drawText(labelLayout, topLeft = Offset(margin, y), color = Color.White.copy(alpha = .50f))
    y += labelLayout.size.height + width * .012f
    if (showImageSlot) {
        val side = width * .075f
        drawCircleImageOrPlaceholder(
            textMeasurer = textMeasurer,
            image = image,
            fallbackText = title,
            x = margin,
            y = y,
            side = side,
        )
        val textX = margin + side + width * .022f
        val textMax = (width - margin - textX).coerceAtLeast(width * .18f)
        val titleLayout =
            textMeasurer.measureStoryText(
                text = title,
                fontSize = width * .036f,
                fontWeight = FontWeight.SemiBold,
                maxWidth = textMax,
                maxLines = 1,
                align = TextAlign.Start,
            )
        if (subtitle.isNullOrBlank()) {
            drawText(
                titleLayout,
                topLeft = Offset(textX, y + (side - titleLayout.size.height) / 2f),
                color = Color.White,
            )
            return y + side
        }
        val subtitleLayout =
            textMeasurer.measureStoryText(
                text = subtitle,
                fontSize = width * .025f,
                fontWeight = FontWeight.Normal,
                maxWidth = textMax,
                maxLines = 1,
                color = Color.White.copy(alpha = .62f),
                align = TextAlign.Start,
            )
        val blockHeight = titleLayout.size.height + width * .008f + subtitleLayout.size.height
        var textY = y + (side - blockHeight) / 2f
        drawText(titleLayout, topLeft = Offset(textX, textY), color = Color.White)
        textY += titleLayout.size.height + width * .008f
        drawText(subtitleLayout, topLeft = Offset(textX, textY), color = Color.White.copy(alpha = .62f))
        return y + side
    }
    val titleLayout =
        textMeasurer.measureStoryText(
            text = title,
            fontSize = width * .036f,
            fontWeight = FontWeight.SemiBold,
            maxWidth = width - margin * 2f,
            maxLines = 1,
        )
    drawText(titleLayout, topLeft = Offset(margin, y), color = Color.White)
    y += titleLayout.size.height
    if (!subtitle.isNullOrBlank()) {
        val subtitleLayout =
            textMeasurer.measureStoryText(
                text = subtitle,
                fontSize = width * .025f,
                fontWeight = FontWeight.Normal,
                maxWidth = width - margin * 2f,
                maxLines = 1,
                color = Color.White.copy(alpha = .62f),
            )
        y += width * .008f
        drawText(subtitleLayout, topLeft = Offset(margin, y), color = Color.White.copy(alpha = .62f))
        y += subtitleLayout.size.height
    }
    return y
}

private fun DrawScope.drawCentered(
    layout: TextLayoutResult,
    width: Float,
    top: Float,
    color: Color,
) {
    drawText(
        textLayoutResult = layout,
        topLeft = Offset((width - layout.size.width) / 2f, top),
        color = color,
    )
}

private fun TextMeasurer.measureStoryText(
    text: String,
    fontSize: Float,
    fontWeight: FontWeight,
    maxWidth: Float,
    maxLines: Int,
    color: Color = Color.White,
    lineHeightFactor: Float = 1.2f,
    letterSpacing: Float = 0f,
    align: TextAlign = TextAlign.Center,
): TextLayoutResult =
    measure(
        text = text,
        style =
            TextStyle(
                color = color,
                fontFamily = FontFamily.SansSerif,
                fontWeight = fontWeight,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * lineHeightFactor).sp,
                letterSpacing = letterSpacing.sp,
                textAlign = align,
            ),
        overflow = TextOverflow.Ellipsis,
        maxLines = maxLines,
        constraints = Constraints(maxWidth = maxWidth.roundToInt().coerceAtLeast(1)),
    )

private fun TextMeasurer.measureFitting(
    text: String,
    maxWidth: Float,
    maxHeight: Float,
    maxFontSize: Float,
    minFontSize: Float,
    fontWeight: FontWeight,
    maxLines: Int,
): TextLayoutResult {
    val step = maxWidth * .004f
    var fontSize = maxFontSize
    var layout =
        measureStoryText(
            text = text,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxWidth = maxWidth,
            maxLines = maxLines,
        )
    while (fontSize > minFontSize && layout.size.height > maxHeight) {
        fontSize = (fontSize - step).coerceAtLeast(minFontSize)
        layout =
            measureStoryText(
                text = text,
                fontSize = fontSize,
                fontWeight = fontWeight,
                maxWidth = maxWidth,
                maxLines = maxLines,
            )
    }
    return layout
}

private val DARK_STORY_TOP = Color(0xFF1A171F)
private val DARK_STORY_BOTTOM = Color(0xFF07060A)
