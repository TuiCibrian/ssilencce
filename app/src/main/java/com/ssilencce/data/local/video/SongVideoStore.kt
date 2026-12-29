package com.ssilencce.data.local.video

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.ssilencce.core.model.video.SongVideoConfig
import com.ssilencce.core.model.video.SongVideoDisplayMode
import com.ssilencce.core.model.video.SongVideoTransform
import com.ssilencce.util.InsufficientFreeSpaceException
import com.ssilencce.util.StorageSpaceGuard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Locale

/**
 * File-backed store for the optional per-song clip shown on Now Playing.
 *
 * There is no database row: the existence of `files/song_media/<songId>.<ext>` is the whole
 * state, so deleting the app's internal storage also removes the clips.
 */
object SongVideoStore {
    const val DIRECTORY = "song_media"
    const val MAX_BYTES = 50L * 1024 * 1024
    const val MAX_CONFIG_BYTES = 512L * 1024L
    const val CONFIG_FILE_NAME = "song_video_config.json"

    val supportedExtensions: List<String> = listOf("mp4", "webm", "gif")

    private val namePattern = Regex("^(\\d+)\\.(mp4|webm|gif)$", RegexOption.IGNORE_CASE)
    private val revisionState = MutableStateFlow(0L)
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Immutable per-song preferences/transforms loaded once from [configFile]. Null until the
     * snapshot is loaded; UI reads never wait on the loader or on disk. Published atomically from
     * IO, with [notifyChanged] bumping [revision] after the first load so visible surfaces rebind.
     */
    @Volatile
    private var configCache: Map<Long, SongVideoConfig>? = null

    /** Emits after any clip or per-song video setting changes so visible covers can rebind. */
    val revision: StateFlow<Long> = revisionState.asStateFlow()

    fun directory(context: Context): File = File(context.filesDir, DIRECTORY)

    private fun configFile(context: Context): File = File(directory(context), CONFIG_FILE_NAME)

    /**
     * Loads the config once off the main thread at app start (and publishes [revision] when the
     * snapshot becomes available). Safe to call repeatedly.
     */
    fun warmUp(context: Context) {
        loadConfigIfNeeded(context)
    }

    /** Non-blocking snapshot read: returns [SongVideoConfig.Default] until warm-up publishes. */
    fun config(
        context: Context,
        songId: Long,
    ): SongVideoConfig {
        if (songId <= 0L) return SongVideoConfig.Default
        val entries = configCache ?: return SongVideoConfig.Default
        return entries[songId] ?: SongVideoConfig.Default
    }

    fun isConfigLoaded(): Boolean = configCache != null

    /** Suspends on IO until the snapshot is loaded, then returns the current config. */
    suspend fun configLoaded(
        context: Context,
        songId: Long,
    ): SongVideoConfig =
        withContext(Dispatchers.IO) {
            if (songId <= 0L) return@withContext SongVideoConfig.Default
            loadConfigIfNeeded(context)
            config(context.applicationContext, songId)
        }

    /** Suspends on IO until the snapshot is loaded, then returns the mode's saved transform. */
    suspend fun transformForLoaded(
        context: Context,
        songId: Long,
        mode: SongVideoDisplayMode,
    ): SongVideoTransform =
        withContext(Dispatchers.IO) {
            if (songId <= 0L) return@withContext SongVideoTransform.Identity
            loadConfigIfNeeded(context)
            config(context.applicationContext, songId).transformFor(mode)
        }

    private fun loadConfigIfNeeded(context: Context) {
        val appContext = context.applicationContext
        val loadedNow = synchronized(this) { ensureConfigLoaded(appContext) }
        if (loadedNow) notifyChanged()
    }

    fun effectiveShowVideo(
        context: Context,
        songId: Long,
    ): Boolean = hasVideo(context, songId) && config(context, songId).showVideo

    fun isFullscreenVideoActive(
        context: Context,
        songId: Long,
        globalMode: SongVideoDisplayMode,
    ): Boolean {
        if (songId <= 0L || !hasVideo(context, songId)) return false
        val config = config(context, songId)
        return config.showVideo && config.effectiveDisplayMode(globalMode) == SongVideoDisplayMode.FullscreenBackground
    }

    fun isInCoverVideoActive(
        context: Context,
        songId: Long,
        globalMode: SongVideoDisplayMode,
    ): Boolean {
        if (songId <= 0L || !hasVideo(context, songId)) return false
        val config = config(context, songId)
        return config.showVideo && config.effectiveDisplayMode(globalMode) == SongVideoDisplayMode.InCover
    }

