package com.ssilencce.playback.cast

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * Transparent audio processor that copies the PCM reaching the audio sink into
 * [CastDecodeRegistry] so it can be streamed to a Cast receiver. It sits after the balance,
 * mono and ReplayGain processors and before [CastSinkMuteAudioProcessor].
 *
 * Capturing is disabled unless a Cast mirror explicitly turns it on, so local playback keeps its
 * previous behavior (one volatile read per buffer).
 */
@OptIn(UnstableApi::class)
class CastPcmTapAudioProcessor : BaseAudioProcessor() {
    private var scratch = ByteArray(INITIAL_SCRATCH_SIZE)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat = inputAudioFormat

    override fun onFlush() = CastDecodeRegistry.onSinkFlush()

    override fun onReset() = CastDecodeRegistry.onSinkFlush()

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return
        val output = replaceOutputBuffer(remaining)
        if (CastDecodeRegistry.isCapturing) {
            capture(inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN))
        }
        output.put(inputBuffer)
        output.flip()
    }

    private fun capture(input: ByteBuffer) {
        val format = inputAudioFormat
        if (format.channelCount <= 0 || format.sampleRate <= 0) return
        val pcmFormat = PcmAudioFormat(sampleRate = format.sampleRate, channelCount = format.channelCount)
        when (format.encoding) {
            C.ENCODING_PCM_16BIT -> {
                val length = input.remaining() / PcmAudioFormat.BYTES_PER_SAMPLE * PcmAudioFormat.BYTES_PER_SAMPLE
                if (length <= 0) return
                ensureScratch(length)
                input.get(scratch, 0, length)
                CastDecodeRegistry.offer(pcmFormat, scratch, length)
            }

            C.ENCODING_PCM_24BIT -> {
                val sampleCount = input.remaining() / 3
                if (sampleCount <= 0) return
                val length = sampleCount * PcmAudioFormat.BYTES_PER_SAMPLE
                ensureScratch(length)
                var written = 0
                var samples = sampleCount
                while (samples > 0) {
                    val low = input.get().toInt() and 0xFF
                    val mid = input.get().toInt() and 0xFF
                    val high = input.get().toInt()
                    val sample = (high shl 8) or mid
                    scratch[written++] = sample.toByte()
                    scratch[written++] = (sample shr 8).toByte()
                    samples--
                }
                CastDecodeRegistry.offer(pcmFormat, scratch, length)
            }

            C.ENCODING_PCM_32BIT -> {
                val sampleCount = input.remaining() / 4
                if (sampleCount <= 0) return
                val length = sampleCount * PcmAudioFormat.BYTES_PER_SAMPLE
                ensureScratch(length)
                var written = 0
                var samples = sampleCount
                while (samples > 0) {
                    input.get()
                    input.get()
                    val low = input.get().toInt() and 0xFF
                    val high = input.get().toInt()
                    val sample = (high shl 8) or low
                    scratch[written++] = sample.toByte()
                    scratch[written++] = (sample shr 8).toByte()
                    samples--
                }
                CastDecodeRegistry.offer(pcmFormat, scratch, length)
            }

            C.ENCODING_PCM_FLOAT -> {
                val sampleCount = input.remaining() / 4
                if (sampleCount <= 0) return
                val length = sampleCount * PcmAudioFormat.BYTES_PER_SAMPLE
                ensureScratch(length)
                var written = 0
                var samples = sampleCount
                while (samples > 0) {
                    val sample = (input.float.coerceIn(-1f, 1f) * Short.MAX_VALUE).roundToInt()
                    scratch[written++] = sample.toByte()
                    scratch[written++] = (sample shr 8).toByte()
                    samples--
                }
                CastDecodeRegistry.offer(pcmFormat, scratch, length)
            }
        }
    }

    private fun ensureScratch(size: Int) {
        if (scratch.size < size) {
            scratch = ByteArray(size)
        }
    }

    private companion object {
        const val INITIAL_SCRATCH_SIZE = 16 * 1024
    }
}

/**
 * Sink-side mute used while the decoded PCM is being cast. The tap runs before this processor, so
 * the receiver keeps getting the real signal while the local output writes silence.
 */
@OptIn(UnstableApi::class)
class CastSinkMuteAudioProcessor : BaseAudioProcessor() {
    private val silence = ByteArray(SILENCE_BLOCK)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat = inputAudioFormat

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return
        val output = replaceOutputBuffer(remaining)
        if (CastDecodeRegistry.isCapturing) {
            var left = remaining
            while (left > 0) {
                val block = minOf(left, silence.size)
                output.put(silence, 0, block)
                left -= block
            }
            inputBuffer.position(inputBuffer.limit())
        } else {
            output.put(inputBuffer)
        }
        output.flip()
    }

    private companion object {
        const val SILENCE_BLOCK = 4 * 1024
    }
}
