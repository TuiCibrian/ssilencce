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

package com.ssilencce.data.local.repository

import com.ssilencce.core.model.ArtistNamePolicy
import com.ssilencce.core.model.ComposerNamePolicy
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.TagSplitSettings
import com.ssilencce.core.model.download.LyricsStatus
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.Song

/**
 * Song-level view of [TagSplitPolicy]. Keeps the domain policies ([ArtistNamePolicy],
 * [ComposerNamePolicy]) in one place so repository and navigation helpers disambiguate names
 * exactly the same way.
 */
object TagSplitResolver {
    fun artistNames(
        song: Song,
        settings: TagSplitSettings,
        useAlbumArtistFallback: Boolean,
    ): List<String> {
        val resolved =
            ArtistNamePolicy.resolve(
                artistName = song.artistName,
                albumArtistName = song.albumArtistName,
                useAlbumArtistFallback = useAlbumArtistFallback,
            )
        val values = TagSplitPolicy.split(resolved, settings)
        return values.ifEmpty { listOf(Artist.UNKNOWN) }
    }

    fun albumArtistNames(
        song: Song,
        settings: TagSplitSettings,
    ): List<String> = TagSplitPolicy.split(song.albumArtistName, settings)

    fun composerNames(
        song: Song,
        settings: TagSplitSettings,
    ): List<String> =
        TagSplitPolicy
            .split(song.composerName, settings)
            .mapNotNull { ComposerNamePolicy.normalize(it) }

    fun genreNames(
        song: Song,
        settings: TagSplitSettings,
    ): List<String> =
        // Legacy lyrics-status markers ("Letra a corregir" / "No sincronizado")
        // lived in TCON; they are statuses, never genres (run-12 fw2).
        TagSplitPolicy.split(song.genreName, settings).filterNot { LyricsStatus.isLyricsStatusMarker(it) }
}
