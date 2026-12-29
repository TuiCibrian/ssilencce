/*
 * Copyright (c) 2026 Christians Mart├¡nez Alvarado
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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.TagSplitSeparatorAddResult
import com.ssilencce.ui.component.compose.container.AuroraModalContent
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.util.Preferences

/**
 * Library settings modal for user-defined separators used by the multi-value tag expansion. The
 * input is IME-safe (shared modal padding) and adds on Done; Done closes after every change has
 * already been persisted.
 */
class TagSplitCustomSeparatorsDialog : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        TagSplitCustomSeparatorsContent(onClose = { dismissAllowingStateLoss() })
    }
}

@Composable
private fun TagSplitCustomSeparatorsContent(onClose: () -> Unit) {
    var separators by remember { mutableStateOf(Preferences.tagSplitCustomSeparators) }
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current

    fun addSeparator() {
        when (val result = TagSplitPolicy.addCustomSeparator(separators, input)) {
            is TagSplitSeparatorAddResult.Added -> {
                separators = result.separators
                Preferences.tagSplitCustomSeparators = result.separators
                input = ""
                error = null
                keyboard?.hide()
            }

            TagSplitSeparatorAddResult.Blank -> {
                error = R.string.tag_split_custom_separators_blank
            }

            TagSplitSeparatorAddResult.TooLong -> {
                error = R.string.tag_split_custom_separators_too_long
            }

            TagSplitSeparatorAddResult.Duplicate -> {
                error = R.string.tag_split_custom_separators_duplicate
            }

            TagSplitSeparatorAddResult.Full -> {
                error = R.string.tag_split_custom_separators_full
            }
        }
    }

    AuroraModalContent(
        title = stringResource(R.string.tag_split_custom_separators_title),
        onDismissRequest = onClose,
        confirmLabel = stringResource(R.string.action_done),
        onConfirm = onClose,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.tag_split_custom_separators_description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )

            val errorMessage = error
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { value ->
                        input = value
                        error = null
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.tag_split_custom_separators_hint)) },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText =
                        errorMessage?.let { message ->
                            { Text(stringResource(message)) }
                        },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addSeparator() }),
                )
                TextButton(onClick = { addSeparator() }) {
                    Text(stringResource(R.string.tag_split_custom_separators_add))
                }
            }

            if (separators.isEmpty()) {
                Text(
                    text = stringResource(R.string.tag_split_custom_separators_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                separators.forEach { separator ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = separator,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        IconButton(
                            onClick = {
                                val updated = TagSplitPolicy.removeCustomSeparator(separators, separator)
                                separators = updated
                                Preferences.tagSplitCustomSeparators = updated
                                error = null
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete_24dp),
                                contentDescription =
                                    stringResource(
                                        R.string.tag_split_custom_separators_remove,
                                        separator,
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}
