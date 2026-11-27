/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ssilencce.extensions.navigation

import android.os.Bundle
import android.view.View
import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.navigation.NavController
import androidx.navigation.NavGraph
import androidx.navigation.contains
import androidx.navigation.findNavController
import androidx.navigation.fragment.FragmentNavigator
import androidx.navigation.fragment.FragmentNavigatorExtras
import com.ssilencce.core.model.ArtistNamePolicy
import com.ssilencce.core.model.CategoryInfo
import com.ssilencce.core.model.TagSplitField
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.data.SearchFilter
import com.ssilencce.data.model.*
import com.ssilencce.extensions.media.resolvedArtistName
import com.ssilencce.ui.screen.info.PlayInfoFragmentArgs
import com.ssilencce.ui.screen.info.SongDetailFragmentArgs
import com.ssilencce.ui.screen.library.albums.AlbumDetailFragmentArgs
import com.ssilencce.ui.screen.library.artists.ArtistDetailFragmentArgs
import com.ssilencce.ui.screen.library.folders.FolderDetailFragmentArgs
import com.ssilencce.ui.screen.library.genres.GenreDetailFragmentArgs
import com.ssilencce.ui.screen.library.playlists.PlaylistDetailFragmentArgs
import com.ssilencce.ui.screen.library.search.SearchFragmentArgs
import com.ssilencce.ui.screen.other.DetailListFragmentArgs
import com.ssilencce.util.Preferences

fun playInfoArgs(album: Album) =
    PlayInfoFragmentArgs
        .Builder(false, album.id, null)
        .build()
        .toBundle()

fun playInfoArgs(artist: Artist) =
    if (artist.isAlbumArtist) {
        PlayInfoFragmentArgs
            .Builder(true, -1, artist.name)
            .build()
            .toBundle()
    } else {
        PlayInfoFragmentArgs
            .Builder(true, artist.id, null)
            .build()
            .toBundle()
    }

fun detailArgs(type: ContentType) =
    DetailListFragmentArgs
        .Builder(type)
        .build()
        .toBundle()

fun songDetailArgs(song: Song) =
    SongDetailFragmentArgs
        .Builder(song)
        .build()
        .toBundle()

fun genreDetailArgs(genre: Genre) =
    GenreDetailFragmentArgs
        .Builder(genre)
        .build()
        .toBundle()

fun folderDetailArgs(folder: Folder) =
    FolderDetailFragmentArgs
        .Builder(folder.filePath)
        .build()
        .toBundle()

fun playlistDetailArgs(playlistId: Long) =
    PlaylistDetailFragmentArgs
        .Builder(playlistId)
        .build()
        .toBundle()

fun albumDetailArgs(albumId: Long) =
    AlbumDetailFragmentArgs
        .Builder(albumId)
        .build()
        .toBundle()

fun artistDetailArgs(artist: Artist) =
    when {
        artist.isComposer -> artistDetailArgs(-1, null, artist.composerName)
        artist.isAlbumArtist -> artistDetailArgs(-1, artist.name)
        else -> artistDetailArgs(artist.id, null)
    }

fun artistDetailArgs(album: Album): Bundle {
    val song = album.safeGetFirstSong()
    val settings = Preferences.tagSplitSettings
    if (shouldUseAlbumArtist(song.artistName, album.albumArtistName)) {
        val albumArtistName =
            if (settings.isEnabled(TagSplitField.AlbumArtist)) {
                TagSplitPolicy.split(album.albumArtistName, settings).firstOrNull() ?: album.albumArtistName
            } else {
                album.albumArtistName
            }
        return artistDetailArgs(-1, albumArtistName)
    }
    if (settings.isEnabled(TagSplitField.Artist)) {
        TagSplitPolicy.split(song.resolvedArtistName(), settings).firstOrNull()?.let { splitName ->
            val artistId = TagSplitPolicy.artistIdForName(splitName)
            TagSplitPolicy.rememberSplitArtist(artistId, splitName)
            return artistDetailArgs(artistId)
        }
    }
    return artistDetailArgs(album.artistId, null)
}

fun artistDetailArgs(song: Song): Bundle {
    val settings = Preferences.tagSplitSettings
    if (shouldUseAlbumArtist(song.artistName, song.albumArtistName)) {
        val albumArtistName =
            if (settings.isEnabled(TagSplitField.AlbumArtist)) {
                TagSplitPolicy.split(song.albumArtistName, settings).firstOrNull() ?: song.albumArtistName
            } else {
                song.albumArtistName
            }
        return artistDetailArgs(-1, albumArtistName)
    }
    if (settings.isEnabled(TagSplitField.Artist)) {
        TagSplitPolicy.split(song.resolvedArtistName(), settings).firstOrNull()?.let { splitName ->
            val artistId = TagSplitPolicy.artistIdForName(splitName)
            TagSplitPolicy.rememberSplitArtist(artistId, splitName)
            return artistDetailArgs(artistId)
        }
    }
    return artistDetailArgs(song.artistId)
}

private fun shouldUseAlbumArtist(
    artistName: String?,
    albumArtistName: String?,
): Boolean {
    if (albumArtistName.isNullOrEmpty()) return false
    return Preferences.onlyAlbumArtists ||
        (Preferences.useAlbumArtistIfArtistMissing && ArtistNamePolicy.isMissing(artistName))
}

fun artistDetailArgs(
    artistId: Long,
    artistName: String? = null,
    composerName: String? = null,
) = ArtistDetailFragmentArgs
    .Builder(artistId, artistName, composerName)
    .build()
    .toBundle()

fun searchArgs(
    filter: SearchFilter? = null,
    query: String? = null,
) = SearchFragmentArgs
    .Builder(query, filter)
    .build()
    .toBundle()

fun Fragment.findActivityNavController(
    @IdRes id: Int,
): NavController = requireActivity().findNavController(id)

fun NavGraph.isValidCategory(id: Int): Boolean = CategoryInfo.Category.entries.any { it.id == id && it.isAvailable } && this.contains(id)

fun <T : View> Array<Pair<T, String>>?.asFragmentExtras(): FragmentNavigator.Extras {
    if (isNullOrEmpty()) {
        return FragmentNavigator.Extras.Builder().build()
    }
    return FragmentNavigatorExtras(*this)
}
