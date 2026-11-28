package com.ssilencce.playback.cast

import kotlin.math.abs

/** One band of the software mirror of the in-app equalizer. */
data class CastStreamEqBand(
    val frequencyHz: Float,
    val gainDb: Float,
)

/**
 * Immutable snapshot of the equalizer chain that the Cast PCM stream must reproduce.
 *
 * Platform [android.media.audiofx.AudioEffect]s are attached to the output AudioTrack, after the
 * sink tap that feeds the Cast stream, so the receiver would otherwise hear unprocessed audio.
 */
data class CastStreamEqSettings(
    val bands: List<CastStreamEqBand> = emptyList(),
    val bassBoostDb: Float = 0f,
    val virtualizerStrength: Float = 0f,
    val loudnessGainDb: Float = 0f,
    val compressor: CastStreamCompressor? = null,
    val limiter: CastStreamLimiter? = null,
)

/** Wideband approximation of the DynamicsProcessing multiband compressor. */
data class CastStreamCompressor(
    val thresholdDb: Float,
    val ratio: Float,
    val attackMs: Float,
    val releaseMs: Float,
    val kneeDb: Float,
    val noiseGateThresholdDb: Float,
    val expanderRatio: Float,
    val preGainDb: Float,
    val postGainDb: Float,
)

/** Peak-limiter approximation of the DynamicsProcessing limiter. */
data class CastStreamLimiter(
    val thresholdDb: Float,
    val ratio: Float,
    val attackMs: Float,
    val releaseMs: Float,
    val postGainDb: Float,
)

/** Tempo that the streamed PCM must carry; mirrors the local player's PlaybackParameters. */
data class CastStreamTempo(
    val speed: Float = 1f,
    val pitch: Float = 1f,
) {
    val isNormal: Boolean
        get() = abs(speed - 1f) < EPSILON && abs(pitch - 1f) < EPSILON

    companion object {
        private const val EPSILON = 0.001f
        val Normal = CastStreamTempo()
    }
}

/**
 * Process-wide snapshot bridge between the playback/equalizer services and the Cast stream reader.
 * The snapshots are only consumed by the decode-on-device WAV endpoint, so local playback and the
 * fdroid flavor keep their previous behavior.
 */
object CastStreamAudioEffectsState {
    @Volatile
    var eq: CastStreamEqSettings = CastStreamEqSettings()
        private set

    @Volatile
    var tempo: CastStreamTempo = CastStreamTempo.Normal
        private set

    fun updateEq(settings: CastStreamEqSettings) {
        if (eq != settings) eq = settings
    }

    fun updateTempo(
        speed: Float,
        pitch: Float,
    ) {
        val updated =
            CastStreamTempo(
                speed = sanitize(speed),
                pitch = sanitize(pitch),
            )
        if (tempo != updated) tempo = updated
    }

    private fun sanitize(value: Float): Float = if (!value.isFinite() || value <= 0f) 1f else value.coerceIn(MIN_TEMPO, MAX_TEMPO)

    private const val MIN_TEMPO = 0.25f
    private const val MAX_TEMPO = 4f
}
