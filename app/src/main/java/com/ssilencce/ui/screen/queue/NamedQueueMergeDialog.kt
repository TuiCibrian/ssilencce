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

package com.ssilencce.ui.screen.queue

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.data.local.room.NamedQueueSummary
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.AuroraSwitchRow

/**
 * Target picker for "Merge into…". The source queue is kept; the chosen target receives its songs.
 */
@Composable
internal fun NamedQueueMergeDialog(
    source: NamedQueueSummary,
    targets: List<NamedQueueSummary>,
    onDismiss: () -> Unit,
    onMerge: (targetQueueId: String, skipDuplicates: Boolean) -> Unit,
) {
    var skipDuplicates by remember { mutableStateOf(true) }
    AuroraModal(
        title = stringResource(R.string.named_queue_merge_title, source.name),
        onDismissRequest = onDismiss,
        supportingText = stringResource(R.string.named_queue_merge_target_hint),
        dismissLabel = stringResource(R.string.action_cancel),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 4.dp),
        ) {
            AuroraSwitchRow(
                title = stringResource(R.string.named_queue_merge_skip_duplicates),
                checked = skipDuplicates,
                onCheckedChange = { skipDuplicates = it },
            )
            targets.forEach { target ->
                AuroraActionRow(
                    label = target.name,
                    summary = stringResource(R.string.named_queue_items, target.itemCount),
                    onClick = { onMerge(target.id, skipDuplicates) },
                )
            }
        }
    }
}
