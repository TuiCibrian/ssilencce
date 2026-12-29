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

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentManager
import com.ssilencce.R

/**
 * Ready-made View/XML bridge for a short single-choice modal. It sends the selected index through
 * the FragmentResult API with [requestKey], so the caller's listener survives configuration
 * changes exactly like the dialog itself.
 */
class AuroraChoiceDialogFragment : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        val labels = arguments?.getStringArrayList(ARG_LABELS).orEmpty()
        val requestKey = arguments?.getString(ARG_REQUEST_KEY)
        ChoiceModal(
            title = arguments?.getString(ARG_TITLE).orEmpty(),
            supportingText = arguments?.getString(ARG_SUPPORTING_TEXT),
            options =
                labels.mapIndexed { index, label ->
                    AuroraChoiceOption(key = index.toString(), label = label)
                },
            onDismissRequest = { dismissAllowingStateLoss() },
            dismissLabel = arguments?.getString(ARG_DISMISS_LABEL) ?: stringResource(R.string.action_cancel),
            onSelect = { option ->
                val index = option.key.toIntOrNull()
                if (index != null && requestKey != null) {
                    parentFragmentManager.setFragmentResult(
                        requestKey,
                        Bundle().apply { putInt(RESULT_SELECTED_INDEX, index) },
                    )
                }
                dismissAllowingStateLoss()
            },
        )
    }

    companion object {
        const val RESULT_SELECTED_INDEX = "aurora_choice_selected_index"

        private const val ARG_TITLE = "title"
        private const val ARG_SUPPORTING_TEXT = "supporting_text"
        private const val ARG_LABELS = "labels"
        private const val ARG_DISMISS_LABEL = "dismiss_label"
        private const val ARG_REQUEST_KEY = "request_key"

        fun show(
            manager: FragmentManager,
            tag: String,
            title: String,
            labels: List<String>,
            requestKey: String,
            supportingText: String? = null,
            dismissLabel: String? = null,
        ) {
            if (manager.isStateSaved) return
            val fragment =
                AuroraChoiceDialogFragment().apply {
                    arguments =
                        Bundle().apply {
                            putString(ARG_TITLE, title)
                            putString(ARG_SUPPORTING_TEXT, supportingText)
                            putStringArrayList(ARG_LABELS, ArrayList(labels))
                            putString(ARG_DISMISS_LABEL, dismissLabel)
                            putString(ARG_REQUEST_KEY, requestKey)
                        }
                }
            AuroraModalDialogFragment.show(manager, fragment, tag)
        }
    }
}
