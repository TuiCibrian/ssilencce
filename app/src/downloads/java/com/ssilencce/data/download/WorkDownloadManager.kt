/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 */

package com.ssilencce.data.download

import android.content.Context
import android.content.SharedPreferences
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.ssilencce.core.model.download.AudioStreamInfo
import com.ssilencce.core.model.download.DownloadCollection
import com.ssilencce.core.model.download.DownloadCollectionKind
import com.ssilencce.core.model.download.DownloadJob
import com.ssilencce.core.model.download.DownloadOutputPaths
import com.ssilencce.core.model.download.DownloadSource
import com.ssilencce.core.model.download.DownloadStage
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.DownloadWaitReason
import com.ssilencce.core.model.download.LibraryPresence
import com.ssilencce.core.model.download.LyricsStatus
import com.ssilencce.core.model.download.YtCandidate
import com.ssilencce.core.model.download.downloadsPresenceKey
import com.ssilencce.core.model.download.withCatalogEnrichment
import com.ssilencce.data.local.MetadataReader
import com.ssilencce.data.local.repository.PlaylistRepository
import com.ssilencce.data.local.repository.SongRepository
import com.ssilencce.data.local.room.DownloadJobDao
import com.ssilencce.data.local.room.DownloadJobEntity
import com.ssilencce.data.local.room.DownloadLyricsStatusDao
import com.ssilencce.data.local.room.DownloadLyricsStatusEntity
import com.ssilencce.data.local.room.PlaylistEntity
import com.ssilencce.data.mapper.toSongEntity
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.files.findSAFDocumentFile
import com.ssilencce.util.DOWNLOADS_PAUSED
import com.ssilencce.util.DOWNLOADS_WIFI_ONLY
import com.ssilencce.util.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

/**
 * Run-12 download pipeline (github/fdroid only): owns the persisted queue and
 * runs each job match -> download -> transcode -> tags -> lyrics -> verify ->
 * library copy -> rescan -> playlist, persisting the stage after every step so
 * a killed process resumes from the last completed step. At most two jobs run
 * at once; claims and backoff wakes honour the pause gate and the same network
 * policy as the WorkManager constraint (CONNECTED, or Wi-Fi/Ethernet only when
 * Wi-Fi-only is on), while the live job feed exposes the non-persisted wait
 * reason for offline/backoff rows. [DownloadWorker] is only the foreground host and
 * keep-alive: the actual work lives in this singleton's scope, so UI-driven
 * and worker-driven runs share one claim set.
 *
 * Tagging and lyrics embedding need a [java.io.File], so those steps run on a
 * staged file in cache and the finished MP3/LRC pair is copied to the library
 * through the same direct-file / persisted-SAF-tree write path used by folder
 * operations. Stored error strings are stable codes (with an optional safe
 * detail); stream URLs, headers and exception messages are never persisted.
 */
