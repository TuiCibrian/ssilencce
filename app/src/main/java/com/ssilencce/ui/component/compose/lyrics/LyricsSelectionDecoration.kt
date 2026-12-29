package com.ssilencce.ui.component.compose.lyrics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.ssilencce.util.Preferences

private val SELECTION_CORNER_RADIUS = 14.dp
private const val SELECTION_FILL_ALPHA = .14f
private const val SELECTION_BORDER_ALPHA = .22f

/**
 * Accent used by the lyric line highlight. Aurora derives its Material primary from the configured
 * accent, so it is used directly to keep the highlight consistent with the current line. Outside
 * Aurora the player theme replaces the primary with the cover palette, so the user accent is read
 * directly; white keeps the original look when no custom accent is configured.
 */
@Composable
internal fun rememberLyricsSelectionColor(): Color {
    if (Preferences.isAuroraAppearance) {
        return MaterialTheme.colorScheme.primary
    }
    val accent = Preferences.accentColor
    return remember(accent) { if (accent != 0) Color(accent) else Color.White }
}

/**
 * Soft rounded fill plus a 1 dp inner border that fades in and out with the selected state. The
 * draw happens behind the line content, so the text layout and scroll position stay untouched.
 */
@Composable
internal fun Modifier.lyricsSelectionHighlight(
    selected: Boolean,
    color: Color,
): Modifier {
    val progress =
        animateFloatAsState(
            targetValue = if (selected) 1f else 0f,
            animationSpec = tween(durationMillis = 220),
            label = "lyricsLineSelection",
        )
    return drawBehind {
        val alpha = progress.value
        if (alpha <= 0f) return@drawBehind
        val horizontalInset = 6.dp.toPx()
        val verticalInset = 2.dp.toPx()
        val strokeWidth = 1.dp.toPx()
        val cornerRadius = CornerRadius(SELECTION_CORNER_RADIUS.toPx())
        val width = (size.width - horizontalInset * 2).coerceAtLeast(0f)
        val height = (size.height - verticalInset * 2).coerceAtLeast(0f)
        if (width <= 0f || height <= 0f) return@drawBehind
        drawRoundRect(
            color = color.copy(alpha = SELECTION_FILL_ALPHA * alpha),
            topLeft = Offset(horizontalInset, verticalInset),
            size = Size(width, height),
            cornerRadius = cornerRadius,
        )
        drawRoundRect(
            color = color.copy(alpha = SELECTION_BORDER_ALPHA * alpha),
            topLeft = Offset(horizontalInset + strokeWidth / 2, verticalInset + strokeWidth / 2),
            size =
                Size(
                    (width - strokeWidth).coerceAtLeast(0f),
                    (height - strokeWidth).coerceAtLeast(0f),
                ),
            cornerRadius = cornerRadius,
            style = Stroke(width = strokeWidth),
        )
    }
}
