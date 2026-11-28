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

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import com.ssilencce.core.model.player.DecoderMode

/**
 * Translates the decoder preferences to renderers-factory options. Renderers are built once per
 * [androidx.media3.exoplayer.ExoPlayer] instance, so a changed preference applies to the players
 * created by the next playback-service start.
 */
@OptIn(UnstableApi::class)
object DecoderRendererConfig {
    fun extensionRendererMode(mode: DecoderMode): Int =
        when (mode) {
            DecoderMode.Automatic -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
            DecoderMode.System -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
            DecoderMode.Extensions -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
        }

    fun apply(
        factory: DefaultRenderersFactory,
        mode: DecoderMode,
        forceAsynchronousQueueing: Boolean,
    ): DefaultRenderersFactory {
        factory.setExtensionRendererMode(extensionRendererMode(mode))
        // Opt-in: MediaCodec's asynchronous mode queues buffers on codec worker threads. Some
        // hardware codecs ignore it badly, so Media3's own default is left in place unless the
        // user explicitly forces it.
        if (forceAsynchronousQueueing) {
            factory.forceEnableMediaCodecAsynchronousQueueing()
        }
        return factory
    }
}
