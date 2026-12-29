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

package com.ssilencce.core.model.profile

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.ZonedDateTime

/** Calendar window covered by a recap. */
enum class RecapScope {
    Month,
    Year,
}

/**
 * One recap window. Months are identified by a 1-based month, years by themselves; the actual
 * millisecond range is derived from the device zone and the current time by [range].
 */
data class RecapPeriod(
    val scope: RecapScope,
    val year: Int,
    val month: Int = 1,
) {
    init {
        require(scope == RecapScope.Year || month in 1..12) { "Invalid recap month $month" }
    }

    /** Stable cache key, e.g. `2026-11` or `2026`. */
    val key: String
        get() =
            when (scope) {
                RecapScope.Month -> "$year-${month.toString().padStart(2, '0')}"
                RecapScope.Year -> year.toString()
            }

    /** Comparable ordering position, used to filter past month lists. */
    val sortKey: Int
        get() = year * MONTHS_PER_YEAR + if (scope == RecapScope.Month) month else 0

    companion object {
        private const val MONTHS_PER_YEAR = 12

        fun month(
            year: Int,
            month: Int,
        ): RecapPeriod = RecapPeriod(scope = RecapScope.Month, year = year, month = month)

        fun year(year: Int): RecapPeriod = RecapPeriod(scope = RecapScope.Year, year = year)

        /** The completed month before [today], the featured monthly recap. */
        fun previousMonth(today: LocalDate = LocalDate.now()): RecapPeriod =
            if (today.monthValue <= 1) {
                month(today.year - 1, MONTHS_PER_YEAR)
            } else {
                month(today.year, today.monthValue - 1)
            }

        fun currentYear(today: LocalDate = LocalDate.now()): RecapPeriod = year(today.year)
    }
}

/** Inclusive start and exclusive end of a recap period in epoch milliseconds. */
data class RecapRange(
    val startMillis: Long,
    val endMillis: Long,
)

/**
 * Local-time range of [this] period. A month covers its full calendar window (clamped to now for
 * the current month). The current year covers January 1 until now, and the full calendar year from
 * December 1; past years always cover the full year.
 */
fun RecapPeriod.range(now: ZonedDateTime = ZonedDateTime.now()): RecapRange {
    val zone = now.zone
    val nowMillis = now.toInstant().toEpochMilli()
    return when (scope) {
        RecapScope.Month -> {
            val startDate = LocalDate.of(year, month, 1)
            val startMillis = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
            val nextMonthMillis =
                startDate
                    .plusMonths(1)
                    .atStartOfDay(zone)
                    .toInstant()
                    .toEpochMilli()
            val endMillis = minOf(nextMonthMillis, nowMillis + 1L).coerceAtLeast(startMillis)
            RecapRange(startMillis = startMillis, endMillis = endMillis)
        }

        RecapScope.Year -> {
            val startMillis =
                LocalDate
                    .of(year, 1, 1)
                    .atStartOfDay(zone)
                    .toInstant()
                    .toEpochMilli()
            val endMillis =
                if (isFullYear(now.toLocalDate())) {
                    LocalDate
                        .of(year + 1, 1, 1)
                        .atStartOfDay(zone)
                        .toInstant()
                        .toEpochMilli()
                } else {
                    nowMillis + 1L
                }
            RecapRange(startMillis = startMillis, endMillis = endMillis)
        }
    }
}

/** True for a past year or from December 1 of the current year. */
fun RecapPeriod.isFullYear(today: LocalDate = LocalDate.now()): Boolean = scope == RecapScope.Year && (year < today.year || (year == today.year && today.monthValue >= 12))

/** Serializable artist image identity of a recap artist row (same pipeline as the Artists list). */
@Serializable
data class RecapArtistImageRef(
    val id: Long,
    val name: String,
    val coverAlbumId: Long? = null,
)

/** A row of a recap list page. Covers are album or artist images resolved when available. */
@Serializable
data class RecapStoryRow(
    val title: String,
    val subtitle: String? = null,
    val caption: String? = null,
    val coverAlbumId: Long? = null,
    val artistImage: RecapArtistImageRef? = null,
)

/**
 * Serializable text content of one recap story page. The same content renders the full-screen
 * story preview, the exported image and the image editor prefill.
 */
@Serializable
data class RecapPageContent(
    val eyebrow: String,
    val headline: String,
    val body: String = "",
    val detail: String? = null,
    val pageLabel: String = "",
    val rows: List<RecapStoryRow> = emptyList(),
)
