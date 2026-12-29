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

import android.app.Dialog
import android.os.Bundle
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.sort.IgnoreKeywordAddResult
import com.ssilencce.core.sort.IgnoreKeywordPolicy
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.util.Preferences

/**
 * Library settings sheet for user-defined leading keywords ignored while sorting. The input keeps
 * the keyboard open and adds on IME Done.
 */
class IgnoreKeywordsPreferenceDialog : AuroraSheetDialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        super.onCreateDialog(savedInstanceState).apply {
            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }

    @Composable
    override fun SheetContent() {
        IgnoreKeywordsScreen(onClose = { dismissAllowingStateLoss() })
    }
}

@Composable
private fun IgnoreKeywordsScreen(onClose: () -> Unit) {
    var keywords by remember { mutableStateOf(Preferences.sortingIgnoreKeywords.sorted()) }
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current

    fun addKeyword() {
        when (val result = IgnoreKeywordPolicy.add(keywords, input)) {
            is IgnoreKeywordAddResult.Added -> {
                keywords = result.keywords.sorted()
                Preferences.sortingIgnoreKeywords = result.keywords.toSet()
                input = ""
                error = null
                keyboard?.hide()
            }

            IgnoreKeywordAddResult.Blank -> {
                error = R.string.sorting_ignore_keywords_blank
            }

            IgnoreKeywordAddResult.TooLong -> {
                error = R.string.sorting_ignore_keywords_too_long
            }

            IgnoreKeywordAddResult.Duplicate -> {
                error = R.string.sorting_ignore_keywords_duplicate
            }

            IgnoreKeywordAddResult.Full -> {
                error = R.string.sorting_ignore_keywords_full
            }
        }
    }

    PreferenceSheetScaffold(
        title = stringResource(R.string.sorting_ignore_keywords_title),
        onDone = onClose,
    ) {
        Text(
            text = stringResource(R.string.sorting_ignore_keywords_description),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp),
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
                label = { Text(stringResource(R.string.sorting_ignore_keywords_hint)) },
                singleLine = true,
                isError = errorMessage != null,
                supportingText =
                    errorMessage?.let { message ->
                        { Text(stringResource(message)) }
                    },
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                keyboardActions = KeyboardActions(onDone = { addKeyword() }),
            )
            TextButton(onClick = { addKeyword() }) {
                Text(stringResource(R.string.sorting_ignore_keywords_add))
            }
        }

        if (keywords.isEmpty()) {
            Text(
                text = stringResource(R.string.sorting_ignore_keywords_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            keywords.forEach { keyword ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = keyword,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    IconButton(
                        onClick = {
                            val updated = IgnoreKeywordPolicy.remove(keywords, keyword)
                            keywords = updated.sorted()
                            Preferences.sortingIgnoreKeywords = updated.toSet()
                            error = null
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete_24dp),
                            contentDescription =
                                stringResource(
                                    R.string.sorting_ignore_keywords_remove,
                                    keyword,
                                ),
                        )
                    }
                }
            }
        }
    }
}
