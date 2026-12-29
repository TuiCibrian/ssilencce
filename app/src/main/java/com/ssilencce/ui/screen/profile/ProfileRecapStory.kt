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

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ssilencce.R
import com.ssilencce.core.model.profile.RecapArtistImageRef
import com.ssilencce.core.model.profile.RecapPageContent
import com.ssilencce.core.model.profile.RecapScope
import com.ssilencce.core.model.profile.RecapStoryRow
import com.ssilencce.data.model.Artist
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.ui.component.compose.AuroraIconButton
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.sharecard.ProfileRecapPageSpec
import com.ssilencce.ui.component.compose.sharecard.drawProfileRecapPage
import com.ssilencce.ui.component.compose.sharecard.loadRecapArtistBitmaps
import com.ssilencce.ui.component.compose.sharecard.loadRecapCoverBitmaps
import com.ssilencce.ui.component.feedback.AuroraFeedbackWindowHost
import java.util.Locale

private const val STORY_ASPECT_RATIO = 9f / 16f
private const val RECAP_PAGE_COUNT = 8
private const val RECAP_COVER_SIZE = 320

/**
 * Full-screen story reader of one month or year recap. The recap is computed on demand by the
 * ViewModel; this screen only loads the album covers and renders the pages. The Share action of
 * every page opens the image editor prefilled with that page (video/GIF arrives with the video
 * editor; this screen never owns an export path).
 */
@Composable
fun ProfileRecapStory(
    state: ProfileRecapReaderState,
    onDismiss: () -> Unit,
    onSharePage: (RecapPageContent) -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalResources.current.configuration.locales[0]
    val appName = stringResource(R.string.app_name)
    val recap = state.recap
    var covers by remember(state.period) { mutableStateOf<Map<Long, ImageBitmap>>(emptyMap()) }
    var artistImages by remember(state.period) { mutableStateOf<Map<String, ImageBitmap>>(emptyMap()) }
    var index by remember(state.period) { mutableIntStateOf(0) }
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val previewMeasurer =
        remember(fontFamilyResolver) {
            TextMeasurer(
                defaultFontFamilyResolver = fontFamilyResolver,
                defaultDensity = Density(1f),
                defaultLayoutDirection = LayoutDirection.Ltr,
            )
        }
    val shareLabel = stringResource(R.string.profile_recap_share)
    val previousLabel = stringResource(R.string.profile_recap_previous)
    val nextLabel = stringResource(R.string.profile_recap_next)
    val closeLabel = stringResource(R.string.close_action)

    LaunchedEffect(recap) {
        if (recap == null) {
            covers = emptyMap()
            artistImages = emptyMap()
            return@LaunchedEffect
        }
        val albumIds =
            buildList {
                recap.topSongs.mapTo(this) { it.song.albumId }
                recap.topAlbums.mapTo(this) { it.albumId }
            }
        val artistRefs =
            buildList {
                recap.topArtists.mapNotNullTo(this) { it.artist?.toRecapArtistImageRef() }
                recap.discoveries.mapNotNullTo(this) { it.artist?.toRecapArtistImageRef() }
            }
        covers = loadRecapCoverBitmaps(context, albumIds, RECAP_COVER_SIZE)
        artistImages = loadRecapArtistBitmaps(context, artistRefs, RECAP_COVER_SIZE)
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (recap == null) {
                RecapLoading(state = state, closeLabel = closeLabel, onDismiss = onDismiss)
            } else {
                val pages = buildRecapPages(recap, covers, artistImages, locale, appName)
                val currentIndex = index.coerceIn(pages.indices)
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    val cardModifier =
                        if (maxWidth / maxHeight > STORY_ASPECT_RATIO) {
                            Modifier.fillMaxHeight().aspectRatio(STORY_ASPECT_RATIO)
                        } else {
                            Modifier.fillMaxWidth().aspectRatio(STORY_ASPECT_RATIO)
                        }
                    Box(modifier = cardModifier.clip(RoundedCornerShape(2.dp))) {
                        Canvas(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .semantics { contentDescription = pages[currentIndex].content.accessibilityDescription() },
                        ) {
                            drawProfileRecapPage(pages[currentIndex], previewMeasurer)
                        }
                        Row(modifier = Modifier.matchParentSize()) {
                            Box(
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .semantics { contentDescription = previousLabel }
                                        .clickable(
                                            role = Role.Button,
                                            enabled = currentIndex > 0,
                                            onClickLabel = previousLabel,
                                        ) {
                                            if (currentIndex > 0) index = currentIndex - 1
                                        },
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .semantics { contentDescription = nextLabel }
                                        .clickable(
                                            role = Role.Button,
                                            enabled = currentIndex < pages.lastIndex,
                                            onClickLabel = nextLabel,
                                        ) {
                                            if (currentIndex < pages.lastIndex) index = currentIndex + 1
                                        },
                            )
                        }
                        Row(
                            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                pages.indices.forEach { page ->
                                    Box(
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(Color.White.copy(alpha = if (page <= currentIndex) .92f else .28f)),
                                    )
                                }
                            }
                            Spacer(Modifier.size(10.dp))
                            AuroraIconButton(
                                onClick = onDismiss,
                                contentDescription = closeLabel,
                                iconRes = R.drawable.ic_close_24dp,
                                visualSize = 36.dp,
                                containerColor = Color.Black.copy(alpha = .35f),
                                contentColor = Color.White,
                            )
                        }
                        Button(
                            onClick = { onSharePage(pages[currentIndex].content) },
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_share_24dp),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(shareLabel)
                        }
                    }
                }
            }
            AuroraFeedbackWindowHost(modifier = Modifier.matchParentSize(), useWindowBaseline = true)
        }
    }
}

