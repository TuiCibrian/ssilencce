/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.download

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.download.DownloadStage
import com.ssilencce.core.model.download.LibraryPresence
import com.ssilencce.ui.component.compose.AuroraEmptyState
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.QuickSearchBar
import com.ssilencce.ui.component.compose.floatingChromeBottomPadding
import com.ssilencce.ui.component.compose.searchPillChromeOffset

/** Screen 2: catalog search with Songs / Albums / Playlists tabs and a bottom search pill. */
@Composable
fun DownloadsSearch(
    state: DownloadsUiState,
    viewModel: DownloadsViewModel,
) {
    val bottomPadding = floatingChromeBottomPadding() + 72.dp
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            DownloadsHeader(
                title = stringResource(R.string.downloads_search_action),
                onBack = viewModel::goBack,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DownloadsSearchTab.entries.forEach { tab ->
                    FilterChip(
                        selected = state.searchTab == tab,
                        onClick = { viewModel.onSearchTabChange(tab) },
                        label = {
                            Text(
                                stringResource(
                                    when (tab) {
                                        DownloadsSearchTab.Songs -> R.string.songs_label
                                        DownloadsSearchTab.Albums -> R.string.albums_label
                                        DownloadsSearchTab.Playlists -> R.string.playlists_label
                                    },
                                ),
                            )
                        },
                    )
                }
            }

            val query = state.searchQuery.trim()
            when {
                query.isEmpty() -> {
                    AuroraEmptyState(
                        title = stringResource(R.string.downloads_search_start_title),
                        subtitle = stringResource(R.string.downloads_search_start_summary),
                        iconRes = R.drawable.ic_search_24dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                state.searchLoading && state.trackResults.isEmpty() && state.albumResults.isEmpty() && state.playlistResults.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AuroraLoadingIndicator(size = 40.dp)
                    }
                }

                state.searchFailed -> {
                    AuroraEmptyState(
                        title = stringResource(R.string.downloads_search_failed),
                        iconRes = R.drawable.ic_error_24dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                !state.searchLoading &&
                    when (state.searchTab) {
                        DownloadsSearchTab.Songs -> state.trackResults.isEmpty()
                        DownloadsSearchTab.Albums -> state.albumResults.isEmpty()
                        DownloadsSearchTab.Playlists -> state.playlistResults.isEmpty()
                    } -> {
                    // SPEC-3: a finished zero-result search shows the empty
                    // state instead of a blank list.
                    AuroraEmptyState(
                        title = stringResource(R.string.downloads_search_empty_title),
                        subtitle = stringResource(R.string.downloads_search_empty_summary),
                        iconRes = R.drawable.ic_search_24dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPadding),
                    ) {
                        when (state.searchTab) {
                            DownloadsSearchTab.Songs -> {
                                items(state.trackResults, key = { "track-" + downloadsPresenceKey(it) }) { track ->
                                    val job = downloadsJobFor(track, state.jobs)
                                    val active = job != null && (job.isDownloadsActive || job.stage == DownloadStage.NeedsChoice)
                                    val presence =
                                        if (active) {
                                            LibraryPresence.Queued
                                        } else {
                                            state.presence[downloadsPresenceKey(track)] ?: LibraryPresence.Missing
                                        }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        DownloadsCover(model = track.coverUrl)
                                        Spacer(Modifier.width(12.dp))
                                        DownloadsTrackText(
                                            metadata = track,
                                            modifier = Modifier.weight(1f),
                                            owned = downloadsPresenceKey(track) in state.ownedByKey,
                                        )
                                        DownloadsPresenceAction(
                                            metadata = track,
                                            presence = presence,
                                            job = job,
                                            onDownload = { viewModel.openTrackReview(track) },
                                            onCancel = { viewModel.cancelJob(it.id) },
                                            onChooseVersion = { viewModel.openChoice(it) },
                                            onRetry = { viewModel.retryJob(it.id) },
                                        )
                                    }
                                }
                            }

                            DownloadsSearchTab.Albums -> {
                                items(state.albumResults, key = { "album-" + it.id }) { album ->
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clickable(role = Role.Button, onClick = { viewModel.openAlbum(album.id) })
                                                .padding(horizontal = 20.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        DownloadsCover(model = album.coverUrl)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = album.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val subtitle =
                                                listOfNotNull(
                                                    album.artists.joinToString(", ").takeIf { it.isNotBlank() },
                                                    album.releaseYear?.toString(),
                                                    album.totalTracks?.let { "$it" },
                                                ).joinToString(" • ")
                                            if (subtitle.isNotBlank()) {
                                                Text(
                                                    text = subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Icon(
                                            painter = painterResource(R.drawable.ic_chevron_right_24dp),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            DownloadsSearchTab.Playlists -> {
                                items(state.playlistResults, key = { "playlist-" + it.id }) { playlist ->
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clickable(role = Role.Button, onClick = { viewModel.openPlaylist(playlist.id) })
                                                .padding(horizontal = 20.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        DownloadsCover(model = playlist.coverUrl, sizeDp = 52)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = playlist.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val subtitle =
                                                listOfNotNull(
                                                    playlist.owner?.takeIf { it.isNotBlank() },
                                                    playlist.trackCount?.toString(),
                                                ).joinToString(" • ")
                                            if (subtitle.isNotBlank()) {
                                                Text(
                                                    text = subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Icon(
                                            painter = painterResource(R.drawable.ic_chevron_right_24dp),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        if (state.searchHasMore) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    if (state.searchLoadingMore) {
                                        AuroraLoadingIndicator(size = 28.dp)
                                    } else {
                                        TextButton(onClick = viewModel::loadMoreResults) {
                                            Text(stringResource(R.string.downloads_load_more))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        QuickSearchBar(
            query = state.searchQuery,
            onQueryChange = viewModel::onSearchQueryChange,
            placeholder = stringResource(R.string.downloads_search_hint),
            anchorBottomChrome = true,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .searchPillChromeOffset(),
        )
    }
}
