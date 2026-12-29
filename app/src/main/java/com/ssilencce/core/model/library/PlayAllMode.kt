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

package com.ssilencce.core.model.library

import com.ssilencce.core.model.shuffle.ShuffleModeState
import com.ssilencce.core.model.shuffle.SpecialShuffleMode

/**
 * Order used when the library play-all header starts a source queue.
 *
 * [Randomize] is a playback mode, not a fixed order; the header saves it and the player applies
 * it after the source queue has been activated. [Special] stores one of the special shuffle modes
 * and orders the source songs before the queue is opened, without touching any other queue.
 */
sealed class PlayAllMode(
    val value: String,
) {
    data object Off : PlayAllMode("off")

    data object Shuffle : PlayAllMode("shuffle")

    data object Randomize : PlayAllMode("randomize")

    data class Special(
        val mode: SpecialShuffleMode,
    ) : PlayAllMode("$SPECIAL_PREFIX${mode.name}")

    /** The chosen special mode, or null for the three direct modes. */
    val specialMode: SpecialShuffleMode?
        get() = (this as? Special)?.mode

    /** The matching direct shuffle state, or null when a special mode owns the selection. */
    val directShuffleState: ShuffleModeState?
        get() =
            when (this) {
                Off -> ShuffleModeState.Off
                Shuffle -> ShuffleModeState.Shuffle
                Randomize -> ShuffleModeState.Randomize
                is Special -> null
            }

    companion object {
        private const val SPECIAL_PREFIX = "special:"
        private const val SEPARATOR = ":"

        fun fromValue(value: String?): PlayAllMode =
            when {
                value == Off.value -> {
                    Off
                }

                value == Shuffle.value -> {
                    Shuffle
                }

                value == Randomize.value -> {
                    Randomize
                }

                value?.startsWith(SPECIAL_PREFIX) == true -> {
                    val modeName = value.substringAfter(SEPARATOR)
                    SpecialShuffleMode.entries
                        .firstOrNull { it.name == modeName }
                        ?.let(::Special)
                        ?: Off
                }

                else -> {
                    Off
                }
            }

        fun fromShuffleState(state: ShuffleModeState): PlayAllMode =
            when (state) {
                ShuffleModeState.Off -> Off
                ShuffleModeState.Shuffle -> Shuffle
                ShuffleModeState.Randomize -> Randomize
            }
    }
}

/**
 * Library surfaces that own a play-all header. Each one stores its own mode, so choosing
 * Randomize for albums never changes the folder header.
 */
enum class PlayAllScreenType(
    internal val preferenceKey: String,
) {
    SongsList("play_all_mode_songs"),
    AlbumsList("play_all_mode_albums"),
    FoldersRoot("play_all_mode_folders"),
    FolderDetail("play_all_mode_folder_detail"),
    AlbumDetail("play_all_mode_album_detail"),
    ArtistDetail("play_all_mode_artist_detail"),
    AlbumArtistDetail("play_all_mode_album_artist_detail"),
    ComposerDetail("play_all_mode_composer_detail"),
    GenreDetail("play_all_mode_genre_detail"),
    YearDetail("play_all_mode_year_detail"),
    PlaylistDetail("play_all_mode_playlist_detail"),
}
