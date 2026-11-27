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

package com.ssilencce.core.model.action

/**
 * What the dedicated Next/Previous media keys do while a headset mapping is active.
 */
enum class HeadsetNextPreviousMode {
    /** Keep the standard transport behavior: jump to the next/previous track. */
    SkipTracks,

    /** Seek by the configured Fast-forward/Rewind amounts on every press. */
    Seek,

    /**
     * Seek on long audio only, reusing the fast-forward/rewind availability rule
     * ([com.ssilencce.util.Preferences.isSeekControlsAvailable]); shorter tracks keep skipping.
     */
    SeekLongAudioOnly,
}
