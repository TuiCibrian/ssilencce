package com.ssilencce.ui.screen.edits

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssilencce.R
import com.ssilencce.core.model.edits.EditAnimationFrame
import com.ssilencce.core.model.edits.EditBackground
import com.ssilencce.core.model.edits.EditExportFormat
import com.ssilencce.core.model.edits.EditExportLimits
import com.ssilencce.core.model.edits.EditFormat
import com.ssilencce.core.model.edits.EditTemplate
import com.ssilencce.core.model.edits.EditTextAlignment
import com.ssilencce.core.model.edits.EditTextSize
import com.ssilencce.core.model.edits.EditVideoSource
import com.ssilencce.core.model.edits.ImageEdit
import com.ssilencce.core.model.edits.InstagramStoryPreset
import com.ssilencce.core.model.edits.animationFrameAt
import com.ssilencce.core.model.profile.RecapPageContent
import com.ssilencce.core.palette.PaletteProcessor
import com.ssilencce.data.local.edits.EditExportFailure
import com.ssilencce.data.local.edits.EditExportFiles
import com.ssilencce.data.local.edits.EditGifExportResult
import com.ssilencce.data.local.edits.EditGifRequest
import com.ssilencce.data.local.edits.EditMediaExporter
import com.ssilencce.data.local.edits.EditVideoExportResult
import com.ssilencce.data.local.edits.EditVideoRequest
import com.ssilencce.data.local.edits.ImageEditStore
import com.ssilencce.data.local.video.SongVideoStore
import com.ssilencce.data.model.Song
import com.ssilencce.ui.component.compose.sharecard.EditFrameRenderer
import com.ssilencce.ui.component.compose.sharecard.ImageEditCardSpec
import com.ssilencce.ui.component.compose.sharecard.ShareCardCovers
import com.ssilencce.ui.component.compose.sharecard.ShareCardRenderer
import com.ssilencce.ui.component.compose.sharecard.ShareCardStore
import com.ssilencce.ui.component.compose.sharecard.drawImageEditCard
import com.ssilencce.ui.component.compose.sharecard.loadRecapArtistBitmaps
import com.ssilencce.ui.component.compose.sharecard.loadRecapCoverBitmaps
import com.ssilencce.ui.component.compose.sharecard.profileArtistImageKey
import com.ssilencce.ui.screen.player.share.InstagramStoryShare
import com.ssilencce.util.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

private const val TAG = "ImageEditorViewModel"
private const val BLUR_SOURCE_SIZE = 72
private const val RECAP_COVER_SIZE = 320
private const val MAX_CAPTION_LENGTH = 120
private const val MIN_AUDIO_RANGE_MS = 1000L
private val PLAYABLE_VIDEO_EXTENSIONS = setOf("mp4", "webm")
private val STORY_FALLBACK_TOP = 0xFF1D1B22.toInt()
private const val STORY_BOTTOM_DARKEN = 0.35f
private val OPAQUE_ALPHA = 0xFF shl 24

/** Everything the editor preview and export need. */
data class ImageEditorUiState(
    val edit: ImageEdit,
    val availableLines: List<String> = emptyList(),
    val cover: Bitmap? = null,
    val blurredCover: Bitmap? = null,
    val gallery: Bitmap? = null,
    val appMark: ImageBitmap? = null,
    val recent: List<ImageEdit> = emptyList(),
    val recapCovers: Map<Long, ImageBitmap> = emptyMap(),
    val recapArtistImages: Map<String, ImageBitmap> = emptyMap(),
    val loading: Boolean = true,
    val exporting: Boolean = false,
    val importing: Boolean = false,
    val dirty: Boolean = false,
    val revision: Int = 0,
    val exportFormat: EditExportFormat = EditExportFormat.Image,
    val videoWithAudio: Boolean = true,
    val videoSource: EditVideoSource = EditVideoSource.Template,
    val songVideoAvailable: Boolean = false,
    /** 0..100 while a video/GIF export runs; 0 when idle. */
    val exportProgress: Int = 0,
)

/** One-shot results of the editor (close after persisting, share sheet, toasts). */
sealed interface ImageEditorEvent {
    data object Close : ImageEditorEvent

    data class Share(
        val uri: Uri,
        val mimeType: String = ShareCardStore.MIME_TYPE,
    ) : ImageEditorEvent

    /** Instagram accepted the direct Stories hand-over; dismiss the export sheet. */
    data object InstagramShared : ImageEditorEvent

    /** A longer edit was saved and Instagram should be offered for a manual upload. */
    data object InstagramManualUpload : ImageEditorEvent

    data class Message(
        @param:StringRes val messageRes: Int,
    ) : ImageEditorEvent
}

private enum class ExportTarget {
    Gallery,
    Share,
    Instagram,
    InstagramManual,
}

