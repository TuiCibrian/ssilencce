/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ssilencce.ui.screen.other

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.core.model.shuffle.ShuffleModeAvailabilityPolicy
import com.ssilencce.core.model.shuffle.ShuffleOperationState
import com.ssilencce.core.model.shuffle.SpecialShuffleMode
import com.ssilencce.ui.component.compose.container.AuroraSheetHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetSurface
import com.ssilencce.ui.component.compose.shuffle.SpecialShuffleModeRows
import com.ssilencce.ui.screen.player.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShuffleModeBottomSheet(
    playerViewModel: PlayerViewModel,
    modes: Array<SpecialShuffleMode> = SpecialShuffleMode.entries.toTypedArray(),
) {
    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle()
    val activeQueueId by playerViewModel.activeNamedQueueIdFlow.collectAsStateWithLifecycle()
    val shuffleState by playerViewModel.shuffleOperationState.collectAsStateWithLifecycle()
    val availableModes =
        remember(modes) {
            ShuffleModeAvailabilityPolicy.available(
                modes.toList(),
                Build.VERSION.SDK_INT,
            ) { it.composerDependent }
        }

    val isBusy = shuffleState.status == ShuffleOperationState.Status.InProgress
    val canReorderQueue = queue.size >= 2 && activeQueueId != null

    AuroraSheetSurface {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(bottom = 16.dp)
                    .padding(horizontal = 16.dp),
        ) {
            BottomSheetDefaults.DragHandle(
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            AuroraSheetHeader(
                title = stringResource(R.string.shuffle_more_modes),
                onBack = null,
            )
            SpecialShuffleModeRows(
                availableModes = availableModes,
                canApply = canReorderQueue,
                isBusy = isBusy,
                busyMode = shuffleState.mode.takeIf { isBusy },
                selectedMode = null,
                hintRes =
                    if (canReorderQueue) {
                        R.string.shuffle_modes_hint
                    } else {
                        R.string.shuffle_modes_empty_hint
                    },
                onModeClick = { playerViewModel.openSpecialShuffle(it) },
            )
        }
    }
}
