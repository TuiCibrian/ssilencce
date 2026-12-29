package com.ssilencce.ui.screen.player.video

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.ssilencce.R
import com.ssilencce.core.model.video.SongVideoDisplayMode
import com.ssilencce.core.model.video.SongVideoTransform
import com.ssilencce.core.model.video.maxPanPx
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import com.ssilencce.ui.component.views.SongVideoView
import java.io.File
import kotlin.math.roundToInt

/**
 * Full-screen crop/scale picker. The preview uses the target mode's aspect ratio (the Now Playing
 * panel for Fullscreen background, the cover bounds for In cover). Pinch zooms 1x..4x, dragging
 * pans inside the covered bounds, double-tap resets, Done persists and Cancel discards.
 *
 * The same draft transform is also reachable without pointer gestures through accessible zoom/pan
 * buttons, preview custom actions and a live zoom/pan state description.
 */
@Composable
internal fun SongVideoCropScreen(
    file: File,
    displayMode: SongVideoDisplayMode,
    initialTransform: SongVideoTransform,
    aspectRatio: Float,
    onDone: (SongVideoTransform) -> Unit,
    onCancel: () -> Unit,
) {
    val cleanInitial = initialTransform.sanitized()
    var scale by rememberSaveable { mutableStateOf(cleanInitial.scale) }
    var offsetX by rememberSaveable { mutableStateOf(cleanInitial.offsetX) }
    var offsetY by rememberSaveable { mutableStateOf(cleanInitial.offsetY) }
    val mediaAspect = aspectRatio.takeIf { it.isFinite() && it > 0f } ?: 1f
    val aspectState = remember { mutableStateOf<Float?>(null) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    val currentTransform = SongVideoTransform(scale, offsetX, offsetY).sanitized()
    val title = stringResource(R.string.action_song_video_adjust)
    val modeLabel =
        stringResource(
            if (displayMode == SongVideoDisplayMode.FullscreenBackground) {
                R.string.song_video_display_mode_fullscreen
            } else {
                R.string.song_video_display_mode_in_cover
            },
        )
    val hint = stringResource(R.string.song_video_adjust_hint)
    val zoomLabel = stringResource(R.string.song_video_adjust_zoom, currentTransform.scale)
    val cancelLabel = stringResource(R.string.action_cancel)
    val doneLabel = stringResource(R.string.action_done)
    val resetLabel = stringResource(R.string.reset_action)
    val previewLabel = stringResource(R.string.song_video_adjust_preview)
    val zoomInLabel = stringResource(R.string.song_video_adjust_zoom_in)
    val zoomOutLabel = stringResource(R.string.song_video_adjust_zoom_out)
    val panLeftLabel = stringResource(R.string.song_video_adjust_pan_left)
    val panRightLabel = stringResource(R.string.song_video_adjust_pan_right)
    val panUpLabel = stringResource(R.string.song_video_adjust_pan_up)
    val panDownLabel = stringResource(R.string.song_video_adjust_pan_down)
    val stateText =
        stringResource(
            R.string.song_video_adjust_state,
            currentTransform.scale,
            (currentTransform.offsetX * 100f).roundToInt(),
            (currentTransform.offsetY * 100f).roundToInt(),
        )
    val previewShape = RoundedCornerShape(if (displayMode == SongVideoDisplayMode.InCover) 22.dp else 0.dp)
    val previewAspect = aspectState.value ?: mediaAspect

    fun panMaxFor(s: Float): Pair<Float, Float> {
        if (previewSize.width <= 0 || previewSize.height <= 0) return 0f to 0f
        return SongVideoTransform(s, 0f, 0f)
            .maxPanPx(previewSize.width.toFloat(), previewSize.height.toFloat(), previewAspect)
    }

    fun applyGesture(
        centroid: Offset,
        panDelta: Offset,
        zoom: Float,
    ) {
        if (previewSize.width <= 0 || previewSize.height <= 0) return
        val oldScale = scale.coerceIn(SongVideoTransform.MIN_SCALE, SongVideoTransform.MAX_SCALE)
        val newScale = (oldScale * zoom).coerceIn(SongVideoTransform.MIN_SCALE, SongVideoTransform.MAX_SCALE)
        val (oldMaxX, oldMaxY) = panMaxFor(oldScale)
        val (newMaxX, newMaxY) = panMaxFor(newScale)
        val pan0 = Offset(offsetX * oldMaxX, offsetY * oldMaxY)
        val center = Offset(previewSize.width / 2f, previewSize.height / 2f)
        val ratio = if (oldScale > 0f) newScale / oldScale else 1f
        val relative = centroid - center
        val pan1 = relative - (relative - pan0) * ratio + panDelta
        scale = newScale
        offsetX = if (newMaxX > 0f) (pan1.x / newMaxX).coerceIn(-1f, 1f) else 0f
        offsetY = if (newMaxY > 0f) (pan1.y / newMaxY).coerceIn(-1f, 1f) else 0f
    }

    fun zoomBy(factor: Float) {
        if (previewSize.width <= 0 || previewSize.height <= 0) return
        val center = Offset(previewSize.width / 2f, previewSize.height / 2f)
        applyGesture(center, Offset.Zero, factor)
    }

    fun panBy(
        dx: Float,
        dy: Float,
    ) {
        val (maxX, maxY) = panMaxFor(scale)
        if (maxX > 0f) offsetX = (offsetX + dx).coerceIn(-1f, 1f)
        if (maxY > 0f) offsetY = (offsetY + dy).coerceIn(-1f, 1f)
    }

    fun resetTransform() {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }

    val (currentMaxPanX, currentMaxPanY) = panMaxFor(currentTransform.scale)
    val canZoomIn = currentTransform.scale < SongVideoTransform.MAX_SCALE - 0.001f
    val canZoomOut = currentTransform.scale > SongVideoTransform.MIN_SCALE + 0.001f
    val canPanLeft = currentMaxPanX > 0.5f && currentTransform.offsetX > -0.999f
    val canPanRight = currentMaxPanX > 0.5f && currentTransform.offsetX < 0.999f
    val canPanUp = currentMaxPanY > 0.5f && currentTransform.offsetY > -0.999f
    val canPanDown = currentMaxPanY > 0.5f && currentTransform.offsetY < 0.999f

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onCancel,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                ) {
                    Text(cancelLabel, style = MaterialTheme.typography.labelLarge)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = modeLabel,
                        color = Color.White.copy(alpha = .72f),
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                    )
                }
                TextButton(
                    onClick = { onDone(currentTransform) },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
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
                val maxWidth = maxWidth
                val maxHeight = maxHeight
                val (previewWidth, previewHeight) =
                    if (maxWidth / maxHeight > mediaAspect) {
                        (maxHeight * mediaAspect) to maxHeight
                    } else {
                        maxWidth to (maxWidth / mediaAspect)
                    }
                Box(
                    modifier =
                        Modifier
                            .size(previewWidth.coerceAtLeast(1.dp), previewHeight.coerceAtLeast(1.dp))
                            .clip(previewShape)
                            .background(Color.Black)
                            .border(1.dp, Color.White.copy(alpha = .18f), previewShape)
                            .onSizeChanged { previewSize = it },
                ) {
                    AndroidView(
                        factory = { context ->
                            SongVideoView(context).apply {
                                setVideoAspectListener { aspect -> aspectState.value = aspect }
                                bind(file)
                                setPlaybackActive(true)
                            }
                        },
                        update = { view ->
                            view.bind(file)
                            view.setPlaybackActive(true)
                            view.setTransform(SongVideoTransform(scale, offsetX, offsetY))
                        },
                        onRelease = { view ->
                            view.setVideoAspectListener(null)
                            view.release()
                        },
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier =
                            Modifier
                                .matchParentSize()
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
                                            CustomAccessibilityAction(resetLabel) {
                                                resetTransform()
                                                true
                                            },
                                        )
                                }.pointerInput(previewSize, previewAspect) {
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
                                                val prevDistance = (first.previousPosition - second.previousPosition).getDistance()
                                                val distance = (first.position - second.position).getDistance()
                                                val zoom =
                                                    if (prevDistance > 0.5f && distance > 0.5f) {
                                                        distance / prevDistance
                                                    } else {
                                                        1f
                                                    }
                                                val pan = centroid - prevCentroid
                                                if (zoom != 1f || pan.x != 0f || pan.y != 0f) {
                                                    applyGesture(centroid, pan, zoom)
                                                    moved = true
                                                }
                                                event.changes.forEach { it.consume() }
                                            } else {
                                                val change = pressed[0]
                                                val pan = change.position - change.previousPosition
                                                if (pan.x != 0f || pan.y != 0f) {
                                                    applyGesture(change.position, pan, 1f)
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
                    )
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .feedbackBottomChromeAnchor()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    AdjustControlButton(
                        iconRes = R.drawable.ic_remove_24dp,
                        contentDescription = zoomOutLabel,
                        enabled = canZoomOut,
                        onClick = { zoomBy(1f / ZOOM_STEP) },
                    )
                    AdjustControlButton(
                        iconRes = R.drawable.ic_add_24dp,
                        contentDescription = zoomInLabel,
                        enabled = canZoomIn,
                        onClick = { zoomBy(ZOOM_STEP) },
                    )
                    AdjustControlButton(
                        iconRes = R.drawable.ic_arrow_forward_24dp,
                        contentDescription = panLeftLabel,
                        enabled = canPanLeft,
                        rotation = 180f,
                        onClick = { panBy(-PAN_STEP, 0f) },
                    )
                    AdjustControlButton(
                        iconRes = R.drawable.ic_keyboard_arrow_up_24dp,
                        contentDescription = panUpLabel,
                        enabled = canPanUp,
                        onClick = { panBy(0f, -PAN_STEP) },
                    )
                    AdjustControlButton(
                        iconRes = R.drawable.ic_keyboard_arrow_down_24dp,
                        contentDescription = panDownLabel,
                        enabled = canPanDown,
                        onClick = { panBy(0f, PAN_STEP) },
                    )
                    AdjustControlButton(
                        iconRes = R.drawable.ic_arrow_forward_24dp,
                        contentDescription = panRightLabel,
                        enabled = canPanRight,
                        onClick = { panBy(PAN_STEP, 0f) },
                    )
                }
                Text(
                    text = hint,
                    color = Color.White.copy(alpha = .78f),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = zoomLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    TextButton(
                        onClick = { resetTransform() },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    ) {
                        Text(resetLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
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
private const val PAN_STEP = 0.2f
