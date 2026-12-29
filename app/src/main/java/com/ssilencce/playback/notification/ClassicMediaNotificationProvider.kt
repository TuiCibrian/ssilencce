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

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.LruCache
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.IconCompat
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.FutureCallback
import com.google.common.util.concurrent.Futures
import com.ssilencce.R
import com.ssilencce.core.model.PaletteColor
import com.ssilencce.core.model.player.NotificationBackgroundMode
import com.ssilencce.core.palette.PaletteProcessor
import com.ssilencce.core.palette.PlayerBackgroundColor
import com.ssilencce.data.local.room.SongAppearanceDao
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.resolveColor
import com.ssilencce.playback.Playback
import com.ssilencce.util.GhostMode
import com.ssilencce.util.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Arrays
import java.util.Locale

/**
 * Renders the Classic notification style.
 *
 * Android 13 and later replace MediaStyle notifications with the system media-controls card and
 * ignore custom media layouts. Classic therefore posts a plain notification with
 * [NotificationCompat.DecoratedCustomViewStyle] and explicit custom content views, so the app
 * keeps full control of the layout on API 33-36. The MediaSession itself is untouched, so
 * Bluetooth, headset buttons, Android Auto and widgets keep working.
 *
 * Artwork and palette extraction are asynchronous and cached; a rebuild only reconstructs the
 * RemoteViews. The seek-bar refresh loop lives in the playback service and runs only while
 * playing with an interactive screen.
 */
