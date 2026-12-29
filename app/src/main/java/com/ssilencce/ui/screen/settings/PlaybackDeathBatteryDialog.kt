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

package com.ssilencce.ui.screen.settings

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentManager
import com.ssilencce.R
import com.ssilencce.ui.component.compose.container.AuroraModalContent
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment

/**
 * One-time prompt shown when playback died in the background and the app is battery-restricted.
 * Confirming opens the existing Battery & background guide from Settings.
 */
class PlaybackDeathBatteryDialog : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        AuroraModalContent(
            title = stringResource(R.string.playback_death_battery_title),
            onDismissRequest = { finish(openGuide = false) },
            supportingText = stringResource(R.string.playback_death_battery_message),
            dismissLabel = stringResource(R.string.playback_death_battery_dismiss),
            confirmLabel = stringResource(R.string.playback_death_battery_confirm),
            onDismiss = { finish(openGuide = false) },
            onConfirm = { finish(openGuide = true) },
        )
    }

    private fun finish(openGuide: Boolean) {
        parentFragmentManager.setFragmentResult(
            RESULT_KEY,
            Bundle().apply { putBoolean(ARG_OPEN_GUIDE, openGuide) },
        )
        dismissAllowingStateLoss()
    }

    companion object {
        const val TAG = "PlaybackDeathBatteryDialog"
        const val RESULT_KEY = "playback_death_battery_result"
        const val ARG_OPEN_GUIDE = "open_guide"

        fun show(manager: FragmentManager) {
            if (manager.findFragmentByTag(TAG) != null) return
            AuroraModalDialogFragment.show(manager, PlaybackDeathBatteryDialog(), TAG)
        }
    }
}
