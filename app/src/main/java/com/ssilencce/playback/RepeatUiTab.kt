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

package com.ssilencce.playback

/**
 * Which repeat editor the user last confirmed. The player shows one preset button in [Basic] and
 * the two independent song-end/queue-end buttons in [Advanced].
 */
enum class RepeatUiTab(
    val storageValue: String,
) {
    Basic("basic"),
    Advanced("advanced"),
    ;

    companion object {
        fun fromStorage(value: String?): RepeatUiTab? = entries.firstOrNull { it.storageValue == value }

        /**
         * Used until the user confirms a tab: a state that maps onto one of the three Basic presets
         * keeps the compact control, every other pair is an Advanced configuration.
         */
        fun defaultFor(state: RepeatPolicy.State): RepeatUiTab = if (state.basicPreset() != null) Basic else Advanced
    }
}

/** The three Basic presets shown in the compact repeat editor. */
enum class RepeatBasicPreset {
    RepeatSong,
    RepeatQueue,
    Off,
}

fun RepeatPolicy.State.basicPreset(): RepeatBasicPreset? =
    when {
        songEnd == RepeatPolicy.SongEnd.RepeatSong -> RepeatBasicPreset.RepeatSong

        songEnd == RepeatPolicy.SongEnd.PlayNext &&
            queueEnd == RepeatPolicy.QueueEnd.RepeatQueue -> RepeatBasicPreset.RepeatQueue

        songEnd == RepeatPolicy.SongEnd.PlayNext &&
            queueEnd == RepeatPolicy.QueueEnd.Stop -> RepeatBasicPreset.Off

        else -> null
    }