@Composable
private fun RecapLoading(
    state: ProfileRecapReaderState,
    closeLabel: String,
    onDismiss: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AuroraLoadingIndicator(
            modifier = Modifier.align(Alignment.Center),
            color = Color.White,
        )
        Row(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val periodLabel = recapPeriodLabel(state.period)
            Text(
                text = periodLabel,
                color = Color.White.copy(alpha = .72f),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            AuroraIconButton(
                onClick = onDismiss,
                contentDescription = closeLabel,
                iconRes = R.drawable.ic_close_24dp,
                visualSize = 36.dp,
                containerColor = Color.Black.copy(alpha = .35f),
                contentColor = Color.White,
            )
        }
    }
}

@Composable
private fun buildRecapPages(
    recap: ProfileRecap,
    covers: Map<Long, ImageBitmap>,
    artistImages: Map<String, ImageBitmap>,
    locale: Locale,
    appName: String,
): List<ProfileRecapPageSpec> {
    val periodLabel = recapPeriodLabel(recap.period)
    if (!recap.hasData) {
        val emptyBody =
            stringResource(
                if (recap.period.scope == RecapScope.Month) {
                    R.string.profile_recap_empty_body_month
                } else {
                    R.string.profile_recap_empty_body
                },
            )
        return listOf(
            ProfileRecapPageSpec(
                content =
                    RecapPageContent(
                        eyebrow = periodLabel,
                        headline = stringResource(R.string.profile_recap_empty_headline),
                        body = emptyBody,
                        pageLabel = stringResource(R.string.profile_recap_page_of, 1, 1),
                    ),
                appName = appName,
            ),
        )
    }

    val total = RECAP_PAGE_COUNT
    val hours = recap.listeningTimeMs.asReadableDuration(readableFormat = true)
    val plays = pluralStringResource(R.plurals.x_plays, recap.playCount.toInt(), recap.playCount.toInt())
    val hoursBody =
        if (recap.period.scope == RecapScope.Month) {
            stringResource(R.string.profile_recap_hours_body_month, hours, periodLabel)
        } else {
            stringResource(R.string.profile_recap_hours_body, hours)
        }
    val topSongRows =
        recap.topSongs.map { ranked ->
            RecapStoryRow(
                title = ranked.song.title.ifBlank { stringResource(R.string.profile_unknown_title) },
                subtitle = ranked.artistName.ifBlank { null },
                caption = pluralStringResource(R.plurals.x_plays, ranked.playCount.toInt(), ranked.playCount.toInt()),
                coverAlbumId = ranked.song.albumId,
            )
        }
    val topArtistRows =
        recap.topArtists.map { ranked ->
            RecapStoryRow(
                title = ranked.name,
                caption = pluralStringResource(R.plurals.x_plays, ranked.playCount.toInt(), ranked.playCount.toInt()),
                artistImage = ranked.artist?.toRecapArtistImageRef(),
            )
        }
    val topAlbumRows =
        recap.topAlbums.map { ranked ->
            RecapStoryRow(
                title = ranked.name.ifBlank { stringResource(R.string.profile_unknown_title) },
                subtitle = ranked.artistName.ifBlank { null },
                caption = pluralStringResource(R.plurals.x_plays, ranked.playCount.toInt(), ranked.playCount.toInt()),
                coverAlbumId = ranked.albumId,
            )
        }
    val discoveryRows =
        recap.discoveries.map { discovery ->
            RecapStoryRow(
                title = discovery.artistName,
                subtitle = profileDateLabel(discovery.firstPlayedAt)?.let { stringResource(R.string.profile_since_date, it) },
                artistImage = discovery.artist?.toRecapArtistImageRef(),
            )
        }
    val newArtistsHeadline = pluralStringResource(R.plurals.x_artists, recap.newArtists, recap.newArtists)
    val newArtistsBody =
        recap.firstNewArtist?.let { stringResource(R.string.profile_recap_first_new_artist, it) }
            ?: stringResource(
                if (recap.period.scope == RecapScope.Month) {
                    R.string.profile_recap_no_new_artists_month
                } else {
                    R.string.profile_recap_new_artists_empty
                },
            )
    val peakWeekday = recap.peakWeekday?.let { profileWeekdayLabel(it, locale, java.time.format.TextStyle.FULL) }
    val peakTime = recap.peakHour?.let { profileTimeLabel(it, locale) }
    val earnedTitles = recap.earnedAchievements.map { stringResource(it.achievement.titleRes) }
    val achievementsBody =
        if (earnedTitles.isEmpty()) {
            stringResource(
                if (recap.period.scope == RecapScope.Month) {
                    R.string.profile_recap_no_achievements_month
                } else {
                    R.string.profile_recap_no_achievements
                },
            )
        } else {
            earnedTitles.joinToString(" · ")
        }
    val streakHeadline = pluralStringResource(R.plurals.profile_recap_streak_days, recap.streakDays, recap.streakDays)
    val noPlays = stringResource(R.string.no_play_stats_period)

    return listOf(
        ProfileRecapPageSpec(
            content =
                RecapPageContent(
                    eyebrow = periodLabel,
                    headline = hours,
                    body = hoursBody,
                    detail = plays,
                    pageLabel = stringResource(R.string.profile_recap_page_of, 1, total),
                ),
            appName = appName,
            covers = covers,
            artistImages = artistImages,
        ),
        ProfileRecapPageSpec(
            content =
                RecapPageContent(
                    eyebrow = stringResource(R.string.profile_recap_top_songs_eyebrow),
                    headline = periodLabel,
                    body = if (topSongRows.isEmpty()) noPlays else "",
                    pageLabel = stringResource(R.string.profile_recap_page_of, 2, total),
                    rows = topSongRows,
                ),
            appName = appName,
            covers = covers,
            artistImages = artistImages,
        ),
        ProfileRecapPageSpec(
            content =
                RecapPageContent(
                    eyebrow = stringResource(R.string.profile_recap_top_artists_eyebrow),
                    headline = periodLabel,
                    body = if (topArtistRows.isEmpty()) noPlays else "",
                    pageLabel = stringResource(R.string.profile_recap_page_of, 3, total),
                    rows = topArtistRows,
                ),
            appName = appName,
            covers = covers,
            artistImages = artistImages,
        ),
        ProfileRecapPageSpec(
            content =
                RecapPageContent(
                    eyebrow = stringResource(R.string.profile_recap_top_albums_eyebrow),
                    headline = periodLabel,
                    body = if (topAlbumRows.isEmpty()) noPlays else "",
                    pageLabel = stringResource(R.string.profile_recap_page_of, 4, total),
                    rows = topAlbumRows,
                ),
            appName = appName,
            covers = covers,
            artistImages = artistImages,
        ),
        ProfileRecapPageSpec(
            content =
                RecapPageContent(
                    eyebrow = stringResource(R.string.profile_recap_new_artists_eyebrow),
                    headline = newArtistsHeadline,
                    body = newArtistsBody,
                    detail =
                        recap.firstNewArtistDate?.let { timestamp ->
                            profileDateLabel(timestamp)?.let { stringResource(R.string.profile_since_date, it) }
                        },
                    pageLabel = stringResource(R.string.profile_recap_page_of, 5, total),
                    rows = discoveryRows,
                ),
            appName = appName,
            covers = covers,
            artistImages = artistImages,
        ),
        ProfileRecapPageSpec(
            content =
                RecapPageContent(
                    eyebrow = stringResource(R.string.profile_recap_peak_eyebrow),
                    headline = peakWeekday ?: stringResource(R.string.profile_favorite_empty),
                    body = peakTime?.let { stringResource(R.string.profile_recap_peak_body, it) }.orEmpty(),
                    pageLabel = stringResource(R.string.profile_recap_page_of, 6, total),
                ),
            appName = appName,
            covers = covers,
            artistImages = artistImages,
        ),
        ProfileRecapPageSpec(
            content =
                RecapPageContent(
                    eyebrow = stringResource(R.string.profile_recap_streak_eyebrow),
                    headline = streakHeadline,
                    body = stringResource(R.string.profile_recap_streak_body),
                    pageLabel = stringResource(R.string.profile_recap_page_of, 7, total),
                ),
            appName = appName,
            covers = covers,
            artistImages = artistImages,
        ),
        ProfileRecapPageSpec(
            content =
                RecapPageContent(
                    eyebrow = stringResource(R.string.profile_recap_achievements_eyebrow),
                    headline = recap.earnedAchievements.size.toString(),
                    body = achievementsBody,
                    detail = stringResource(R.string.profile_recap_achievements_detail, recap.earnedAchievements.size, recap.totalAchievements),
                    pageLabel = stringResource(R.string.profile_recap_page_of, 8, total),
                ),
            appName = appName,
            covers = covers,
            artistImages = artistImages,
        ),
    )
}

private fun Artist.toRecapArtistImageRef(): RecapArtistImageRef {
    val albumId = safeGetFirstAlbum().safeGetFirstSong().albumId.takeIf { it > 0L }
    return RecapArtistImageRef(id = id, name = name, coverAlbumId = albumId)
}

/** Spoken summary of a rendered story page, used by TalkBack instead of the Canvas. */
private fun RecapPageContent.accessibilityDescription(): String =
    buildString {
        append(eyebrow)
        append(". ")
        append(headline)
        if (body.isNotBlank()) {
            append(". ")
            append(body)
        }
        if (!detail.isNullOrBlank()) {
            append(". ")
            append(detail)
        }
        rows.forEach { row ->
            append(". ")
            append(row.title)
            row.subtitle?.takeIf { it.isNotBlank() }?.let {
                append(", ")
                append(it)
            }
            row.caption?.takeIf { it.isNotBlank() }?.let {
                append(", ")
                append(it)
            }
        }
    }