    fun transformFor(
        context: Context,
        songId: Long,
        mode: SongVideoDisplayMode,
    ): SongVideoTransform = config(context, songId).transformFor(mode)

    suspend fun setShowVideo(
        context: Context,
        songId: Long,
        showVideo: Boolean,
    ): Boolean {
        if (songId <= 0L) return false
        return withContext(Dispatchers.IO) {
            mutateConfig(context, songId) { it.copy(showVideo = showVideo) }
        }
    }

    suspend fun setDisplayMode(
        context: Context,
        songId: Long,
        mode: SongVideoDisplayMode?,
    ): Boolean {
        if (songId <= 0L) return false
        return withContext(Dispatchers.IO) {
            mutateConfig(context, songId) { it.copy(displayMode = mode?.name) }
        }
    }

    suspend fun setTransform(
        context: Context,
        songId: Long,
        mode: SongVideoDisplayMode,
        transform: SongVideoTransform,
    ): Boolean {
        if (songId <= 0L) return false
        return withContext(Dispatchers.IO) {
            mutateConfig(context, songId) { it.withTransform(mode, transform) }
        }
    }

    suspend fun resetConfig(
        context: Context,
        songId: Long,
    ): Boolean {
        if (songId <= 0L) return false
        return withContext(Dispatchers.IO) {
            val outcome = resetConfigLocked(context, songId)
            if (outcome.loadedNow || outcome.changed) notifyChanged()
            outcome.success
        }
    }

    /** Serialized JSON of all per-song configs, included in the Song videos backup entry. */
    fun configBackupJson(context: Context): String? {
        val appContext = context.applicationContext
        var loadedNow = false
        val entries =
            synchronized(this) {
                loadedNow = ensureConfigLoaded(appContext)
                configCache ?: emptyMap()
            }
        if (loadedNow) notifyChanged()
        if (entries.isEmpty()) return null
        val payload = encodeConfigs(sanitizeForStorage(entries))
        if (payload.toByteArray(Charsets.UTF_8).size > MAX_CONFIG_BYTES) {
            Log.w(TAG, "Skipping song video config backup entry: exceeds $MAX_CONFIG_BYTES bytes")
            return null
        }
        return payload
    }

    fun find(
        context: Context,
        songId: Long,
    ): File? {
        if (songId <= 0L) return null
        return supportedExtensions
            .asSequence()
            .map { extension -> File(directory(context), "$songId.$extension") }
            .firstOrNull { it.isFile && it.length() > 0L }
    }

    fun hasVideo(
        context: Context,
        songId: Long,
    ): Boolean = find(context, songId) != null

    /** Every valid clip file, used by the backup writer. */
    fun videoFiles(context: Context): List<File> =
        directory(context)
            .listFiles()
            ?.filter { it.isFile && it.length() > 0L && namePattern.matches(it.name) }
            ?.sortedBy { it.name }
            .orEmpty()

