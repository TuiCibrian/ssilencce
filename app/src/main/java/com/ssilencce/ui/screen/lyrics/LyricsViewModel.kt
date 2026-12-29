package com.ssilencce.ui.screen.lyrics

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.liveData
import androidx.lifecycle.viewModelScope
import com.ssilencce.R
import com.ssilencce.core.model.lyrics.LyricsViewSettings
import com.ssilencce.core.model.lyrics.LyricsViewSettings.Key
import com.ssilencce.data.local.lyrics.InstrumentalDetector
import com.ssilencce.data.local.lyrics.LyricsTranslationStore
import com.ssilencce.data.local.lyrics.ai.AiAlignmentOrigin
import com.ssilencce.data.local.lyrics.ai.AiLyricsTranscriptionEvent
import com.ssilencce.data.local.lyrics.ai.AiLyricsTranscriptionManager
import com.ssilencce.data.local.profile.UserProfileStore
import com.ssilencce.data.local.repository.LyricsRepository
import com.ssilencce.data.local.translation.LyricsTranslationEngine
import com.ssilencce.data.local.translation.TranslationModelResult
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.lyrics.LyricsSource
import com.ssilencce.data.model.lyrics.LyricsSourceChoice
import com.ssilencce.data.model.lyrics.LyricsSourceSelection
import com.ssilencce.data.model.lyrics.LyricsTranslationDocument
import com.ssilencce.data.model.lyrics.LyricsTranslationLanguages
import com.ssilencce.data.model.lyrics.LyricsTranslationLine
import com.ssilencce.data.model.lyrics.RawLyrics
import com.ssilencce.data.model.network.NetworkFeature
import com.ssilencce.data.model.network.NetworkFeature.Lyrics.BetterLyrics
import com.ssilencce.data.model.network.NetworkFeature.Lyrics.LRCLib
import com.ssilencce.data.model.network.NetworkFeature.Lyrics.Lyrically
import com.ssilencce.extensions.media.isArtistNameUnknown
import com.ssilencce.extensions.media.resolvedArtistName
import com.ssilencce.util.LYRICS_TRANSLATION_LANGUAGE
import com.ssilencce.util.Preferences
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.ssilencce.core.model.lyrics.LyricsViewSettings.Mode as LyricsViewMode

/**
 * @author Christians M. A. (mardous)
 */
