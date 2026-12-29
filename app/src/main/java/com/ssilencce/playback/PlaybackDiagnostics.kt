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

package com.ssilencce.playback

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.content.getSystemService
import com.ssilencce.core.audio.OutputDeviceCatalog
import com.ssilencce.util.AppVisibility
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Bounded, persisted playback-transition diagnostics.
 *
 * Every transition and teardown appends one short line to an in-memory ring buffer (last
 * [MAX_ENTRIES]) and schedules a coalesced snapshot write on a dedicated single-thread executor;
 * the main thread never touches the log file. Snapshot fields capture the app visibility, screen
 * state and active output device type so background pauses can be diagnosed after the fact.
 *
 * The session marker is written while playback is active (intent to play) and is only removed on
 * a graceful stop or teardown. Finding it on the next process start records a
 * `PROCESS_RESTARTED` entry and arms the one-time background-death battery prompt.
 */
object PlaybackDiagnostics {
    private const val TAG = "PlaybackDiagnostics"
    const val MAX_ENTRIES = 200
    private const val MAX_LINE_LENGTH = 400
    private const val LOG_FILE_NAME = "playback_diagnostics.log"
    private const val SESSION_FILE_NAME = "playback_diagnostics.session"
    private const val DEATH_FILE_NAME = "playback_diagnostics.death"
    private const val CAUSE_SERVICE_DESTROYED = "service_destroyed"

