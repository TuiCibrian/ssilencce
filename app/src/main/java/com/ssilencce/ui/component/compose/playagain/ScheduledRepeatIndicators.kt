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

package com.ssilencce.ui.component.compose.playagain

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssilencce.R
import com.ssilencce.ui.theme.AuroraDesign

/** Diameter of the scheduled-repeat ring drawn on a cover's top-right corner. */
val ScheduledRepeatBadgeSize = 30.dp

/**
 * Ring drawn on the top-right corner of a queue row thumbnail while the row has scheduled
 * "Play again" plays left. The caller centres it on the cover corner with an outward offset; the
 * ring mirrors the medium circle of the ssilencce app mark: a white stroke on a dark fill with
 * tabular, perfectly centred digits.
 */
@Composable
fun ScheduledRepeatBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    if (count <= 0) return
    val description = pluralStringResource(R.plurals.play_again_pending_plays, count, count)
    val label = if (count > 9) "9+" else count.toString()
    val textStyle =
        LocalTextStyle.current.copy(
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle =
                LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both,
                ),
            fontFeatureSettings = "tnum",
            textAlign = TextAlign.Center,
        )
    Box(
        modifier =
            modifier
                .size(ScheduledRepeatBadgeSize)
                .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            // 82 % black keeps white digits above AA contrast on any cover colour.
            color = Color.Black.copy(alpha = .82f),
            contentColor = Color.White,
            border = BorderStroke(3.dp, Color.White),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = label,
                    style = textStyle,
                    fontSize = if (label.length > 1) 11.sp else 12.sp,
                    lineHeight = if (label.length > 1) 11.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Chip shown under the Now Playing artist. Tapping it offers removing one or all scheduled plays
 * of the current row without touching the queue itself; long-pressing it opens the exact-count
 * stepper modal.
 */
@Composable
fun ScheduledRepeatChip(
    count: Int,
    onLongClick: () -> Unit,
    onRemoveOne: () -> Unit,
    onRemoveAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (count <= 0) return
    var expanded by remember { mutableStateOf(false) }
    val label = pluralStringResource(R.plurals.play_again_pending_plays, count, count)
    val onClickLabel = stringResource(R.string.play_again_remove_all)
    val onLongClickLabel = stringResource(R.string.play_again_stepper_edit)
    Box(
        modifier =
            modifier
                .heightIn(min = 48.dp)
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = onClickLabel,
                    onLongClickLabel = onLongClickLabel,
                    onLongClick = onLongClick,
                    onClick = { expanded = true },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = AuroraDesign.glassStrong,
            contentColor = Color.White,
            border = BorderStroke(1.dp, AuroraDesign.border),
            modifier = Modifier.clip(RoundedCornerShape(50)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_play_again_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = Color.White,
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            if (count > 1) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.play_again_remove_one)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_play_again_24dp),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onRemoveOne()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.play_again_remove_all)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete_24dp),
                        contentDescription = null,
                    )
                },
                onClick = {
                    expanded = false
                    onRemoveAll()
                },
            )
        }
    }
}
