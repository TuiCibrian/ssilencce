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

package com.ssilencce.ui.dialogs

import android.os.Bundle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.list.SongListInfoField
import com.ssilencce.core.model.list.SongListInfoPolicy
import com.ssilencce.core.sort.SongPlayStatisticsCache
import com.ssilencce.ui.component.compose.container.AuroraChoiceRow
import com.ssilencce.ui.component.compose.container.AuroraModalButtonRow
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.AuroraSheetHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetSurface
import com.ssilencce.util.Preferences

/**
 * Compose multi-select dialog for the optional song-row info line.
 *
 * At most [SongListInfoField.MaxFields] fields can be checked; unchecked rows become disabled once
 * the limit is reached so the rule is visible before the user tries to exceed it.
 */
@OptIn(ExperimentalMaterial3Api::class)
class SongListInfoDialog : AuroraSheetDialogFragment() {
    @Composable
    override fun SheetContent() {
        val selectedNames = arguments?.getStringArrayList(ARG_SELECTED).orEmpty()
        val selected =
            rememberSaveable(
                saver =
                    listSaver<SnapshotStateList<SongListInfoField>, String>(
                        save = { fields -> fields.map { it.name } },
                        restore = { names ->
                            names
                                .mapNotNull { name ->
                                    SongListInfoField.entries.firstOrNull { it.name == name }
                                }.toMutableStateList()
                        },
                    ),
            ) {
                selectedNames
                    .mapNotNull { name ->
                        SongListInfoField.entries.firstOrNull { it.name == name }
                    }.toMutableStateList()
            }
        AuroraSheetSurface {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
            ) {
                BottomSheetDefaults.DragHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
                AuroraSheetHeader(title = stringResource(R.string.song_list_info_fields_title), onBack = null)
                Text(
                    text = stringResource(R.string.song_list_info_fields_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 440.dp),
                ) {
                    items(SongListInfoField.entries) { field ->
                        val checked = field in selected
                        val enabled = checked || selected.size < SongListInfoField.MaxFields
                        AuroraChoiceRow(
                            label = stringResource(field.labelRes),
                            selected = checked,
                            multiSelect = true,
                            enabled = enabled,
                            onClick = {
                                if (checked) {
                                    selected.remove(field)
                                } else if (selected.size < SongListInfoField.MaxFields) {
                                    selected.add(field)
                                }
                            },
                        )
                    }
                }
                AuroraModalButtonRow(
                    dismissLabel = stringResource(R.string.action_cancel),
                    confirmLabel = stringResource(android.R.string.ok),
                    onDismiss = { dismissAllowingStateLoss() },
                    onConfirm = { submit(selected) },
                )
            }
        }
    }

    private fun submit(fields: List<SongListInfoField>) {
        Preferences.setSongListInfoFields(fields)
        if (SongListInfoPolicy.needsPlayStatistics(fields)) {
            SongPlayStatisticsCache.ensureLoaded()
        }
        dismissAllowingStateLoss()
    }

    companion object {
        private const val ARG_SELECTED = "selected_fields"

        fun newInstance(selected: List<SongListInfoField>): SongListInfoDialog =
            SongListInfoDialog().apply {
                arguments =
                    Bundle().apply {
                        putStringArrayList(ARG_SELECTED, ArrayList(selected.map { it.name }))
                    }
            }
    }
}
