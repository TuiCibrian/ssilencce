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
import android.os.Environment
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.data.local.SafVolumeAccess
import com.ssilencce.ui.component.compose.container.AuroraModalButtonRow
import com.ssilencce.ui.component.compose.container.AuroraSheet
import com.ssilencce.ui.component.feedback.AuroraFeedback
import com.ssilencce.ui.screen.imagecrop.ImageCropPresets
import com.ssilencce.ui.screen.imagecrop.rememberImageCropPickerLauncher
import com.ssilencce.ui.screen.library.DownloadsPickTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Converts a SAF tree-picker [uri] to the absolute folder path the pipeline
 * publishes under (`primary:Music/X` -> external storage root + `Music/X`;
 * other volumes live under `/storage/<volume>`). Null when the document id
 * cannot be proven to stay inside its volume.
 */
internal fun downloadDestinationPathFromTreeUri(uri: Uri): String? {
    val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull() ?: return null
    val volume = docId.substringBefore(':')
    if (volume.isBlank()) return null
    val relative = if (':' in docId) docId.substringAfter(':') else ""
    val segments = relative.split('/').filter { it.isNotEmpty() }
    if (segments.any { it == "." || it == ".." }) return null
    val base =
        if (volume == "primary") {
            Environment.getExternalStorageDirectory().path
        } else {
            "/storage/$volume"
        }
    val file = segments.fold(File(base)) { acc, segment -> File(acc, segment) }
    return runCatching { file.canonicalPath }.getOrDefault(file.absolutePath)
}

/** One independent folder checkbox row ("Artist folder" / "Album folder") shared by the review sheet and the YouTube form. */
@Composable
internal fun DownloadsFolderRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Destination folder section shared by the review sheet and the YouTube form:
 * current absolute root, the SAF tree picker (seeded from an already-granted
 * volume, grant persisted through the existing flow), a reset to the library
 * root, and the two independent folder checkboxes (artist / album).
 */
@Composable
internal fun DownloadsDestinationSection(
    destinationRoot: String,
    createArtistFolder: Boolean,
    createAlbumFolder: Boolean,
    isLibraryRoot: Boolean,
    initialTreeUri: Uri?,
    onDestinationPicked: (String) -> Unit,
    onResetToLibrary: () -> Unit,
    onCreateArtistFolderChange: (Boolean) -> Unit,
    onCreateAlbumFolderChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val treeLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                scope.launch {
                    val path =
                        withContext(Dispatchers.IO) {
                            val granted = runCatching { SafVolumeAccess.add(context, uri) }.getOrDefault(false)
                            if (granted) downloadDestinationPathFromTreeUri(uri) else null
                        }
                    if (path != null) {
                        onDestinationPicked(path)
                        AuroraFeedback.show(R.string.downloads_destination_granted)
                    } else {
                        AuroraFeedback.show(R.string.downloads_destination_failed)
                    }
                }
            }
        }

    Column(modifier) {
        Text(
            text = stringResource(R.string.downloads_destination_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = destinationRoot,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { treeLauncher.launch(initialTreeUri) }) {
                Text(stringResource(R.string.downloads_destination_choose))
            }
            if (!isLibraryRoot) {
                TextButton(onClick = onResetToLibrary) {
                    Text(stringResource(R.string.downloads_destination_reset_library))
                }
            }
        }
        DownloadsFolderRow(
            title = stringResource(R.string.downloads_artist_folder),
            summary = stringResource(R.string.downloads_artist_folder_summary),
            checked = createArtistFolder,
            onCheckedChange = onCreateArtistFolderChange,
        )
        DownloadsFolderRow(
            title = stringResource(R.string.downloads_album_folder),
            summary = stringResource(R.string.downloads_album_folder_summary),
            checked = createAlbumFolder,
            onCheckedChange = onCreateAlbumFolderChange,
        )
    }
}