class WorkDownloadManager(
    context: Context,
    private val jobDao: DownloadJobDao,
    private val lyricsStatusDao: DownloadLyricsStatusDao,
    private val matcher: YouTubeMusicMatcher,
    private val transcoder: Mp3Transcoder,
    private val tagWriter: DownloadTagWriter?,
    private val lyricsResolver: DownloadLyricsResolver?,
    private val catalog: MusicCatalog? = null,
    private val songRepository: SongRepository,
    private val playlistRepository: PlaylistRepository,
) : DownloadManager {
    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val entitiesState = MutableStateFlow<List<DownloadJobEntity>>(emptyList())
    private val jobsState = MutableStateFlow<List<DownloadJob>>(emptyList())
    private val recentState = MutableStateFlow<List<DownloadJob>>(emptyList())
    private val runningCount = MutableStateFlow(0)
    private val idleState = MutableStateFlow(true)
    private val gateState = MutableStateFlow(readGateSnapshot())

    // Shared presence computation (PERF-1): registered tracks, a library
    // generation counter, and the resulting map. Progress ticks alone never
    // recompute it (see presenceRecomputeLoop).
    private val presenceRequests = MutableStateFlow<Map<String, DownloadTrackMetadata>>(emptyMap())
    private val libraryVersion = MutableStateFlow(0L)
    private val presenceState = MutableStateFlow<Map<String, LibraryPresence>>(emptyMap())

    override val jobs: Flow<List<DownloadJob>> = jobsState
    override val recent: Flow<List<DownloadJob>> = recentState
    override val presenceByKey: Flow<Map<String, LibraryPresence>> = presenceState

    private val claimMutex = Mutex()
    private val playlistMutex = Mutex()
    private val libraryPublishMutex = Mutex()
    private val libraryIndexMutex = Mutex()

    @Volatile
    private var hostLost = false

    private var librarySongsCache: List<LibraryIndexEntry> = emptyList()
    private var librarySongsCacheAt: Long = 0L
    private val libraryTagCache = ConcurrentHashMap<String, Pair<Long, LibraryTagIdentity>>()
    private val runningJobs = mutableMapOf<String, Job>()
    private val explicitStops = mutableMapOf<String, DownloadStage>()
    private val kick = Channel<Unit>(Channel.CONFLATED)
    private val lastProgressPersistAt = AtomicLong(0L)

    private val prefsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                DOWNLOADS_WIFI_ONLY -> {
                    evaluateNetworkGate()
                    scheduleWorker(replace = true)
                }

                DOWNLOADS_PAUSED -> {
                    evaluateNetworkGate()
                }
            }
        }

    init {
        scope.launch {
            combine(jobDao.observeAll(), gateState) { entities, gate -> entities to gate }
                .collect { (entities, gate) ->
                    entitiesState.value = entities
                    jobsState.value = entities.map { it.toUiDomain(gate) }
                    refreshIdle()
                }
        }
        scope.launch {
            jobDao.observeRecent().collect { entities ->
                recentState.value = entities.map { it.toDomain() }
            }
        }
        scope.launch { presenceRecomputeLoop() }
        scope.launch { pumpLoop() }
        registerNetworkCallback()
        runCatching { Preferences.registerOnSharedPreferenceChangeListener(prefsListener) }
        scope.launch {
            maybeRebuildFinishedPlaylists()
            if (hasClaimable()) recoverHostIfMissing()
            kick.trySend(Unit)
        }
    }

    // ------------------------------------------------------------------ API

    override suspend fun enqueue(
        collection: DownloadCollection,
        createPlaylist: Boolean,
    ) {
        val isCollection = collection.kind != DownloadCollectionKind.Track
        val collectionId = collection.id.takeIf { isCollection }
        val now = System.currentTimeMillis()
        var insertedAny = false
        collection.tracks.forEachIndexed { index, metadata ->
            val prefix = collectionId?.let { "$it#" } ?: ""
            val job =
                DownloadJob(
                    id = prefix + trackKey(metadata),
                    metadata = metadata,
                    source = DownloadSource.Spotify,
                    stage = DownloadStage.Queued,
                    outputPath = computeOutputPath(metadata),
                    collectionId = collectionId,
                    createPlaylist = createPlaylist && isCollection,
                    createdAt = now + index,
                )
            val entity =
                DownloadJobEntity.fromDomain(
                    job,
                    collectionName = collection.name.takeIf { isCollection },
                    updatedAt = now,
                )
            if (insertOrRevive(entity)) insertedAny = true
        }
        kick.trySend(Unit)
        if (insertedAny) scheduleWorker()
    }

    override suspend fun enqueueTrack(metadata: DownloadTrackMetadata) {
        val now = System.currentTimeMillis()
        val job =
            DownloadJob(
                id = trackKey(metadata),
                metadata = metadata,
                source = DownloadSource.Spotify,
                stage = DownloadStage.Queued,
                outputPath = computeOutputPath(metadata),
                createdAt = now,
            )
        insertOrRevive(DownloadJobEntity.fromDomain(job, updatedAt = now))
        kick.trySend(Unit)
        scheduleWorker()
    }

    override suspend fun enqueueYouTube(
        url: String,
        metadata: DownloadTrackMetadata,
    ) {
        val now = System.currentTimeMillis()
        val videoId = YouTubeUrlParser.extractVideoId(url)
        val job =
            DownloadJob(
                // Keyed by the video id so two links with identical title/artist
                // metadata never collide and re-submitting the same link revives it.
                id = if (videoId != null) "yt-v-$videoId" else "yt-" + trackKey(metadata),
                metadata = metadata,
                source = DownloadSource.YouTubeUrl,
                ytUrl = url,
                stage = DownloadStage.Queued,
                outputPath = computeOutputPath(metadata),
                createdAt = now,
            )
        insertOrRevive(DownloadJobEntity.fromDomain(job, updatedAt = now))
        kick.trySend(Unit)
        scheduleWorker()
    }

    /**
     * Inserts a job row, or revives an existing terminal row with the same
     * deterministic id (re-downloading a failed, cancelled, skipped or done
     * track stores the fresh URL/metadata and queues it again instead of the
     * insert-ignore silently dropping the request).
     */
    private suspend fun insertOrRevive(entity: DownloadJobEntity): Boolean {
        if (jobDao.insert(entity) != -1L) return true
        val existing = jobDao.byId(entity.id) ?: return false
        val stage = stageOf(existing)
        if (stage !in REVIVABLE_STAGES) return false
        val stillInLibrary =
            existing.outputPath?.let { path ->
                withContext(Dispatchers.IO) { libraryPathExists(path) }
            } == true
        // Already completed and the file is still in the library: keep the
        // Done row untouched. A Done/Skipped row whose library file is gone
        // (or a changed destination) revives so the request is not dropped.
        if (stage == DownloadStage.Done && stillInLibrary) return false
        if (stage == DownloadStage.Skipped && stillInLibrary && existing.outputPath == entity.outputPath) return false
        jobDao.upsert(entity)
        return true
    }

    override suspend fun choose(
        jobId: String,
        candidate: YtCandidate,
    ) = applyChoice(jobId, candidate.url)

    override suspend fun chooseUrl(
        jobId: String,
        url: String,
    ) {
        val resolved =
            try {
                matcher.resolveUrl(url)?.candidate?.url
            } catch (timeout: YouTubeMatchTimeoutException) {
                null
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                null
            } ?: url
        applyChoice(jobId, resolved)
    }

    override suspend fun skip(jobId: String) = stopJob(jobId, DownloadStage.Skipped)

    override suspend fun cancel(jobId: String) = stopJob(jobId, DownloadStage.Cancelled)

    /** Cancels every non-terminal job; used by the notification Cancel action. */
    suspend fun cancelAllActive() {
        jobDao
            .all()
            .filterNot { stageOf(it) in TERMINAL_STAGES }
            .forEach { cancel(it.id) }
    }

    override suspend fun retry(jobId: String) {
        val entity = jobDao.byId(jobId) ?: return
        if (stageOf(entity) in TERMINAL_STAGES && stageOf(entity) != DownloadStage.Failed) return
        runCatching { matcher.clearExtractionCache() }
            .onFailure { error -> Log.w(TAG, "Could not clear the extraction cache", error) }
        persist(
            entity.copy(
                stage = DownloadStage.Queued.name,
                progress = 0f,
                error = null,
                attempts = 0,
                nextAttemptAt = 0L,
            ),
        )
        kick.trySend(Unit)
        scheduleWorker()
    }

    override suspend fun retryFailed() {
        val now = System.currentTimeMillis()
        runCatching { matcher.clearExtractionCache() }
            .onFailure { error -> Log.w(TAG, "Could not clear the extraction cache", error) }
        jobDao
            .all()
            .filter { stageOf(it) == DownloadStage.Failed }
            .forEach { entity ->
                persist(
                    entity.copy(
                        stage = DownloadStage.Queued.name,
                        progress = 0f,
                        error = null,
                        attempts = 0,
                        nextAttemptAt = 0L,
                        updatedAt = now,
                    ),
                )
            }
        kick.trySend(Unit)
        scheduleWorker()
    }

    override suspend fun clearDone() {
        withContext(Dispatchers.IO) { jobDao.deleteFinished() }
    }

    override suspend fun pauseAll() {
        Preferences.downloadsPaused = true
        gateState.update { it.copy(paused = true) }
        val running =
            claimMutex.withLock {
                explicitStops.clear()
                runningJobs.values.toList().also { runningJobs.values.forEach { it.cancel() } }
            }
        running.forEach { it.cancel() }
        refreshIdle()
    }

    override suspend fun resumeAll() {
        Preferences.downloadsPaused = false
        gateState.update { it.copy(paused = false) }
        // An explicit resume also heals a wedged host gate: a lost host whose
        // successor never ran must not keep the pump closed forever.
        hostLost = false
        kick.trySend(Unit)
        scheduleWorker()
        refreshIdle()
    }

    /**
     * Reconciles persisted active stages when the Downloads screen opens: a
     * job that is not actually running in this process must never keep
     * masquerading as actively downloading. When the pump can run now the job
     * is left in place so the pump resumes it from its persisted stage (and a
     * missing WorkManager host is recovered); when work is paused, blocked on
     * Wi-Fi or the host is lost, the orphaned stages are reset to `Queued`
     * (partial cache files stay, so Range download resumes) and the host is
     * re-armed when allowed. Bounded to the persisted row set, no polling.
     */
    override suspend fun reconcileActiveStages() {
        val gate = readGateSnapshot()
        gateState.value = gate
        val canRunNow = !gate.paused && !gate.networkBlocked && !hostLost
        if (!canRunNow) {
            // The pump cannot claim anything while paused, network/Wi-Fi-blocked or host-lost, so
            // every active stage not owned by a live claim is orphaned, including rows still inside
            // a retry backoff window (nextAttemptAt in the future). Reset them all to Queued with
            // nextAttemptAt = 0; partial cache files stay so a later claim resumes.
            val orphanIds =
                claimMutex.withLock {
                    jobDao
                        .all()
                        .filter { entity ->
                            stageOf(entity) in ACTIVE_STAGES && entity.id !in runningJobs
                        }.map { it.id }
                }
            for (id in orphanIds) {
                // Re-check under the claim lock so a job that started running after the scan is
                // never overwritten back to Queued.
                claimMutex.withLock {
                    if (id in runningJobs) return@withLock
                    val fresh = jobDao.byId(id) ?: return@withLock
                    if (stageOf(fresh) !in ACTIVE_STAGES) return@withLock
                    persist(
                        fresh.copy(
                            stage = DownloadStage.Queued.name,
                            progress = 0f,
                            error = null,
                            nextAttemptAt = 0L,
                        ),
                    )
                }
            }
        }
        if (!gate.paused) {
            // Heal a wedged host gate as resumeAll does; recoverHostIfMissing
            // appends a successor host when WorkManager has no live one.
            hostLost = false
            if (hasClaimable()) recoverHostIfMissing()
            kick.trySend(Unit)
        }
        refreshIdle()
    }

    override fun presence(metadata: DownloadTrackMetadata): Flow<LibraryPresence> {
        val key = metadata.downloadsPresenceKey()
        registerPresenceMeta(metadata)
        return presenceState
            .map { it[key] ?: LibraryPresence.Missing }
            .distinctUntilChanged()
    }

    override fun trackPresenceQueries(metadatas: List<DownloadTrackMetadata>) {
        // Replace (not accumulate): the UI tracks one page of tracks at a
        // time, keeping every shared recompute bounded to that page.
        presenceRequests.value = metadatas.associateBy { it.downloadsPresenceKey() }
    }

    private fun registerPresenceMeta(metadata: DownloadTrackMetadata) {
        val key = metadata.downloadsPresenceKey()
        presenceRequests.update { current ->
            if (current[key] == metadata) current else current + (key to metadata)
        }
    }

    /**
     * Recomputes [presenceByKey] only on coarse signals (PERF-1): the job
     * identity/stage/output-path set, the library generation, or the
     * registered track set. Progress-only persists (same id/stage/path)
     * never reach the MediaStore queries or JSON decodes below.
     */
    private suspend fun presenceRecomputeLoop() {
        combine(entitiesState, presenceRequests, libraryVersion) { entities, requests, version ->
            Triple(entities, requests, version)
        }.distinctUntilChangedBy { (entities, requests, version) ->
            Triple(
                entities.map { Triple(it.id, it.stage, it.outputPath) }.toSet(),
                version,
                requests.keys,
            )
        }.collect { (entities, requests, _) ->
            if (requests.isEmpty()) {
                presenceState.value = emptyMap()
            } else {
                presenceState.value = computePresenceMap(entities, requests.values.toList())
            }
        }
    }

    /** One presence pass for every registered track; runs on the manager IO scope. */
    private suspend fun computePresenceMap(
        entities: List<DownloadJobEntity>,
        metadatas: List<DownloadTrackMetadata>,
    ): Map<String, LibraryPresence> {
        // Decode job metadata once per pass, shared by every tracked track.
        val decodedJobs = entities.map { it to it.toDomain().metadata }
        return metadatas.associate { metadata ->
            val path = computeOutputPath(metadata)
            val matching =
                decodedJobs.filter { (_, jobMetadata) -> idsMatch(metadata, jobMetadata) }
            val presence =
                when {
                    matching.any { (entity, _) -> stageOf(entity) !in TERMINAL_STAGES } -> {
                        LibraryPresence.Queued
                    }

                    libraryPathExists(path) ||
                        matching.any { (entity, _) ->
                            entity.outputPath?.let { existing -> libraryPathExists(existing) } == true
                        } ||
                        hasLibraryDuplicate(metadata, allowKeyOnlyMatch = true) -> {
                        LibraryPresence.Present
                    }

                    else -> {
                        LibraryPresence.Missing
                    }
                }
            metadata.downloadsPresenceKey() to presence
        }
    }

    // ------------------------------------------------------------- worker host

    /** Wakes the pump and the WorkManager host; called by [DownloadWorker]. */
    fun resumePending() {
        hostLost = false
        kick.trySend(Unit)
        if (!Preferences.downloadsPaused) scheduleWorker()
        refreshIdle()
    }

    /**
     * Called when the WorkManager host is cancelled (constraint loss, REPLACE,
     * system stop): claims close and running jobs are cancelled resumably
     * (staged files and persisted stages are kept, attempts are not consumed)
     * until a replacement host calls [resumePending]. A successor host is
     * explicitly appended so the queue is never left to the manager scope
     * alone. Called by [DownloadWorker] under a non-cancellable context.
     */
    suspend fun onHostLost() {
        hostLost = true
        val running =
            claimMutex.withLock {
                runningJobs.values.toList()
            }
        running.forEach { it.cancel() }
        scheduleWorker(append = true)
        refreshIdle()
    }

    /**
     * Re-evaluates the pause + network policy gate after a network or
     * preference change: while blocked (paused, offline for CONNECTED work, or
     * no Wi-Fi/Ethernet for Wi-Fi-only work), running jobs are cancelled
     * resumably (stages/files stay resumable, attempts untouched) and the live
     * job feed reports the wait reason; while unblocked the pump is woken and,
     * when [restoreHost] is set, a host is explicitly scheduled for pending
     * work. No polling: driven by callbacks and preference changes only.
     */
    private fun evaluateNetworkGate(restoreHost: Boolean = false) {
        val gate = readGateSnapshot()
        gateState.value = gate
        if (gate.paused || gate.networkBlocked) {
            cancelRunningResumable()
        } else {
            kick.trySend(Unit)
            if (restoreHost && entitiesState.value.any { stageOf(it) in CLAIMABLE_STAGES }) {
                scheduleWorker()
            }
        }
        refreshIdle()
    }

    private fun readGateSnapshot(): GateSnapshot {
        val paused = runCatching { Preferences.downloadsPaused }.getOrDefault(false)
        val wifiOnly = runCatching { Preferences.downloadsWifiOnly }.getOrDefault(true)
        val manager =
            appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val capabilities =
            manager?.activeNetwork?.let { network ->
                runCatching { manager.getNetworkCapabilities(network) }.getOrNull()
            }
        val online = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val wifi =
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
                capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        return GateSnapshot(paused = paused, wifiOnly = wifiOnly, online = online, wifi = wifi)
    }

    private fun DownloadJobEntity.toUiDomain(gate: GateSnapshot): DownloadJob {
        val job = toDomain()
        val stage = job.stage
        val waitingReason =
            when {
                stage in TERMINAL_STAGES || stage == DownloadStage.NeedsChoice -> null
                gate.paused -> DownloadWaitReason.Paused
                gate.networkBlocked -> gate.waitingNetworkReason
                stage == DownloadStage.Queued -> null
                !job.error.isNullOrBlank() -> DownloadWaitReason.Retry
                else -> null
            }
        return if (waitingReason == null) job else job.copy(waitingReason = waitingReason)
    }

    private data class GateSnapshot(
        val paused: Boolean,
        val wifiOnly: Boolean,
        val online: Boolean,
        val wifi: Boolean,
    ) {
        val networkBlocked: Boolean
            get() = !online || (wifiOnly && !wifi)

        val waitingNetworkReason: DownloadWaitReason?
            get() =
                if (networkBlocked) {
                    if (wifiOnly) DownloadWaitReason.Wifi else DownloadWaitReason.Network
                } else {
                    null
                }
    }

    /** Cancels running jobs without an explicit stop: stages/files stay resumable, attempts are untouched. */
    private fun cancelRunningResumable() {
        scope.launch {
            val running =
                claimMutex.withLock {
                    runningJobs.values.toList()
                }
            running.forEach { it.cancel() }
        }
    }

    /** Suspends until nothing is running or claimable right now (paused, Wi-Fi-blocked and backoff-waiting jobs count as idle). */
    suspend fun awaitIdle() {
        refreshIdle()
        idleState.first { it }
    }

    fun snapshot(): List<DownloadJob> = jobsState.value

    /**
     * Start/resume recovery for jobs whose WorkManager host died (process
     * killed, worker failed, or the unique work was pruned) while a job sat
     * in an active stage: when no enqueued/blocked/running host exists, the
     * in-memory host gate is cleared and a fresh host is appended so the
     * pump claims the persisted stages instead of waiting forever. A bounded
     * synchronous query keeps this off the main thread's startup path; any
     * query failure falls back to plain scheduling.
     */
    private suspend fun recoverHostIfMissing() {
        val hosted =
            withContext(Dispatchers.IO) {
                runCatching {
                    WorkManager
                        .getInstance(appContext)
                        .getWorkInfosForUniqueWork(WORK_NAME)
                        .get(10, TimeUnit.SECONDS)
                        .any {
                            it.state == WorkInfo.State.ENQUEUED ||
                                it.state == WorkInfo.State.BLOCKED ||
                                it.state == WorkInfo.State.RUNNING
                        }
                }.getOrDefault(false)
            }
        if (!hosted) {
            hostLost = false
            scheduleWorker(append = true)
        } else {
            scheduleWorker()
        }
    }

    internal fun scheduleWorker(
        replace: Boolean = false,
        append: Boolean = false,
    ) {
        runCatching {
            val constraints =
                Constraints
                    .Builder()
                    .setRequiredNetworkType(
                        if (Preferences.downloadsWifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED,
                    ).build()
            val request =
                OneTimeWorkRequestBuilder<DownloadWorker>()
                    .setConstraints(constraints)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                    .build()
            WorkManager
                .getInstance(appContext)
                .enqueueUniqueWork(
                    WORK_NAME,
                    when {
                        replace -> ExistingWorkPolicy.REPLACE
                        append -> ExistingWorkPolicy.APPEND_OR_REPLACE
                        else -> ExistingWorkPolicy.KEEP
                    },
                    request,
                )
        }.onFailure { error -> Log.w(TAG, "Could not schedule download work: ${error.javaClass.simpleName}") }
    }

    // ------------------------------------------------------------------- pump

    private suspend fun pumpLoop() {
        while (currentCoroutineContext().isActive) {
            val launched = tryClaim()
            if (launched == 0) {
                val waitMs = nextWakeDelayMs()
                if (waitMs == null) {
                    kick.receive()
                } else {
                    withTimeoutOrNull(waitMs) { kick.receive() }
                }
            }
        }
    }

    private suspend fun tryClaim(): Int {
        if (hostLost) return 0
        val gate = readGateSnapshot()
        if (gate != gateState.value) {
            gateState.value = gate
            refreshIdle()
        }
        if (gate.paused || gate.networkBlocked) return 0
        var launched = 0
        claimMutex.withLock {
            val now = System.currentTimeMillis()
            for (entity in jobDao.all().sortedWith(compareBy<DownloadJobEntity> { it.createdAt }.thenBy { it.id })) {
                if (runningJobs.size >= MAX_CONCURRENT) break
                if (entity.id in runningJobs) continue
                if (stageOf(entity) !in CLAIMABLE_STAGES) continue
                if (entity.nextAttemptAt > now) continue
                runningJobs[entity.id] = scope.launch { runJob(entity.id) }
                launched++
            }
            runningCount.value = runningJobs.size
        }
        if (launched > 0) refreshIdle()
        return launched
    }

    /**
     * Delay until the earliest persisted retry (`next_attempt_at`), read from
     * the Room rows themselves rather than the asynchronously updated
     * [entitiesState] cache: a kick that lands before the observe flow re-emits
     * must still arm the backoff wake instead of sleeping on `kick` forever.
     */
    private suspend fun nextWakeDelayMs(): Long? {
        val gate = gateState.value
        if (gate.paused || gate.networkBlocked || hostLost) return null
        val now = System.currentTimeMillis()
        val next =
            jobDao
                .all()
                .filter { stageOf(it) in CLAIMABLE_STAGES && it.nextAttemptAt > now }
                .minOfOrNull { it.nextAttemptAt }
                ?: return null
        return (next - now).coerceIn(MIN_WAKE_DELAY_MS, MAX_WAKE_DELAY_MS)
    }

    private suspend fun runJob(jobId: String) {
        try {
            processJob(jobId)
        } catch (cancellation: CancellationException) {
            handleInterrupted(jobId)
            throw cancellation
        } catch (throwable: Throwable) {
            Log.w(TAG, "Download job $jobId failed unexpectedly", throwable)
            failAttempt(jobId, "pipeline_failed", null, throwable)
        } finally {
            claimMutex.withLock {
                runningJobs.remove(jobId)
                explicitStops.remove(jobId)
                runningCount.value = runningJobs.size
            }
            kick.trySend(Unit)
            refreshIdle()
        }
    }

    /** Pause keeps partial files for resume; explicit skip/cancel records the terminal stage and cleans up. */
    private suspend fun handleInterrupted(jobId: String) {
        val entity = jobDao.byId(jobId) ?: return
        val target =
            claimMutex.withLock {
                explicitStops[jobId]
            }
        if (target != null) {
            if (stageOf(entity) in TERMINAL_STAGES) return
            persist(
                entity.copy(
                    stage = target.name,
                    progress = 0f,
                    error = null,
                    nextAttemptAt = 0L,
                ),
            )
            withContext(Dispatchers.IO) { workDir(jobId).deleteRecursively() }
            if (target == DownloadStage.Skipped || target == DownloadStage.Cancelled) {
                maybeRebuildPlaylist(entity.collectionId)
            }
        } else if (stageOf(entity) in CLAIMABLE_STAGES) {
            // Paused (or scope cancelled): keep the stage so the ladder resumes in place.
            persist(entity.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    private suspend fun stopJob(
        jobId: String,
        target: DownloadStage,
    ) {
        // SPEC-1: the terminal stage is persisted under claimMutex, the same
        // mutex tryClaim reads stages under, so the pump can never claim the
        // job in the window between "not running" and the upsert.
        var stoppedCollectionId: String? = null
        var persistedTerminal = false
        val runningJob =
            claimMutex.withLock {
                val running = runningJobs[jobId]
                if (running != null) {
                    explicitStops[jobId] = target
                } else {
                    val entity = jobDao.byId(jobId)
                    if (entity != null && stageOf(entity) !in TERMINAL_STAGES) {
                        persist(
                            entity.copy(
                                stage = target.name,
                                progress = 0f,
                                error = null,
                                nextAttemptAt = 0L,
                            ),
                        )
                        stoppedCollectionId = entity.collectionId
                        persistedTerminal = true
                    }
                }
                running
            }
        if (runningJob != null) {
            // Running: handleInterrupted persists the terminal stage (and
            // cleans up) before runJob's finally drops the claim.
            runningJob.cancel()
            return
        }
        if (!persistedTerminal) return
        withContext(Dispatchers.IO) { workDir(jobId).deleteRecursively() }
        maybeRebuildPlaylist(stoppedCollectionId)
    }

    private suspend fun applyChoice(
        jobId: String,
        ytUrl: String,
    ) {
        val entity = jobDao.byId(jobId) ?: return
        persist(
            entity.copy(
                ytUrl = ytUrl,
                stage = DownloadStage.Queued.name,
                progress = 0f,
                error = null,
                candidatesJson = null,
                nextAttemptAt = 0L,
            ),
        )
        kick.trySend(Unit)
        scheduleWorker()
    }

    /**
     * Completes sparse catalog metadata (search rows) through
     * [MusicCatalog.resolve] before matching/tagging (run-12 wiring).
     * YouTube-sourced jobs are user-edited and never rewritten; resolution
     * failures keep the sparse metadata (best-effort, never fails the job).
     */
    private suspend fun enrichSparseMetadata(entity: DownloadJobEntity): DownloadJobEntity {
        val catalogRef = catalog ?: return entity
        val domain = entity.toDomain()
        if (domain.source == DownloadSource.YouTubeUrl || !entity.ytUrl.isNullOrBlank()) return entity
        val stage = stageOf(entity)
        if (stage != DownloadStage.Queued && stage != DownloadStage.Matching) return entity
        val sparse = domain.metadata
        val deezerId = sparse.deezerId?.takeIf { it.isNotBlank() } ?: return entity
        val isSparse =
            sparse.label.isNullOrBlank() ||
                sparse.year == null ||
                sparse.trackNumber == null ||
                sparse.discNumber == null ||
                sparse.discTotal == null ||
                sparse.albumArtist.isNullOrBlank() ||
                sparse.artists.isEmpty()
        if (!isSparse) return entity
        val enriched =
            try {
                withTimeoutOrNull(ENRICH_TIMEOUT_MS) {
                    catalogRef.resolve("https://www.deezer.com/track/$deezerId").tracks.firstOrNull()
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                null
            } ?: return entity
        val merged = mergeCatalogMetadata(sparse, enriched)
        if (merged == sparse) return entity
        return persist(
            entity.copy(
                metadataJson = DownloadJobEntity.encodeMetadata(merged),
                outputPath = computeOutputPath(merged),
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    /**
     * Enriched catalog fields complete sparse ones, but fields the user
     * edited in the review step (run-12 fw, incl. cleared ones) and the
     * chosen destination survive — see [com.ssilencce.core.model.download.withCatalogEnrichment].
     */
    private fun mergeCatalogMetadata(
        sparse: DownloadTrackMetadata,
        enriched: DownloadTrackMetadata,
    ): DownloadTrackMetadata = sparse.withCatalogEnrichment(enriched)

    // ---------------------------------------------------------------- pipeline

    private suspend fun processJob(jobId: String) {
        var entity = jobDao.byId(jobId) ?: return
        // SPEC-1: a job claimed in the same instant the user cancelled it must
        // not run; only claimable stages may enter the pipeline.
        if (stageOf(entity) !in CLAIMABLE_STAGES) return
        var metadata = entity.toDomain().metadata
        // 5A: an owned song the user kept skipped at review never downloads;
        // persist Skipped against the existing library file (playlist rebuild
        // maps it to that song) before any path revalidation could rewrite
        // the destination to the catalog location.
        val ownedPath = metadata.ownedLibraryPath?.takeIf { it.isNotBlank() }
        if (ownedPath != null) {
            persist(
                entity.copy(
                    stage = DownloadStage.Skipped.name,
                    progress = 1f,
                    error = null,
                    candidatesJson = null,
                    outputPath = ownedPath,
                    nextAttemptAt = 0L,
                ),
            )
            withContext(Dispatchers.IO) { workDir(jobId).deleteRecursively() }
            maybeRebuildPlaylist(entity.collectionId)
            return
        }
        val storedPath = entity.outputPath
        val storedIsValid =
            storedPath != null &&
                hasCleanSegments(storedPath) &&
                storedPath.endsWith(".mp3", ignoreCase = true) &&
                allowedOutputRoots(metadata).any { isWithinDirectory(it, File(storedPath)) }
        if (!storedIsValid) {
            entity = persist(entity.copy(outputPath = computeOutputPath(metadata)))
        }
        var outputPath = checkNotNull(entity.outputPath)

        if (isDuplicate(entity, metadata)) {
            persist(
                entity.copy(
                    stage = DownloadStage.Skipped.name,
                    progress = 1f,
                    error = null,
                    candidatesJson = null,
                ),
            )
            withContext(Dispatchers.IO) { workDir(jobId).deleteRecursively() }
            maybeRebuildPlaylist(entity.collectionId)
            return
        }

        // Search-sourced jobs carry sparse browse metadata (no label/year/
        // positions/disc totals): complete them through the catalog before
        // matching/tagging so the guide §3 frames are never written sparse.
        entity = enrichSparseMetadata(entity)
        metadata = entity.toDomain().metadata
        outputPath = checkNotNull(entity.outputPath)

        val dir = withContext(Dispatchers.IO) { workDir(jobId).apply { mkdirs() } }
        try {
            if (isStopped(jobId)) return

            // Match (skipped whenever a URL was already chosen or the job came from one).
            if (entity.ytUrl == null) {
                entity = transition(entity, DownloadStage.Matching)
                val match =
                    try {
                        matcher.match(metadata)
                    } catch (timeout: YouTubeMatchTimeoutException) {
                        Log.w(TAG, "Audio match timed out for job ${entity.id}", timeout)
                        throw DownloadFailure("match_failed", "timeout", timeout)
                    }
                val best = match.best
                if (!match.confident || best == null) {
                    if (match.candidates.isEmpty()) throw DownloadFailure("match_failed")
                    persist(
                        entity.copy(
                            stage = DownloadStage.NeedsChoice.name,
                            progress = 0f,
                            error = null,
                            candidatesJson = DownloadJobEntity.encodeCandidates(match.candidates),
                        ),
                    )
                    return
                }
                entity =
                    persist(
                        entity.copy(
                            ytUrl = best.url,
                            stage = DownloadStage.Downloading.name,
                            progress = 0f,
                            error = null,
                            candidatesJson = null,
                        ),
                    )
            }

            // Download the audio stream (Range-resumable). From Encoding onwards an
            // existing raw file is trusted so a resumed job does not re-download.
            val raw = audioFile(dir)
            val skipDownload =
                withContext(Dispatchers.IO) { raw.exists() && raw.length() > 0L } &&
                    stageRank(stageOf(entity)) >= stageRank(DownloadStage.Encoding)
            if (!skipDownload) {
                if (isStopped(jobId)) return
                entity = transition(entity, DownloadStage.Downloading)
                downloadAudio(entity, dir)
            }

            // Transcode to the staged MP3 (skipped on resume past this step).
            val mp3 = mp3File(dir)
            val mp3Ready =
                withContext(Dispatchers.IO) { mp3.exists() && mp3.length() > 0L } &&
                    stageRank(stageOf(entity)) >= stageRank(DownloadStage.Tagging)
            if (!mp3Ready) {
                if (isStopped(jobId)) return
                entity = transition(entity, DownloadStage.Encoding)
                withContext(Dispatchers.IO) { mp3.delete() }
                val transcoded =
                    try {
                        withTimeout(TRANSCODE_TIMEOUT_MS) {
                            transcoder.transcode(raw, mp3) { fraction ->
                                persistProgressThrottled(jobId, fraction)
                            }
                        }
                    } catch (timeout: TimeoutCancellationException) {
                        Log.w(TAG, "MP3 transcode timed out for job ${entity.id}", timeout)
                        throw DownloadFailure("transcode_failed", "timeout", timeout)
                    }
                val produced = withContext(Dispatchers.IO) { mp3.exists() && mp3.length() > 0L }
                if (!transcoded || !produced) throw DownloadFailure("transcode_failed")
            }

            if (isStopped(jobId)) return

            // Tags (with the lyrics status known so far; rewritten in the lyrics step if it changes).
            entity = transition(entity, DownloadStage.Tagging)
            writeTags(entity, mp3, dir, entity.toDomain().lyricsStatus)

            if (isStopped(jobId)) return

            // Lyrics: resolve, rewrite tags if the status changed, embed USLT/SYLT, record the status.
            entity = transition(entity, DownloadStage.Lyrics)
            entity = runLyricsStep(entity, mp3, dir)

            if (isStopped(jobId)) return

            // Verify the staged file before it touches the library.
            entity = transition(entity, DownloadStage.Verifying)
            val writer = tagWriter ?: throw DownloadFailure("tag_writer_unavailable")
            val verified =
                try {
                    withTimeout(VERIFY_TIMEOUT_MS) { writer.verify(mp3, metadata, entity.toDomain().lyricsStatus) }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    Log.w(TAG, "Tag verification failed with an exception for job ${entity.id}", error)
                    false
                }
            if (!verified) throw DownloadFailure("verify_failed")
            // Completeness (SEC-1): the staged MP3 must carry a readable
            // duration and must not be grossly truncated versus the catalog
            // duration. Byte/stream-duration checks already ran pre-encoding;
            // the 25% threshold here only rejects truncation, never a
            // user-chosen alternate version with a modest length difference.
            val mp3DurationMs = withContext(Dispatchers.IO) { mediaDurationMs(mp3) }
            if (mp3DurationMs <= 0L) throw DownloadFailure("verify_failed")
            if (metadata.durationMs > 0L && mp3DurationMs < metadata.durationMs * 3L / 4L) {
                throw DownloadFailure("verify_failed", "truncated")
            }

            // A cancelled job never publishes (SPEC-1): final re-check.
            if (isStopped(jobId)) return

            // Publish the MP3+LRC pair into the library (serialized, no-clobber),
            // then make it appear at once.
            if (publishPair(entity, mp3, dir) == PublishOutcome.Duplicate) {
                persist(
                    entity.copy(
                        stage = DownloadStage.Skipped.name,
                        progress = 1f,
                        error = null,
                        candidatesJson = null,
                    ),
                )
                withContext(Dispatchers.IO) { dir.deleteRecursively() }
                maybeRebuildPlaylist(entity.collectionId)
                return
            }
            rescanPaths(listOf(outputPath))
            invalidateLibraryIndex()
            fillLyricsSongId(entity)

            persist(
                entity.copy(
                    stage = DownloadStage.Done.name,
                    progress = 1f,
                    error = null,
                    candidatesJson = null,
                    nextAttemptAt = 0L,
                ),
            )
            withContext(Dispatchers.IO) { dir.deleteRecursively() }
            maybeRebuildPlaylist(entity.collectionId)
        } catch (timeout: TimeoutCancellationException) {
            // A stage deadline (tagging/lyrics/verify/enrich backstops): a
            // timed-out attempt follows the normal retryable-failure path
            // instead of looking like an interruption that resumes forever.
            failAttempt(jobId, codeForStage(stageOf(entity)), "timeout", timeout)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: DownloadFailure) {
            failAttempt(jobId, failure.code, failure.detail, failure.cause)
        } catch (throwable: Throwable) {
            failAttempt(jobId, codeForStage(stageOf(entity)), throwable.javaClass.simpleName, throwable)
        }
    }

    private suspend fun downloadAudio(
        entity: DownloadJobEntity,
        dir: File,
    ) {
        val ytUrl = entity.ytUrl ?: throw DownloadFailure("match_failed")
        val videoId = YouTubeUrlParser.extractVideoId(ytUrl) ?: throw DownloadFailure("invalid_youtube_url")
        val stream =
            try {
                matcher.audioStream(videoId)
            } catch (timeout: YouTubeMatchTimeoutException) {
                Log.w(TAG, "Audio stream extraction timed out for job ${entity.id} (video $videoId)", timeout)
                throw DownloadFailure("no_audio_stream", "timeout", timeout)
            } ?: throw DownloadFailure("no_audio_stream")
        val dest = audioFile(dir)
        // Bounded download (SEC-1): a byte cap derived from the expected
        // duration (512 kbps ceiling x4 headroom) and the extractor size,
        // with a sane minimum and an absolute ceiling. The write loop and
        // the completeness checks below enforce it; Range resume is kept.
        val maxBytes = maxAudioBytes(entity.toDomain().metadata.durationMs, stream)
        var restarted = false
        while (true) {
            currentCoroutineContext().ensureActive()
            val resumeFrom =
                withContext(Dispatchers.IO) { if (dest.exists()) dest.length() else 0L }
            if (resumeFrom > maxBytes) {
                // Staged bytes already exceed the cap (broken/hostile stream):
                // discard once and restart clean, never trust them.
                if (restarted) throw DownloadFailure("download_failed", "too_large")
                restarted = true
                withContext(Dispatchers.IO) { dest.delete() }
                continue
            }
            val total = stream.contentLength
            if (total != null && total > 0L && resumeFrom >= total) {
                persistProgress(entity.id, DownloadStage.Downloading, 1f)
                return
            }
            val connection = openStreamConnection(stream.url, stream.headers, resumeFrom)
            try {
                val append =
                    when (val code = connection.responseCode) {
                        HttpURLConnection.HTTP_OK -> {
                            false
                        }

                        HttpURLConnection.HTTP_PARTIAL -> {
                            resumeFrom > 0L
                        }

                        HTTP_RANGE_UNSATISFIABLE -> {
                            if (total != null && resumeFrom >= total) {
                                persistProgress(entity.id, DownloadStage.Downloading, 1f)
                                return
                            }
                            if (restarted) throw DownloadFailure("download_failed", "HTTP 416")
                            restarted = true
                            withContext(Dispatchers.IO) { dest.delete() }
                            continue
                        }

                        else -> {
                            Log.w(TAG, "Audio stream request failed with HTTP $code for job ${entity.id}")
                            throw DownloadFailure("download_failed", "HTTP $code")
                        }
                    }
                // Completeness target: this response's own Content-Length wins
                // (full length for 200, remaining for a 206 append); the
                // extractor size is the fallback when the header is absent.
                val headerLength = connection.contentLengthLong.takeIf { it > 0L }
                val expectedTotal =
                    when {
                        headerLength != null && append -> resumeFrom + headerLength
                        headerLength != null -> headerLength
                        else -> total
                    }
                if (expectedTotal != null && expectedTotal > maxBytes) {
                    throw DownloadFailure("download_failed", "too_large")
                }
                var downloaded = if (append) resumeFrom else 0L
                withContext(Dispatchers.IO) {
                    connection.inputStream.use { input ->
                        FileOutputStream(dest, append).use { output ->
                            val buffer = ByteArray(COPY_BUFFER_SIZE)
                            var lastPersistAt = 0L
                            var lastByteAt = System.currentTimeMillis()
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                // Slow-drip stall bound: the socket read timeout
                                // alone resets on every trickled byte, so a
                                // stream that stops making progress fails here
                                // instead of holding the job at progress ~0.
                                if (System.currentTimeMillis() - lastByteAt > DOWNLOAD_STALL_TIMEOUT_MS) {
                                    Log.w(TAG, "Audio download stalled for job ${entity.id}")
                                    throw DownloadFailure("download_failed", "timeout")
                                }
                                val read = input.read(buffer)
                                if (read < 0) break
                                if (read > 0) lastByteAt = System.currentTimeMillis()
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (downloaded > maxBytes) {
                                    throw DownloadFailure("download_failed", "too_large")
                                }
                                val now = System.currentTimeMillis()
                                if (now - lastPersistAt >= PROGRESS_PERSIST_INTERVAL_MS) {
                                    lastPersistAt = now
                                    val fraction =
                                        expectedTotal?.takeIf { it > 0L }?.let {
                                            (downloaded.toFloat() / it).coerceIn(0f, 1f)
                                        } ?: 0f
                                    // Persisted from the IO block via a queued update to keep Room off this loop's hot path.
                                    scope.launch { persistProgress(entity.id, DownloadStage.Downloading, fraction) }
                                }
                            }
                        }
                    }
                }
                // Completeness (SEC-1): a clean FIN with a truncated body must
                // never reach encoding, let alone publish as Done.
                if (expectedTotal != null && expectedTotal > 0L && downloaded != expectedTotal) {
                    throw DownloadFailure("download_failed", "incomplete")
                }
                if (stream.durationMs > 0L) {
                    val rawDurationMs = withContext(Dispatchers.IO) { mediaDurationMs(dest) }
                    if (rawDurationMs > 0L) {
                        val tolerance = maxOf(10_000L, stream.durationMs / 20L)
                        val diff = kotlin.math.abs(rawDurationMs - stream.durationMs)
                        if (diff > tolerance) {
                            throw DownloadFailure("download_failed", "incomplete_duration")
                        }
                    }
                }
                persistProgress(entity.id, DownloadStage.Downloading, 1f)
                return
            } finally {
                connection.disconnect()
            }
        }
    }

    /**
     * Hard byte cap for one audio download (SEC-1): the larger of a
     * duration-derived bound (512 kbps ceiling with x4 headroom over the
     * longest known duration) and the extractor size with headroom, floored
     * at [MIN_AUDIO_BYTES] and ceilinged at [MAX_AUDIO_BYTES].
     */
    private fun maxAudioBytes(
        metadataDurationMs: Long,
        stream: AudioStreamInfo,
    ): Long {
        val durationSeconds =
            maxOf(metadataDurationMs, stream.durationMs).coerceAtLeast(0L) / 1000L
        val durationCap =
            if (durationSeconds > 0L) {
                (durationSeconds * AUDIO_CAP_BYTES_PER_SECOND).coerceAtMost(MAX_AUDIO_BYTES)
            } else {
                0L
            }
        val expectedCap =
            stream.contentLength?.let { (it + it / 2L + 1024L * 1024L).coerceAtMost(MAX_AUDIO_BYTES) } ?: 0L
        val bitrateCap =
            if (stream.bitrate > 0) {
                // Stream bitrate (bits/s) with x4 headroom over the known duration.
                if (durationSeconds > 0L) {
                    (durationSeconds * stream.bitrate.toLong() / 8L * 4L).coerceAtMost(MAX_AUDIO_BYTES)
                } else {
                    0L
                }
            } else {
                0L
            }
        return maxOf(durationCap, expectedCap, bitrateCap, MIN_AUDIO_BYTES).coerceAtMost(MAX_AUDIO_BYTES)
    }

    /** Container duration of [file] in ms, or 0 when unreadable. IO caller required. */
    private fun mediaDurationMs(file: File): Long =
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } finally {
                retriever.release()
            }
        }.getOrDefault(0L)

    /**
     * Opens [url] following redirects manually (at most [MAX_REDIRECTS] hops),
     * refusing an https -> http downgrade and non-http(s) targets (SEC-3).
     * The returned connection already has its response read, so a second
     * `responseCode` access is cached. Caller disconnects.
     */
    private fun openStreamConnection(
        url: String,
        headers: Map<String, String>,
        resumeFrom: Long,
    ): HttpURLConnection {
        var current = URL(url)
        var hops = 0
        while (true) {
            val connection =
                (current.openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = false
                    headers.forEach { (name, value) ->
                        if (!name.equals("Range", ignoreCase = true) &&
                            !name.equals("Content-Length", ignoreCase = true)
                        ) {
                            setRequestProperty(name, value)
                        }
                    }
                    if (resumeFrom > 0L) setRequestProperty("Range", "bytes=$resumeFrom-")
                }
            val code = connection.responseCode
            if (code !in REDIRECT_CODES) return connection
            val location = connection.getHeaderField("Location")
            connection.disconnect()
            if (location.isNullOrBlank()) {
                throw DownloadFailure("download_failed", "HTTP $code")
            }
            if (++hops > MAX_REDIRECTS) {
                throw DownloadFailure("download_failed", "redirects")
            }
            val next = URL(current, location)
            if (current.protocol == "https" && next.protocol == "http") {
                throw DownloadFailure("download_failed", "redirect_downgrade")
            }
            if (next.protocol != "http" && next.protocol != "https") {
                throw DownloadFailure("download_failed", "redirect_scheme")
            }
            current = next
        }
    }

    private fun persistProgressThrottled(
        jobId: String,
        fraction: Float,
    ) {
        val now = System.currentTimeMillis()
        if (now - lastProgressPersistAt.get() < PROGRESS_PERSIST_INTERVAL_MS && fraction < 1f) return
        lastProgressPersistAt.set(now)
        scope.launch { persistProgress(jobId, DownloadStage.Encoding, fraction) }
    }

    private suspend fun persistProgress(
        jobId: String,
        stage: DownloadStage,
        fraction: Float,
    ) {
        val entity = jobDao.byId(jobId) ?: return
        // A queued progress update must never resurrect a stopped job (SPEC-1).
        if (stageOf(entity) in TERMINAL_STAGES) return
        persist(
            entity.copy(
                stage = stage.name,
                progress = fraction.coerceIn(0f, 1f),
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    private suspend fun writeTags(
        entity: DownloadJobEntity,
        mp3: File,
        dir: File,
        lyricsStatus: LyricsStatus?,
    ) {
        val writer = tagWriter ?: throw DownloadFailure("tag_writer_unavailable")
        val metadata = entity.toDomain().metadata
        val cover = fetchCover(metadata, dir)
        try {
            withTimeout(TAGGING_TIMEOUT_MS) {
                writer.write(mp3, metadata, entity.ytUrl, cover, lyricsStatus)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Log.w(TAG, "Tag write failed for job ${entity.id}", error)
            throw DownloadFailure("tagging_failed", error.javaClass.simpleName, error)
        }
    }

    /**
     * Cover bytes for tagging. A picked local cover ([DownloadTrackMetadata.localCoverPath],
     * copied by the UI into `filesDir/download_covers/` as a bounded JPEG,
     * run-12 wiring) wins over the remote URL; anything outside that
     * directory is refused. A supplied cover URL is a required guide §6 APIC:
     * any fetch failure, empty or oversized body throws so the job goes through
     * the normal retry/backoff instead of publishing without APIC. No URL (or a
     * previously cached cover) means no fetch is required.
     */
    private suspend fun fetchCover(
        metadata: DownloadTrackMetadata,
        dir: File,
    ): ByteArray? {
        val coverUrl = metadata.coverUrl
        val cached = coverFile(dir)
        val existing =
            withContext(Dispatchers.IO) {
                if (cached.exists() && cached.length() > 0L) runCatching { cached.readBytes() }.getOrNull() else null
            }
        if (existing != null) return existing
        val localPath = metadata.localCoverPath
        if (!localPath.isNullOrBlank()) {
            val localBytes =
                withContext(Dispatchers.IO) {
                    runCatching {
                        val coversDir = File(appContext.filesDir, LOCAL_COVERS_DIR_NAME).canonicalFile
                        val candidate = File(localPath).canonicalFile
                        if (!candidate.path.startsWith(coversDir.path + File.separator)) {
                            null
                        } else if (!candidate.isFile || candidate.length() == 0L || candidate.length() > MAX_COVER_BYTES) {
                            null
                        } else {
                            candidate.readBytes().takeIf { it.isJpegBytes() }
                        }
                    }.onFailure { error -> Log.w(TAG, "Local cover read failed", error) }
                        .getOrNull()
                }
            currentCoroutineContext().ensureActive()
            return localBytes ?: throw DownloadFailure("cover_fetch_failed")
        }
        if (coverUrl.isNullOrBlank()) return null
        val bytes =
            withContext(Dispatchers.IO) {
                runCatching {
                    // Same manual redirect walk as the audio fetch: https ->
                    // http downgrades are refused (SEC-3) and the body stays
                    // capped below.
                    val connection = openStreamConnection(coverUrl, emptyMap(), 0L)
                    try {
                        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                            Log.w(TAG, "Cover fetch failed with HTTP ${connection.responseCode}")
                            return@runCatching null
                        }
                        val fetched =
                            connection.inputStream.use { input ->
                                val out = java.io.ByteArrayOutputStream()
                                val buffer = ByteArray(COPY_BUFFER_SIZE)
                                var total = 0
                                while (true) {
                                    currentCoroutineContext().ensureActive()
                                    val read = input.read(buffer)
                                    if (read < 0) break
                                    total += read
                                    if (total > MAX_COVER_BYTES) return@runCatching null
                                    out.write(buffer, 0, read)
                                }
                                out.toByteArray()
                            }
                        if (fetched.isNotEmpty()) runCatching { cached.writeBytes(fetched) }
                        fetched.takeIf { it.isNotEmpty() }
                    } finally {
                        connection.disconnect()
                    }
                }.onFailure { error -> Log.w(TAG, "Cover fetch failed", error) }
                    .getOrNull()
            }
        currentCoroutineContext().ensureActive()
        return bytes ?: throw DownloadFailure("cover_fetch_failed")
    }

    /**
     * Resolves lyrics, rewrites the tags when the status changed (real-genre
     * `TCON` plus the `TXXX:LYRICS_STATUS` frame), writes the exact staged
     * `.lrc` and embeds USLT/SYLT from it. The embed contract verifies
     * by reading back; absence/failure here (no resolver, resolve exception,
     * embed returning false, sidecar mismatch) is a job failure that retries.
     * A resolver [LyricsStatus.Error] result is different (SPEC-6, guide §5):
     * it records the Error status with an empty lyric text and completes.
     */
    private suspend fun runLyricsStep(
        entity: DownloadJobEntity,
        mp3: File,
        dir: File,
    ): DownloadJobEntity {
        val outputPath = checkNotNull(entity.outputPath)
        val resolver = lyricsResolver ?: throw DownloadFailure("lyrics_unavailable")
        val result =
            try {
                withTimeout(LYRICS_TIMEOUT_MS) { resolver.resolve(entity.toDomain().metadata) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Log.w(TAG, "Lyrics resolve failed for job ${entity.id}", error)
                throw DownloadFailure("lyrics_failed", error.javaClass.simpleName, error)
            }
        // SPEC-6 / guide §5: a resolver Error (every provider unreachable)
        // records the Error lyrics status and completes the song with an
        // empty lyric text; it never fails an otherwise-good download.
        val expectedText = canonicalLyricsText(result)
        var current = entity
        if (result.status != current.toDomain().lyricsStatus) {
            // Rewrite tags before embedding so the lyric frames written afterwards survive.
            writeTags(current, mp3, dir, result.status)
            current =
                persist(
                    current.copy(
                        lyricsStatus = result.status.name,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
        }
        val lrc = lrcFile(dir)
        withContext(Dispatchers.IO) { lrc.writeText(expectedText, Charsets.UTF_8) }
        val embedded =
            try {
                withTimeout(LYRICS_TIMEOUT_MS) { resolver.embed(mp3, lrc, expectedText) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Log.w(TAG, "Lyrics embed failed for job ${entity.id}", error)
                false
            }
        if (!embedded) throw DownloadFailure("lyrics_embed_failed")
        val stagedText =
            withContext(Dispatchers.IO) {
                if (lrc.exists()) runCatching { lrc.readText(Charsets.UTF_8) }.getOrNull() else null
            }
        if (stagedText != expectedText) throw DownloadFailure("lyrics_failed")
        upsertLyricsRow(outputPath, result.status)
        return current
    }

    /**
     * The exact sidecar/embed text for a resolved outcome (guide §4.4/§4.6):
     * Instrumental is canonical, Synced/ToFix require resolved text, and
     * Unsynced/None keep any resolved text (otherwise the empty text, embedded
     * and verified as empty). [LyricsStatus.Error] always maps to empty (SPEC-6).
     */
    private fun canonicalLyricsText(result: LyricsResult): String =
        when (result.status) {
            LyricsStatus.Instrumental -> {
                INSTRUMENTAL_LRC_TEXT
            }

            LyricsStatus.Synced, LyricsStatus.ToFix -> {
                result.lrcText?.takeIf { it.isNotBlank() } ?: throw DownloadFailure("lyrics_failed")
            }

            LyricsStatus.Unsynced, LyricsStatus.None, LyricsStatus.Error -> {
                // Error carries no text (SPEC-6): the empty sidecar is
                // embedded and verified exactly like Unsynced/None.
                if (result.status == LyricsStatus.Error) "" else result.lrcText ?: ""
            }
        }

    private suspend fun upsertLyricsRow(
        outputPath: String,
        status: LyricsStatus,
    ) {
        val existing = lyricsStatusDao.byPath(outputPath)
        lyricsStatusDao.upsert(
            DownloadLyricsStatusEntity(
                songPath = outputPath,
                songId = existing?.songId,
                status = status.name,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    private enum class PublishOutcome { Published, Duplicate }

    /**
     * Publishes the staged MP3+LRC pair under [libraryPublishMutex] without
     * clobbering: a destination that already exists with different content is
     * a duplicate (the other job's or user's file is kept), while byte-identical
     * content is this job's own earlier attempt (for example a crash between
     * the MP3 and LRC publishes) and completes idempotently. If publishing the
     * pair fails midway, only files created by this attempt are deleted.
     */
    private suspend fun publishPair(
        entity: DownloadJobEntity,
        mp3: File,
        dir: File,
    ): PublishOutcome =
        libraryPublishMutex.withLock {
            val destPath = checkNotNull(entity.outputPath)
            val lrcDestPath = lrcPathFor(destPath)
            val lrcSource = lrcFile(dir)
            var createdMp3 = false
            var createdLrc = false
            try {
                val mp3Exists = libraryPathExists(destPath)
                if (mp3Exists && !libraryFileMatches(destPath, mp3)) {
                    return@withLock PublishOutcome.Duplicate
                }
                val lrcExists = libraryPathExists(lrcDestPath)
                if (lrcExists && !libraryFileMatches(lrcDestPath, lrcSource)) {
                    return@withLock PublishOutcome.Duplicate
                }
                currentCoroutineContext().ensureActive()
                if (!mp3Exists) {
                    publishFileNoClobber(destPath, mp3, MIME_MP3, entity.id, entity.toDomain().metadata)
                    createdMp3 = true
                }
                if (!lrcExists) {
                    publishFileNoClobber(lrcDestPath, lrcSource, MIME_LRC, entity.id, entity.toDomain().metadata)
                    createdLrc = true
                }
                PublishOutcome.Published
            } catch (cancellation: CancellationException) {
                withContext(NonCancellable) { cleanupCreatedFiles(createdMp3, createdLrc, destPath, lrcDestPath) }
                throw cancellation
            } catch (failure: DownloadFailure) {
                cleanupCreatedFiles(createdMp3, createdLrc, destPath, lrcDestPath)
                throw failure
            } catch (throwable: Throwable) {
                Log.w(TAG, "Library publish failed", throwable)
                cleanupCreatedFiles(createdMp3, createdLrc, destPath, lrcDestPath)
                throw DownloadFailure("library_write_failed", throwable.javaClass.simpleName, throwable)
            }
        }

    private suspend fun cleanupCreatedFiles(
        createdMp3: Boolean,
        createdLrc: Boolean,
        mp3DestPath: String,
        lrcDestPath: String,
    ) {
        if (!createdMp3 && !createdLrc) return
        withContext(Dispatchers.IO) {
            if (createdLrc) deleteLibraryFile(lrcDestPath)
            if (createdMp3) deleteLibraryFile(mp3DestPath)
        }
    }

    /** Deletes a library file this attempt created (direct file first, then the SAF tree). */
    private fun deleteLibraryFile(path: String) {
        val file = File(path)
        if (runCatching { file.exists() && file.delete() }.getOrDefault(false)) return
        runCatching {
            appContext.findSAFDocumentFile(path)?.let { document ->
                DocumentsContract.deleteDocument(appContext.contentResolver, document.uri)
            }
        }
    }

    /**
     * Copies [source] to [destPath] without overwriting: direct-filesystem
     * publishes go through a job-owned `.part-` sibling moved into place and
     * SAF publishes through a job-owned temporary document renamed into
     * place, so a failure or cancellation never leaves a partial destination
     * (and never touches a destination that appeared concurrently).
     */
    private suspend fun publishFileNoClobber(
        destPath: String,
        source: File,
        mimeType: String,
        jobId: String,
        metadata: DownloadTrackMetadata,
    ) {
        withContext(Dispatchers.IO) {
            val destFile = File(destPath)
            val parent = destFile.parentFile ?: throw DownloadFailure("library_write_failed")
            if (allowedOutputRoots(metadata).none { isWithinDirectory(it, destFile) }) {
                throw DownloadFailure("library_write_failed")
            }
            currentCoroutineContext().ensureActive()
            if (!parent.exists()) parent.mkdirs()
            if (parent.canWrite()) {
                try {
                    publishDirectNoClobber(parent, destFile, source, jobId)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (failure: DownloadFailure) {
                    // canWrite() can report true on FUSE while the actual
                    // create still fails with EACCES (shared-storage volumes
                    // without an all-files grant). Fall back to the SAF tree
                    // the setup wizard granted instead of failing the job.
                    publishSafNoClobber(parent, destFile, source, mimeType, jobId)
                }
            } else {
                publishSafNoClobber(parent, destFile, source, mimeType, jobId)
            }
        }
    }

    private suspend fun publishDirectNoClobber(
        parent: File,
        destFile: File,
        source: File,
        jobId: String,
    ) {
        val temp = File(parent, "${destFile.name}.part-${workDirName(jobId)}")
        try {
            if (temp.exists()) temp.delete()
            source.inputStream().use { input ->
                FileOutputStream(temp).use { output -> input.copyTo(output, COPY_BUFFER_SIZE) }
            }
            if (temp.length() != source.length()) throw DownloadFailure("library_write_failed")
            currentCoroutineContext().ensureActive()
            try {
                Files.move(temp.toPath(), destFile.toPath())
            } catch (_: FileAlreadyExistsException) {
                throw DownloadFailure("library_write_failed")
            }
        } catch (cancellation: CancellationException) {
            runCatching { temp.delete() }
            throw cancellation
        } catch (failure: DownloadFailure) {
            runCatching { temp.delete() }
            throw failure
        } catch (_: Throwable) {
            runCatching { temp.delete() }
            throw DownloadFailure("library_write_failed")
        }
    }

    private suspend fun publishSafNoClobber(
        parent: File,
        destFile: File,
        source: File,
        mimeType: String,
        jobId: String,
    ) {
        val parentDoc =
            findOrCreateSafDir(parent.absolutePath)
                ?: throw DownloadFailure("storage_access_required")
        val tempName = "${destFile.name}.part-${workDirName(jobId)}"
        parentDoc.findFile(tempName)?.let { stale ->
            runCatching { DocumentsContract.deleteDocument(appContext.contentResolver, stale.uri) }
        }
        if (parentDoc.findFile(destFile.name) != null) {
            throw DownloadFailure("library_write_failed")
        }
        val tempDoc =
            parentDoc.createFile(mimeType, tempName)
                ?: throw DownloadFailure("library_write_failed")
        var renamed = false
        try {
            val copiedBytes =
                runCatching {
                    val output =
                        appContext.contentResolver.openOutputStream(tempDoc.uri)
                            ?: error("No output stream")
                    output.use { destination ->
                        source.inputStream().use { input -> input.copyTo(destination, COPY_BUFFER_SIZE) }
                    }
                }.getOrNull()
            if (copiedBytes == null || copiedBytes != source.length()) {
                throw DownloadFailure("library_write_failed")
            }
            currentCoroutineContext().ensureActive()
            val renamedUri =
                runCatching {
                    DocumentsContract.renameDocument(
                        appContext.contentResolver,
                        tempDoc.uri,
                        destFile.name,
                    )
                }.getOrNull()
            if (renamedUri == null) throw DownloadFailure("library_write_failed")
            renamed = true
        } catch (cancellation: CancellationException) {
            if (!renamed) {
                runCatching { DocumentsContract.deleteDocument(appContext.contentResolver, tempDoc.uri) }
            }
            throw cancellation
        } catch (failure: DownloadFailure) {
            if (!renamed) {
                runCatching { DocumentsContract.deleteDocument(appContext.contentResolver, tempDoc.uri) }
            }
            throw failure
        } catch (_: Throwable) {
            if (!renamed) {
                runCatching { DocumentsContract.deleteDocument(appContext.contentResolver, tempDoc.uri) }
            }
            throw DownloadFailure("library_write_failed")
        }
    }

    /** Byte-exact comparison between a library destination and a staged source. */
    private suspend fun libraryFileMatches(
        destPath: String,
        source: File,
    ): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val destInput: InputStream =
                    when {
                        File(destPath).exists() -> {
                            File(destPath).inputStream()
                        }

                        else -> {
                            val uri =
                                appContext.findSAFDocumentFile(destPath)?.uri
                                    ?: return@runCatching false
                            appContext.contentResolver.openInputStream(uri)
                                ?: return@runCatching false
                        }
                    }
                destInput.use { dest ->
                    source.inputStream().use { src ->
                        val destBuffer = ByteArray(COPY_BUFFER_SIZE)
                        val srcBuffer = ByteArray(COPY_BUFFER_SIZE)
                        var matches = true
                        var done = false
                        while (!done) {
                            val readDest = readChunk(dest, destBuffer)
                            val readSrc = readChunk(src, srcBuffer)
                            if (readDest != readSrc) {
                                matches = false
                                done = true
                            } else if (readDest < 0) {
                                done = true
                            } else {
                                var offset = 0
                                while (offset < readDest && matches) {
                                    if (destBuffer[offset] != srcBuffer[offset]) matches = false
                                    offset++
                                }
                                if (!matches) done = true
                            }
                        }
                        matches
                    }
                }
            }.getOrDefault(false)
        }

    private fun readChunk(
        input: InputStream,
        buffer: ByteArray,
    ): Int {
        var read = 0
        while (read < buffer.size) {
            val chunk = input.read(buffer, read, buffer.size - read)
            if (chunk < 0) break
            read += chunk
        }
        return if (read == 0) -1 else read
    }

    private fun findOrCreateSafDir(path: String): DocumentFile? {
        appContext.findSAFDocumentFile(path)?.takeIf { it.isDirectory }?.let { return it }
        var cursorPath: String? = path
        val missing = mutableListOf<String>()
        while (cursorPath != null) {
            val anchor = appContext.findSAFDocumentFile(cursorPath)
            if (anchor != null && anchor.isDirectory) {
                var document: DocumentFile = anchor
                for (segment in missing.asReversed()) {
                    document = document.createDirectory(segment) ?: return null
                }
                return document
            }
            val file = File(cursorPath)
            val parent = file.parent ?: return null
            if (parent == cursorPath) return null
            missing += file.name
            cursorPath = parent
        }
        return null
    }

    private suspend fun rescanPaths(paths: List<String>) {
        if (paths.isEmpty()) return
        withContext(Dispatchers.IO) {
            withTimeoutOrNull(RESCAN_TIMEOUT_MS) {
                suspendCancellableCoroutine { continuation ->
                    runCatching {
                        android.media.MediaScannerConnection.scanFile(
                            appContext,
                            paths.toTypedArray(),
                            null,
                        ) { _, _ ->
                            if (continuation.isActive) continuation.resume(Unit)
                        }
                    }.onFailure {
                        if (continuation.isActive) continuation.resume(Unit)
                    }
                }
            }
            runCatching {
                appContext.contentResolver.notifyChange(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    null,
                )
            }
        }
    }

    private suspend fun fillLyricsSongId(entity: DownloadJobEntity) {
        val path = entity.outputPath ?: return
        val song =
            withContext(Dispatchers.IO) {
                runCatching { songRepository.songByFilePath(path, ignoreBlacklist = true) }.getOrNull()
            } ?: return
        if (song.id <= 0L) return
        val existing = lyricsStatusDao.byPath(path)
        lyricsStatusDao.upsert(
            DownloadLyricsStatusEntity(
                songPath = path,
                songId = song.id,
                status = existing?.status ?: entity.lyricsStatus ?: LyricsStatus.None.name,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    // ---------------------------------------------------------------- playlist

    private suspend fun maybeRebuildFinishedPlaylists() {
        runCatching { jobDao.collectionIds() }
            .getOrDefault(emptyList())
            .forEach { maybeRebuildPlaylist(it) }
    }

    /**
     * Creates/updates the app playlist named after the collection once every
     * job of the collection is terminal, in collection (enqueue) order.
     * Songs already in the playlist that do not belong to this collection are
     * kept, ahead of the rebuilt collection block.
     */
    private suspend fun maybeRebuildPlaylist(collectionId: String?) {
        if (collectionId == null) return
        playlistMutex.withLock {
            val jobs = jobDao.byCollection(collectionId)
            if (jobs.isEmpty()) return@withLock
            if (jobs.any { stageOf(it) !in TERMINAL_STAGES }) return@withLock
            val first = jobs.first()
            if (!first.createPlaylist) return@withLock
            val name = first.collectionName?.takeIf { it.isNotBlank() } ?: return@withLock
            if (jobs.none { stageOf(it) == DownloadStage.Done || stageOf(it) == DownloadStage.Skipped }) return@withLock
            val songs =
                withContext(Dispatchers.IO) {
                    jobs
                        .filter { stageOf(it) == DownloadStage.Done || stageOf(it) == DownloadStage.Skipped }
                        .mapNotNull { job ->
                            val path = job.outputPath ?: return@mapNotNull null
                            runCatching {
                                songRepository.songByFilePath(path, ignoreBlacklist = true)
                            }.getOrNull()?.takeIf { it.id > 0L }
                        }.distinctBy { it.id }
                }
            if (songs.isEmpty()) return@withLock
            val playlist =
                playlistRepository.checkPlaylistExists(name).firstOrNull()
                    ?: PlaylistEntity(
                        playListId =
                            playlistRepository.createPlaylist(
                                PlaylistEntity(playlistName = name),
                            ),
                        playlistName = name,
                    )
            val existing = playlistRepository.playlistSongs(playlist.playListId)
            val collectionIds = songs.map { it.id }.toSet()
            val stale = existing.filter { it.id in collectionIds }
            if (stale.isNotEmpty()) playlistRepository.deleteSongsFromPlaylist(stale)
            playlistRepository.insertSongs(songs.map { it.toSongEntity(playlist.playListId) })
        }
    }

    // ------------------------------------------------------------------ retries

    private suspend fun failAttempt(
        jobId: String,
        code: String,
        detail: String?,
        cause: Throwable? = null,
    ) {
        val entity = jobDao.byId(jobId) ?: return
        val stage = stageOf(entity)
        if (stage in TERMINAL_STAGES) return
        val attempts = entity.attempts + 1
        val message =
            buildString {
                append(code)
                if (!detail.isNullOrBlank()) append(": ").append(detail.trim().take(120))
            }
        if (cause != null) {
            Log.w(TAG, "Download job $jobId failed at $stage ($message, attempt $attempts)", cause)
        } else {
            Log.w(TAG, "Download job $jobId failed at $stage ($message, attempt $attempts)")
        }
        if (stage == DownloadStage.Matching || stage == DownloadStage.Downloading) {
            // A failed extraction/download may hold a stale player JS or
            // throttled URL; clear caches so the next attempt extracts fresh.
            runCatching { matcher.clearExtractionCache() }
                .onFailure { error -> Log.w(TAG, "Could not clear the extraction cache", error) }
        }
        if (attempts >= MAX_ATTEMPTS) {
            persist(
                entity.copy(
                    stage = DownloadStage.Failed.name,
                    progress = 0f,
                    error = message,
                    attempts = attempts,
                    nextAttemptAt = 0L,
                ),
            )
        } else {
            persist(
                entity.copy(
                    // Keep the current stage: the ladder resumes in place (Range download, re-encode, retag...).
                    progress = 0f,
                    error = message,
                    attempts = attempts,
                    nextAttemptAt = System.currentTimeMillis() + backoffMs(attempts),
                ),
            )
        }
        kick.trySend(Unit)
    }

    private fun backoffMs(attempts: Int): Long = minOf(BASE_BACKOFF_MS shl (attempts - 1).coerceIn(0, 3), MAX_BACKOFF_MS)

    // ------------------------------------------------------------------ helpers

    private suspend fun persist(entity: DownloadJobEntity): DownloadJobEntity {
        val stamped = entity.copy(updatedAt = System.currentTimeMillis())
        jobDao.upsert(stamped)
        return stamped
    }

    private suspend fun transition(
        entity: DownloadJobEntity,
        stage: DownloadStage,
    ): DownloadJobEntity {
        // SPEC-1 defense in depth: never overwrite a terminal stage (e.g. a
        // cancel persisted while this job was between steps).
        val fresh = jobDao.byId(entity.id) ?: return entity
        if (stageOf(fresh) in TERMINAL_STAGES) return fresh
        return persist(
            fresh.copy(
                stage = stage.name,
                progress = 0f,
                error = null,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    /** True when the persisted stage no longer allows this run to continue (SPEC-1). */
    private suspend fun isStopped(jobId: String): Boolean {
        val fresh = jobDao.byId(jobId) ?: return true
        val stage = stageOf(fresh)
        return stage in TERMINAL_STAGES || stage == DownloadStage.NeedsChoice
    }

    private fun stageOf(entity: DownloadJobEntity): DownloadStage = runCatching { DownloadStage.valueOf(entity.stage) }.getOrDefault(DownloadStage.Queued)

    private fun stageRank(stage: DownloadStage): Int =
        when (stage) {
            DownloadStage.Queued -> 0
            DownloadStage.Matching, DownloadStage.NeedsChoice -> 1
            DownloadStage.Downloading -> 2
            DownloadStage.Encoding -> 3
            DownloadStage.Tagging -> 4
            DownloadStage.Lyrics -> 5
            DownloadStage.Verifying -> 6
            DownloadStage.Done -> 7
            DownloadStage.Skipped, DownloadStage.Failed, DownloadStage.Cancelled -> 7
        }

    private fun codeForStage(stage: DownloadStage): String =
        when (stage) {
            DownloadStage.Matching, DownloadStage.NeedsChoice -> "match_failed"
            DownloadStage.Downloading -> "download_failed"
            DownloadStage.Encoding -> "transcode_failed"
            DownloadStage.Tagging -> "tagging_failed"
            DownloadStage.Lyrics -> "lyrics_failed"
            DownloadStage.Verifying -> "verify_failed"
            else -> "pipeline_failed"
        }

    private suspend fun isDuplicate(
        entity: DownloadJobEntity,
        metadata: DownloadTrackMetadata,
    ): Boolean {
        val path = entity.outputPath ?: computeOutputPath(metadata)
        if (libraryPathExists(path)) return true
        val history = jobDao.all()
        val inHistory =
            history.any { other ->
                other.id != entity.id &&
                    stageOf(other) in setOf(DownloadStage.Done, DownloadStage.Skipped) &&
                    (other.outputPath == path || idsMatch(metadata, other.toDomain().metadata)) &&
                    other.outputPath?.let { libraryPathExists(it) } == true
            }
        if (inHistory) return true
        return hasLibraryDuplicate(metadata, allowKeyOnlyMatch = false)
    }

    private data class LibraryTagIdentity(
        val spotifyId: String?,
        val isrc: String?,
    )

    /** A cached library song with its normalized identity fields computed once per index build. */
    private data class LibraryIndexEntry(
        val song: Song,
        val titleNorm: String,
        val artistNorm: String,
        val albumNorm: String,
    )

    private suspend fun invalidateLibraryIndex() {
        libraryIndexMutex.withLock {
            librarySongsCacheAt = 0L
            libraryTagCache.clear()
        }
        // Coarse presence signal (PERF-1): a finished/rescanned song is a
        // library change, so registered tracks recompute once.
        libraryVersion.update { it + 1L }
    }

    /** TTL-cached MediaStore song index (no tag reads); refreshed lazily on demand, never by polling. */
    private suspend fun librarySongs(): List<LibraryIndexEntry> {
        val now = System.currentTimeMillis()
        if (librarySongsCacheAt > 0L && now - librarySongsCacheAt < LIBRARY_INDEX_TTL_MS) {
            return librarySongsCache
        }
        val songs =
            withContext(Dispatchers.IO) {
                runCatching { songRepository.songs() }.getOrDefault(emptyList())
            }
        librarySongsCache =
            songs.map { song ->
                LibraryIndexEntry(
                    song = song,
                    titleNorm = normalizeLoose(song.title),
                    artistNorm = normalizeLoose(songMainArtist(song)),
                    albumNorm = normalizeLoose(song.albumName),
                )
            }
        librarySongsCacheAt = System.currentTimeMillis()
        libraryTagCache.clear()
        return librarySongsCache
    }

    /**
     * Bounded library-wide duplicate check for files this manager did not
     * download, at any path: the cached [librarySongs] index narrows
     * candidates by normalized title/main-artist, only those candidates get
     * WOAS (Spotify URL) / ISRC tag reads (cached per path), and a strong
     * title+artist+album+duration key additionally proves Deezer identity
     * (Deezer ids have no tag frame). Runs off the main thread under
     * [libraryIndexMutex]; presence rows reuse the same caches instead of
     * rescanning the library per row.
     */
    private suspend fun hasLibraryDuplicate(
        metadata: DownloadTrackMetadata,
        allowKeyOnlyMatch: Boolean,
    ): Boolean =
        withContext(Dispatchers.IO) {
            libraryIndexMutex.withLock {
                val targetTitle = normalizeLoose(metadata.title)
                if (targetTitle.isBlank()) return@withLock false
                val targetArtist = normalizeLoose(rawMainArtist(metadata) ?: "")
                val targetAlbum = normalizeLoose(metadata.album ?: "")
                val targetSpotifyId =
                    metadata.spotifyId?.trim()?.takeIf { it.isNotBlank() }
                        ?: extractSpotifyTrackId(metadata.spotifyUrl)
                val targetIsrc = normalizeIsrc(metadata.isrc)
                val hasDeezerId = !metadata.deezerId.isNullOrBlank()
                if (!allowKeyOnlyMatch && targetSpotifyId == null && targetIsrc == null && !hasDeezerId) {
                    return@withLock false
                }
                val candidates =
                    librarySongs().filter { entry ->
                        entry.titleNorm == targetTitle &&
                            (targetArtist.isBlank() || entry.artistNorm == targetArtist)
                    }
                candidates.any { entry ->
                    val song = entry.song
                    currentCoroutineContext().ensureActive()
                    val songAlbum = entry.albumNorm
                    val albumMissing =
                        targetAlbum.isMissingAlbumName() || songAlbum.isMissingAlbumName()
                    val albumOk = albumMissing || targetAlbum == songAlbum
                    val durationsKnown = metadata.durationMs > 0L && song.duration > 0L
                    val durationDiff = metadata.durationMs - song.duration
                    val durationOk =
                        if (durationsKnown) {
                            durationDiff in -2_000L..2_000L
                        } else {
                            albumOk && !albumMissing
                        }
                    val keyIdentityOk =
                        allowKeyOnlyMatch || hasDeezerId
                    if (
                        keyIdentityOk && albumOk && durationOk &&
                        (targetArtist.isNotBlank() || (!albumMissing && durationsKnown))
                    ) {
                        return@any true
                    }
                    if (targetSpotifyId != null || targetIsrc != null) {
                        val tags = libraryTagIdentity(song)
                        if (targetSpotifyId != null && tags.spotifyId == targetSpotifyId) return@any true
                        if (targetIsrc != null && tags.isrc != null && tags.isrc == targetIsrc) return@any true
                    }
                    false
                }
            }
        }

    /** WOAS Spotify id + ISRC for one library file, cached per path; IO caller required. */
    private fun libraryTagIdentity(song: Song): LibraryTagIdentity {
        val cached = libraryTagCache[song.data]
        val now = System.currentTimeMillis()
        if (cached != null && now - cached.first < LIBRARY_INDEX_TTL_MS) return cached.second
        val identity =
            runCatching {
                val tags = MetadataReader(song.uri).all()
                val values = tags.values.flatMap { it.asList() }
                val spotifyId =
                    values.firstNotNullOfOrNull { value ->
                        SPOTIFY_TRACK_ID_REGEX.find(value)?.groupValues?.getOrNull(1)
                    }
                val isrcValue =
                    tags["ISRC"]?.firstOrNull()
                        ?: tags.entries
                            .firstOrNull { it.key.equals("TSRC", ignoreCase = true) }
                            ?.value
                            ?.firstOrNull()
                        ?: values.firstOrNull { value ->
                            ISRC_NORMALIZED_REGEX.matches(normalizeIsrc(value) ?: "")
                        }
                LibraryTagIdentity(spotifyId = spotifyId, isrc = normalizeIsrc(isrcValue))
            }.getOrDefault(LibraryTagIdentity(spotifyId = null, isrc = null))
        libraryTagCache[song.data] = now to identity
        return identity
    }

    private fun rawMainArtist(metadata: DownloadTrackMetadata): String? =
        metadata.artists.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: metadata.albumArtist?.takeIf { it.isNotBlank() }

    private fun songMainArtist(song: Song): String {
        val artist = song.artistName.substringBefore('/').substringBefore(',')
        val normalized = normalizeLoose(artist)
        if (normalized.isNotBlank() && normalized != "unknown") return artist
        val albumArtist = song.albumArtistName ?: return artist
        return albumArtist.substringBefore('/').substringBefore(',')
    }

    private fun normalizeLoose(raw: String): String {
        val stripped =
            Normalizer.normalize(raw, Normalizer.Form.NFD).replace(COMBINING_MARKS_REGEX, "")
        return stripped
            .lowercase()
            .replace(NON_ALNUM_REGEX, " ")
            .replace(SPACES_REGEX, " ")
            .trim()
    }

    private fun normalizeIsrc(raw: String?): String? =
        raw
            ?.uppercase()
            ?.replace(ISRC_STRIP_REGEX, "")
            ?.takeIf { it.length >= 10 }

    private fun extractSpotifyTrackId(raw: String?): String? = raw?.let { SPOTIFY_TRACK_ID_REGEX.find(it)?.groupValues?.getOrNull(1) }

    private fun String.isMissingAlbumName(): Boolean = isBlank() || this == "unknown" || this == "unknown album"

    private fun idsMatch(
        metadata: DownloadTrackMetadata,
        other: DownloadTrackMetadata,
    ): Boolean =
        (metadata.deezerId != null && metadata.deezerId == other.deezerId) ||
            (metadata.spotifyId != null && metadata.spotifyId == other.spotifyId) ||
            (metadata.isrc != null && metadata.isrc == other.isrc)

    /**
     * Library presence at a logical path: MediaStore first (indexed), then the
     * direct file, then a persisted SAF tree. Identity beyond the path (same
     * WOAS/ISRC/Deezer id at another path, including files this manager did
     * not download) is covered separately by [hasLibraryDuplicate].
     */
    private fun libraryPathExists(path: String): Boolean {
        if (mediaStoreHasPath(path)) return true
        if (runCatching { File(path).exists() }.getOrDefault(false)) return true
        return runCatching { appContext.findSAFDocumentFile(path) != null }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun mediaStoreHasPath(path: String): Boolean =
        runCatching {
            appContext.contentResolver
                .query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Audio.Media._ID),
                    "${MediaStore.Audio.Media.DATA} = ?",
                    arrayOf(path),
                    null,
                )?.use { it.moveToFirst() } ?: false
        }.getOrDefault(false)

    private suspend fun hasClaimable(): Boolean = jobDao.all().any { stageOf(it) in CLAIMABLE_STAGES }

    private fun refreshIdle() {
        val gate = gateState.value
        val now = System.currentTimeMillis()
        val busy =
            runningCount.value > 0 ||
                (
                    !gate.paused && !gate.networkBlocked && !hostLost &&
                        entitiesState.value.any {
                            stageOf(it) in CLAIMABLE_STAGES && it.nextAttemptAt <= now
                        }
                )
        idleState.value = !busy
    }

    private fun registerNetworkCallback() {
        val manager =
            appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        runCatching {
            manager.registerDefaultNetworkCallback(
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        evaluateNetworkGate(restoreHost = true)
                    }

                    override fun onLost(network: Network) {
                        evaluateNetworkGate()
                    }

                    override fun onCapabilitiesChanged(
                        network: Network,
                        capabilities: NetworkCapabilities,
                    ) {
                        evaluateNetworkGate(restoreHost = true)
                    }
                },
            )
        }
    }

    internal fun computeOutputPath(metadata: DownloadTrackMetadata): String =
        // 5A: an owned-skip job points at the existing library file so the
        // playlist rebuild resolves the library song (in collection order).
        metadata.ownedLibraryPath?.takeIf { it.isNotBlank() }
            // Shared rule (run-12 wiring + fw/fw2): the review/form previews
            // compute the exact same path under the job's chosen root/layout.
            ?: DownloadOutputPaths.absolutePath(effectiveDownloadsRoot(metadata).path, metadata)

    /**
     * The job's output root: its review-chosen folder, else the last chosen
     * downloads folder, else the configured library root.
     */
    private fun effectiveDownloadsRoot(metadata: DownloadTrackMetadata): File =
        metadata.outputRootPath?.takeIf { it.isNotBlank() }?.let { File(it) }
            ?: Preferences.downloadsOutputRoot?.takeIf { it.isNotBlank() }?.let { File(it) }
            ?: Preferences.startDirectory

    /**
     * Roots a stored/published destination may live in: the library root plus
     * any user-chosen downloads root (run-12 fw). Containment inside one of
     * them is unchanged; the chosen root is itself user-granted via SAF.
     */
    private fun allowedOutputRoots(metadata: DownloadTrackMetadata): List<File> =
        listOfNotNull(
            Preferences.startDirectory,
            metadata.outputRootPath?.takeIf { it.isNotBlank() }?.let { File(it) },
            Preferences.downloadsOutputRoot?.takeIf { it.isNotBlank() }?.let { File(it) },
        ).distinctBy { runCatching { it.canonicalPath }.getOrDefault(it.absolutePath) }

    private fun canonicalFileOf(file: File): File = runCatching { file.canonicalFile }.getOrDefault(file.absoluteFile)

    /** Canonical containment: [candidate] must resolve strictly inside [directory]. */
    private fun isWithinDirectory(
        directory: File,
        candidate: File,
    ): Boolean {
        val dirPath = canonicalFileOf(directory).path
        val candidatePath = canonicalFileOf(candidate).path
        return candidatePath.startsWith(dirPath + File.separator)
    }

    /** Rejects dot/dot-dot/empty segments (after the leading root slash) in a stored path. */
    private fun hasCleanSegments(path: String): Boolean {
        if (path.isBlank()) return false
        val rawSegments = path.split('/')
        val segments =
            if (rawSegments.firstOrNull()?.isEmpty() == true) rawSegments.drop(1) else rawSegments
        return segments.isNotEmpty() && segments.none { it.isEmpty() || it == "." || it == ".." }
    }

    private fun lrcPathFor(mp3Path: String): String =
        if (mp3Path.endsWith(".mp3", ignoreCase = true)) {
            mp3Path.dropLast(4) + ".lrc"
        } else {
            "$mp3Path.lrc"
        }

    private fun workDir(jobId: String): File = File(appContext.cacheDir, "downloads/${workDirName(jobId)}")

    /**
     * Cache-safe directory/temp name for a job id: sanitized, plus a stable
     * discriminator when sanitizing changed the id (collection ids are
     * untrusted and may contain separators or dot segments).
     */
    private fun workDirName(jobId: String): String {
        val sanitized = sanitizeId(jobId)
        if (sanitized == jobId) return sanitized
        val discriminator = Integer.toUnsignedString(jobId.hashCode(), 36)
        return "${sanitized.take(MAX_ID_LENGTH - discriminator.length - 1)}-$discriminator"
    }

    private fun audioFile(dir: File): File = File(dir, "audio.bin")

    private fun mp3File(dir: File): File = File(dir, "track.mp3")

    private fun lrcFile(dir: File): File = File(dir, "track.lrc")

    private fun coverFile(dir: File): File = File(dir, "cover.jpg")

    private fun trackKey(metadata: DownloadTrackMetadata): String {
        val raw =
            metadata.deezerId?.takeIf { it.isNotBlank() }?.let { "dz-$it" }
                ?: metadata.spotifyId?.takeIf { it.isNotBlank() }?.let { "sp-$it" }
                ?: metadata.isrc?.takeIf { it.isNotBlank() }?.let { "isrc-$it" }
                ?: listOfNotNull(
                    metadata.artists.firstOrNull(),
                    metadata.albumArtist,
                    metadata.album,
                    metadata.title,
                ).joinToString("-")
        return sanitizeId(raw.ifBlank { "track" })
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_', '-', '.')
        return cleaned.ifBlank { "track" }.take(MAX_ID_LENGTH)
    }

    // Delegates to the shared rule so the form preview and the real output agree.
    private fun sanitizeSegment(
        raw: String?,
        fallback: String,
    ): String = DownloadOutputPaths.sanitizeSegment(raw, fallback)

    private fun ByteArray.isJpegBytes(): Boolean = size >= 3 && this[0] == 0xFF.toByte() && this[1] == 0xD8.toByte() && this[2] == 0xFF.toByte()

    private class DownloadFailure(
        val code: String,
        val detail: String? = null,
        cause: Throwable? = null,
    ) : Exception(code, cause)

    companion object {
        private const val TAG = "WorkDownloadManager"
        internal const val WORK_NAME = "downloads_pipeline"

        /** Internal picked-cover directory shared with the download UI (run-12 wiring). */
        internal const val LOCAL_COVERS_DIR_NAME = "download_covers"
        private const val MAX_CONCURRENT = 2
        private const val MAX_ATTEMPTS = 3
        private const val BASE_BACKOFF_MS = 10_000L
        private const val MAX_BACKOFF_MS = 60_000L
        private const val MIN_WAKE_DELAY_MS = 250L
        private const val MAX_WAKE_DELAY_MS = 60_000L
        private const val CONNECT_TIMEOUT_MS = 30_000
        private const val READ_TIMEOUT_MS = 60_000

        // Per-stage deadlines (dl-stuck-fw12): every step that can block on
        // the network, the extractor, a codec or a resolver is bounded so a
        // hung call fails the attempt (retryable) instead of pinning the job
        // in its stage forever. The matcher enforces its own bounds
        // internally; these are the manager-side backstops for the
        // cooperative (cancellable) calls.
        private const val TRANSCODE_TIMEOUT_MS = 600_000L
        private const val TAGGING_TIMEOUT_MS = 180_000L
        private const val VERIFY_TIMEOUT_MS = 120_000L
        private const val LYRICS_TIMEOUT_MS = 180_000L
        private const val ENRICH_TIMEOUT_MS = 60_000L

        /** No audio byte for this long while Downloading means a stalled stream, not a slow one. */
        private const val DOWNLOAD_STALL_TIMEOUT_MS = 120_000L
        private const val COPY_BUFFER_SIZE = 64 * 1024
        private const val PROGRESS_PERSIST_INTERVAL_MS = 500L
        private const val RESCAN_TIMEOUT_MS = 10_000L
        private const val MAX_COVER_BYTES = 8 * 1024 * 1024
        private const val MAX_ID_LENGTH = 120

        // Audio download bound (SEC-1): 512 kbps ceiling x4 headroom, expressed
        // per second of expected duration, with a 32 MiB floor and 512 MiB ceiling.
        private const val AUDIO_CAP_BYTES_PER_SECOND = 256_000L
        private const val MIN_AUDIO_BYTES = 32L * 1024L * 1024L
        private const val MAX_AUDIO_BYTES = 512L * 1024L * 1024L
        private const val MAX_REDIRECTS = 5
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

        // Segment sanitization lives in DownloadOutputPaths (shared with the UI preview).
        private const val HTTP_RANGE_UNSATISFIABLE = 416
        private const val MIME_MP3 = "audio/mpeg"
        private const val MIME_LRC = "text/plain"
        private const val INSTRUMENTAL_LRC_TEXT = "[au: instrumental]"
        private const val LIBRARY_INDEX_TTL_MS = 5 * 60_000L

        private val SPOTIFY_TRACK_ID_REGEX =
            Regex("(?:spotify\\.com/track/|spotify:track:)([A-Za-z0-9]{22})")
        private val ISRC_NORMALIZED_REGEX = Regex("[A-Z]{2}[A-Z0-9]{3}[0-9]{7}")
        private val COMBINING_MARKS_REGEX = Regex("\\p{Mn}+")
        private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
        private val SPACES_REGEX = Regex(" +")
        private val ISRC_STRIP_REGEX = Regex("[^A-Z0-9]")

        private val CLAIMABLE_STAGES =
            setOf(
                DownloadStage.Queued,
                DownloadStage.Matching,
                DownloadStage.Downloading,
                DownloadStage.Encoding,
                DownloadStage.Tagging,
                DownloadStage.Lyrics,
                DownloadStage.Verifying,
            )

        private val ACTIVE_STAGES = CLAIMABLE_STAGES - DownloadStage.Queued

        private val TERMINAL_STAGES =
            setOf(
                DownloadStage.Done,
                DownloadStage.Skipped,
                DownloadStage.Failed,
                DownloadStage.Cancelled,
            )

        /** Terminal stages that a fresh enqueue with the same id may revive. */
        private val REVIVABLE_STAGES =
            setOf(
                DownloadStage.Done,
                DownloadStage.Skipped,
                DownloadStage.Failed,
                DownloadStage.Cancelled,
            )
    }
}