/**
 * Owns the edit model, the artwork/gallery bitmaps and the recent drafts of the full-screen image
 * editor. Rendering and every file operation run off the main thread; nothing runs in the
 * background once the editor is closed.
 */
class ImageEditorViewModel(
    private val context: Context,
    private val store: ImageEditStore,
    private val song: Song,
    private val allLyricLines: List<String>,
    initialSelectedLines: List<String>,
    initialEdit: ImageEdit? = null,
    lineStartTimes: LongArray? = null,
    private val mediaExporter: EditMediaExporter,
) : ViewModel() {
    private val initialLines =
        (initialEdit?.lines ?: initialSelectedLines)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(ImageEdit.MAX_LINES)

    /** Synced lines before duplicate removal, used by the Instagram chorus heuristic. */
    private val lyricTimeline: List<InstagramStoryPreset.TimedLine> =
        if (lineStartTimes != null && lineStartTimes.size == allLyricLines.size) {
            allLyricLines.mapIndexedNotNull { index, text ->
                val start = lineStartTimes[index]
                if (text.isNotBlank() && start >= 0L) {
                    InstagramStoryPreset.TimedLine(text, start)
                } else {
                    null
                }
            }
        } else {
            emptyList()
        }

    private val _state =
        MutableStateFlow(
            ImageEditorUiState(
                edit =
                    initialEdit?.withValidId() ?: ImageEdit(
                        id = UUID.randomUUID().toString(),
                        songId = song.id,
                        title = song.title,
                        artist = song.artistName,
                        durationMs = song.duration.coerceAtLeast(0L),
                        lines = initialLines,
                        audioStartMs = 0L,
                        audioEndMs = song.duration.coerceAtLeast(0L),
                    ),
                availableLines =
                    allLyricLines
                        .ifEmpty { initialEdit?.lines.orEmpty() }
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinct(),
                loading = true,
            ),
        )
    val state: StateFlow<ImageEditorUiState> = _state.asStateFlow()

    private val _events = Channel<ImageEditorEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var closing = false
    private var songVideoFile: File? = null
    private var exportJob: Job? = null

    /**
     * Serializes full-quality cover loads so a background draft prefetch and an export never
     * decode the same request at once (and therefore never share a bitmap that is recycled).
     */
    private val fullCoverLock = Mutex()

    init {
        loadDraft()
        loadSongVideoAvailability()
    }

    fun setTemplate(template: EditTemplate) = updateEdit { it.copy(template = template) }

    fun setFormat(format: EditFormat) = updateEdit { it.copy(format = format) }

    fun setBackground(background: EditBackground) = updateEdit { it.copy(background = background) }

    fun setShowTitle(visible: Boolean) = updateEdit { it.copy(showTitle = visible) }

    fun setShowArtist(visible: Boolean) = updateEdit { it.copy(showArtist = visible) }

    fun setCaption(caption: String) = updateEdit { it.copy(caption = caption.take(MAX_CAPTION_LENGTH)) }

    fun setTextSize(size: EditTextSize) = updateEdit { it.copy(textSize = size) }

    fun setTextAlignment(alignment: EditTextAlignment) = updateEdit { it.copy(textAlignment = alignment) }

    fun toggleLine(line: String) {
        val current = _state.value
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return
        val selected = current.edit.lines.toMutableList()
        if (selected.contains(trimmed)) {
            selected.remove(trimmed)
        } else if (selected.size < ImageEdit.MAX_LINES) {
            selected.add(trimmed)
        } else {
            return
        }
        val order = current.availableLines.withIndex().associate { (index, text) -> text to index }
        updateEdit {
            it.copy(lines = selected.sortedBy { text -> order[text] ?: Int.MAX_VALUE })
        }
    }

    fun clearLines() = updateEdit { it.copy(lines = emptyList()) }

    fun setAudioRange(
        startMs: Long,
        endMs: Long,
    ) {
        updateEdit { edit ->
            val duration = edit.durationMs.coerceAtLeast(0L)
            val minimum = if (duration >= MIN_AUDIO_RANGE_MS) MIN_AUDIO_RANGE_MS else 0L
            val start = startMs.coerceIn(0L, (duration - minimum).coerceAtLeast(0L))
            val end = endMs.coerceIn(start + minimum, duration)
            edit.copy(audioStartMs = start, audioEndMs = end)
        }
    }

    fun setExportFormat(format: EditExportFormat) {
        _state.update { it.copy(exportFormat = format) }
    }

    fun setVideoWithAudio(enabled: Boolean) {
        _state.update { it.copy(videoWithAudio = enabled) }
    }

    fun setVideoSource(source: EditVideoSource) {
        _state.update { current ->
            if (source == EditVideoSource.SongVideo && !current.songVideoAvailable) {
                current
            } else {
                current.copy(videoSource = source)
            }
        }
    }

    /** Cancels a running video/GIF export; the exporter deletes its temporary files. */
    fun cancelExport() {
        exportJob?.cancel()
    }

    fun importGalleryImage(uri: Uri) {
        if (_state.value.importing) return
        viewModelScope.launch {
            val editId = _state.value.edit.id
            _state.update { it.copy(importing = true) }
            try {
                val name = store.importGalleryImage(editId, uri)
                val bitmap = store.loadBitmap(name)
                if (name != null && bitmap != null) {
                    _state.update { current ->
                        if (current.edit.id != editId) {
                            current
                        } else {
                            current.copy(
                                edit = current.edit.copy(background = EditBackground.Gallery, backgroundImage = name),
                                gallery = bitmap,
                                dirty = true,
                                revision = current.revision + 1,
                            )
                        }
                    }
                } else {
                    _events.send(ImageEditorEvent.Message(R.string.edit_gallery_image_failed))
                }
            } finally {
                _state.update { it.copy(importing = false) }
            }
        }
    }

    fun openRecent(edit: ImageEdit) {
        viewModelScope.launch {
            runCatching { persistDraftInternal(force = false) }
            _state.update { current ->
                current.copy(
                    edit = edit,
                    availableLines =
                        if (edit.songId == song.id && current.availableLines.isNotEmpty()) {
                            current.availableLines
                        } else {
                            edit.lines.ifEmpty { current.availableLines }
                        },
                    loading = true,
                    dirty = false,
                    recapCovers = emptyMap(),
                    recapArtistImages = emptyMap(),
                )
            }
            val cover = store.loadBitmap(edit.coverImage)
            val blurred = cover?.let { Bitmap.createScaledBitmap(it, BLUR_SOURCE_SIZE, BLUR_SOURCE_SIZE, true) }
            val gallery = store.loadBitmap(edit.backgroundImage)
            val recapCovers = loadRecapCovers(edit.recapPage)
            val recapArtistImages = loadRecapArtistImages(edit.recapPage)
            _state.update { current ->
                if (current.edit.id != edit.id) {
                    current
                } else {
                    current.copy(
                        cover = cover,
                        blurredCover = blurred,
                        gallery = gallery,
                        recapCovers = recapCovers,
                        recapArtistImages = recapArtistImages,
                        loading = false,
                    )
                }
            }
            prefetchFullCover(edit.id)
        }
    }

    fun deleteRecent(edit: ImageEdit) {
        viewModelScope.launch {
            val recent = store.deleteRecent(edit.id)
            _state.update { it.copy(recent = recent) }
        }
    }

    /** Persists the current draft when the editor goes away without an explicit close. */
    fun persistDraft() {
        viewModelScope.launch {
            withContext(NonCancellable) {
                runCatching { persistDraftInternal(force = false) }
            }
        }
    }

    /** Persists the draft, then asks the host to dismiss the editor. */
    fun requestClose() {
        if (closing) return
        closing = true
        exportJob?.cancel()
        viewModelScope.launch {
            withContext(NonCancellable) {
                runCatching { persistDraftInternal(force = false) }
            }
            _events.send(ImageEditorEvent.Close)
        }
    }

    fun exportToGallery() = export(ExportTarget.Gallery)

    fun shareEdit() = export(ExportTarget.Share)

    fun shareToInstagram() = export(ExportTarget.Instagram)

    override fun onCleared() {
        exportJob?.cancel()
        super.onCleared()
    }

    private fun updateEdit(block: (ImageEdit) -> ImageEdit) {
        _state.update { current ->
            current.copy(
                edit = block(current.edit),
                dirty = true,
                revision = current.revision + 1,
            )
        }
    }

    private fun loadDraft() {
        viewModelScope.launch {
            val draft = _state.value.edit
            val draftId = draft.id
            val recent = store.loadRecent()
            val cover =
                draft.coverImage
                    ?.let { name -> store.loadBitmap(name) }
                    ?: loadCover(song)
            val blurred = cover?.let { Bitmap.createScaledBitmap(it, BLUR_SOURCE_SIZE, BLUR_SOURCE_SIZE, true) }
            val gallery = store.loadBitmap(draft.backgroundImage)
            val palette =
                draft.paletteColor
                    ?: cover?.let { bitmap ->
                        runCatching { PaletteProcessor.getPaletteColor(context, bitmap).backgroundColor }.getOrNull()
                    }
            val recapCovers = loadRecapCovers(draft.recapPage)
            val recapArtistImages = loadRecapArtistImages(draft.recapPage)
            val mark = loadAppMark()
            _state.update { current ->
                if (current.edit.id != draftId) {
                    current
                } else {
                    current.copy(
                        edit = current.edit.copy(paletteColor = palette),
                        cover = cover,
                        blurredCover = blurred,
                        gallery = gallery,
                        recapCovers = recapCovers,
                        recapArtistImages = recapArtistImages,
                        appMark = mark,
                        recent = recent,
                        loading = false,
                    )
                }
            }
            prefetchFullCover(draftId)
        }
    }

    private suspend fun loadRecapCovers(page: RecapPageContent?): Map<Long, ImageBitmap> {
        val ids =
            page
                ?.rows
                .orEmpty()
                .mapNotNull { it.coverAlbumId }
                .distinct()
        if (ids.isEmpty()) return emptyMap()
        return loadRecapCoverBitmaps(context, ids, RECAP_COVER_SIZE)
    }

    private suspend fun loadRecapArtistImages(page: RecapPageContent?): Map<String, ImageBitmap> {
        val artists =
            page
                ?.rows
                .orEmpty()
                .mapNotNull { it.artistImage }
                .distinctBy { profileArtistImageKey(it.name) }
        if (artists.isEmpty()) return emptyMap()
        return loadRecapArtistBitmaps(context, artists, RECAP_COVER_SIZE)
    }

    private suspend fun loadCover(song: Song): Bitmap? {
        if (song.id == -1L || Preferences.disableAlbumArt) return null
        return runCatching { ShareCardCovers.loadPreview(context, song) }
            .onFailure { error -> Log.e(TAG, "Could not load the edit cover", error) }
            .getOrNull()
    }

    /**
     * Cover used by every export target. The live source of the song currently open wins (native
     * resolution, bounded to 2048 px); a draft of another song falls back to the full-quality copy
     * stored next to its thumbnail. When the live source was used, a bounded copy is persisted so
     * the draft can still export sharply after the original artwork disappears.
     *
     * Returns a bitmap owned by the caller, or null when only the 512 px preview exists.
     */
    private suspend fun prepareExportCover(edit: ImageEdit): Bitmap? =
        fullCoverLock.withLock {
            if (edit.songId == song.id && !Preferences.disableAlbumArt) {
                val full = ShareCardCovers.loadExport(context, song)
                if (full != null) {
                    if (edit.fullCoverImage == null) {
                        persistFullCover(edit, full)
                    }
                    return@withLock full
                }
            }
            edit.fullCoverImage?.let { name -> store.loadBitmap(name) }
        }

    private suspend fun persistFullCover(
        edit: ImageEdit,
        bitmap: Bitmap,
    ) {
        try {
            val name = store.saveFullCover(edit.id, bitmap) ?: return
            store.saveRecent(edit.copy(fullCoverImage = name))
            _state.update { current ->
                if (current.edit.id == edit.id) {
                    current.copy(edit = current.edit.copy(fullCoverImage = name))
                } else {
                    current
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Log.w(TAG, "Could not keep the full-quality draft cover", error)
        }
    }

    /**
     * Best-effort background copy of the draft's full-quality cover while its source is reachable,
     * so the draft keeps exporting sharply after switching songs. Never blocks the editor and is
     * skipped for drafts that already have a copy or that belong to another song.
     */
    private fun prefetchFullCover(editId: String) {
        if (song.id == -1L || Preferences.disableAlbumArt) return
        viewModelScope.launch {
            fullCoverLock.withLock {
                val edit = _state.value.edit
                if (edit.id != editId || edit.songId != song.id || edit.fullCoverImage != null) return@withLock
                val full =
                    try {
                        ShareCardCovers.loadExport(context, song)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Exception) {
                        Log.w(TAG, "Could not load the full-quality draft cover", error)
                        null
                    } ?: return@withLock
                try {
                    val name = store.saveFullCover(editId, full) ?: return@withLock
                    _state.update { current ->
                        if (current.edit.id == editId) {
                            current.copy(edit = current.edit.copy(fullCoverImage = name))
                        } else {
                            current
                        }
                    }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    Log.w(TAG, "Could not cache the full-quality draft cover", error)
                } finally {
                    full.recycle()
                }
            }
        }
    }

    private suspend fun persistDraftInternal(force: Boolean) {
        val snapshot = _state.value
        if (snapshot.loading || snapshot.edit.id.isBlank()) return
        if (!force && !snapshot.dirty) return
        val revision = snapshot.revision
        var edit = snapshot.edit.copy(updatedAt = System.currentTimeMillis())
        if (edit.coverImage == null && snapshot.cover != null) {
            store.saveCover(edit.id, snapshot.cover)?.let { name -> edit = edit.copy(coverImage = name) }
        }
        val recent = store.saveRecent(edit)
        _state.update { current ->
            if (current.edit.id != edit.id) {
                current
            } else {
                current.copy(
                    edit =
                        current.edit.copy(
                            coverImage = current.edit.coverImage ?: edit.coverImage,
                            fullCoverImage = current.edit.fullCoverImage ?: edit.fullCoverImage,
                            updatedAt = edit.updatedAt,
                        ),
                    recent = recent,
                    dirty = if (current.revision == revision) false else current.dirty,
                )
            }
        }
    }

    private fun export(target: ExportTarget) {
        val snapshot = _state.value
        if (snapshot.loading || snapshot.exporting || snapshot.importing) return
        if (target == ExportTarget.Instagram || target == ExportTarget.InstagramManual) {
            exportToInstagram(snapshot)
            return
        }
        when (snapshot.exportFormat) {
            EditExportFormat.Image -> exportImage(target)
            EditExportFormat.Video -> exportVideo(target)
            EditExportFormat.Gif -> exportGif(target)
        }
    }

    private fun exportToInstagram(snapshot: ImageEditorUiState) {
        when (snapshot.exportFormat) {
            EditExportFormat.Image -> {
                exportImage(ExportTarget.Instagram)
            }

            EditExportFormat.Gif -> {
                exportVideo(
                    target = ExportTarget.Instagram,
                    durationOverrideMs = mediaDuration(snapshot.edit, EditExportLimits.MAX_GIF_MS),
                    audioStartOverrideMs = snapshot.edit.audioStartMs.coerceAtLeast(0L),
                    storyFormat = true,
                )
            }

            EditExportFormat.Video -> {
                val edit = snapshot.edit
                val songDuration =
                    if (edit.durationMs > 0L) {
                        edit.durationMs
                    } else {
                        maxOf(edit.audioEndMs, EditExportLimits.DEFAULT_VIDEO_MS)
                    }
                when (
                    val plan =
                        InstagramStoryPreset.resolve(
                            songDurationMs = songDuration,
                            audioStartMs = edit.audioStartMs,
                            audioEndMs = edit.audioEndMs,
                            lines = lyricTimeline,
                        )
                ) {
                    is InstagramStoryPreset.Plan.Direct -> {
                        exportVideo(
                            target = ExportTarget.Instagram,
                            durationOverrideMs = plan.durationMs,
                            audioStartOverrideMs = plan.startMs,
                            storyFormat = true,
                        )
                    }

                    InstagramStoryPreset.Plan.ManualUpload -> {
                        exportVideo(target = ExportTarget.InstagramManual, storyFormat = true)
                    }
                }
            }
        }
    }

    private fun exportImage(target: ExportTarget) {
        viewModelScope.launch {
            _state.update { it.copy(exporting = true) }
            var bitmap: Bitmap? = null
            var exportCover: Bitmap? = null
            try {
                runCatching { persistDraftInternal(force = true) }
                val current = _state.value
                val story = target == ExportTarget.Instagram
                exportCover = prepareExportCover(current.edit)
                bitmap = render(current, if (story) EditFormat.Story else null, exportCover)
                when (target) {
                    ExportTarget.Gallery -> {
                        val saved =
                            withContext(Dispatchers.IO) {
                                ShareCardStore.saveToGallery(context, bitmap, baseName(current.edit))
                            }
                        _events.send(
                            ImageEditorEvent.Message(
                                if (saved) R.string.edit_saved_to_gallery else R.string.edit_save_failed,
                            ),
                        )
                    }

                    ExportTarget.Share -> {
                        val uri =
                            withContext(Dispatchers.IO) {
                                ShareCardStore.writeToCache(context, bitmap, baseName(current.edit))
                            }
                        if (uri != null) {
                            _events.send(ImageEditorEvent.Share(uri))
                        } else {
                            _events.send(ImageEditorEvent.Message(R.string.edit_share_failed))
                        }
                    }

                    ExportTarget.Instagram -> {
                        val colors = storyColors(current.edit)
                        val shared =
                            InstagramStoryShare.shareImage(
                                context = context,
                                bitmap = bitmap,
                                topColor = colors.first,
                                bottomColor = colors.second,
                            )
                        _events.send(
                            if (shared) {
                                ImageEditorEvent.InstagramShared
                            } else {
                                ImageEditorEvent.Message(R.string.edit_instagram_failed)
                            },
                        )
                    }

                    ExportTarget.InstagramManual -> {
                        Unit
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Log.e(TAG, "Could not export the image edit", error)
                _events.send(
                    ImageEditorEvent.Message(
                        when (target) {
                            ExportTarget.Gallery -> R.string.edit_save_failed

                            ExportTarget.Share -> R.string.edit_share_failed

                            ExportTarget.Instagram,
                            ExportTarget.InstagramManual,
                            -> R.string.edit_instagram_failed
                        },
                    ),
                )
            } finally {
                bitmap?.recycle()
                exportCover?.recycle()
                _state.update { it.copy(exporting = false) }
            }
        }
    }

    private fun exportVideo(
        target: ExportTarget,
        durationOverrideMs: Long? = null,
        audioStartOverrideMs: Long? = null,
        storyFormat: Boolean = false,
    ) {
        exportJob =
            viewModelScope.launch {
                _state.update { it.copy(exporting = true, exportProgress = 0) }
                var baseImage: Bitmap? = null
                var staticOverlay: Bitmap? = null
                var exportCover: Bitmap? = null
                var output: File? = null
                try {
                    runCatching { persistDraftInternal(force = true) }
                    val current = _state.value
                    val edit = current.edit
                    val renderFormat = if (storyFormat) EditFormat.Story else edit.format
                    val width = renderFormat.width
                    val height = renderFormat.height
                    val durationMs = durationOverrideMs ?: mediaDuration(edit, EditExportLimits.MAX_VIDEO_MS)
                    val appName = context.getString(R.string.app_name)
                    exportCover = prepareExportCover(edit)
                    val cardSpec = current.toCardSpec(appName, renderFormat, exportCover)
                    val lineCount = visibleLineCount(edit)
                    baseImage =
                        withContext(Dispatchers.Default) {
                            ShareCardRenderer.render(context, width, height) { measurer ->
                                drawImageEditCard(cardSpec, measurer)
                            }
                        }
                    val useSongVideo = current.videoSource == EditVideoSource.SongVideo && songVideoFile != null
                    val animatedTemplate =
                        !useSongVideo &&
                            (
                                (edit.template == EditTemplate.Karaoke && lineCount > 0) ||
                                    edit.template == EditTemplate.CoverLoop
                            )
                    var overlayPainter: ((Bitmap, Long) -> Unit)? = null
                    if (animatedTemplate) {
                        var frameRenderer: EditFrameRenderer? = null
                        overlayPainter = { bitmap, elapsedMs ->
                            val activeRenderer =
                                frameRenderer ?: EditFrameRenderer(context, width, height).also { frameRenderer = it }
                            val animation = animationFrameAt(edit.template, elapsedMs, durationMs, lineCount)
                            activeRenderer.render(bitmap, cardSpec.withAnimation(animation))
                        }
                    }
                    if (useSongVideo) {
                        staticOverlay =
                            withContext(Dispatchers.Default) {
                                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                EditFrameRenderer(context, width, height).render(
                                    bitmap,
                                    cardSpec.copy(transparentBackdrop = true),
                                    clear = true,
                                )
                                bitmap
                            }
                    }
                    val audioUri = song.uri.takeIf { song.id > 0L }
                    val withAudio = current.videoWithAudio && audioUri != null
                    val request =
                        EditVideoRequest(
                            width = width,
                            height = height,
                            durationMs = durationMs,
                            frameRate = EditExportLimits.VIDEO_FRAME_RATE,
                            withAudio = withAudio,
                            audioUri = audioUri,
                            audioStartMs = audioStartOverrideMs ?: edit.audioStartMs.coerceAtLeast(0L),
                            baseImage = baseImage,
                            paintOverlay = overlayPainter,
                            staticOverlay = staticOverlay,
                            songVideoFile = if (useSongVideo) songVideoFile else null,
                        )
                    val result = mediaExporter.exportVideo(request, ::updateExportProgress)
                    when (result) {
                        is EditVideoExportResult.Success -> {
                            output = result.file
                            deliverMedia(result.file, EditExportFiles.VIDEO_MIME_TYPE, video = true, target)
                        }

                        is EditVideoExportResult.Failure -> {
                            throw EditExportFailedException(result.reason)
                        }
                    }
                } catch (cancellation: CancellationException) {
                    _events.trySend(ImageEditorEvent.Message(R.string.edit_export_cancelled))
                    throw cancellation
                } catch (failure: EditExportFailedException) {
                    _events.send(ImageEditorEvent.Message(messageFor(failure.reason, video = true)))
                } catch (error: Exception) {
                    Log.e(TAG, "Could not export the video edit", error)
                    _events.send(ImageEditorEvent.Message(R.string.edit_export_video_failed))
                } finally {
                    withContext(NonCancellable) {
                        EditExportFiles.deleteTemp(context, output)
                    }
                    baseImage?.recycle()
                    staticOverlay?.recycle()
                    exportCover?.recycle()
                    _state.update { it.copy(exporting = false, exportProgress = 0) }
                    exportJob = null
                }
            }
    }

    private fun exportGif(target: ExportTarget) {
        exportJob =
            viewModelScope.launch {
                _state.update { it.copy(exporting = true, exportProgress = 0) }
                var exportCover: Bitmap? = null
                var output: File? = null
                try {
                    runCatching { persistDraftInternal(force = true) }
                    val current = _state.value
                    val edit = current.edit
                    val durationMs = mediaDuration(edit, EditExportLimits.MAX_GIF_MS)
                    val appName = context.getString(R.string.app_name)
                    exportCover = prepareExportCover(edit)
                    val cardSpec = current.toCardSpec(appName, coverOverride = exportCover)
                    val lineCount = visibleLineCount(edit)
                    val animated =
                        (edit.template == EditTemplate.Karaoke && lineCount > 0) ||
                            edit.template == EditTemplate.CoverLoop
                    var renderer: EditFrameRenderer? = null
                    val paint: (Bitmap, Long) -> Unit = { bitmap, elapsedMs ->
                        val activeRenderer =
                            renderer?.takeIf { it.width == bitmap.width && it.height == bitmap.height }
                                ?: EditFrameRenderer(context, bitmap.width, bitmap.height).also { renderer = it }
                        val animation =
                            if (animated) {
                                animationFrameAt(edit.template, elapsedMs, durationMs, lineCount)
                            } else {
                                EditAnimationFrame()
                            }
                        activeRenderer.render(bitmap, cardSpec.withAnimation(animation))
                    }
                    val request =
                        EditGifRequest(
                            aspectRatio = edit.format.aspectRatio,
                            durationMs = durationMs,
                            paint = paint,
                            animated = animated,
                        )
                    val result = mediaExporter.exportGif(request, ::updateExportProgress)
                    when (result) {
                        is EditGifExportResult.Success -> {
                            output = result.file
                            deliverMedia(result.file, EditExportFiles.GIF_MIME_TYPE, video = false, target)
                        }

                        is EditGifExportResult.Failure -> {
                            throw EditExportFailedException(result.reason)
                        }
                    }
                } catch (cancellation: CancellationException) {
                    _events.trySend(ImageEditorEvent.Message(R.string.edit_export_cancelled))
                    throw cancellation
                } catch (failure: EditExportFailedException) {
                    _events.send(ImageEditorEvent.Message(messageFor(failure.reason, video = false)))
                } catch (error: Exception) {
                    Log.e(TAG, "Could not export the GIF edit", error)
                    _events.send(ImageEditorEvent.Message(R.string.edit_export_gif_failed))
                } finally {
                    withContext(NonCancellable) {
                        EditExportFiles.deleteTemp(context, output)
                    }
                    exportCover?.recycle()
                    _state.update { it.copy(exporting = false, exportProgress = 0) }
                    exportJob = null
                }
            }
    }

    private suspend fun deliverMedia(
        file: File,
        mimeType: String,
        video: Boolean,
        target: ExportTarget,
    ) {
        when (target) {
            ExportTarget.Gallery -> {
                val saved =
                    EditExportFiles.saveToGallery(
                        context = context,
                        file = file,
                        mimeType = mimeType,
                        baseName = baseName(_state.value.edit),
                        video = video,
                    )
                _events.send(
                    ImageEditorEvent.Message(
                        if (!saved) {
                            R.string.edit_save_failed
                        } else if (video) {
                            R.string.edit_video_saved
                        } else {
                            R.string.edit_gif_saved
                        },
                    ),
                )
            }

            ExportTarget.Share -> {
                val uri =
                    EditExportFiles.stageForShare(
                        context = context,
                        file = file,
                        mimeType = mimeType,
                        baseName = baseName(_state.value.edit),
                    )
                if (uri != null) {
                    _events.send(ImageEditorEvent.Share(uri, mimeType))
                } else {
                    _events.send(ImageEditorEvent.Message(R.string.edit_share_failed))
                }
            }

            ExportTarget.Instagram -> {
                val colors = storyColors(_state.value.edit)
                val shared =
                    InstagramStoryShare.shareVideo(
                        context = context,
                        file = file,
                        topColor = colors.first,
                        bottomColor = colors.second,
                    )
                _events.send(
                    if (shared) {
                        ImageEditorEvent.InstagramShared
                    } else {
                        ImageEditorEvent.Message(R.string.edit_instagram_failed)
                    },
                )
            }

            ExportTarget.InstagramManual -> {
                val saved =
                    EditExportFiles.saveToGallery(
                        context = context,
                        file = file,
                        mimeType = mimeType,
                        baseName = baseName(_state.value.edit),
                        video = video,
                    )
                _events.send(
                    if (saved) {
                        ImageEditorEvent.InstagramManualUpload
                    } else {
                        ImageEditorEvent.Message(R.string.edit_save_failed)
                    },
                )
            }
        }
    }

    /**
     * Instagram uses the edit palette for its top/bottom background colors, falling back to the
     * editor's dark surface when the song has no cover palette.
     */
    private fun storyColors(edit: ImageEdit): Pair<Int, Int> {
        val top = (edit.paletteColor ?: STORY_FALLBACK_TOP) or OPAQUE_ALPHA
        val bottom = ColorUtils.blendARGB(top, Color.BLACK, STORY_BOTTOM_DARKEN) or OPAQUE_ALPHA
        return top to bottom
    }

    private fun updateExportProgress(percent: Int) {
        _state.update { current ->
            if (!current.exporting) {
                current
            } else {
                current.copy(exportProgress = maxOf(current.exportProgress, percent.coerceIn(0, 100)))
            }
        }
    }

    private fun mediaDuration(
        edit: ImageEdit,
        maximum: Long,
    ): Long {
        val range = (edit.audioEndMs - edit.audioStartMs).coerceAtLeast(0L)
        val duration =
            when {
                range >= EditExportLimits.MIN_CLIP_MS -> range
                edit.durationMs > 0L -> edit.durationMs
                else -> EditExportLimits.DEFAULT_VIDEO_MS
            }
        return duration.coerceIn(EditExportLimits.MIN_CLIP_MS, maximum)
    }

    private fun visibleLineCount(edit: ImageEdit): Int = edit.lines.count { it.isNotBlank() }.coerceAtMost(ImageEdit.MAX_LINES)

    private fun messageFor(
        reason: EditExportFailure,
        video: Boolean,
    ): Int =
        when (reason) {
            EditExportFailure.Audio -> R.string.edit_export_audio_failed

            EditExportFailure.TooLarge -> R.string.edit_export_gif_too_large

            EditExportFailure.Unsupported,
            EditExportFailure.Io,
            EditExportFailure.Video,
            EditExportFailure.Gif,
            -> if (video) R.string.edit_export_video_failed else R.string.edit_export_gif_failed
        }

    private fun loadSongVideoAvailability() {
        if (song.id <= 0L) return
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { SongVideoStore.find(context, song.id) }
            val playable = file != null && file.extension.lowercase(Locale.ROOT) in PLAYABLE_VIDEO_EXTENSIONS
            songVideoFile = file.takeIf { playable }
            _state.update { current ->
                current.copy(
                    songVideoAvailable = playable,
                    videoSource =
                        if (!playable && current.videoSource == EditVideoSource.SongVideo) {
                            EditVideoSource.Template
                        } else {
                            current.videoSource
                        },
                )
            }
        }
    }

    private class EditExportFailedException(
        val reason: EditExportFailure,
    ) : Exception()

    private suspend fun render(
        state: ImageEditorUiState,
        formatOverride: EditFormat? = null,
        coverOverride: Bitmap? = null,
    ): Bitmap =
        withContext(Dispatchers.Default) {
            val renderState =
                if (formatOverride != null && state.edit.format != formatOverride) {
                    state.copy(edit = state.edit.copy(format = formatOverride))
                } else {
                    state
                }
            val spec = renderState.toCardSpec(context.getString(R.string.app_name), coverOverride = coverOverride)
            ShareCardRenderer.render(context, renderState.edit.format.width, renderState.edit.format.height) { measurer ->
                drawImageEditCard(spec, measurer)
            }
        }

    private fun baseName(edit: ImageEdit): String = "ssilencce_edit_${edit.title}_${edit.artist}".ifBlank { "ssilencce_edit" }

    private fun loadAppMark(): ImageBitmap? =
        runCatching {
            val size = 96
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            ContextCompat.getDrawable(context, R.drawable.app_logo_mark)?.let { drawable ->
                drawable.setBounds(0, 0, size, size)
                drawable.draw(android.graphics.Canvas(bitmap))
            }
            bitmap.asImageBitmap()
        }.getOrNull()
}

/** The exact spec used by both the preview and the exported PNG. */
internal fun ImageEditorUiState.toCardSpec(
    appName: String,
    formatOverride: EditFormat? = null,
    /** Export-only full-quality cover; the preview keeps the 512 px [cover]. */
    coverOverride: Bitmap? = null,
): ImageEditCardSpec =
    ImageEditCardSpec(
        template = edit.template,
        format = formatOverride ?: edit.format,
        background = edit.background,
        lines = edit.lines,
        title = edit.title,
        artist = edit.artist,
        caption = edit.caption,
        showTitle = edit.showTitle,
        showArtist = edit.showArtist,
        textSize = edit.textSize,
        textAlignment = edit.textAlignment,
        cover = (coverOverride ?: cover)?.asImageBitmap(),
        blurredCover = blurredCover?.asImageBitmap(),
        galleryImage = gallery?.asImageBitmap(),
        paletteColor = edit.paletteColor,
        appName = appName,
        appMark = appMark,
        recapPage = edit.recapPage,
        recapCovers = recapCovers,
        recapArtistImages = recapArtistImages,
    )

private fun ImageEdit.withValidId(): ImageEdit = if (id.isBlank()) copy(id = UUID.randomUUID().toString()) else this

private fun ImageEditCardSpec.withAnimation(frame: EditAnimationFrame): ImageEditCardSpec =
    copy(
        karaokeLine = frame.karaokeLine,
        karaokeProgress = frame.karaokeProgress,
        coverLoopRotation = frame.coverLoopRotation,
        coverLoopZoom = frame.coverLoopZoom,
    )
