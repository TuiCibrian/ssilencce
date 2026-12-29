/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.dialogs.playlists

import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import coil3.compose.AsyncImage
import com.ssilencce.R
import com.ssilencce.coil.CoverProvider
import com.ssilencce.coil.CustomPlaylistImageManager
import com.ssilencce.data.model.Album
import com.ssilencce.ui.component.compose.container.AuroraModalButtonRow
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.AuroraSheetHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetSurface
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.ui.screen.library.ReloadType
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/** Album grid used by the playlist "Use album cover" action. */
@OptIn(ExperimentalMaterial3Api::class)
class AlbumCoverPickerDialog : AuroraSheetDialogFragment() {
    private val libraryViewModel: LibraryViewModel by activityViewModel()

    @Composable
    override fun SheetContent() {
        AlbumCoverPickerSheet(
            libraryViewModel = libraryViewModel,
            onPick = { album ->
                val coverUri =
                    CoverProvider.getImageUri(
                        path = CoverProvider.ALBUM_COVER_PATH,
                        id = album.id,
                        size = CustomPlaylistImageManager.PLAYLIST_COVER_SIZE,
                    )
                coverUri?.let { uri ->
                    parentFragmentManager.setFragmentResult(
                        REQUEST_KEY,
                        Bundle().apply { putString(EXTRA_COVER_URI, uri.toString()) },
                    )
                }
                dismiss()
            },
            onDismiss = { dismissAllowingStateLoss() },
        )
    }

    companion object {
        const val REQUEST_KEY = "album_cover_picker"
        const val EXTRA_COVER_URI = "album_cover_uri"
        private const val TAG = "ALBUM_COVER_PICKER"

        fun show(fragment: Fragment) {
            AlbumCoverPickerDialog().show(fragment.parentFragmentManager, TAG)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlbumCoverPickerSheet(
    libraryViewModel: LibraryViewModel,
    onPick: (Album) -> Unit,
    onDismiss: () -> Unit,
) {
    val albums by libraryViewModel.getAlbums().observeAsState(emptyList())
    LaunchedEffect(albums.isEmpty()) {
        if (albums.isEmpty()) {
            libraryViewModel.forceReload(ReloadType.Albums)
        }
    }

    AuroraSheetSurface {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            BottomSheetDefaults.DragHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
            AuroraSheetHeader(title = stringResource(R.string.select_album_cover), onBack = null)
            if (albums.isEmpty()) {
                Text(
                    text = stringResource(R.string.empty_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                    contentPadding = PaddingValues(start = 12.dp, top = 4.dp, end = 12.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(albums, key = { it.id }) { album ->
                        AlbumCoverCell(album = album, onPick = onPick)
                    }
                }
            }
            AuroraModalButtonRow(
                dismissLabel = stringResource(R.string.close_action),
                confirmLabel = null,
                onDismiss = onDismiss,
                onConfirm = null,
            )
        }
    }
}

@Composable
private fun AlbumCoverCell(
    album: Album,
    onPick: (Album) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { onPick(album) }
                .padding(4.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            AsyncImage(
                model = album,
                contentDescription = album.name,
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.default_audio_art),
                error = painterResource(R.drawable.default_audio_art),
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            )
        }
        Text(
            text = album.name,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
        )
    }
}
