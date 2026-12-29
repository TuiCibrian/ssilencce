package com.ssilencce.data.local.edits

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.opengl.Matrix
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.ssilencce.core.model.edits.EditExportLimits
import com.ssilencce.data.local.audio.clip.AudioClipExportResult
import com.ssilencce.data.local.audio.clip.AudioClipExporter
import com.ssilencce.data.local.audio.clip.AudioClipRange
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.coroutines.coroutineContext
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Why an edit video or GIF could not be created. */
enum class EditExportFailure {
    Audio,
    Video,
    Gif,
    Unsupported,
    TooLarge,
    Io,
}

/** Everything the video exporter needs from an already rendered edit. */
data class EditVideoRequest(
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val frameRate: Int,
    val withAudio: Boolean,
    /** The song file used by [AudioClipExporter], or null when the edit has no playable source. */
    val audioUri: Uri?,
    val audioStartMs: Long,
    /** Opaque card rendered at time 0; also the image input that fixes the output duration. */
    val baseImage: Bitmap,
    /** Renders one card frame into the overlay bitmap; null for a still template. */
    val paintOverlay: ((Bitmap, Long) -> Unit)?,
    /** Transparent card overlay used when the song video is the moving background. */
    val staticOverlay: Bitmap?,
    /** The song's MP4/WebM clip, when the user selected the Song video source. */
    val songVideoFile: File?,
)

data class EditVideoMetadata(
    val durationMs: Long,
    val width: Int,
    val height: Int,
    /** Rotation matrix of the container; 90/270 means [width]x[height] is the coded size. */
    val rotationDegrees: Int,
    val videoMimeType: String?,
    val audioMimeType: String?,
    val audioSampleRate: Int,
    val audioChannelCount: Int,
    val bytes: Long,
) {
    val hasAudio: Boolean
        get() = audioMimeType != null
}

sealed interface EditVideoExportResult {
    data class Success(
        val file: File,
        val metadata: EditVideoMetadata,
    ) : EditVideoExportResult

    data class Failure(
        val reason: EditExportFailure,
        val detail: String? = null,
    ) : EditVideoExportResult
}

/** Everything the GIF exporter needs. */
data class EditGifRequest(
    val aspectRatio: Float,
    val durationMs: Long,
    /** Renders the card at the requested bitmap size and elapsed time. */
    val paint: (Bitmap, Long) -> Unit,
    val animated: Boolean,
)

data class EditGifMetadata(
    val width: Int,
    val height: Int,
    val frameCount: Int,
    val durationMs: Long,
    val bytes: Long,
)

sealed interface EditGifExportResult {
    data class Success(
        val file: File,
        val metadata: EditGifMetadata,
    ) : EditGifExportResult

    data class Failure(
        val reason: EditExportFailure,
        val detail: String? = null,
    ) : EditGifExportResult
}

/**
 * Encodes the image editor's card as an MP4 (Media3 Transformer) or a GIF (in-repo encoder).
 *
 * The video path composes the animated template overlay with a still image input, so the output
 * duration is exact, or overlays the card on the song's clip and lets the audio sequence define
 * the end. The selected audio range is cut by [AudioClipExporter] when its format supports
 * lossless trimming and otherwise passed to Transformer with a clipping configuration. Audio is
 * always re-encoded to AAC 48 kHz and video always re-encoded to H.264, so the container does not
 * keep the source codec. Every temporary file is removed on failure or cancellation.
 */
