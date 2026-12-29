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

package com.ssilencce.ui.component.compose.container

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/**
 * Ready-made single/multi choice modal. Rows use [AuroraChoiceRow]; selection is hoisted, so the
 * caller decides whether a tap applies immediately (single choice) or toggles the checked set
 * (multi choice). A confirm button can be added for multi-select pickers.
 */
@Composable
fun ChoiceModal(
    title: String,
    options: List<AuroraChoiceOption>,
    onDismissRequest: () -> Unit,
    onSelect: (AuroraChoiceOption) -> Unit,
    modifier: Modifier = Modifier,
    selectedKeys: Set<String> = emptySet(),
    multiSelect: Boolean = false,
    supportingText: String? = null,
    dismissLabel: String? = stringResource(android.R.string.cancel),
    confirmLabel: String? = null,
    confirmEnabled: Boolean = true,
    onConfirm: (() -> Unit)? = null,
) {
    AuroraModal(
        title = title,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        supportingText = supportingText,
        dismissLabel = dismissLabel,
        confirmLabel = confirmLabel,
        confirmEnabled = confirmEnabled,
        onDismiss = onDismissRequest,
        onConfirm = onConfirm,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 4.dp),
        ) {
            options.forEachIndexed { index, option ->
                if (index > 0 && option.dividerAbove) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
                AuroraChoiceRow(
                    label = option.label,
                    summary = option.summary,
                    selected = option.key in selectedKeys,
                    iconRes = option.iconRes,
                    multiSelect = multiSelect,
                    enabled = option.enabled,
                    trailingText = option.trailingText,
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}
