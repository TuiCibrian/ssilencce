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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssilencce.R
import com.ssilencce.data.local.repository.PlayAgainStore
import com.ssilencce.ui.component.compose.AuroraIconButton
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.theme.AuroraDesign

/** Identifies the queue row whose scheduled repeat count is being edited. */
data class ScheduledRepeatTarget(
    val mediaId: String,
    val title: String,
    val initialCount: Int,
)

private val QuickRepeatCounts = listOf(1, 2, 3, 5, 10)

/**
 * Small centred Aurora modal that sets the exact scheduled "Play again" count of one queue row:
 * a `− [n] +` stepper bounded to 0..99, quick count chips, "Remove all" and Confirm/Cancel.
 */
@Composable
fun ScheduledRepeatStepperModal(
    target: ScheduledRepeatTarget,
    onConfirm: (Int) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var count by
        remember(target.mediaId, target.initialCount) {
            mutableIntStateOf(target.initialCount.coerceIn(0, PlayAgainStore.MAX_REPEATS))
        }
    val valueDescription = stringResource(R.string.play_again_stepper_value, count)
    AuroraModal(
        title = stringResource(R.string.play_again_stepper_title),
        supportingText = target.title.takeIf { it.isNotBlank() },
        modifier = modifier,
        dismissLabel = stringResource(android.R.string.cancel),
        confirmLabel = stringResource(R.string.play_again_stepper_confirm),
        onDismiss = onDismissRequest,
        onConfirm = { onConfirm(count) },
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AuroraIconButton(
                    onClick = { count = (count - 1).coerceAtLeast(0) },
                    contentDescription = stringResource(R.string.play_again_stepper_decrease),
                    iconRes = R.drawable.ic_remove_24dp,
                    enabled = count > 0,
                    visualSize = 44.dp,
                    iconSize = 22.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.width(16.dp))
                Box(
                    modifier =
                        Modifier
                            .widthIn(min = 64.dp)
                            .clearAndSetSemantics { contentDescription = valueDescription },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = count.toString(),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.width(16.dp))
                AuroraIconButton(
                    onClick = { count = (count + 1).coerceAtMost(PlayAgainStore.MAX_REPEATS) },
                    contentDescription = stringResource(R.string.play_again_stepper_increase),
                    iconRes = R.drawable.ic_add_24dp,
                    enabled = count < PlayAgainStore.MAX_REPEATS,
                    visualSize = 44.dp,
                    iconSize = 22.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickRepeatCounts.forEach { value ->
                    QuickCountChip(
                        value = value,
                        selected = count == value,
                        onClick = { count = value },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            TextButton(
                onClick = { count = 0 },
                enabled = count > 0,
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Text(stringResource(R.string.play_again_stepper_remove_all))
            }
        }
    }
}

@Composable
private fun QuickCountChip(
    value: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.play_again_stepper_set_to, value)
    Box(
        modifier =
            modifier
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics {
                    contentDescription = description
                    this.selected = selected
                },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (selected) MaterialTheme.colorScheme.primary else AuroraDesign.glassStrong,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White,
            border = if (selected) null else BorderStroke(1.dp, AuroraDesign.border),
        ) {
            Text(
                text = value.toString(),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp).clearAndSetSemantics {},
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
