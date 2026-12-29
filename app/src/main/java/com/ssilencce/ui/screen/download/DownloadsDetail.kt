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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.download.DownloadStage
import com.ssilencce.core.model.download.LibraryPresence
import com.ssilencce.ui.component.compose.AuroraEmptyState
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.MediaImage
import com.ssilencce.ui.component.compose.floatingChromeBottomPadding

/** Screen 3: album/playlist detail with per-track download states. */
@Composable
fun DownloadsDetail(
    state: DownloadsUiState,
    viewModel: DownloadsViewModel,
) {
    val collection = state.detail
    val bottomPadding = floatingChromeBottomPadding()

    Column(Modifier.fillMaxSize()) {
        DownloadsHeader(
            title = collection?.name ?: stringResource(R.string.downloads_label),
            onBack = viewModel::goBack,
        )

        when {
            state.detailLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AuroraLoadingIndicator(size = 40.dp)
                }
            }

            collection == null -> {
                AuroraEmptyState(
                    title = stringResource(R.string.downloads_link_failed),
                    iconRes = R.drawable.ic_error_24dp,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                ) {
                    item {
                        Column(Modifier.padding(horizontal = 20.dp)) {
                            MediaImage(
                                model = collection.coverUrl,
                                placeholderIcon = R.drawable.ic_album_24dp,
                                modifier = Modifier.fillMaxWidth().height(210.dp),
                                contentDescription = null,
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = collection.name,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!collection.subtitle.isNullOrBlank()) {
                                Text(
                                    text = collection.subtitle.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            if (state.detailPresentCount > 0) {
                                Text(
                                    text = stringResource(R.string.downloads_already_in_library, state.detailPresentCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            // Opens the review & edit step; the create-playlist
                            // choice lives there now (run-12 fw).
                            Button(
                                onClick = viewModel::openCollectionReview,
                                enabled = state.detailNewCount > 0,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.downloads_review_action, state.detailNewCount))
                            }
                        }
                    }

                    // PERF-6: index suffix keeps keys unique when a playlist
                    // repeats the same track.
                    itemsIndexed(collection.tracks, key = { index, track -> "$index-" + downloadsPresenceKey(track) }) { _, track ->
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
            }
        }
    }
}
