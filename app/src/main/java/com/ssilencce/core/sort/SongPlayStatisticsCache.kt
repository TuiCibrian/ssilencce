package com.ssilencce.core.sort

import android.os.SystemClock
import com.ssilencce.data.local.room.PlayCountDao
import com.ssilencce.data.local.room.SongPlayStatistics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * Short-lived, in-memory cache of the aggregate play statistics used by the play-count sort
 * keys and by the optional song-row info line.
 *
 * Sorting calls the blocking [snapshot] from an IO coroutine. UI binding uses
 * [snapshotOrEmpty] plus [ensureLoaded], so a list never blocks the main thread on the database.
 */
object SongPlayStatisticsCache : KoinComponent {
    private const val CACHE_TTL_MS = 5_000L

    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cached: Map<Long, SongPlayStatistics> = emptyMap()

    @Volatile
    private var hasSnapshot = false

    @Volatile
    private var loadedAt = 0L

    @Volatile
    private var refreshJob: Job? = null

    fun snapshot(): Map<Long, SongPlayStatistics> {
        val now = SystemClock.elapsedRealtime()
        if (hasSnapshot && now - loadedAt <= CACHE_TTL_MS) {
            return cached
        }
        synchronized(lock) {
            val current = SystemClock.elapsedRealtime()
            if (hasSnapshot && current - loadedAt <= CACHE_TTL_MS) {
                return cached
            }
            return queryStatistics().also { statistics ->
                cached = statistics
                loadedAt = SystemClock.elapsedRealtime()
                hasSnapshot = true
            }
        }
    }

    /** Latest loaded snapshot, or an empty map before the first background load completes. */
    fun snapshotOrEmpty(): Map<Long, SongPlayStatistics> = if (hasSnapshot) cached else emptyMap()

    /** Refreshes the snapshot in the background without blocking the caller. */
    fun ensureLoaded() {
        val now = SystemClock.elapsedRealtime()
        if (hasSnapshot && now - loadedAt <= CACHE_TTL_MS) return
        synchronized(lock) {
            val current = SystemClock.elapsedRealtime()
            if (hasSnapshot && current - loadedAt <= CACHE_TTL_MS) return
            if (refreshJob?.isActive == true) return
            refreshJob =
                scope.launch {
                    val statistics = loadStatistics()
                    synchronized(lock) {
                        cached = statistics
                        loadedAt = SystemClock.elapsedRealtime()
                        hasSnapshot = true
                    }
                }
        }
    }

    private fun queryStatistics(): Map<Long, SongPlayStatistics> = runBlocking { loadStatistics() }

    /** Drops the cached snapshot so a destructive statistics change is visible immediately. */
    fun invalidate() {
        synchronized(lock) {
            cached = emptyMap()
            hasSnapshot = false
            loadedAt = 0L
            refreshJob?.cancel()
            refreshJob = null
        }
    }

    private suspend fun loadStatistics(): Map<Long, SongPlayStatistics> =
        withContext(Dispatchers.IO) {
            get<PlayCountDao>()
                .allPlayStatistics()
                .associateBy { it.id }
        }
}
