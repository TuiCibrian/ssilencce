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
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.ssilencce.data.remote.ai.AiLyricsError
import com.ssilencce.data.remote.ai.AiResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.sqrt

/**
 * Audio ready to be streamed into a multipart transcription request. Opening the stream is
 * repeatable (the client may retry once with `json`). Close it after the request finishes: a
 * transcoded temporary file is deleted on close.
 */
class PreparedAudioUpload internal constructor(
    val mimeType: String,
    val fileName: String,
    val sizeBytes: Long,
    private val opener: () -> InputStream,
    private val onRelease: () -> Unit,
) : Closeable {
    private val closed = AtomicBoolean(false)

    fun openStream(): InputStream {
        if (closed.get()) throw IOException("The prepared upload was already closed")
        return opener()
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            onRelease()
        }
    }
}

/**
 * Chooses what to upload for a song: the original file when its format is accepted by the
 * OpenAI-compatible transcription endpoints and it is at most [MAX_UPLOAD_BYTES], otherwise a mono
 * AAC m4a temporary file under `cacheDir/ai_upload` encoded with Media3 Transformer. Temporaries
 * are deleted on success, failure and cancellation, and stale files left by an earlier run are
 * cleared at the start of the next preparation.
 */
@OptIn(UnstableApi::class)
class AudioUploadPreparer(
    private val context: Context,
) {
    private val tempLock = Any()
    private val activeTempFiles = HashSet<File>()

    /**
     * Prepares [uri] for upload. [fileNameHint] and [mimeTypeHint] are optional caller-provided
     * fallbacks when the content resolver has no display name or MIME type.
     */
    suspend fun prepare(
        uri: Uri,
        fileNameHint: String? = null,
        mimeTypeHint: String? = null,
    ): AiResult<PreparedAudioUpload> {
        withContext(Dispatchers.IO) {
            synchronized(tempLock) { deleteStaleTempFilesLocked() }
        }
        val metadata =
            withContext(Dispatchers.IO) {
                readMetadata(uri, fileNameHint, mimeTypeHint)
            } ?: return AiResult.Failure(AiLyricsError.AudioProcessingFailed("Unreadable audio source"))
        val acceptedFormat = resolveAcceptedFormat(metadata)
        val size =
            metadata.sizeBytes
                ?: withContext(Dispatchers.IO) { measureSize(uri) }
                ?: return AiResult.Failure(AiLyricsError.AudioProcessingFailed("Unknown audio size"))
        if (acceptedFormat != null && size in 1..MAX_UPLOAD_BYTES) {
            val readable =
                withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { true } ?: false
                    }.getOrDefault(false)
                }
            if (readable) {
                val uploadName = ensureExtension(metadata.fileName, acceptedFormat.extension)
                return AiResult.Success(
                    PreparedAudioUpload(
                        mimeType = acceptedFormat.mimeType,
                        fileName = uploadName,
                        sizeBytes = size,
                        opener = {
                            context.contentResolver.openInputStream(uri)
                                ?: throw IOException("Could not open the audio source")
                        },
                        onRelease = {},
                    ),
                )
            }
        }
        if (size <= 0L) {
            return AiResult.Failure(AiLyricsError.AudioProcessingFailed("Empty audio source"))
        }
        return transcodeToM4a(uri)
    }

    private suspend fun transcodeToM4a(uri: Uri): AiResult<PreparedAudioUpload> {
        val outputFile =
            withContext(Dispatchers.IO) {
                try {
                    synchronized(tempLock) {
                        deleteStaleTempFilesLocked()
                        val directory = tempDirectory()
                        if (!directory.isDirectory && !directory.mkdirs()) {
                            return@withContext null
                        }
                        val file =
                            File(directory, "ai-upload-${System.currentTimeMillis()}-${UUID.randomUUID()}.m4a")
                        activeTempFiles.add(file)
                        file
                    }
                } catch (_: Throwable) {
                    null
                }
            } ?: return AiResult.Failure(AiLyricsError.AudioProcessingFailed("Could not create the temporary file"))
        var keep = false
        return try {
            encodeMonoAac(uri, outputFile)
            val length = withContext(Dispatchers.IO) { outputFile.length() }
            if (!outputFile.isFile || length <= 0L) {
                AiResult.Failure(AiLyricsError.AudioProcessingFailed("The audio encoder produced no output"))
            } else if (length > MAX_UPLOAD_BYTES) {
                AiResult.Failure(AiLyricsError.TooLarge)
            } else {
                val upload =
                    PreparedAudioUpload(
                        mimeType = M4A_MIME_TYPE,
                        fileName = "audio.m4a",
                        sizeBytes = length,
                        opener = { outputFile.inputStream() },
                        onRelease = { releaseTempFile(outputFile) },
                    )
                keep = true
                AiResult.Success(upload)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            AiResult.Failure(AiLyricsError.AudioProcessingFailed(throwable.javaClass.simpleName))
        } finally {
            if (!keep) {
                withContext(NonCancellable + Dispatchers.IO) {
                    releaseTempFile(outputFile)
                }
            }
        }
    }

    private suspend fun encodeMonoAac(
        source: Uri,
        outputFile: File,
    ): Unit =
        withContext(Dispatchers.Main.immediate) {
            val channelMixing =
                ChannelMixingAudioProcessor().apply {
                    for (channels in 1..MAX_MIX_CHANNELS) {
                        putChannelMixingMatrix(createMonoMixingMatrix(channels))
                    }
                }
            val item =
                EditedMediaItem
                    .Builder(MediaItem.fromUri(source))
                    .setRemoveVideo(true)
                    .setEffects(Effects(listOf(channelMixing), emptyList()))
                    .build()
            val composition = Composition.Builder(EditedMediaItemSequence.withAudioFrom(listOf(item))).build()
            val transformer =
                Transformer
                    .Builder(context)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .setEncoderFactory(
                        DefaultEncoderFactory
                            .Builder(context)
                            .setRequestedAudioEncoderSettings(
                                AudioEncoderSettings
                                    .Builder()
                                    .setBitrate(AAC_BITRATE)
                                    .build(),
                            ).build(),
                    ).build()
            suspendCancellableCoroutine<Unit> { continuation ->
                continuation.invokeOnCancellation {
                    runCatching { transformer.cancel() }
                }
                transformer.addListener(
                    object : Transformer.Listener {
                        override fun onCompleted(
                            composition: Composition,
                            exportResult: ExportResult,
                        ) {
                            transformer.removeListener(this)
                            if (continuation.isActive) {
                                continuation.resume(Unit)
                            }
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException,
                        ) {
                            transformer.removeListener(this)
                            if (continuation.isActive) {
                                continuation.resumeWithException(exportException)
                            }
                        }
                    },
                )
                runCatching { transformer.start(composition, outputFile.absolutePath) }
                    .onFailure { error ->
                        transformer.removeAllListeners()
                        if (continuation.isActive) {
                            continuation.resumeWithException(error)
                        }
                    }
            }
        }

    private fun createMonoMixingMatrix(inputChannels: Int): ChannelMixingMatrix {
        if (inputChannels <= MEDIA3_MAX_CONSTANT_POWER_MONO_CHANNELS) {
            return ChannelMixingMatrix.createForConstantPower(inputChannels, 1)
        }
        // Media3 only implements constant-power downmix to mono for up to 6 input channels and
        // throws UnsupportedOperationException for wider layouts such as 7.1. Use equal-weight
        // power-preserving coefficients for those channel counts.
        val coefficient = (1.0 / sqrt(inputChannels.toDouble())).toFloat()
        return ChannelMixingMatrix(inputChannels, 1, FloatArray(inputChannels) { coefficient })
    }

    private fun tempDirectory(): File = File(context.cacheDir, TEMP_DIRECTORY)

    private fun deleteStaleTempFilesLocked() {
        val directory = tempDirectory()
        if (!directory.isDirectory) return
        directory
            .listFiles()
            ?.filter { it.isFile && it !in activeTempFiles }
            ?.forEach { stale -> runCatching { stale.delete() } }
    }

    private fun releaseTempFile(file: File) {
        synchronized(tempLock) {
            activeTempFiles.remove(file)
        }
        runCatching {
            if (file.exists()) file.delete()
        }
    }

    private data class AudioMetadata(
        val fileName: String,
        val mimeType: String?,
        val sizeBytes: Long?,
    )

    private data class AcceptedFormat(
        val extension: String,
        val mimeType: String,
    )

    private fun readMetadata(
        uri: Uri,
        fileNameHint: String?,
        mimeTypeHint: String?,
    ): AudioMetadata? {
        var displayName: String? = null
        var size: Long? = null
        val resolver = context.contentResolver
        if (uri.scheme == "content") {
            runCatching {
                resolver
                    .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                                displayName = cursor.getString(nameIndex)
                            }
                            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                                size = cursor.getLong(sizeIndex)
                            }
                        }
                    }
            }
        } else if (uri.scheme == "file") {
            val path = uri.path
            if (path != null) {
                val file = File(path)
                displayName = file.name
                if (file.isFile) {
                    size = file.length()
                }
            }
        }
        val resolvedName =
            sanitizeFileName(displayName)
                ?: sanitizeFileName(fileNameHint)
                ?: sanitizeFileName(uri.lastPathSegment)
                ?: "audio"
        val resolverMime = runCatching { resolver.getType(uri) }.getOrNull()
        val resolvedMime = (mimeTypeHint ?: resolverMime)?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
        return AudioMetadata(fileName = resolvedName, mimeType = resolvedMime, sizeBytes = size?.takeIf { it >= 0L })
    }

    private fun measureSize(uri: Uri): Long? =
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_UPLOAD_BYTES) return@use total
                }
                total
            }
        }.getOrNull()

    private fun resolveAcceptedFormat(metadata: AudioMetadata): AcceptedFormat? {
        val extension = metadata.fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        ACCEPTED_EXTENSIONS[extension]?.let { return it }
        val mime =
            metadata.mimeType
                ?.substringBefore(';')
                ?.trim()
                ?.lowercase(Locale.ROOT) ?: return null
        return ACCEPTED_MIME_TYPES[mime]
    }

    private fun sanitizeFileName(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val base =
            raw
                .substringAfterLast('/')
                .substringAfterLast('\\')
                .filter { !it.isISOControl() && it != '"' }
                .trim()
        if (base.isEmpty()) return null
        return base.take(MAX_FILE_NAME_CHARS)
    }

    private fun ensureExtension(
        fileName: String,
        extension: String,
    ): String {
        val current = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (current == extension || current in ACCEPTED_EXTENSIONS) return fileName
        return "$fileName.$extension"
    }

    companion object {
        /**
         * 24,000,000 bytes keeps a safety margin below the 25 MB provider upload limit regardless
         * of whether the provider counts decimal or binary megabytes.
         */
        const val MAX_UPLOAD_BYTES = 24_000_000L

        private const val TEMP_DIRECTORY = "ai_upload"
        private const val M4A_MIME_TYPE = "audio/mp4"
        private const val AAC_BITRATE = 64_000
        private const val MAX_MIX_CHANNELS = 8
        private const val MEDIA3_MAX_CONSTANT_POWER_MONO_CHANNELS = 6
        private const val MAX_FILE_NAME_CHARS = 120

        private val ACCEPTED_EXTENSIONS: Map<String, AcceptedFormat> =
            mapOf(
                "flac" to AcceptedFormat("flac", "audio/flac"),
                "mp3" to AcceptedFormat("mp3", "audio/mpeg"),
                "mp4" to AcceptedFormat("mp4", "audio/mp4"),
                "mpeg" to AcceptedFormat("mpeg", "audio/mpeg"),
                "mpga" to AcceptedFormat("mpga", "audio/mpeg"),
                "m4a" to AcceptedFormat("m4a", "audio/mp4"),
                "ogg" to AcceptedFormat("ogg", "audio/ogg"),
                "wav" to AcceptedFormat("wav", "audio/wav"),
                "webm" to AcceptedFormat("webm", "audio/webm"),
            )

        private val ACCEPTED_MIME_TYPES: Map<String, AcceptedFormat> =
            mapOf(
                "audio/flac" to AcceptedFormat("flac", "audio/flac"),
                "audio/x-flac" to AcceptedFormat("flac", "audio/flac"),
                "audio/mpeg" to AcceptedFormat("mp3", "audio/mpeg"),
                "audio/mp3" to AcceptedFormat("mp3", "audio/mpeg"),
                "audio/x-mpeg" to AcceptedFormat("mp3", "audio/mpeg"),
                "audio/mp4" to AcceptedFormat("m4a", "audio/mp4"),
                "audio/m4a" to AcceptedFormat("m4a", "audio/mp4"),
                "audio/x-m4a" to AcceptedFormat("m4a", "audio/mp4"),
                "audio/ogg" to AcceptedFormat("ogg", "audio/ogg"),
                "application/ogg" to AcceptedFormat("ogg", "audio/ogg"),
                "audio/wav" to AcceptedFormat("wav", "audio/wav"),
                "audio/x-wav" to AcceptedFormat("wav", "audio/wav"),
                "audio/wave" to AcceptedFormat("wav", "audio/wav"),
                "audio/vnd.wave" to AcceptedFormat("wav", "audio/wav"),
                "audio/webm" to AcceptedFormat("webm", "audio/webm"),
            )
    }
}
