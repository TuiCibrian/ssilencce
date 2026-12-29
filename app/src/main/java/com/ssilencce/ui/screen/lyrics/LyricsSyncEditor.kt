/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.lyrics

import android.os.Bundle
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.data.local.lyrics.ai.AiAlignedLine
import com.ssilencce.data.local.lyrics.ai.AiSongAlignmentState
import com.ssilencce.data.local.lyrics.lrc.LrcTools
import com.ssilencce.data.local.lyrics.lrc.StampedLyricLine
import com.ssilencce.data.model.lyrics.LyricsSource
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.ButtonGroup
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.ui.component.compose.menu.MenuItem
import com.ssilencce.ui.component.compose.menu.OverflowMenu
import com.ssilencce.ui.screen.lyrics.ai.labelRes
import com.ssilencce.ui.screen.lyrics.ai.resolve
import com.ssilencce.ui.screen.lyrics.ai.toUiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs

internal data class SyncLineState(
    val text: String,
    val timestamp: Long? = null,
    /** An AI-aligned line whose time was interpolated and should be reviewed by the user. */
    val needsReview: Boolean = false,
)

internal data class SyncTapUndo(
    val index: Int,
    val previousTimestamp: Long?,
    val previousTarget: Int?,
    val previousNeedsReview: Boolean,
)

@Stable
internal class LyricsSyncState internal constructor() {
    internal val lines = mutableStateListOf<SyncLineState>()
    internal val tapUndo = mutableStateListOf<SyncTapUndo>()
    internal var manualTarget by mutableStateOf<Int?>(null)
    internal var offsetMs by mutableStateOf(0L)
    internal var sourceContent: String = ""

    internal fun setContent(content: String) {
        if (content == sourceContent) {
            return
        }
        sourceContent = content
        parseSource()
    }

    /**
     * Re-reads the editable content, discarding timestamps, taps and offset changes made since the
     * mode was opened.
     */
    internal fun reload() {
        parseSource()
    }

    /**
     * Replaces the visible lines with an AI alignment of [lyricsText]. Timestamps and review flags
     * come from the aligned result; the text and line order are kept as aligned. [sourceContent]
     * is updated to the aligned plain text so a later [setContent] with the same text is a no-op.
     */
    internal fun applyAligned(
        lyricsText: String,
        alignedLines: List<AiAlignedLine>,
    ) {
        sourceContent = lyricsText
        lines.clear()
        lines.addAll(
            alignedLines.map { line ->
                SyncLineState(text = line.text, timestamp = line.startMs, needsReview = line.needsReview)
            },
        )
        tapUndo.clear()
        offsetMs = 0L
        manualTarget = alignedLines.indexOfFirst { it.needsReview }.takeIf { it >= 0 }
    }

    private fun parseSource() {
        lines.clear()
        lines.addAll(LrcTools.parseLines(sourceContent).map { SyncLineState(it.text, it.timestamp) })
        tapUndo.clear()
        offsetMs = LrcTools.parseOffset(sourceContent)
        manualTarget = null
    }
}

private val LyricsSyncStateSaver =
    Saver<LyricsSyncState, Bundle>(
        save = { state ->
            Bundle().apply {
                putString(SAVED_SOURCE_CONTENT, state.sourceContent)
                putLong(SAVED_OFFSET, state.offsetMs)
                putString(
                    SAVED_LINES,
                    state.lines.joinToString("\n") { line ->
                        "${line.timestamp ?: NO_TIMESTAMP}|${if (line.needsReview) 1 else 0}|${line.text}"
                    },
                )
            }
        },
        restore = { bundle ->
            LyricsSyncState().apply {
                sourceContent = bundle.getString(SAVED_SOURCE_CONTENT).orEmpty()
                offsetMs = bundle.getLong(SAVED_OFFSET, 0L)
                bundle
                    .getString(SAVED_LINES)
                    .orEmpty()
                    .lineSequence()
                    .forEach { entry ->
                        val timestampSeparator = entry.indexOf('|')
                        if (timestampSeparator >= 0) {
                            val timestamp = entry.substring(0, timestampSeparator).toLongOrNull() ?: NO_TIMESTAMP
                            val remainder = entry.substring(timestampSeparator + 1)
                            val flagSeparator = remainder.indexOf('|')
                            val needsReview =
                                flagSeparator >= 0 && remainder.substring(0, flagSeparator) == "1"
                            val text = if (flagSeparator >= 0) remainder.substring(flagSeparator + 1) else remainder
                            lines.add(
                                SyncLineState(
                                    text = text,
                                    timestamp = timestamp.takeIf { it >= 0 },
                                    needsReview = needsReview,
                                ),
                            )
                        }
                    }
            }
        },
    )