/**
 * Review & edit step (run-12 fw): Aurora sheet shown before any catalog
 * download is enqueued. Shared fields are applied to every track (blank keeps
 * each track's own value in a collection); per-track title/artist/track
 * number rows follow, then the destination and a live path preview computed
 * by the shared output rule.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsReviewSheet(
    state: DownloadsUiState,
    viewModel: DownloadsViewModel,
    onBrowseLibrary: (DownloadsPickTarget, String) -> Unit,
) {
    val draft = state.reviewDraft ?: return
    val libraryRoot = remember { viewModel.downloadsLibraryRootPath() }
    val initialTreeUri = remember { viewModel.downloadsSafTreeInitialUri() }
    val coverLauncher =
        rememberImageCropPickerLauncher(
            spec = ImageCropPresets.DownloadCover,
            legacyGetContent = true,
            onResult = { uri -> viewModel.onReviewCoverPicked(uri.toString()) },
        )
    val firstSource = draft.tracks.firstOrNull()?.source
    val coverModel: Any? =
        when {
            draft.useOwnedCover && draft.ownedCoverPath != null -> File(draft.ownedCoverPath)
            draft.coverLocalPath != null -> File(draft.coverLocalPath)
            !draft.coverUri.isNullOrBlank() -> runCatching { Uri.parse(draft.coverUri) }.getOrNull()
            draft.kind == DownloadsReviewKind.Collection -> draft.collection?.coverUrl ?: firstSource?.coverModel()
            else -> firstSource?.coverModel()
        }
    val isCollection = draft.kind == DownloadsReviewKind.Collection
    val canConfirm = draft.tracks.isNotEmpty() && draft.tracks.all { it.title.isNotBlank() }

    AuroraSheet(
        onDismissRequest = viewModel::dismissReview,
        title = stringResource(R.string.downloads_review_title),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 700.dp)
                    .padding(horizontal = 20.dp),
        ) {
            LazyColumn(Modifier.weight(1f, fill = false)) {
                item {
                    Row(Modifier.padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        DownloadsCover(model = coverModel, sizeDp = 72)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            OutlinedButton(onClick = { coverLauncher() }) {
                                Text(stringResource(R.string.downloads_yt_change_cover))
                            }
                            if (!draft.coverUri.isNullOrBlank() || draft.coverLocalPath != null) {
                                TextButton(onClick = viewModel::clearReviewCover) {
                                    Text(stringResource(R.string.downloads_cover_use_catalog))
                                }
                            }
                        }
                    }
                }

                // 6A: the owned song's embedded cover differs from the catalog
                // cover: show both side by side and let the user pick which
                // one the new downloads carry (library files stay untouched).
                if (draft.ownedCoverPath != null) {
                    item {
                        DownloadsOwnedCoverChooser(
                            libraryCoverPath = draft.ownedCoverPath,
                            catalogCoverModel = draft.collection?.coverUrl ?: firstSource?.coverModel(),
                            useLibraryCover = draft.useOwnedCover,
                            onUseLibraryCoverChange = viewModel::onReviewUseOwnedCoverChange,
                            modifier = Modifier.padding(bottom = 16.dp),
                        )
                    }
                }

                if (isCollection) {
                    item {
                        Text(
                            text = stringResource(R.string.downloads_review_shared_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                }

                item {
                    ReviewField(
                        label = stringResource(R.string.downloads_yt_album_field),
                        value = draft.album,
                        onValueChange = { viewModel.onReviewSharedChange(album = it) },
                        browseTarget = DownloadsPickTarget.Album,
                        browseContext = CONTEXT_REVIEW_ALBUM,
                        onBrowseLibrary = onBrowseLibrary,
                    )
                    ReviewField(
                        label = stringResource(R.string.downloads_field_album_artist),
                        value = draft.albumArtist,
                        onValueChange = { viewModel.onReviewSharedChange(albumArtist = it) },
                        browseTarget = DownloadsPickTarget.AlbumArtist,
                        browseContext = CONTEXT_REVIEW_ALBUM_ARTIST,
                        onBrowseLibrary = onBrowseLibrary,
                    )
                    ReviewField(
                        label = stringResource(R.string.downloads_field_composer),
                        value = draft.composer,
                        onValueChange = { viewModel.onReviewSharedChange(composer = it) },
                    )
                    ReviewField(
                        label = stringResource(R.string.downloads_yt_year_field),
                        value = draft.year,
                        onValueChange = { viewModel.onReviewSharedChange(year = it) },
                        keyboardType = KeyboardType.Number,
                    )
                    ReviewField(
                        label = stringResource(R.string.downloads_field_genre),
                        value = draft.genre,
                        onValueChange = { viewModel.onReviewSharedChange(genre = it) },
                        browseTarget = DownloadsPickTarget.Genre,
                        browseContext = CONTEXT_REVIEW_GENRE,
                        onBrowseLibrary = onBrowseLibrary,
                    )
                }

                item {
                    DownloadsDestinationSection(
                        destinationRoot = draft.destinationRoot,
                        createArtistFolder = draft.createArtistFolder,
                        createAlbumFolder = draft.createAlbumFolder,
                        isLibraryRoot = draft.destinationRoot == libraryRoot,
                        initialTreeUri = initialTreeUri,
                        onDestinationPicked = viewModel::onReviewDestinationPicked,
                        onResetToLibrary = viewModel::resetReviewDestination,
                        onCreateArtistFolderChange = viewModel::onReviewCreateArtistFolderChange,
                        onCreateAlbumFolderChange = viewModel::onReviewCreateAlbumFolderChange,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                    )
                }

                if (isCollection) {
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.downloads_create_playlist),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = stringResource(R.string.downloads_create_playlist_summary),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = draft.createPlaylist,
                                onCheckedChange = viewModel::onReviewCreatePlaylistChange,
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.downloads_yt_final_path),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (isCollection) {
                        Text(
                            text = stringResource(R.string.downloads_review_preview_first_track),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = viewModel.reviewPathPreview(),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp, bottom = 16.dp),
                    )
                }

                itemsIndexed(draft.tracks, key = { index, track -> "review-$index-" + track.source.title }) { index, track ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 0.dp,
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            ReviewField(
                                label = stringResource(R.string.downloads_yt_title_field),
                                value = track.title,
                                onValueChange = { viewModel.onReviewTrackChange(index, title = it) },
                            )
                            ReviewField(
                                label = stringResource(R.string.downloads_yt_artists_field),
                                value = track.artists,
                                onValueChange = { viewModel.onReviewTrackChange(index, artists = it) },
                                browseTarget = DownloadsPickTarget.Artist,
                                browseContext = CONTEXT_REVIEW_ARTISTS + index,
                                onBrowseLibrary = onBrowseLibrary,
                            )
                            ReviewField(
                                label = stringResource(R.string.downloads_field_track_number),
                                value = track.trackNumber,
                                onValueChange = { viewModel.onReviewTrackChange(index, trackNumber = it) },
                                keyboardType = KeyboardType.Number,
                            )
                            // 5A: owned rows are badged, skipped by default and
                            // only re-downloaded when the user opts in here.
                            if (index in draft.ownedIndices) {
                                DownloadsOwnedBadge()
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val downloadAnywayCd =
                                        stringResource(R.string.downloads_owned_download_anyway_cd, track.title)
                                    Checkbox(
                                        checked = index in draft.downloadAnywayIndices,
                                        onCheckedChange = { checked -> viewModel.onReviewDownloadAnywayChange(index, checked) },
                                        modifier = Modifier.semantics { contentDescription = downloadAnywayCd },
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.downloads_owned_download_anyway),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            AuroraModalButtonRow(
                dismissLabel = stringResource(R.string.action_cancel),
                confirmLabel = stringResource(R.string.downloads_review_confirm),
                confirmEnabled = canConfirm,
                onDismiss = viewModel::dismissReview,
                onConfirm = viewModel::confirmReview,
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

/**
 * 6A cover choice: library cover (left) vs catalog cover (right), side by
 * side as radio options. Only new downloads are affected; the library file
 * the library cover was read from is never modified.
 */
