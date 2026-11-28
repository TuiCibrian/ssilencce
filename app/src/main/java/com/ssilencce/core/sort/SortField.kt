package com.ssilencce.core.sort

import androidx.annotation.StringRes
import com.ssilencce.R

/**
 * Tag fields whose string ordering can use natural (numeric-aware) collation.
 *
 * [preferenceValue] is the stable token persisted by the "natural sorting" setting; do not rename
 * it without migrating stored preferences.
 */
enum class SortField(
    val preferenceValue: String,
    @StringRes val titleRes: Int,
) {
    Title("title", R.string.title),
    Album("album", R.string.album),
    Artist("artist", R.string.artist),
    AlbumArtist("album_artist", R.string.album_artist),
    Composer("composer", R.string.composer),
    Genre("genre", R.string.genre),
    FileName("file_name", R.string.sort_order_file_name),
    Path("path", R.string.natural_sort_field_path),
    ;

    companion object {
        fun fromPreferenceValue(value: String): SortField? = entries.firstOrNull { it.preferenceValue == value }
    }
}
