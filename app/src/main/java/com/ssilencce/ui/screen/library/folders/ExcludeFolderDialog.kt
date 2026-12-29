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

package com.ssilencce.ui.screen.library.folders

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.ssilencce.R
import com.ssilencce.data.local.room.InclExclDao
import com.ssilencce.data.local.room.InclExclEntity
import com.ssilencce.extensions.files.getCanonicalPathSafe
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.ui.screen.library.ReloadType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import java.io.File

/**
 * Confirms and writes a folder path into the existing blacklist. Used both from the folder list
 * item menu and for the folder currently open in the Folders tab.
 */
class ExcludeFolderDialog : AuroraModalDialogFragment() {
    private val inclExclDao: InclExclDao by inject()
    private val libraryViewModel: LibraryViewModel by activityViewModel()

    private val folderPath: String
        get() = requireArguments().getString(ARG_PATH).orEmpty()

    private val folderName: String
        get() = requireArguments().getString(ARG_NAME).orEmpty()

    private var working by mutableStateOf(false)

    @Composable
    override fun ModalContent() {
        AuroraModal(
            title = stringResource(R.string.exclude_folder_title),
            onDismissRequest = { if (!working) dismissAllowingStateLoss() },
            supportingText = stringResource(R.string.exclude_folder_message, folderName),
            dismissLabel = stringResource(R.string.action_cancel),
            confirmLabel = stringResource(R.string.exclude_folder_positive),
            confirmEnabled = !working,
            onDismiss = { if (!working) dismissAllowingStateLoss() },
            onConfirm = { excludeFolder() },
        )
    }

    private fun excludeFolder() {
        if (working) return
        if (folderPath.isBlank()) {
            dismissAllowingStateLoss()
            return
        }
        working = true
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    inclExclDao.insertPath(
                        InclExclEntity(
                            File(folderPath).getCanonicalPathSafe(),
                            InclExclDao.BLACKLIST,
                        ),
                    )
                }
                val appContext = context?.applicationContext ?: return@launch
                appContext.showToast(R.string.folder_excluded)
                libraryViewModel.forceReload(ReloadType.Folders)
                notifyMediaStoreChanged(appContext)
            } finally {
                dismissAllowingStateLoss()
            }
        }
    }

    companion object {
        private const val ARG_PATH = "path"
        private const val ARG_NAME = "name"
        private const val TAG = "ExcludeFolderDialog"

        fun show(
            fragment: Fragment,
            path: String,
            name: String,
        ) {
            if (path.isBlank()) return
            ExcludeFolderDialog()
                .apply {
                    arguments =
                        Bundle().apply {
                            putString(ARG_PATH, path)
                            putString(ARG_NAME, name)
                        }
                }.show(fragment.childFragmentManager, TAG)
        }
    }
}
