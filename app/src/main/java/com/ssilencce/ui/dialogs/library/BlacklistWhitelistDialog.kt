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

package com.ssilencce.ui.dialogs.library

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.ssilencce.R
import com.ssilencce.data.local.room.InclExclDao
import com.ssilencce.data.local.room.InclExclEntity
import com.ssilencce.extensions.extraNotNull
import com.ssilencce.extensions.files.getCanonicalPathSafe
import com.ssilencce.extensions.withArgs
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraModalButtonRow
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.AuroraSheetHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetSurface
import com.ssilencce.ui.component.compose.container.ConfirmModal
import com.ssilencce.ui.dialogs.library.FolderChooserDialog.FolderCallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import java.io.File

/**
 * Blacklist/whitelist path manager hosted in the shared Aurora sheet. Folder selection stays on
 * [FolderChooserDialog]; add/remove/clear confirmations use the shared modal.
 */
@OptIn(ExperimentalMaterial3Api::class)
class BlacklistWhitelistDialog :
    AuroraSheetDialogFragment(),
    FolderCallback {
    private val listType: Int by extraNotNull(EXTRA_TYPE)

    private val inclExclDao: InclExclDao by inject<InclExclDao>()

    private var paths by mutableStateOf<List<String>>(emptyList())
    private var loading by mutableStateOf(true)
    private var refreshToken by mutableStateOf(0)
    private var pendingRemoval by mutableStateOf<String?>(null)
    private var clearConfirmVisible by mutableStateOf(false)

    private val isBlacklist: Boolean
        get() = listType == InclExclDao.BLACKLIST

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (childFragmentManager.findFragmentByTag(FOLDER_CHOOSER) as? FolderChooserDialog)?.setCallback(this)
    }

    override fun onResume() {
        super.onResume()
        (childFragmentManager.findFragmentByTag(FOLDER_CHOOSER) as? FolderChooserDialog)?.setCallback(this)
    }

    @Composable
    override fun SheetContent() {
        LaunchedEffect(refreshToken) {
            loading = true
            paths =
                withContext(Dispatchers.IO) {
                    inclExclDao.getPaths(listType).map { it.path }
                }
            loading = false
        }

        AuroraSheetSurface {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
            ) {
                BottomSheetDefaults.DragHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
                AuroraSheetHeader(
                    title = stringResource(if (isBlacklist) R.string.blacklist_title else R.string.whitelist_title),
                    onBack = null,
                )
                if (loading) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AuroraLoadingIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = 440.dp),
                    ) {
                        item {
                            AuroraActionRow(
                                label = stringResource(R.string.add_directory),
                                iconRes = R.drawable.ic_add_24dp,
                                onClick = {
                                    FolderChooserDialog()
                                        .also { it.setCallback(this@BlacklistWhitelistDialog) }
                                        .show(childFragmentManager, FOLDER_CHOOSER)
                                },
                            )
                        }
                        if (paths.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.empty_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                )
                            }
                        } else {
                            items(paths, key = { it }) { path ->
                                AuroraActionRow(
                                    label = path,
                                    iconRes = R.drawable.ic_folder_24dp,
                                    onClick = { pendingRemoval = path },
                                )
                            }
                        }
                    }
                }
                AuroraModalButtonRow(
                    dismissLabel = stringResource(R.string.close_action),
                    confirmLabel = stringResource(R.string.clear_action),
                    confirmEnabled = paths.isNotEmpty() && !loading,
                    destructive = true,
                    onDismiss = { dismissAllowingStateLoss() },
                    onConfirm = { clearConfirmVisible = true },
                )
            }
        }

        pendingRemoval?.let { path ->
            ConfirmModal(
                title = stringResource(R.string.remove_action),
                message =
                    stringResource(
                        if (isBlacklist) R.string.remove_from_blacklist else R.string.remove_from_whitelist,
                    ),
                confirmLabel = stringResource(R.string.remove_action),
                dismissLabel = stringResource(R.string.action_cancel),
                destructive = true,
                onConfirm = {
                    pendingRemoval = null
                    removePath(path)
                },
                onDismissRequest = { pendingRemoval = null },
            )
        }

        if (clearConfirmVisible) {
            ConfirmModal(
                title = stringResource(R.string.clear_action),
                message =
                    stringResource(
                        if (isBlacklist) {
                            R.string.do_you_want_to_clear_the_blacklist
                        } else {
                            R.string.do_you_want_to_clear_the_whitelist
                        },
                    ),
                confirmLabel = stringResource(R.string.clear_action),
                dismissLabel = stringResource(R.string.action_cancel),
                destructive = true,
                onConfirm = {
                    clearConfirmVisible = false
                    clearPaths()
                },
                onDismissRequest = { clearConfirmVisible = false },
            )
        }
    }

    override fun onFolderSelection(
        dialog: FolderChooserDialog,
        folder: File,
    ) {
        val path = folder.getCanonicalPathSafe()
        lifecycleScope.launch(Dispatchers.IO) {
            inclExclDao.insertPath(InclExclEntity(path, listType))
            withContext(Dispatchers.Main) { refreshToken++ }
        }
    }

    private fun removePath(path: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            inclExclDao.deletePath(InclExclEntity(path, listType))
            withContext(Dispatchers.Main) { refreshToken++ }
        }
    }

    private fun clearPaths() {
        lifecycleScope.launch(Dispatchers.IO) {
            inclExclDao.clearPaths(listType)
            withContext(Dispatchers.Main) { refreshToken++ }
        }
    }

    companion object {
        private const val EXTRA_TYPE = "type"
        private const val FOLDER_CHOOSER = "FOLDER_CHOOSER"

        fun newInstance(listType: Int): BlacklistWhitelistDialog =
            BlacklistWhitelistDialog().withArgs {
                putInt(EXTRA_TYPE, listType)
            }
    }
}
