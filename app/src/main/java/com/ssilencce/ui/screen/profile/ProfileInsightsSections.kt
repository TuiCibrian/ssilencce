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

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.profile.AchievementMetric
import com.ssilencce.core.model.profile.AchievementStatus
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** Year in music entry card. Opens the full-screen recap story. */
@Composable
fun ProfileYearInMusicCard(
    recap: ProfileRecap,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val aurora = Preferences.isAuroraAppearance
    val hours = recap.listeningTimeMs.asReadableDuration(readableFormat = true)
    val plays = pluralStringResource(R.plurals.x_plays, recap.playCount.toInt(), recap.playCount.toInt())
    val openLabel = stringResource(R.string.profile_recap_open)
    ProfileGlassCard(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = .07f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_trending_up_24dp),
                        contentDescription = null,
                        tint = if (aurora) AuroraDesign.foreground else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        text = stringResource(R.string.profile_section_year_in_music),
                        style = MaterialTheme.typography.labelMedium,
                        color = profileMutedColor(),
                    )
                    Text(
                        text = stringResource(R.string.profile_recap_card_title, recap.year),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.profile_recap_card_hub_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = profileMutedColor(),
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right_24dp),
                    contentDescription = null,
                    tint = profileMutedColor(),
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            if (recap.hasData) {
                Text(
                    text = hours,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = plays,
                    style = MaterialTheme.typography.bodyMedium,
                    color = profileMutedColor(),
                )
                val topSong = recap.topSong
                if (topSong != null) {
                    val artist = topSong.artistName
                    Text(
                        text =
                            if (artist.isBlank()) {
                                stringResource(R.string.profile_recap_card_top_song_only, topSong.song.title)
                            } else {
                                stringResource(R.string.profile_recap_card_top_song, topSong.song.title, artist)
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.profile_recap_card_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = profileMutedColor(),
                )
            }
        }
    }
}

/** Earned/locked achievement grid with per-metric progress. */
@Composable
fun ProfileAchievementsSection(
    achievements: List<AchievementStatus>,
    modifier: Modifier = Modifier,
) {
    val earned = achievements.filter { it.earned }
    val locked = achievements.filterNot { it.earned }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProfileSectionTitle(
                title = stringResource(R.string.profile_section_achievements),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.profile_achievements_summary, earned.size, achievements.size),
                style = MaterialTheme.typography.labelMedium,
                color = profileMutedColor(),
            )
        }
        if (earned.isNotEmpty()) {
            AchievementGroupTitle(stringResource(R.string.profile_achievements_earned_title))
            AchievementGrid(earned)
        }
        if (locked.isNotEmpty()) {
            AchievementGroupTitle(stringResource(R.string.profile_achievements_locked_title))
            AchievementGrid(locked)
        }
    }
}

@Composable
private fun AchievementGroupTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = profileMutedColor(),
        modifier = Modifier.padding(start = 4.dp, top = 2.dp),
    )
}

@Composable
private fun AchievementGrid(items: List<AchievementStatus>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { status ->
                    AchievementCard(
                        status = status,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AchievementCard(
    status: AchievementStatus,
    modifier: Modifier = Modifier,
) {
    val aurora = Preferences.isAuroraAppearance
    ProfileGlassCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(status.achievement.iconRes),
                    contentDescription = null,
                    tint = if (status.earned) achievementAccent() else profileMutedColor(),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(status.achievement.titleRes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (status.earned) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(10.dp))
            if (status.earned) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_24dp),
                        contentDescription = null,
                        tint = achievementAccent(),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.profile_achievement_earned),
                        style = MaterialTheme.typography.labelMedium,
                        color = achievementAccent(),
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            } else {
                Text(
                    text = achievementProgressLabel(status),
                    style = MaterialTheme.typography.labelSmall,
                    color = profileMutedColor(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                LinearProgressIndicator(
                    progress = { status.progress },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                    color = if (aurora) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    trackColor = Color.White.copy(alpha = .12f),
                )
            }
        }
    }
}

@Composable
private fun achievementProgressLabel(status: AchievementStatus): String {
    val current = status.current.coerceAtMost(status.achievement.target.toLong()).toInt()
    return when (status.achievement.metric) {
        AchievementMetric.Streak -> stringResource(R.string.profile_achievement_progress_days, current, status.achievement.target)
        AchievementMetric.Hours -> stringResource(R.string.profile_achievement_progress_hours, current, status.achievement.target)
        AchievementMetric.Songs -> stringResource(R.string.profile_achievement_progress_songs, current, status.achievement.target)
        AchievementMetric.Artists -> stringResource(R.string.profile_achievement_progress_artists, current, status.achievement.target)
        AchievementMetric.FavoriteLyric -> stringResource(R.string.profile_achievement_pin_hint)
    }
}

