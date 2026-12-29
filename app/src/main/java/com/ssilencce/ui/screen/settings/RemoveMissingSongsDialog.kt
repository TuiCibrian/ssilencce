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

package com.ssilencce.ui.screen.settings

import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.ssilencce.R
import com.ssilencce.data.local.repository.MissingSongsCleanupResult
import com.ssilencce.data.local.repository.Repository
import com.ssilencce.data.model.Song
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.container.AuroraModalContent
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

/**
 * Maintenance action that scans MediaStore for songs whose files no longer exist and removes
 * their playlist entries, play counts, play events and history rows.
 */
class RemoveMissingSongsDialog : AuroraModalDialogFragment() {
    private val repository: Repository by inject()

    private var state by mutableStateOf<CleanupState>(CleanupState.Scanning)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (state is CleanupState.Scanning) {
            scan()
        }
    }

    @Composable
    override fun ModalContent() {
        CleanupContent(
            state = state,
            onRemove = { removeMissingSongs(it) },
            onDismiss = { dismissAllowingStateLoss() },
        )
    }

    private fun scan() {
        lifecycleScope.launch {
            state = CleanupState.Scanning
            val missing =
                withContext(Dispatchers.IO) {
                    runCatching { repository.findMissingSongs() }.getOrDefault(emptyList())
                }
            state =
                if (missing.isEmpty()) {
                    CleanupState.NothingMissing
                } else {
                    CleanupState.Confirm(missing)
                }
        }
    }

    private fun removeMissingSongs(songs: List<Song>) {
        lifecycleScope.launch {
            state = CleanupState.Running
            val result =
                withContext(Dispatchers.IO) {
                    runCatching { repository.removeMissingSongs(songs) }.getOrNull()
                }
            state =
                if (result == null) {
                    CleanupState.Failed
                } else {
                    CleanupState.Done(result)
                }
        }
    }

    companion object {
        const val TAG = "RemoveMissingSongsDialog"
    }
}

private sealed interface CleanupState {
    data object Scanning : CleanupState

    data class Confirm(
        val songs: List<Song>,
    ) : CleanupState

    data object Running : CleanupState

    data class Done(
        val result: MissingSongsCleanupResult,
    ) : CleanupState

    data object NothingMissing : CleanupState

    data object Failed : CleanupState
}

@Composable
private fun CleanupContent(
    state: CleanupState,
    onRemove: (List<Song>) -> Unit,
    onDismiss: () -> Unit,
) {
    val canDismiss = state !is CleanupState.Running
    val dismissLabel =
        when (state) {
            is CleanupState.Confirm,
            CleanupState.Scanning,
            -> stringResource(R.string.action_cancel)

            else -> null
        }
    val confirmLabel =
        when (state) {
            is CleanupState.Confirm -> stringResource(R.string.remove_missing_songs_positive)

            is CleanupState.Done,
            CleanupState.NothingMissing,
            CleanupState.Failed,
            -> stringResource(R.string.close_action)

            else -> null
        }
    AuroraModalContent(
        title = stringResource(R.string.remove_missing_songs_title),
        onDismissRequest = { if (canDismiss) onDismiss() },
        dismissLabel = dismissLabel,
        confirmLabel = confirmLabel,
        onDismiss = onDismiss,
        onConfirm = {
            when (state) {
                is CleanupState.Confirm -> onRemove(state.songs)
                else -> onDismiss()
            }
        },
    ) {
        when (state) {
            CleanupState.Scanning -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AuroraLoadingIndicator(size = 24.dp)
                    Text(
                        text = stringResource(R.string.remove_missing_songs_scanning),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            is CleanupState.Confirm -> {
                Text(
                    text =
                        stringResource(
                            R.string.remove_missing_songs_confirm,
                            state.songs.size,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            CleanupState.Running -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AuroraLoadingIndicator(
                        modifier = Modifier.padding(end = 8.dp),
                        size = 24.dp,
                    )
                    Text(
                        text = stringResource(R.string.saving_changes),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            is CleanupState.Done -> {
                Text(
                    text =
                        stringResource(
                            R.string.remove_missing_songs_done,
                            state.result.missingSongs,
                            state.result.playlistEntries,
                            state.result.playCountEntries + state.result.playEventEntries,
                            state.result.historyEntries,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            CleanupState.NothingMissing -> {
                Text(
                    text = stringResource(R.string.remove_missing_songs_none),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            CleanupState.Failed -> {
                Text(
                    text = stringResource(R.string.remove_missing_songs_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
    }
}
