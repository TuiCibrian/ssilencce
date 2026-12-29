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

package com.ssilencce.ui.screen.settings

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.fragment.app.FragmentManager
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.ConfirmModal

/**
 * View-facing bridge for the shared confirmation modal. The confirmed press is delivered through
 * the FragmentResult API so a recreated dialog still reports to the live settings screen.
 */
class SettingsConfirmDialog : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        val arguments = arguments ?: return
        val requestKey = arguments.getString(ARG_REQUEST_KEY) ?: return
        ConfirmModal(
            title = arguments.getString(ARG_TITLE).orEmpty(),
            message = arguments.getString(ARG_MESSAGE),
            confirmLabel = arguments.getString(ARG_CONFIRM).orEmpty(),
            onConfirm = {
                parentFragmentManager.setFragmentResult(requestKey, Bundle.EMPTY)
                dismissAllowingStateLoss()
            },
            onDismissRequest = { dismissAllowingStateLoss() },
        )
    }

    companion object {
        private const val TAG = "SETTINGS_CONFIRM"
        private const val ARG_REQUEST_KEY = "request_key"
        private const val ARG_TITLE = "title"
        private const val ARG_MESSAGE = "message"
        private const val ARG_CONFIRM = "confirm"

        fun show(
            manager: FragmentManager,
            requestKey: String,
            title: String,
            message: String?,
            confirmLabel: String,
        ) {
            if (manager.findFragmentByTag(TAG) != null) return
            val dialog =
                SettingsConfirmDialog().apply {
                    arguments =
                        Bundle().apply {
                            putString(ARG_REQUEST_KEY, requestKey)
                            putString(ARG_TITLE, title)
                            putString(ARG_MESSAGE, message)
                            putString(ARG_CONFIRM, confirmLabel)
                        }
                }
            AuroraModalDialogFragment.show(manager, dialog, TAG)
        }
    }
}
