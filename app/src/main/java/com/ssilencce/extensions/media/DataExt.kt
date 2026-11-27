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

package com.ssilencce.extensions.media

import android.content.Context
import android.text.SpannableString
import androidx.core.text.buildSpannedString
import com.ssilencce.R
import com.ssilencce.core.model.ArtistNamePolicy
import com.ssilencce.core.model.WebSearchEngine
import com.ssilencce.core.model.list.SongListDisplayPolicy
import com.ssilencce.core.model.list.SongTitleMode
import com.ssilencce.core.model.sort.SortKey
import com.ssilencce.data.local.ReplayGainTagExtractor
import com.ssilencce.data.local.room.PlaylistEntity
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.plurals
import com.ssilencce.extensions.resources.textColorPrimary
import com.ssilencce.extensions.resources.textColorSecondary
import com.ssilencce.extensions.resources.toForegroundColorSpan
import com.ssilencce.extensions.utilities.DEFAULT_INFO_DELIMITER
import com.ssilencce.extensions.utilities.buildInfoString
import com.ssilencce.util.Preferences
import com.ssilencce.util.TagWebsiteFilter
import java.text.DateFormat
import java.util.Date
import java.util.Locale

fun Album.isArtistNameUnknown() = albumArtistName().isArtistNameUnknown()

fun Album.displayName(): String = TagWebsiteFilter.forEverywhere(name) ?: name

fun Album.albumArtistName() = if (albumArtistName.isNullOrBlank()) artistName else albumArtistName

fun Album.displayArtistName() = albumArtistName().displayArtistName()

fun Album.albumInfo(): String =
    when {
        year > 0 -> buildInfoString(displayArtistName(), year.toString())
        else -> displayArtistName()
    }

fun Album.songCountStr(context: Context) = songCount.asNumberOfSongs(context)

fun Artist.artistInfo(context: Context): String =
    if (albumCount > 0) {
        buildInfoString(albumCountStr(context), songCountStr(context))
    } else {
        buildInfoString(songCountStr(context))
    }

fun Artist.albumCountStr(context: Context) = context.plurals(R.plurals.x_albums, albumCount)

fun Artist.songCountStr(context: Context): String = songCount.asNumberOfSongs(context)

fun Artist.displayName() = name.displayArtistName()

fun List<Song>.getSpannedTitles(context: Context): List<CharSequence> {
    val primaryColorSpan = context.textColorPrimary().toForegroundColorSpan()
    val secondaryColorSpan = context.textColorSecondary().toForegroundColorSpan()

    return map {
        buildSpannedString {
            append(
                SpannableString(it.displayTitle()).also { title ->
                    title.setSpan(primaryColorSpan, 0, title.length, 0)
                },
            )
            append(DEFAULT_INFO_DELIMITER)
            append(
                SpannableString(it.displayArtistName()).also { artistName ->
                    artistName.setSpan(secondaryColorSpan, 0, artistName.length, 0)
                },
            )
        }
    }
}

fun List<Song>.playlistInfo(context: Context) = buildInfoString(songCountStr(context), songsDurationStr())

fun List<Song>.songsDurationStr() = sumOf { it.duration }.asReadableDuration()

fun List<Song>.songCountStr(context: Context) = size.asNumberOfSongs(context)

fun List<Song>.indexOfSong(songId: Long): Int = indexOfFirst { song -> song.id == songId }

fun Song.isArtistNameUnknown() = resolvedArtistName().isArtistNameUnknown()

/** Song title used by library lists; respects the "Everywhere" website-info mode. */
fun Song.displayTitle(): String = TagWebsiteFilter.forEverywhere(title) ?: title

/** Album name used by library lists; respects the "Everywhere" website-info mode. */
fun Song.displayAlbumName(): String = TagWebsiteFilter.forEverywhere(albumName) ?: albumName

/**
 * Song row title resolved through [SongListDisplayPolicy] and then filtered for display.
 * File-name based rows are left untouched because the option only targets tag values.
 */
fun Song.listTitle(
    sortKey: SortKey?,
    mode: SongTitleMode,
): String {
    val raw = SongListDisplayPolicy.title(this, sortKey, mode)
    val usesFileName = mode == SongTitleMode.FileName || (mode == SongTitleMode.FollowSort && sortKey == SortKey.FileName)
    return if (usesFileName) raw else TagWebsiteFilter.forEverywhere(raw) ?: raw
}

/** Song title used by now playing surfaces; respects both "Current song only" and "Everywhere". */
fun Song.nowPlayingTitle(): String = TagWebsiteFilter.forNowPlaying(title) ?: title

/** Artist name used by now playing surfaces; respects both "Current song only" and "Everywhere". */
fun Song.nowPlayingArtistName(): String {
    val artist = displayArtistName()
    return TagWebsiteFilter.forNowPlaying(artist) ?: artist
}

/** Album name used by now playing surfaces. */
fun Song.nowPlayingAlbumName(): String = TagWebsiteFilter.forNowPlaying(albumName) ?: albumName

fun Song.resolvedArtistName(): String =
    ArtistNamePolicy.resolve(
        artistName = artistName,
        albumArtistName = albumArtistName,
        useAlbumArtistFallback = Preferences.useAlbumArtistIfArtistMissing,
    )

fun Song.displayArtistName() = resolvedArtistName().displayArtistName()

fun Song.albumArtistName() = if (albumArtistName.isNullOrBlank()) artistName else albumArtistName!!

fun Song.songDurationStr() = duration.asReadableDuration()

fun Song.searchQuery(engine: WebSearchEngine): String {
    val searchQuery =
        when (engine) {
            WebSearchEngine.Google, WebSearchEngine.YouTube -> {
                if (isArtistNameUnknown()) title else "${resolvedArtistName()} $title"
            }

            WebSearchEngine.LastFm, WebSearchEngine.Wikipedia -> {
                if (isArtistNameUnknown()) {
                    title
                } else if (albumArtistName.isNullOrEmpty()) {
                    resolvedArtistName().extractMainArtistName()
                } else {
                    albumArtistName!!
                }
            }
        }
    return engine.getURLForQuery(searchQuery)
}

fun Song.songInfo(): String = buildInfoString(songDurationStr(), displayArtistName())

fun Song.listDateModified(context: Context): String {
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    return DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(dateModified)
}

fun Song.listDateAdded(context: Context): String {
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    return DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(dateAdded * 1000))
}

fun Song.replayGainStr(context: Context): String? {
    val rg = ReplayGainTagExtractor.getReplayGain(this)
    val builder = StringBuilder()
    rg.trackGain?.let { gain ->
        builder.append(String.format(Locale.ROOT, "%s: %.2f dB", context.getString(R.string.track), gain))
    }
    rg.albumGain?.let { gain ->
        if (builder.isNotEmpty()) {
            builder.append(" - ")
        }

        builder.append(String.format(Locale.ROOT, "%s: %.2f dB", context.getString(R.string.album), gain))
    }
    val replayGainValues = builder.toString()
    return replayGainValues.ifEmpty { null }
}

fun PlaylistEntity.isFavorites(context: Context) = playlistName == context.getString(R.string.favorites_label)
