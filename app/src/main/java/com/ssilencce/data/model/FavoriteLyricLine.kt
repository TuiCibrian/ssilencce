/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.data.model

import kotlinx.serialization.Serializable

/**
 * One pinned lyric line of the profile. The first line is mirrored into the single
 * `user_profile.favorite_lyric` column for compatibility with older builds; the remaining lines
 * live in the profile's `favorite_lyrics.json`.
 */
@Serializable
data class FavoriteLyricLine(
    val line: String,
    val title: String? = null,
    val artist: String? = null,
) {
    val hasSource: Boolean
        get() = !title.isNullOrBlank() || !artist.isNullOrBlank()

    companion object {
        const val MAX_LINES = 5
    }
}