@UnstableApi
class ClassicMediaNotificationProvider(
    context: Context,
    private val notificationIdProvider: (MediaSession) -> Int,
    private val channelId: String,
    @StringRes private val channelNameResourceId: Int,
    private val favoriteStateProvider: () -> Boolean,
    private val seekControlsAvailableProvider: () -> Boolean,
    private val songAppearanceDao: SongAppearanceDao,
) : MediaNotification.Provider {
    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val artworkCache = LruCache<String, Bitmap>(MAX_CACHED_ARTWORK)
    private val failedArtworkKeys = mutableSetOf<String>()

    private var cachedPaletteKey: String? = null
    private var cachedPalette: PaletteColor? = null
    private var cachedUpNext: List<BoundUpNextItem> = emptyList()
    private var cachedUpNextGhostFiltering: Boolean = false
    private var upNextDirty = true
    private var observedPlayer: Player? = null
    private var artworkLoadingKey: String? = null
    private var paletteLoadingKey: String? = null
    private var rebuildsSuspended = false

    private var appearanceRevision: Long = Long.MIN_VALUE
    private var appearanceSongId: Long? = null
    private var appearanceColor: Int? = null
    private var appearanceLoadingId: Long? = null

    private var lastSession: MediaSession? = null
    private var lastActionFactory: MediaNotification.ActionFactory? = null
    private var lastCallback: MediaNotification.Provider.Callback? = null

    /**
     * Marks the Up next list for a rebuild only on real queue/media-item changes. The notification
     * is recreated once per second for the seek bar, so recomputing labels on every creation would
     * turn that refresh loop into polling; player events keep the list event-driven instead.
     */
    private val upNextListener =
        object : Player.Listener {
            override fun onEvents(
                player: Player,
                events: Player.Events,
            ) {
                val queueChanged =
                    events.containsAny(
                        Player.EVENT_TIMELINE_CHANGED,
                        Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_MEDIA_METADATA_CHANGED,
                        Player.EVENT_REPEAT_MODE_CHANGED,
                        Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                    )
                if (queueChanged) {
                    upNextDirty = true
                }
            }
        }

    override fun createNotification(
        session: MediaSession,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback,
    ): MediaNotification {
        lastSession = session
        lastActionFactory = actionFactory
        lastCallback = onNotificationChangedCallback

        val player = session.player
        observeQueue(player)
        val metadata =
            if (player.isCommandAvailable(Player.COMMAND_GET_METADATA)) {
                player.mediaMetadata
            } else {
                null
            }
        val ghostPlayback = isGhostPlayback(player)
        val artworkKey = if (ghostPlayback) null else artworkKey(metadata)
        val artwork = artworkKey?.let(artworkCache::get)
        if (!ghostPlayback && artwork == null) {
            requestArtwork(session, metadata, artworkKey)
        }
        if (!ghostPlayback) {
            computePaletteIfNeeded(artwork, artworkKey)
        }

        val showPauseButton = !Util.shouldShowPlayButton(player, session.showPlayButtonIfPlaybackIsSuppressed)
        val content =
            ClassicNotificationContent(
                title =
                    if (ghostPlayback) {
                        appContext.getString(R.string.ghost_hidden_track)
                    } else {
                        metadata?.title?.toString() ?: metadata?.displayTitle?.toString().orEmpty()
                    },
                subtitle =
                    if (ghostPlayback) {
                        appContext.getString(R.string.ghost_mode_title)
                    } else {
                        metadata?.artist?.toString()?.takeIf { it.isNotBlank() }
                            ?: metadata?.albumTitle?.toString().orEmpty()
                    },
                artwork = if (ghostPlayback) null else artwork,
                colors = resolveColors(artworkKey, player),
                previous = buildAction(PlaybackCommand.Previous, session, actionFactory, showPauseButton),
                playPause = buildAction(PlaybackCommand.PlayPause, session, actionFactory, showPauseButton),
                next = buildAction(PlaybackCommand.Next, session, actionFactory, showPauseButton),
                favorite = buildAction(PlaybackCommand.Favorite, session, actionFactory, showPauseButton),
                close = buildAction(PlaybackCommand.Close, session, actionFactory, showPauseButton),
                durationMs = player.duration.coerceAtLeast(0L),
                positionMs = player.currentPosition.coerceAtLeast(0L),
                showProgress =
                    player.duration > 0L &&
                        seekControlsAvailableProvider(),
                upNext =
                    if (Preferences.notificationClassicUpNext && !ghostPlayback) {
                        resolveUpNext(player, session, actionFactory)
                    } else {
                        emptyList()
                    },
                ongoing = player.playWhenReady,
                contentIntent = session.sessionActivity,
            )
        val notification = buildNotification(session, actionFactory, content)
        return MediaNotification(notificationIdProvider(session), notification)
    }

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: Bundle,
    ): Boolean = false

    override fun getNotificationChannelInfo(): MediaNotification.Provider.NotificationChannelInfo =
        MediaNotification.Provider.NotificationChannelInfo(
            channelId,
            appContext.getString(channelNameResourceId),
        )

    /** Releases the provider scope and its artwork caches. */
    fun release() {
        scope.cancel()
        observedPlayer?.let { player -> runCatching { player.removeListener(upNextListener) } }
        observedPlayer = null
        artworkCache.evictAll()
        failedArtworkKeys.clear()
        cachedPaletteKey = null
        cachedPalette = null
        cachedUpNext = emptyList()
        cachedUpNextGhostFiltering = false
        upNextDirty = true
        artworkLoadingKey = null
        paletteLoadingKey = null
        appearanceRevision = Long.MIN_VALUE
        appearanceSongId = null
        appearanceColor = null
        appearanceLoadingId = null
        lastSession = null
        lastActionFactory = null
        lastCallback = null
        rebuildsSuspended = false
    }

    /**
     * Blocks asynchronous artwork/palette rebuilds while the notification is closed. Automatic
     * updates are already gated by the service; this prevents a late bitmap callback from
     * recreating the notification through [MediaNotification.Provider.Callback] while the
     * activity still keeps the service bound.
     */
    fun suspendRebuilds() {
        rebuildsSuspended = true
    }

    /** Allows artwork/palette rebuilds again when playback is explicitly resumed. */
    fun resumeRebuilds() {
        rebuildsSuspended = false
    }

    private fun buildNotification(
        session: MediaSession,
        actionFactory: MediaNotification.ActionFactory,
        content: ClassicNotificationContent,
    ): Notification {
        val builder =
            NotificationCompat
                .Builder(appContext, channelId)
                .setContentTitle(content.title)
                .setContentText(content.subtitle)
                .setDeleteIntent(actionFactory.createNotificationDismissalIntent(session))
                .setOnlyAlertOnce(true)
                .setSmallIcon(R.drawable.ic_stat_music_playback)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(content.ongoing)
                .setShowWhen(false)
                .setGroup(DefaultMediaNotificationProvider.GROUP_KEY)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(buildSmallView(content))
                .setCustomBigContentView(buildBigView(content))
        content.contentIntent?.let(builder::setContentIntent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return builder.build()
    }

    private fun buildSmallView(content: ClassicNotificationContent): RemoteViews =
        RemoteViews(appContext.packageName, R.layout.notification_classic_small).apply {
            bindCommon(this, content)
            bindAction(this, R.id.notification_classic_previous, content.previous, content.colors.icon)
            bindAction(this, R.id.notification_classic_play_pause, content.playPause, content.colors.icon)
            bindAction(this, R.id.notification_classic_next, content.next, content.colors.icon)
            bindAction(this, R.id.notification_classic_close, content.close, content.colors.icon)
        }

    private fun buildBigView(content: ClassicNotificationContent): RemoteViews =
        RemoteViews(appContext.packageName, R.layout.notification_classic).apply {
            bindCommon(this, content)
            bindAction(this, R.id.notification_classic_favorite, content.favorite, content.colors.icon)
            bindAction(this, R.id.notification_classic_previous, content.previous, content.colors.icon)
            bindAction(this, R.id.notification_classic_play_pause, content.playPause, content.colors.icon)
            bindAction(this, R.id.notification_classic_next, content.next, content.colors.icon)
            bindAction(this, R.id.notification_classic_close, content.close, content.colors.icon)
            bindProgress(this, content)
            bindUpNext(this, content)
        }

    private fun bindCommon(
        views: RemoteViews,
        content: ClassicNotificationContent,
    ) {
        views.setInt(R.id.notification_classic_root, "setBackgroundColor", content.colors.background)
        content.contentIntent?.let { intent ->
            views.setOnClickPendingIntent(R.id.notification_classic_root, intent)
        }
        val artwork = content.artwork
        if (artwork == null) {
            views.setViewVisibility(R.id.notification_classic_artwork, View.GONE)
        } else {
            views.setViewVisibility(R.id.notification_classic_artwork, View.VISIBLE)
            views.setImageViewBitmap(R.id.notification_classic_artwork, artwork)
        }
        views.setTextViewText(R.id.notification_classic_title, content.title)
        views.setTextColor(R.id.notification_classic_title, content.colors.title)
        views.setTextViewText(R.id.notification_classic_subtitle, content.subtitle)
        views.setTextColor(R.id.notification_classic_subtitle, content.colors.subtitle)
    }

    private fun bindProgress(
        views: RemoteViews,
        content: ClassicNotificationContent,
    ) {
        if (!content.showProgress || content.durationMs <= 0L) {
            views.setViewVisibility(R.id.notification_classic_progress, View.INVISIBLE)
            views.setViewVisibility(R.id.notification_classic_elapsed, View.INVISIBLE)
            views.setViewVisibility(R.id.notification_classic_duration, View.INVISIBLE)
            return
        }
        val max = content.durationMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val progress = content.positionMs.coerceIn(0L, content.durationMs).toInt()
        views.setProgressBar(R.id.notification_classic_progress, max, progress, false)
        views.setViewVisibility(R.id.notification_classic_progress, View.VISIBLE)
        views.setViewVisibility(R.id.notification_classic_elapsed, View.VISIBLE)
        views.setViewVisibility(R.id.notification_classic_duration, View.VISIBLE)
        views.setTextViewText(R.id.notification_classic_elapsed, formatTime(content.positionMs))
        views.setTextViewText(R.id.notification_classic_duration, formatTime(content.durationMs))
        views.setTextColor(R.id.notification_classic_elapsed, content.colors.subtitle)
        views.setTextColor(R.id.notification_classic_duration, content.colors.subtitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(
                R.id.notification_classic_progress,
                "setProgressTintList",
                ColorStateList.valueOf(content.colors.icon),
            )
            views.setColorStateList(
                R.id.notification_classic_progress,
                "setProgressBackgroundTintList",
                ColorStateList.valueOf(ColorUtils.setAlphaComponent(content.colors.icon, PROGRESS_TRACK_ALPHA)),
            )
        }
    }

    private fun bindUpNext(
        views: RemoteViews,
        content: ClassicNotificationContent,
    ) {
        if (content.upNext.isEmpty()) {
            views.setViewVisibility(R.id.notification_classic_up_next_container, View.GONE)
            return
        }
        views.setViewVisibility(R.id.notification_classic_up_next_container, View.VISIBLE)
        views.setTextViewText(R.id.notification_classic_up_next_header, appContext.getString(R.string.notification_up_next))
        views.setTextColor(R.id.notification_classic_up_next_header, content.colors.subtitle)
        UP_NEXT_ROW_IDS.forEachIndexed { index, id ->
            val item = content.upNext.getOrNull(index)
            if (item == null) {
                views.setViewVisibility(id, View.GONE)
                return@forEachIndexed
            }
            views.setViewVisibility(id, View.VISIBLE)
            views.setTextViewText(id, item.text)
            views.setTextColor(id, content.colors.title)
            views.setContentDescription(
                id,
                appContext.getString(R.string.notification_up_next_item_action, item.text),
            )
            item.clickIntent?.let { intent ->
                views.setOnClickPendingIntent(id, intent)
            }
        }
    }

    private fun resolveUpNext(
        player: Player,
        session: MediaSession,
        actionFactory: MediaNotification.ActionFactory,
    ): List<BoundUpNextItem> {
        val ghostFiltering = GhostMode.isFilteringActive
        if (!upNextDirty && ghostFiltering == cachedUpNextGhostFiltering) {
            return cachedUpNext
        }
        val items =
            ClassicUpNext.entries(player).map { entry ->
                val label =
                    if (entry.isGhost) {
                        appContext.getString(R.string.ghost_hidden_track)
                    } else {
                        entry.title
                    }
                val text =
                    if (entry.isGhost || entry.artist.isNullOrBlank()) {
                        label
                    } else {
                        appContext.getString(R.string.notification_upcoming_item, label, entry.artist)
                    }
                val extras =
                    Bundle().apply {
                        putInt(Playback.EXTRA_QUEUE_INDEX, entry.queueIndex)
                        putString(Playback.EXTRA_QUEUE_MEDIA_ID, entry.mediaId)
                    }
                val action =
                    actionFactory.createCustomAction(
                        session,
                        IconCompat.createWithResource(appContext, R.drawable.ic_stat_music_playback),
                        text,
                        Playback.SELECT_QUEUE_ITEM,
                        extras,
                    )
                BoundUpNextItem(text, action.actionIntent)
            }
        cachedUpNextGhostFiltering = ghostFiltering
        cachedUpNext = items
        upNextDirty = false
        return items
    }

    /**
     * Attaches the queue listener to the player currently backing the notification. The session
     * player changes during Cast handoff, so the listener follows it.
     */
    private fun observeQueue(player: Player) {
        if (observedPlayer === player) return
        observedPlayer?.let { previous -> runCatching { previous.removeListener(upNextListener) } }
        observedPlayer = player
        player.addListener(upNextListener)
        upNextDirty = true
    }

    private fun bindAction(
        views: RemoteViews,
        id: Int,
        spec: ActionSpec?,
        iconColor: Int,
    ) {
        if (spec == null) {
            views.setViewVisibility(id, View.GONE)
            return
        }
        views.setViewVisibility(id, View.VISIBLE)
        views.setImageViewResource(id, spec.iconRes)
        views.setInt(id, "setColorFilter", iconColor)
        spec.action.actionIntent?.let { intent ->
            views.setOnClickPendingIntent(id, intent)
        }
        views.setContentDescription(id, spec.action.title)
    }

    private fun buildAction(
        command: PlaybackCommand,
        session: MediaSession,
        actionFactory: MediaNotification.ActionFactory,
        showPauseButton: Boolean,
    ): ActionSpec? {
        val player = session.player
        val icon = IconCompat.createWithResource(appContext, iconResFor(command, showPauseButton))
        val title = appContext.getString(titleResFor(command))
        val action =
            when (command) {
                PlaybackCommand.Previous -> {
                    actionFactory.createMediaAction(
                        session,
                        icon,
                        title,
                        if (player.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)) {
                            Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
                        } else {
                            Player.COMMAND_SEEK_TO_PREVIOUS
                        },
                    )
                }

                PlaybackCommand.PlayPause -> {
                    actionFactory.createMediaAction(session, icon, title, Player.COMMAND_PLAY_PAUSE)
                }

                PlaybackCommand.Next -> {
                    actionFactory.createMediaAction(
                        session,
                        icon,
                        title,
                        if (player.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)) {
                            Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM
                        } else {
                            Player.COMMAND_SEEK_TO_NEXT
                        },
                    )
                }

                PlaybackCommand.Favorite -> {
                    actionFactory.createCustomAction(session, icon, title, Playback.TOGGLE_FAVORITE, Bundle.EMPTY)
                }

                PlaybackCommand.Close -> {
                    actionFactory.createCustomAction(session, icon, title, Playback.CLOSE_NOTIFICATION, Bundle.EMPTY)
                }
            }
        if (action.actionIntent == null) return null
        return ActionSpec(iconResFor(command, showPauseButton), action)
    }

    private fun iconResFor(
        command: PlaybackCommand,
        showPauseButton: Boolean,
    ): Int =
        when (command) {
            PlaybackCommand.Previous -> {
                R.drawable.ic_previous_24dp
            }

            PlaybackCommand.PlayPause -> {
                if (showPauseButton) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
            }

            PlaybackCommand.Next -> {
                R.drawable.ic_next_24dp
            }

            PlaybackCommand.Favorite -> {
                if (favoriteStateProvider()) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_outline_24dp
            }

            PlaybackCommand.Close -> {
                R.drawable.ic_close_24dp
            }
        }

    private fun titleResFor(command: PlaybackCommand): Int =
        when (command) {
            PlaybackCommand.Previous -> {
                R.string.action_previous
            }

            PlaybackCommand.PlayPause -> {
                R.string.action_play_pause
            }

            PlaybackCommand.Next -> {
                R.string.action_next
            }

            PlaybackCommand.Favorite -> {
                if (favoriteStateProvider()) {
                    R.string.notification_favorite_remove
                } else {
                    R.string.notification_favorite_add
                }
            }

            PlaybackCommand.Close -> {
                R.string.close_action
            }
        }

    private fun isGhostPlayback(player: Player): Boolean = (player.currentMediaItem?.localConfiguration?.tag as? Song)?.let(GhostMode::isGhostSong) == true

    private fun resolveColors(
        artworkKey: String?,
        player: Player,
    ): ClassicColors {
        val palette = cachedPalette
        val coverPalette =
            if (artworkKey != null && cachedPaletteKey == artworkKey) palette else null
        if (Preferences.notificationUseNowPlayingColor) {
            nowPlayingManualColor(player)?.let { manualColor ->
                val effective = PlayerBackgroundColor.effectivePalette(manualColor)
                return ClassicColors(
                    background = effective.backgroundColor,
                    title = effective.primaryTextColor,
                    subtitle = effective.secondaryTextColor,
                    icon = effective.primaryTextColor,
                )
            }
            if (coverPalette != null) {
                return ClassicColors(
                    background = coverPalette.backgroundColor,
                    title = coverPalette.primaryTextColor,
                    subtitle = coverPalette.secondaryTextColor,
                    icon = coverPalette.primaryTextColor,
                )
            }
            return themeColors()
        }
        val mode = Preferences.notificationBackgroundMode
        if (mode == NotificationBackgroundMode.Cover && coverPalette != null) {
            return ClassicColors(
                background = coverPalette.backgroundColor,
                title = coverPalette.primaryTextColor,
                subtitle = coverPalette.secondaryTextColor,
                icon = coverPalette.primaryTextColor,
            )
        }
        val customColor = Preferences.notificationCustomBackgroundColor
        if (mode == NotificationBackgroundMode.Custom && customColor != 0) {
            return ClassicColors.fromBackground(customColor)
        }
        val background =
            appContext.resolveColor(
                com.google.android.material.R.attr.colorSurfaceContainerHigh,
                Color.DKGRAY,
            )
        if (mode == NotificationBackgroundMode.Theme) {
            return themeColors()
        }
        return ClassicColors.fromBackground(background)
    }

    private fun themeColors(): ClassicColors =
        ClassicColors(
            background =
                appContext.resolveColor(
                    com.google.android.material.R.attr.colorSurfaceContainerHigh,
                    Color.DKGRAY,
                ),
            title = appContext.resolveColor(com.google.android.material.R.attr.colorOnSurface, Color.WHITE),
            subtitle =
                appContext.resolveColor(
                    com.google.android.material.R.attr.colorOnSurfaceVariant,
                    Color.LTGRAY,
                ),
            icon = appContext.resolveColor(com.google.android.material.R.attr.colorOnSurface, Color.WHITE),
        )

    /**
     * Per-song manual color for the notification background. The value is cached per song and
     * invalidated by [Preferences.songAppearanceRevision] so the seek-bar refresh loop never queries
     * the database.
     */
    private fun nowPlayingManualColor(player: Player): Int? {
        val revision = Preferences.songAppearanceRevision
        if (revision != appearanceRevision) {
            appearanceRevision = revision
            appearanceSongId = null
            appearanceColor = null
            appearanceLoadingId = null
        }
        val songId =
            (player.currentMediaItem?.localConfiguration?.tag as? Song)
                ?.id
                ?.takeIf { it > 0L }
                ?: return null
        if (appearanceSongId == songId) return appearanceColor
        if (appearanceLoadingId != songId) {
            appearanceLoadingId = songId
            scope.launch {
                val color =
                    runCatching { songAppearanceDao.appearance(songId)?.backgroundColor }
                        .getOrNull()
                if (appearanceLoadingId == songId) appearanceLoadingId = null
                val stillCurrent =
                    (observedPlayer?.currentMediaItem?.localConfiguration?.tag as? Song)?.id == songId
                if (stillCurrent) {
                    appearanceSongId = songId
                    appearanceColor = color
                    rebuild()
                }
            }
        }
        return null
    }

    private fun shouldUseCoverPalette(): Boolean =
        Preferences.notificationUseNowPlayingColor ||
            Preferences.notificationBackgroundMode == NotificationBackgroundMode.Cover

    private fun requestArtwork(
        session: MediaSession,
        metadata: MediaMetadata?,
        key: String?,
    ) {
        if (metadata == null || key == null) return
        if (key == artworkLoadingKey || key in failedArtworkKeys) return
        val future = session.bitmapLoader.loadBitmapFromMetadata(metadata) ?: return
        artworkLoadingKey = key
        Futures.addCallback(
            future,
            object : FutureCallback<Bitmap> {
                override fun onSuccess(result: Bitmap?) {
                    artworkLoadingKey = null
                    if (result == null) {
                        failedArtworkKeys += key
                        return
                    }
                    val scaled = scaleArtwork(result)
                    artworkCache.put(key, scaled)
                    if (shouldUseCoverPalette()) {
                        computePalette(key, scaled)
                    }
                    rebuild()
                }

                override fun onFailure(throwable: Throwable) {
                    artworkLoadingKey = null
                    failedArtworkKeys += key
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    private fun computePaletteIfNeeded(
        artwork: Bitmap?,
        key: String?,
    ) {
        if (artwork == null || key == null) return
        if (!shouldUseCoverPalette()) return
        if (cachedPaletteKey == key || paletteLoadingKey == key) return
        computePalette(key, artwork)
    }

    private fun computePalette(
        key: String,
        artwork: Bitmap,
    ) {
        if (paletteLoadingKey == key) return
        paletteLoadingKey = key
        scope.launch {
            val palette = PaletteProcessor.getPaletteColor(appContext, artwork)
            paletteLoadingKey = null
            if (artworkCache.get(key) == null) return@launch
            cachedPaletteKey = key
            cachedPalette = palette
            rebuild()
        }
    }

    private fun rebuild() {
        if (rebuildsSuspended) return
        val session = lastSession ?: return
        val actionFactory = lastActionFactory ?: return
        val callback = lastCallback ?: return
        callback.onNotificationChanged(
            createNotification(session, ImmutableList.of(), actionFactory, callback),
        )
    }

    private fun scaleArtwork(source: Bitmap): Bitmap {
        val maxSize =
            (MAX_ARTWORK_DP * appContext.resources.displayMetrics.density)
                .toInt()
                .coerceAtLeast(MIN_ARTWORK_PX)
        if (source.width <= maxSize && source.height <= maxSize) return source
        val scale = maxSize.toFloat() / maxOf(source.width, source.height)
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    }

    private fun artworkKey(metadata: MediaMetadata?): String? {
        if (metadata == null) return null
        metadata.artworkUri?.let { return it.toString() }
        metadata.artworkData?.let { return "data:${it.size}:${Arrays.hashCode(it)}" }
        return null
    }

    private fun formatTime(positionMs: Long): String {
        val totalSeconds = positionMs.coerceAtLeast(0L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
        }
    }

    private enum class PlaybackCommand {
        Previous,
        PlayPause,
        Next,
        Favorite,
        Close,
    }

    private data class ActionSpec(
        val iconRes: Int,
        val action: NotificationCompat.Action,
    )

    private data class ClassicNotificationContent(
        val title: String,
        val subtitle: String,
        val artwork: Bitmap?,
        val colors: ClassicColors,
        val previous: ActionSpec?,
        val playPause: ActionSpec?,
        val next: ActionSpec?,
        val favorite: ActionSpec?,
        val close: ActionSpec?,
        val durationMs: Long,
        val positionMs: Long,
        val showProgress: Boolean,
        val upNext: List<BoundUpNextItem>,
        val ongoing: Boolean,
        val contentIntent: PendingIntent?,
    )

    private data class BoundUpNextItem(
        val text: String,
        val clickIntent: PendingIntent?,
    )

    private data class ClassicColors(
        val background: Int,
        val title: Int,
        val subtitle: Int,
        val icon: Int,
    ) {
        companion object {
            fun fromBackground(background: Int): ClassicColors {
                val titleColor =
                    if (ColorUtils.calculateLuminance(background) > 0.5) {
                        Color.BLACK
                    } else {
                        Color.WHITE
                    }
                return ClassicColors(
                    background = background,
                    title = titleColor,
                    subtitle = ColorUtils.setAlphaComponent(titleColor, SUBTITLE_ALPHA),
                    icon = titleColor,
                )
            }
        }
    }

    private companion object {
        const val MAX_CACHED_ARTWORK = 3
        const val MAX_ARTWORK_DP = 160
        const val MIN_ARTWORK_PX = 128
        const val SUBTITLE_ALPHA = 184
        const val PROGRESS_TRACK_ALPHA = 77

        val UP_NEXT_ROW_IDS =
            intArrayOf(
                R.id.notification_classic_up_next_1,
                R.id.notification_classic_up_next_2,
                R.id.notification_classic_up_next_3,
            )
    }
}
