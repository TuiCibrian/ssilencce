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

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.audio.OutputDeviceCatalog
import com.ssilencce.core.model.audiodevice.AudioDevice
import com.ssilencce.core.model.audiodevice.AudioDeviceType
import com.ssilencce.core.model.audiodevice.OutputDeviceFilter
import com.ssilencce.ui.component.compose.container.AuroraSectionHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.AuroraSwitchRow
import com.ssilencce.util.Preferences

/**
 * Playback -> Headphones sheet that scopes the headset button mapping and resume-on-connect to a
 * set of output devices. Disabled or an empty selection keeps the legacy all-device behavior.
 */
class HeadsetDeviceFilterDialog : AuroraSheetDialogFragment() {
    @Composable
    override fun SheetContent() {
        HeadsetDeviceFilterScreen(onClose = { dismissAllowingStateLoss() })
    }
}

@Composable
private fun HeadsetDeviceFilterScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(Preferences.headsetDeviceFilterEnabled) }
    var tokens by remember { mutableStateOf(Preferences.headsetDeviceFilterTokens) }

    val devices = remember { OutputDeviceCatalog.availableOutputDevices(context) }
    val wiredDevices = devices.filter { it.type == AudioDeviceType.Headset }
    val usbDevices =
        devices.filter {
            it.type == AudioDeviceType.UsbHeadset || it.type == AudioDeviceType.UsbDevice
        }
    val bluetoothDevices =
        devices.mapNotNull { device ->
            if (device.type == AudioDeviceType.BluetoothA2dp) {
                device.deviceKey?.let { key -> device to key }
            } else {
                null
            }
        }
    val liveBluetoothTokens = bluetoothDevices.map { OutputDeviceFilter.deviceToken(it.second) }.toSet()
    val savedBluetoothTokens =
        tokens.filter {
            OutputDeviceFilter.isSpecificDeviceToken(it) && it !in liveBluetoothTokens
        }

    fun persistTokens(next: Set<String>) {
        tokens = next
        Preferences.headsetDeviceFilterTokens = next
    }

    fun defaultSelection(): Set<String> =
        buildSet {
            if (wiredDevices.isNotEmpty()) add(OutputDeviceFilter.wiredToken())
            if (usbDevices.isNotEmpty()) addAll(OutputDeviceFilter.usbTokens())
            bluetoothDevices.forEach { (_, key) -> add(OutputDeviceFilter.deviceToken(key)) }
        }

    PreferenceSheetScaffold(
        title = stringResource(R.string.headset_device_filter_title),
        onDone = onClose,
    ) {
        Text(
            text = stringResource(R.string.headset_device_filter_apply_summary),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        AuroraSwitchRow(
            title = stringResource(R.string.headset_device_filter_apply_title),
            checked = enabled,
            onCheckedChange = { value ->
                enabled = value
                Preferences.headsetDeviceFilterEnabled = value
                if (value && tokens.isEmpty()) {
                    persistTokens(defaultSelection())
                }
            },
        )

        if (enabled) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            AuroraSectionHeader(stringResource(R.string.headset_device_filter_devices_title))
            PreferenceCheckRow(
                label = stringResource(R.string.audio_device_headset),
                checked = OutputDeviceFilter.wiredToken() in tokens,
                onCheckedChange = { checked ->
                    val token = OutputDeviceFilter.wiredToken()
                    persistTokens(if (checked) tokens + token else tokens - token)
                },
            )
            PreferenceCheckRow(
                label = stringResource(R.string.headset_device_filter_usb),
                checked = OutputDeviceFilter.usbTokens().any { it in tokens },
                onCheckedChange = { checked ->
                    val usbTokens = OutputDeviceFilter.usbTokens()
                    persistTokens(if (checked) tokens + usbTokens else tokens - usbTokens)
                },
            )
            bluetoothDevices.forEach { (device, key) ->
                PreferenceCheckRow(
                    label = bluetoothLabel(device),
                    checked = OutputDeviceFilter.deviceToken(key) in tokens,
                    onCheckedChange = { checked ->
                        val token = OutputDeviceFilter.deviceToken(key)
                        persistTokens(if (checked) tokens + token else tokens - token)
                    },
                )
            }
            savedBluetoothTokens.forEach { token ->
                PreferenceCheckRow(
                    label =
                        stringResource(
                            R.string.headset_device_filter_saved_bluetooth,
                            OutputDeviceFilter.tokenSuffix(token),
                        ),
                    checked = true,
                    onCheckedChange = { checked ->
                        if (!checked) persistTokens(tokens - token)
                    },
                )
            }
            if (bluetoothDevices.isEmpty() && savedBluetoothTokens.isEmpty()) {
                Text(
                    text = stringResource(R.string.headset_device_filter_no_bluetooth),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                text = stringResource(R.string.headset_device_filter_selection_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        TextButton(
            onClick = {
                Preferences.resetHeadsetDeviceFilter()
                enabled = Preferences.headsetDeviceFilterEnabled
                tokens = Preferences.headsetDeviceFilterTokens
            },
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Text(stringResource(R.string.headset_mapping_reset))
        }
    }
}

@Composable
private fun bluetoothLabel(device: AudioDevice): String {
    val context = LocalContext.current
    return device.getDeviceName(context)
}
