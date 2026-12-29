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

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.ssilencce.R
import com.ssilencce.coil.CoverProvider
import com.ssilencce.core.model.profile.ProfileSection
import com.ssilencce.core.model.profile.RecapPageContent
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.ListeningPeriod
import com.ssilencce.data.model.UserProfile
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.CollapsibleAppBarScaffold
import com.ssilencce.ui.component.compose.ObserveAsEvent
import com.ssilencce.ui.component.compose.profile.ProfileAvatar
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import org.koin.compose.viewmodel.koinViewModel

/** PF1 local profile: header, configurable sections, favorites and period-scoped top lists. */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onCustomize: () -> Unit,
    onShareRecapPage: (RecapPageContent) -> Unit,
    viewModel: ProfileViewModel = koinViewModel(),
    openEditInitially: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recapHubState by viewModel.recapHub.collectAsStateWithLifecycle()
    val activeRecap by viewModel.activeRecap.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showEditSheet by remember { mutableStateOf(openEditInitially) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showRecapHub by remember { mutableStateOf(false) }
    var showShareCard by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.reload()
    }

    ObserveAsEvent(viewModel.messages) { messageRes ->
        context.showToast(messageRes)
    }

    if (Preferences.isAuroraAppearance) {
        Box(modifier = Modifier.fillMaxSize()) {
            ProfileBody(
                state = state,
                onSelectPeriod = viewModel::selectPeriod,
                onRemoveFavoriteLyric = viewModel::removeFavoriteLyric,
                onMoveFavoriteLyric = viewModel::moveFavoriteLyric,
                onOpenRecap = { showRecapHub = true },
                favoriteLyricsActive = !showRecapHub && activeRecap == null && !showShareCard && !showEditSheet,
                modifier = Modifier.fillMaxSize(),
                // Leave the 58 dp Home-style header row and an 8 dp gap clear of the first card.
                contentTopPadding =
                    WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding() +
                        AuroraDesign.floatingCircleSize + 10.dp,
            )
            ProfileFloatingHeader(
                onBack = onBack,
                onEdit = { showEditSheet = true },
                onCustomize = onCustomize,
                onShareCard = { showShareCard = true },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    } else {
        CollapsibleAppBarScaffold(
            title = stringResource(R.string.profile_title),
            onBackClick = onBack,
            actions = {
                IconButton(onClick = { showEditSheet = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit_24dp),
                        contentDescription = stringResource(R.string.profile_edit),
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_more_vert_24dp),
                            contentDescription = stringResource(R.string.action_more),
                        )
                    }
                    ProfileOverflowMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        onShareCard = { showShareCard = true },
                        onCustomize = onCustomize,
                    )
                }
            },
        ) { contentPadding ->
            ProfileBody(
                state = state,
                onSelectPeriod = viewModel::selectPeriod,
                onRemoveFavoriteLyric = viewModel::removeFavoriteLyric,
                onMoveFavoriteLyric = viewModel::moveFavoriteLyric,
                onOpenRecap = { showRecapHub = true },
                favoriteLyricsActive = !showRecapHub && activeRecap == null && !showShareCard && !showEditSheet,
                modifier = Modifier.fillMaxSize().padding(contentPadding),
            )
        }
    }

    if (showRecapHub) {
        ProfileRecapHubScreen(
            state = recapHubState,
            onLoad = viewModel::loadRecapHub,
            onSelectPeriod = viewModel::openRecap,
            onDismiss = {
                showRecapHub = false
                viewModel.closeRecap()
                viewModel.closeRecapHub()
            },
        )
    }

    activeRecap?.let { reader ->
        ProfileRecapStory(
            state = reader,
            onDismiss = viewModel::closeRecap,
            onSharePage = onShareRecapPage,
        )
    }

    if (showShareCard) {
        ProfileShareCardSheet(
            profile = state.profile,
            stats = state.stats,
            favorites = state.favorites,
            topArtists = state.topLists.artists,
            onDismiss = { showShareCard = false },
        )
    }

    if (showEditSheet) {
        ProfileEditSheet(
            profile = state.profile,
            saving = state.saving,
            onDismiss = { showEditSheet = false },
            onSave = { username, bio, avatar, removeAvatar ->
                viewModel.saveProfile(username, bio, avatar, removeAvatar)
                showEditSheet = false
            },
        )
    }
}

