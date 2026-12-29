/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 */

package com.ssilencce.data.download

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * Unique WorkManager host for the download queue. The work itself runs in
 * [WorkDownloadManager]; this worker wakes it, keeps the dataSync foreground
 * notification posted with overall progress, and returns when the queue is
 * idle. Cancelling this worker (constraint loss, a REPLACE, or a system stop)
 * pauses in-flight jobs resumably via [WorkDownloadManager.onHostLost] and
 * appends a successor host, so manager-scope work never continues unhosted.
 */
class DownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams),
    KoinComponent {
    override suspend fun doWork(): Result {
        val manager =
            runCatching { get<WorkDownloadManager>() }.getOrNull()
                ?: runCatching { get<DownloadManager>() as? WorkDownloadManager }.getOrNull()
                ?: run {
                    Log.w(TAG, "Download manager unavailable in worker")
                    return Result.failure()
                }
        manager.resumePending()
        runCatching {
            setForegroundAsync(DownloadNotifications.foregroundInfo(applicationContext, manager))
        }
        try {
            coroutineScope {
                val updates =
                    async {
                        manager.jobs
                            .map { jobs ->
                                jobs.joinToString(separator = "|") { "${it.id}:${it.stage}:${(it.progress * 100).toInt()}" }
                            }.distinctUntilChanged()
                            .collect {
                                // A failed notification refresh must never kill
                                // the host: the queue keeps running in the
                                // manager scope and the next tick retries.
                                runCatching {
                                    setForegroundAsync(DownloadNotifications.foregroundInfo(applicationContext, manager))
                                }
                            }
                    }
                try {
                    manager.awaitIdle()
                } finally {
                    updates.cancel()
                }
            }
        } catch (cancellation: CancellationException) {
            withContext(NonCancellable) { runCatching { manager.onHostLost() } }
            throw cancellation
        } catch (failure: Exception) {
            // Host failure (not a job failure): hand the queue back resumably
            // to a successor host and let WorkManager retry with backoff
            // instead of leaving persisted stages unhosted forever.
            Log.w(TAG, "Download host failed", failure)
            withContext(NonCancellable) { runCatching { manager.onHostLost() } }
            return Result.retry()
        }
        return Result.success()
    }

    private companion object {
        const val TAG = "DownloadWorker"
    }
}
