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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.ssilencce.R

/** Statistic family of an achievement, used to pick the progress unit. */
enum class AchievementMetric {
    Streak,
    Hours,
    Songs,
    Artists,
    FavoriteLyric,
}

/**
 * Small local catalog of listening achievements. Everything is derived from the existing play
 * statistics; nothing is stored and no network is used.
 */
enum class ProfileAchievement(
    val key: String,
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
    val metric: AchievementMetric,
    val target: Int,
) {
    StreakWeek("streak_week", R.string.profile_achievement_streak_week, R.drawable.ic_event_24dp, AchievementMetric.Streak, 7),
    StreakMonth("streak_month", R.string.profile_achievement_streak_month, R.drawable.ic_event_24dp, AchievementMetric.Streak, 30),
    StreakCentury("streak_century", R.string.profile_achievement_streak_century, R.drawable.ic_event_24dp, AchievementMetric.Streak, 100),
    Hours10("hours_10", R.string.profile_achievement_hours_10, R.drawable.ic_timer_24dp, AchievementMetric.Hours, 10),
    Hours100("hours_100", R.string.profile_achievement_hours_100, R.drawable.ic_timer_24dp, AchievementMetric.Hours, 100),
    Hours500("hours_500", R.string.profile_achievement_hours_500, R.drawable.ic_timer_24dp, AchievementMetric.Hours, 500),
    Songs100("songs_100", R.string.profile_achievement_songs_100, R.drawable.ic_music_note_24dp, AchievementMetric.Songs, 100),
    Songs1000("songs_1000", R.string.profile_achievement_songs_1000, R.drawable.ic_music_note_24dp, AchievementMetric.Songs, 1000),
    Artists50("artists_50", R.string.profile_achievement_artists_50, R.drawable.ic_artist_24dp, AchievementMetric.Artists, 50),
    FavoriteLyric("favorite_lyric", R.string.profile_achievement_favorite_lyric, R.drawable.ic_push_pin_24dp, AchievementMetric.FavoriteLyric, 1),
}

/** Inputs of [AchievementCatalog.evaluate]. */
@Immutable
data class AchievementMetrics(
    val longestStreakDays: Int = 0,
    val listeningTimeMs: Long = 0L,
    val distinctSongs: Int = 0,
    val distinctArtists: Int = 0,
    val hasFavoriteLyric: Boolean = false,
)

/** Current value, earned state and progress of one catalog entry. */
@Immutable
data class AchievementStatus(
    val achievement: ProfileAchievement,
    val current: Long,
    val earned: Boolean,
) {
    val progress: Float
        get() = (current.toFloat() / achievement.target.coerceAtLeast(1)).coerceIn(0f, 1f)
}

object AchievementCatalog {
    fun evaluate(metrics: AchievementMetrics): List<AchievementStatus> =
        ProfileAchievement.entries.map { achievement ->
            val current =
                when (achievement.metric) {
                    AchievementMetric.Streak -> metrics.longestStreakDays.toLong()
                    AchievementMetric.Hours -> metrics.listeningTimeMs / MILLIS_PER_HOUR
                    AchievementMetric.Songs -> metrics.distinctSongs.toLong()
                    AchievementMetric.Artists -> metrics.distinctArtists.toLong()
                    AchievementMetric.FavoriteLyric -> if (metrics.hasFavoriteLyric) 1L else 0L
                }
            AchievementStatus(
                achievement = achievement,
                current = current.coerceAtLeast(0L),
                earned = current >= achievement.target,
            )
        }

    private const val MILLIS_PER_HOUR = 3_600_000L
}
