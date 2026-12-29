/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.data.local.lyrics.ai

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.provider.OpenableColumns
import com.ssilencce.data.local.repository.LyricsRepository
import com.ssilencce.data.local.tags.ExtraTagsIndex
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.lyrics.LyricsSource
import com.ssilencce.data.model.lyrics.LyricsSourceChoice
import com.ssilencce.data.model.lyrics.LyricsSourceSelection
import com.ssilencce.data.remote.ai.AiCorrectionLine
import com.ssilencce.data.remote.ai.AiCorrectionOutcome
import com.ssilencce.data.remote.ai.AiLyricsError
import com.ssilencce.data.remote.ai.AiResult
import com.ssilencce.data.remote.ai.CorrectionClient
import com.ssilencce.data.remote.ai.TranscriptionClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class AiTranscriptionStage {
    Preparing,
    Uploading,
    Transcribing,
    Correcting,
    Aligning,
}

sealed interface AiTranscriptionFailure {
    data object NoSpeech : AiTranscriptionFailure

    data object NotConfigured : AiTranscriptionFailure

    data class Provider(
        val error: AiLyricsError,
    ) : AiTranscriptionFailure
}

sealed interface AiSongTranscriptionState {
    val songId: Long

    data class Running(
        override val songId: Long,
        val stage: AiTranscriptionStage,
    ) : AiSongTranscriptionState

    data class Review(
        override val songId: Long,
        val song: Song,
        val model: String,
        val lyrics: String,
        val synchronized: Boolean,
        val revision: Long,
        val saving: Boolean = false,
    ) : AiSongTranscriptionState

    data class Error(
        override val songId: Long,
        val song: Song,
        val failure: AiTranscriptionFailure,
    ) : AiSongTranscriptionState
}

data class AiMeteredUploadConfirmation(
    val songId: Long,
    val song: Song,
    val approxBytes: Long?,
    val kind: AiRequestKind = AiRequestKind.Transcription,
)

sealed interface AiLyricsTranscriptionEvent {
    data class Saved(
        val songId: Long,
        val song: Song,
        val fileWritten: Boolean,
        val fileWriteFailed: Boolean,
    ) : AiLyricsTranscriptionEvent

    data class OverwriteRequired(
        val songId: Long,
        val writeToFile: Boolean,
    ) : AiLyricsTranscriptionEvent

    data class SaveFailed(
        val songId: Long,
    ) : AiLyricsTranscriptionEvent

    data class Busy(
        val requestedSongId: Long,
        val activeSongId: Long?,
        val alignment: Boolean = false,
    ) : AiLyricsTranscriptionEvent
}

/**
 * Application-scoped single-job transcription manager keyed by song id.
 *
 * Only one paid request runs at a time. A transcription keeps running off the main thread when
 * the lyrics screen is left or the current song changes; finished results wait in memory for
 * review until saved/discarded or the process dies. States for different songs (a running job, a
 * pending review, an error) live in [states] under their song id. Nothing here uses WorkManager,
 * wakelocks or polling.
 */