/** 7 x 24 monochrome heatmap of the local listening times. */
@Composable
fun ProfileWhenYouListenSection(
    cells: List<ProfileHeatmapCell>,
    modifier: Modifier = Modifier,
) {
    val locale = LocalResources.current.configuration.locales[0]
    val peak =
        remember(cells) {
            cells
                .maxWithOrNull(
                    compareBy<ProfileHeatmapCell> { it.playCount }
                        .thenByDescending { it.weekday }
                        .thenByDescending { it.hour },
                )?.takeIf { it.playCount > 0 }
        }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ProfileSectionTitle(stringResource(R.string.profile_section_when_you_listen))
        if (cells.isEmpty() || peak == null) {
            ProfileEmptyCard(
                title = stringResource(R.string.profile_when_you_listen_empty_title),
                summary = stringResource(R.string.profile_when_you_listen_empty_summary),
            )
        } else {
            ProfileGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text =
                            stringResource(
                                R.string.profile_heatmap_peak,
                                profileTimeLabel(peak.hour, locale),
                                profileWeekdayLabel(peak.weekday, locale, TextStyle.FULL),
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(14.dp))
                    ProfileHeatmap(cells = cells, locale = locale)
                    Spacer(Modifier.height(10.dp))
                    ProfileHeatmapLegend()
                }
            }
        }
    }
}

@Composable
private fun ProfileHeatmap(
    cells: List<ProfileHeatmapCell>,
    locale: Locale,
) {
    val counts = remember(cells) { cells.associateBy { it.weekday to it.hour } }
    val maxPlays = remember(cells) { cells.maxOfOrNull { it.playCount }?.coerceAtLeast(1L) ?: 1L }
    val aurora = Preferences.isAuroraAppearance
    val baseColor = if (aurora) AuroraDesign.foreground else MaterialTheme.colorScheme.onSurface
    val description = stringResource(R.string.profile_heatmap_content_description)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        for (weekday in 1..7) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = profileWeekdayLabel(weekday, locale, TextStyle.SHORT),
                    style = MaterialTheme.typography.labelSmall,
                    color = profileMutedColor(),
                    maxLines = 1,
                    modifier = Modifier.width(30.dp),
                )
                for (hour in 0..23) {
                    val count = counts[weekday to hour]?.playCount ?: 0L
                    val intensity = (count.toFloat() / maxPlays).coerceIn(0f, 1f)
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(2.dp))
                                .background(baseColor.copy(alpha = if (count > 0L) .10f + .85f * intensity else .06f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileHeatmapLegend() {
    val aurora = Preferences.isAuroraAppearance
    val baseColor = if (aurora) AuroraDesign.foreground else MaterialTheme.colorScheme.onSurface
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.profile_heatmap_less),
            style = MaterialTheme.typography.labelSmall,
            color = profileMutedColor(),
        )
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            listOf(.10f, .28f, .46f, .68f, .95f).forEach { alpha ->
                Box(
                    modifier =
                        Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(baseColor.copy(alpha = alpha)),
                )
            }
        }
        Text(
            text = stringResource(R.string.profile_heatmap_more),
            style = MaterialTheme.typography.labelSmall,
            color = profileMutedColor(),
        )
    }
}

/** Recently discovered artists with their first-play date. */
@Composable
fun ProfileDiscoveriesSection(
    discoveries: List<ProfileDiscovery>,
    imageRevision: Long = 0L,
    modifier: Modifier = Modifier,
) {
    if (discoveries.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ProfileSectionTitle(stringResource(R.string.profile_discoveries_title))
        Text(
            text = stringResource(R.string.profile_discoveries_summary),
            style = MaterialTheme.typography.bodySmall,
            color = profileMutedColor(),
        )
        ProfileGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                discoveries.forEach { discovery ->
                    DiscoveryRow(discovery, imageRevision)
                }
            }
        }
    }
}

@Composable
private fun DiscoveryRow(
    discovery: ProfileDiscovery,
    imageRevision: Long,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = .07f)),
            contentAlignment = Alignment.Center,
        ) {
            ProfileArtistImage(
                artist = discovery.artist,
                revision = imageRevision,
                modifier = Modifier.fillMaxSize(),
                iconSize = 18.dp,
            )
        }
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                text = discovery.artistName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ProfileSinceLabel(discovery.firstPlayedAt)
        }
    }
}

/** "Since <date>" label of a discovery row, empty when the timestamp is unknown. */
@Composable
fun ProfileSinceLabel(
    timestamp: Long?,
    modifier: Modifier = Modifier,
) {
    val date = profileDateLabel(timestamp)
    if (date != null) {
        Text(
            text = stringResource(R.string.profile_since_date, date),
            style = MaterialTheme.typography.bodySmall,
            color = profileMutedColor(),
            modifier = modifier,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Localized short date of a discovery timestamp, or null while it is unknown. */
@Composable
fun profileDateLabel(timestamp: Long?): String? {
    if (timestamp == null || timestamp <= 0L) return null
    val locale = LocalResources.current.configuration.locales[0]
    return remember(timestamp, locale) {
        DateTimeFormatter
            .ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(locale)
            .format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))
    }
}

@Composable
fun profileTimeLabel(
    hour: Int,
    locale: Locale,
): String {
    val context = LocalContext.current
    val is24Hour = DateFormat.is24HourFormat(context)
    return remember(hour, locale, is24Hour) {
        val pattern = if (is24Hour) "HH:mm" else "h:mm a"
        LocalTime.of(hour.coerceIn(0, 23), 0).format(DateTimeFormatter.ofPattern(pattern, locale))
    }
}

@Composable
fun profileWeekdayLabel(
    weekday: Int,
    locale: Locale,
    style: TextStyle,
): String =
    remember(weekday, locale, style) {
        DayOfWeek.of(weekday.coerceIn(1, 7)).getDisplayName(style, locale)
    }

@Composable
private fun achievementAccent(): Color = if (Preferences.isAuroraAppearance) AuroraDesign.foreground else MaterialTheme.colorScheme.primary
