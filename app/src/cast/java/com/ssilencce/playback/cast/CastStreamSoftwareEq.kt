package com.ssilencce.playback.cast

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Software mirror of the in-app equalizer chain for the Cast PCM stream.
 *
 * Platform [android.media.audiofx.AudioEffect]s are attached to the output AudioTrack, after the
 * sink tap that feeds the Cast stream. This stage reproduces the active in-app chain (graphic EQ
 * bands from the current engine layout, bass boost, virtualizer, loudness enhancer, compressor and
 * limiter) with biquad filters and linked dynamics. It runs on the HTTP writer thread only, never
 * on the audio thread, and updates live when the equalizer settings change.
 */
internal class CastStreamSoftwareEq(
    private val sampleRate: Int,
    private val channelCount: Int,
) {
    private val bands = ArrayList<Band>(MAX_BANDS)
    private val bass = BiquadSection(channelCount)
    private var bassTargetDb = 0.0
    private var bassCurrentDb = 0.0
    private var bassAppliedDb = Double.NaN
    private var virtualizerTarget = 0.0
    private var virtualizerCurrent = 0.0
    private var loudnessTargetDb = 0.0
    private var loudnessCurrentDb = 0.0
    private var appliedSettings: CastStreamEqSettings? = null
    private val compressor = Dynamics(limiter = false)
    private val limiter = Dynamics(limiter = true)
    private val frame = FloatArray(channelCount)
    private val activeSections = arrayOfNulls<BiquadSection>(MAX_BANDS + 1)

    fun reset() {
        bands.forEach { it.section.reset() }
        bass.reset()
        compressor.reset()
        limiter.reset()
    }

    /** Processes [length] bytes of 16-bit little-endian PCM in place. */
    fun process(
        data: ByteArray,
        length: Int,
    ): Boolean {
        val settings = CastStreamAudioEffectsState.eq
        if (settings !== appliedSettings) {
            apply(settings)
            appliedSettings = settings
        }
        val activeSectionCount = refreshCoefficients()
        val hasVirtualizer = channelCount == 2 && virtualizerCurrent > MIN_VIRTUALIZER_STRENGTH
        val hasLoudness = abs(loudnessCurrentDb) > MIN_GAIN_DB
        val hasCompressor = compressor.enabled
        val hasLimiter = limiter.enabled
        if (activeSectionCount == 0 && !hasVirtualizer && !hasLoudness && !hasCompressor && !hasLimiter) {
            return false
        }

        val frameCount = length / (channelCount * 2)
        if (frameCount <= 0) return false
        val loudnessGain = 10.0.pow(loudnessCurrentDb / 20.0).toFloat()
        val virtualizerSideGain = 1.0 + VIRTUALIZER_MAX_SIDE_GAIN * virtualizerCurrent
        val virtualizerMidGain = 1.0 - VIRTUALIZER_MID_ATTENUATION * virtualizerCurrent
        var byteIndex = 0
        repeat(frameCount) {
            val frameStart = byteIndex
            for (channel in 0 until channelCount) {
                frame[channel] = readSample(data, byteIndex) / SHORT_SCALE
                byteIndex += 2
            }
            for (index in 0 until activeSectionCount) {
                val section = activeSections[index] ?: continue
                for (channel in 0 until channelCount) {
                    frame[channel] = section.process(frame[channel].toDouble(), channel).toFloat()
                }
            }
            if (hasVirtualizer) {
                val mid = (frame[0] + frame[1]) * 0.5f * virtualizerMidGain.toFloat()
                val side = (frame[0] - frame[1]) * 0.5f * virtualizerSideGain.toFloat()
                frame[0] = mid + side
                frame[1] = mid - side
            }
            if (hasLoudness) {
                for (channel in 0 until channelCount) {
                    frame[channel] *= loudnessGain
                }
            }
            if (hasCompressor || hasLimiter) {
                var peak = 0.0
                for (channel in 0 until channelCount) {
                    peak = maxOf(peak, abs(frame[channel].toDouble()))
                }
                if (hasCompressor) {
                    val gain = compressor.process(peak).toFloat()
                    for (channel in 0 until channelCount) {
                        frame[channel] *= gain
                    }
                    peak *= gain
                }
                if (hasLimiter) {
                    val gain = limiter.process(peak).toFloat()
                    for (channel in 0 until channelCount) {
                        frame[channel] *= gain
                    }
                }
                for (channel in 0 until channelCount) {
                    frame[channel] = frame[channel].coerceIn(-1f, 1f)
                }
            }
            for (channel in 0 until channelCount) {
                writeSample(data, frameStart + channel * 2, frame[channel])
            }
        }
        return true
    }

    private fun apply(settings: CastStreamEqSettings) {
        val newBands = settings.bands
        val sameLayout =
            bands.size == newBands.size &&
                bands.indices.all { abs(bands[it].frequencyHz - newBands[it].frequencyHz) <= FREQUENCY_TOLERANCE_HZ }
        if (!sameLayout) {
            val frequencies = FloatArray(newBands.size) { newBands[it].frequencyHz }
            bands.clear()
            newBands.forEachIndexed { index, band ->
                val state =
                    Band(
                        frequencyHz = band.frequencyHz,
                        q = bandQ(frequencies, index),
                        section = BiquadSection(channelCount),
                    )
                state.targetGainDb = band.gainDb.toDouble().coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
                state.currentGainDb = state.targetGainDb
                bands += state
            }
            bass.reset()
        } else {
            newBands.forEachIndexed { index, band ->
                bands[index].targetGainDb = band.gainDb.toDouble().coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
            }
        }
        bassTargetDb = settings.bassBoostDb.toDouble().coerceIn(0.0, MAX_BASS_BOOST_DB)
        virtualizerTarget = settings.virtualizerStrength.toDouble().coerceIn(0.0, 1.0)
        loudnessTargetDb = settings.loudnessGainDb.toDouble().coerceIn(0.0, MAX_LOUDNESS_GAIN_DB)

        val compressorSettings = settings.compressor
        if (compressorSettings != null) {
            compressor.configure(
                sampleRate = sampleRate,
                thresholdDb = compressorSettings.thresholdDb,
                ratio = compressorSettings.ratio,
                attackMs = compressorSettings.attackMs,
                releaseMs = compressorSettings.releaseMs,
                kneeDb = compressorSettings.kneeDb,
                noiseGateThresholdDb = compressorSettings.noiseGateThresholdDb,
                expanderRatio = compressorSettings.expanderRatio,
                preGainDb = compressorSettings.preGainDb,
                postGainDb = compressorSettings.postGainDb,
            )
        } else {
            compressor.disable()
        }

        val limiterSettings = settings.limiter
        if (limiterSettings != null) {
            limiter.configure(
                sampleRate = sampleRate,
                thresholdDb = limiterSettings.thresholdDb,
                ratio = limiterSettings.ratio,
                attackMs = limiterSettings.attackMs,
                releaseMs = limiterSettings.releaseMs,
                kneeDb = 0f,
                noiseGateThresholdDb = NO_GATE_DB,
                expanderRatio = 1f,
                preGainDb = 0f,
                postGainDb = limiterSettings.postGainDb,
            )
        } else if (settings.loudnessGainDb >= MIN_LOUDNESS_FOR_SAFETY_LIMITER_DB) {
            // The platform loudness enhancer limits its own output; keep the same protection when
            // the user did not enable the DynamicsProcessing limiter.
            limiter.configure(
                sampleRate = sampleRate,
                thresholdDb = SAFETY_LIMITER_THRESHOLD_DB,
                ratio = SAFETY_LIMITER_RATIO,
                attackMs = SAFETY_LIMITER_ATTACK_MS,
                releaseMs = SAFETY_LIMITER_RELEASE_MS,
                kneeDb = 0f,
                noiseGateThresholdDb = NO_GATE_DB,
                expanderRatio = 1f,
                preGainDb = 0f,
                postGainDb = 0f,
            )
        } else {
            limiter.disable()
        }
    }

    /** Advances the smoothed parameters and returns how many filters are active this block. */
    private fun refreshCoefficients(): Int {
        var activeCount = 0
        bands.forEach { band ->
            val delta = band.targetGainDb - band.currentGainDb
            if (abs(delta) > GAIN_EPSILON_DB) {
                band.currentGainDb += delta * SMOOTHING_FACTOR
            }
            if (band.appliedGainDb.isNaN() || abs(band.currentGainDb - band.appliedGainDb) > GAIN_EPSILON_DB) {
                band.section.setPeaking(
                    sampleRate = sampleRate,
                    frequencyHz = band.frequencyHz.toDouble(),
                    gainDb = band.currentGainDb,
                    q = band.q,
                )
                band.appliedGainDb = band.currentGainDb
            }
            if (!band.section.bypass && activeCount < activeSections.size) {
                activeSections[activeCount++] = band.section
            }
        }

        val bassDelta = bassTargetDb - bassCurrentDb
        if (abs(bassDelta) > GAIN_EPSILON_DB) {
            bassCurrentDb += bassDelta * SMOOTHING_FACTOR
        }
        if (bassAppliedDb.isNaN() || abs(bassCurrentDb - bassAppliedDb) > GAIN_EPSILON_DB) {
            bass.setLowShelf(
                sampleRate = sampleRate,
                frequencyHz = BASS_SHELF_FREQUENCY_HZ,
                gainDb = bassCurrentDb,
            )
            bassAppliedDb = bassCurrentDb
        }
        if (!bass.bypass && activeCount < activeSections.size) {
            activeSections[activeCount++] = bass
        }

        val virtualizerDelta = virtualizerTarget - virtualizerCurrent
        if (abs(virtualizerDelta) > MIN_VIRTUALIZER_STRENGTH) {
            virtualizerCurrent += virtualizerDelta * SMOOTHING_FACTOR
        }
        val loudnessDelta = loudnessTargetDb - loudnessCurrentDb
        if (abs(loudnessDelta) > GAIN_EPSILON_DB) {
            loudnessCurrentDb += loudnessDelta * SMOOTHING_FACTOR
        }
        return activeCount
    }

    private fun bandQ(
        frequencies: FloatArray,
        index: Int,
    ): Double {
        if (frequencies.size < 2) return DEFAULT_Q
        val lower = if (index > 0) frequencies[index - 1] else frequencies[index]
        val upper = if (index < frequencies.lastIndex) frequencies[index + 1] else frequencies[index]
        if (lower <= 0f || upper <= lower) return DEFAULT_Q
        val bandwidthInOctaves = log2((upper / lower).toDouble()).coerceIn(0.1, 3.0)
        val ratio = 2.0.pow(bandwidthInOctaves)
        return (sqrt(ratio) / (ratio - 1.0)).coerceIn(MIN_Q, MAX_Q)
    }

    private class Band(
        val frequencyHz: Float,
        val q: Double,
        val section: BiquadSection,
    ) {
        var targetGainDb = 0.0
        var currentGainDb = 0.0
        var appliedGainDb = Double.NaN
    }

    /** Direct-form I biquad with one state pair per channel. */
    private class BiquadSection(
        private val channelCount: Int,
    ) {
        private var b0 = 1.0
        private var b1 = 0.0
        private var b2 = 0.0
        private var a1 = 0.0
        private var a2 = 0.0
        private val x1 = DoubleArray(channelCount)
        private val x2 = DoubleArray(channelCount)
        private val y1 = DoubleArray(channelCount)
        private val y2 = DoubleArray(channelCount)

        var bypass = true
            private set

        fun reset() {
            x1.fill(0.0)
            x2.fill(0.0)
            y1.fill(0.0)
            y2.fill(0.0)
        }

        fun setPeaking(
            sampleRate: Int,
            frequencyHz: Double,
            gainDb: Double,
            q: Double,
        ) {
            if (abs(gainDb) < MIN_GAIN_DB) {
                bypass()
                return
            }
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * clampFrequency(sampleRate, frequencyHz) / sampleRate
            val alpha = sin(w0) / (2.0 * q.coerceIn(MIN_Q, MAX_Q))
            val cosW0 = cos(w0)
            val a0 = 1.0 + alpha / a
            setCoefficients(
                b0 = (1.0 + alpha * a) / a0,
                b1 = (-2.0 * cosW0) / a0,
                b2 = (1.0 - alpha * a) / a0,
                a1 = (-2.0 * cosW0) / a0,
                a2 = (1.0 - alpha / a) / a0,
            )
        }

        fun setLowShelf(
            sampleRate: Int,
            frequencyHz: Float,
            gainDb: Double,
        ) {
            if (abs(gainDb) < MIN_GAIN_DB) {
                bypass()
                return
            }
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * clampFrequency(sampleRate, frequencyHz.toDouble()) / sampleRate
            val cosW0 = cos(w0)
            val alpha = sin(w0) / 2.0 * sqrt(2.0)
            val beta = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1.0) + (a - 1.0) * cosW0 + beta
            setCoefficients(
                b0 = (a * ((a + 1.0) - (a - 1.0) * cosW0 + beta)) / a0,
                b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)) / a0,
                b2 = (a * ((a + 1.0) - (a - 1.0) * cosW0 - beta)) / a0,
                a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW0)) / a0,
                a2 = ((a + 1.0) + (a - 1.0) * cosW0 - beta) / a0,
            )
        }

        fun process(
            value: Double,
            channel: Int,
        ): Double {
            if (bypass) return value
            val output = b0 * value + b1 * x1[channel] + b2 * x2[channel] - a1 * y1[channel] - a2 * y2[channel]
            x2[channel] = x1[channel]
            x1[channel] = value
            y2[channel] = y1[channel]
            y1[channel] = output
            return output
        }

        private fun bypass() {
            bypass = true
            b0 = 1.0
            b1 = 0.0
            b2 = 0.0
            a1 = 0.0
            a2 = 0.0
            reset()
        }

        private fun setCoefficients(
            b0: Double,
            b1: Double,
            b2: Double,
            a1: Double,
            a2: Double,
        ) {
            this.b0 = b0
            this.b1 = b1
            this.b2 = b2
            this.a1 = a1
            this.a2 = a2
            bypass = false
        }

        private fun clampFrequency(
            sampleRate: Int,
            frequencyHz: Double,
        ): Double = frequencyHz.coerceIn(MIN_FREQUENCY_HZ, sampleRate * MAX_FREQUENCY_RATIO)
    }

    /** Linked feed-forward compressor / peak limiter with per-sample attack and release. */
    private class Dynamics(
        private val limiter: Boolean,
    ) {
        var enabled = false
            private set
        private var thresholdDb = 0.0
        private var ratio = 1.0
        private var kneeDb = 0.0
        private var preGain = 1.0
        private var preGainDb = 0.0
        private var postGainDb = 0.0
        private var noiseGateThresholdDb = NO_GATE_DB.toDouble()
        private var expanderRatio = 1.0
        private var attackCoefficient = 1.0
        private var releaseCoefficient = 1.0
        private var reductionDb = 0.0

        fun reset() {
            reductionDb = 0.0
        }

        fun disable() {
            enabled = false
            reductionDb = 0.0
        }

        fun configure(
            sampleRate: Int,
            thresholdDb: Float,
            ratio: Float,
            attackMs: Float,
            releaseMs: Float,
            kneeDb: Float,
            noiseGateThresholdDb: Float,
            expanderRatio: Float,
            preGainDb: Float,
            postGainDb: Float,
        ) {
            this.thresholdDb = thresholdDb.toDouble()
            this.ratio = ratio.toDouble().coerceIn(1.0, 50.0)
            this.kneeDb = kneeDb.toDouble().coerceIn(0.0, 50.0)
            this.noiseGateThresholdDb = noiseGateThresholdDb.toDouble()
            this.expanderRatio = expanderRatio.toDouble().coerceIn(1.0, 50.0)
            this.preGainDb = if (limiter) 0.0 else preGainDb.toDouble().coerceIn(-10.0, 10.0)
            preGain = 10.0.pow(this.preGainDb / 20.0)
            this.postGainDb = postGainDb.toDouble().coerceIn(-10.0, 10.0)
            attackCoefficient = smoothingCoefficient(sampleRate, attackMs)
            releaseCoefficient = smoothingCoefficient(sampleRate, releaseMs)
            enabled = true
        }

        /** Returns the amplitude multiplier for a frame whose peak amplitude is [peak]. */
        fun process(peak: Double): Double {
            if (!enabled) return 1.0
            val levelDb = 20.0 * log10(maxOf(peak * preGain, MIN_LEVEL))
            val targetReductionDb =
                if (limiter) {
                    val over = levelDb - thresholdDb
                    if (over > 0.0) -(over - over / ratio) else 0.0
                } else {
                    var reduction = 0.0
                    val over = levelDb - thresholdDb
                    val halfKnee = kneeDb / 2.0
                    when {
                        halfKnee > 0.0 && over > -halfKnee && over < halfKnee -> {
                            val shifted = over + halfKnee
                            reduction = (1.0 / ratio - 1.0) * (shifted * shifted) / (2.0 * kneeDb)
                        }

                        over >= halfKnee -> {
                            reduction = -(over - over / ratio)
                        }
                    }
                    if (levelDb < noiseGateThresholdDb) {
                        reduction -= (noiseGateThresholdDb - levelDb) * (expanderRatio - 1.0)
                    }
                    reduction
                }
            val coefficient = if (targetReductionDb < reductionDb) attackCoefficient else releaseCoefficient
            reductionDb += (targetReductionDb - reductionDb) * coefficient
            return 10.0.pow((preGainDb + reductionDb + postGainDb) / 20.0)
        }

        private fun smoothingCoefficient(
            sampleRate: Int,
            timeMs: Float,
        ): Double {
            val seconds = (timeMs.toDouble().coerceIn(0.1, 1000.0)) / 1000.0
            return (1.0 - exp(-1.0 / (sampleRate.coerceAtLeast(1) * seconds))).coerceIn(0.0, 1.0)
        }
    }

    private companion object {
        const val SHORT_SCALE = 32768f
        const val MAX_BANDS = 40
        const val SMOOTHING_FACTOR = 0.25
        const val GAIN_EPSILON_DB = 0.01
        const val MIN_GAIN_DB = 0.05
        const val MIN_VIRTUALIZER_STRENGTH = 0.01
        const val FREQUENCY_TOLERANCE_HZ = 0.5f
        const val MIN_BAND_GAIN_DB = -24.0
        const val MAX_BAND_GAIN_DB = 24.0
        const val MAX_BASS_BOOST_DB = 12.0
        const val MAX_LOUDNESS_GAIN_DB = 40.0
        const val MIN_LOUDNESS_FOR_SAFETY_LIMITER_DB = 1f
        const val DEFAULT_Q = 1.4
        const val MIN_Q = 0.3
        const val MAX_Q = 12.0
        const val MIN_FREQUENCY_HZ = 10.0
        const val MAX_FREQUENCY_RATIO = 0.45
        const val BASS_SHELF_FREQUENCY_HZ = 90f
        const val VIRTUALIZER_MAX_SIDE_GAIN = 0.6
        const val VIRTUALIZER_MID_ATTENUATION = 0.1
        const val MIN_LEVEL = 1.0e-7
        const val NO_GATE_DB = -100f
        const val SAFETY_LIMITER_THRESHOLD_DB = -1.0f
        const val SAFETY_LIMITER_RATIO = 20.0f
        const val SAFETY_LIMITER_ATTACK_MS = 0.5f
        const val SAFETY_LIMITER_RELEASE_MS = 80.0f

        fun readSample(
            data: ByteArray,
            index: Int,
        ): Int = ((data[index + 1].toInt() shl 8) or (data[index].toInt() and 0xFF)).toShort().toInt()

        fun writeSample(
            data: ByteArray,
            index: Int,
            value: Float,
        ) {
            val sample =
                (value * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            data[index] = sample.toByte()
            data[index + 1] = (sample shr 8).toByte()
        }
    }
}
