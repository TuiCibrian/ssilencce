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

package com.ssilencce.core.model.player

/**
 * Selects which audio decoders Media3 may build. [Automatic] keeps the historical behavior:
 * MediaCodec decoders first, bundled FFmpeg extension renderer as a fallback. [System] builds
 * no extension renderers, and [Extensions] offers the extension decoders before MediaCodec.
 * The enum names are persisted in preferences and must not be renamed.
 */
enum class DecoderMode {
    Automatic,
    System,
    Extensions,
}
