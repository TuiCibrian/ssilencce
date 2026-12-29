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

package com.ssilencce.ui.dialogs

import android.os.Bundle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.NotPlayedDaysPolicy
import com.ssilencce.ui.component.base.applyImeSafeWindow
import com.ssilencce.ui.component.compose.container.AuroraChoiceRow
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment

/**
 * Compose dialog for the arbitrary Not Recently Played window.
 *
 * Returns [RESULT_DAYS] with 0 for "use the existing history interval" or a custom day count.
 */
class NotPlayedDaysDialogFragment : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        NotPlayedDaysContent(
            currentDays = arguments?.getInt(ARG_CURRENT_DAYS, 0) ?: 0,
            historyDescription = arguments?.getString(ARG_HISTORY_DESCRIPTION).orEmpty(),
            onDismiss = { dismissAllowingStateLoss() },
            onConfirm = { days -> submit(days) },
        )
    }

    override fun onStart() {
        super.onStart()
        applyImeSafeWindow()
    }

    private fun submit(days: Int) {
        parentFragmentManager.setFragmentResult(
            RESULT_KEY,
            Bundle().apply {
                putInt(RESULT_DAYS, NotPlayedDaysPolicy.normalizeDays(days))
            },
        )
        dismissAllowingStateLoss()
    }

    companion object {
        const val RESULT_KEY = "not_played_days_result"
        const val RESULT_DAYS = "not_played_days"

        private const val ARG_CURRENT_DAYS = "current_days"
        private const val ARG_HISTORY_DESCRIPTION = "history_description"

        fun newInstance(
            currentDays: Int,
            historyDescription: String,
        ): NotPlayedDaysDialogFragment =
            NotPlayedDaysDialogFragment().apply {
                arguments =
                    Bundle().apply {
                        putInt(ARG_CURRENT_DAYS, NotPlayedDaysPolicy.normalizeDays(currentDays))
                        putString(ARG_HISTORY_DESCRIPTION, historyDescription)
                    }
            }
    }
}

@Composable
private fun NotPlayedDaysContent(
    currentDays: Int,
    historyDescription: String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var useHistory by rememberSaveable {
        mutableStateOf(currentDays == NotPlayedDaysPolicy.USE_HISTORY_INTERVAL)
    }
    var daysText by rememberSaveable {
        mutableStateOf(if (currentDays > NotPlayedDaysPolicy.USE_HISTORY_INTERVAL) currentDays.toString() else "")
    }
    val parsedDays = NotPlayedDaysPolicy.parseDays(daysText)
    val showError = !useHistory && parsedDays == null

    AuroraModal(
        title = stringResource(R.string.not_played_days_title),
        onDismissRequest = onDismiss,
        supportingText = stringResource(R.string.not_played_days_message),
        dismissLabel = stringResource(R.string.action_cancel),
        confirmLabel = stringResource(R.string.action_save),
        confirmEnabled = useHistory || parsedDays != null,
        onDismiss = onDismiss,
        onConfirm = {
            onConfirm(if (useHistory) NotPlayedDaysPolicy.USE_HISTORY_INTERVAL else requireNotNull(parsedDays))
        },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 4.dp),
        ) {
            AuroraChoiceRow(
                label = stringResource(R.string.not_played_use_history_interval, historyDescription),
                selected = useHistory,
                onClick = { useHistory = true },
            )
            AuroraChoiceRow(
                label = stringResource(R.string.not_played_custom_days),
                selected = !useHistory,
                onClick = { useHistory = false },
            )
            OutlinedTextField(
                value = daysText,
                onValueChange = { value -> daysText = value },
                enabled = !useHistory,
                singleLine = true,
                label = { Text(stringResource(R.string.not_played_days_label)) },
                isError = showError,
                supportingText =
                    if (showError) {
                        { Text(stringResource(R.string.not_played_days_error)) }
                    } else {
                        null
                    },
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }
    }
}