private const val SAVED_SOURCE_CONTENT = "source_content"
private const val SAVED_OFFSET = "offset"
private const val SAVED_LINES = "lines"

private const val NO_TIMESTAMP = -1L
private const val HOLD_REPEAT_DELAY_MS = 150L
private const val OFFSET_STEP_MS = 50L
private const val MAX_OFFSET_MS = 60_000L
private const val MIN_LINE_GAP_MS = 100L
private const val BACK_STEP_MS = 5_000L
private val SYNC_SPEEDS = listOf(0.5f, 0.75f, 1f)

/**
 * Saveable stamping state, kept by the editor screen so switching between Edit and Sync modes does
 * not discard timestamps the user already assigned. Call [LyricsSyncState.setContent] when the
 * editable content changes.
 */
@Composable
internal fun rememberLyricsSyncState(): LyricsSyncState = rememberSaveable(saver = LyricsSyncStateSaver) { LyricsSyncState() }

/**
 * Stamping surface shown by the lyrics editor's Sync mode.
 *
 * The parent owns the player connection, the editable line list and the save destinations; this
 * composable renders the stamping controls and exposes the finished LRC through the save callbacks.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LyricsSyncEditor(
    state: LyricsSyncState,
    currentPosition: Long,
    isPlaying: Boolean,
    isCurrentSong: Boolean,
    playbackSpeed: Float,
    tapReactionMs: Int,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onCancel: () -> Unit,
    onSaveEmbedded: (String) -> Unit,
    onExportFile: (String) -> Unit,
    modifier: Modifier = Modifier,
    aiConfigured: Boolean = false,
    aiAlignmentState: AiSongAlignmentState? = null,
    preferredSource: LyricsSource? = null,
    onSaveDownloaded: ((String) -> Unit)? = null,
    onAiSyncClick: () -> Unit = {},
    onAiCancelClick: () -> Unit = {},
    onAiRetryClick: () -> Unit = {},
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lines = state.lines
    val listState = rememberLazyListState()
    var showSaveDialog by remember { mutableStateOf(false) }
    var offsetText by rememberSaveable { mutableStateOf(state.offsetMs.toString()) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var offsetFieldFocused by remember { mutableStateOf(false) }
    val imeVisible = WindowInsets.ime.getBottom(density) > 0

    LaunchedEffect(offsetFieldFocused, imeVisible) {
        if (offsetFieldFocused && imeVisible) {
            // The screen shrinks for the IME first; keep the focused offset field above the keyboard.
            withFrameNanos { }
            bringIntoViewRequester.bringIntoView()
        }
    }

    LaunchedEffect(state.offsetMs) {
        if (offsetText.toLongOrNull() != state.offsetMs) {
            offsetText = state.offsetMs.toString()
        }
    }

    val firstUnstamped = lines.indexOfFirst { it.timestamp == null }
    val targetIndex = state.manualTarget?.takeIf { it in lines.indices } ?: firstUnstamped
    val stampedCount = lines.count { it.timestamp != null }
    val reviewCount = lines.count { it.needsReview }
    val plainLyrics = lines.isNotEmpty() && lines.none { it.timestamp != null }
    val effectivePosition = if (isCurrentSong) currentPosition + state.offsetMs else -1L
    val previewIndex =
        if (effectivePosition >= 0L) {
            lines.indexOfLast { line -> line.timestamp?.let { it <= effectivePosition } == true }
        } else {
            -1
        }
    val previewLine = lines.getOrNull(previewIndex)?.text

    // Fixed items placed before the lyric rows inside the LazyColumn.
    val leadingItemCount = if (leadingContent != null) 1 else 0
    val lineStartItemIndex = leadingItemCount + 3
    var initialScrollPass by remember { mutableStateOf(true) }
    LaunchedEffect(targetIndex) {
        if (targetIndex !in lines.indices) {
            return@LaunchedEffect
        }
        val isInitialPass = initialScrollPass
        initialScrollPass = false
        val itemIndex = lineStartItemIndex + targetIndex
        if (listState.layoutInfo.visibleItemsInfo.isEmpty()) {
            withFrameNanos { }
        }
        val layoutInfo = listState.layoutInfo
        val visibleItems = layoutInfo.visibleItemsInfo
        if (visibleItems.isEmpty()) {
            return@LaunchedEffect
        }
        val viewportStart = layoutInfo.viewportStartOffset
        val viewportEnd = layoutInfo.viewportEndOffset
        val topMarginPx = with(density) { 8.dp.roundToPx() }
        val targetItem = visibleItems.firstOrNull { it.index == itemIndex }
        if (targetItem != null) {
            val delta =
                when {
                    targetItem.offset < viewportStart + topMarginPx -> {
                        targetItem.offset - viewportStart - topMarginPx
                    }

                    targetItem.offset + targetItem.size > viewportEnd - topMarginPx -> {
                        (targetItem.offset + targetItem.size) - viewportEnd + topMarginPx
                    }

                    else -> {
                        0
                    }
                }
            if (delta != 0) {
                listState.animateScrollBy(delta.toFloat())
            }
        } else {
            // Opening the editor should not jump past the leading header and controls on compact
            // viewports; once the user stamps or selects a line, follow the target minimally.
            if (isInitialPass && targetIndex == 0) {
                return@LaunchedEffect
            }
            val viewportHeight = viewportEnd - viewportStart
            if (viewportHeight <= 0) {
                return@LaunchedEffect
            }
            val revealPx =
                with(density) { (72.dp * fontScale.coerceAtLeast(1f)).roundToPx() }
                    .coerceAtMost((viewportHeight - topMarginPx).coerceAtLeast(0))
            if (itemIndex < visibleItems.first().index) {
                listState.animateScrollToItem(itemIndex, scrollOffset = -topMarginPx)
            } else {
                listState.animateScrollToItem(itemIndex, scrollOffset = -(viewportHeight - revealPx))
            }
        }
    }

    fun stampTarget() {
        val index = targetIndex
        if (index !in lines.indices) {
            context.showToast(R.string.lyrics_sync_all_stamped)
            return
        }
        val previousTimestamp = lines[index].timestamp
        val previousTarget = state.manualTarget
        val previousNeedsReview = lines[index].needsReview
        val compensatedPosition = (currentPosition - tapReactionMs).coerceAtLeast(0L)
        val stampPosition = (compensatedPosition + state.offsetMs).coerceAtLeast(0L)
        val previousLineTimestamp = lines.getOrNull(index - 1)?.timestamp
        val timestamp =
            if (previousLineTimestamp != null) {
                maxOf(stampPosition, previousLineTimestamp + MIN_LINE_GAP_MS)
            } else {
                stampPosition
            }
        lines[index] = lines[index].copy(timestamp = timestamp, needsReview = false)
        state.tapUndo.add(SyncTapUndo(index, previousTimestamp, previousTarget, previousNeedsReview))
        state.manualTarget = (index + 1 until lines.size).firstOrNull { lines[it].timestamp == null }
    }

    fun undoLastTap() {
        if (state.tapUndo.isEmpty()) {
            return
        }
        val entry = state.tapUndo.removeAt(state.tapUndo.lastIndex)
        if (entry.index in lines.indices) {
            lines[entry.index] =
                lines[entry.index].copy(
                    timestamp = entry.previousTimestamp,
                    needsReview = entry.previousNeedsReview,
                )
        }
        state.manualTarget = entry.previousTarget
    }

    fun shiftFrom(
        index: Int,
        delta: Long,
    ) {
        if (index !in lines.indices) {
            return
        }
        for (lineIndex in index..lines.lastIndex) {
            val timestamp = lines[lineIndex].timestamp ?: continue
            lines[lineIndex] =
                lines[lineIndex].copy(
                    timestamp = (timestamp + delta).coerceAtLeast(0L),
                    needsReview = false,
                )
        }
        // Undo entries would restore timestamps from before the group shift and desynchronize it.
        state.tapUndo.clear()
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingContent != null) {
                item(key = "leading_content") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    ) {
                        leadingContent()
                    }
                }
            }

            item(key = "sync_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.lyrics_sync_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onCancel) {
                        Text(stringResource(android.R.string.cancel))
                    }
                }
            }

            item(key = "sync_status") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.lyrics_sync_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (!isCurrentSong) {
                        Text(
                            text = stringResource(R.string.lyrics_sync_not_current_song),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    val aiState = aiAlignmentState
                    if (aiState is AiSongAlignmentState.Running) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(aiState.stage.labelRes()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = onAiCancelClick) {
                                    Text(stringResource(R.string.action_cancel))
                                }
                            }
                        }
                    } else if (aiState is AiSongAlignmentState.Error && plainLyrics) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = aiState.failure.toUiText().resolve(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    TextButton(onClick = onAiRetryClick) {
                                        Text(stringResource(R.string.ai_lyrics_retry))
                                    }
                                }
                            }
                        }
                    } else if (aiConfigured && plainLyrics) {
                        OutlinedButton(
                            onClick = onAiSyncClick,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_sync_24dp),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.ai_align_sync_with_ai))
                        }
                    }

                    if (reviewCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.ai_align_review_notice, reviewCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            item(key = "sync_transport") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        enabled = isCurrentSong,
                    ) {
                        Icon(
                            painter =
                                painterResource(
                                    if (isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp,
                                ),
                            contentDescription =
                                stringResource(
                                    if (isPlaying) R.string.action_pause else R.string.action_play,
                                ),
                        )
                    }

                    Text(
                        text = LrcTools.formatTimestamp(currentPosition).removeSurrounding("[", "]"),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Text(
                        text = stringResource(R.string.lyrics_sync_stamped_count, stampedCount, lines.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (lines.isEmpty()) {
                item(key = "sync_empty") {
                    Text(
                        text = stringResource(R.string.lyrics_sync_no_lines),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                itemsIndexed(
                    items = lines,
                    key = { index, _ -> "sync_line_$index" },
                ) { index, line ->
                    SyncLineRow(
                        line = line,
                        isTarget = index == targetIndex,
                        isPreview = index == previewIndex,
                        offsetMs = state.offsetMs,
                        onSelect = { state.manualTarget = index },
                        onShiftFrom = { delta -> shiftFrom(index, delta) },
                    )
                }
            }

            item(key = "sync_options") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(modifier = Modifier.fillMaxWidth())

                    SyncOffsetRow(
                        offsetText = offsetText,
                        offsetMs = state.offsetMs,
                        fieldModifier =
                            Modifier
                                .bringIntoViewRequester(bringIntoViewRequester)
                                .onFocusChanged { focusState -> offsetFieldFocused = focusState.isFocused },
                        onOffsetTextChange = { text ->
                            offsetText = text
                            text.toLongOrNull()?.let { offset ->
                                state.offsetMs = offset.coerceIn(-MAX_OFFSET_MS, MAX_OFFSET_MS)
                            }
                        },
                        onDecrease = {
                            state.offsetMs = (state.offsetMs - OFFSET_STEP_MS).coerceIn(-MAX_OFFSET_MS, MAX_OFFSET_MS)
                        },
                        onIncrease = {
                            state.offsetMs = (state.offsetMs + OFFSET_STEP_MS).coerceIn(-MAX_OFFSET_MS, MAX_OFFSET_MS)
                        },
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.lyrics_sync_speed_title),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        ButtonGroup(
                            onSelected = onPlaybackSpeedChange,
                            buttonItems = SYNC_SPEEDS,
                            buttonStateResolver = { speed -> abs(speed - playbackSpeed) < 0.01f },
                            buttonTextResolver = { speed ->
                                stringResource(
                                    when {
                                        speed < 0.6f -> R.string.lyrics_sync_speed_050
                                        speed < 0.9f -> R.string.lyrics_sync_speed_075
                                        else -> R.string.lyrics_sync_speed_100
                                    },
                                )
                            },
                            enabled = isCurrentSong,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text =
                    stringResource(
                        R.string.lyrics_sync_preview_now,
                        previewLine ?: stringResource(R.string.lyrics_sync_preview_none),
                    ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = { stampTarget() },
                    enabled = isCurrentSong && targetIndex in lines.indices,
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_timer_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.lyrics_sync_stamp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                HoldRepeatIconButton(
                    iconRes = R.drawable.ic_history_24dp,
                    description = stringResource(R.string.lyrics_sync_undo_tap),
                    enabled = state.tapUndo.isNotEmpty(),
                    onClick = { undoLastTap() },
                )

                HoldRepeatIconButton(
                    iconRes = R.drawable.ic_fast_rewind_24dp,
                    description = stringResource(R.string.lyrics_sync_back_5s),
                    enabled = isCurrentSong,
                    onClick = { onSeekTo((currentPosition - BACK_STEP_MS).coerceAtLeast(0L)) },
                )
            }

            Text(
                text = stringResource(R.string.lyrics_sync_tap_reaction_hint, tapReactionMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TextButton(
                onClick = { showSaveDialog = true },
                enabled = stampedCount > 0,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_save_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.lyrics_sync_save))
            }
        }
    }

    if (showSaveDialog) {
        val lrc = remember(lines, state.offsetMs) { LrcTools.buildLrc(lines.map { it.toStampedLine() }, state.offsetMs) }
        val embeddedOption =
            AuroraChoiceOption(
                key = "embedded",
                label = stringResource(R.string.lyrics_sync_save_embedded),
                iconRes = R.drawable.ic_audio_file_24dp,
            )
        val downloadedOption =
            onSaveDownloaded?.let {
                AuroraChoiceOption(
                    key = "downloaded",
                    label = stringResource(R.string.lyrics_sync_save_downloaded),
                    iconRes = R.drawable.ic_download_24dp,
                )
            }
        val fileOption =
            AuroraChoiceOption(
                key = "file",
                label = stringResource(R.string.lyrics_sync_save_file),
                iconRes = R.drawable.ic_file_save_24dp,
            )
        val saveOptions =
            when (preferredSource) {
                LyricsSource.Downloaded -> listOfNotNull(downloadedOption, embeddedOption, fileOption)
                LyricsSource.File -> listOfNotNull(fileOption, embeddedOption, downloadedOption)
                else -> listOfNotNull(embeddedOption, downloadedOption, fileOption)
            }
        ChoiceModal(
            title = stringResource(R.string.lyrics_sync_save),
            options = saveOptions,
            onDismissRequest = { showSaveDialog = false },
            dismissLabel = stringResource(R.string.close_action),
            onSelect = { option ->
                showSaveDialog = false
                when (option.key) {
                    "embedded" -> onSaveEmbedded(lrc)
                    "downloaded" -> onSaveDownloaded?.invoke(lrc)
                    else -> onExportFile(lrc)
                }
            },
        )
    }
}

@Composable
private fun SyncOffsetRow(
    offsetText: String,
    offsetMs: Long,
    onOffsetTextChange: (String) -> Unit,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    fieldModifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.lyrics_sync_offset_title),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            text = stringResource(R.string.lyrics_sync_offset_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            HoldRepeatIconButton(
                iconRes = R.drawable.ic_remove_24dp,
                description = stringResource(R.string.lyrics_sync_offset_decrease),
                enabled = offsetMs > -MAX_OFFSET_MS,
                onClick = onDecrease,
            )

            OutlinedTextField(
                value = offsetText,
                onValueChange = { value ->
                    val sanitized = value.filterIndexed { index, char -> char.isDigit() || (index == 0 && char == '-') }
                    if (sanitized.length <= 7) {
                        onOffsetTextChange(sanitized)
                    }
                },
                label = { Text(stringResource(R.string.lyrics_sync_offset_ms)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f).then(fieldModifier),
            )

            HoldRepeatIconButton(
                iconRes = R.drawable.ic_add_24dp,
                description = stringResource(R.string.lyrics_sync_offset_increase),
                enabled = offsetMs < MAX_OFFSET_MS,
                onClick = onIncrease,
            )
        }
    }
}

/**
 * Icon button that performs its action on long press and keeps repeating it while the finger is
 * held, used by the offset stepper so a large correction does not need dozens of taps.
 */
