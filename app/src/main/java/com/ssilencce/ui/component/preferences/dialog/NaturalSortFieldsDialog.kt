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

package com.ssilencce.ui.component.preferences.dialog

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.sort.SortField
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.util.Preferences

/**
 * Library settings sheet that controls which tag fields use natural (numeric-aware) collation.
 * Unchecked fields fall back to plain lexical ordering; Done persists the selection.
 */
class NaturalSortFieldsDialog : AuroraSheetDialogFragment() {
    @Composable
    override fun SheetContent() {
        NaturalSortFieldsScreen(onClose = { dismissAllowingStateLoss() })
    }

    companion object {
        const val TAG = "NaturalSortFieldsDialog"
    }
}

@Composable
private fun NaturalSortFieldsScreen(onClose: () -> Unit) {
    var selected by remember { mutableStateOf(Preferences.sortingNaturalFields) }

    PreferenceSheetScaffold(
        title = stringResource(R.string.natural_sort_fields_title),
        onDone = {
            Preferences.sortingNaturalFields = selected
            onClose()
        },
    ) {
        Text(
            text = stringResource(R.string.natural_sort_fields_description),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        SortField.entries.forEach { field ->
            PreferenceCheckRow(
                label = stringResource(field.titleRes),
                checked = field in selected,
                onCheckedChange = { checked ->
                    selected =
                        if (checked) {
                            selected + field
                        } else {
                            selected - field
                        }
                },
            )
        }
    }
}