@Composable
private fun DownloadsOwnedCoverChooser(
    libraryCoverPath: String,
    catalogCoverModel: Any?,
    useLibraryCover: Boolean,
    onUseLibraryCoverChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(
            text = stringResource(R.string.downloads_cover_compare_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.downloads_cover_compare_summary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            DownloadsCoverOption(
                model = File(libraryCoverPath),
                label = stringResource(R.string.downloads_cover_library_label),
                contentDescription = stringResource(R.string.downloads_cover_use_library_cd, stringResource(R.string.downloads_cover_library_label)),
                selected = useLibraryCover,
                onClick = { onUseLibraryCoverChange(true) },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            DownloadsCoverOption(
                model = catalogCoverModel,
                label = stringResource(R.string.downloads_cover_catalog_label),
                contentDescription = stringResource(R.string.downloads_cover_use_catalog_cd, stringResource(R.string.downloads_cover_catalog_label)),
                selected = !useLibraryCover,
                onClick = { onUseLibraryCoverChange(false) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DownloadsCoverOption(
    model: Any?,
    label: String,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .semantics { this.contentDescription = contentDescription }
                .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DownloadsCover(model = model, sizeDp = 84)
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ReviewField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    browseTarget: DownloadsPickTarget? = null,
    browseContext: String? = null,
    onBrowseLibrary: ((DownloadsPickTarget, String) -> Unit)? = null,
) {
    // The label lives inside the field so TalkBack announces it (same rule as the YouTube form).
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
