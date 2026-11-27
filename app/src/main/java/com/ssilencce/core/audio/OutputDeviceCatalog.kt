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

package com.ssilencce.core.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.content.getSystemService
import com.ssilencce.core.model.audiodevice.AudioDevice
import com.ssilencce.core.model.audiodevice.AudioDeviceKeyPolicy
import com.ssilencce.core.model.audiodevice.AudioDeviceType
import com.ssilencce.core.model.audiodevice.getDeviceType

/**
 * Read-only catalog of the audio outputs Android currently reports.
 *
 * Routing policies cannot rely on the MediaRouter selected route alone: it can keep reporting the
 * built-in speaker while a wired headset is the active output. [AudioManager] lists every connected
 * output, and [AudioDeviceType] declaration order doubles as the routing priority (Bluetooth before
 * USB before wired before speaker).
 */
object OutputDeviceCatalog {
    fun availableOutputDevices(context: Context): List<AudioDevice> =
        runCatching {
            context
                .getSystemService<AudioManager>()
                ?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                ?.map { it.toAudioDevice() }
                ?.distinctBy { it.type to it.deviceKey }
                .orEmpty()
        }.getOrDefault(emptyList())

    fun currentOutputDevice(context: Context): AudioDevice? =
        availableOutputDevices(context)
            .filter { it.type != AudioDeviceType.Unknown }
            .minByOrNull { AudioDeviceType.entries.indexOf(it.type) }

    /**
     * Descriptor for a Bluetooth A2DP connection broadcast. The key hashes the address when the
     * platform exposes it, falling back to the advertised name exactly like the catalog does.
     */
    fun bluetoothA2dpDevice(
        address: String?,
        name: String?,
    ): AudioDevice {
        val productName = name?.takeIf { it.isNotBlank() }
        val identity = address?.takeIf { it.isNotBlank() } ?: productName
        return AudioDevice(
            type = AudioDeviceType.BluetoothA2dp,
            productName = productName,
            deviceKey = AudioDeviceKeyPolicy.opaqueKey(AudioDeviceType.BluetoothA2dp.name, identity),
        )
    }

    fun wiredHeadsetDevice(): AudioDevice = AudioDevice(AudioDeviceType.Headset, null)

    private fun AudioDeviceInfo.toAudioDevice(): AudioDevice {
        val type = getDeviceType()
        val name = productName?.toString()?.takeIf { it.isNotBlank() }
        val identity =
            when (type) {
                AudioDeviceType.BluetoothA2dp,
                AudioDeviceType.UsbHeadset,
                AudioDeviceType.UsbDevice,
                -> addressOrNull() ?: name

                else -> null
            }
        return AudioDevice(
            type = type,
            productName = name,
            deviceKey =
                if (type.isProduct) {
                    AudioDeviceKeyPolicy.opaqueKey(type.name, identity)
                } else {
                    null
                },
        )
    }

    private fun AudioDeviceInfo.addressOrNull(): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { address }.getOrNull()?.takeIf { it.isNotBlank() }
        } else {
            null
        }
}
