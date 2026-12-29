/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.data.download

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import com.ssilencce.encoder.lame.LameEncoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * Real [Mp3Transcoder] for the github/fdroid flavors (run 12): decodes the
 * downloaded m4a/opus/webm stream with MediaExtractor + MediaCodec to PCM,
 * converts every chunk to stereo PCM16 and streams it through the local
 * LAME encoder ([LameEncoder], 128 kbps CBR). LAME resamples internally to
 * the 44.1 kHz output rate, so decoded samples are fed at their own rate.
 *
 * Streaming rules: input is read and output is written in bounded chunks on
 * [Dispatchers.IO]; nothing buffers a whole file in memory. On any failure
 * (including coroutine cancellation) the partial output file is deleted and
 * false is returned — cancellation is then rethrown to stay a well-behaved
 * coroutine. Progress is derived from decoded presentation timestamps
 * against the track duration when known, throttled to 1% steps, and always
 * ends at 1f on success. [onProgress] is invoked on the IO dispatcher.
 */
class LameMp3Transcoder : Mp3Transcoder {
    override suspend fun transcode(
        input: File,
        output: File,
        onProgress: (Float) -> Unit,
    ): Boolean {
        if (!LameEncoder.isAvailable()) {
            return false
        }
        if (!input.isFile || input.length() == 0L) {
            return false
        }
        if (samePath(input, output)) {
            return false
        }
        return withContext(Dispatchers.IO) {
            transcodeBlocking(input, output, onProgress)
        }
    }

    private class AudioParams(
        val sampleRate: Int,
        val channels: Int,
        val encoding: Int,
    )

    private suspend fun transcodeBlocking(
        input: File,
        output: File,
        onProgress: (Float) -> Unit,
    ): Boolean {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val encoder = LameEncoder()
        var stream: BufferedOutputStream? = null
        var outputOpened = false
        var encoderReady = false
        var success = false

        // Stereo PCM16 staging buffer, fed to LAME in fixed-size chunks.
        val chunk = ShortArray(CHUNK_FRAMES * 2)
        var chunkFrames = 0
        var totalFrames = 0L

        try {
            extractor.setDataSource(input.absolutePath)
            val trackIndex =
                (0 until extractor.trackCount).firstOrNull { index ->
                    extractor
                        .getTrackFormat(index)
                        .getString(MediaFormat.KEY_MIME)
                        ?.startsWith("audio/") == true
                } ?: return false
            val trackFormat = extractor.getTrackFormat(trackIndex)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: return false
            val durationUs =
                if (trackFormat.containsKey(MediaFormat.KEY_DURATION)) {
                    trackFormat.getLong(MediaFormat.KEY_DURATION)
                } else {
                    -1L
                }

            extractor.selectTrack(trackIndex)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(trackFormat, null, null, 0)
            codec.start()

            var params: AudioParams? = null

            fun ensureEncoder(): Boolean {
                if (encoderReady) {
                    return true
                }
                // Prefer the decoder's output format (it may correct the
                // track format); fall back to the track format.
                val source = runCatching { codec?.outputFormat }.getOrNull() ?: trackFormat
                val resolved = readParams(source)
                params = resolved
                if (resolved == null) {
                    return false
                }
                // Always encode stereo: mono is duplicated and multichannel
                // is reduced to its first two channels during conversion.
                encoderReady = encoder.init(resolved.sampleRate, STEREO_CHANNELS)
                return encoderReady
            }

            output.absoluteFile.parentFile?.mkdirs()
            stream = BufferedOutputStream(FileOutputStream(output), STREAM_BUFFER_BYTES)
            outputOpened = true

            suspend fun feedChunk(frames: Int): Boolean {
                if (frames == 0) {
                    return true
                }
                currentCoroutineContext().ensureActive()
                val bytes = encoder.encode(chunk, frames) ?: return false
                if (bytes.isNotEmpty()) {
                    stream?.write(bytes)
                }
                totalFrames += frames
                return true
            }

            val bufferInfo = MediaCodec.BufferInfo()
            var inputEos = false
            var outputEos = false
            var lastProgress = -1f

            while (!outputEos) {
                currentCoroutineContext().ensureActive()

                if (!inputEos) {
                    val inIndex = codec.dequeueInputBuffer(DEQUEUE_TIMEOUT_US)
                    if (inIndex >= 0) {
                        val inBuffer = codec.getInputBuffer(inIndex)
                        val size =
                            if (inBuffer != null) {
                                extractor.readSampleData(inBuffer, 0)
                            } else {
                                -1
                            }
                        if (size < 0) {
                            codec.queueInputBuffer(
                                inIndex,
                                0,
                                0,
                                0,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                            )
                            inputEos = true
                        } else {
                            codec.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                when (val outIndex = codec.dequeueOutputBuffer(bufferInfo, DEQUEUE_TIMEOUT_US)) {
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        // New output format: refresh parameters only before
                        // the encoder has consumed anything.
                        if (!encoderReady) {
                            params = runCatching { readParams(codec.outputFormat) }.getOrNull()
                        }
                    }

                    MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        Unit
                    }

                    else -> {
                        if (outIndex >= 0) {
                            val outBuffer = codec.getOutputBuffer(outIndex)
                            if (bufferInfo.size > 0 && outBuffer != null && ensureEncoder()) {
                                val active = params ?: return false
                                chunkFrames =
                                    convertInto(
                                        buffer = outBuffer,
                                        info = bufferInfo,
                                        params = active,
                                        chunk = chunk,
                                        initialFrames = chunkFrames,
                                        onFull = { fullFrames -> feedChunk(fullFrames) },
                                    )
                                if (chunkFrames < 0) {
                                    return false
                                }
                            }
                            codec.releaseOutputBuffer(outIndex, false)
                            if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                                outputEos = true
                            }
                            if (durationUs > 0) {
                                val progress =
                                    bufferInfo.presentationTimeUs
                                        .coerceIn(0, durationUs)
                                        .toFloat() / durationUs
                                if (progress - lastProgress >= PROGRESS_STEP) {
                                    lastProgress = progress
                                    onProgress(progress)
                                }
                            }
                        }
                    }
                }
            }

            if (!encoderReady && !ensureEncoder()) {
                return false
            }
            if (chunkFrames > 0 && !feedChunk(chunkFrames)) {
                return false
            }
            chunkFrames = 0
            if (totalFrames == 0L) {
                return false
            }
            val tail = encoder.flush() ?: return false
            if (tail.isNotEmpty()) {
                stream?.write(tail)
            }
            stream?.flush()
            success = true
            onProgress(1f)
            return true
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Exception) {
            Log.w(TAG, "MP3 transcoding failed", failure)
            return false
        } finally {
            runCatching { stream?.close() }
            runCatching { encoder.close() }
            runCatching {
                codec?.stop()
                codec?.release()
            }
            runCatching { extractor.release() }
            if (!success && outputOpened) {
                runCatching { output.delete() }
            }
        }
    }