class AiLyricsTranscriptionManager(
    context: Context,
    private val settingsStore: AiLyricsSettingsStore,
    private val credentialStore: AiCredentialStore,
    private val transcriptionClient: TranscriptionClient,
    private val correctionClient: CorrectionClient,
    private val repository: LyricsRepository,
    private val extraTagsIndex: ExtraTagsIndex,
    preferences: SharedPreferences,
) {
    private val appContext: Context = context.applicationContext ?: context
    private val credentialPreferences: SharedPreferences =
        appContext.getSharedPreferences(AiCredentialStore.PREFERENCES_FILE, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val saveLock = Any()
    private var activeJob: Job? = null
    private var activeSongId: Long? = null
    private var activeGeneration: Long = -1L
    private var activeKind: AiRequestKind = AiRequestKind.Transcription

    @Volatile
    private var pendingAlignment: PendingAlignmentRequest? = null
    private var generationCounter = 0L
    private val reviewRevision = AtomicLong(0L)
    private val alignmentRevision = AtomicLong(0L)
    private val configuredCheck = AtomicLong(0L)

    private val _states = MutableStateFlow<Map<Long, AiSongTranscriptionState>>(emptyMap())
    val states: StateFlow<Map<Long, AiSongTranscriptionState>> = _states.asStateFlow()

    private val _alignmentStates = MutableStateFlow<Map<Long, AiSongAlignmentState>>(emptyMap())
    val alignmentStates: StateFlow<Map<Long, AiSongAlignmentState>> = _alignmentStates.asStateFlow()

    private val _pendingMetered = MutableStateFlow<AiMeteredUploadConfirmation?>(null)
    val pendingMetered: StateFlow<AiMeteredUploadConfirmation?> = _pendingMetered.asStateFlow()

    private val _configured = MutableStateFlow(false)
    val configured: StateFlow<Boolean> = _configured.asStateFlow()

    private val _events = MutableSharedFlow<AiLyricsTranscriptionEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<AiLyricsTranscriptionEvent> = _events.asSharedFlow()

    private val preferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key.startsWith("ai_lyrics")) refreshConfigured()
        }

    private val credentialListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> refreshConfigured() }

    init {
        preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
        credentialPreferences.registerOnSharedPreferenceChangeListener(credentialListener)
        refreshConfigured()
    }

    /** Starts an explicit transcription for [song]. Second taps never start a second request. */
    fun requestTranscription(
        song: Song,
        confirmedMetered: Boolean = false,
    ) {
        if (song == Song.emptySong || song.id <= 0L) return
        var newJob: Job? = null
        var busyActiveSongId: Long? = null
        var busy = false
        var busyAlignment = false
        synchronized(lock) {
            if (activeJob != null) {
                if (activeSongId != song.id) {
                    busy = true
                    busyActiveSongId = activeSongId
                    busyAlignment = activeKind == AiRequestKind.Alignment
                }
            } else {
                val generation = ++generationCounter
                val job =
                    scope.launch(start = CoroutineStart.LAZY) {
                        runTranscription(song, confirmedMetered, generation)
                    }
                activeJob = job
                activeSongId = song.id
                activeGeneration = generation
                activeKind = AiRequestKind.Transcription
                newJob = job
            }
        }
        if (busy) {
            _events.tryEmit(
                AiLyricsTranscriptionEvent.Busy(song.id, busyActiveSongId, alignment = busyAlignment),
            )
            return
        }
        val job = newJob ?: return
        _pendingMetered.value = null
        pendingAlignment = null
        job.invokeOnCompletion {
            synchronized(lock) {
                if (activeJob === job) {
                    activeJob = null
                    activeSongId = null
                }
            }
        }
        job.start()
    }

    /**
     * Starts an explicit AI alignment for the user's plain [lyricsText] of [song]. Reuses the
     * single-job pipeline, metered confirmation and cancel handling of transcription. A second
     * request never starts while another job runs, and an unreviewed alignment result is kept
     * until the sync editor consumes it (requesting again while a review is pending reuses it).
     */
    fun requestAlignment(
        song: Song,
        lyricsText: String,
        source: LyricsSource,
        origin: AiAlignmentOrigin,
        confirmedMetered: Boolean = false,
    ) {
        if (song == Song.emptySong || song.id <= 0L) return
        if (AiLyricsAligner.plainLines(lyricsText).isEmpty()) return
        var newJob: Job? = null
        var busyActiveSongId: Long? = null
        var busy = false
        var alreadyReviewing = false
        synchronized(lock) {
            if (activeJob != null) {
                if (activeSongId != song.id || activeKind != AiRequestKind.Alignment) {
                    busy = true
                    busyActiveSongId = activeSongId
                }
            } else if (_alignmentStates.value[song.id] is AiSongAlignmentState.Review) {
                alreadyReviewing = true
            } else {
                val generation = ++generationCounter
                val job =
                    scope.launch(start = CoroutineStart.LAZY) {
                        runAlignment(song, lyricsText, source, origin, confirmedMetered, generation)
                    }
                activeJob = job
                activeSongId = song.id
                activeGeneration = generation
                activeKind = AiRequestKind.Alignment
                newJob = job
            }
        }
        if (alreadyReviewing) return
        if (busy) {
            _events.tryEmit(AiLyricsTranscriptionEvent.Busy(song.id, busyActiveSongId, alignment = true))
            return
        }
        val job = newJob ?: return
        _pendingMetered.value = null
        pendingAlignment = null
        job.invokeOnCompletion {
            synchronized(lock) {
                if (activeJob === job) {
                    activeJob = null
                    activeSongId = null
                }
            }
        }
        job.start()
    }

    fun confirmMeteredTranscription() {
        val pending = _pendingMetered.value ?: return
        _pendingMetered.value = null
        val pendingAlign = pendingAlignment
        pendingAlignment = null
        if (pending.kind == AiRequestKind.Alignment && pendingAlign != null && pendingAlign.song.id == pending.songId) {
            requestAlignment(
                song = pendingAlign.song,
                lyricsText = pendingAlign.lyricsText,
                source = pendingAlign.source,
                origin = pendingAlign.origin,
                confirmedMetered = true,
            )
        } else {
            requestTranscription(pending.song, confirmedMetered = true)
        }
    }

    fun cancelMeteredTranscription() {
        _pendingMetered.value = null
        pendingAlignment = null
    }

    fun cancel(songId: Long) {
        val jobToCancel: Job?
        synchronized(lock) {
            val currentJob = activeJob
            if (activeSongId == songId && currentJob != null) {
                jobToCancel = currentJob
                activeJob = null
                activeSongId = null
                activeGeneration = -1L
            } else {
                jobToCancel = null
            }
        }
        if (jobToCancel != null) jobToCancel.cancel()
        if (_pendingMetered.value?.songId == songId) _pendingMetered.value = null
        if (pendingAlignment?.song?.id == songId) pendingAlignment = null
        _states.update { map ->
            if (map[songId] is AiSongTranscriptionState.Running) map - songId else map
        }
        _alignmentStates.update { map ->
            if (map[songId] is AiSongAlignmentState.Running) map - songId else map
        }
    }

    /** Removes a reviewed alignment result once the sync editor has loaded it. */
    fun consumeAlignmentReview(
        songId: Long,
        revision: Long,
    ) {
        _alignmentStates.update { map ->
            val current = map[songId] as? AiSongAlignmentState.Review
            if (current != null && current.revision == revision) map - songId else map
        }
    }

    /** Drops a finished alignment error for [songId] (leaving a running job or review intact). */
    fun dismissAlignmentError(songId: Long) {
        _alignmentStates.update { map ->
            if (map[songId] is AiSongAlignmentState.Error) map - songId else map
        }
    }

    fun updateReviewText(
        songId: Long,
        text: String,
    ) {
        _states.update { map ->
            val current = map[songId] as? AiSongTranscriptionState.Review ?: return@update map
            if (current.saving) map else map + (songId to current.copy(lyrics = text))
        }
    }

    fun discardReview(songId: Long) {
        _states.update { map ->
            val current = map[songId] as? AiSongTranscriptionState.Review ?: return@update map
            if (current.saving) map else map - songId
        }
    }

    /**
     * Saves the reviewed text as the song's stored lyrics (`AI (<model>)`) and optionally embeds
     * it in the song file. When lyrics appeared meanwhile, emits [OverwriteRequired] without
     * saving unless [overwriteExisting] is true.
     */
    fun requestSave(
        songId: Long,
        text: String,
        writeToFile: Boolean,
        overwriteExisting: Boolean = false,
    ) {
        val content = text.trim()
        if (content.isEmpty()) return
        val review =
            synchronized(saveLock) {
                val current = _states.value[songId] as? AiSongTranscriptionState.Review ?: return
                if (current.saving) return
                val updated = current.copy(lyrics = content, saving = true)
                _states.value = _states.value + (songId to updated)
                updated
            }
        scope.launch {
            performSave(
                songId = songId,
                revision = review.revision,
                review = review,
                text = content,
                writeToFile = writeToFile,
                overwriteExisting = overwriteExisting,
            )
        }
    }

    private suspend fun performSave(
        songId: Long,
        revision: Long,
        review: AiSongTranscriptionState.Review,
        text: String,
        writeToFile: Boolean,
        overwriteExisting: Boolean,
    ) {
        try {
            if (!overwriteExisting && hasExistingLyrics(review.song)) {
                restoreReviewSaving(songId, revision)
                _events.emit(AiLyricsTranscriptionEvent.OverwriteRequired(songId, writeToFile))
                return
            }
            val provider = "AI (${review.model})"
            if (!repository.saveStoredLyrics(review.song, text, provider)) {
                restoreReviewSaving(songId, revision)
                _events.emit(AiLyricsTranscriptionEvent.SaveFailed(songId))
                return
            }
            runCatching {
                repository.setLyricsSourceSelection(
                    songId,
                    LyricsSourceSelection(source = LyricsSourceChoice.Downloaded),
                )
            }
            var fileWriteFailed = false
            if (writeToFile) {
                val embedded = AiLyricsFileEmbedder.embed(appContext, review.song, text)
                if (embedded) {
                    repository.invalidateEmbeddedLyricsCache(songId)
                    extraTagsIndex.invalidateSongs(listOf(songId))
                    scope.launch { runCatching { extraTagsIndex.refresh() } }
                } else {
                    fileWriteFailed = true
                }
            }
            _states.update { map ->
                val current = map[songId] as? AiSongTranscriptionState.Review
                if (current == null || current.revision != revision) map else map - songId
            }
            _events.emit(
                AiLyricsTranscriptionEvent.Saved(
                    songId = songId,
                    song = review.song,
                    fileWritten = writeToFile && !fileWriteFailed,
                    fileWriteFailed = fileWriteFailed,
                ),
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            restoreReviewSaving(songId, revision)
            _events.emit(AiLyricsTranscriptionEvent.SaveFailed(songId))
        }
    }

    private fun restoreReviewSaving(
        songId: Long,
        revision: Long,
    ) {
        _states.update { map ->
            val current = map[songId] as? AiSongTranscriptionState.Review
            if (current != null && current.revision == revision && current.saving) {
                map + (songId to current.copy(saving = false))
            } else {
                map
            }
        }
    }

    private suspend fun hasExistingLyrics(song: Song): Boolean {
        val stored = repository.storedLyrics(song, false)
        if (stored != null && (stored.instrumental || !stored.lyrics.isNullOrBlank())) return true
        if (!repository.embeddedLyrics(song)?.lyrics.isNullOrBlank()) return true
        if (!repository.fileLyrics(song)?.lyrics.isNullOrBlank()) return true
        if (!repository.userFileLyrics(song)?.lyrics.isNullOrBlank()) return true
        return false
    }

    private suspend fun runTranscription(
        song: Song,
        confirmedMetered: Boolean,
        generation: Long,
    ) {
        val settings = runCatching { settingsStore.load() }.getOrNull()
        if (settings == null) {
            setConfigured(false)
            setStateIfCurrent(generation, song, AiSongTranscriptionState.Error(song.id, song, AiTranscriptionFailure.NotConfigured))
            return
        }
        val base = settings.transcriptionUrl as? AiUrlValidation.Valid
        val model = settings.transcriptionModel.trim()
        val ready =
            settings.enabled &&
                base != null &&
                model.isNotEmpty() &&
                credentialStore.hasKey(AiCredentialKind.Transcription, base.url)
        if (!ready) {
            setConfigured(false)
            setStateIfCurrent(generation, song, AiSongTranscriptionState.Error(song.id, song, AiTranscriptionFailure.NotConfigured))
            return
        }
        setConfigured(true)
        when (networkStatus()) {
            NetworkStatus.Offline -> {
                setStateIfCurrent(
                    generation,
                    song,
                    AiSongTranscriptionState.Error(song.id, song, AiTranscriptionFailure.Provider(AiLyricsError.Offline)),
                )
                return
            }

            NetworkStatus.Metered -> {
                if (!confirmedMetered) {
                    val approxBytes = estimateUploadBytes(song)
                    if (isCurrent(generation)) {
                        pendingAlignment = null
                        _pendingMetered.value =
                            AiMeteredUploadConfirmation(
                                songId = song.id,
                                song = song,
                                approxBytes = approxBytes,
                                kind = AiRequestKind.Transcription,
                            )
                    }
                    return
                }
            }

            NetworkStatus.Unmetered -> {
                Unit
            }
        }
        if (!isCurrent(generation)) return
        setStateIfCurrent(generation, song, AiSongTranscriptionState.Running(song.id, AiTranscriptionStage.Preparing))
        try {
            val transcription =
                when (
                    val result =
                        transcriptionClient.transcribe(
                            audioUri = song.uri,
                            settings = settings,
                            onUploading = { updateStageIfCurrent(generation, song.id, AiTranscriptionStage.Uploading) },
                            onUploadFinished = { updateStageIfCurrent(generation, song.id, AiTranscriptionStage.Transcribing) },
                        )
                ) {
                    is AiResult.Failure -> {
                        setStateIfCurrent(
                            generation,
                            song,
                            AiSongTranscriptionState.Error(
                                song.id,
                                song,
                                AiTranscriptionFailure.Provider(result.error),
                            ),
                        )
                        return
                    }

                    is AiResult.Success -> {
                        result.value
                    }
                }
            if (!isCurrent(generation)) return
            var formatted =
                when (val formatResult = AiLyricsFormatter.format(transcription, song.duration)) {
                    AiLyricsFormatResult.NoSpeech -> {
                        setStateIfCurrent(
                            generation,
                            song,
                            AiSongTranscriptionState.Error(song.id, song, AiTranscriptionFailure.NoSpeech),
                        )
                        return
                    }

                    is AiLyricsFormatResult.Formatted -> {
                        formatResult.lyrics
                    }
                }
            val shouldCorrect =
                settings.correctionEnabled &&
                    settings.correctionModel.isNotBlank() &&
                    settings.isCorrectionKeyReady(credentialStore)
            if (shouldCorrect) {
                updateStageIfCurrent(generation, song.id, AiTranscriptionStage.Correcting)
                formatted = applyCorrection(formatted, song, settings) ?: formatted
                if (!isCurrent(generation)) return
            }
            val finalText = formatted.render()
            if (finalText.isBlank()) {
                setStateIfCurrent(
                    generation,
                    song,
                    AiSongTranscriptionState.Error(song.id, song, AiTranscriptionFailure.NoSpeech),
                )
                return
            }
            setStateIfCurrent(
                generation,
                song,
                AiSongTranscriptionState.Review(
                    songId = song.id,
                    song = song,
                    model = model,
                    lyrics = finalText,
                    synchronized = formatted.synchronized,
                    revision = reviewRevision.incrementAndGet(),
                ),
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            setStateIfCurrent(
                generation,
                song,
                AiSongTranscriptionState.Error(
                    song.id,
                    song,
                    AiTranscriptionFailure.Provider(AiLyricsError.Unexpected(throwable.javaClass.simpleName)),
                ),
            )
        }
    }

    private suspend fun applyCorrection(
        lyrics: AiFormattedLyrics,
        song: Song,
        settings: AiLyricsSettings,
    ): AiFormattedLyrics? {
        if (lyrics.lines.isEmpty()) return null
        val correctionLines =
            lyrics.lines.mapIndexed { index, line ->
                AiCorrectionLine(id = index, text = line.text)
            }
        val result =
            try {
                correctionClient.correct(
                    title = song.title.takeIf { it.isNotBlank() },
                    artist = (song.artistName.takeIf { it.isNotBlank() } ?: song.albumArtistName)?.takeIf { it.isNotBlank() },
                    lines = correctionLines,
                    settings = settings,
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                return null
            }
        val outcome = (result as? AiResult.Success)?.value ?: return null
        if (outcome !is AiCorrectionOutcome.Corrected) return null
        val byId = outcome.lines.associate { it.id to it.text }
        val correctedLines =
            lyrics.lines.mapIndexed { index, line ->
                val corrected = byId[index]?.trim().orEmpty()
                if (corrected.isNotEmpty()) line.copy(text = corrected) else line
            }
        return lyrics.copy(lines = correctedLines)
    }

    private suspend fun runAlignment(
        song: Song,
        lyricsText: String,
        source: LyricsSource,
        origin: AiAlignmentOrigin,
        confirmedMetered: Boolean,
        generation: Long,
    ) {
        val settings = runCatching { settingsStore.load() }.getOrNull()
        if (settings == null) {
            setConfigured(false)
            setAlignmentStateIfCurrent(
                generation,
                alignmentErrorState(song, AiAlignmentFailure.NotConfigured, lyricsText, source, origin),
            )
            return
        }
        val base = settings.transcriptionUrl as? AiUrlValidation.Valid
        val model = settings.transcriptionModel.trim()
        val ready =
            settings.enabled &&
                base != null &&
                model.isNotEmpty() &&
                credentialStore.hasKey(AiCredentialKind.Transcription, base.url)
        if (!ready) {
            setConfigured(false)
            setAlignmentStateIfCurrent(
                generation,
                alignmentErrorState(song, AiAlignmentFailure.NotConfigured, lyricsText, source, origin),
            )
            return
        }
        setConfigured(true)
        when (networkStatus()) {
            NetworkStatus.Offline -> {
                setAlignmentStateIfCurrent(
                    generation,
                    alignmentErrorState(
                        song,
                        AiAlignmentFailure.Provider(AiLyricsError.Offline),
                        lyricsText,
                        source,
                        origin,
                    ),
                )
                return
            }

            NetworkStatus.Metered -> {
                if (!confirmedMetered) {
                    val approxBytes = estimateUploadBytes(song)
                    if (isCurrent(generation)) {
                        pendingAlignment =
                            PendingAlignmentRequest(
                                song = song,
                                lyricsText = lyricsText,
                                source = source,
                                origin = origin,
                            )
                        _pendingMetered.value =
                            AiMeteredUploadConfirmation(
                                songId = song.id,
                                song = song,
                                approxBytes = approxBytes,
                                kind = AiRequestKind.Alignment,
                            )
                    }
                    return
                }
            }

            NetworkStatus.Unmetered -> {
                Unit
            }
        }
        if (!isCurrent(generation)) return
        setAlignmentStateIfCurrent(
            generation,
            AiSongAlignmentState.Running(
                songId = song.id,
                stage = AiTranscriptionStage.Preparing,
                lyricsText = lyricsText,
                source = source,
                origin = origin,
            ),
        )
        try {
            val transcription =
                when (
                    val result =
                        transcriptionClient.transcribe(
                            audioUri = song.uri,
                            settings = settings,
                            onUploading = { updateAlignmentStageIfCurrent(generation, song.id, AiTranscriptionStage.Uploading) },
                            onUploadFinished = { updateAlignmentStageIfCurrent(generation, song.id, AiTranscriptionStage.Transcribing) },
                        )
                ) {
                    is AiResult.Failure -> {
                        setAlignmentStateIfCurrent(
                            generation,
                            alignmentErrorState(
                                song,
                                AiAlignmentFailure.Provider(result.error),
                                lyricsText,
                                source,
                                origin,
                            ),
                        )
                        return
                    }

                    is AiResult.Success -> {
                        result.value
                    }
                }
            if (!isCurrent(generation)) return
            updateAlignmentStageIfCurrent(generation, song.id, AiTranscriptionStage.Aligning)
            val outcome =
                withContext(Dispatchers.Default) {
                    AiLyricsAligner.align(lyricsText, transcription, song.duration)
                }
            if (!isCurrent(generation)) return
            when (outcome) {
                AiAlignmentOutcome.NoTimestamps -> {
                    setAlignmentStateIfCurrent(
                        generation,
                        alignmentErrorState(song, AiAlignmentFailure.NoTimestamps, lyricsText, source, origin),
                    )
                }

                AiAlignmentOutcome.NoMatch -> {
                    setAlignmentStateIfCurrent(
                        generation,
                        alignmentErrorState(song, AiAlignmentFailure.NoMatch, lyricsText, source, origin),
                    )
                }

                is AiAlignmentOutcome.Aligned -> {
                    setAlignmentStateIfCurrent(
                        generation,
                        AiSongAlignmentState.Review(
                            songId = song.id,
                            song = song,
                            model = model,
                            lyricsText = lyricsText,
                            source = source,
                            origin = origin,
                            lines = outcome.lines,
                            revision = alignmentRevision.incrementAndGet(),
                        ),
                    )
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            setAlignmentStateIfCurrent(
                generation,
                alignmentErrorState(
                    song,
                    AiAlignmentFailure.Provider(AiLyricsError.Unexpected(throwable.javaClass.simpleName)),
                    lyricsText,
                    source,
                    origin,
                ),
            )
        }
    }

    private fun alignmentErrorState(
        song: Song,
        failure: AiAlignmentFailure,
        lyricsText: String,
        source: LyricsSource,
        origin: AiAlignmentOrigin,
    ): AiSongAlignmentState.Error =
        AiSongAlignmentState.Error(
            songId = song.id,
            song = song,
            failure = failure,
            lyricsText = lyricsText,
            source = source,
            origin = origin,
            revision = alignmentRevision.incrementAndGet(),
        )

    private fun updateAlignmentStageIfCurrent(
        generation: Long,
        songId: Long,
        stage: AiTranscriptionStage,
    ) {
        if (!isCurrent(generation)) return
        _alignmentStates.update { map ->
            val current = map[songId] as? AiSongAlignmentState.Running ?: return@update map
            if (current.stage == stage) map else map + (songId to current.copy(stage = stage))
        }
    }

    private fun setAlignmentStateIfCurrent(
        generation: Long,
        state: AiSongAlignmentState,
    ) {
        if (!isCurrent(generation)) return
        _alignmentStates.update { map -> map + (state.songId to state) }
    }

    private fun updateStageIfCurrent(
        generation: Long,
        songId: Long,
        stage: AiTranscriptionStage,
    ) {
        if (!isCurrent(generation)) return
        _states.update { map ->
            val current = map[songId] as? AiSongTranscriptionState.Running ?: return@update map
            if (current.stage == stage) map else map + (songId to current.copy(stage = stage))
        }
    }

    private fun setStateIfCurrent(
        generation: Long,
        song: Song,
        state: AiSongTranscriptionState,
    ) {
        if (!isCurrent(generation)) return
        _states.update { map -> map + (song.id to state) }
    }

    private fun isCurrent(generation: Long): Boolean = synchronized(lock) { activeGeneration == generation }

    private fun networkStatus(): NetworkStatus {
        val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return NetworkStatus.Offline
        val network = manager.activeNetwork ?: return NetworkStatus.Offline
        val capabilities = manager.getNetworkCapabilities(network) ?: return NetworkStatus.Offline
        if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return NetworkStatus.Offline
        return if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) {
            NetworkStatus.Unmetered
        } else {
            NetworkStatus.Metered
        }
    }

    private fun estimateUploadBytes(song: Song): Long? {
        val extension = song.data.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val acceptedOriginal = extension in ACCEPTED_EXTENSIONS
        val sourceSize = song.size.takeIf { it > 0L } ?: queryContentSize(song.uri)
        if (acceptedOriginal && sourceSize != null && sourceSize in 1..AudioUploadPreparer.MAX_UPLOAD_BYTES) {
            return sourceSize
        }
        if (song.duration > 0L) {
            val estimated = (song.duration / 1000L) * AAC_BYTES_PER_SECOND + AAC_CONTAINER_OVERHEAD_BYTES
            return estimated.coerceIn(1L, AudioUploadPreparer.MAX_UPLOAD_BYTES)
        }
        return sourceSize?.takeIf { it in 1..AudioUploadPreparer.MAX_UPLOAD_BYTES }
    }

    private fun queryContentSize(uri: Uri): Long? {
        if (uri == Uri.EMPTY) return null
        val fromCursor =
            runCatching {
                appContext.contentResolver
                    .query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else null
                        } else {
                            null
                        }
                    }
            }.getOrNull()
        if (fromCursor != null && fromCursor > 0L) return fromCursor
        return runCatching {
            appContext.contentResolver
                .openAssetFileDescriptor(uri, "r")
                ?.use { descriptor -> descriptor.length.takeIf { it > 0L } }
        }.getOrNull()
    }

    private fun refreshConfigured() {
        val token = configuredCheck.incrementAndGet()
        scope.launch {
            val value =
                runCatching {
                    val settings = settingsStore.load()
                    val base = settings.transcriptionUrl as? AiUrlValidation.Valid
                    settings.enabled &&
                        base != null &&
                        settings.transcriptionModel.isNotBlank() &&
                        credentialStore.hasKey(AiCredentialKind.Transcription, base.url)
                }.getOrDefault(false)
            if (configuredCheck.get() == token) {
                _configured.value = value
            }
        }
    }

    private fun setConfigured(value: Boolean) {
        configuredCheck.incrementAndGet()
        _configured.value = value
    }

    private data class PendingAlignmentRequest(
        val song: Song,
        val lyricsText: String,
        val source: LyricsSource,
        val origin: AiAlignmentOrigin,
    )

    private enum class NetworkStatus {
        Offline,
        Metered,
        Unmetered,
    }

    private companion object {
        const val AAC_BYTES_PER_SECOND = 8_000L
        const val AAC_CONTAINER_OVERHEAD_BYTES = 2_048L

        val ACCEPTED_EXTENSIONS =
            setOf("flac", "mp3", "mp4", "mpeg", "mpga", "m4a", "ogg", "wav", "webm")
    }
}
