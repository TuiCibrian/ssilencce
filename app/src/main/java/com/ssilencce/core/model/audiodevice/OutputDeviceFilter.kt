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

package com.ssilencce.core.model.audiodevice

/**
 * Pure allow-list policy for output-device scoped playback behavior (headset button mapping and
 * resume-on-connect).
 *
 * Tokens are either a broad [AudioDeviceType] (`type:Headset`) or a specific opaque device key
 * (`device:<AudioDeviceKeyPolicy key>`). No raw Bluetooth address or product name is persisted.
 * An empty token set means "all devices", which keeps the legacy behavior.
 */
object OutputDeviceFilter {
    private const val TYPE_PREFIX = "type:"
    private const val DEVICE_PREFIX = "device:"

    fun typeToken(type: AudioDeviceType): String = TYPE_PREFIX + type.name

    fun deviceToken(deviceKey: String): String = DEVICE_PREFIX + deviceKey

    fun usbTokens(): Set<String> =
        setOf(
            typeToken(AudioDeviceType.UsbHeadset),
            typeToken(AudioDeviceType.UsbDevice),
        )

    fun wiredToken(): String = typeToken(AudioDeviceType.Headset)

    fun allows(
        tokens: Set<String>,
        device: AudioDevice,
    ): Boolean =
        typeToken(device.type) in tokens ||
            (device.deviceKey != null && deviceToken(device.deviceKey) in tokens)

    /**
     * Counts user-visible selections: wired and USB categories count once even when USB covers
     * two underlying media types, and each specific device counts once.
     */
    fun selectionCount(tokens: Set<String>): Int {
        var count = 0
        if (wiredToken() in tokens) count++
        if (usbTokens().any { it in tokens }) count++
        count += tokens.count { it.startsWith(DEVICE_PREFIX) }
        return count
    }

    fun isSpecificDeviceToken(token: String): Boolean = token.startsWith(DEVICE_PREFIX)

    /** Short opaque suffix for showing a saved device that is not currently connected. */
    fun tokenSuffix(token: String): String =
        token
            .substringAfterLast(':')
            .takeLast(6)
            .uppercase()
}
