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
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.core.model.shuffle.ShuffleModeState
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.shuffle.ShuffleDirectMode
import com.ssilencce.ui.component.compose.shuffle.ShuffleModeDialogContent
import com.ssilencce.ui.screen.other.ShuffleModeFragment
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * Shared shuffle chooser for Now Playing: a centered floating card (not a bottom sheet) with the
 * three direct modes and an entry point to the existing special shuffle modes screen. The modal
 * surface, scrim, insets and IME handling come from the shared container.
 */
class ShuffleModeDialogFragment : AuroraModalDialogFragment() {
    private val playerViewModel: PlayerViewModel by activityViewModel()

    @Composable
    override fun ModalContent() {
        val shuffleEnabled by playerViewModel.shuffleModeFlow.collectAsStateWithLifecycle()
        val shuffleState by playerViewModel.shuffleStateFlow.collectAsStateWithLifecycle()
        ShuffleModeDialogContent(
            selected =
                when {
                    !shuffleEnabled -> ShuffleDirectMode.Off
                    shuffleState == ShuffleModeState.Randomize -> ShuffleDirectMode.Randomize
                    else -> ShuffleDirectMode.Shuffle
                },
            onSelect = { choice ->
                playerViewModel.setShuffleModeState(choice.state)
                dismissAllowingStateLoss()
            },
            onMoreModes = {
                dismissAllowingStateLoss()
                ShuffleModeFragment().show(requireActivity().supportFragmentManager, SPECIAL_MODES_TAG)
            },
            onDismiss = { dismissAllowingStateLoss() },
        )
    }

    companion object {
        const val TAG = "ShuffleModeDialog"
        private const val SPECIAL_MODES_TAG = "SHUFFLE_MODE"

        fun show(manager: FragmentManager) {
            AuroraModalDialogFragment.show(manager, ShuffleModeDialogFragment(), TAG)
        }
    }
}
