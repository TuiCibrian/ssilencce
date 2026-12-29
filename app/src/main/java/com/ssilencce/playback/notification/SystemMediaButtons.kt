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

package com.ssilencce.playback.notification

import android.content.Context
import android.os.Bundle
import androidx.annotation.StringRes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.SessionCommand
import com.google.common.collect.ImmutableList
import com.ssilencce.R
import com.ssilencce.core.model.player.NotificationButton
import com.ssilencce.core.model.player.NotificationButtonLayout
import com.ssilencce.playback.Playback
import com.ssilencce.playback.RepeatPolicy
import com.ssilencce.util.Preferences

/**
 * Builds the ordered System (native media card) buttons from the configured layout.
 *
 * Android 13+ SystemUI renders the native card from the session media button preferences, while
 * the notification actions are rendered by the Media3 provider. Both surfaces must use the same
 * layout, favorite state, close replacement and availability rules, so they share this builder.
 */
@UnstableApi
internal object SystemMediaButtons {
    const val MAX_COMPACT_BUTTONS = 3

    fun build(
        context: Context,
        layout: NotificationButtonLayout,
        playerCommands: Player.Commands,
        showPauseButton: Boolean,
        favorite: Boolean,
        seekControlsAvailable: Boolean,
        shuffleEnabled: Boolean,
        randomize: Boolean,
        repeatAction: String,
        includeCompactIndices: Boolean,
    ): ImmutableList<CommandButton> {
        val replaceClose = Preferences.notificationReplaceCloseWithAddToPlaylist
        val visibleButtons =
            layout.expanded
                .map { button ->
                    if (replaceClose && button == NotificationButton.Close) {
                        NotificationButton.AddToPlaylist
                    } else {
                        button
                    }
                }.distinct()
                .filter { isButtonAvailable(it, playerCommands, seekControlsAvailable) }
        if (visibleButtons.isEmpty()) {
            return ImmutableList.of()
        }
        val compactButtons = layout.compact.filter { it in visibleButtons }.take(MAX_COMPACT_BUTTONS)
        return ImmutableList.copyOf(
            visibleButtons.map { button ->
                val compactIndex =
                    if (includeCompactIndices) {
                        compactButtons.indexOf(button).takeIf { it >= 0 }
                    } else {
                        null
                    }
                buildButton(
                    context = context,
                    button = button,
                    showPauseButton = showPauseButton,
                    favorite = favorite,
                    shuffleEnabled = shuffleEnabled,
                    randomize = randomize,
                    repeatAction = repeatAction,
                    compactIndex = compactIndex,
                )
            },
        )
    }

