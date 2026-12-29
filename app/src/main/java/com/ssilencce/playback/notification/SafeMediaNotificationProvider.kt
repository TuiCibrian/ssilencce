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

package com.ssilencce.playback.notification

import android.app.ForegroundServiceStartNotAllowedException
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList

/**
 * Wraps a Media3 notification provider so asynchronous notification rebuilds (artwork, palette
 * or per-song color callbacks) cannot crash the process or bypass the service notification gate.
 *
 * Media3's MediaNotificationManager catches a rejected foreground promotion only for updates that
 * go through MediaSessionService.onUpdateNotification(). A provider callback (for example
 * DefaultMediaNotificationProvider's bitmap future or the custom/classic rebuild coroutines)
 * reaches MediaNotificationManager.onNotificationUpdated() directly and calls
 * Service.startForeground()/Context.startForegroundService() outside any catch. On Android 12+
 * that rejects the promotion with ForegroundServiceStartNotAllowedException on the main thread.
 * This wrapper drops callbacks while the service notification must stay hidden, updates the
 * service's latest-notification cache, and converts a rejected promotion into the service's safe
 * notification-only fallback.
 */
@UnstableApi
class SafeMediaNotificationProvider(
    private val delegate: MediaNotification.Provider,
    private val isActive: () -> Boolean,
    private val shouldSuppressCallback: () -> Boolean,
    private val onNotificationBuilt: (MediaNotification) -> Unit,
    private val onForegroundStartNotAllowed: (MediaNotification) -> Unit,
) : MediaNotification.Provider {
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun createNotification(
        session: MediaSession,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback,
    ): MediaNotification {
        val safeCallback =
            MediaNotification.Provider.Callback { notification ->
                if (!isActive()) return@Callback
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    deliverCallback(notification, onNotificationChangedCallback)
                } else {
                    mainHandler.post {
                        if (isActive()) deliverCallback(notification, onNotificationChangedCallback)
                    }
                }
            }
        val notification =
            delegate.createNotification(
                session,
                mediaButtonPreferences,
                actionFactory,
                safeCallback,
            )
        if (isActive()) onNotificationBuilt(notification)
        return notification
    }

    private fun deliverCallback(
        notification: MediaNotification,
        onNotificationChangedCallback: MediaNotification.Provider.Callback,
    ) {
        onNotificationBuilt(notification)
        if (shouldSuppressCallback()) return
        try {
            onNotificationChangedCallback.onNotificationChanged(notification)
        } catch (error: RuntimeException) {
            if (ForegroundStartGuard.isForegroundStartNotAllowed(error)) {
                Log.w(TAG, "Media notification callback could not promote playback service", error)
                onForegroundStartNotAllowed(notification)
            } else {
                throw error
            }
        }
    }

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: Bundle,
    ): Boolean = delegate.handleCustomCommand(session, action, extras)

    override fun getNotificationChannelInfo(): MediaNotification.Provider.NotificationChannelInfo = delegate.getNotificationChannelInfo()

    private companion object {
        const val TAG = "SafeMediaNotification"
    }
}

/** API-guarded check for the Android 12+ foreground-service start rejection. */
internal object ForegroundStartGuard {
    fun isForegroundStartNotAllowed(error: Throwable): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && Api31.isForegroundStartNotAllowed(error)

    @RequiresApi(Build.VERSION_CODES.S)
    private object Api31 {
        fun isForegroundStartNotAllowed(error: Throwable): Boolean = error is ForegroundServiceStartNotAllowedException
    }
}
