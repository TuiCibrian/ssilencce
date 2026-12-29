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

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/**
 * Ready-made confirmation modal: title, optional message and the shared dismiss/cancel + primary
 * filled button row. Destructive confirmations use the error container for the primary button.
 */
@Composable
fun ConfirmModal(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    dismissLabel: String? = stringResource(android.R.string.cancel),
    destructive: Boolean = false,
) {
    AuroraModal(
        title = title,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        supportingText = message,
        dismissLabel = dismissLabel,
        confirmLabel = confirmLabel,
        onDismiss = onDismissRequest,
        onConfirm = onConfirm,
        destructive = destructive,
    )
}