    private fun isButtonAvailable(
        button: NotificationButton,
        playerCommands: Player.Commands,
        seekControlsAvailable: Boolean,
    ): Boolean =
        when (button) {
            NotificationButton.Previous -> {
                playerCommands.contains(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            }

            NotificationButton.Next -> {
                playerCommands.contains(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            }

            NotificationButton.PlayPause -> {
                playerCommands.contains(Player.COMMAND_PLAY_PAUSE)
            }

            NotificationButton.SeekForward -> {
                playerCommands.contains(Player.COMMAND_SEEK_FORWARD) && seekControlsAvailable
            }

            NotificationButton.SeekBackward -> {
                playerCommands.contains(Player.COMMAND_SEEK_BACK) && seekControlsAvailable
            }

            NotificationButton.Favorite,
            NotificationButton.Close,
            NotificationButton.AddToPlaylist,
            -> {
                playerCommands.contains(Player.COMMAND_GET_METADATA)
            }

            NotificationButton.Shuffle -> {
                playerCommands.contains(Player.COMMAND_SET_SHUFFLE_MODE)
            }

            NotificationButton.Repeat -> {
                playerCommands.contains(Player.COMMAND_SET_REPEAT_MODE)
            }

            NotificationButton.GhostSearch -> {
                Preferences.ghostModeEnabled
            }
        }

    private fun buildButton(
        context: Context,
        button: NotificationButton,
        showPauseButton: Boolean,
        favorite: Boolean,
        shuffleEnabled: Boolean,
        randomize: Boolean,
        repeatAction: String,
        compactIndex: Int?,
    ): CommandButton {
        val extras = compactExtras(compactIndex)
        return when (button) {
            NotificationButton.Previous -> {
                mediaButton(
                    context = context,
                    icon = CommandButton.ICON_PREVIOUS,
                    playerCommand = Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                    titleRes = R.string.action_previous,
                    extras = extras,
                )
            }

            NotificationButton.Next -> {
                mediaButton(
                    context = context,
                    icon = CommandButton.ICON_NEXT,
                    playerCommand = Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    titleRes = R.string.action_next,
                    extras = extras,
                )
            }

            NotificationButton.PlayPause -> {
                mediaButton(
                    context = context,
                    icon = if (showPauseButton) CommandButton.ICON_PAUSE else CommandButton.ICON_PLAY,
                    playerCommand = Player.COMMAND_PLAY_PAUSE,
                    titleRes = R.string.action_play_pause,
                    extras = extras,
                )
            }

            NotificationButton.SeekForward -> {
                mediaButton(
                    context = context,
                    icon = CommandButton.ICON_FAST_FORWARD,
                    playerCommand = Player.COMMAND_SEEK_FORWARD,
                    titleRes = R.string.action_seek_forward,
                    extras = extras,
                )
            }

            NotificationButton.SeekBackward -> {
                mediaButton(
                    context = context,
                    icon = CommandButton.ICON_REWIND,
                    playerCommand = Player.COMMAND_SEEK_BACK,
                    titleRes = R.string.action_seek_backward,
                    extras = extras,
                )
            }

            NotificationButton.Favorite -> {
                sessionButton(
                    context = context,
                    icon = if (favorite) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED,
                    action = Playback.TOGGLE_FAVORITE,
                    titleRes =
                        if (favorite) {
                            R.string.notification_favorite_remove
                        } else {
                            R.string.notification_favorite_add
                        },
                    extras = extras,
                    slots =
                        intArrayOf(
                            CommandButton.SLOT_BACK_SECONDARY,
                            CommandButton.SLOT_OVERFLOW,
                        ),
                )
            }

            NotificationButton.Close -> {
                sessionButton(
                    context = context,
                    icon = CommandButton.ICON_UNDEFINED,
                    customIconRes = R.drawable.ic_close_24dp,
                    action = Playback.CLOSE_NOTIFICATION,
                    titleRes = R.string.close_action,
                    extras = extras,
                    slots =
                        intArrayOf(
                            CommandButton.SLOT_FORWARD_SECONDARY,
                            CommandButton.SLOT_OVERFLOW,
                        ),
                )
            }

            NotificationButton.AddToPlaylist -> {
                sessionButton(
                    context = context,
                    icon = CommandButton.ICON_PLAYLIST_ADD,
                    action = Playback.ADD_TO_PLAYLIST,
                    titleRes = R.string.action_add_to_playlist,
                    extras = extras,
                )
            }

            NotificationButton.Shuffle -> {
                if (randomize) {
                    sessionButton(
                        context = context,
                        icon = CommandButton.ICON_UNDEFINED,
                        customIconRes = R.drawable.ic_randomize_24dp,
                        action = Playback.TOGGLE_SHUFFLE,
                        titleRes = R.string.randomize_on,
                        extras = extras,
                    )
                } else {
                    sessionButton(
                        context = context,
                        icon = CommandButton.ICON_UNDEFINED,
                        customIconRes =
                            if (shuffleEnabled) {
                                R.drawable.ic_shuffle_on_24dp
                            } else {
                                R.drawable.ic_play_in_order_24dp
                            },
                        action = Playback.TOGGLE_SHUFFLE,
                        titleRes = R.string.shuffle_mode,
                        extras = extras,
                    )
                }
            }

            NotificationButton.Repeat -> {
                repeatButton(
                    context = context,
                    repeatAction = repeatAction,
                    extras = extras,
                )
            }

            NotificationButton.GhostSearch -> {
                sessionButton(
                    context = context,
                    icon = CommandButton.ICON_UNDEFINED,
                    customIconRes = R.drawable.ic_visibility_off_24dp,
                    action = Playback.OPEN_GHOST_SEARCH,
                    titleRes = R.string.notification_button_ghost_search,
                    extras = extras,
                )
            }
        }
    }

    private fun repeatButton(
        context: Context,
        repeatAction: String,
        extras: Bundle,
    ): CommandButton {
        val state = Preferences.repeatState
        return when {
            state.songEnd == RepeatPolicy.SongEnd.RepeatSong -> {
                sessionButton(
                    context = context,
                    icon = CommandButton.ICON_REPEAT_ONE,
                    action = repeatAction,
                    titleRes = R.string.repeat_mode_one,
                    extras = extras,
                )
            }

            state.songEnd == RepeatPolicy.SongEnd.LoadNextAndPause -> {
                sessionButton(
                    context = context,
                    icon = CommandButton.ICON_UNDEFINED,
                    customIconRes = R.drawable.ic_repeat_pause_24dp,
                    action = repeatAction,
                    titleRes = R.string.repeat_mode_load_next_pause,
                    extras = extras,
                )
            }

            state.songEnd == RepeatPolicy.SongEnd.StopAfterSong -> {
                sessionButton(
                    context = context,
                    icon = CommandButton.ICON_UNDEFINED,
                    customIconRes = R.drawable.ic_stop_circle_24dp,
                    action = repeatAction,
                    titleRes = R.string.repeat_stop_after_this_song,
                    extras = extras,
                )
            }

            state.queueEnd == RepeatPolicy.QueueEnd.RepeatQueue -> {
                sessionButton(
                    context = context,
                    icon = CommandButton.ICON_REPEAT_ALL,
                    action = repeatAction,
                    titleRes = R.string.repeat_mode_all,
                    extras = extras,
                )
            }

            else -> {
                sessionButton(
                    context = context,
                    icon = CommandButton.ICON_REPEAT_OFF,
                    action = repeatAction,
                    titleRes = R.string.repeat_mode_off,
                    extras = extras,
                )
            }
        }
    }

    private fun mediaButton(
        context: Context,
        icon: Int,
        playerCommand: Int,
        @StringRes titleRes: Int,
        extras: Bundle,
    ): CommandButton =
        CommandButton
            .Builder(icon)
            .setPlayerCommand(playerCommand)
            .setDisplayName(context.getString(titleRes))
            .setExtras(extras)
            .build()

    private fun sessionButton(
        context: Context,
        icon: Int,
        action: String,
        @StringRes titleRes: Int,
        extras: Bundle,
        customIconRes: Int? = null,
        slots: IntArray = intArrayOf(),
    ): CommandButton =
        CommandButton
            .Builder(icon)
            .setSessionCommand(SessionCommand(action, Bundle.EMPTY))
            .setDisplayName(context.getString(titleRes))
            .apply {
                customIconRes?.let { setCustomIconResId(it) }
                if (slots.isNotEmpty()) setSlots(*slots)
            }.setExtras(extras)
            .build()

    private fun compactExtras(compactIndex: Int?): Bundle =
        Bundle().apply {
            if (compactIndex != null) {
                putInt(DefaultMediaNotificationProvider.COMMAND_KEY_COMPACT_VIEW_INDEX, compactIndex)
            }
        }
}
