package com.ssilencce.ui.screen.player.aurora

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp

/**
 * True while the Aurora Now Playing chrome is drawn over an active Fullscreen background song
 * video; lets icons read the soft shadow treatment without threading the flag through every row.
 */
internal val LocalSongVideoBackdrop = compositionLocalOf { false }

/**
 * Layout role of the measured content block whose bounds anchor the video gradients.
 * Peek wraps its whole content in the compact column; portrait and landscape have a bottom/right
 * control column that can grow upward/half-width when extra info or quick access is enabled.
 */
internal enum class SongVideoScrimMode {
    Peek,
    Portrait,
    Landscape,
}

/**
 * Bounds of the player root and of the active control column, both in root-window coordinates.
 * The root draws the gradients in its own coordinates, so they stay attached to the actual
 * controls no matter how the layout shifts (Peek wrap height, extra info/quick access rows,
 * landscape half-width column, insets/navigation padding).
 */
internal class SongVideoScrimState {
    internal var rootBounds by mutableStateOf(Rect.Zero)
    internal var anchorBounds by mutableStateOf(Rect.Zero)
    internal var mode by mutableStateOf(SongVideoScrimMode.Portrait)
}

internal fun Modifier.songVideoScrimRoot(state: SongVideoScrimState): Modifier =
    onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInRoot()
        if (state.rootBounds != bounds) {
            state.rootBounds = bounds
        }
    }

internal fun Modifier.songVideoScrimAnchor(
    state: SongVideoScrimState,
    mode: SongVideoScrimMode,
): Modifier =
    onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInRoot()
        if (state.mode != mode) {
            state.mode = mode
        }
        if (state.anchorBounds != bounds) {
            state.anchorBounds = bounds
        }
    }

/**
 * Soft top/bottom/right video backdrop for Aurora (decision 3A): no uniform panel scrim. The top
 * status strip and the region behind the actual control column get strong bands; the video centre
 * stays transparent. Bands are anchored to the measured control column instead of fixed outer-Box
 * fractions, so Peek, portrait with extra info/quick access and landscape all keep the same
 * WCAG-AA white-frame contrast (muted #A5A5A5 needs black alpha >= 0.77; strong bands use 0.88+).
 */
internal fun Modifier.songVideoBackdrop(
    state: SongVideoScrimState,
    alpha: () -> Float = { 1f },
): Modifier =
    drawBehind {
        val multiplier = alpha()
        if (multiplier <= 0f) return@drawBehind
        val root = state.rootBounds
        val anchor = state.anchorBounds
        val mode = state.mode
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f || root.width <= 0f || root.height <= 0f || anchor.width <= 0f || anchor.height <= 0f) {
            return@drawBehind
        }
        val anchorLeft = (anchor.left - root.left).coerceIn(0f, width)
        val anchorTop = (anchor.top - root.top).coerceIn(0f, height)
        when (mode) {
            SongVideoScrimMode.Peek -> {
                drawPeekBackdrop(width, height, anchorTop, multiplier)
            }

            SongVideoScrimMode.Portrait -> {
                drawTopStrip(width, height, multiplier)
                drawPortraitBackdrop(width, height, anchorTop, multiplier)
            }

            SongVideoScrimMode.Landscape -> {
                drawTopStrip(width, height, multiplier)
                drawLandscapeBackdrop(width, height, anchorLeft, multiplier)
            }
        }
    }

/** Soft dark halo around player icons drawn over video (Compose layer elevation shadow). */
internal fun Modifier.songVideoIconShadow(enabled: Boolean = true): Modifier =
    if (!enabled) {
        this
    } else {
        graphicsLayer {
            shape = CircleShape
            clip = false
            shadowElevation = 6.dp.toPx()
            ambientShadowColor = Color.Black
            spotShadowColor = Color.Black
        }
    }

private fun DrawScope.drawTopStrip(
    width: Float,
    height: Float,
    alpha: Float,
) {
    val stripHeight = minOf(height, 128.dp.toPx())
    if (stripHeight <= 0f) return
    val brush =
        Brush.verticalGradient(
            0f to videoBlack(.88f * alpha),
            0.30f to videoBlack(.80f * alpha),
            1f to Color.Transparent,
            startY = 0f,
            endY = stripHeight,
        )
    drawRect(brush, topLeft = Offset.Zero, size = Size(width, stripHeight))
}

/** Peek wraps its whole chrome in the column; every row sits on the strong band. */
private fun DrawScope.drawPeekBackdrop(
    width: Float,
    height: Float,
    anchorTop: Float,
    alpha: Float,
) {
    val startY = anchorTop.coerceIn(0f, height)
    val bandHeight = height - startY
    if (bandHeight <= 0f) return
    val brush =
        Brush.verticalGradient(
            0f to videoBlack(.86f * alpha),
            0.35f to videoBlack(.89f * alpha),
            1f to videoBlack(.92f * alpha),
            startY = startY,
            endY = height,
        )
    drawRect(brush, topLeft = Offset(0f, startY), size = Size(width, bandHeight))
}

/**
 * Portrait/Plain bottom column: the bottom column is bottom-anchored and grows upward with extra
 * rows, so anchor a strong band at its measured top edge and keep a soft 40 dp fade above it.
 */
private fun DrawScope.drawPortraitBackdrop(
    width: Float,
    height: Float,
    anchorTop: Float,
    alpha: Float,
) {
    val fade = 40.dp.toPx().coerceAtMost(height)
    val solidY = anchorTop.coerceIn(0f, height)
    val startY = (solidY - fade).coerceAtLeast(0f)
    val span = (height - startY).coerceAtLeast(1f)
    val solidFraction = ((solidY - startY) / span).coerceIn(0f, 1f)
    val brush =
        if (solidFraction <= 0.001f) {
            Brush.verticalGradient(
                0f to videoBlack(.88f * alpha),
                1f to videoBlack(.94f * alpha),
                startY = startY,
                endY = height,
            )
        } else {
            Brush.verticalGradient(
                0f to Color.Transparent,
                solidFraction to videoBlack(.88f * alpha),
                1f to videoBlack(.94f * alpha),
                startY = startY,
                endY = height,
            )
        }
    drawRect(brush, topLeft = Offset(0f, startY), size = Size(width, height - startY))
}

/**
 * Landscape right control column: darken from a soft fade just before the measured column left
 * edge through the right edge, leaving the cover/half on the left and the centre clear.
 */
private fun DrawScope.drawLandscapeBackdrop(
    width: Float,
    height: Float,
    anchorLeft: Float,
    alpha: Float,
) {
    val fade = 40.dp.toPx().coerceAtMost(width)
    val solidX = anchorLeft.coerceIn(0f, width)
    val startX = (solidX - fade).coerceAtLeast(0f)
    val span = (width - startX).coerceAtLeast(1f)
    val solidFraction = ((solidX - startX) / span).coerceIn(0f, 1f)
    val brush =
        if (solidFraction <= 0.001f) {
            Brush.horizontalGradient(
                0f to videoBlack(.88f * alpha),
                1f to videoBlack(.94f * alpha),
                startX = startX,
                endX = width,
            )
        } else {
            Brush.horizontalGradient(
                0f to Color.Transparent,
                solidFraction to videoBlack(.88f * alpha),
                1f to videoBlack(.94f * alpha),
                startX = startX,
                endX = width,
            )
        }
    drawRect(brush, topLeft = Offset(startX, 0f), size = Size(width - startX, height))
}

private fun videoBlack(alpha: Float): Color = Color.Black.copy(alpha = alpha)
