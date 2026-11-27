/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.playback.renderer

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.ssilencce.playback.cast.CastPcmTapAudioProcessor
import com.ssilencce.playback.cast.CastSinkMuteAudioProcessor
import com.ssilencce.playback.processor.BalanceAudioProcessor
import com.ssilencce.playback.processor.MonoAudioProcessor
import com.ssilencce.playback.processor.ReplayGainAudioProcessor

@OptIn(UnstableApi::class)
class SsilencceRenderersFactory(
    context: Context,
    private val balanceProcessor: BalanceAudioProcessor,
    private val monoProcessor: MonoAudioProcessor,
    private val replayGainProcessor: ReplayGainAudioProcessor,
    private val isGaplessEnabled: () -> Boolean = { true },
    private val castPcmTapProcessor: CastPcmTapAudioProcessor? = null,
    private val castSinkMuteProcessor: CastSinkMuteAudioProcessor? = null,
) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean,
    ): AudioSink {
        val processors =
            mutableListOf<AudioProcessor>(
                balanceProcessor,
                monoProcessor,
                replayGainProcessor,
            )
        castPcmTapProcessor?.let(processors::add)
        castSinkMuteProcessor?.let(processors::add)
        return GaplessGateAudioSink(
            DefaultAudioSink
                .Builder(context)
                .setAudioProcessors(processors.toTypedArray())
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
                .build(),
            isGaplessEnabled,
        )
    }
}