/** Shared profile body: loading spinner or the configurable content column. */
@Composable
private fun ProfileBody(
    state: ProfileUiState,
    onSelectPeriod: (ListeningPeriod) -> Unit,
    onRemoveFavoriteLyric: (String) -> Unit,
    onMoveFavoriteLyric: (Int, Int) -> Unit,
    onOpenRecap: () -> Unit,
    favoriteLyricsActive: Boolean,
    modifier: Modifier = Modifier,
    contentTopPadding: Dp = 8.dp,
) {
    if (state.loading) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            AuroraLoadingIndicator()
        }
    } else {
        ProfileContent(
            state = state,
            onSelectPeriod = onSelectPeriod,
            onRemoveFavoriteLyric = onRemoveFavoriteLyric,
            onMoveFavoriteLyric = onMoveFavoriteLyric,
            onOpenRecap = onOpenRecap,
            favoriteLyricsActive = favoriteLyricsActive,
            modifier = modifier,
            contentTopPadding = contentTopPadding,
        )
    }
}

@Composable
private fun ProfileContent(
    state: ProfileUiState,
    onSelectPeriod: (ListeningPeriod) -> Unit,
    onRemoveFavoriteLyric: (String) -> Unit,
    onMoveFavoriteLyric: (Int, Int) -> Unit,
    onOpenRecap: () -> Unit,
    favoriteLyricsActive: Boolean,
    modifier: Modifier = Modifier,
    contentTopPadding: Dp = 8.dp,
) {
    val hasListeningData =
        state.favorites.topSong != null ||
            state.favorites.topAlbum != null ||
            state.favorites.topArtist != null ||
            state.favorites.topGenre != null ||
            state.topLists.songs.isNotEmpty()
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = contentTopPadding, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            ProfileHeader(
                profile = state.profile,
                headerTint = state.headerTint,
            )
        }

        state.sections.forEach { section ->
            when (section) {
                ProfileSection.Stats -> {
                    item(key = "stats") { ProfileStatsCard(stats = state.stats) }
                }

                ProfileSection.YearInMusic -> {
                    item(key = "year-in-music") {
                        ProfileYearInMusicCard(
                            recap = state.recap,
                            onClick = onOpenRecap,
                        )
                    }
                }

                ProfileSection.FavoriteLyric -> {
                    if (state.favoriteLyrics.isNotEmpty()) {
                        item(key = "favorite-lyric") {
                            ProfileFavoriteLyricCarousel(
                                lines = state.favoriteLyrics,
                                onRemove = onRemoveFavoriteLyric,
                                onMove = onMoveFavoriteLyric,
                                active = favoriteLyricsActive,
                            )
                        }
                    }
                }

                ProfileSection.Favorites -> {
                    if (!hasListeningData) {
                        item(key = "empty") {
                            ProfileEmptyCard(
                                title = stringResource(R.string.profile_empty_title),
                                summary = stringResource(R.string.profile_empty_summary),
                            )
                        }
                    }
                    item(key = "favorites-title") { ProfileSectionTitle(stringResource(R.string.profile_favorites_title)) }
                    item(key = "favorites") { FavoritesGrid(state.favorites, state.artistImageRevision) }
                    if (state.discoveries.isNotEmpty()) {
                        item(key = "discoveries") {
                            ProfileDiscoveriesSection(state.discoveries, state.artistImageRevision)
                        }
                    }
                }

                ProfileSection.Achievements -> {
                    item(key = "achievements") { ProfileAchievementsSection(state.achievements) }
                }

                ProfileSection.TopLists -> {
                    item(key = "top-lists-title") { ProfileSectionTitle(stringResource(R.string.profile_top_lists_title)) }
                    item(key = "period") {
                        PeriodSelector(
                            selected = state.period,
                            onSelect = onSelectPeriod,
                        )
                    }
                    item(key = "top-songs-title") {
                        TopListHeader(
                            title = stringResource(R.string.profile_top_songs),
                            loading = state.topLoading,
                        )
                    }
                    if (!state.topLoading) {
                        item(key = "top-songs") {
                            if (state.topLists.songs.isEmpty()) {
                                ProfileNoPlays()
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    state.topLists.songs.forEachIndexed { index, item ->
                                        RankedSongRow(rank = index + 1, item = item)
                                    }
                                }
                            }
                        }
                        item(key = "top-artists-title") {
                            TopListHeader(
                                title = stringResource(R.string.profile_top_artists),
                                loading = false,
                            )
                        }
                        item(key = "top-artists") {
                            if (state.topLists.artists.isEmpty()) {
                                ProfileNoPlays()
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    state.topLists.artists.forEachIndexed { index, item ->
                                        RankedArtistRow(
                                            rank = index + 1,
                                            item = item,
                                            imageRevision = state.artistImageRevision,
                                        )
                                    }
                                }
                            }
                        }
                        item(key = "top-albums-title") {
                            TopListHeader(
                                title = stringResource(R.string.profile_top_albums),
                                loading = false,
                            )
                        }
                        item(key = "top-albums") {
                            if (state.topLists.albums.isEmpty()) {
                                ProfileNoPlays()
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    state.topLists.albums.forEachIndexed { index, item ->
                                        RankedAlbumRow(rank = index + 1, item = item)
                                    }
                                }
                            }
                        }
                    }
                }

                ProfileSection.WhenYouListen -> {
                    item(key = "when-you-listen") { ProfileWhenYouListenSection(state.heatmap) }
                }
            }
        }
    }
}

