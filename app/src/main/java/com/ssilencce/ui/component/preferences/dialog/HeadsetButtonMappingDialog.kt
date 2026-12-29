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

package com.ssilencce.ui.component.preferences.dialog

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.action.HeadsetButtonAction
import com.ssilencce.core.model.action.HeadsetNextPreviousMode
import com.ssilencce.playback.HeadsetButtonPolicy
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraChoiceRow
import com.ssilencce.ui.component.compose.container.AuroraSectionHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.AuroraSwitchRow
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.util.Preferences

/**
 * Playback -> Headphones mapping sheet. Changes persist immediately; Reset restores the legacy
 * defaults. The action pickers are the shared centred choice modal.
 */
class HeadsetButtonMappingDialog : AuroraSheetDialogFragment() {
    @Composable
    override fun SheetContent() {
        HeadsetButtonMappingScreen(onClose = { dismissAllowingStateLoss() })
    }
}

private enum class HeadsetGesture(
    @StringRes val labelRes: Int,
) {
    Single(R.string.headset_single_press),
    Double(R.string.headset_double_press),
    Triple(R.string.headset_triple_press),
    Long(R.string.headset_long_press),
}

@Composable
private fun HeadsetButtonMappingScreen(onClose: () -> Unit) {
    var single by remember { mutableStateOf(Preferences.headsetSingleClickAction) }
    var double by remember { mutableStateOf(Preferences.headsetDoubleClickAction) }
    var triple by remember { mutableStateOf(Preferences.headsetTripleClickAction) }
    var longPress by remember { mutableStateOf(Preferences.headsetLongPressAction) }
    var fourPlus by remember { mutableStateOf(Preferences.headsetFourPlusSeekForward) }
    var nextPrevious by remember { mutableStateOf(Preferences.headsetNextPreviousMode) }
    var delay by remember { mutableIntStateOf(Preferences.headsetClickDelayMs) }
    var editingGesture by remember { mutableStateOf<HeadsetGesture?>(null) }

    PreferenceSheetScaffold(
        title = stringResource(R.string.headset_button_mapping_title),
        onDone = onClose,
    ) {
        Text(
            text = stringResource(R.string.headset_mapping_disclaimer),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        GestureRow(
            gesture = HeadsetGesture.Single,
            action = single,
            onClick = { editingGesture = HeadsetGesture.Single },
        )
        GestureRow(
            gesture = HeadsetGesture.Double,
            action = double,
            onClick = { editingGesture = HeadsetGesture.Double },
        )
        GestureRow(
            gesture = HeadsetGesture.Triple,
            action = triple,
            onClick = { editingGesture = HeadsetGesture.Triple },
        )
        GestureRow(
            gesture = HeadsetGesture.Long,
            action = longPress,
            onClick = { editingGesture = HeadsetGesture.Long },
        )

        AuroraSwitchRow(
            title = stringResource(R.string.headset_four_plus_seek_forward_title),
            summary = stringResource(R.string.headset_four_plus_seek_forward_summary),
            checked = fourPlus,
            onCheckedChange = {
                fourPlus = it
                Preferences.headsetFourPlusSeekForward = it
            },
        )

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        AuroraSectionHeader(stringResource(R.string.headset_next_previous_mode_title))
        Text(
            text = stringResource(R.string.headset_next_previous_mode_summary),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        HeadsetNextPreviousMode.entries.forEach { mode ->
            AuroraChoiceRow(
                label = stringResource(mode.labelRes),
                summary =
                    if (mode == HeadsetNextPreviousMode.SeekLongAudioOnly) {
                        stringResource(R.string.headset_next_previous_seek_long_audio_summary)
                    } else {
                        null
                    },
                selected = mode == nextPrevious,
                onClick = {
                    nextPrevious = mode
                    Preferences.headsetNextPreviousMode = mode
                },
            )
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        AuroraSectionHeader(stringResource(R.string.headset_click_delay_title))
        Text(
            text = stringResource(R.string.headset_click_delay_summary),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        HeadsetButtonPolicy.DELAY_VALUES.forEach { value ->
            AuroraChoiceRow(
                label = stringResource(R.string.headset_click_delay_value, value),
                selected = delay == value,
                onClick = {
                    delay = value
                    Preferences.headsetClickDelayMs = value
                },
            )
        }

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(
                onClick = {
                    Preferences.resetHeadsetButtonMapping()
                    single = Preferences.headsetSingleClickAction
                    double = Preferences.headsetDoubleClickAction
                    triple = Preferences.headsetTripleClickAction
                    longPress = Preferences.headsetLongPressAction
                    fourPlus = Preferences.headsetFourPlusSeekForward
                    nextPrevious = Preferences.headsetNextPreviousMode
                    delay = Preferences.headsetClickDelayMs
                },
            ) {
                Text(stringResource(R.string.headset_mapping_reset))
            }
        }
    }

    editingGesture?.let { gesture ->
        val selected =
            when (gesture) {
                HeadsetGesture.Single -> single
                HeadsetGesture.Double -> double
                HeadsetGesture.Triple -> triple
                HeadsetGesture.Long -> longPress
            }
        ChoiceModal(
            title = stringResource(gesture.labelRes),
            options =
                HeadsetButtonAction.entries.map { action ->
                    AuroraChoiceOption(
                        key = action.name,
                        label = stringResource(action.titleRes),
                    )
                },
            selectedKeys = setOf(selected.name),
            onDismissRequest = { editingGesture = null },
            dismissLabel = stringResource(R.string.close_action),
            onSelect = { option ->
                val action = HeadsetButtonAction.entries.first { it.name == option.key }
                when (gesture) {
                    HeadsetGesture.Single -> {
                        single = action
                        Preferences.headsetSingleClickAction = action
                    }

                    HeadsetGesture.Double -> {
                        double = action
                        Preferences.headsetDoubleClickAction = action
                    }

                    HeadsetGesture.Triple -> {
                        triple = action
                        Preferences.headsetTripleClickAction = action
                    }

                    HeadsetGesture.Long -> {
                        longPress = action
                        Preferences.headsetLongPressAction = action
                    }
                }
                editingGesture = null
            },
        )
    }
}

@Composable
private fun GestureRow(
    gesture: HeadsetGesture,
    action: HeadsetButtonAction,
    onClick: () -> Unit,
) {
    AuroraActionRow(
        label = stringResource(gesture.labelRes),
        summary = stringResource(action.titleRes),
        showChevron = true,
        onClick = onClick,
    )
}

@get:StringRes
val HeadsetButtonAction.titleRes: Int
    get() =
        when (this) {
            HeadsetButtonAction.PlayPause -> R.string.action_play_pause
            HeadsetButtonAction.Next -> R.string.action_next
            HeadsetButtonAction.Previous -> R.string.action_previous
            HeadsetButtonAction.SeekForward -> R.string.action_seek_forward
            HeadsetButtonAction.SeekBackward -> R.string.action_seek_backward
            HeadsetButtonAction.Nothing -> R.string.label_nothing
        }

@get:StringRes
private val HeadsetNextPreviousMode.labelRes: Int
    get() =
        when (this) {
            HeadsetNextPreviousMode.SkipTracks -> R.string.headset_next_previous_skip
            HeadsetNextPreviousMode.Seek -> R.string.headset_next_previous_seek
            HeadsetNextPreviousMode.SeekLongAudioOnly -> R.string.headset_next_previous_seek_long_audio
        }
