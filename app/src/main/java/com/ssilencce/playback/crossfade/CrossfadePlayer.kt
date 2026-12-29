package com.ssilencce.playback.crossfade

import android.content.Context
import android.os.HandlerThread
import android.os.Process
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import com.ssilencce.core.model.player.DecoderMode
import com.ssilencce.playback.extractor.ExtraExtractorsFactory
import com.ssilencce.playback.processor.BalanceAudioProcessor
import com.ssilencce.playback.processor.MonoAudioProcessor
import com.ssilencce.playback.processor.ReplayGainAudioProcessor
import com.ssilencce.playback.renderer.AlacWorkaroundCodecSelector
import com.ssilencce.playback.renderer.DecoderRendererConfig
import com.ssilencce.playback.renderer.SsilencceRenderersFactory
import com.ssilencce.playback.renderer.audioOnlyTrackSelector

/**
 * A secondary player used only to play the incoming track during a crossfade. It mirrors the
 * main player's renderer stack and shares its audio session id so equalizer effects apply to
 * both players during the overlap. It never owns the queue, media session, audio focus or
 * wake lock; the [com.ssilencce.playback.PlaybackService] keeps all of those on the main player.
 */
@OptIn(UnstableApi::class)
class CrossfadePlayer private constructor(
    val player: ExoPlayer,
    val balanceProcessor: BalanceAudioProcessor,
    val monoProcessor: MonoAudioProcessor,
    val replayGainProcessor: ReplayGainAudioProcessor,
    private val playbackThread: HandlerThread,
) {
    fun release() {
        player.release()
        playbackThread.quitSafely()
    }

    companion object {
        fun create(
            context: Context,
            audioSessionId: Int,
            enableFloatOutput: Boolean,
            skipSilence: Boolean,
            mp3IndexSeeking: Boolean,
            decoderMode: DecoderMode,
            mediaCodecAsynchronousQueueing: Boolean,
            isGaplessEnabled: () -> Boolean,
        ): CrossfadePlayer {
            val balanceProcessor = BalanceAudioProcessor()
            val monoProcessor = MonoAudioProcessor()
            val replayGainProcessor = ReplayGainAudioProcessor()
            val playbackThread =
                HandlerThread("Ssilencce-Crossfade", Process.THREAD_PRIORITY_AUDIO).apply {
                    start()
                }
            val player =
                ExoPlayer
                    .Builder(context)
                    // Keep the CPU awake during the overlap too; the main player's wake lock is
                    // shared policy but the secondary player must never drop it while audible.
                    .setWakeMode(C.WAKE_MODE_LOCAL)
                    .setAudioAttributes(
                        AudioAttributes
                            .Builder()
                            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                            .setUsage(C.USAGE_MEDIA)
                            .build(),
                        false,
                    ).setTrackSelector(audioOnlyTrackSelector(context))
                    .setRenderersFactory(
                        DecoderRendererConfig.apply(
                            SsilencceRenderersFactory(
                                context,
                                balanceProcessor,
                                monoProcessor,
                                replayGainProcessor,
                                isGaplessEnabled = isGaplessEnabled,
                            ).setEnableAudioFloatOutput(enableFloatOutput)
                                .setMediaCodecSelector(AlacWorkaroundCodecSelector())
                                .setEnableDecoderFallback(true),
                            mode = decoderMode,
                            forceAsynchronousQueueing = mediaCodecAsynchronousQueueing,
                        ),
                    ).setMediaSourceFactory(
                        DefaultMediaSourceFactory(
                            context,
                            ExtraExtractorsFactory(
                                DefaultExtractorsFactory()
                                    .setConstantBitrateSeekingEnabled(true)
                                    .also {
                                        if (mp3IndexSeeking) {
                                            it.setMp3ExtractorFlags(Mp3Extractor.FLAG_ENABLE_INDEX_SEEKING)
                                        }
                                    },
                            ),
                        ),
                    ).setSkipSilenceEnabled(skipSilence)
                    .setHandleAudioBecomingNoisy(false)
                    .setPlaybackLooper(playbackThread.looper)
                    .build()
            if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                player.setAudioSessionId(audioSessionId)
            }
            player.volume = 0f
            return CrossfadePlayer(
                player = player,
                balanceProcessor = balanceProcessor,
                monoProcessor = monoProcessor,
                replayGainProcessor = replayGainProcessor,
                playbackThread = playbackThread,
            )
        }

        /**
         * Wake mode for a media item: network URIs also keep the Wi-Fi/network wake lock,
         * local files only keep the CPU wake lock.
         */
        internal fun wakeModeFor(mediaItem: MediaItem?): Int {
            val scheme = mediaItem?.localConfiguration?.uri?.scheme
            return if (scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)) {
                C.WAKE_MODE_NETWORK
            } else {
                C.WAKE_MODE_LOCAL
            }
        }
    }
}
