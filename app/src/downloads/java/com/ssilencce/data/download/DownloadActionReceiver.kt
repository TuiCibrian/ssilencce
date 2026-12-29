/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 */

package com.ssilencce.data.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/** Pause/Cancel actions of the download foreground notification. */
class DownloadActionReceiver :
    BroadcastReceiver(),
    KoinComponent {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val manager =
                    runCatching { get<WorkDownloadManager>() }.getOrNull()
                        ?: runCatching { get<DownloadManager>() as? WorkDownloadManager }.getOrNull()
                        ?: return@launch
                when (intent.action) {
                    ACTION_PAUSE -> manager.pauseAll()
                    ACTION_CANCEL_ALL -> manager.cancelAllActive()
                }
            } catch (throwable: Throwable) {
                Log.w(TAG, "Download action failed: ${throwable.javaClass.simpleName}")
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "DownloadActionReceiver"
        const val ACTION_PAUSE = "com.ssilencce.action.DOWNLOADS_PAUSE"
        const val ACTION_CANCEL_ALL = "com.ssilencce.action.DOWNLOADS_CANCEL_ALL"
    }
}
