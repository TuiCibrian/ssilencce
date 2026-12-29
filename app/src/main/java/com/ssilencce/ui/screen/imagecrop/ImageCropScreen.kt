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

package com.ssilencce.ui.screen.imagecrop

import android.graphics.Bitmap
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Shared full-screen crop/adjust editor. Pinch zooms and pans inside the crop frame, the aspect
 * chips switch the frame, and the 48 dp control rows (plus preview accessibility custom actions)
 * expose every transform without requiring gestures. The draft transforms and saving flag use
 * saveable state, so a configuration change or process recreation restores the edit and resumes
 * an in-flight export.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ImageCropScreen(
    sourceUri: Uri,
    spec: ImageCropSpec,
    onDone: (File) -> Unit,
    onCancel: () -> Unit,
    onLoadFailed: () -> Unit,
    onError: (Int) -> Unit,
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val currentOnDone by rememberUpdatedState(onDone)
    val currentOnCancel by rememberUpdatedState(onCancel)
    val currentOnLoadFailed by rememberUpdatedState(onLoadFailed)
    val currentOnError by rememberUpdatedState(onError)
    val workingMax = remember(spec.maxDimension) { maxOf(spec.maxDimension, 1024).coerceAtMost(2048) }

    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    LaunchedEffect(sourceUri, workingMax) {
        loadFailed = false
        bitmap = null
        val decoded =
            withContext(Dispatchers.IO) {
                ImageCropProcessor.decodeBounded(appContext, sourceUri, workingMax)
            }
        if (decoded == null) {
            loadFailed = true
        } else {
            bitmap = decoded
        }
    }
    LaunchedEffect(loadFailed) {
        if (loadFailed) {
            currentOnLoadFailed()
        }
    }

    var zoom by rememberSaveable { mutableStateOf(1f) }
    var panX by rememberSaveable { mutableStateOf(0f) }
    var panY by rememberSaveable { mutableStateOf(0f) }
    var rotation by rememberSaveable { mutableStateOf(0) }
    var aspectName by rememberSaveable { mutableStateOf(spec.defaultAspect.name) }
    var saving by rememberSaveable { mutableStateOf(false) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    val bitmapPaint =
        remember {
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply { isAntiAlias = true }
        }
    val aspect = ImageCropAspect.entries.firstOrNull { it.name == aspectName } ?: spec.defaultAspect
    val rotNorm = ((rotation % 4) + 4) % 4
    val safeZoom = zoom.takeIf { it.isFinite() }?.coerceIn(ImageCropGeometry.MIN_ZOOM, ImageCropGeometry.MAX_ZOOM) ?: 1f
    val currentBitmap = bitmap
    val cropAspect =
        currentBitmap?.let { bmp -> cropAspectFor(bmp, aspect, rotNorm) }
            ?: aspect.ratio(0, 0)
    val (currentMaxPanX, currentMaxPanY) =
        currentBitmap?.let { bmp ->
            ImageCropGeometry.maxPanNormalized(bmp.width, bmp.height, rotNorm, cropAspect, safeZoom)
        } ?: (0f to 0f)
    val canZoomIn = safeZoom < ImageCropGeometry.MAX_ZOOM - 0.001f
    val canZoomOut = safeZoom > ImageCropGeometry.MIN_ZOOM + 0.001f
    val canPanLeft = currentMaxPanX > 1e-4f && panX > -currentMaxPanX + 1e-4f
    val canPanRight = currentMaxPanX > 1e-4f && panX < currentMaxPanX - 1e-4f
    val canPanUp = currentMaxPanY > 1e-4f && panY > -currentMaxPanY + 1e-4f
    val canPanDown = currentMaxPanY > 1e-4f && panY < currentMaxPanY - 1e-4f

    val title = stringResource(R.string.image_crop_title)
    val cancelLabel = stringResource(R.string.action_cancel)
    val doneLabel = stringResource(R.string.action_done)
    val hint = stringResource(R.string.image_crop_hint)
    val previewLabel = stringResource(R.string.image_crop_preview)
    val zoomInLabel = stringResource(R.string.image_crop_zoom_in)
    val zoomOutLabel = stringResource(R.string.image_crop_zoom_out)
    val panLeftLabel = stringResource(R.string.image_crop_pan_left)
    val panRightLabel = stringResource(R.string.image_crop_pan_right)
    val panUpLabel = stringResource(R.string.image_crop_pan_up)
    val panDownLabel = stringResource(R.string.image_crop_pan_down)
    val rotateLabel = stringResource(R.string.image_crop_rotate)
    val resetLabel = stringResource(R.string.image_crop_reset)
    val zoomLabel = stringResource(R.string.image_crop_zoom_label, safeZoom)
    val stateText = stringResource(R.string.image_crop_state, safeZoom, rotNorm * 90)
    val aspectLabels =
        mapOf(
            ImageCropAspect.Free to stringResource(R.string.image_crop_aspect_free),
            ImageCropAspect.Square to stringResource(R.string.image_crop_aspect_square),
            ImageCropAspect.Ratio4x5 to stringResource(R.string.image_crop_aspect_4_5),
            ImageCropAspect.Ratio16x9 to stringResource(R.string.image_crop_aspect_16_9),
        )

    fun applyImageGesture(
        centroidXNorm: Float,
        centroidYNorm: Float,
        panDxNorm: Float,
        panDyNorm: Float,
        zoomFactor: Float,
    ) {
        if (saving) return
        val bmp = bitmap ?: return
        val rot = ((rotation % 4) + 4) % 4
        val selected = ImageCropAspect.entries.firstOrNull { it.name == aspectName } ?: spec.defaultAspect
        val crop = cropAspectFor(bmp, selected, rot)
        val oldZoom = zoom.takeIf { it.isFinite() }?.coerceIn(ImageCropGeometry.MIN_ZOOM, ImageCropGeometry.MAX_ZOOM) ?: 1f
        val newZoom = (oldZoom * zoomFactor).coerceIn(ImageCropGeometry.MIN_ZOOM, ImageCropGeometry.MAX_ZOOM)
        val ratio = newZoom / oldZoom
        val newPanX = centroidXNorm - (centroidXNorm - panX) * ratio + panDxNorm
        val newPanY = centroidYNorm - (centroidYNorm - panY) * ratio + panDyNorm
        val (maxX, maxY) =
            ImageCropGeometry.maxPanNormalized(bmp.width, bmp.height, rot, crop, newZoom)
        zoom = newZoom
        panX = newPanX.coerceIn(-maxX, maxX)
        panY = newPanY.coerceIn(-maxY, maxY)
    }

    fun zoomBy(factor: Float) {
        applyImageGesture(0f, 0f, 0f, 0f, factor)
    }

    fun panBy(
        dxNorm: Float,
        dyNorm: Float,
    ) {
        if (saving) return
        val bmp = bitmap ?: return
        val rot = ((rotation % 4) + 4) % 4
        val selected = ImageCropAspect.entries.firstOrNull { it.name == aspectName } ?: spec.defaultAspect
        val crop = cropAspectFor(bmp, selected, rot)
        val currentZoom = zoom.takeIf { it.isFinite() }?.coerceIn(ImageCropGeometry.MIN_ZOOM, ImageCropGeometry.MAX_ZOOM) ?: 1f
        val (maxX, maxY) =
            ImageCropGeometry.maxPanNormalized(bmp.width, bmp.height, rot, crop, currentZoom)
        panX = (panX + dxNorm).coerceIn(-maxX, maxX)
        panY = (panY + dyNorm).coerceIn(-maxY, maxY)
    }

    fun rotate90() {
        if (saving || bitmap == null) return
        rotation = (rotation + 1) % 4
        panX = 0f
        panY = 0f
    }

    fun selectAspect(next: ImageCropAspect) {
        if (saving) return
        aspectName = next.name
        panX = 0f
        panY = 0f
    }

    fun resetTransform() {
        if (saving) return
        zoom = 1f
        panX = 0f
        panY = 0f
        rotation = 0
        aspectName = spec.defaultAspect.name
    }

    val bmpForSave = currentBitmap
    LaunchedEffect(saving, bmpForSave) {
        val bmp = bmpForSave ?: return@LaunchedEffect
        if (!saving) return@LaunchedEffect
        val rot = ((rotation % 4) + 4) % 4
        val selected = ImageCropAspect.entries.firstOrNull { it.name == aspectName } ?: spec.defaultAspect
        val crop = cropAspectFor(bmp, selected, rot)
        val exported =
            withContext(Dispatchers.IO) {
                ImageCropProcessor.export(
                    context = appContext,
                    bitmap = bmp,
                    rotationQuarterTurns = rot,
                    zoom = zoom.takeIf { it.isFinite() }?.coerceIn(ImageCropGeometry.MIN_ZOOM, ImageCropGeometry.MAX_ZOOM) ?: 1f,
                    panX = panX,
                    panY = panY,
                    cropAspect = crop,
                    maxDimension = spec.maxDimension,
                    maxBytes = spec.maxBytes,
                )
            }
        if (exported != null) {
            currentOnDone(exported)
        } else {
            saving = false
            currentOnError(R.string.image_crop_save_failed)
        }
    }

    BackHandler(enabled = saving) {}

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { if (!saving) currentOnCancel() },
                    enabled = !saving,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(cancelLabel, style = MaterialTheme.typography.labelLarge)
                }
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { if (!saving && bitmap != null) saving = true },
                    enabled = !saving && bitmap != null,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(doneLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
            BoxWithConstraints(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = currentBitmap
                if (bmp == null) {
                    CircularProgressIndicator(color = Color.White)
                } else {
                    val cropAspect = cropAspectFor(bmp, aspect, rotNorm)
                    val maxW = maxWidth
                    val maxH = maxHeight
                    val (cropWidthDp, cropHeightDp) =
                        if (maxW / maxH > cropAspect) {
                            (maxH * cropAspect) to maxH
                        } else {
                            maxW to (maxW / cropAspect)
                        }
                    val previewShape =
                        if (spec.circularPreview) CircleShape else RoundedCornerShape(6.dp)
                    Box(
                        modifier =
                            Modifier
                                .size(
                                    cropWidthDp.coerceAtLeast(1.dp),
                                    cropHeightDp.coerceAtLeast(1.dp),
                                ).clip(previewShape)
                                .background(Color.Black)
                                .border(1.dp, Color.White.copy(alpha = .4f), previewShape)
                                .onSizeChanged { previewSize = it }
                                .semantics {
                                    contentDescription = previewLabel
                                    stateDescription = stateText
                                    liveRegion = LiveRegionMode.Polite
                                    customActions =
                                        listOf(
                                            CustomAccessibilityAction(zoomInLabel) {
                                                zoomBy(ZOOM_STEP)
                                                true
                                            },
                                            CustomAccessibilityAction(zoomOutLabel) {
                                                zoomBy(1f / ZOOM_STEP)
                                                true
                                            },
                                            CustomAccessibilityAction(panLeftLabel) {
                                                panBy(-PAN_STEP, 0f)
                                                true
                                            },
                                            CustomAccessibilityAction(panRightLabel) {
                                                panBy(PAN_STEP, 0f)
                                                true
                                            },
                                            CustomAccessibilityAction(panUpLabel) {
                                                panBy(0f, -PAN_STEP)
                                                true
                                            },
                                            CustomAccessibilityAction(panDownLabel) {
                                                panBy(0f, PAN_STEP)
                                                true
                                            },
                                            CustomAccessibilityAction(rotateLabel) {
                                                rotate90()
                                                true
                                            },
                                            CustomAccessibilityAction(resetLabel) {
                                                resetTransform()
                                                true
                                            },
                                        )
                                }.pointerInput(previewSize, saving, bmp) {
                                    if (previewSize.width <= 0 || previewSize.height <= 0) return@pointerInput
                                    val width = previewSize.width.toFloat()
                                    val height = previewSize.height.toFloat()
                                    val center = Offset(width / 2f, height / 2f)
                                    var lastTapUptime = 0L
                                    var lastTapPosition = Offset.Zero
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()
                                        val downUptime = down.uptimeMillis
                                        var lastUptime = downUptime
                                        var moved = false
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pressed = event.changes.filter { it.pressed }
                                            if (pressed.isEmpty()) {
                                                lastUptime = event.changes.firstOrNull()?.uptimeMillis ?: lastUptime
                                                break
                                            }
                                            lastUptime = pressed.first().uptimeMillis
                                            if (pressed.size >= 2) {
                                                val first = pressed[0]
                                                val second = pressed[1]
                                                val prevCentroid =
                                                    Offset(
                                                        (first.previousPosition.x + second.previousPosition.x) / 2f,
                                                        (first.previousPosition.y + second.previousPosition.y) / 2f,
                                                    )
                                                val centroid =
                                                    Offset(
                                                        (first.position.x + second.position.x) / 2f,
                                                        (first.position.y + second.position.y) / 2f,
                                                    )
                                                val prevDistance =
                                                    (first.previousPosition - second.previousPosition).getDistance()
                                                val distance = (first.position - second.position).getDistance()
                                                val zoomFactor =
                                                    if (prevDistance > 0.5f && distance > 0.5f) {
                                                        distance / prevDistance
                                                    } else {
                                                        1f
                                                    }
                                                val pan = centroid - prevCentroid
                                                if (zoomFactor != 1f || pan.x != 0f || pan.y != 0f) {
                                                    applyImageGesture(
                                                        (centroid.x - center.x) / width,
                                                        (centroid.y - center.y) / height,
                                                        pan.x / width,
                                                        pan.y / height,
                                                        zoomFactor,
                                                    )
                                                    moved = true
                                                }
                                                event.changes.forEach { it.consume() }
                                            } else {
                                                val change = pressed[0]
                                                val pan = change.position - change.previousPosition
                                                if (pan.x != 0f || pan.y != 0f) {
                                                    applyImageGesture(
                                                        (change.position.x - center.x) / width,
                                                        (change.position.y - center.y) / height,
                                                        pan.x / width,
                                                        pan.y / height,
                                                        1f,
                                                    )
                                                    if (pan.getDistance() > viewConfiguration.touchSlop) moved = true
                                                    change.consume()
                                                }
                                            }
                                        }
                                        if (!moved && lastUptime - downUptime <= DOUBLE_TAP_TIMEOUT_MS) {
                                            val slop = viewConfiguration.touchSlop * 2f
                                            if (lastTapUptime > 0L &&
                                                downUptime - lastTapUptime <= DOUBLE_TAP_TIMEOUT_MS &&
                                                (down.position - lastTapPosition).getDistance() <= slop
                                            ) {
                                                resetTransform()
                                                lastTapUptime = 0L
                                            } else {
                                                lastTapUptime = lastUptime
                                                lastTapPosition = down.position
                                            }
                                        } else {
                                            lastTapUptime = 0L
                                        }
                                    }
                                },
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val drawWidth = size.width
                            val drawHeight = size.height
                            if (drawWidth <= 0f || drawHeight <= 0f) return@Canvas
                            val rot = ((rotation % 4) + 4) % 4
                            val currentZoom =
                                zoom
                                    .takeIf { it.isFinite() }
                                    ?.coerceIn(ImageCropGeometry.MIN_ZOOM, ImageCropGeometry.MAX_ZOOM) ?: 1f
                            val rotatedWidth = if (rot % 2 == 0) bmp.width.toFloat() else bmp.height.toFloat()
                            val rotatedHeight = if (rot % 2 == 0) bmp.height.toFloat() else bmp.width.toFloat()
                            val baseScale = maxOf(drawWidth / rotatedWidth, drawHeight / rotatedHeight)
                            val drawScale = baseScale * currentZoom
                            val panPxX = panX * drawWidth
                            val panPxY = panY * drawHeight
                            val nativeCanvas = drawContext.canvas.nativeCanvas
                            nativeCanvas.save()
                            nativeCanvas.translate(drawWidth / 2f + panPxX, drawHeight / 2f + panPxY)
                            nativeCanvas.scale(drawScale, drawScale)
                            nativeCanvas.rotate(rot * 90f)
                            nativeCanvas.drawBitmap(bmp, -bmp.width / 2f, -bmp.height / 2f, bitmapPaint)
                            nativeCanvas.restore()
                        }
                    }
                }
            }
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .feedbackBottomChromeAnchor()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ImageCropAspect.entries.forEach { preset ->
                        FilterChip(
                            selected = preset == aspect,
                            onClick = { selectAspect(preset) },
                            enabled = !saving && currentBitmap != null,
                            label = { Text(aspectLabels.getValue(preset)) },
                            colors =
                                FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = .12f),
                                    labelColor = Color.White,
                                    selectedContainerColor = Color.White,
                                    selectedLabelColor = Color.Black,
                                    disabledContainerColor = Color.White.copy(alpha = .06f),
                                    disabledLabelColor = Color.White.copy(alpha = .38f),
                                    disabledSelectedContainerColor = Color.White.copy(alpha = .4f),
                                ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Text(
                    text = zoomLabel,
                    color = Color.White.copy(alpha = .82f),
                    style = MaterialTheme.typography.labelMedium,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    AdjustControlButton(
                        iconRes = R.drawable.ic_remove_24dp,
                        contentDescription = zoomOutLabel,
                        enabled = !saving && canZoomOut,
                        onClick = { zoomBy(1f / ZOOM_STEP) },
                    )
                    AdjustControlButton(
                        iconRes = R.drawable.ic_add_24dp,
                        contentDescription = zoomInLabel,
                        enabled = !saving && canZoomIn,
                        onClick = { zoomBy(ZOOM_STEP) },
                    )
                    AdjustControlButton(
                        iconRes = R.drawable.ic_sync_24dp,
                        contentDescription = rotateLabel,
                        enabled = !saving && currentBitmap != null,
                        onClick = { rotate90() },
                    )
                    AdjustControlButton(
                        iconRes = R.drawable.ic_restart_alt_24dp,
                        contentDescription = resetLabel,
                        enabled = !saving && currentBitmap != null,
                        onClick = { resetTransform() },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    AdjustControlButton(
                        iconRes = R.drawable.ic_arrow_forward_24dp,
                        contentDescription = panLeftLabel,
                        enabled = !saving && canPanLeft,
                        rotation = 180f,
                        onClick = { panBy(-PAN_STEP, 0f) },
                    )
                    AdjustControlButton(
                        iconRes = R.drawable.ic_keyboard_arrow_up_24dp,
                        contentDescription = panUpLabel,
                        enabled = !saving && canPanUp,
                        onClick = { panBy(0f, -PAN_STEP) },
                    )
                    AdjustControlButton(
                        iconRes = R.drawable.ic_keyboard_arrow_down_24dp,
                        contentDescription = panDownLabel,
                        enabled = !saving && canPanDown,
                        onClick = { panBy(0f, PAN_STEP) },
                    )
                    AdjustControlButton(
                        iconRes = R.drawable.ic_arrow_forward_24dp,
                        contentDescription = panRightLabel,
                        enabled = !saving && canPanRight,
                        onClick = { panBy(PAN_STEP, 0f) },
                    )
                }
                Text(
                    text = hint,
                    color = Color.White.copy(alpha = .72f),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun cropAspectFor(
    bitmap: Bitmap,
    aspect: ImageCropAspect,
    rotationQuarterTurns: Int,
): Float {
    val (orientedWidth, orientedHeight) =
        ImageCropGeometry.orientedSize(bitmap.width, bitmap.height, rotationQuarterTurns)
    return aspect.ratio(orientedWidth, orientedHeight).takeIf { it.isFinite() && it > 0f } ?: 1f
}

@Composable
private fun AdjustControlButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    rotation: Float = 0f,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.38f),
            modifier =
                if (rotation == 0f) {
                    Modifier.size(24.dp)
                } else {
                    Modifier.size(24.dp).rotate(rotation)
                },
        )
    }
}

private const val DOUBLE_TAP_TIMEOUT_MS = 300L
private const val ZOOM_STEP = 1.25f
private const val PAN_STEP = 0.1f
