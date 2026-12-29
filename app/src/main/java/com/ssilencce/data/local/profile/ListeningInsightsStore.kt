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

package com.ssilencce.data.local.profile

import com.ssilencce.core.model.profile.AchievementMetrics
import com.ssilencce.data.local.room.ArtistFirstPlay
import com.ssilencce.data.local.room.HourWeekdayPlayCount
import com.ssilencce.data.local.room.PlayCountDao
import com.ssilencce.data.local.room.PlayEventDao
import com.ssilencce.data.local.room.PlayedMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZonedDateTime

/** Calendar-year listening recap inputs. Weekdays are ISO (1 = Monday .. 7 = Sunday). */
data class YearListeningOverview(
    val year: Int,
    val startMillis: Long = 0L,
    val endMillis: Long = 0L,
    val listeningTimeMs: Long = 0L,
    val playCount: Long = 0L,
    val newArtists: Int = 0,
    val firstNewArtist: ArtistFirstPlay? = null,
    val peak: HourWeekdayPlayCount? = null,
)

/** Everything a month or year recap needs from the play-event tables, in one snapshot. */
data class PeriodListeningOverview(
    val startMillis: Long,
    val endMillis: Long,
    val listeningTimeMs: Long = 0L,
    val playCount: Long = 0L,
    val distinctSongs: Int = 0,
    val discoveredArtists: List<ArtistFirstPlay> = emptyList(),
    val playedDays: List<String> = emptyList(),
    val peak: HourWeekdayPlayCount? = null,
)

/** Lifetime and current-year achievement inputs. */
data class AchievementSnapshot(
    val lifetime: AchievementMetrics = AchievementMetrics(),
    val year: AchievementMetrics = AchievementMetrics(),
)

/**
 * Read-only statistics used by the profile insights (recap, achievements, heatmap and discovery
 * dates). Every query runs on [Dispatchers.IO] and only while the profile is open; nothing is
 * cached or scheduled in the background.
 */
