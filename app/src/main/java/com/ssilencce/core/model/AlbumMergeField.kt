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

package com.ssilencce.core.model

import androidx.annotation.StringRes
import com.ssilencce.R

/**
 * Extra song fields that, together with the album name, decide whether two songs belong to the
 * same album when the album-merge strategy is enabled.
 */
enum class AlbumMergeField(
    val preferenceValue: String,
    @StringRes val titleRes: Int,
) {
    AlbumArtist("album_artist", R.string.album_merge_field_album_artist),
    Year("year", R.string.album_merge_field_year),
    Folder("folder", R.string.album_merge_field_folder),
    ;

    companion object {
        fun fromPreferenceValue(value: String?): AlbumMergeField? = entries.firstOrNull { it.preferenceValue == value }
    }
}
