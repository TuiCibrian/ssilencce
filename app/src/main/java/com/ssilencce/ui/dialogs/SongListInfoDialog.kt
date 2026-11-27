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
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import com.ssilencce.R
import com.ssilencce.core.model.list.SongListInfoField
import com.ssilencce.core.model.list.SongListInfoPolicy
import com.ssilencce.core.sort.SongPlayStatisticsCache
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.util.Preferences

/**
 * Compose multi-select dialog for the optional song-row info line.
 *
 * At most [SongListInfoField.MaxFields] fields can be checked; unchecked rows become disabled once
 * the limit is reached so the rule is visible before the user tries to exceed it.
 */
class SongListInfoDialog : DialogFragment() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NO_TITLE, 0)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val selectedNames = arguments?.getStringArrayList(ARG_SELECTED).orEmpty()
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SsilencceTheme {
                    Surface(shape = MaterialTheme.shapes.extraLarge) {
                        val containerHeight =
                            with(LocalDensity.current) {
                                LocalWindowInfo.current.containerSize.height
                                    .toDp()
                            }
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
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.song_list_info_fields_title),
                                modifier = Modifier.semantics { heading() },
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text = stringResource(R.string.song_list_info_fields_dialog_message),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Column(
                                modifier =
                                    Modifier
                                        .heightIn(max = containerHeight * 0.5f)
                                        .verticalScroll(rememberScrollState()),
                            ) {
                                SongListInfoField.entries.forEach { field ->
                                    val checked = field in selected
                                    val enabled = checked || selected.size < SongListInfoField.MaxFields
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .toggleable(
                                                    value = checked,
                                                    enabled = enabled,
                                                    role = Role.Checkbox,
                                                    onValueChange = { isSelected ->
                                                        if (isSelected) {
                                                            if (selected.size < SongListInfoField.MaxFields) {
                                                                selected.add(field)
                                                            }
                                                        } else {
                                                            selected.remove(field)
                                                        }
                                                    },
                                                ).padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = null,
                                            enabled = enabled,
                                        )
                                        Text(
                                            text = stringResource(field.labelRes),
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = { dismissAllowingStateLoss() }) {
                                    Text(stringResource(R.string.action_cancel))
                                }
                                TextButton(onClick = { submit(selected) }) {
                                    Text(stringResource(android.R.string.ok))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(
                (resources.displayMetrics.widthPixels * 0.88f).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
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