    /**
     * Converts one decoded buffer into the stereo [chunk] staging buffer,
     * invoking [onFull] each time the staging buffer fills so the caller can
     * encode it and reuse it. Returns the staging fill level after this
     * buffer (0..[CHUNK_FRAMES]-1), or -1 on failure.
     */
    private suspend fun convertInto(
        buffer: ByteBuffer,
        info: MediaCodec.BufferInfo,
        params: AudioParams,
        chunk: ShortArray,
        initialFrames: Int,
        onFull: suspend (Int) -> Boolean,
    ): Int {
        val isFloat = params.encoding == AudioFormat.ENCODING_PCM_FLOAT
        val frameBytes = (if (isFloat) 4 else 2) * params.channels
        val sourceFrames = if (frameBytes > 0) info.size / frameBytes else 0
        if (sourceFrames == 0) {
            return initialFrames
        }
        val view = buffer.duplicate().order(ByteOrder.nativeOrder())
        view.position(info.offset)
        val shorts = if (isFloat) null else view.asShortBuffer()
        val floats = if (isFloat) view.asFloatBuffer() else null

        fun sample16(
            frame: Int,
            channel: Int,
        ): Int =
            if (isFloat) {
                floatToPcm16(floats!!.get(frame * params.channels + channel))
            } else {
                shorts!!.get(frame * params.channels + channel).toInt()
            }

        var frames = initialFrames
        var sourceFrame = 0
        while (sourceFrame < sourceFrames) {
            val count = minOf(CHUNK_FRAMES - frames, sourceFrames - sourceFrame)
            if (count <= 0) {
                return -1
            }
            for (i in 0 until count) {
                val frame = sourceFrame + i
                val left = sample16(frame, 0)
                val right = if (params.channels == 1) left else sample16(frame, 1)
                val outIndex = (frames + i) * 2
                chunk[outIndex] = left.toShort()
                chunk[outIndex + 1] = right.toShort()
            }
            sourceFrame += count
            frames += count
            if (frames == CHUNK_FRAMES) {
                if (!onFull(frames)) {
                    return -1
                }
                frames = 0
            }
        }
        return frames
    }

    private fun floatToPcm16(value: Float): Int = (value * 32767f).roundToInt().coerceIn(SHORT_MIN, SHORT_MAX)

    private fun readParams(format: MediaFormat?): AudioParams? {
        if (format == null) {
            return null
        }
        val sampleRate =
            if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                UNSET
            }
        val channels =
            if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                UNSET
            }
        val encoding =
            if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                format.getInteger(MediaFormat.KEY_PCM_ENCODING)
            } else {
                AudioFormat.ENCODING_PCM_16BIT
            }
        if (sampleRate <= 0 || channels <= 0) {
            return null
        }
        if (encoding != AudioFormat.ENCODING_PCM_16BIT &&
            encoding != AudioFormat.ENCODING_PCM_FLOAT
        ) {
            return null
        }
        return AudioParams(sampleRate, channels, encoding)
    }

    private fun samePath(
        first: File,
        second: File,
    ): Boolean =
        runCatching { first.canonicalFile == second.canonicalFile }
            .getOrDefault(first.absolutePath == second.absolutePath)

    private companion object {
        const val TAG = "LameMp3Transcoder"
        const val CHUNK_FRAMES = 8192
        const val STEREO_CHANNELS = 2
        const val DEQUEUE_TIMEOUT_US = 10_000L
        const val STREAM_BUFFER_BYTES = 64 * 1024
        const val PROGRESS_STEP = 0.01f
        const val SHORT_MIN = -32768
        const val SHORT_MAX = 32767
        const val UNSET = -1
    }
}