@Composable
private fun FavoritesGrid(
    favorites: ProfileFavorites,
    imageRevision: Long,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FavoriteCard(
                label = stringResource(R.string.profile_favorite_song),
                value = favorites.topSong?.song?.title,
                subtitle = favorites.topSong?.artistName,
                coverAlbumId = favorites.topSong?.song?.albumId,
                iconRes = R.drawable.ic_music_note_24dp,
                since = favorites.topSong?.firstPlayedAt,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            FavoriteCard(
                label = stringResource(R.string.profile_favorite_album),
                value = favorites.topAlbum?.name,
                subtitle = favorites.topAlbum?.artistName,
                coverAlbumId = favorites.topAlbum?.albumId,
                iconRes = R.drawable.ic_album_24dp,
                since = null,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FavoriteCard(
                label = stringResource(R.string.profile_favorite_artist),
                value = favorites.topArtist?.name,
                subtitle =
                    favorites.topArtist?.playCount?.let {
                        pluralStringResource(R.plurals.x_plays, it.toInt(), it.toInt())
                    },
                artist = favorites.topArtist?.artist,
                imageRevision = imageRevision,
                iconRes = R.drawable.ic_artist_24dp,
                since = favorites.topArtist?.firstPlayedAt,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            FavoriteCard(
                label = stringResource(R.string.profile_favorite_genre),
                value = favorites.topGenre?.name,
                subtitle =
                    favorites.topGenre?.playCount?.let {
                        pluralStringResource(R.plurals.x_plays, it.toInt(), it.toInt())
                    },
                coverAlbumId = null,
                iconRes = R.drawable.ic_radio_24dp,
                since = null,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun ProfileHeader(
    profile: UserProfile,
    headerTint: Int?,
) {
    val shape = RoundedCornerShape(24.dp)
    val containerModifier =
        if (headerTint != null) {
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color(headerTint))
                .padding(vertical = 18.dp)
        } else {
            Modifier.fillMaxWidth()
        }
    Column(
        modifier = containerModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProfileAvatar(
            profile = profile,
            size = 104.dp,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = profile.username.ifBlank { stringResource(R.string.profile_default_name) },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = profile.bio.ifBlank { stringResource(R.string.profile_default_bio) },
            style = MaterialTheme.typography.bodyMedium,
            color = profileMutedColor(),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp),
        )
    }
}

@Composable
private fun ProfileStatsCard(stats: ProfileStats) {
    ProfileGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        ) {
            ProfileStatCell(
                label = stringResource(R.string.profile_stat_time_listened),
                value = stats.totalListeningTimeMs.asReadableDuration(readableFormat = true),
                modifier = Modifier.weight(1f),
            )
            ProfileStatCell(
                label = stringResource(R.string.profile_stat_day_streak),
                value = pluralStringResource(R.plurals.profile_days, stats.currentStreakDays, stats.currentStreakDays),
                modifier = Modifier.weight(1f),
            )
            ProfileStatCell(
                label = stringResource(R.string.profile_stat_library),
                value =
                    pluralStringResource(
                        R.plurals.x_songs,
                        stats.librarySongCount,
                        stats.librarySongCount,
                    ),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ProfileStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = profileMutedColor(),
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun FavoriteCard(
    label: String,
    value: String?,
    subtitle: String?,
    coverAlbumId: Long? = null,
    artist: Artist? = null,
    imageRevision: Long = 0L,
    iconRes: Int,
    since: Long?,
    modifier: Modifier = Modifier,
) {
    ProfileGlassCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val aurora = Preferences.isAuroraAppearance
                Box(
                    modifier =
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = .07f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (artist != null) {
                        ProfileArtistImage(
                            artist = artist,
                            revision = imageRevision,
                            modifier = Modifier.fillMaxSize(),
                            iconSize = 20.dp,
                        )
                    } else if (coverAlbumId != null && coverAlbumId > 0L) {
                        AsyncImage(
                            model = CoverProvider.getImageUri(CoverProvider.ALBUM_COVER_PATH, coverAlbumId, 160),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = if (aurora) AuroraDesign.foreground else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = profileMutedColor(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value?.takeIf { it.isNotBlank() } ?: stringResource(R.string.profile_favorite_empty),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = profileMutedColor(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ProfileSinceLabel(timestamp = since, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun PeriodSelector(
    selected: ListeningPeriod,
    onSelect: (ListeningPeriod) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PROFILE_PERIODS.forEach { period ->
            FilterChip(
                selected = selected == period,
                onClick = { onSelect(period) },
                label = { Text(periodLabel(period)) },
            )
        }
    }
}

@Composable
private fun periodLabel(period: ListeningPeriod): String =
    stringResource(
        when (period) {
            ListeningPeriod.ThisWeek -> R.string.period_this_week
            ListeningPeriod.ThisMonth -> R.string.period_this_month
            ListeningPeriod.Last12Months -> R.string.period_last_12_months
            ListeningPeriod.ThisYear -> R.string.period_this_year
            ListeningPeriod.AllTime -> R.string.period_all_time
        },
    )

@Composable
private fun TopListHeader(
    title: String,
    loading: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (loading) {
            AuroraLoadingIndicator(
                modifier = Modifier.size(16.dp),
                size = 16.dp,
            )
        }
    }
}

@Composable
private fun RankedSongRow(
    rank: Int,
    item: ProfileRankedSong,
) {
    RankedRow(
        rank = rank,
        coverAlbumId = item.song.albumId,
        title = item.song.title,
        subtitle = item.artistName,
        playCount = item.playCount,
        since = item.firstPlayedAt,
    )
}

@Composable
private fun RankedArtistRow(
    rank: Int,
    item: ProfileRankedArtist,
    imageRevision: Long,
) {
    RankedRow(
        rank = rank,
        coverAlbumId = null,
        title = item.name,
        subtitle = null,
        playCount = item.playCount,
        artist = item.artist,
        imageRevision = imageRevision,
        fallbackIcon = R.drawable.ic_artist_24dp,
        since = item.firstPlayedAt,
    )
}

@Composable
private fun RankedAlbumRow(
    rank: Int,
    item: ProfileRankedAlbum,
) {
    RankedRow(
        rank = rank,
        coverAlbumId = item.albumId,
        title = item.name,
        subtitle = item.artistName,
        playCount = item.playCount,
        since = null,
    )
}

@Composable
private fun RankedRow(
    rank: Int,
    coverAlbumId: Long?,
    title: String,
    subtitle: String?,
    playCount: Long,
    artist: Artist? = null,
    imageRevision: Long = 0L,
    fallbackIcon: Int = R.drawable.ic_album_24dp,
    since: Long?,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = rank.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = profileMutedColor(),
            modifier = Modifier.width(22.dp),
            textAlign = TextAlign.Center,
        )
        Box(
            modifier =
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = .06f)),
            contentAlignment = Alignment.Center,
        ) {
            if (artist != null) {
                ProfileArtistImage(
                    artist = artist,
                    revision = imageRevision,
                    modifier = Modifier.fillMaxSize(),
                    iconSize = 20.dp,
                )
            } else if (coverAlbumId != null && coverAlbumId > 0L) {
                AsyncImage(
                    model = CoverProvider.getImageUri(CoverProvider.ALBUM_COVER_PATH, coverAlbumId, 160),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = painterResource(fallbackIcon),
                    contentDescription = null,
                    tint = if (Preferences.isAuroraAppearance) AuroraDesign.foreground else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f).padding(start = 12.dp, end = 8.dp),
        ) {
            Text(
                text = title.ifBlank { stringResource(R.string.profile_unknown_title) },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = profileMutedColor(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ProfileSinceLabel(timestamp = since)
        }
        Text(
            text = pluralStringResource(R.plurals.x_plays, playCount.toInt(), playCount.toInt()),
            style = MaterialTheme.typography.labelSmall,
            color = profileMutedColor(),
        )
    }
}

@Composable
private fun ProfileNoPlays() {
    Text(
        text = stringResource(R.string.no_play_stats_period),
        style = MaterialTheme.typography.bodyMedium,
        color = profileMutedColor(),
        modifier = Modifier.padding(vertical = 6.dp),
    )
}

private val PROFILE_PERIODS =
    listOf(
        ListeningPeriod.ThisWeek,
        ListeningPeriod.ThisMonth,
        ListeningPeriod.ThisYear,
        ListeningPeriod.AllTime,
    )
