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

import android.content.DialogInterface
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentManager
import com.ssilencce.R
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.ConfirmModal

/**
 * Generic shared confirmation modal for callers that only need a yes/no answer. The answer is
 * delivered through the FragmentResult API (confirmed = true/false), so it survives config
 * changes and works from activities as well as fragments.
 */
class SimpleConfirmDialogFragment : AuroraModalDialogFragment() {
    private var resultSent = false

    @Composable
    override fun ModalContent() {
        ConfirmModal(
            title = arguments?.getString(ARG_TITLE).orEmpty(),
            message = arguments?.getString(ARG_MESSAGE),
            confirmLabel = arguments?.getString(ARG_CONFIRM_LABEL).orEmpty(),
            dismissLabel =
                arguments?.getString(ARG_DISMISS_LABEL) ?: stringResource(R.string.action_cancel),
            destructive = arguments?.getBoolean(ARG_DESTRUCTIVE) == true,
            onConfirm = {
                sendResult(true)
                dismissAllowingStateLoss()
            },
            onDismissRequest = {
                sendResult(false)
                dismissAllowingStateLoss()
            },
        )
    }

    override fun onCancel(dialog: DialogInterface) {
        sendResult(false)
        super.onCancel(dialog)
    }

    private fun sendResult(confirmed: Boolean) {
        if (resultSent) return
        resultSent = true
        val requestKey = arguments?.getString(ARG_REQUEST_KEY) ?: return
        parentFragmentManager.setFragmentResult(
            requestKey,
            Bundle().apply { putBoolean(RESULT_CONFIRMED, confirmed) },
        )
    }

    companion object {
        const val RESULT_CONFIRMED = "simple_confirm_result"

        private const val ARG_REQUEST_KEY = "request_key"
        private const val ARG_TITLE = "title"
        private const val ARG_MESSAGE = "message"
        private const val ARG_CONFIRM_LABEL = "confirm_label"
        private const val ARG_DISMISS_LABEL = "dismiss_label"
        private const val ARG_DESTRUCTIVE = "destructive"

        fun show(
            manager: FragmentManager,
            tag: String,
            requestKey: String,
            title: String,
            message: String?,
            confirmLabel: String,
            dismissLabel: String? = null,
            destructive: Boolean = false,
        ) {
            if (manager.isStateSaved) return
            val fragment =
                SimpleConfirmDialogFragment().apply {
                    arguments =
                        Bundle().apply {
                            putString(ARG_REQUEST_KEY, requestKey)
                            putString(ARG_TITLE, title)
                            putString(ARG_MESSAGE, message)
                            putString(ARG_CONFIRM_LABEL, confirmLabel)
                            putString(ARG_DISMISS_LABEL, dismissLabel)
                            putBoolean(ARG_DESTRUCTIVE, destructive)
                        }
                }
            AuroraModalDialogFragment.show(manager, fragment, tag)
        }
    }
}
