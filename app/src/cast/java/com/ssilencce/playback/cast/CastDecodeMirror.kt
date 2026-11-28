package com.ssilencce.playback.cast

import android.content.SharedPreferences
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.ssilencce.playback.AdvancedForwardingPlayer
import com.ssilencce.util.CAST_DECODE_ON_DEVICE
import com.ssilencce.util.Preferences

/**
 * Keeps the local player decoding the item that the Cast receiver is playing so
 * [CastPcmTapAudioProcessor] can stream the processed PCM. The local output is silenced by
 * [CastSinkMuteAudioProcessor]; only the receiver is audible.
 *
 * The local player only produces PCM while the receiver has the item's stream open, and ring
 * backpressure pauses it when a prefetched item runs ahead of the receiver. When the local player
 * reaches the end of an item it pauses at the start of the next one (the registry follows the local
 * item, which is the real audio boundary) until that item's stream is read.
 *
 * Playback speed is mirrored by the stream processor: the tap runs before Media3's Sonic
 * processor, so the reader applies the same speed and pitch to the streamed copy and the receiver
 * plays it at 1x. The receiver's position is in stream time, so seeks from the receiver are scaled
 * back to media time with the same speed.
 */
@OptIn(UnstableApi::class)
internal class CastDecodeMirror(
    localPlayer: Player,
) : Player.Listener {
    private val control: Player =
        (localPlayer as? AdvancedForwardingPlayer)?.exoPlayer ?: localPlayer
    private var sessionPlayer: Player? = null
    private var active = false
    private var savedVolume: Float? = null
    private var applyingMute = false

    private val preferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == CAST_DECODE_ON_DEVICE) {
                update(pauseLocalWhenStopping = true)
            }
        }

    private val localListener =
        object : Player.Listener {
            override fun onTimelineChanged(
                timeline: Timeline,
                reason: Int,
            ) {
                if (!active || control.mediaItemCount == 0) return
                val session = sessionPlayer ?: return
                // A queue restored after the mirror started leaves the local player on stale
                // indices. Only realign while it is not producing audio, so the natural lead at a
                // track boundary is never pulled back.
                if (!control.isPlaying &&
                    control.currentMediaItem?.mediaId != session.currentMediaItem?.mediaId
                ) {
                    syncPosition(session, seek = true)
                }
            }

            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int,
            ) {
                if (!active) return
                CastDecodeRegistry.setActiveMediaItem(mediaItem?.mediaId)
                sessionPlayer?.let { applyPlaybackIntent(it) }
            }

            override fun onVolumeChanged(volume: Float) {
                if (active) applySilentVolume()
            }
        }

    private val readerListener: (String, Boolean) -> Unit = { mediaId, attached ->
        if (active) {
            if (attached) onReaderAttached(mediaId) else onReaderDetached(mediaId)
        }
    }

    private val producerListener: (Boolean) -> Unit = { paused ->
        if (active) {
            if (paused) {
                control.playWhenReady = false
            } else {
                sessionPlayer?.let { applyPlaybackIntent(it) }
            }
        }
    }

    fun attach(player: Player) {
        if (sessionPlayer != null) return
        sessionPlayer = player
        player.addListener(this)
        control.addListener(localListener)
        CastDecodeRegistry.setReaderListener(readerListener)
        CastDecodeRegistry.setProducerListener(producerListener)
        Preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
        update()
    }

    fun release() {
        Preferences.unregisterOnSharedPreferenceChangeListener(preferenceListener)
        CastDecodeRegistry.setReaderListener(null)
        CastDecodeRegistry.setProducerListener(null)
        control.removeListener(localListener)
        sessionPlayer?.removeListener(this)
        sessionPlayer = null
        stop(pauseLocal = false)
    }

    /** Called when the Cast session is ending so capture stops before the server goes away. */
    fun onSessionEnding() {
        stop(pauseLocal = false)
    }

    private fun update(pauseLocalWhenStopping: Boolean = false) {
        val session = sessionPlayer ?: return
        if (!Preferences.castDecodeOnDevice) {
            if (active) stop(pauseLocalWhenStopping)
            return
        }
        if (!CastDecodeRegistry.isCaptureSupported) {
            if (active) stop(pauseLocal = true)
            return
        }
        if (!isRemote(session)) {
            if (active) stop(pauseLocal = false)
            return
        }
        if (!active) {
            if (session.mediaItemCount > 0 &&
                CastDecodeRegistry.hasStream(session.currentMediaItem?.mediaId)
            ) {
                start(session)
            }
        }
    }

    private fun start(session: Player) {
        if (active) return
        active = true
        savedVolume = control.volume
        applySilentVolume()
        CastDecodeRegistry.setCaptureActive(true)
        CastDecodeRegistry.setActiveMediaItem(session.currentMediaItem?.mediaId)
        syncPosition(session, seek = true)
        applyPlaybackIntent(session)
        Log.d(TAG, "Decode-on-device mirror started")
    }

    private fun stop(pauseLocal: Boolean) {
        if (!active) {
            if (pauseLocal) control.pause()
            return
        }
        active = false
        CastDecodeRegistry.setCaptureActive(false)
        restoreVolume()
        if (pauseLocal) control.pause()
        Log.d(TAG, "Decode-on-device mirror stopped")
    }

    /**
     * The sink mute handles the normal integer-PCM chain; zeroing the player volume is a second
     * line of defense if a fade or volume change reaches the local player during the mirror.
     */
    private fun applySilentVolume() {
        if (applyingMute) return
        applyingMute = true
        control.volume = 0f
        applyingMute = false
    }

    private fun restoreVolume() {
        val volume = savedVolume
        savedVolume = null
        if (volume == null) return
        applyingMute = true
        control.volume = volume.coerceIn(0f, 1f)
        applyingMute = false
    }

    /**
     * The receiver drives the play intent, but production only starts when it actually reads the
     * current item's stream. The prefetched next item may start producing once the local player
     * reaches it; the ring's backpressure pauses decoding if the receiver has not caught up.
     */
    private fun applyPlaybackIntent(session: Player) {
        val localId = control.currentMediaItem?.mediaId
        val shouldPlay =
            session.playWhenReady &&
                localId != null &&
                CastDecodeRegistry.hasReader(localId)
        control.playWhenReady = shouldPlay
    }

    private fun onReaderAttached(mediaId: String) {
        val session = sessionPlayer ?: return
        if (mediaId == control.currentMediaItem?.mediaId) {
            if (control.playbackState == Player.STATE_IDLE) {
                (control as? ExoPlayer)?.prepare()
            }
            control.playWhenReady = session.playWhenReady
        }
    }

    private fun onReaderDetached(mediaId: String) {
        if (mediaId == control.currentMediaItem?.mediaId) {
            control.playWhenReady = false
        }
    }

    private fun syncPosition(
        session: Player,
        seek: Boolean,
    ) {
        val mediaId = session.currentMediaItem?.mediaId ?: return
        val index = localIndexFor(mediaId)
        if (index == C.INDEX_UNSET) return
        CastDecodeRegistry.setActiveMediaItem(mediaId)
        if (seek) {
            control.seekTo(index, sessionPositionInMediaTime(session))
        }
    }

    /**
     * The receiver plays the streamed copy at 1x, while the stream carries the local tempo applied.
     * Its position is therefore measured in stream time and must be scaled by speed to become a
     * media position for the local player. Pitch changes do not affect the item duration.
     */
    private fun sessionPositionInMediaTime(session: Player): Long {
        val position = session.currentPosition.coerceAtLeast(0L)
        val speed = CastStreamAudioEffectsState.tempo.speed
        if (speed <= 0f || speed == 1f) return position
        return (position * speed).toLong().coerceAtLeast(0L)
    }

    /**
     * The receiver and the local player can hold the same queue in different orders (shuffle is
     * owned by the session player while casting), so items are matched by media id.
     */
    private fun localIndexFor(mediaId: String): Int {
        for (index in 0 until control.mediaItemCount) {
            if (control.getMediaItemAt(index).mediaId == mediaId) return index
        }
        return C.INDEX_UNSET
    }

    private fun isRemote(player: Player): Boolean = player.deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE

    override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) = update()

    override fun onTimelineChanged(
        timeline: Timeline,
        reason: Int,
    ) = update()

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        if (!active) {
            update()
            return
        }
        val session = sessionPlayer ?: return
        // The local player produces the real audio boundary; only follow the receiver's item when
        // the local player is on a different one (for example after a queue seek).
        if (control.currentMediaItem?.mediaId != mediaItem?.mediaId) {
            syncPosition(session, seek = true)
        }
        applyPlaybackIntent(session)
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        if (!active) return
        if (reason == Player.DISCONTINUITY_REASON_SEEK) {
            val session = sessionPlayer ?: return
            syncPosition(session, seek = true)
            applyPlaybackIntent(session)
        }
    }

    override fun onPlayWhenReadyChanged(
        playWhenReady: Boolean,
        reason: Int,
    ) {
        if (!active) return
        sessionPlayer?.let { applyPlaybackIntent(it) }
    }

    private companion object {
        const val TAG = "CastDecodeMirror"
    }
}
