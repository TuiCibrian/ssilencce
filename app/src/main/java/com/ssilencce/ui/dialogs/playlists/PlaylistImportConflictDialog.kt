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

import android.content.DialogInterface
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.ui.component.base.applyImeSafeWindow
import com.ssilencce.ui.component.compose.container.AuroraChoiceRow
import com.ssilencce.ui.component.compose.container.AuroraModalContent
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.ui.screen.library.PlaylistImportConflictState
import com.ssilencce.ui.screen.library.PlaylistImportGeneralError
import com.ssilencce.ui.screen.library.PlaylistImportRenameError
import com.ssilencce.ui.screen.library.PlaylistImportReplaceBlock
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * Compose conflict resolver for a device-playlist import whose exact source name already
 * exists. Keep both is the default; Replace is only available for one non-Favorites match.
 */
class PlaylistImportConflictDialogFragment : AuroraModalDialogFragment() {
    private val viewModel: LibraryViewModel by activityViewModel()

    @Composable
    override fun ModalContent() {
        val state by viewModel.playlistImportConflict.collectAsState()
        val current = state
        LaunchedEffect(current) {
            if (current == null) {
                dismissAllowingStateLoss()
            }
        }
        LaunchedEffect(current?.applying) {
            dialog?.setCancelable(current?.applying != true)
        }
        if (current != null) {
            PlaylistImportConflictContent(
                state = current,
                onCancel = {
                    viewModel.cancelPlaylistImport()
                    dismissAllowingStateLoss()
                },
                onKeepBoth = { viewModel.applyKeepBoth(requireContext().applicationContext) },
                onReplace = { viewModel.applyReplace(requireContext().applicationContext) },
                onRename = { name ->
                    viewModel.applyRename(requireContext().applicationContext, name)
                },
                onRenameChanged = viewModel::clearPlaylistImportRenameError,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        applyImeSafeWindow()
    }

    override fun onCancel(dialog: DialogInterface) {
        if (viewModel.playlistImportConflict.value?.applying == true) return
        viewModel.cancelPlaylistImport()
        super.onCancel(dialog)
    }
}

private enum class PlaylistImportChoice {
    KeepBoth,
    Replace,
    Rename,
}

@Composable
private fun PlaylistImportConflictContent(
    state: PlaylistImportConflictState,
    onCancel: () -> Unit,
    onKeepBoth: () -> Unit,
    onReplace: () -> Unit,
    onRename: (String) -> Unit,
    onRenameChanged: () -> Unit,
) {
    var choice by remember(state.sourceName) {
        mutableStateOf(
            if (state.defaultName != null) PlaylistImportChoice.KeepBoth else PlaylistImportChoice.Rename,
        )
    }
    var renameText by remember(state.sourceName) {
        mutableStateOf(state.defaultName ?: state.sourceName)
    }
    LaunchedEffect(state.defaultName) {
        if (state.defaultName == null && choice == PlaylistImportChoice.KeepBoth) {
            choice = PlaylistImportChoice.Rename
        }
    }

    val cleanName = renameText.trim()
    val localRenameError =
        when {
            cleanName.isEmpty() -> PlaylistImportRenameError.Blank
            cleanName in state.existingNames -> PlaylistImportRenameError.Duplicate
            else -> null
        }
    val renameError = state.renameError ?: localRenameError
    val canApply =
        !state.applying &&
            when (choice) {
                PlaylistImportChoice.KeepBoth -> state.defaultName != null
                PlaylistImportChoice.Replace -> state.canReplace
                PlaylistImportChoice.Rename -> renameError == null
            }

    AuroraModalContent(
        title = stringResource(R.string.import_conflict_title),
        onDismissRequest = { if (!state.applying) onCancel() },
        dismissLabel = stringResource(R.string.action_cancel),
        confirmLabel = stringResource(R.string.import_conflict_apply),
        confirmEnabled = canApply,
        onDismiss = { if (!state.applying) onCancel() },
        onConfirm = {
            when (choice) {
                PlaylistImportChoice.KeepBoth -> onKeepBoth()
                PlaylistImportChoice.Replace -> onReplace()
                PlaylistImportChoice.Rename -> onRename(cleanName)
            }
        },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp),
        ) {
            Text(
                text =
                    stringResource(
                        R.string.import_conflict_message,
                        state.sourceName,
                        state.selectedSongCount,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
            AuroraChoiceRow(
                label = stringResource(R.string.import_keep_both),
                summary =
                    state.defaultName?.let {
                        stringResource(R.string.import_keep_both_summary, it)
                    } ?: stringResource(R.string.import_keep_both_unavailable),
                selected = choice == PlaylistImportChoice.KeepBoth,
                enabled = !state.applying && state.defaultName != null,
                onClick = { choice = PlaylistImportChoice.KeepBoth },
            )
            AuroraChoiceRow(
                label = stringResource(R.string.import_replace_existing),
                summary =
                    if (state.canReplace) {
                        stringResource(
                            R.string.import_replace_warning,
                            state.existingSongCount,
                            state.sourceName,
                            state.selectedSongCount,
                        )
                    } else {
                        when (state.replaceBlock) {
                            PlaylistImportReplaceBlock.Favorites -> {
                                stringResource(R.string.import_replace_favorites)
                            }

                            PlaylistImportReplaceBlock.MultipleMatches -> {
                                stringResource(R.string.import_replace_ambiguous)
                            }

                            null -> {
                                stringResource(R.string.import_replace_unavailable)
                            }
                        }
                    },
                selected = choice == PlaylistImportChoice.Replace,
                enabled = !state.applying && state.canReplace,
                onClick = { choice = PlaylistImportChoice.Replace },
            )
            AuroraChoiceRow(
                label = stringResource(R.string.import_rename_new),
                summary = stringResource(R.string.import_rename_summary),
                selected = choice == PlaylistImportChoice.Rename,
                enabled = !state.applying,
                onClick = { choice = PlaylistImportChoice.Rename },
            )

            if (choice == PlaylistImportChoice.Rename) {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = {
                        renameText = it
                        onRenameChanged()
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    enabled = !state.applying,
                    label = { Text(stringResource(R.string.import_rename_hint)) },
                    singleLine = true,
                    isError = renameError != null,
                    supportingText =
                        renameError?.let { error ->
                            {
                                Text(
                                    when (error) {
                                        PlaylistImportRenameError.Blank -> {
                                            stringResource(R.string.import_name_blank)
                                        }

                                        PlaylistImportRenameError.Duplicate -> {
                                            stringResource(R.string.import_name_taken, cleanName)
                                        }
                                    },
                                )
                            }
                        },
                )
            }

            state.generalError?.let { error ->
                Text(
                    text =
                        when (error) {
                            PlaylistImportGeneralError.SuffixExhausted -> {
                                stringResource(R.string.import_conflict_suffix_exhausted)
                            }

                            PlaylistImportGeneralError.NameTaken -> {
                                stringResource(R.string.import_conflict_name_taken)
                            }

                            PlaylistImportGeneralError.ConflictChanged -> {
                                stringResource(R.string.import_conflict_changed)
                            }

                            PlaylistImportGeneralError.DatabaseFailure -> {
                                stringResource(R.string.import_conflict_failed)
                            }
                        },
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }

            if (state.applying) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}
