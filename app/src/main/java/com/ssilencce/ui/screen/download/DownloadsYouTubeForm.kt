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

import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.ui.component.compose.floatingChromeBottomPadding
import com.ssilencce.ui.screen.imagecrop.ImageCropPresets
import com.ssilencce.ui.screen.imagecrop.rememberImageCropPickerLauncher
import com.ssilencce.ui.screen.library.DownloadsPickTarget
import java.io.File

/** Screen 6: editable metadata form for a pasted YouTube link. */
@Composable
fun DownloadsYouTubeForm(
    state: DownloadsUiState,
    viewModel: DownloadsViewModel,
    onBrowseLibrary: (DownloadsPickTarget, String) -> Unit,
) {
    val resolution = state.youtubeResolution
    val coverLauncher =
        rememberImageCropPickerLauncher(
            spec = ImageCropPresets.DownloadCover,
            legacyGetContent = true,
            onResult = { uri -> viewModel.onYtCoverPicked(uri.toString()) },
        )
    val coverModel =
        when {
            state.ytLocalCoverPath != null -> File(state.ytLocalCoverPath)
            !state.ytCoverUri.isNullOrBlank() -> Uri.parse(state.ytCoverUri)
            state.ytCoverUrl.isNotBlank() -> state.ytCoverUrl.trim()
            else -> resolution?.candidate?.thumbnailUrl
        }
    val bottomPadding = floatingChromeBottomPadding()

    Column(Modifier.fillMaxSize()) {
        DownloadsHeader(
            title = stringResource(R.string.downloads_youtube_form_title),
            onBack = viewModel::goBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 0.dp,
                ) {
                    Row(Modifier.padding(14.dp)) {
                        DownloadsCover(model = coverModel, sizeDp = 72)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            val candidateTitle = resolution?.candidate?.title.orEmpty()
                            if (candidateTitle.isNotBlank()) {
                                Text(
                                    text = candidateTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            val metaLine =
                                listOfNotNull(
                                    resolution?.candidate?.channel?.takeIf { it.isNotBlank() },
                                    resolution
                                        ?.candidate
                                        ?.durationMs
                                        ?.takeIf { it > 0L }
                                        ?.asReadableDuration(),
                                ).joinToString(" • ")
                            if (metaLine.isNotBlank()) {
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!resolution?.candidate?.url.isNullOrBlank()) {
                                Text(
                                    text = resolution.candidate.url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { coverLauncher() }) {
                                    Text(stringResource(R.string.downloads_yt_change_cover))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            item {
                DownloadsFormField(
                    label = stringResource(R.string.downloads_yt_title_field),
                    value = state.ytTitle,
                    onValueChange = { viewModel.onYtFieldChange(title = it) },
                )
                DownloadsFormField(
                    label = stringResource(R.string.downloads_yt_artists_field),
                    value = state.ytArtists,
                    onValueChange = { viewModel.onYtFieldChange(artists = it) },
                    browseTarget = DownloadsPickTarget.Artist,
                    browseContext = CONTEXT_YT_ARTISTS,
                    onBrowseLibrary = onBrowseLibrary,
                )
                DownloadsFormField(
                    label = stringResource(R.string.downloads_yt_album_field),
                    value = state.ytAlbum,
                    onValueChange = { viewModel.onYtFieldChange(album = it) },
                    browseTarget = DownloadsPickTarget.Album,
                    browseContext = CONTEXT_YT_ALBUM,
                    onBrowseLibrary = onBrowseLibrary,
                )
                DownloadsFormField(
                    label = stringResource(R.string.downloads_field_album_artist),
                    value = state.ytAlbumArtist,
                    onValueChange = { viewModel.onYtFieldChange(albumArtist = it) },
                    browseTarget = DownloadsPickTarget.AlbumArtist,
                    browseContext = CONTEXT_YT_ALBUM_ARTIST,
                    onBrowseLibrary = onBrowseLibrary,
                )
                DownloadsFormField(
                    label = stringResource(R.string.downloads_field_composer),
                    value = state.ytComposer,
                    onValueChange = { viewModel.onYtFieldChange(composer = it) },
                )
                DownloadsFormField(
                    label = stringResource(R.string.downloads_yt_year_field),
                    value = state.ytYear,
                    onValueChange = { viewModel.onYtFieldChange(year = it) },
                    keyboardType = KeyboardType.Number,
                )
                DownloadsFormField(
                    label = stringResource(R.string.downloads_field_track_number),
                    value = state.ytTrackNumber,
                    onValueChange = { viewModel.onYtFieldChange(trackNumber = it) },
                    keyboardType = KeyboardType.Number,
                )
                DownloadsFormField(
                    label = stringResource(R.string.downloads_field_genre),
                    value = state.ytGenre,
                    onValueChange = { viewModel.onYtFieldChange(genre = it) },
                    browseTarget = DownloadsPickTarget.Genre,
                    browseContext = CONTEXT_YT_GENRE,
                    onBrowseLibrary = onBrowseLibrary,
                )
                DownloadsFormField(
                    label = stringResource(R.string.downloads_yt_cover_url_field),
                    value = state.ytCoverUrl,
                    onValueChange = { viewModel.onYtFieldChange(coverUrl = it) },
                )
                DownloadsDestinationSection(
                    destinationRoot = state.ytOutputRoot,
                    createArtistFolder = state.ytCreateArtistFolder,
                    createAlbumFolder = state.ytCreateAlbumFolder,
                    isLibraryRoot = state.ytOutputRoot == viewModel.downloadsLibraryRootPath(),
                    initialTreeUri = viewModel.downloadsSafTreeInitialUri(),
                    onDestinationPicked = viewModel::onYtDestinationPicked,
                    onResetToLibrary = viewModel::resetYtDestination,
                    onCreateArtistFolderChange = viewModel::onYtCreateArtistFolderChange,
                    onCreateAlbumFolderChange = viewModel::onYtCreateAlbumFolderChange,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.downloads_yt_final_path),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = viewModel.ytFinalPathPreview(),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = viewModel::enqueueYouTubeForm,
                    enabled = state.ytTitle.isNotBlank() && resolution != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.downloads_yt_download))
                }
            }
        }
    }
}

@Composable
private fun DownloadsFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    browseTarget: DownloadsPickTarget? = null,
    browseContext: String? = null,
    onBrowseLibrary: ((DownloadsPickTarget, String) -> Unit)? = null,
) {
    // A11Y-2: the label lives inside the field so TalkBack announces it.
    if (browseTarget != null && browseContext != null && onBrowseLibrary != null) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            )
            Spacer(Modifier.width(8.dp))
            DownloadsBrowseLibraryButton(
                target = browseTarget,
                context = browseContext,
                onBrowseLibrary = onBrowseLibrary,
            )
        }
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        )
    }
}
