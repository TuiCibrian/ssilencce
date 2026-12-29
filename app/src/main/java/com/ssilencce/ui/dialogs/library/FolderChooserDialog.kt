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

import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.READ_MEDIA_AUDIO
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Bundle
import android.os.Environment.getExternalStorageDirectory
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat.checkSelfPermission
import androidx.lifecycle.lifecycleScope
import com.ssilencce.R
import com.ssilencce.core.sort.SortField
import com.ssilencce.core.sort.sortedByName
import com.ssilencce.extensions.hasT
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraModalButtonRow
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.AuroraSheetHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetSurface
import com.ssilencce.util.StorageUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * @author Christians M. A. (mardous)
 */
@OptIn(ExperimentalMaterial3Api::class)
class FolderChooserDialog : AuroraSheetDialogFragment() {
    private var currentPath by mutableStateOf(getExternalStorageDirectory().absolutePath)
    private var title by mutableStateOf<String?>(null)
    private var entries by mutableStateOf<List<FolderEntry>>(emptyList())
    private var canGoUp by mutableStateOf(false)
    private var loading by mutableStateOf(true)
    private var permissionDenied by mutableStateOf(false)
    private var callback: FolderCallback? = null

    private val currentFolder: File
        get() = File(currentPath)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionDenied =
            if (hasT()) {
                checkSelfPermission(requireActivity(), READ_MEDIA_AUDIO) != PERMISSION_GRANTED
            } else {
                checkSelfPermission(requireActivity(), READ_EXTERNAL_STORAGE) != PERMISSION_GRANTED
            }
        savedInstanceState?.getString(STATE_CURRENT_PATH)?.let { currentPath = it }
        if (!permissionDenied) {
            reload()
        } else {
            loading = false
        }
    }

    @Composable
    override fun SheetContent() {
        AuroraSheetSurface {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
            ) {
                BottomSheetDefaults.DragHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
                if (permissionDenied) {
                    PermissionDeniedContent()
                } else {
                    AuroraSheetHeader(
                        title = title,
                        onBack = if (canGoUp) ({ goUp() }) else null,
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
                                    .heightIn(max = 520.dp),
                        ) {
                            items(entries, key = { it.path }) { entry ->
                                AuroraActionRow(
                                    label = entry.label,
                                    iconRes = entry.iconRes,
                                    onClick = { open(entry) },
                                )
                            }
                        }
                    }
                    AuroraModalButtonRow(
                        dismissLabel = stringResource(android.R.string.cancel),
                        confirmLabel = stringResource(R.string.add_action),
                        onDismiss = { dismissAllowingStateLoss() },
                        onConfirm = {
                            callback?.onFolderSelection(this@FolderChooserDialog, currentFolder)
                            dismissAllowingStateLoss()
                        },
                    )
                }
            }
        }
    }

    @Composable
    private fun PermissionDeniedContent() {
        AuroraSheetHeader(title = stringResource(R.string.permissions_denied), onBack = null)
        Text(
            text = stringResource(R.string.permission_external_storage_denied),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        AuroraModalButtonRow(
            dismissLabel = stringResource(android.R.string.ok),
            confirmLabel = null,
            onDismiss = { dismissAllowingStateLoss() },
            onConfirm = null,
        )
    }

    private fun reload() {
        val path = currentPath
        val storageTitle = getString(R.string.select_storage_title)
        loading = true
        lifecycleScope.launch {
            val snapshot =
                withContext(Dispatchers.IO) {
                    buildSnapshot(File(path), storageTitle)
                }
            title = snapshot.title
            entries = snapshot.entries
            canGoUp = snapshot.canGoUp
            loading = false
        }
    }

    private fun open(entry: FolderEntry) {
        currentPath = entry.path
        reload()
    }

    private fun goUp() {
        val parent = currentFolder.parentFile ?: return
        currentPath = parent.absolutePath
        reload()
    }

    private fun buildSnapshot(
        folder: File,
        storageTitle: String,
    ): FolderSnapshot {
        if (isEmulatedDir(folder)) {
            val volumes =
                StorageUtil.storageVolumes.map { volume ->
                    val device = runCatching { StorageUtil.getStorageDevice(volume.file) }.getOrNull()
                    FolderEntry(
                        label = device?.fileName ?: volume.file.name,
                        path = volume.file.absolutePath,
                        iconRes = device?.iconRes ?: R.drawable.ic_folder_24dp,
                    )
                }
            return FolderSnapshot(
                title = storageTitle,
                entries = volumes,
                canGoUp = false,
            )
        }
        val contents =
            folder
                .listFiles()
                ?.filter { it.isDirectory }
                ?.sortedByName(SortField.Path) { it.name }
                .orEmpty()
                .map { child ->
                    val device = runCatching { StorageUtil.getStorageDevice(child) }.getOrNull()
                    FolderEntry(
                        label = device?.fileName ?: child.name,
                        path = child.absolutePath,
                        iconRes = device?.iconRes ?: R.drawable.ic_folder_24dp,
                    )
                }
        val device = runCatching { StorageUtil.getStorageDevice(folder) }.getOrNull()
        return FolderSnapshot(
            title = device?.fileName ?: folder.name,
            entries = contents,
            canGoUp = folder.parentFile != null,
        )
    }

    private fun isEmulatedDir(folder: File?): Boolean {
        if (folder == null) {
            return false
        }
        val canonical = runCatching { folder.canonicalPath }.getOrNull() ?: return false
        return StorageUtil.storageVolumes.any {
            it.file.parent == canonical
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_CURRENT_PATH, currentPath)
    }

    fun setCallback(callback: FolderCallback) {
        this.callback = callback
    }

    interface FolderCallback {
        fun onFolderSelection(
            dialog: FolderChooserDialog,
            folder: File,
        )
    }

    private data class FolderEntry(
        val label: String,
        val path: String,
        val iconRes: Int,
    )

    private data class FolderSnapshot(
        val title: String,
        val entries: List<FolderEntry>,
        val canGoUp: Boolean,
    )

    companion object {
        private const val STATE_CURRENT_PATH = "current_path"
    }
}
