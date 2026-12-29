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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.ssilencce.R

/**
 * Ready-made text input modal. IME-safe: the modal applies `imePadding`, the field requests focus
 * on open and the Done action submits. Validation is supplied by the caller (return an error
 * message or null); the confirm button stays disabled while the input is invalid.
 */
@Composable
fun InputModal(
    title: String?,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialValue: String = "",
    label: String? = null,
    hint: String? = null,
    supportingText: String? = null,
    validation: ((String) -> String?)? = null,
    maxLength: Int? = null,
    allowBlank: Boolean = false,
    trim: Boolean = true,
    confirmLabel: String = stringResource(R.string.action_save),
    dismissLabel: String? = stringResource(android.R.string.cancel),
    icon: Painter? = null,
    keyboardOptions: KeyboardOptions =
        KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Done,
        ),
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    AuroraDialogWindow(onDismissRequest = onDismissRequest) {
        InputModalContent(
            title = title,
            onDismissRequest = onDismissRequest,
            onConfirm = onConfirm,
            modifier = modifier,
            initialValue = initialValue,
            label = label,
            hint = hint,
            supportingText = supportingText,
            validation = validation,
            maxLength = maxLength,
            allowBlank = allowBlank,
            trim = trim,
            confirmLabel = confirmLabel,
            dismissLabel = dismissLabel,
            icon = icon,
            keyboardOptions = keyboardOptions,
            extraContent = extraContent,
        )
    }
}

/** Content-only form of [InputModal] for transparent DialogFragment hosts. */
@Composable
fun InputModalContent(
    title: String?,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialValue: String = "",
    label: String? = null,
    hint: String? = null,
    supportingText: String? = null,
    validation: ((String) -> String?)? = null,
    maxLength: Int? = null,
    allowBlank: Boolean = false,
    trim: Boolean = true,
    confirmLabel: String = stringResource(R.string.action_save),
    dismissLabel: String? = stringResource(android.R.string.cancel),
    icon: Painter? = null,
    keyboardOptions: KeyboardOptions =
        KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Done,
        ),
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    var value by remember(title) { mutableStateOf(initialValue) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    val normalized = if (trim) value.trim() else value
    val tooLong = maxLength != null && value.length > maxLength
    val validationError = validation?.invoke(value)
    val errorText =
        when {
            validationError != null -> validationError
            tooLong -> stringResource(R.string.input_too_long, maxLength)
            else -> null
        }
    val isValid = errorText == null && (allowBlank || normalized.isNotBlank())

    fun submit() {
        if (isValid) onConfirm(normalized)
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    AuroraModalContent(
        title = title,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        supportingText = supportingText,
        dismissLabel = dismissLabel,
        confirmLabel = confirmLabel,
        confirmEnabled = isValid,
        onDismiss = onDismissRequest,
        onConfirm = ::submit,
        icon = icon,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 4.dp),
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                label = label?.let { { Text(it) } },
                placeholder = hint?.let { { Text(it) } },
                singleLine = true,
                isError = errorText != null,
                supportingText = {
                    Row(Modifier.fillMaxWidth()) {
                        if (errorText != null) {
                            Text(
                                text = errorText,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Text("", modifier = Modifier.weight(1f))
                        }
                        if (maxLength != null && maxLength != Int.MAX_VALUE) {
                            Text("${value.length}/$maxLength")
                        }
                    }
                },
                keyboardOptions = keyboardOptions,
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            extraContent?.invoke(this)
        }
    }
}
