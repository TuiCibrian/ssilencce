package com.ssilencce.ui.screen.player

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.palette.PaletteProcessor
import com.ssilencce.data.model.Song
import com.ssilencce.ui.component.compose.container.AuroraSheet
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import com.ssilencce.ui.screen.player.art.ArtworkStore
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import android.graphics.Color as AndroidColor

private const val MAX_SUGGESTED = 6
private val SWATCH_SIZE = 40.dp

/**
 * Background-color picker for the current song, presented as the Material 3 modal bottom sheet
 * required by the np-color brief (the run-7 centered floating-card contract only applies to the
 * repeat and shuffle modals). The content scrolls inside the sheet and uses the Aurora glass
 * surface when that appearance is active. Every selection is previewed live on the player through
 * [onPreview]; only [onApply] persists it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundColorSheet(
    song: Song,
    initialColor: Int?,
    onPreview: (Int?) -> Unit,
    onApply: (Int) -> Unit,
    onRestoreDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val aurora = Preferences.isAuroraAppearance
    val muted = if (aurora) AuroraDesign.secondary else MaterialTheme.colorScheme.onSurfaceVariant
    val eyedropperLabel = stringResource(R.string.background_color_pick_from_cover)
    val hueLabel = stringResource(R.string.background_color_hue)
    val saturationBrightnessLabel = stringResource(R.string.background_color_saturation_brightness)

    var coverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var suggested by remember { mutableStateOf(emptyList<Int>()) }
    val recent = remember { Preferences.recentBackgroundColors }

    LaunchedEffect(song.id) {
        coverBitmap = null
        suggested = emptyList()
        val bitmap = withContext(Dispatchers.IO) { ArtworkStore.loadArtwork(context, song) }
        coverBitmap = bitmap
        if (bitmap != null) {
            suggested = PaletteProcessor.getSuggestedColors(bitmap, MAX_SUGGESTED)
        }
    }

    val initialHsv =
        remember(initialColor) {
            FloatArray(3).also {
                AndroidColor.colorToHSV(initialColor ?: FALLBACK_COLOR, it)
            }
        }
    var hue by remember(initialColor) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialColor) { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember(initialColor) { mutableFloatStateOf(initialHsv[2]) }
    var hexText by remember(initialColor) { mutableStateOf(hexOf(initialColor ?: FALLBACK_COLOR)) }
    var previewEnabled by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var initialized by remember(initialColor) { mutableStateOf(initialColor != null) }

    val selectedColor =
        remember(hue, saturation, brightness) {
            AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness))
        }

    fun selectColor(
        color: Int,
        preview: Boolean = true,
    ) {
        val hsv = FloatArray(3).also { AndroidColor.colorToHSV(color, it) }
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2]
        hexText = hexOf(color)
        initialized = true
        if (preview) previewEnabled = true
    }

    LaunchedEffect(suggested) {
        if (!initialized) {
            suggested.firstOrNull()?.let { selectColor(it, preview = false) }
        }
    }

    LaunchedEffect(selectedColor, previewEnabled) {
        if (previewEnabled) onPreview(selectedColor)
    }

    AuroraSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.background_color_title),
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 4.dp, bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.background_color_description),
                style = MaterialTheme.typography.bodyMedium,
                color = muted,
            )

            Text(
                text = stringResource(R.string.background_color_suggested),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
            )
            if (suggested.isEmpty()) {
                Text(
                    text = stringResource(R.string.background_color_pick_from_cover),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    suggested.take(MAX_SUGGESTED).forEach { color ->
                        ColorSwatch(
                            color = color,
                            selected = (selectedColor and 0xFFFFFF) == (color and 0xFFFFFF),
                            onClick = { selectColor(color) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (recent.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.background_color_recent),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
                )
                recent.chunked(4).forEach { rowColors ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        rowColors.forEach { color ->
                            ColorSwatch(
                                color = color,
                                selected = (selectedColor and 0xFFFFFF) == (color and 0xFFFFFF),
                                onClick = { selectColor(color) },
                            )
                        }
                    }
                }
            }

            TextButton(
                onClick = { picking = !picking },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_colorize_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    stringResource(
                        if (picking) R.string.background_color_done_picking else R.string.background_color_pick_from_cover,
                    ),
                )
            }

            if (picking) {
                val bitmap = coverBitmap
                if (bitmap == null) {
                    Text(
                        text = stringResource(R.string.background_color_eyedropper_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                } else {
                    CoverEyedropper(
                        bitmap = bitmap,
                        onPick = { color -> selectColor(color) },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .semantics {
                                    contentDescription = eyedropperLabel
                                },
                    )
                    Text(
                        text = stringResource(R.string.background_color_eyedropper_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.background_color_hue),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
            )
            HueRing(
                hue = hue,
                onHueChange = {
                    hue = it
                    hexText =
                        hexOf(
                            AndroidColor.HSVToColor(
                                floatArrayOf(it, saturation, brightness),
                            ),
                        )
                    previewEnabled = true
                },
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .semantics { contentDescription = hueLabel },
            )

            Text(
                text = stringResource(R.string.background_color_saturation_brightness),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
            )
            SaturationBrightnessBox(
                hue = hue,
                saturation = saturation,
                brightness = brightness,
                onChange = { newSaturation, newBrightness ->
                    saturation = newSaturation
                    brightness = newBrightness
                    hexText =
                        hexOf(
                            AndroidColor.HSVToColor(
                                floatArrayOf(hue, newSaturation, newBrightness),
                            ),
                        )
                    previewEnabled = true
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .semantics { contentDescription = saturationBrightnessLabel },
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 16.dp),
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(selectedColor))
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                )
                Spacer(Modifier.size(12.dp))
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { input ->
                        val cleaned =
                            input
                                .uppercase(Locale.ROOT)
                                .filter { it.isDigit() || it in 'A'..'F' || it == '#' }
                                .take(7)
                        hexText = if (cleaned.startsWith("#")) cleaned else "#$cleaned"
                        if (hexText.length == 7) {
                            parseHex(hexText)?.let { selectColor(it) }
                        }
                    },
                    singleLine = true,
                    label = { Text(stringResource(R.string.background_color_hex)) },
                    placeholder = { Text(stringResource(R.string.background_color_hex_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().feedbackBottomChromeAnchor().padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        previewEnabled = false
                        onPreview(null)
                        onRestoreDefault()
                        onDismiss()
                    },
                ) {
                    Text(stringResource(R.string.background_color_restore_default))
                }
                Button(
                    onClick = {
                        Preferences.rememberBackgroundColor(selectedColor)
                        onApply(selectedColor)
                        onDismiss()
                    },
                ) {
                    Text(stringResource(R.string.background_color_apply))
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.size(SWATCH_SIZE),
) {
    val hex = hexOf(color)
    val label = stringResource(R.string.background_color_swatch, hex)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(Color(color))
            .border(
                width = if (selected) 3.dp else 1.dp,
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                shape = CircleShape,
            ).clickable(onClick = onClick)
            .semantics { contentDescription = label },
    )
}

@Composable
private fun HueRing(
    hue: Float,
    onHueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors =
        remember {
            (0..12).map { index ->
                Color(AndroidColor.HSVToColor(floatArrayOf((index * 30f) % 360f, 1f, 1f)))
            }
        }
    Canvas(
        modifier =
            modifier
                .size(184.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { position ->
                            onHueChange(hueFromPosition(position, size.width, size.height))
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            onHueChange(hueFromPosition(change.position, size.width, size.height))
                        },
                    )
                }.pointerInput(Unit) {
                    detectTapGestures { position ->
                        onHueChange(hueFromPosition(position, size.width, size.height))
                    }
                },
    ) {
        val stroke = 18.dp.toPx()
        val radius = (size.minDimension - stroke) / 2f
        drawCircle(
            brush = Brush.sweepGradient(colors),
            radius = radius,
            style = Stroke(stroke),
        )
        val radians = Math.toRadians(hue.toDouble())
        val thumb =
            Offset(
                center.x + cos(radians).toFloat() * radius,
                center.y + sin(radians).toFloat() * radius,
            )
        drawCircle(Color.White, radius = stroke * .58f, center = thumb)
        drawCircle(
            color = Color.Black.copy(alpha = .35f),
            radius = stroke * .58f,
            center = thumb,
            style = Stroke(1.dp.toPx()),
        )
    }
}

@Composable
private fun SaturationBrightnessBox(
    hue: Float,
    saturation: Float,
    brightness: Float,
    onChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hueColor = remember(hue) { Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f))) }
    Canvas(
        modifier =
            modifier
                .pointerInput(hue) {
                    detectDragGestures(
                        onDragStart = { position ->
                            onChange(
                                (position.x / size.width).coerceIn(0f, 1f),
                                (1f - position.y / size.height).coerceIn(0f, 1f),
                            )
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            onChange(
                                (change.position.x / size.width).coerceIn(0f, 1f),
                                (1f - change.position.y / size.height).coerceIn(0f, 1f),
                            )
                        },
                    )
                }.pointerInput(hue) {
                    detectTapGestures { position ->
                        onChange(
                            (position.x / size.width).coerceIn(0f, 1f),
                            (1f - position.y / size.height).coerceIn(0f, 1f),
                        )
                    }
                },
    ) {
        drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val thumb =
            Offset(
                x = saturation * size.width,
                y = (1f - brightness) * size.height,
            )
        drawCircle(Color.White, radius = 7.dp.toPx(), center = thumb, style = Stroke(2.dp.toPx()))
        drawCircle(
            color = Color.Black.copy(alpha = .4f),
            radius = 8.5.dp.toPx(),
            center = thumb,
            style = Stroke(1.dp.toPx()),
        )
    }
}

/**
 * Cover image with a draggable loupe. The pixel under the finger is reported continuously so the
 * player previews it live.
 */
