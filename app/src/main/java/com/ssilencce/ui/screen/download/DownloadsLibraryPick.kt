/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 */

package com.ssilencce.ui.screen.download

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.ui.screen.library.DownloadsPickTarget
import com.ssilencce.util.Preferences

/** Field keys echoed through the library picker so the result lands on the field that opened it. */
internal const val CONTEXT_REVIEW_ARTISTS = "review-artists-"
internal const val CONTEXT_REVIEW_ALBUM = "review-album"
internal const val CONTEXT_REVIEW_ALBUM_ARTIST = "review-albumArtist"
internal const val CONTEXT_REVIEW_GENRE = "review-genre"
internal const val CONTEXT_YT_ARTISTS = "yt-artists"
internal const val CONTEXT_YT_ALBUM = "yt-album"
internal const val CONTEXT_YT_ALBUM_ARTIST = "yt-albumArtist"
internal const val CONTEXT_YT_GENRE = "yt-genre"

/**
 * Joins picked multi values with the configured tag-split separator (first
 * configured token, default `;`) so the library splits them back on read.
 */
internal fun downloadsJoinedPickValues(values: List<String>): String {
    if (values.size <= 1) return values.firstOrNull().orEmpty()
    val separator =
        Preferences.tagSplitSettings.separators.firstOrNull { it.isNotBlank() } ?: ";"
    val trimmed = separator.trim()
    val joiner =
        when {
            separator.startsWith(" ") || separator.endsWith(" ") -> separator
            trimmed.any { it.isLetter() } -> " $trimmed "
            else -> "$trimmed "
        }
    return values.joinToString(joiner)
}

/**
 * "Browse library" button shown next to an editable metadata field: opens the
 * library section for [target] in pick mode and reports the pick through
 * [onBrowseLibrary] with an opaque [context] key. The spoken label names the
 * section so TalkBack users can tell the field buttons apart.
 */
@Composable
internal fun DownloadsBrowseLibraryButton(
    target: DownloadsPickTarget,
    context: String,
    onBrowseLibrary: (DownloadsPickTarget, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val browseLabel =
        stringResource(
            when (target) {
                DownloadsPickTarget.Artist -> R.string.downloads_browse_artists
                DownloadsPickTarget.AlbumArtist -> R.string.downloads_browse_album_artists
                DownloadsPickTarget.Album -> R.string.downloads_browse_albums
                DownloadsPickTarget.Genre -> R.string.downloads_browse_genres
            },
        )
    OutlinedButton(
        onClick = { onBrowseLibrary(target, context) },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier =
            modifier.semantics(mergeDescendants = true) {
                contentDescription = browseLabel
            },
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_library_music_24dp),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.downloads_browse_library))
    }
}
