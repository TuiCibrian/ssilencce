/*
 * Copyright (c) 2026 Christians MartÃ­nez Alvarado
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

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.ssilencce.R
import com.ssilencce.core.model.shuffle.ShuffleModeState
import com.ssilencce.data.model.Song
import com.ssilencce.playback.Playback
import com.ssilencce.playback.ShuffleStateHolder
import com.ssilencce.ui.screen.MainActivity
import com.ssilencce.util.GhostMode
import com.ssilencce.util.Preferences
import com.ssilencce.util.TagWebsiteFilter

/**
 * Media3 notification provider that renders the user-configured button layout.
 *
 * Media3's default provider always inserts previous/play-pause/next and only appends
 * preference buttons after them, so a fully configurable arrangement requires overriding
 * [getMediaButtons]. The compact-view indices are passed through the supported
 * [COMMAND_KEY_COMPACT_VIEW_INDEX] extra.
 */
@UnstableApi
class SsilencceMediaNotificationProvider(
    context: Context,
    notificationIdProvider: DefaultMediaNotificationProvider.NotificationIdProvider,
    channelId: String,
    @StringRes channelNameResourceId: Int,
    private val favoriteStateProvider: () -> Boolean,
    private val seekControlsAvailableProvider: () -> Boolean,
) : DefaultMediaNotificationProvider(
        context,
        notificationIdProvider,
        channelId,
        channelNameResourceId,
    ) {
    private val appContext: Context = context
    private var ghostPlayback = false

    override fun getNotificationContentTitle(metadata: MediaMetadata): CharSequence =
        if (ghostPlayback) {
            appContext.getString(R.string.ghost_hidden_track)
        } else {
            val title = super.getNotificationContentTitle(metadata) ?: ""
            val visibleTitle = title.toString()
            TagWebsiteFilter.forNowPlaying(visibleTitle)?.takeIf { it != visibleTitle } ?: title
        }

    override fun getNotificationContentText(metadata: MediaMetadata): CharSequence =
        if (ghostPlayback) {
            appContext.getString(R.string.ghost_mode_title)
        } else {
            val text = super.getNotificationContentText(metadata) ?: ""
            val visibleText = text.toString()
            TagWebsiteFilter.forNowPlaying(visibleText)?.takeIf { it != visibleText } ?: text
        }

    override fun getMediaButtons(
        session: MediaSession,
        playerCommands: Player.Commands,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        showPauseButton: Boolean,
    ): ImmutableList<CommandButton> {
        val buttons =
            SystemMediaButtons.build(
                context = appContext,
                layout = Preferences.notificationSystemButtonLayout,
                playerCommands = playerCommands,
                showPauseButton = showPauseButton,
                favorite = favoriteStateProvider(),
                seekControlsAvailable = seekControlsAvailableProvider(),
                shuffleEnabled = session.player.shuffleModeEnabled,
                randomize = session.player.shuffleModeEnabled && ShuffleStateHolder.state == ShuffleModeState.Randomize,
                repeatAction = Playback.CYCLE_REPEAT,
                includeCompactIndices = true,
            )
        return if (buttons.isEmpty()) {
            super.getMediaButtons(session, playerCommands, mediaButtonPreferences, showPauseButton)
        } else {
            buttons
        }
    }

    override fun addNotificationActions(
        mediaSession: MediaSession,
        mediaButtons: ImmutableList<CommandButton>,
        builder: NotificationCompat.Builder,
        actionFactory: MediaNotification.ActionFactory,
    ): IntArray {
        ghostPlayback = isGhostPlayback(mediaSession.player)
        val compactIndices = IntArray(MAX_COMPACT_BUTTONS) { C.INDEX_UNSET }
        var hasCustomCompactIndices = false
        mediaButtons.forEachIndexed { index, commandButton ->
            val action =
                if (commandButton.sessionCommand?.customAction == Playback.CYCLE_REPEAT) {
                    repeatOptionsAction(commandButton)
                } else if (commandButton.sessionCommand != null) {
                    actionFactory.createCustomActionFromCustomCommandButton(mediaSession, commandButton)
                } else {
                    actionFactory.createMediaAction(
                        mediaSession,
                        IconCompat.createWithResource(appContext, commandButton.iconResId),
                        commandButton.displayName,
                        commandButton.playerCommand,
                    )
                }
            builder.addAction(action)
            val compactIndex =
                commandButton.extras.getInt(
                    COMMAND_KEY_COMPACT_VIEW_INDEX,
                    C.INDEX_UNSET,
                )
            if (compactIndex in compactIndices.indices) {
                hasCustomCompactIndices = true
                compactIndices[compactIndex] = index
            }
        }
        if (!hasCustomCompactIndices) {
            return IntArray(0)
        }
        return compactIndices
            .takeWhile { it != C.INDEX_UNSET }
            .toIntArray()
    }

    /**
     * Media3 renders the system notification itself, so its buttons only receive session-backed
     * PendingIntents from [MediaNotification.ActionFactory]. The repeat button opens the Repeat
     * options sheet, so it is added with a direct activity intent: starting MainActivity from the
     * service would be a notification trampoline, which Android 12+ blocks. Every other button
     * keeps its Media3 action.
     */
    private fun repeatOptionsAction(commandButton: CommandButton): NotificationCompat.Action =
        NotificationCompat.Action
            .Builder(
                IconCompat.createWithResource(appContext, commandButton.iconResId),
                commandButton.displayName,
                repeatOptionsPendingIntent(),
            ).build()

    private fun repeatOptionsPendingIntent(): PendingIntent =
        PendingIntent.getActivity(
            appContext,
            REPEAT_OPTIONS_REQUEST_CODE,
            Intent(appContext, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_REPEAT_OPTIONS
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun isGhostPlayback(player: Player): Boolean = (player.currentMediaItem?.localConfiguration?.tag as? Song)?.let(GhostMode::isGhostSong) == true

    private companion object {
        const val MAX_COMPACT_BUTTONS = 3
        const val REPEAT_OPTIONS_REQUEST_CODE = 4103
    }
}