@Composable
private fun HoldRepeatIconButton(
    iconRes: Int,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var holding by remember { mutableStateOf(false) }
    val action by rememberUpdatedState(onClick)

    LaunchedEffect(pressed, holding) {
        if (!pressed) {
            holding = false
        }
        if (pressed && holding) {
            while (isActive) {
                delay(HOLD_REPEAT_DELAY_MS)
                action()
            }
        }
    }

    Box(
        modifier =
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = { if (enabled) onClick() },
                    onLongClick =
                        if (enabled) {
                            {
                                onClick()
                                holding = true
                            }
                        } else {
                            null
                        },
                ).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint =
                        if (enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        },
                )
            }
        }
    }
}

@Composable
private fun SyncLineRow(
    line: SyncLineState,
    isTarget: Boolean,
    isPreview: Boolean,
    offsetMs: Long,
    onSelect: () -> Unit,
    onShiftFrom: (Long) -> Unit,
) {
    Surface(
        color =
            when {
                isTarget -> MaterialTheme.colorScheme.secondaryContainer
                isPreview -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                line.needsReview -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                else -> Color.Transparent
            },
        shape = MaterialTheme.shapes.small,
        modifier =
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onSelect),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text =
                        line.timestamp
                            ?.minus(offsetMs)
                            ?.let { LrcTools.formatTimestamp(it).removeSurrounding("[", "]") }
                            ?: "—",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color =
                        if (isPreview) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
                Text(
                    text = line.text,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (line.needsReview) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 4.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_error_24dp),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.ai_align_needs_review),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }

            OverflowMenu(
                showItemIcons = false,
                items =
                    listOf(
                        MenuItem.Button.DropDown(
                            text = stringResource(R.string.lyrics_sync_shift_earlier_500),
                            enabled = line.timestamp != null,
                            onClick = { onShiftFrom(-500L) },
                        ),
                        MenuItem.Button.DropDown(
                            text = stringResource(R.string.lyrics_sync_shift_earlier_100),
                            enabled = line.timestamp != null,
                            onClick = { onShiftFrom(-100L) },
                        ),
                        MenuItem.Button.DropDown(
                            text = stringResource(R.string.lyrics_sync_shift_later_100),
                            enabled = line.timestamp != null,
                            onClick = { onShiftFrom(100L) },
                        ),
                        MenuItem.Button.DropDown(
                            text = stringResource(R.string.lyrics_sync_shift_later_500),
                            enabled = line.timestamp != null,
                            onClick = { onShiftFrom(500L) },
                        ),
                    ),
            )
        }
    }
}

private fun SyncLineState.toStampedLine() = StampedLyricLine(text, timestamp)