    suspend fun import(
        context: Context,
        songId: Long,
        uri: Uri,
    ): SongVideoImportResult =
        withContext(Dispatchers.IO) {
            if (songId <= 0L) return@withContext SongVideoImportResult.Failed
            val resolver = context.contentResolver
            val mime = runCatching { resolver.getType(uri) }.getOrNull()?.lowercase(Locale.ROOT)
            val displayName = queryDisplayName(context, uri)
            val extension = extensionFor(mime, displayName) ?: return@withContext SongVideoImportResult.Unsupported
            if (querySize(context, uri) > MAX_BYTES) return@withContext SongVideoImportResult.TooLarge

            val folder = directory(context)
            if (!folder.isDirectory && !folder.mkdirs()) return@withContext SongVideoImportResult.Failed
            val temp = File(folder, ".$songId.import")
            try {
                val written =
                    resolver.openInputStream(uri)?.use { input ->
                        temp.outputStream().buffered().use { output -> copyBounded(input, output) }
                    } ?: return@withContext SongVideoImportResult.Failed
                if (written == 0L) return@withContext SongVideoImportResult.Failed
                if (written > MAX_BYTES) return@withContext SongVideoImportResult.TooLarge
                if (!matchesSignature(temp, extension)) return@withContext SongVideoImportResult.Unsupported
                if (extension == "gif" && !GifPreflight.isSafe(temp)) {
                    return@withContext SongVideoImportResult.UnsafeGif
                }

                // A new clip starts with default visibility and a centered 1x transform. Persist
                // that reset before replacing the old clip so a config write refusal leaves the
                // previous clip and settings intact.
                val appContext = context.applicationContext
                val reset = resetConfigLocked(appContext, songId)
                if (reset.loadedNow || reset.changed) notifyChanged()
                if (!reset.success) return@withContext SongVideoImportResult.Failed
                removeFilesForSong(context, songId)
                val target = File(folder, "$songId.$extension")
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                }
                // The stored bytes are the original picker bytes: never transcode or downscale.
                notifyChanged()
                SongVideoImportResult.Success(target)
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                SongVideoImportResult.Failed
            } finally {
                temp.delete()
            }
        }

    fun delete(
        context: Context,
        songId: Long,
    ): Boolean {
        val appContext = context.applicationContext
        val reset = resetConfigLocked(appContext, songId)
        if (reset.loadedNow || reset.changed) notifyChanged()
        if (!reset.success) return false
        val removed = removeFilesForSong(appContext, songId)
        if (removed) notifyChanged()
        return removed
    }

    /**
     * Writes one archive entry (`songVideos/<id>.<ext>` or `songVideos/song_video_config.json`)
     * back into the store. The caller already applies the archive media-size guard; this also
     * validates the name and magic bytes. Clips are streamed to a temporary file and only moved
     * into place once complete and validated, so a failure or cancellation keeps any clip
     * already installed.
     */
    suspend fun restore(
        context: Context,
        entryName: String,
        input: InputStream,
        declaredBytes: Long = -1L,
    ): Boolean {
        val name = entryName.substringAfterLast('/').substringAfterLast('\\')
        if (name.equals(CONFIG_FILE_NAME, ignoreCase = true)) {
            return restoreConfig(context, input)
        }
        val match = namePattern.matchEntire(name) ?: return false
        val songIdText = match.groupValues[1]
        val songId = songIdText.toLongOrNull()?.takeIf { it > 0L } ?: return false
        val extension = match.groupValues[2].lowercase(Locale.ROOT)
        if (declaredBytes > MAX_BYTES) return false
        val folder = directory(context)
        if (!folder.isDirectory && !folder.mkdirs()) return false
        StorageSpaceGuard.requireFreeSpace(folder, declaredBytes.coerceAtLeast(0L))
        val temp = File(folder, ".$songIdText.restore")
        return try {
            val written =
                temp.outputStream().buffered().use { output ->
                    copyBounded(input, output, folder)
                }
            if (written <= 0L ||
                written > MAX_BYTES ||
                !matchesSignature(temp, extension) ||
                (extension == "gif" && !GifPreflight.isSafe(temp))
            ) {
                false
            } else {
                val target = File(folder, "$songIdText.$extension")
                if (!replaceClipFile(temp, target)) {
                    false
                } else {
                    removeOtherClipFiles(folder, songId, target)
                    notifyChanged()
                    true
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (space: InsufficientFreeSpaceException) {
            throw space
        } catch (_: Throwable) {
            false
        } finally {
            temp.delete()
        }
    }

    fun notifyChanged() {
        revisionState.update { it + 1L }
    }

    /**
     * Must run on IO (or under the store monitor from an IO mutation). Returns true when the
     * snapshot was loaded by this call so the caller can publish [revision] outside the lock.
     */
    @Synchronized
    private fun ensureConfigLoaded(context: Context): Boolean {
        if (configCache != null) return false
        configCache = readConfigFile(configFile(context))
        return true
    }

    private fun readConfigFile(file: File): Map<Long, SongVideoConfig> {
        if (!file.isFile || file.length() <= 0L) return emptyMap()
        if (file.length() > MAX_CONFIG_BYTES) {
            Log.w(TAG, "Ignoring oversized song video config (${file.length()} bytes)")
            return emptyMap()
        }
        val bytes = runCatching { file.inputStream().use(::readConfigBounded) }.getOrNull()
        if (bytes == null) {
            Log.w(TAG, "Ignoring unreadable or oversized song video config")
            return emptyMap()
        }
        return decodeConfig(bytes) ?: emptyMap()
    }

    private fun decodeConfig(bytes: ByteArray): Map<Long, SongVideoConfig>? =
        runCatching {
            val decoded: Map<String, SongVideoConfig> = json.decodeFromString(bytes.toString(Charsets.UTF_8))
            decoded
                .mapNotNull { (key, value) -> key.toLongOrNull()?.takeIf { it > 0L }?.let { it to value.sanitized() } }
                .toMap()
        }.onFailure { error ->
            Log.w(TAG, "Ignoring unreadable song video config", error)
        }.getOrNull()

    private fun sanitizeForStorage(configs: Map<Long, SongVideoConfig>): Map<Long, SongVideoConfig> =
        configs
            .mapNotNull { (id, config) ->
                if (id <= 0L) return@mapNotNull null
                val clean = config.sanitized()
                if (clean.isDefault()) null else id to clean
            }.toMap()

    private fun encodeConfigs(configs: Map<Long, SongVideoConfig>): String =
        json.encodeToString(
            configs
                .toSortedMap()
                .mapKeys { (id, _) -> id.toString() },
        )

    private fun writeConfig(
        context: Context,
        configs: Map<Long, SongVideoConfig>,
    ): Boolean {
        val file = configFile(context)
        val sanitized = sanitizeForStorage(configs)
        return try {
            if (sanitized.isEmpty()) {
                if (file.exists() && !file.delete()) {
                    Log.w(TAG, "Could not delete empty song video config")
                    return false
                }
                configCache = emptyMap()
                return true
            }
            val payload = encodeConfigs(sanitized)
            val bytes = payload.toByteArray(Charsets.UTF_8)
            if (bytes.size > MAX_CONFIG_BYTES) {
                Log.w(TAG, "Refusing song video config write: ${bytes.size} bytes exceeds $MAX_CONFIG_BYTES")
                return false
            }
            val folder = directory(context)
            if (!folder.isDirectory && !folder.mkdirs()) return false
            val temp = File(folder, ".$CONFIG_FILE_NAME.tmp")
            temp.writeBytes(bytes)
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
            configCache = sanitized
            true
        } catch (error: Throwable) {
            Log.e(TAG, "Could not persist song video config", error)
            false
        }
    }

    /** Runs on IO; preserves the existing loaded snapshot and reports success to the caller. */
    private fun mutateConfig(
        context: Context,
        songId: Long,
        transform: (SongVideoConfig) -> SongVideoConfig,
    ): Boolean {
        val appContext = context.applicationContext
        var loadedNow = false
        var changed = false
        val success =
            synchronized(this) {
                loadedNow = ensureConfigLoaded(appContext)
                val current = configCache ?: emptyMap()
                val previous = current[songId] ?: SongVideoConfig.Default
                val updated = transform(previous).sanitized()
                if (updated == previous) {
                    true
                } else {
                    val next = current.toMutableMap()
                    if (updated.isDefault()) next.remove(songId) else next[songId] = updated
                    if (writeConfig(appContext, next)) {
                        changed = true
                        true
                    } else {
                        false
                    }
                }
            }
        if (loadedNow || changed) notifyChanged()
        return success
    }

    private data class ResetOutcome(
        val success: Boolean,
        val changed: Boolean,
        val loadedNow: Boolean,
    )

    private fun resetConfigLocked(
        context: Context,
        songId: Long,
    ): ResetOutcome {
        val appContext = context.applicationContext
        return synchronized(this) {
            val loadedNow = ensureConfigLoaded(appContext)
            val current = configCache ?: emptyMap()
            if (songId !in current) {
                ResetOutcome(success = true, changed = false, loadedNow = loadedNow)
            } else {
                val next = current.toMutableMap()
                next.remove(songId)
                if (writeConfig(appContext, next)) {
                    ResetOutcome(success = true, changed = true, loadedNow = loadedNow)
                } else {
                    ResetOutcome(success = false, changed = false, loadedNow = loadedNow)
                }
            }
        }
    }

    private fun restoreConfig(
        context: Context,
        input: InputStream,
    ): Boolean {
        val bytes = readConfigBounded(input) ?: return false
        val incoming = decodeConfig(bytes) ?: return false
        val appContext = context.applicationContext
        var loadedNow = false
        var changed = false
        val success =
            synchronized(this) {
                loadedNow = ensureConfigLoaded(appContext)
                val current = configCache ?: emptyMap()
                val merged = current.toMutableMap()
                merged.putAll(incoming)
                val cleaned = merged.filterValues { !it.isDefault() }
                if (writeConfig(appContext, cleaned)) {
                    changed = true
                    true
                } else {
                    false
                }
            }
        if (loadedNow || changed) notifyChanged()
        return success
    }

    private fun readConfigBounded(input: InputStream): ByteArray? {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_CONFIG_BYTES) return null
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun removeFilesForSong(
        context: Context,
        songId: Long,
    ): Boolean {
        val id = songId.toString()
        val existing =
            directory(context)
                .listFiles()
                ?.filter { it.isFile && it.name.substringBefore('.') == id }
                .orEmpty()
        var removed = false
        existing.forEach { removed = it.delete() || removed }
        return removed
    }

    private fun removeOtherClipFiles(
        folder: File,
        songId: Long,
        keep: File,
    ) {
        val id = songId.toString()
        folder
            .listFiles()
            ?.filter { it.isFile && it.name != keep.name && it.name.substringBefore('.') == id }
            ?.forEach { it.delete() }
    }

    private fun replaceClipFile(
        temp: File,
        target: File,
    ): Boolean =
        try {
            Files.move(
                temp.toPath(),
                target.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
            true
        } catch (_: AtomicMoveNotSupportedException) {
            runCatching {
                Files.move(
                    temp.toPath(),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
            }.isSuccess
        } catch (_: Exception) {
            false
        }

    private suspend fun copyBounded(
        input: InputStream,
        output: OutputStream,
        checkedSpaceFolder: File? = null,
    ): Long {
        var total = 0L
        var sinceSpaceCheck = 0L
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_BYTES) return total
            output.write(buffer, 0, read)
            if (checkedSpaceFolder != null) {
                sinceSpaceCheck += read
                if (sinceSpaceCheck >= StorageSpaceGuard.CHECK_INTERVAL_BYTES) {
                    sinceSpaceCheck = 0L
                    StorageSpaceGuard.requireFreeSpace(checkedSpaceFolder)
                }
            }
        }
        return total
    }

    private fun extensionFor(
        mime: String?,
        displayName: String?,
    ): String? {
        when (mime) {
            "video/mp4", "video/x-m4v", "application/mp4" -> return "mp4"
            "video/webm" -> return "webm"
            "image/gif" -> return "gif"
        }
        val suffix = displayName?.substringAfterLast('.', "")?.lowercase(Locale.ROOT)
        return suffix?.takeIf { it in supportedExtensions }
    }

    private fun queryDisplayName(
        context: Context,
        uri: Uri,
    ): String? =
        runCatching {
            context.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()

    private fun querySize(
        context: Context,
        uri: Uri,
    ): Long =
        runCatching {
            context.contentResolver
                .query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else -1L
                }
        }.getOrNull() ?: -1L

    private fun matchesSignature(
        file: File,
        extension: String,
    ): Boolean {
        val header = ByteArray(SIGNATURE_BYTES)
        val read = file.inputStream().use { it.read(header) }
        if (read < 4) return false
        return when (extension) {
            "gif" -> {
                read >= 6 &&
                    header[0] == 'G'.code.toByte() &&
                    header[1] == 'I'.code.toByte() &&
                    header[2] == 'F'.code.toByte() &&
                    header[3] == '8'.code.toByte()
            }

            "webm" -> {
                header[0] == 0x1A.toByte() &&
                    header[1] == 0x45.toByte() &&
                    header[2] == 0xDF.toByte() &&
                    header[3] == 0xA3.toByte()
            }

            "mp4" -> {
                hasFtypBox(header, read)
            }

            else -> {
                false
            }
        }
    }

    private fun hasFtypBox(
        header: ByteArray,
        read: Int,
    ): Boolean {
        val marker = "ftyp".toByteArray(Charsets.US_ASCII)
        for (index in 0..(read - marker.size)) {
            var matches = true
            for (offset in marker.indices) {
                if (header[index + offset] != marker[offset]) {
                    matches = false
                    break
                }
            }
            if (matches) return true
        }
        return false
    }

    private const val SIGNATURE_BYTES = 64
    private const val TAG = "SongVideoStore"
}

sealed interface SongVideoImportResult {
    data class Success(
        val file: File,
    ) : SongVideoImportResult

    data object TooLarge : SongVideoImportResult

    data object Unsupported : SongVideoImportResult

    /** GIF metadata exceeds the bounded decoded-allocation/frame preflight budget. */
    data object UnsafeGif : SongVideoImportResult

    data object Failed : SongVideoImportResult
}
