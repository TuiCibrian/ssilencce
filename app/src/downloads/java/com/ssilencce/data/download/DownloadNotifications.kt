/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 */

package com.ssilencce.data.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.ForegroundInfo
import com.ssilencce.R
import com.ssilencce.core.model.download.DownloadJob
import com.ssilencce.core.model.download.DownloadStage
import com.ssilencce.util.Preferences

/**
 * Foreground notification for the download worker (dataSync type): overall
 * queue progress plus Pause/Cancel actions handled by [DownloadActionReceiver].
 */
internal object DownloadNotifications {
    internal const val NOTIFICATION_ID = 7421
    private const val CHANNEL_ID = "downloads"

    fun foregroundInfo(
        context: Context,
        manager: WorkDownloadManager,
    ): ForegroundInfo {
        val notification = build(context, manager.snapshot())
        val type =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
        return ForegroundInfo(NOTIFICATION_ID, notification, type)
    }

    fun build(
        context: Context,
        jobs: List<DownloadJob>,
    ): Notification {
        ensureChannel(context)
        val relevant =
            jobs.filter {
                it.stage != DownloadStage.Failed && it.stage != DownloadStage.Cancelled
            }
        val done = relevant.count { it.stage == DownloadStage.Done }
        val activeProgress =
            relevant
                .filter { it.stage !in TERMINAL_STAGES }
                .sumOf { it.progress.toDouble() }
        val overall =
            if (relevant.isEmpty()) {
                0f
            } else {
                ((done + activeProgress) / relevant.size).toFloat().coerceIn(0f, 1f)
            }
        val current = relevant.firstOrNull { it.stage !in TERMINAL_STAGES }
        val paused = Preferences.downloadsPaused
        val title =
            when {
                paused -> context.getString(R.string.downloads_notification_paused)
                current == null -> context.getString(R.string.downloads_notification_title)
                else -> context.getString(R.string.downloads_notification_title)
            }
        val waitingForWifi =
            !paused && current != null && Preferences.downloadsWifiOnly && !DownloadWifi.isConnected(context)
        val textParts =
            buildList {
                if (waitingForWifi) {
                    add(context.getString(R.string.downloads_notification_waiting_for_wifi))
                }
                current
                    ?.metadata
                    ?.title
                    ?.takeIf { it.isNotBlank() }
                    ?.let { add(it) }
                add("${(overall * 100).toInt()}%")
            }
        val contentIntent =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { intent ->
                intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                PendingIntent.getActivity(
                    context,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }
        return NotificationCompat
            .Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(textParts.joinToString(" · "))
            .setProgress(100, (overall * 100).toInt(), relevant.isEmpty())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .apply { contentIntent?.let { setContentIntent(it) } }
            .addAction(
                NotificationCompat.Action(
                    android.R.drawable.ic_media_pause,
                    context.getString(R.string.downloads_action_pause),
                    actionIntent(context, DownloadActionReceiver.ACTION_PAUSE, 1),
                ),
            ).addAction(
                NotificationCompat.Action(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    context.getString(R.string.downloads_action_cancel),
                    actionIntent(context, DownloadActionReceiver.ACTION_CANCEL_ALL, 2),
                ),
            ).build()
    }

    private fun actionIntent(
        context: Context,
        action: String,
        requestCode: Int,
    ): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, DownloadActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.downloads_notification_channel),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
    }

    private val TERMINAL_STAGES =
        setOf(DownloadStage.Done, DownloadStage.Skipped, DownloadStage.Failed, DownloadStage.Cancelled)
}

/** Shared Wi-Fi reachability check for the notification (the manager owns the queue gate). */
internal object DownloadWifi {
    fun isConnected(context: Context): Boolean {
        val manager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}
