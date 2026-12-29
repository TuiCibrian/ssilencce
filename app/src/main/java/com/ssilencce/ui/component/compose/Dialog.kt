package com.ssilencce.ui.component.compose

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.InputModal

/**
 * Legacy confirmation helper. It now renders through the shared [AuroraModal] so every caller
 * gets the same Aurora glass surface, radius, scrim and button row.
 */
@Composable
fun ConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    message: String,
    confirmButton: String,
    dismissButton: String = stringResource(android.R.string.cancel),
    title: String? = null,
    icon: Painter? = null,
) {
    AuroraModal(
        title = title,
        onDismissRequest = onDismiss,
        supportingText = message,
        dismissLabel = dismissButton,
        confirmLabel = confirmButton,
        onDismiss = onDismiss,
        onConfirm = onConfirm,
        icon = icon,
    )
}

@Composable
fun InputDialog(
    onConfirm: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
    message: String,
    checkBoxPrompt: String,
    confirmButton: String,
    dismissButton: String = stringResource(android.R.string.cancel),
    title: String? = null,
    icon: Painter? = null,
    inputHint: String? = null,
    inputPrefill: String = "",
    inputMaxLength: Int = Int.MAX_VALUE,
    initialChecked: Boolean = false,
) {
    var isChecked by remember { mutableStateOf(initialChecked) }

    InputModal(
        title = title,
        onConfirm = { onConfirm(it, isChecked) },
        onDismissRequest = onDismiss,
        initialValue = inputPrefill,
        label = inputHint,
        supportingText = message,
        maxLength = inputMaxLength,
        confirmLabel = confirmButton,
        dismissLabel = dismissButton,
        icon = icon,
        extraContent = {
            DialogCheckBox(
                text = checkBoxPrompt,
                isChecked = isChecked,
                onValueChange = { isChecked = it },
            )
        },
    )
}

@Composable
fun InputDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    message: String,
    confirmButton: String,
    dismissButton: String = stringResource(android.R.string.cancel),
    title: String? = null,
    icon: Painter? = null,
    inputHint: String? = null,
    inputPrefill: String = "",
    inputMaxLength: Int = Int.MAX_VALUE,
    additionalContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    InputModal(
        title = title,
        onConfirm = onConfirm,
        onDismissRequest = onDismiss,
        initialValue = inputPrefill,
        label = inputHint,
        supportingText = message,
        maxLength = inputMaxLength,
        confirmLabel = confirmButton,
        dismissLabel = dismissButton,
        icon = icon,
        extraContent = additionalContent,
    )
}