    private val lock = Any()
    private val entries = ArrayDeque<String>()
    private val executor =
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "playback-diagnostics").apply { isDaemon = true }
        }
    private val flushQueued = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val dateFormat =
        ThreadLocal.withInitial {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
        }

    @Volatile
    private var appContext: Context? = null
    private var loaded = false
    private var sessionActive = false
    private var sessionLine: String? = null

    @Volatile
    private var pendingBackgroundDeath = false

    @Volatile
    private var backgroundDeathListener: (() -> Unit)? = null

    /** Registers a main-thread callback invoked when the asynchronous startup scan finds a death. */
    fun setBackgroundDeathListener(listener: (() -> Unit)?) {
        backgroundDeathListener = listener
    }

    private data class Snapshot(
        val timestampMs: Long,
        val visibility: String,
        val screen: String,
        val output: String,
    ) {
        val isBackground: Boolean
            get() = visibility != VISIBILITY_CONTENT_VISIBLE || screen == SCREEN_OFF

        fun encode(): String = "$timestampMs|$visibility|$screen|$output"

        fun decodeDetail(): String = "previous: visible=$visibility screen=$screen output=$output at=$timestampMs"
    }

    fun initialize(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    /**
     * Called once from Application.onCreate before any activity or playback service starts.
     * Reads the active-session/death markers on the diagnostics executor (never on main) and
     * publishes the one-shot background-death result asynchronously.
     */
    fun onProcessStarted(context: Context) {
        initialize(context)
        val dir = context.applicationContext.filesDir
        executor.execute {
            val sessionFile = File(dir, SESSION_FILE_NAME)
            val deathFile = File(dir, DEATH_FILE_NAME)
            val session = readTextOrNull(sessionFile)
            val death = readTextOrNull(deathFile)
            var backgroundDeath = false
            if (session != null) {
                val snapshot = decodeSnapshot(session)
                if (snapshot != null) {
                    record(
                        snapshot =
                            Snapshot(
                                timestampMs = System.currentTimeMillis(),
                                visibility = snapshot.visibility,
                                screen = snapshot.screen,
                                output = snapshot.output,
                            ),
                        event = "PROCESS_RESTARTED",
                        cause = "previous_process_ended",
                        detail = snapshot.decodeDetail(),
                    )
                    if (snapshot.isBackground) {
                        backgroundDeath = true
                    }
                } else {
                    record(event = "PROCESS_RESTARTED", cause = "previous_process_ended")
                }
                runCatching { sessionFile.delete() }
            }
            if (death != null) {
                val snapshot = decodeSnapshot(death)
                if (snapshot == null || snapshot.isBackground) {
                    backgroundDeath = true
                }
                runCatching { deathFile.delete() }
            }
            if (backgroundDeath) {
                publishBackgroundDeath()
            }
        }
    }

    private fun publishBackgroundDeath() {
        pendingBackgroundDeath = true
        if (backgroundDeathListener == null) return
        mainHandler.post {
            if (pendingBackgroundDeath) {
                backgroundDeathListener?.invoke()
            }
        }
    }

    /** Returns and clears the one-shot "background playback died" flag for this process. */
    fun consumeBackgroundPlaybackDeath(): Boolean {
        val value = pendingBackgroundDeath
        pendingBackgroundDeath = false
        return value
    }

    /** Appends a transition or event with a snapshot of the current device/app state. */
    fun record(
        event: String,
        cause: String = "-",
        detail: String? = null,
    ) {
        val snapshot = currentSnapshot()
        record(snapshot, event, cause, detail)
    }

    private fun record(
        snapshot: Snapshot,
        event: String,
        cause: String,
        detail: String?,
    ) {
        val line = format(snapshot, event, cause, detail)
        synchronized(lock) {
            entries.addLast(line)
            while (entries.size > MAX_ENTRIES) {
                entries.removeFirst()
            }
        }
        scheduleFlush()
    }

    /**
     * Marks whether playback is active (the user/system wants audio playing). While active a
     * small session marker is kept up to date off-main; if the process disappears without
     * teardown the next start records `PROCESS_RESTARTED`.
     */
    fun setSessionActive(active: Boolean) {
        synchronized(lock) {
            sessionActive = active
            sessionLine = if (active) currentSnapshot().encode() else null
        }
        scheduleFlush()
    }

    /** Refreshes visibility/screen/output snapshot of an already active session marker. */
    fun refreshSessionSnapshot() {
        val snapshot = currentSnapshot()
        synchronized(lock) {
            if (!sessionActive) return
            sessionLine = snapshot.encode()
        }
        scheduleFlush()
    }

    fun recordTeardown(
        cause: String,
        playbackActive: Boolean,
    ) {
        record(
            event = "SERVICE_TEARDOWN",
            cause = cause,
            detail = "playback_active=$playbackActive",
        )
        val unexpected = playbackActive && cause == CAUSE_SERVICE_DESTROYED
        if (unexpected) {
            val snapshot = currentSnapshot()
            if (snapshot.isBackground) {
                pendingBackgroundDeath = true
                appContext?.let { ctx ->
                    executor.execute {
                        runCatching {
                            writeAtomic(File(ctx.applicationContext.filesDir, DEATH_FILE_NAME), snapshot.encode())
                        }.onFailure { Log.w(TAG, "Unable to persist playback death marker", it) }
                    }
                }
            }
        }
        setSessionActive(false)
    }

    fun readEntries(): List<String> {
        val ctx = appContext
        synchronized(lock) {
            if (ctx != null && !loaded) {
                loadLocked(ctx)
            }
            return entries.toList()
        }
    }

    fun clear() {
        synchronized(lock) {
            entries.clear()
            loaded = true
        }
        scheduleFlush()
    }

    private fun currentSnapshot(): Snapshot {
        val ctx = appContext
        val visibility =
            when {
                AppVisibility.isAppContentVisible -> VISIBILITY_CONTENT_VISIBLE
                AppVisibility.isUiVisible -> VISIBILITY_UI_OVERLAY
                else -> VISIBILITY_BACKGROUND
            }
        val screen =
            if (ctx?.getSystemService<PowerManager>()?.isInteractive == true) {
                SCREEN_ON
            } else {
                SCREEN_OFF
            }
        val output =
            ctx?.let { context ->
                runCatching { OutputDeviceCatalog.currentOutputDevice(context)?.type?.name }.getOrNull()
            } ?: "Unknown"
        return Snapshot(
            timestampMs = System.currentTimeMillis(),
            visibility = visibility,
            screen = screen,
            output = output,
        )
    }

    private fun format(
        snapshot: Snapshot,
        event: String,
        cause: String,
        detail: String?,
    ): String {
        val timestamp = dateFormat.get()?.format(Date(snapshot.timestampMs)) ?: snapshot.timestampMs.toString()
        val line =
            buildString {
                append(timestamp)
                append(" | ")
                append(event)
                append(" | cause=")
                append(sanitize(cause))
                append(" | visible=")
                append(snapshot.visibility)
                append(" | screen=")
                append(snapshot.screen)
                append(" | output=")
                append(snapshot.output)
                if (!detail.isNullOrBlank()) {
                    append(" | ")
                    append(sanitize(detail))
                }
            }
        return if (line.length > MAX_LINE_LENGTH) line.substring(0, MAX_LINE_LENGTH) else line
    }

    private fun sanitize(value: String): String =
        value
            .replace('\r', ' ')
            .replace('\n', ' ')
            .replace('|', '/')
            .trim()

    private fun scheduleFlush() {
        if (!flushQueued.compareAndSet(false, true)) return
        executor.execute {
            flushQueued.set(false)
            flushNow()
        }
    }

    private fun flushNow() {
        val ctx = appContext ?: return
        val logLine: String
        val active: Boolean
        val marker: String?
        synchronized(lock) {
            if (!loaded) {
                loadLocked(ctx)
            }
            logLine = if (entries.isEmpty()) "" else entries.joinToString("\n") + "\n"
            active = sessionActive
            marker = sessionLine
        }
        val dir = ctx.applicationContext.filesDir
        runCatching {
            writeAtomic(File(dir, LOG_FILE_NAME), logLine)
            val sessionFile = File(dir, SESSION_FILE_NAME)
            if (active && marker != null) {
                writeAtomic(sessionFile, marker)
            } else if (sessionFile.exists()) {
                sessionFile.delete()
            }
        }.onFailure { Log.w(TAG, "Unable to persist playback diagnostics", it) }
    }

    private fun loadLocked(context: Context) {
        loaded = true
        val file = File(context.applicationContext.filesDir, LOG_FILE_NAME)
        val persisted =
            readTextOrNull(file)
                ?.lineSequence()
                ?.filter { it.isNotBlank() }
                ?.toList()
                ?: return
        if (persisted.isEmpty()) return
        val merged = ArrayDeque<String>(MAX_ENTRIES)
        persisted.takeLast(MAX_ENTRIES).forEach(merged::addLast)
        entries.forEach(merged::addLast)
        while (merged.size > MAX_ENTRIES) {
            merged.removeFirst()
        }
        entries.clear()
        entries.addAll(merged)
    }

    private fun readTextOrNull(file: File): String? =
        runCatching { if (file.isFile) file.readText(Charsets.UTF_8) else null }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }

    private fun writeAtomic(
        file: File,
        text: String,
    ) {
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.writeText(text, Charsets.UTF_8)
        if (!temp.renameTo(file)) {
            file.writeText(text, Charsets.UTF_8)
            runCatching { temp.delete() }
        }
    }

    private fun decodeSnapshot(raw: String): Snapshot? {
        val parts = raw.trim().split('|')
        if (parts.size < 4) return null
        val timestamp = parts[0].toLongOrNull() ?: return null
        return Snapshot(
            timestampMs = timestamp,
            visibility = parts[1],
            screen = parts[2],
            output = parts[3],
        )
    }

    private const val VISIBILITY_CONTENT_VISIBLE = "content_visible"
    private const val VISIBILITY_UI_OVERLAY = "ui_overlay"
    private const val VISIBILITY_BACKGROUND = "background"
    private const val SCREEN_ON = "on"
    private const val SCREEN_OFF = "off"
}
