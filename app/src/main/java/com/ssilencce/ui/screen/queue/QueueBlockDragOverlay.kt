/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.queue

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssilencce.R
import com.ssilencce.data.model.QueueSong
import com.ssilencce.extensions.media.displayTitle
import com.ssilencce.extensions.media.nowPlayingTitle
import com.ssilencce.ui.theme.AuroraDesign
import kotlin.math.roundToInt

private val BlockDragCompactRowHeight = 28.dp

/** One selected queue row drawn by the floating block-drag preview. */
internal data class QueueBlockDragOverlayRow(
    val key: Pair<Long, Int>,
    val song: QueueSong,
    /** Y offset from the grabbed row's visual top, in pixels. */
    val offsetFromAnchorPx: Float,
    val isCurrentSong: Boolean,
    /** Opacity for rows positioned before the current song, matching the list row styling. */
    val alpha: Float,
)

/**
 * Floating preview of the dragged multi-select block.
 *
 * The dragged rows live inside the `LazyColumn` for layout/compaction/drop-target geometry, but
 * their layout slots scroll away during edge auto-scroll and the lazy list disposes them once they
 * leave the viewport. This overlay is a sibling of the list pinned to the pointer instead, so the
 * block stays visible under the finger for any scroll distance and in both directions. It does not
 * take pointer input or expose accessibility semantics: the real (visually hidden) rows still own
 * the gesture and row actions.
 */
@Composable
internal fun QueueBlockDragOverlay(
    rows: List<QueueBlockDragOverlayRow>,
    anchorTopPx: () -> Float,
    aurora: Boolean,
    modifier: Modifier = Modifier,
) {
    if (rows.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val cornerRadius = AuroraDesign.cornerRadius
    val shape = RoundedCornerShape(cornerRadius)
    val liftedRowColor = if (aurora) AuroraDesign.glassStrong else colors.surfaceContainerHigh
    Box(modifier = modifier.clearAndSetSemantics {}) {
        rows.forEach { row ->
            key(row.key) {
                val title = if (row.isCurrentSong) row.song.nowPlayingTitle() else row.song.displayTitle()
                val border =
                    if (row.isCurrentSong) {
                        BorderStroke(2.dp, colors.primary)
                    } else {
                        BorderStroke(1.dp, colors.primary.copy(alpha = .6f))
                    }
                if (aurora) {
                    Column(
                        modifier =
                            Modifier
                                .offset {
                                    IntOffset(0, (anchorTopPx() + row.offsetFromAnchorPx).roundToInt())
                                }.fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .alpha(row.alpha),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(BlockDragCompactRowHeight)
                                    .shadow(6.dp, shape, clip = false)
                                    .border(border, shape)
                                    .background(liftedRowColor, shape),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(end = 12.dp),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .width(48.dp)
                                            .height(BlockDragCompactRowHeight),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_drag_handle_24dp),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = if (row.isCurrentSong) Color.White else AuroraDesign.muted,
                                    )
                                }
                                Text(
                                    text = title,
                                    fontSize = 14.5.sp,
                                    fontWeight = if (row.isCurrentSong) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (row.isCurrentSong) Color.White else AuroraDesign.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                )
                            }
                        }
                        if (!row.isCurrentSong) {
                            HorizontalDivider(color = AuroraDesign.border)
                        }
                    }
                } else {
                    val contentColor =
                        (if (row.isCurrentSong) colors.onPrimaryContainer else colors.onSurfaceVariant)
                            .copy(alpha = row.alpha)
                    Column(
                        modifier =
                            Modifier
                                .offset {
                                    IntOffset(0, (anchorTopPx() + row.offsetFromAnchorPx).roundToInt())
                                }.fillMaxWidth()
                                .padding(horizontal = 8.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(BlockDragCompactRowHeight)
                                    .shadow(6.dp, shape, clip = false)
                                    .border(border, shape)
                                    .background(liftedRowColor, shape),
                            propagateMinConstraints = true,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(BlockDragCompactRowHeight)
                                        .padding(horizontal = 8.dp),
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = contentColor,
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    painter = painterResource(R.drawable.ic_drag_handle_24dp),
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
