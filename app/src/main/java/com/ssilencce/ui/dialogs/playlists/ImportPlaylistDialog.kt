/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

import android.content.DialogInterface
import android.os.Bundle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import com.ssilencce.R
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.media.getSpannedTitles
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraModalButtonRow
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.AuroraSheetHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetSurface
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.ui.screen.library.ImportablePlaylistResult
import com.ssilencce.ui.screen.library.LibraryViewModel
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * Device-playlist import. The playlist list and the song multi-select use the shared sheet and
 * modal; the conflict resolver remains a separate shared modal owned by the import flow.
 */
@OptIn(ExperimentalMaterial3Api::class)
class ImportPlaylistDialog : AuroraSheetDialogFragment() {
    private val viewModel: LibraryViewModel by activityViewModel()

    private var playlists by mutableStateOf<List<ImportablePlaylistResult>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.playlistImportConflictLiveData.observe(this) { state ->
            val conflictDialog = childFragmentManager.findFragmentByTag(CONFLICT_TAG)
            if (state != null) {
                if (conflictDialog == null) {
                    PlaylistImportConflictDialogFragment()
                        .show(childFragmentManager, CONFLICT_TAG)
                }
            } else if (conflictDialog is DialogFragment) {
                conflictDialog.dismissAllowingStateLoss()
            }
        }
        viewModel.playlistImportResult.observe(this) { result ->
            if (result != null) {
                showToast(result.resultMessage)
                viewModel.consumePlaylistImportResult()
            }
        }
        viewModel.getDevicePlaylists().observe(this) { result ->
            if (result.isEmpty()) {
                showToast(R.string.there_are_no_importable_playlists)
                dismissAllowingStateLoss()
            } else {
                playlists = result
            }
        }
    }

    @Composable
    override fun SheetContent() {
        val items = playlists
        var selectionTarget by remember { mutableStateOf<ImportablePlaylistResult?>(null) }

        AuroraSheetSurface {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
            ) {
                BottomSheetDefaults.DragHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
                AuroraSheetHeader(title = stringResource(R.string.action_import_playlist), onBack = null)
                when {
                    items == null -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AuroraLoadingIndicator()
                        }
                    }

                    items.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.there_are_no_importable_playlists),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp),
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 480.dp),
                        ) {
                            items(items, key = { it.playlistName }) { playlist ->
                                AuroraActionRow(
                                    label = playlist.playlistName,
                                    iconRes = R.drawable.ic_queue_music_24dp,
                                    onClick = { selectionTarget = playlist },
                                )
                            }
                        }
                    }
                }
                AuroraModalButtonRow(
                    dismissLabel = stringResource(R.string.close_action),
                    confirmLabel = null,
                    onDismiss = { dismissAllowingStateLoss() },
                    onConfirm = null,
                )
            }
        }

        selectionTarget?.let { target ->
            PlaylistSongsModal(
                target = target,
                onDismiss = { selectionTarget = null },
                onImport = { selectedSongs ->
                    if (selectedSongs.isEmpty()) {
                        showToast(getString(R.string.playlist_x_not_imported, target.playlistName))
                    } else {
                        viewModel.startPlaylistImport(
                            requireContext().applicationContext,
                            target,
                            selectedSongs,
                        )
                    }
                    selectionTarget = null
                },
            )
        }
    }

    override fun onCancel(dialog: DialogInterface) {
        viewModel.cancelPlaylistImport()
        super.onCancel(dialog)
    }

    companion object {
        private const val CONFLICT_TAG = "PLAYLIST_IMPORT_CONFLICT"
    }
}

@Composable
private fun PlaylistSongsModal(
    target: ImportablePlaylistResult,
    onDismiss: () -> Unit,
    onImport: (List<Song>) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val labels = remember(target) { target.songs.getSpannedTitles(context).map { it.toString() } }
    var selected by remember(target) {
        mutableStateOf(
            target.songs.indices
                .map { it.toString() }
                .toSet(),
        )
    }
    ChoiceModal(
        title = stringResource(R.string.select_songs_title),
        options =
            labels.mapIndexed { index, label ->
                AuroraChoiceOption(key = index.toString(), label = label)
            },
        selectedKeys = selected,
        multiSelect = true,
        onSelect = { option ->
            selected =
                if (option.key in selected) {
                    selected - option.key
                } else {
                    selected + option.key
                }
        },
        dismissLabel = stringResource(R.string.action_cancel),
        confirmLabel = stringResource(R.string.import_action),
        onConfirm = {
            onImport(target.songs.filterIndexed { index, _ -> index.toString() in selected })
        },
        onDismissRequest = onDismiss,
    )
}
