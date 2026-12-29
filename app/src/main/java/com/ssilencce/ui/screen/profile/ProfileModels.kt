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

package com.ssilencce.ui.screen.profile

import com.ssilencce.core.model.profile.AchievementStatus
import com.ssilencce.core.model.profile.ProfileAchievement
import com.ssilencce.core.model.profile.ProfileSection
import com.ssilencce.core.model.profile.ProfileSectionState
import com.ssilencce.core.model.profile.RecapPeriod
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.FavoriteLyricLine
import com.ssilencce.data.model.ListeningPeriod
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.UserProfile

data class ProfileHeaderSummary(
    val profile: UserProfile = UserProfile.Empty,
    val totalListeningTimeMs: Long = 0L,
    val currentStreakDays: Int = 0,
    val loaded: Boolean = false,
) {
    val hasProfile: Boolean
        get() = profile.hasIdentity || profile.hasAvatar
}

data class ProfileStats(
    val totalListeningTimeMs: Long = 0L,
    val currentStreakDays: Int = 0,
    val librarySongCount: Int = 0,
)

/** A played song rebound to the current library song (or its stored fallback) with resolved artist display. */
data class ProfilePlayedSong(
    val song: Song,
    /** Resolved display artist: current tags through TagSplitResolver, legacy split for missing songs. */
    val artistName: String,
    val playCount: Long,
)

data class ProfileRankedSong(
    val song: Song,
    val artistName: String = "",
    val playCount: Long,
    /** First recorded play, used for the "Since …" discovery label. */
    val firstPlayedAt: Long? = null,
)

data class ProfileRankedAlbum(
    val albumId: Long,
    val name: String,
    val artistName: String,
    val playCount: Long,
)

data class ProfileRankedArtist(
    val name: String,
    /** Current-library (or synthetic fallback) artist model used by the artist image pipeline. */
    val artist: Artist? = null,
    val playCount: Long,
    /** First recorded play, used for the "Since …" discovery label. */
    val firstPlayedAt: Long? = null,
)

data class ProfileRankedGenre(
    val name: String,
    val playCount: Long,
)

data class ProfileFavorites(
    val topSong: ProfileRankedSong? = null,
    val topAlbum: ProfileRankedAlbum? = null,
    val topArtist: ProfileRankedArtist? = null,
    val topGenre: ProfileRankedGenre? = null,
)

data class ProfileTopLists(
    val songs: List<ProfileRankedSong> = emptyList(),
    val artists: List<ProfileRankedArtist> = emptyList(),
    val albums: List<ProfileRankedAlbum> = emptyList(),
)

/** One hour x weekday heatmap cell. [weekday] is ISO: 1 = Monday .. 7 = Sunday. */
data class ProfileHeatmapCell(
    val weekday: Int,
    val hour: Int,
    val playCount: Long,
)

/** First recorded play of an artist, shown in the Discoveries list. */
data class ProfileDiscovery(
    val artistName: String,
    val artist: Artist? = null,
    val firstPlayedAt: Long,
)

/** Inputs of one month or year recap. All values are pre-computed while its screen is open. */
data class ProfileRecap(
    val period: RecapPeriod = RecapPeriod.currentYear(),
    val hasData: Boolean = false,
    val listeningTimeMs: Long = 0L,
    val playCount: Long = 0L,
    val topSongs: List<ProfileRankedSong> = emptyList(),
    val topArtists: List<ProfileRankedArtist> = emptyList(),
    val topAlbums: List<ProfileRankedAlbum> = emptyList(),
    val discoveries: List<ProfileDiscovery> = emptyList(),
    val newArtists: Int = 0,
    val firstNewArtist: String? = null,
    val firstNewArtistDate: Long? = null,
    val peakHour: Int? = null,
    val peakWeekday: Int? = null,
    val streakDays: Int = 0,
    val earnedAchievements: List<AchievementStatus> = emptyList(),
    val totalAchievements: Int = ProfileAchievement.entries.size,
) {
    val year: Int
        get() = period.year

    val topSong: ProfileRankedSong?
        get() = topSongs.firstOrNull()
}

/** Lightweight card of one recap period in the hub. [listeningTimeMs] is null for past rows. */
data class ProfileRecapSummary(
    val period: RecapPeriod,
    val hasData: Boolean = false,
    val listeningTimeMs: Long? = null,
    val playCount: Long = 0L,
)

/** Featured and browsable periods of the recap hub. */
data class ProfileRecapHub(
    val previousMonth: ProfileRecapSummary,
    val year: ProfileRecapSummary,
    val pastMonths: List<ProfileRecapSummary> = emptyList(),
    val pastYears: List<ProfileRecapSummary> = emptyList(),
) {
    val hasAnyData: Boolean
        get() = previousMonth.hasData || year.hasData || pastMonths.isNotEmpty() || pastYears.isNotEmpty()
}

data class ProfileRecapHubUiState(
    val loading: Boolean = true,
    val hub: ProfileRecapHub? = null,
)

/** The story reader of one period. [recap] is null while the on-demand computation runs. */
data class ProfileRecapReaderState(
    val period: RecapPeriod,
    val loading: Boolean = true,
    val recap: ProfileRecap? = null,
)

data class ProfileUiState(
    val loading: Boolean = true,
    val profile: UserProfile = UserProfile.Empty,
    val stats: ProfileStats = ProfileStats(),
    val favorites: ProfileFavorites = ProfileFavorites(),
    val topLists: ProfileTopLists = ProfileTopLists(),
    val period: ListeningPeriod = ListeningPeriod.AllTime,
    val topLoading: Boolean = false,
    val saving: Boolean = false,
    val sections: List<ProfileSection> = ProfileSectionState.default().visibleSections(),
    /** Clamped artwork color for the profile header, or null while the option is off. */
    val headerTint: Int? = null,
    /** Custom artist image revision, part of artist image request keys for live refreshes. */
    val artistImageRevision: Long = 0L,
    val favoriteLyrics: List<FavoriteLyricLine> = emptyList(),
    val achievements: List<AchievementStatus> = emptyList(),
    val heatmap: List<ProfileHeatmapCell> = emptyList(),
    val discoveries: List<ProfileDiscovery> = emptyList(),
    val recap: ProfileRecap = ProfileRecap(),
)