class LyricsViewModel(
    application: Application,
    private val preferences: SharedPreferences,
    private val repository: LyricsRepository,
    private val userProfileStore: UserProfileStore,
    private val translationStore: LyricsTranslationStore,
    private val translationEngine: LyricsTranslationEngine,
    private val aiTranscriptionManager: AiLyricsTranscriptionManager,
) : AndroidViewModel(application),
    OnSharedPreferenceChangeListener {
    private var instrumentalDetector: InstrumentalDetector

    private val _lyricsUiState = MutableStateFlow<LyricsUiState>(LyricsUiState.Empty(-1))
    val lyricsUiState = _lyricsUiState.asStateFlow()

    private val _lyricsSourceSelection = MutableStateFlow(LyricsSourceSelection.Automatic)
    val lyricsSourceSelection = _lyricsSourceSelection.asStateFlow()

    private val _lyricsEditorUiState = MutableStateFlow<LyricsEditorUiState>(LyricsEditorUiState.Disposed)
    val lyricsEditorUiState = _lyricsEditorUiState.asStateFlow()

    private val _lyricsDownloadEnabled = MutableStateFlow(isLyricsDownloadEnabled())
    val lyricsDownloadEnabled = _lyricsDownloadEnabled.asStateFlow()

    private val _saveEvent = Channel<LyricsEditorResult>(Channel.BUFFERED)
    val saveEvent = _saveEvent.receiveAsFlow()

    private val _downloadEvent = Channel<RawLyrics.Remote>(Channel.BUFFERED)
    val downloadEvent = _downloadEvent.receiveAsFlow()

    private val _permissionRequestEvent = Channel<List<Uri>>(Channel.BUFFERED)
    val permissionRequestEvent = _permissionRequestEvent.receiveAsFlow()

    private val _profileMessage = Channel<Int>(Channel.BUFFERED)
    val profileMessage = _profileMessage.receiveAsFlow()

    private val _translationLanguage = MutableStateFlow(Preferences.lyricsTranslationTargetLanguage)
    val translationLanguage = _translationLanguage.asStateFlow()

    private val _translationDefaultLanguage = MutableStateFlow(Preferences.lyricsTranslationTargetLanguage)
    val translationDefaultLanguage = _translationDefaultLanguage.asStateFlow()

    private val _translationDocument = MutableStateFlow<LyricsTranslationDocument?>(null)
    val translationDocument = _translationDocument.asStateFlow()

    private val _translationBusy = MutableStateFlow(false)
    val translationBusy = _translationBusy.asStateFlow()

    private val _translationLanguageIsDefault = MutableStateFlow(true)
    val translationLanguageIsDefault = _translationLanguageIsDefault.asStateFlow()

    private val _translationMessage = Channel<Int>(Channel.BUFFERED)
    val translationMessage = _translationMessage.receiveAsFlow()

    private val _aiLyricsMessage = Channel<Int>(Channel.BUFFERED)
    val aiLyricsMessage = _aiLyricsMessage.receiveAsFlow()

    val aiLyricsStates = aiTranscriptionManager.states
    val aiLyricsAlignmentStates = aiTranscriptionManager.alignmentStates
    val aiLyricsConfigured = aiTranscriptionManager.configured
    val aiLyricsPendingMetered = aiTranscriptionManager.pendingMetered
    val aiLyricsEvents = aiTranscriptionManager.events

    private val _lineSelectionRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val lineSelectionRequests = _lineSelectionRequests.asSharedFlow()

    private val _translationEvent = Channel<LyricsTranslationEvent>(Channel.BUFFERED)
    val translationEvent = _translationEvent.receiveAsFlow()

    private var translationSongId: Long = Song.emptySong.id
    private var translationLoadGeneration = 0L
    private var pendingAutoTranslation: PendingAutoTranslation? = null

    private val _playerLyricsViewSettings = MutableStateFlow(createViewSettings(LyricsViewMode.Player))
    val playerLyricsViewSettings = _playerLyricsViewSettings.asStateFlow()

    private val _fullLyricsViewSettings = MutableStateFlow(createViewSettings(LyricsViewMode.Full))
    val fullLyricsViewSettings = _fullLyricsViewSettings.asStateFlow()

    private var lyricsJob: Job? = null

    init {
        instrumentalDetector = createInstrumentalDetector()
        preferences.registerOnSharedPreferenceChangeListener(this)
        viewModelScope.launch(IO) {
            aiTranscriptionManager.events.collect { event ->
                when (event) {
                    is AiLyricsTranscriptionEvent.Saved -> {
                        viewModelScope.launch {
                            if (_lyricsUiState.value.id == event.songId) {
                                updateSong(event.song)
                            }
                        }
                        _aiLyricsMessage.send(
                            if (event.fileWriteFailed) {
                                R.string.ai_lyrics_saved_file_failed
                            } else {
                                R.string.ai_lyrics_saved
                            },
                        )
                    }

                    is AiLyricsTranscriptionEvent.SaveFailed -> {
                        _aiLyricsMessage.send(R.string.ai_lyrics_save_failed)
                    }

                    is AiLyricsTranscriptionEvent.Busy -> {
                        _aiLyricsMessage.send(
                            if (event.alignment) R.string.ai_align_busy else R.string.ai_lyrics_busy,
                        )
                    }

                    is AiLyricsTranscriptionEvent.OverwriteRequired -> {
                        Unit
                    }
                }
            }
        }
    }

    override fun onCleared() {
        lyricsJob?.cancel()
        preferences.unregisterOnSharedPreferenceChangeListener(this)
        super.onCleared()
    }

    fun getSearchUrl(song: Song): String {
        val url = "https://lrclib.net/search/"
        val query =
            if (song.isArtistNameUnknown()) {
                song.title
            } else {
                "${song.resolvedArtistName()} ${song.title}"
            }
        return url + Uri.encode(query)
    }

    fun setFavoriteLyricLine(
        song: Song,
        text: String,
    ) = viewModelScope.launch(IO) {
        val line = text.trim()
        if (line.isEmpty()) return@launch
        val artist = if (song.isArtistNameUnknown()) null else song.resolvedArtistName()
        val saved = userProfileStore.saveFavoriteLyric(line, song.title.takeIf { it.isNotBlank() }, artist)
        _profileMessage.send(if (saved) R.string.profile_favorite_lyric_saved else R.string.profile_favorite_lyric_failed)
    }

    val translationEngineAvailable: Boolean
        get() = translationEngine.isAvailable

    fun setShowTranslation(visible: Boolean) {
        preferences.edit { putBoolean(Key.SHOW_TRANSLATION, visible) }
    }

    /**
     * Asks the visible lyrics layer to enter line selection. The row lives on the player root
     * (inline) or the fullscreen surface, outside the layer that owns the selection state.
     */
    fun requestLineSelection() {
        _lineSelectionRequests.tryEmit(Unit)
    }

    /** Loads the per-song language choice and its translation document for the active song. */
    fun loadTranslationDocument(songId: Long) {
        translationSongId = songId
        val generation = ++translationLoadGeneration
        val defaultLanguage = Preferences.lyricsTranslationTargetLanguage
        _translationDefaultLanguage.value = defaultLanguage
        if (songId == Song.emptySong.id) {
            _translationLanguage.value = defaultLanguage
            _translationLanguageIsDefault.value = true
            _translationDocument.value = null
            return
        }
        viewModelScope.launch(IO) {
            val selected = translationStore.selectedLanguage(songId)
            val defaultTarget = Preferences.lyricsTranslationTargetLanguage
            val language = selected ?: defaultTarget
            val document = translationStore.load(songId, language)
            if (translationSongId == songId && generation == translationLoadGeneration) {
                _translationDefaultLanguage.value = defaultTarget
                _translationLanguage.value = language
                _translationLanguageIsDefault.value = selected == null
                _translationDocument.value = document
            }
        }
    }

    /** Stores the explicit language for the active song; null returns it to the global default. */
    fun setTranslationLanguage(languageTag: String?) {
        val songId = translationSongId
        if (songId == Song.emptySong.id) return
        val normalized = languageTag?.let(LyricsTranslationLanguages::normalize)
        val defaultLanguage = Preferences.lyricsTranslationTargetLanguage
        val effective = normalized ?: defaultLanguage
        val generation = ++translationLoadGeneration
        _translationDefaultLanguage.value = defaultLanguage
        _translationLanguage.value = effective
        _translationLanguageIsDefault.value = normalized == null
        viewModelScope.launch(IO) {
            val saved = translationStore.setSelectedLanguage(songId, normalized)
            if (!saved) {
                _translationMessage.send(R.string.lyrics_translation_failed)
                if (translationSongId == songId) {
                    loadTranslationDocument(songId)
                }
                return@launch
            }
            val document = translationStore.load(songId, effective)
            if (translationSongId == songId && generation == translationLoadGeneration) {
                _translationDocument.value = document
            }
        }
    }

    fun saveTranslation(
        songId: Long,
        language: String,
        originalLines: List<String>,
        translations: List<String>,
    ) = viewModelScope.launch(IO) {
        if (songId == Song.emptySong.id) return@launch
        val target = LyricsTranslationLanguages.normalize(language)
        val document =
            LyricsTranslationDocument(
                songId = songId,
                language = target,
                updatedAt = System.currentTimeMillis(),
                lines =
                    originalLines.mapIndexed { index, original ->
                        LyricsTranslationLine(original, translations.getOrNull(index).orEmpty())
                    },
            )
        if (translationStore.save(document)) {
            if (document.hasTranslations) {
                translationStore.setSelectedLanguage(songId, target)
            }
            if (translationSongId == songId && _translationLanguage.value == target) {
                _translationDocument.value = document.takeIf { it.hasTranslations }
                if (document.hasTranslations) {
                    _translationLanguageIsDefault.value = false
                }
            }
            _translationMessage.send(R.string.lyrics_translation_saved)
        } else {
            _translationMessage.send(R.string.lyrics_translation_failed)
        }
    }

    /**
     * Detects the lyrics language and either translates immediately (model already on device) or
     * asks the editor to confirm the one-time model download.
     */
    fun requestAutoTranslation(
        songId: Long,
        language: String,
        originalLines: List<String>,
    ) {
        if (!translationEngine.isAvailable) {
            viewModelScope.launch { _translationMessage.send(R.string.lyrics_translation_auto_unavailable) }
            return
        }
        if (originalLines.none { it.isNotBlank() }) {
            viewModelScope.launch { _translationMessage.send(R.string.lyrics_translation_no_lines) }
            return
        }
        val target = LyricsTranslationLanguages.normalize(language)
        val request = PendingAutoTranslation(songId, target, originalLines, sourceLanguage = null)
        viewModelScope.launch(IO) {
            _translationBusy.value = true
            try {
                val sample = originalLines.filter { it.isNotBlank() }.joinToString("\n").take(AUTO_DETECT_MAX_CHARS)
                val detected = translationEngine.identifyLanguage(sample)
                if (detected == null) {
                    _translationMessage.send(R.string.lyrics_translation_unknown_language)
                    return@launch
                }
                val source = LyricsTranslationLanguages.normalize(detected)
                if (source == target) {
                    _translationMessage.send(R.string.lyrics_translation_same_language)
                    return@launch
                }
                val resolved = request.copy(sourceLanguage = source)
                val targetDownloaded = translationEngine.isModelDownloaded(target)
                val sourceDownloaded = translationEngine.isModelDownloaded(source)
                if (targetDownloaded && sourceDownloaded) {
                    performAutoTranslation(resolved, wifiOnly = false)
                } else {
                    pendingAutoTranslation = resolved
                    val missingModels = (if (targetDownloaded) 0 else 1) + (if (sourceDownloaded) 0 else 1)
                    _translationEvent.send(
                        LyricsTranslationEvent.ModelDownloadRequired(
                            language = target,
                            approxSizeMb = translationEngine.approxModelSizeMb(target) * missingModels,
                        ),
                    )
                }
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                _translationMessage.send(R.string.lyrics_translation_error)
            } finally {
                _translationBusy.value = false
            }
        }
    }

    /** User confirmed the explicit model download; [wifiOnly] is persisted for next time. */
    fun confirmAutoTranslation(wifiOnly: Boolean) {
        val request = pendingAutoTranslation ?: return
        pendingAutoTranslation = null
        if (request.songId != translationSongId) return
        Preferences.lyricsTranslationWifiOnly = wifiOnly
        viewModelScope.launch(IO) {
            _translationBusy.value = true
            try {
                performAutoTranslation(request, wifiOnly)
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                _translationMessage.send(R.string.lyrics_translation_error)
            } finally {
                _translationBusy.value = false
            }
        }
    }

    private suspend fun performAutoTranslation(
        request: PendingAutoTranslation,
        wifiOnly: Boolean,
    ) {
        val source = request.sourceLanguage ?: return
        when (val result = translationEngine.prepareModel(source, request.targetLanguage, wifiOnly)) {
            TranslationModelResult.Ready -> {
                val translated = translationEngine.translate(source, request.targetLanguage, request.originalLines)
                val document =
                    LyricsTranslationDocument(
                        songId = request.songId,
                        language = request.targetLanguage,
                        updatedAt = System.currentTimeMillis(),
                        lines =
                            request.originalLines.mapIndexed { index, original ->
                                LyricsTranslationLine(original, translated.getOrNull(index).orEmpty())
                            },
                    )
                if (translationStore.save(document)) {
                    if (document.hasTranslations) {
                        translationStore.setSelectedLanguage(request.songId, request.targetLanguage)
                    }
                    if (translationSongId == request.songId && _translationLanguage.value == request.targetLanguage) {
                        _translationDocument.value = document
                        if (document.hasTranslations) {
                            _translationLanguageIsDefault.value = false
                        }
                    }
                    _translationMessage.send(R.string.lyrics_translation_completed)
                } else {
                    _translationMessage.send(R.string.lyrics_translation_failed)
                }
            }

            TranslationModelResult.WifiRequired -> {
                _translationMessage.send(R.string.lyrics_translation_wifi_required)
            }

            is TranslationModelResult.Failed -> {
                _translationMessage.send(R.string.lyrics_translation_download_failed)
            }
        }
    }

    fun loadEditorContent(song: Song) =
        viewModelScope.launch(IO) {
            _lyricsEditorUiState.update {
                LyricsEditorUiState.Visible(isLoading = true)
            }

            val lyrics = getEditorLyricsBySources(song, LyricsSource.entries)
            _lyricsEditorUiState.value =
                LyricsEditorUiState.Visible(
                    isLoading = false,
                    lyrics = lyrics,
                )
        }

    fun disposeEditorContent() =
        viewModelScope.launch(IO) {
            _lyricsEditorUiState.value = LyricsEditorUiState.Disposed
        }

    fun saveLyrics(
        song: Song,
        newLyrics: Map<LyricsSource, String>,
    ) = viewModelScope.launch(IO) {
        val uiState =
            _lyricsEditorUiState.updateAndGet {
                if (it is LyricsEditorUiState.Visible) {
                    it.copy(isLoading = true)
                } else {
                    it
                }
            }
        if (uiState is LyricsEditorUiState.Visible) {
            val event =
                when (val result = repository.saveLyrics(song, uiState.lyrics, newLyrics)) {
                    null -> LyricsEditorResult.NoChanges
                    else -> if (result) LyricsEditorResult.Success else LyricsEditorResult.Failed
                }

            _saveEvent.send(event)

            if (event == LyricsEditorResult.Success) {
                // Lyrics need to be updated to avoid unnecessary save operations
                val newLyrics = getEditorLyricsBySources(song, newLyrics.keys.toList())
                _lyricsEditorUiState.value = uiState.copy(isLoading = false, lyrics = newLyrics)

                // Update current song lyrics if necessary
                if (song.id == lyricsUiState.value.id) {
                    updateSong(song)
                }
            } else {
                _lyricsEditorUiState.value = uiState.copy(isLoading = false)
            }
        }
    }

    fun downloadLyrics(
        song: Song,
        title: String,
        artist: String,
    ) = viewModelScope.launch(IO) {
        val uiState =
            _lyricsEditorUiState.updateAndGet {
                if (it is LyricsEditorUiState.Visible) {
                    it.copy(isLoading = true)
                } else {
                    it
                }
            }
        if (uiState is LyricsEditorUiState.Visible) {
            val onlineLyrics = repository.downloadLyrics(song, title, artist)
            if (onlineLyrics != null) {
                _downloadEvent.send(onlineLyrics)
            } else {
                _downloadEvent.send(RawLyrics.Remote())
            }
            _lyricsEditorUiState.value = uiState.copy(isLoading = false)
        }
    }

    fun preparePermissionRequest(song: Song) =
        viewModelScope.launch(IO) {
            _permissionRequestEvent.send(repository.writableUris(song))
        }

    fun requestAiTranscription(song: Song) {
        if (song != Song.emptySong) {
            aiTranscriptionManager.requestTranscription(song)
        }
    }

    fun confirmAiMeteredStart() {
        aiTranscriptionManager.confirmMeteredTranscription()
    }

    fun cancelAiMeteredStart() {
        aiTranscriptionManager.cancelMeteredTranscription()
    }

    fun cancelAiTranscription(songId: Long) {
        aiTranscriptionManager.cancel(songId)
    }

    fun updateAiReviewText(
        songId: Long,
        text: String,
    ) {
        aiTranscriptionManager.updateReviewText(songId, text)
    }

    fun discardAiReview(songId: Long) {
        aiTranscriptionManager.discardReview(songId)
    }

    fun saveAiReview(
        songId: Long,
        text: String,
        writeToFile: Boolean,
        overwriteExisting: Boolean = false,
    ) {
        aiTranscriptionManager.requestSave(songId, text, writeToFile, overwriteExisting)
    }

    fun requestAiAlignment(
        song: Song,
        lyrics: String,
        source: LyricsSource,
        origin: AiAlignmentOrigin,
    ) {
        if (song != Song.emptySong) {
            aiTranscriptionManager.requestAlignment(song, lyrics, source, origin)
        }
    }

    fun cancelAiAlignment(songId: Long) {
        aiTranscriptionManager.cancel(songId)
    }

    fun consumeAiAlignmentReview(
        songId: Long,
        revision: Long,
    ) {
        aiTranscriptionManager.consumeAlignmentReview(songId, revision)
    }

    fun dismissAiAlignmentError(songId: Long) {
        aiTranscriptionManager.dismissAlignmentError(songId)
    }

    fun deleteLyrics() =
        viewModelScope.launch(IO) {
            repository.deleteAllLyrics()
        }

    fun importCustomFont(
        context: Context,
        uri: Uri,
    ) = liveData(IO) {
        try {
            val fontsDir = File(context.filesDir, "fonts").apply { mkdirs() }
            val fileName =
                context.contentResolver
                    .query(uri, null, null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (nameIndex != -1) cursor.getString(nameIndex) else null
                        } else {
                            null
                        }
                    } ?: "custom_font_${System.currentTimeMillis()}.ttf"

            val outFile = File(fontsDir, fileName)

            var isValid = fileName.lowercase().endsWith(".ttf") || fileName.lowercase().endsWith(".otf")
            if (isValid) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val header = ByteArray(4)
                    if (input.read(header) == 4) {
                        val hex = header.joinToString("") { "%02X".format(it) }
                        isValid = hex == "00010000" || hex == "4F54544F" // TTF or OTF
                    }
                }
            }

            if (isValid) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }

                preferences.edit(commit = true) {
                    putBoolean(Key.USE_CUSTOM_FONT, true)
                    putString(Key.SELECTED_CUSTOM_FONT, outFile.absolutePath)
                }
            } else {
                outFile.delete()
            }

            emit(isValid && outFile.length() > 0)
        } catch (e: Exception) {
            e.printStackTrace()
            emit(false)
        }
    }

    fun updateSong(song: Song) {
        lyricsJob?.cancel()
        lyricsJob =
            viewModelScope.launch {
                if (song == Song.emptySong) {
                    _lyricsSourceSelection.value = LyricsSourceSelection.Automatic
                    _lyricsUiState.value = LyricsUiState.Empty(song.id)
                    loadTranslationDocument(song.id)
                } else {
                    _lyricsUiState.value = LyricsUiState.Loading(song.id)

                    val selection = repository.lyricsSourceSelection(song.id)
                    _lyricsSourceSelection.value = selection

                    val lyricsState = getBestLyricsFromSources(song, selection)
                    if (isActive) {
                        _lyricsUiState.value = lyricsState
                        loadTranslationDocument(song.id)
                    }
                }
            }
    }

    fun setLyricsSourceSelection(
        song: Song,
        selection: LyricsSourceSelection,
    ) = viewModelScope.launch(IO) {
        if (song.id == Song.emptySong.id) return@launch
        repository.setLyricsSourceSelection(song.id, selection)
        if (lyricsUiState.value.id == song.id) {
            _lyricsSourceSelection.value = selection
            updateSong(song)
        }
    }

    fun onLyricsFileSaved(song: Song) =
        viewModelScope.launch(IO) {
            if (song.id == Song.emptySong.id) return@launch
            repository.invalidateFileLyricsCache(song.id)
            if (lyricsUiState.value.id == song.id) {
                updateSong(song)
            }
        }

    private suspend fun getEditorLyricsBySources(
        song: Song,
        sources: List<LyricsSource>,
    ) = sources.associateWith { source ->
        when (source) {
            LyricsSource.Downloaded -> repository.storedLyrics(song, false)
            LyricsSource.Embedded -> repository.embeddedLyrics(song)
            LyricsSource.File -> repository.userFileLyrics(song) ?: repository.fileLyrics(song)
        }
    }

    private suspend fun getBestLyricsFromSources(
        song: Song,
        selection: LyricsSourceSelection,
    ): LyricsUiState =
        withContext(IO) {
            var plainLyrics: String? = null
            var plainSource: LyricsSource? = null
            if (instrumentalDetector.byTitle(song.title)) {
                return@withContext LyricsUiState.Instrumental(song.id)
            }

            // A document explicitly chosen by the user always wins over automatic discovery.
            if (selection.source == LyricsSourceChoice.File) {
                val userFileLyrics = repository.userFileLyrics(song)
                if (userFileLyrics != null) {
                    val lyrics = repository.parseRawLyrics(song, userFileLyrics)
                    if (lyrics?.hasContent == true) {
                        return@withContext LyricsUiState.Synced(song.id, lyrics)
                    }
                }
            }

            val sources =
                when (selection.source) {
                    LyricsSourceChoice.Automatic,
                    LyricsSourceChoice.File,
                    -> listOf(LyricsSource.File, LyricsSource.Embedded, LyricsSource.Downloaded)

                    LyricsSourceChoice.Embedded -> listOf(LyricsSource.Embedded)

                    LyricsSourceChoice.Downloaded -> listOf(LyricsSource.Downloaded)
                }
            for (source in sources) {
                when (source) {
                    LyricsSource.File -> {
                        val fileLyrics = repository.fileLyrics(song)
                        if (fileLyrics != null) {
                            val lyrics = repository.parseRawLyrics(song, fileLyrics)
                            if (lyrics?.hasContent == true) {
                                return@withContext LyricsUiState.Synced(song.id, lyrics)
                            }
                        }
                    }

                    LyricsSource.Embedded -> {
                        val embeddedLyrics = repository.embeddedLyrics(song)
                        if (embeddedLyrics != null) {
                            if (instrumentalDetector.byLyrics(embeddedLyrics.lyrics)) {
                                return@withContext LyricsUiState.Instrumental(song.id)
                            }
                            val lyrics = repository.parseRawLyrics(song, embeddedLyrics)
                            if (lyrics?.hasContent == true) {
                                return@withContext LyricsUiState.Synced(song.id, lyrics)
                            } else {
                                if (plainLyrics.isNullOrEmpty()) {
                                    plainLyrics = embeddedLyrics.lyrics
                                    plainSource = LyricsSource.Embedded
                                }
                            }
                        }
                    }

                    LyricsSource.Downloaded -> {
                        val downloadedLyrics = repository.storedLyrics(song, true)
                        if (downloadedLyrics != null) {
                            if (downloadedLyrics.instrumental) {
                                return@withContext LyricsUiState.Instrumental(song.id)
                            }
                            val lyrics = repository.parseRawLyrics(song, downloadedLyrics)
                            if (lyrics?.hasContent == true) {
                                return@withContext LyricsUiState.Synced(song.id, lyrics)
                            } else {
                                if (plainLyrics.isNullOrEmpty()) {
                                    plainLyrics = downloadedLyrics.lyrics
                                    plainSource = LyricsSource.Downloaded
                                }
                            }
                        }
                    }
                }
            }
            if (!plainLyrics.isNullOrEmpty()) {
                return@withContext LyricsUiState.Plain(
                    id = song.id,
                    lyrics = plainLyrics,
                    source = plainSource ?: LyricsSource.Downloaded,
                )
            }
            return@withContext LyricsUiState.Empty(song.id)
        }

    private fun createViewSettings(mode: LyricsViewMode): LyricsViewSettings {
        val enableSyllableLyrics = preferences.getBoolean(Key.ENABLE_SYLLABLE_LYRICS, false)
        val enableKaraokeStyle = preferences.getBoolean(Key.ENABLE_KARAOKE_STYLE, false)
        val progressiveColoring = preferences.getBoolean(Key.PROGRESSIVE_COLORING, false)
        val showTranslation = preferences.getBoolean(Key.SHOW_TRANSLATION, true)
        val showTransliteration = preferences.getBoolean(Key.SHOW_TRANSLITERATION, false)
        val resumeOnSeek = preferences.getBoolean(Key.RESUME_ON_SEEK, false)
        val blurEffect = preferences.getBoolean(Key.BLUR_EFFECT, false)
        val shadowEffect = preferences.getBoolean(Key.SHADOW_EFFECT, false)
        val fontFamily: FontFamily =
            if (preferences.getBoolean(Key.USE_CUSTOM_FONT, false)) {
                try {
                    preferences
                        .getString(Key.SELECTED_CUSTOM_FONT, null)
                        ?.let { FontFamily(Typeface.createFromFile(it)) }
                        ?: FontFamily.Default
                } catch (_: Exception) {
                    preferences.edit {
                        remove(Key.SELECTED_CUSTOM_FONT)
                    }
                    FontFamily.Default
                }
            } else {
                FontFamily.Default
            }
        val lineSpacing = preferences.getInt(Key.LINE_SPACING, 40)
        val syncedFontSize =
            if (mode == LyricsViewMode.Player) {
                preferences.getInt(Key.SYNCED_FONT_SIZE_PLAYER, 20)
            } else {
                preferences.getInt(Key.SYNCED_FONT_SIZE_FULL, 24)
            }
        val unsyncedFontSize =
            if (mode == LyricsViewMode.Player) {
                preferences.getInt(Key.UNSYNCED_FONT_SIZE_PLAYER, 16)
            } else {
                preferences.getInt(Key.UNSYNCED_FONT_SIZE_FULL, 20)
            }
        val syncedBoldFont = preferences.getBoolean(Key.SYNCED_BOLD_FONT, false)
        val syncedStyle =
            TextStyle(
                fontFamily = fontFamily,
                fontSize = syncedFontSize.sp,
                fontWeight = if (syncedBoldFont) FontWeight.Bold else FontWeight.Normal,
                lineHeight = (1f + (lineSpacing / 100f)).em,
            )
        val unsyncedBoldFont = preferences.getBoolean(Key.UNSYNCED_BOLD_FONT, false)
        val unsyncedStyle =
            TextStyle(
                fontFamily = fontFamily,
                fontSize = unsyncedFontSize.sp,
                fontWeight = if (unsyncedBoldFont) FontWeight.Bold else FontWeight.Normal,
                lineHeight = (1f + (lineSpacing / 100f)).em,
            )
        return LyricsViewSettings(
            mode = mode,
            isCenterCurrentLine = preferences.getBoolean(Key.CENTER_CURRENT_LINE, false),
            isCenterHorizontally = preferences.getBoolean(Key.CENTER_HORIZONTALLY, false),
            enableSyllableLyrics = enableSyllableLyrics,
            enableKaraokeStyle = enableKaraokeStyle,
            progressiveColoring = progressiveColoring,
            blurEffect = blurEffect,
            shadowEffect = shadowEffect,
            showTranslation = showTranslation,
            showTransliteration = showTransliteration,
            resumeOnSeek = resumeOnSeek,
            syncedStyle = syncedStyle,
            unsyncedStyle = unsyncedStyle,
            lineSpacing = ((lineSpacing / 2) + 8).coerceIn(8, 48),
        )
    }

    private fun isLyricsDownloadEnabled(): Boolean = BetterLyrics.isEnabled || Lyrically.isEnabled || LRCLib.isEnabled

    override fun onSharedPreferenceChanged(
        sharedPreferences: SharedPreferences?,
        key: String?,
    ) {
        when (key) {
            Key.ENABLE_SYLLABLE_LYRICS,
            Key.ENABLE_KARAOKE_STYLE,
            Key.CENTER_CURRENT_LINE,
            Key.CENTER_HORIZONTALLY,
            Key.USE_CUSTOM_FONT,
            Key.SELECTED_CUSTOM_FONT,
            Key.LINE_SPACING,
            Key.PROGRESSIVE_COLORING,
            Key.SHOW_TRANSLATION,
            Key.SHOW_TRANSLITERATION,
            Key.RESUME_ON_SEEK,
            Key.BLUR_EFFECT,
            Key.SHADOW_EFFECT,
            Key.SYNCED_BOLD_FONT,
            Key.UNSYNCED_BOLD_FONT,
            -> {
                _playerLyricsViewSettings.value = createViewSettings(LyricsViewMode.Player)
                _fullLyricsViewSettings.value = createViewSettings(LyricsViewMode.Full)
            }

            Key.SYNCED_FONT_SIZE_PLAYER,
            Key.UNSYNCED_FONT_SIZE_PLAYER,
            -> {
                _playerLyricsViewSettings.value = createViewSettings(LyricsViewMode.Player)
            }

            Key.SYNCED_FONT_SIZE_FULL,
            Key.UNSYNCED_FONT_SIZE_FULL,
            -> {
                _fullLyricsViewSettings.value = createViewSettings(LyricsViewMode.Full)
            }

            NetworkFeature.NETWORK_FEATURES_KEY,
            NetworkFeature.BETTERLYRICS_ENABLED_KEY,
            NetworkFeature.LYRICALLY_ENABLED_KEY,
            NetworkFeature.LRCLIB_ENABLED_KEY,
            -> {
                _lyricsDownloadEnabled.value = isLyricsDownloadEnabled()
            }

            INSTRUMENTAL_TRACK_IDENTIFIERS,
            MARK_INSTRUMENTAL_BY_TITLE,
            -> {
                instrumentalDetector = createInstrumentalDetector()
            }

            LYRICS_TRANSLATION_LANGUAGE -> {
                _translationDefaultLanguage.value = Preferences.lyricsTranslationTargetLanguage
                if (translationSongId != Song.emptySong.id) {
                    loadTranslationDocument(translationSongId)
                } else {
                    _translationLanguage.value = Preferences.lyricsTranslationTargetLanguage
                    _translationLanguageIsDefault.value = true
                }
            }
        }
    }

    private fun createInstrumentalDetector() =
        InstrumentalDetector(
            identifiers =
                preferences
                    .getString(INSTRUMENTAL_TRACK_IDENTIFIERS, null)
                    ?.split(",")
                    .orEmpty()
                    .toSet(),
            markByTitle = preferences.getBoolean(MARK_INSTRUMENTAL_BY_TITLE, false),
            maxLength = INSTRUMENTAL_IDENTIFIER_MAX_LENGTH,
        )

    companion object {
        private const val INSTRUMENTAL_IDENTIFIER_MAX_LENGTH = 50
        private const val INSTRUMENTAL_TRACK_IDENTIFIERS = "instrumental_track_identifiers"
        private const val MARK_INSTRUMENTAL_BY_TITLE = "mark_instrumental_tracks_by_title"
        private const val AUTO_DETECT_MAX_CHARS = 1500
    }
}

private data class PendingAutoTranslation(
    val songId: Long,
    val targetLanguage: String,
    val originalLines: List<String>,
    val sourceLanguage: String?,
)
