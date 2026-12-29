/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of
 * the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.profile

import com.ssilencce.core.model.TagSplitField
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.TagSplitSettings
import com.ssilencce.data.local.profile.ProfileArtistAggregate
import java.time.LocalDate

/** Pure derivations used by the profile screen, kept independent from Android and Room. */
object ProfileStatistics {
    /** Legacy no-split snapshot used when a caller does not supply tag-split settings. */
    private val NO_SPLIT_SETTINGS = TagSplitSettings(emptySet(), emptyList())

    /**
     * A current streak still counts when the last played day is yesterday; it breaks only when a
     * whole day was missed.
     */
    fun currentStreak(
        playedDays: List<String>,
        today: LocalDate = LocalDate.now(),
    ): Int {
        if (playedDays.isEmpty()) return 0
        val days = playedDays.mapNotNullTo(HashSet()) { runCatching { LocalDate.parse(it) }.getOrNull() }
        var cursor = if (today in days) today else today.minusDays(1)
        if (cursor !in days) return 0
        var streak = 0
        while (cursor in days) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun rankedSongs(
        stats: List<ProfilePlayedSong>,
        limit: Int,
    ): List<ProfileRankedSong> =
        stats
            .asSequence()
            .filter { it.playCount > 0 }
            .take(limit)
            .map { ProfileRankedSong(song = it.song, artistName = it.artistName, playCount = it.playCount) }
            .toList()

    fun rankedAlbums(
        stats: List<ProfilePlayedSong>,
        limit: Int,
    ): List<ProfileRankedAlbum> =
        stats
            .groupBy { it.song.albumId }
            .map { (albumId, songs) ->
                val first = songs.first()
                ProfileRankedAlbum(
                    albumId = albumId,
                    name = first.song.albumName,
                    artistName = first.artistName,
                    playCount = songs.sumOf { it.playCount },
                )
            }.sortedWith(compareByDescending<ProfileRankedAlbum> { it.playCount }.thenBy { it.name })
            .take(limit)

    fun rankedArtists(
        stats: List<ProfileArtistAggregate>,
        limit: Int,
    ): List<ProfileRankedArtist> =
        stats
            .asSequence()
            .filter { it.playCount > 0 }
            .sortedWith(compareByDescending<ProfileArtistAggregate> { it.playCount }.thenBy { it.name })
            .take(limit)
            .map { ProfileRankedArtist(name = it.name, artist = it.artist, playCount = it.playCount) }
            .toList()

    fun rankedGenres(
        stats: List<ProfilePlayedSong>,
        limit: Int,
        tagSplitSettings: TagSplitSettings = NO_SPLIT_SETTINGS,
    ): List<ProfileRankedGenre> = rankedGenreRows(stats, limit, tagSplitSettings)

    private fun rankedGenreRows(
        stats: List<ProfilePlayedSong>,
        limit: Int,
        tagSplitSettings: TagSplitSettings,
    ): List<ProfileRankedGenre> {
        val genreSplitEnabled = tagSplitSettings.isEnabled(TagSplitField.Genre)
        val credits = mutableListOf<Pair<String, Long>>()
        stats.forEach { stat ->
            val rawGenre =
                stat.song.genreName
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() } ?: return@forEach
            val names =
                if (genreSplitEnabled) {
                    TagSplitPolicy.split(rawGenre, tagSplitSettings).ifEmpty { listOf(rawGenre) }
                } else {
                    listOf(rawGenre)
                }
            names.forEach { credits += it to stat.playCount }
        }
        return credits
            .groupBy({ it.first }, { it.second })
            .map { (genre, counts) -> ProfileRankedGenre(genre, counts.sum()) }
            .sortedWith(compareByDescending<ProfileRankedGenre> { it.playCount }.thenBy { it.name })
            .take(limit)
    }

    fun favorites(
        songStats: List<ProfilePlayedSong>,
        artistStats: List<ProfileArtistAggregate>,
        tagSplitSettings: TagSplitSettings = NO_SPLIT_SETTINGS,
    ): ProfileFavorites =
        ProfileFavorites(
            topSong = rankedSongs(songStats, 1).firstOrNull(),
            topAlbum = rankedAlbums(songStats, 1).firstOrNull(),
            topArtist = rankedArtists(artistStats, 1).firstOrNull(),
            topGenre = rankedGenreRows(songStats, 1, tagSplitSettings).firstOrNull(),
        )
}