class ListeningInsightsStore(
    private val playEventDao: PlayEventDao,
    private val playCountDao: PlayCountDao,
) {
    suspend fun yearOverview(
        year: Int,
        artists: ProfileArtistResolver,
        now: ZonedDateTime = ZonedDateTime.now(),
        firstPlays: List<ArtistFirstPlay>? = null,
    ): YearListeningOverview =
        withContext(Dispatchers.IO) {
            val start = yearStart(year, now.zone)
            val end = yearStart(year + 1, now.zone)
            val resolved = firstPlays ?: artists.expandFirstPlays(playEventDao.artistFirstPlaysBySong())
            val discovered = resolved.discoveriesBetween(start, end)
            YearListeningOverview(
                year = year,
                startMillis = start,
                endMillis = end,
                listeningTimeMs = playEventDao.listeningTimeBetween(start, end),
                playCount = playEventDao.playCountBetween(start, end),
                newArtists = discovered.size,
                firstNewArtist = discovered.firstOrNull(),
                peak = playEventDao.hourWeekdayPlays(start, end).toHeatmap().peak(),
            )
        }

    /**
     * All-time first recorded plays resolved to split artists from the current library songs
     * (recorded legacy strings only for songs no longer in the library).
     */
    suspend fun artistFirstPlays(artists: ProfileArtistResolver): List<ArtistFirstPlay> = withContext(Dispatchers.IO) { artists.expandFirstPlays(playEventDao.artistFirstPlaysBySong()) }

    /** All-time heatmap cells, ISO weekdays, empty when no play events exist. */
    suspend fun heatmap(): List<HourWeekdayPlayCount> = withContext(Dispatchers.IO) { playEventDao.hourWeekdayPlays(0L, Long.MAX_VALUE).toHeatmap() }

    /**
     * Snapshot of every play event in the range. Used by the month/year recaps; all queries run
     * on IO and nothing is cached by the store.
     */
    suspend fun periodOverview(
        startMillis: Long,
        endMillis: Long,
        artists: ProfileArtistResolver,
        firstPlays: List<ArtistFirstPlay>? = null,
    ): PeriodListeningOverview =
        withContext(Dispatchers.IO) {
            val resolved = firstPlays ?: artists.expandFirstPlays(playEventDao.artistFirstPlaysBySong())
            PeriodListeningOverview(
                startMillis = startMillis,
                endMillis = endMillis,
                listeningTimeMs = playEventDao.listeningTimeBetween(startMillis, endMillis),
                playCount = playEventDao.playCountBetween(startMillis, endMillis),
                distinctSongs = playEventDao.distinctSongCountBetween(startMillis, endMillis),
                discoveredArtists = resolved.discoveriesBetween(startMillis, endMillis),
                playedDays = playEventDao.playedDaysBetween(startMillis, endMillis),
                peak = playEventDao.hourWeekdayPlays(startMillis, endMillis).toHeatmap().peak(),
            )
        }

    /** Local calendar months with at least one play, newest first, for the recap hub. */
    suspend fun playedMonths(): List<PlayedMonth> = withContext(Dispatchers.IO) { playEventDao.playedMonths() }

    /** Most recently discovered artists (resolved split names), newest first. */
    suspend fun recentDiscoveries(
        limit: Int,
        artists: ProfileArtistResolver,
        firstPlays: List<ArtistFirstPlay>? = null,
    ): List<ArtistFirstPlay> =
        withContext(Dispatchers.IO) {
            val resolved = firstPlays ?: artists.expandFirstPlays(playEventDao.artistFirstPlaysBySong())
            resolved
                .sortedWith(compareByDescending<ArtistFirstPlay> { it.firstPlayedAt }.thenBy { it.artistName })
                .take(limit.coerceAtLeast(0))
        }

    suspend fun achievements(
        hasFavoriteLyric: Boolean,
        artists: ProfileArtistResolver,
        year: Int = LocalDate.now().year,
        now: ZonedDateTime = ZonedDateTime.now(),
        firstPlays: List<ArtistFirstPlay>? = null,
    ): AchievementSnapshot =
        withContext(Dispatchers.IO) {
            val start = yearStart(year, now.zone)
            val end = yearStart(year + 1, now.zone)
            val resolved = firstPlays ?: artists.expandFirstPlays(playEventDao.artistFirstPlaysBySong())
            val yearDiscovered = resolved.discoveriesBetween(start, end)
            AchievementSnapshot(
                lifetime =
                    AchievementMetrics(
                        longestStreakDays = longestStreak(playEventDao.playedDays()),
                        listeningTimeMs = playCountDao.totalListeningTime(),
                        distinctSongs = playEventDao.distinctSongCount(),
                        distinctArtists = resolved.size,
                        hasFavoriteLyric = hasFavoriteLyric,
                    ),
                year =
                    AchievementMetrics(
                        longestStreakDays = longestStreak(playEventDao.playedDaysBetween(start, end)),
                        listeningTimeMs = playEventDao.listeningTimeBetween(start, end),
                        distinctSongs = playEventDao.distinctSongCountBetween(start, end),
                        distinctArtists = yearDiscovered.size,
                        // The pinned line has no timestamp, so a pinned line counts for the year too.
                        hasFavoriteLyric = hasFavoriteLyric,
                    ),
            )
        }

    suspend fun songFirstPlayed(songIds: Collection<Long>): Map<Long, Long> =
        withContext(Dispatchers.IO) {
            if (songIds.isEmpty()) return@withContext emptyMap()
            playEventDao.songFirstPlays(songIds.distinct()).associate { it.songId to it.firstPlayedAt }
        }

    private fun List<ArtistFirstPlay>.discoveriesBetween(
        startMillis: Long,
        endMillis: Long,
    ): List<ArtistFirstPlay> =
        filter { it.firstPlayedAt >= startMillis && it.firstPlayedAt < endMillis }
            .sortedWith(compareBy<ArtistFirstPlay> { it.firstPlayedAt }.thenBy { it.artistName })

    /** SQLite weekdays are 0 = Sunday; the profile uses ISO 1 = Monday .. 7 = Sunday. */
    private fun List<HourWeekdayPlayCount>.toHeatmap(): List<HourWeekdayPlayCount> = map { it.copy(weekday = if (it.weekday == 0) 7 else it.weekday) }

    /** Peak cell, ties resolved by the earliest weekday and hour. */
    private fun List<HourWeekdayPlayCount>.peak(): HourWeekdayPlayCount? =
        maxWithOrNull(compareBy<HourWeekdayPlayCount> { it.playCount }.thenByDescending { it.weekday }.thenByDescending { it.hour })
            ?.takeIf { it.playCount > 0 }

    companion object {
        fun yearStart(
            year: Int,
            zone: java.time.ZoneId,
        ): Long =
            LocalDate
                .of(year, 1, 1)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()

        /** Longest run of consecutive played days, 0 when there are no days. */
        fun longestStreak(playedDays: Collection<String>): Int {
            if (playedDays.isEmpty()) return 0
            val days =
                playedDays
                    .mapNotNullTo(HashSet()) { runCatching { LocalDate.parse(it) }.getOrNull() }
                    .sorted()
            if (days.isEmpty()) return 0
            var longest = 1
            var current = 1
            days.zipWithNext { previous, next ->
                if (previous.plusDays(1) == next) {
                    current++
                    if (current > longest) longest = current
                } else {
                    current = 1
                }
            }
            return longest
        }
    }
}
