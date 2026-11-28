package com.ssilencce.playback.cast

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Reader-side DSP stage for the live Cast WAV endpoint. It applies the same in-app equalizer chain
 * and playback tempo that the local player applies, so the receiver hears the same mix.
 *
 * The stage runs on the HTTP writer thread of one receiver connection. Its input is the 16-bit
 * little-endian PCM produced by [CastPcmTapAudioProcessor], which is captured before Media3's own
 * Sonic processor (the tap is in the audio-sink chain, Sonic runs after it).
 */
@OptIn(UnstableApi::class)
internal class CastStreamAudioProcessor {
    private var sampleRate = 0
    private var channelCount = 0
    private var softwareEq: CastStreamSoftwareEq? = null

    private val sonic = SonicAudioProcessor()
    private var sonicConfigured = false
    private var sonicSpeed = Float.NaN
    private var sonicPitch = Float.NaN
    private var sonicInput = ByteBuffer.allocate(0).order(ByteOrder.LITTLE_ENDIAN)
    private var sonicOutput = ByteArray(INITIAL_OUTPUT_BYTES)

    var output: ByteArray = EMPTY
        private set

    var outputLength: Int = 0
        private set

    fun configure(format: PcmAudioFormat) {
        if (format.sampleRate == sampleRate && format.channelCount == channelCount) return
        sampleRate = format.sampleRate.coerceAtLeast(0)
        channelCount = format.channelCount.coerceAtLeast(0)
        softwareEq =
            if (sampleRate > 0 && channelCount in 1..MAX_CHANNELS) {
                CastStreamSoftwareEq(sampleRate, channelCount)
            } else {
                null
            }
        resetSonic()
    }

    fun reset() {
        softwareEq?.reset()
        resetSonic()
    }

    /**
     * Processes [length] bytes of 16-bit little-endian PCM from [input]. On return [output]
     * contains [outputLength] valid bytes, which the caller must consume before the next call.
     */
    fun process(
        input: ByteArray,
        length: Int,
    ): Int {
        outputLength = 0
        if (length <= 0) return 0
        softwareEq?.process(input, length)
        val tempo = CastStreamAudioEffectsState.tempo
        if (tempo.isNormal) {
            if (sonicConfigured) resetSonic()
            output = input
            outputLength = length
            return length
        }
        if (sampleRate <= 0 || channelCount <= 0 || !prepareSonic(tempo)) {
            output = input
            outputLength = length
            return length
        }
        if (sonicInput.capacity() < length) {
            sonicInput = ByteBuffer.allocate(length).order(ByteOrder.LITTLE_ENDIAN)
        }
        sonicInput.clear()
        sonicInput.put(input, 0, length)
        sonicInput.flip()
        sonic.queueInput(sonicInput)
        val produced = drainSonic()
        output = sonicOutput
        outputLength = produced
        return produced
    }

    /** Flushes the tempo stage tail after the item ends. */
    fun finish(): Int {
        outputLength = 0
        if (!sonicConfigured) return 0
        return try {
            sonic.queueEndOfStream()
            val produced = drainSonic()
            output = sonicOutput
            outputLength = produced
            produced
        } catch (e: Exception) {
            0
        }
    }

    private fun prepareSonic(tempo: CastStreamTempo): Boolean =
        try {
            if (!sonicConfigured) {
                sonic.configure(AudioProcessor.AudioFormat(sampleRate, channelCount, C.ENCODING_PCM_16BIT))
                sonicConfigured = true
                sonicSpeed = Float.NaN
                sonicPitch = Float.NaN
            }
            if (tempo.speed != sonicSpeed || tempo.pitch != sonicPitch) {
                sonic.setSpeed(tempo.speed)
                sonic.setPitch(tempo.pitch)
                sonic.flush(AudioProcessor.StreamMetadata.DEFAULT)
                sonicSpeed = tempo.speed
                sonicPitch = tempo.pitch
            }
            true
        } catch (e: Exception) {
            resetSonic()
            false
        }

    private fun drainSonic(): Int {
        var written = 0
        while (true) {
            val chunk = sonic.getOutput()
            val available = chunk.remaining()
            if (available <= 0) break
            ensureSonicOutput(written + available)
            chunk.get(sonicOutput, written, available)
            written += available
        }
        return written
    }

    private fun ensureSonicOutput(needed: Int) {
        if (sonicOutput.size >= needed) return
        sonicOutput = sonicOutput.copyOf(maxOf(needed, sonicOutput.size * 2))
    }

    private fun resetSonic() {
        sonic.reset()
        sonicConfigured = false
        sonicSpeed = Float.NaN
        sonicPitch = Float.NaN
        outputLength = 0
    }

    private companion object {
        val EMPTY = ByteArray(0)
        const val INITIAL_OUTPUT_BYTES = 32 * 1024
        const val MAX_CHANNELS = 16
    }
}