@Composable
private fun CoverEyedropper(
    bitmap: Bitmap,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    var pointer by remember(bitmap) { mutableStateOf<Offset?>(null) }
    var sampledColor by remember(bitmap) { mutableStateOf<Int?>(null) }

    fun sample(
        position: Offset,
        width: Float,
        height: Float,
    ): Int {
        val scale = max(width / bitmap.width, height / bitmap.height)
        val drawWidth = bitmap.width * scale
        val drawHeight = bitmap.height * scale
        val left = (width - drawWidth) / 2f
        val top = (height - drawHeight) / 2f
        val x = ((position.x - left) / scale).toInt().coerceIn(0, bitmap.width - 1)
        val y = ((position.y - top) / scale).toInt().coerceIn(0, bitmap.height - 1)
        return bitmap.getPixel(x, y)
    }

    Canvas(
        modifier =
            modifier
                .pointerInput(bitmap) {
                    detectDragGestures(
                        onDragStart = { position ->
                            pointer = position
                            sampledColor = sample(position, size.width.toFloat(), size.height.toFloat())
                            sampledColor?.let(onPick)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            pointer = change.position
                            sampledColor = sample(change.position, size.width.toFloat(), size.height.toFloat())
                            sampledColor?.let(onPick)
                        },
                    )
                }.pointerInput(bitmap) {
                    detectTapGestures { position ->
                        pointer = position
                        sampledColor = sample(position, size.width.toFloat(), size.height.toFloat())
                        sampledColor?.let(onPick)
                    }
                },
    ) {
        val scale = max(size.width / image.width, size.height / image.height)
        val drawWidth = image.width * scale
        val drawHeight = image.height * scale
        val left = (size.width - drawWidth) / 2f
        val top = (size.height - drawHeight) / 2f
        drawImage(
            image = image,
            dstOffset = IntOffset(left.toInt(), top.toInt()),
            dstSize = IntSize(drawWidth.toInt(), drawHeight.toInt()),
        )

        val currentPointer = pointer
        if (currentPointer != null) {
            val radius = 34.dp.toPx()
            val center =
                Offset(
                    x = currentPointer.x.coerceIn(radius, size.width - radius),
                    y = (currentPointer.y - radius * 1.15f).coerceIn(radius, size.height - radius),
                )
            val sourceRadius = 18f
            val sourceScale = max(size.width / image.width, size.height / image.height)
            val sourceLeft = (size.width - image.width * sourceScale) / 2f
            val sourceTop = (size.height - image.height * sourceScale) / 2f
            val sourceX =
                ((currentPointer.x - sourceLeft) / sourceScale)
                    .coerceIn(0f, (image.width - sourceRadius * 2).coerceAtLeast(0f))
            val sourceY =
                ((currentPointer.y - sourceTop) / sourceScale)
                    .coerceIn(0f, (image.height - sourceRadius * 2).coerceAtLeast(0f))
            val clip =
                Path().apply {
                    addOval(
                        Rect(
                            offset = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2, radius * 2),
                        ),
                    )
                }
            clipPath(clip) {
                drawImage(
                    image = image,
                    srcOffset = IntOffset(sourceX.toInt(), sourceY.toInt()),
                    srcSize =
                        IntSize(
                            (sourceRadius * 2).toInt().coerceAtMost(image.width),
                            (sourceRadius * 2).toInt().coerceAtMost(image.height),
                        ),
                    dstOffset = IntOffset((center.x - radius).toInt(), (center.y - radius).toInt()),
                    dstSize = IntSize((radius * 2).toInt(), (radius * 2).toInt()),
                )
            }
            drawCircle(Color.White, radius = radius, center = center, style = Stroke(3.dp.toPx()))
            drawCircle(
                color = Color.Black.copy(alpha = .35f),
                radius = radius + 2.dp.toPx(),
                center = center,
                style = Stroke(1.dp.toPx()),
            )
            sampledColor?.let { color ->
                drawCircle(
                    color = Color(color),
                    radius = 10.dp.toPx(),
                    center = Offset(center.x + radius * .72f, center.y + radius * .72f),
                )
                drawCircle(
                    color = Color.White,
                    radius = 10.dp.toPx(),
                    center = Offset(center.x + radius * .72f, center.y + radius * .72f),
                    style = Stroke(2.dp.toPx()),
                )
            }
        }
    }
}

private fun hueFromPosition(
    position: Offset,
    width: Int,
    height: Int,
): Float {
    val dx = position.x - width / 2f
    val dy = position.y - height / 2f
    val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    return (angle + 360f) % 360f
}

private fun hexOf(color: Int): String = String.format(Locale.ROOT, "#%06X", 0xFFFFFF and color)

private fun parseHex(text: String): Int? {
    val value = text.removePrefix("#")
    if (value.length != 6) return null
    if (value.any { it !in '0'..'9' && it !in 'A'..'F' && it !in 'a'..'f' }) return null
    return (0xFF000000.toInt()) or value.toInt(16)
}

private const val FALLBACK_COLOR = 0xFF1E1E1E.toInt()
