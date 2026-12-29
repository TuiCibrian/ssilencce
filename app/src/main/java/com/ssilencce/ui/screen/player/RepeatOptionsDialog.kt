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

package com.ssilencce.ui.screen.player

import androidx.compose.runtime.Composable
import androidx.fragment.app.FragmentManager
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * Entry point for the repeat modal. The notification repeat action opens MainActivity through a
 * direct activity PendingIntent (Android 12+ blocks notification trampolines) and the activity
 * shows this dialog after the controller connects; every player style also opens it from its
 * repeat button.
 */
class RepeatOptionsDialog : AuroraModalDialogFragment() {
    private val playerViewModel: PlayerViewModel by activityViewModel()

    @Composable
    override fun ModalContent() {
        RepeatOptionsModalContent(
            playerViewModel = playerViewModel,
            onDismiss = { dismissAllowingStateLoss() },
        )
    }

    companion object {
        const val TAG = "RepeatOptionsDialog"

        /** Shows the repeat modal from any screen, guarded against duplicate dialogs. */
        fun show(manager: FragmentManager) {
            AuroraModalDialogFragment.show(manager, RepeatOptionsDialog(), TAG)
        }
    }
}
