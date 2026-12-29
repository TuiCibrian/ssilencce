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

package com.ssilencce.ui.component.compose.library

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.ssilencce.R
import com.ssilencce.core.model.library.PlayAllMode
import com.ssilencce.core.model.shuffle.ShuffleModeAvailabilityPolicy
import com.ssilencce.core.model.shuffle.SpecialShuffleMode
import com.ssilencce.ui.component.compose.container.AuroraSheet
import com.ssilencce.ui.component.compose.shuffle.ShuffleDirectMode
import com.ssilencce.ui.component.compose.shuffle.ShuffleModeDialogContent
import com.ssilencce.ui.component.compose.shuffle.SpecialShuffleModeRows
import com.ssilencce.ui.component.feedback.AuroraFeedbackWindowHost

/**
 * Step 1 of the library play-all mode chooser. Reuses the exact Now Playing shuffle dialog content
 * so both surfaces share the same look, icons and selected state. A special mode leaves the direct
 * rows unselected; "More shuffle modes" opens [PlayAllSpecialModeSheet].
 */
@Composable
fun PlayAllModeDialog(
    mode: PlayAllMode,
    onModeSelected: (PlayAllMode) -> Unit,
    onMoreModes: () -> Unit,
    onDismiss: () -> Unit,
) {
    PlayAllDialogWindow(onDismiss = onDismiss) {
        ShuffleModeDialogContent(
            selected = ShuffleDirectMode.entries.firstOrNull { it.state == mode.directShuffleState },
            onSelect = { choice -> onModeSelected(PlayAllMode.fromShuffleState(choice.state)) },
            onMoreModes = onMoreModes,
            onDismiss = onDismiss,
        )
    }
}

/**
 * Step 2 of the library play-all mode chooser. Uses the shared [AuroraSheet] (the same Material 3
 * modal bottom sheet as Now Playing), so it closes by dragging down, by tapping the scrim or with
 * Back, and its scrolling list consumes the gesture before the sheet moves. The selected special
 * mode is marked with the shared check glyph.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayAllSpecialModeSheet(
    selectedMode: SpecialShuffleMode?,
    canApply: Boolean,
    onModeSelected: (SpecialShuffleMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val availableModes =
        remember {
            ShuffleModeAvailabilityPolicy.available(
                SpecialShuffleMode.entries,
                Build.VERSION.SDK_INT,
            ) { it.composerDependent }
        }
    AuroraSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.shuffle_more_modes),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
        ) {
            SpecialShuffleModeRows(
                availableModes = availableModes,
                canApply = canApply,
                isBusy = false,
                busyMode = null,
                selectedMode = selectedMode,
                hintRes = R.string.play_all_special_mode_hint,
                onModeClick = onModeSelected,
            )
        }
    }
}

@Composable
private fun PlayAllDialogWindow(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
        }
        Box(Modifier.fillMaxSize()) {
            content()
            AuroraFeedbackWindowHost(modifier = Modifier.matchParentSize(), useWindowBaseline = true)
        }
    }
}