@OptIn(UnstableApi::class)
class EditMediaExporter(
    private val context: Context,
    private val audioClipExporter: AudioClipExporter,
) {
    suspend fun exportVideo(
        request: EditVideoRequest,
        onProgress: (Int) -> Unit,
    ): EditVideoExportResult {
        val width = request.width.coerceAtLeast(1)
        val height = request.height.coerceAtLeast(1)
        val durationMs = request.durationMs.coerceIn(EditExportLimits.MIN_CLIP_MS, EditExportLimits.MAX_VIDEO_MS)
        var audioFile: File? = null
        var baseFile: File? = null
        var outputFile: File? = null
        val overlayBitmaps = ArrayList<Bitmap>()
        var keepOutput = false
        return try {
            baseFile = writeBaseImage(request.baseImage)
            val audio =
                if (request.withAudio && request.audioUri != null) {
                    prepareAudio(request.audioUri, request.audioStartMs, durationMs).also { audioFile = it.file }
                } else {
                    null
                }
            outputFile = EditExportFiles.createTempFile(context, VIDEO_EXTENSION)
            val composition =
                buildComposition(
                    request = request,
                    width = width,
                    height = height,
                    durationMs = durationMs,
                    baseFile = baseFile,
                    audio = audio,
                    onProgress = onProgress,
                    overlayBitmaps = overlayBitmaps,
                )
            runTransformer(composition, outputFile, width, height)
            val metadata =
                readVideoMetadata(outputFile)
                    ?: return EditVideoExportResult.Failure(EditExportFailure.Video, "No video track")
            validateMetadata(metadata, request.withAudio, width, height, durationMs, request.songVideoFile == null)
                ?.let { failure -> return failure }
            Log.i(
                TAG,
                "Video export ${metadata.durationMs} ms, ${metadata.width}x${metadata.height} " +
                    "@${metadata.rotationDegrees} degrees, ${metadata.videoMimeType}/${metadata.audioMimeType} " +
                    "@${metadata.audioSampleRate} Hz, ${metadata.bytes} bytes",
            )
            keepOutput = true
            EditVideoExportResult.Success(outputFile, metadata)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            Log.e(TAG, "Could not export the edit video", throwable)
            EditVideoExportResult.Failure(failureFor(throwable), throwable.message)
        } finally {
            withContext(NonCancellable + Dispatchers.IO) {
                baseFile?.delete()
                audioFile?.delete()
                if (!keepOutput) {
                    outputFile?.delete()
                }
                overlayBitmaps.forEach { bitmap ->
                    if (!bitmap.isRecycled) {
                        bitmap.recycle()
                    }
                }
            }
        }
    }

    suspend fun exportGif(
        request: EditGifRequest,
        onProgress: (Int) -> Unit,
    ): EditGifExportResult {
        val durationMs = request.durationMs.coerceIn(EditExportLimits.MIN_CLIP_MS, EditExportLimits.MAX_GIF_MS)
        val aspectRatio = request.aspectRatio.takeIf { it > 0f } ?: (9f / 16f)
        var lastDetail: String? = null
        for (attempt in gifAttempts(durationMs)) {
            val file = EditExportFiles.createTempFile(context, GIF_EXTENSION)
            var keep = false
            try {
                val metadata =
                    encodeGif(
                        file = file,
                        attempt = attempt,
                        aspectRatio = aspectRatio,
                        durationMs = durationMs,
                        paint = request.paint,
                        animated = request.animated,
                        onProgress = onProgress,
                    )
                if (metadata.bytes <= 0L || metadata.bytes > EditExportLimits.MAX_GIF_BYTES) {
                    return EditGifExportResult.Failure(EditExportFailure.TooLarge, "Unexpected GIF size")
                }
                keep = true
                Log.i(
                    TAG,
                    "GIF export ${metadata.width}x${metadata.height}, ${metadata.frameCount} frames, " +
                        "${metadata.bytes} bytes",
                )
                return EditGifExportResult.Success(file, metadata)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (tooLarge: GifTooLargeException) {
                lastDetail = tooLarge.message
            } catch (throwable: Throwable) {
                if (throwable is CancellationException) throw throwable
                Log.e(TAG, "Could not export the edit GIF", throwable)
                return EditGifExportResult.Failure(EditExportFailure.Gif, throwable.message)
            } finally {
                if (!keep) {
                    withContext(NonCancellable + Dispatchers.IO) { file.delete() }
                }
            }
        }
        return EditGifExportResult.Failure(EditExportFailure.TooLarge, lastDetail)
    }

    private suspend fun writeBaseImage(baseImage: Bitmap): File {
        val file = EditExportFiles.createTempFile(context, "png")
        try {
            withContext(Dispatchers.IO) {
                file.outputStream().use { stream ->
                    if (!baseImage.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        throw IOException("Could not write the edit frame")
                    }
                }
            }
            return file
        } catch (throwable: Throwable) {
            file.delete()
            throw throwable
        }
    }

    private suspend fun prepareAudio(
        uri: Uri,
        startMs: Long,
        durationMs: Long,
    ): PreparedAudio {
        val start = startMs.coerceAtLeast(0L)
        val range = AudioClipRange(start, start + durationMs)
        if (!range.isValid) return PreparedAudio(null, range)
        val inspection =
            try {
                audioClipExporter.inspect(uri)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                Log.w(TAG, "Could not inspect the song audio", throwable)
                null
            }
        val format = inspection?.format
        if (format != null) {
            val file = EditExportFiles.createTempFile(context, format.extension)
            val result =
                try {
                    audioClipExporter.exportToFile(uri, range, file, format)
                } catch (cancellation: CancellationException) {
                    file.delete()
                    throw cancellation
                } catch (throwable: Throwable) {
                    Log.w(TAG, "Could not trim the song audio", throwable)
                    null
                }
            if (result is AudioClipExportResult.Success && file.length() > 0L) {
                return PreparedAudio(file, range)
            }
            file.delete()
        }
        return PreparedAudio(null, range)
    }

    private fun buildComposition(
        request: EditVideoRequest,
        width: Int,
        height: Int,
        durationMs: Long,
        baseFile: File,
        audio: PreparedAudio?,
        onProgress: (Int) -> Unit,
        overlayBitmaps: MutableList<Bitmap>,
    ): Composition {
        val totalFrames = expectedFrames(durationMs, request.frameRate)
        val videoEffects = ArrayList<Effect>()
        val overlays = ArrayList<TextureOverlay>()
        if (request.songVideoFile != null) {
            videoEffects.add(
                Presentation.createForWidthAndHeight(
                    width,
                    height,
                    Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP,
                ),
            )
        }
        when {
            request.paintOverlay != null -> {
                val overlayBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                overlayBitmaps.add(overlayBitmap)
                overlays.add(
                    AnimatedCardOverlay(
                        bitmap = overlayBitmap,
                        paint = request.paintOverlay,
                        totalFrames = totalFrames,
                        onProgress = onProgress,
                    ),
                )
            }

            request.staticOverlay != null -> {
                overlays.add(BitmapOverlay.createStaticBitmapOverlay(request.staticOverlay))
                overlays.add(FrameCounterOverlay(totalFrames, onProgress))
            }

            else -> {
                overlays.add(FrameCounterOverlay(totalFrames, onProgress))
            }
        }
        videoEffects.add(OverlayEffect(overlays))
        val videoEffectsBundle = Effects(emptyList(), videoEffects)
        val hasAudio = audio != null && (audio.file != null || request.audioUri != null)

        val videoItem =
            if (request.songVideoFile != null) {
                val builder =
                    MediaItem
                        .Builder()
                        .setUri(Uri.fromFile(request.songVideoFile))
                if (!hasAudio) {
                    builder.setClippingConfiguration(
                        MediaItem.ClippingConfiguration
                            .Builder()
                            .setEndPositionMs(durationMs)
                            .build(),
                    )
                }
                EditedMediaItem
                    .Builder(builder.build())
                    .setRemoveAudio(true)
                    .setEffects(videoEffectsBundle)
                    .build()
            } else {
                EditedMediaItem
                    .Builder(
                        MediaItem
                            .Builder()
                            .setUri(Uri.fromFile(baseFile))
                            .setMimeType(MimeTypes.IMAGE_PNG)
                            // Transformer selects ImageAssetLoader only when the image duration is
                            // on the MediaItem; the EditedMediaItem duration below drives its frames.
                            .setImageDurationMs(durationMs)
                            .build(),
                    ).setDurationUs(durationMs * 1000L)
                    .setFrameRate(request.frameRate)
                    .setEffects(videoEffectsBundle)
                    .build()
            }

        val videoSequence =
            EditedMediaItemSequence
                .withVideoFrom(listOf(videoItem))
                .buildUpon()
                .apply {
                    if (request.songVideoFile != null && hasAudio) {
                        setIsLooping(true)
                    }
                }.build()

        val audioItem =
            audio?.let { prepared ->
                val source =
                    prepared.file?.let { Uri.fromFile(it) }
                        ?: request.audioUri
                if (source == null) return@let null
                val mediaBuilder = MediaItem.Builder().setUri(source)
                if (prepared.file == null) {
                    mediaBuilder.setClippingConfiguration(
                        MediaItem.ClippingConfiguration
                            .Builder()
                            .setStartPositionMs(prepared.range.startMs)
                            .setEndPositionMs(prepared.range.endMs)
                            .build(),
                    )
                }
                val sonic =
                    SonicAudioProcessor().apply {
                        setOutputSampleRateHz(EditExportLimits.AAC_SAMPLE_RATE)
                    }
                EditedMediaItem
                    .Builder(mediaBuilder.build())
                    .setRemoveVideo(true)
                    .setEffects(Effects(listOf(sonic), emptyList()))
                    .build()
            }

        val compositionBuilder =
            if (audioItem != null) {
                Composition.Builder(videoSequence, EditedMediaItemSequence.withAudioFrom(listOf(audioItem)))
            } else {
                Composition.Builder(videoSequence)
            }
        compositionBuilder.setTransmuxVideo(false)
        compositionBuilder.setTransmuxAudio(false)
        return compositionBuilder.build()
    }

    private suspend fun runTransformer(
        composition: Composition,
        outputFile: File,
        width: Int,
        height: Int,
    ): Unit =
        withContext(Dispatchers.Main.immediate) {
            val transformer =
                Transformer
                    .Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .setEncoderFactory(
                        DefaultEncoderFactory
                            .Builder(context)
                            .setRequestedVideoEncoderSettings(
                                VideoEncoderSettings
                                    .Builder()
                                    .setBitrate(videoBitrate(width, height))
                                    .setiFrameIntervalSeconds(1f)
                                    .build(),
                            ).setRequestedAudioEncoderSettings(
                                AudioEncoderSettings
                                    .Builder()
                                    .setBitrate(EditExportLimits.AAC_BITRATE)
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
                                continuation.resumeWith(Result.success(Unit))
                            }
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException,
                        ) {
                            transformer.removeListener(this)
                            if (continuation.isActive) {
                                continuation.resumeWith(Result.failure(exportException))
                            }
                        }
                    },
                )
                runCatching { transformer.start(composition, outputFile.absolutePath) }
                    .onFailure { error ->
                        transformer.removeAllListeners()
                        if (continuation.isActive) {
                            continuation.resumeWith(Result.failure(error))
                        }
                    }
            }
        }

    private suspend fun encodeGif(
        file: File,
        attempt: GifAttempt,
        aspectRatio: Float,
        durationMs: Long,
        paint: (Bitmap, Long) -> Unit,
        animated: Boolean,
        onProgress: (Int) -> Unit,
    ): EditGifMetadata =
        withContext(Dispatchers.Default) {
            val width = attempt.width
            val height = (width / aspectRatio).roundToInt().coerceAtLeast(1)
            val frameIntervalMs = (1000f / attempt.frameRate).roundToInt().coerceAtLeast(1)
            val delayCentiseconds = (100f / attempt.frameRate).roundToInt().coerceAtLeast(2)
            val maxFrames = (EditExportLimits.MAX_GIF_MS / (delayCentiseconds * 10L)).toInt().coerceAtLeast(1)
            val frameCount =
                ceil(durationMs.toDouble() / frameIntervalMs).toInt().coerceAtLeast(1).coerceAtMost(maxFrames)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(width * height)
            try {
                FileOutputStream(file).use { stream ->
                    val encoder =
                        GifEncoder(
                            output = BufferedOutputStream(stream),
                            width = width,
                            height = height,
                            maxBytes = EditExportLimits.MAX_GIF_BYTES,
                        )
                    encoder.start()
                    if (!animated) {
                        paint(bitmap, 0L)
                        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
                    }
                    for (index in 0 until frameCount) {
                        coroutineContext.ensureActive()
                        if (animated) {
                            paint(bitmap, index.toLong() * frameIntervalMs)
                            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
                        }
                        encoder.writeFrame(pixels, delayCentiseconds)
                        onProgress(((index + 1) * 100 / frameCount).coerceIn(1, 100))
                    }
                    encoder.finish()
                    return@withContext EditGifMetadata(
                        width = width,
                        height = height,
                        frameCount = encoder.framesWritten,
                        durationMs = encoder.framesWritten.toLong() * delayCentiseconds * 10L,
                        bytes = file.length(),
                    )
                }
            } finally {
                bitmap.recycle()
            }
        }

    private fun gifAttempts(durationMs: Long): List<GifAttempt> {
        val baseWidth =
            when {
                durationMs <= 2_000L -> 480
                durationMs <= 4_000L -> 420
                durationMs <= 6_000L -> 360
                durationMs <= 8_000L -> 320
                else -> 280
            }
        val widths =
            listOf(
                baseWidth,
                baseWidth * 4 / 5,
                baseWidth * 2 / 3,
                baseWidth / 2,
                baseWidth * 2 / 5,
                160,
                120,
            ).filter { it >= 120 }
                .distinct()
                .sortedDescending()
        return widths.map { width ->
            GifAttempt(
                width = width,
                frameRate =
                    when {
                        width >= 300 -> 10
                        width >= 200 -> 8
                        else -> 6
                    },
            )
        }
    }

    private suspend fun readVideoMetadata(file: File): EditVideoMetadata? =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            val extractor = MediaExtractor()
            try {
                retriever.setDataSource(file.absolutePath)
                extractor.setDataSource(file.absolutePath)
                var videoMime: String? = null
                var audioMime: String? = null
                var sampleRate = 0
                var channels = 0
                for (index in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(index)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("video/")) {
                        videoMime = mime
                    } else if (mime.startsWith("audio/")) {
                        audioMime = mime
                        if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                }
                if (videoMime == null) return@withContext null
                val duration =
                    retriever
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()
                        ?: 0L
                val width =
                    retriever
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                        ?.toIntOrNull()
                        ?: 0
                val height =
                    retriever
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                        ?.toIntOrNull()
                        ?: 0
                val rotation =
                    retriever
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                        ?.toIntOrNull()
                        ?: 0
                EditVideoMetadata(
                    durationMs = duration,
                    width = width,
                    height = height,
                    rotationDegrees = rotation,
                    videoMimeType = videoMime,
                    audioMimeType = audioMime,
                    audioSampleRate = sampleRate,
                    audioChannelCount = channels,
                    bytes = file.length(),
                )
            } catch (throwable: Throwable) {
                Log.e(TAG, "Could not read the exported video metadata", throwable)
                null
            } finally {
                runCatching { extractor.release() }
                runCatching { retriever.release() }
            }
        }

    private fun validateMetadata(
        metadata: EditVideoMetadata,
        withAudio: Boolean,
        width: Int,
        height: Int,
        durationMs: Long,
        expectExactDuration: Boolean,
    ): EditVideoExportResult.Failure? {
        if (metadata.bytes <= 0L) {
            return EditVideoExportResult.Failure(EditExportFailure.Video, "Empty output")
        }
        if (metadata.videoMimeType != MimeTypes.VIDEO_H264) {
            return EditVideoExportResult.Failure(
                EditExportFailure.Video,
                "Unexpected video codec ${metadata.videoMimeType}",
            )
        }
        if (expectExactDuration && !matchesRequestedSize(metadata, width, height)) {
            return EditVideoExportResult.Failure(
                EditExportFailure.Video,
                "Unexpected size ${metadata.width}x${metadata.height} " +
                    "(${metadata.rotationDegrees} degrees)",
            )
        }
        if (!matchesRequestedSize(metadata, width, height)) {
            Log.w(
                TAG,
                "The exported video is ${metadata.width}x${metadata.height} " +
                    "(${metadata.rotationDegrees} degrees, requested ${width}x$height)",
            )
        }
        if (expectExactDuration && kotlin.math.abs(metadata.durationMs - durationMs) > DURATION_TOLERANCE_MS) {
            return EditVideoExportResult.Failure(
                EditExportFailure.Video,
                "Unexpected duration ${metadata.durationMs} ms",
            )
        }
        if (withAudio) {
            if (metadata.audioMimeType == null) {
                return EditVideoExportResult.Failure(EditExportFailure.Audio, "No audio track")
            }
            if (metadata.audioMimeType != MimeTypes.AUDIO_AAC) {
                return EditVideoExportResult.Failure(
                    EditExportFailure.Audio,
                    "Unexpected audio codec ${metadata.audioMimeType}",
                )
            }
            if (metadata.audioSampleRate != EditExportLimits.AAC_SAMPLE_RATE) {
                Log.w(TAG, "The AAC encoder produced ${metadata.audioSampleRate} Hz instead of 48 kHz")
            }
        } else if (metadata.audioMimeType != null) {
            return EditVideoExportResult.Failure(EditExportFailure.Video, "Unexpected audio track")
        }
        return null
    }

    /**
     * Encoders may satisfy a portrait request with a landscape stream plus a 90/270 degree
     * rotation matrix. [EditVideoMetadata.width]/[height] are then the coded size, so the same
     * requested output can be reported in either orientation.
     */
    private fun matchesRequestedSize(
        metadata: EditVideoMetadata,
        width: Int,
        height: Int,
    ): Boolean =
        (metadata.width == width && metadata.height == height) ||
            (metadata.width == height && metadata.height == width)

    private fun failureFor(throwable: Throwable): EditExportFailure =
        when (throwable) {
            is ExportException -> {
                when (throwable.errorCode) {
                    ExportException.ERROR_CODE_AUDIO_PROCESSING_FAILED,
                    ExportException.ERROR_CODE_DECODING_FAILED,
                    -> EditExportFailure.Audio

                    ExportException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                    ExportException.ERROR_CODE_ENCODER_INIT_FAILED,
                    ExportException.ERROR_CODE_ENCODING_FORMAT_UNSUPPORTED,
                    -> EditExportFailure.Unsupported

                    else -> EditExportFailure.Video
                }
            }

            is IOException -> {
                EditExportFailure.Io
            }

            else -> {
                EditExportFailure.Video
            }
        }

    private fun expectedFrames(
        durationMs: Long,
        frameRate: Int,
    ): Int = ceil(durationMs.toDouble() * frameRate.coerceAtLeast(1) / 1000.0).toInt().coerceAtLeast(1)

    private fun videoBitrate(
        width: Int,
        height: Int,
    ): Int =
        (width.toDouble() * height * EditExportLimits.VIDEO_FRAME_RATE * EditExportLimits.VIDEO_BITS_PER_PIXEL_FRAME)
            .roundToInt()
            .coerceIn(4_000_000, 16_000_000)

    private data class PreparedAudio(
        val file: File?,
        val range: AudioClipRange,
    )

    private data class GifAttempt(
        val width: Int,
        val frameRate: Int,
    )

    /**
     * A full-frame overlay repainted for every output frame. Uploading the texture explicitly
     * avoids relying on the bitmap generation id, which canvas draws do not update reliably.
     */
    private class AnimatedCardOverlay(
        private val bitmap: Bitmap,
        private val paint: (Bitmap, Long) -> Unit,
        private val totalFrames: Int,
        private val onProgress: (Int) -> Unit,
    ) : TextureOverlay() {
        private var textureId = C.INDEX_UNSET
        private var frames = 0
        private var lastProgress = -1

        override fun getTextureId(presentationTimeUs: Long): Int {
            paint(bitmap, presentationTimeUs / 1000L)
            if (textureId == C.INDEX_UNSET) {
                textureId = createTexture()
            }
            try {
                GlUtil.setTexture(textureId, bitmap)
            } catch (exception: GlUtil.GlException) {
                throw VideoFrameProcessingException(exception)
            }
            reportFrame()
            return textureId
        }

        override fun getTextureSize(presentationTimeUs: Long): Size = Size(bitmap.width, bitmap.height)

        override fun getVertexTransformation(presentationTimeUs: Long): FloatArray = FLIP_VERTICALLY_MATRIX

        override fun release() {
            if (textureId != C.INDEX_UNSET) {
                runCatching { GlUtil.deleteTexture(textureId) }
                textureId = C.INDEX_UNSET
            }
            bitmap.recycle()
        }

        private fun createTexture(): Int =
            try {
                GlUtil.generateTexture()
            } catch (exception: GlUtil.GlException) {
                throw VideoFrameProcessingException(exception)
            }

        private fun reportFrame() {
            frames++
            val progress = ((frames * 100) / totalFrames).coerceAtMost(99)
            if (progress != lastProgress) {
                lastProgress = progress
                onProgress(progress)
            }
        }
    }

    /**
     * A fully transparent two-pixel overlay that only reports encoded frames, so still templates
     * and song-video exports also show progress without polling Transformer.
     */
    private class FrameCounterOverlay(
        private val totalFrames: Int,
        private val onProgress: (Int) -> Unit,
    ) : TextureOverlay() {
        private val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        private var textureId = C.INDEX_UNSET
        private var uploaded = false
        private var frames = 0
        private var lastProgress = -1

        override fun getTextureId(presentationTimeUs: Long): Int {
            if (textureId == C.INDEX_UNSET) {
                textureId = createTexture()
            }
            if (!uploaded) {
                try {
                    GlUtil.setTexture(textureId, bitmap)
                } catch (exception: GlUtil.GlException) {
                    throw VideoFrameProcessingException(exception)
                }
                uploaded = true
            }
            frames++
            val progress = ((frames * 100) / totalFrames).coerceAtMost(99)
            if (progress != lastProgress) {
                lastProgress = progress
                onProgress(progress)
            }
            return textureId
        }

        override fun getTextureSize(presentationTimeUs: Long): Size = Size(bitmap.width, bitmap.height)

        override fun getVertexTransformation(presentationTimeUs: Long): FloatArray = FLIP_VERTICALLY_MATRIX

        override fun release() {
            if (textureId != C.INDEX_UNSET) {
                runCatching { GlUtil.deleteTexture(textureId) }
                textureId = C.INDEX_UNSET
            }
            bitmap.recycle()
        }

        private fun createTexture(): Int =
            try {
                GlUtil.generateTexture()
            } catch (exception: GlUtil.GlException) {
                throw VideoFrameProcessingException(exception)
            }
    }

    private companion object {
        const val TAG = "EditMediaExporter"
        const val VIDEO_EXTENSION = "mp4"
        const val GIF_EXTENSION = "gif"
        const val DURATION_TOLERANCE_MS = 1_500L
    }
}

/** Android bitmaps are top-left origin; GL textures are bottom-left, so overlays flip vertically. */
private val FLIP_VERTICALLY_MATRIX: FloatArray = createFlipVerticallyMatrix()

@OptIn(UnstableApi::class)
private fun createFlipVerticallyMatrix(): FloatArray =
    GlUtil.create4x4IdentityMatrix().also { matrix ->
        Matrix.scaleM(matrix, 0, 1f, -1f, 1f)
    }
