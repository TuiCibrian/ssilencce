package com.ssilencce.playback.renderer

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.trackselection.ExoTrackSelection
import androidx.media3.exoplayer.trackselection.FixedTrackSelection
import androidx.media3.exoplayer.upstream.BandwidthMeter

/**
 * Track selector for the muted Now Playing clip player.
 *
 * Audio and text tracks are disabled (the clip is decoration only), and the video track is locked
 * to the highest-resolution rendition present in the file instead of letting adaptive selection
 * pick a lower-quality track for the view size. No video-size, frame-rate, bitrate or viewport
 * constraints are applied, so the original track always renders at full source resolution.
 */
@OptIn(UnstableApi::class)
fun videoOnlyTrackSelector(context: Context): DefaultTrackSelector =
    DefaultTrackSelector(context, MaxResolutionVideoTrackSelectionFactory()).apply {
        setParameters(
            buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .clearVideoSizeConstraints()
                .clearViewportSizeConstraints()
                .setTunnelingEnabled(false)
                .setExceedVideoConstraintsIfNecessary(true)
                .build(),
        )
    }

/**
 * Picks the best video track of each definition: largest decoded frame (width x height), then
 * highest frame rate, then highest bitrate. Other track types keep a valid fixed selection if
 * they are ever enabled; with audio/text disabled the definitions contain video tracks only.
 */
@OptIn(UnstableApi::class)
private class MaxResolutionVideoTrackSelectionFactory : ExoTrackSelection.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun createTrackSelections(
        definitions: Array<out ExoTrackSelection.Definition>,
        bandwidthMeter: BandwidthMeter,
        mediaPeriodId: MediaSource.MediaPeriodId,
        timeline: Timeline,
    ): Array<ExoTrackSelection> {
        val selections = arrayOfNulls<ExoTrackSelection>(definitions.size)
        for (index in definitions.indices) {
            val definition: ExoTrackSelection.Definition? = definitions[index]
            if (definition != null) {
                selections[index] = selectBestTrack(definition)
            }
        }
        return selections as Array<ExoTrackSelection>
    }

    private fun selectBestTrack(definition: ExoTrackSelection.Definition): ExoTrackSelection {
        val group = definition.group
        if (group.length <= 0) {
            return FixedTrackSelection(group, 0)
        }
        val candidates =
            definition.tracks
                .asSequence()
                .filter { it in 0 until group.length }
                .ifEmpty { (0 until group.length).asSequence() }
        val bestIndex =
            candidates
                .maxWithOrNull(
                    compareBy<Int> { index ->
                        val format = group.getFormat(index)
                        format.areaScore()
                    }.thenBy { index ->
                        val format = group.getFormat(index)
                        format.frameRate.takeIf { it.isFinite() } ?: 0f
                    }.thenBy { index ->
                        val format = group.getFormat(index)
                        maxOf(format.peakBitrate, format.averageBitrate, format.bitrate)
                    },
                ) ?: 0
        return FixedTrackSelection(group, bestIndex)
    }

    private fun Format.areaScore(): Long {
        val width = (if (decodedWidth > 0) decodedWidth else width).coerceAtLeast(0)
        val height = (if (decodedHeight > 0) decodedHeight else height).coerceAtLeast(0)
        return width.toLong() * height.toLong()
    }
}
