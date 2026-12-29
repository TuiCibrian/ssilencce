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

package com.ssilencce.ui.dialogs

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import com.ssilencce.R
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.ui.component.compose.container.ConfirmModal
import com.ssilencce.util.ShortcutEntityType
import com.ssilencce.util.ShortcutHelper
import com.ssilencce.util.m3u.PlaylistExportExecutor
import com.ssilencce.util.m3u.PlaylistExportFormat
import java.util.UUID

/**
 * Small Compose dialogs for short, non-blocking choices and confirmations.
 *
 * Result-producing dialogs use the FragmentResult API with a stable request key. Callers register
 * that key in onCreate, so a dialog restored by configuration change still finds its listener.
 * Export and shortcut confirmations are action-owned: all data needed to complete the action is
 * carried in dialog arguments, so their result does not depend on a transient fragment callback.
 */
class ComposeChoiceDialogFragment : AuroraModalDialogFragment() {
    private var exportSubmitted = false

    @Composable
    override fun ModalContent() {
        val options = arguments?.getStringArrayList(ARG_OPTIONS).orEmpty()
        val selected = arguments?.getInt(ARG_SELECTED, -1) ?: -1
        if (selected >= 0) {
            ChoiceModal(
                title = arguments?.getString(ARG_TITLE).orEmpty(),
                options =
                    options.mapIndexed { index, option ->
                        AuroraChoiceOption(key = index.toString(), label = option)
                    },
                selectedKeys = setOf(selected.toString()),
                onSelect = { option -> option.key.toIntOrNull()?.let(::submit) },
                onDismissRequest = { dismissAllowingStateLoss() },
            )
        } else {
            AuroraModal(
                title = arguments?.getString(ARG_TITLE).orEmpty(),
                onDismissRequest = { dismissAllowingStateLoss() },
                dismissLabel = stringResource(R.string.action_cancel),
                onDismiss = { dismissAllowingStateLoss() },
            ) {
                options.forEachIndexed { index, option ->
                    AuroraActionRow(
                        label = option,
                        onClick = { submit(index) },
                    )
                }
            }
        }
    }

    private fun submit(index: Int) {
        val exportIds = arguments?.getLongArray(ARG_EXPORT_PLAYLIST_IDS)
        if (exportIds != null) {
            if (exportSubmitted) return
            exportSubmitted = true
            val token = arguments?.getString(ARG_EXPORT_TOKEN) ?: return
            val format = PlaylistExportFormat.entries.getOrNull(index) ?: return
            val appContext = requireContext().applicationContext
            dismissAllowingStateLoss()
            PlaylistExportExecutor.start(token, exportIds.toList(), format, appContext)
            return
        }
        val key = arguments?.getString(ARG_RESULT_KEY) ?: return
        parentFragmentManager.setFragmentResult(
            key,
            Bundle().apply { putInt(RESULT_SELECTED_INDEX, index) },
        )
        dismissAllowingStateLoss()
    }

    companion object {
        const val RESULT_SELECTED_INDEX = "compose_dialog_selected_index"

        private const val ARG_TITLE = "title"
        private const val ARG_OPTIONS = "options"
        private const val ARG_SELECTED = "selected"
        private const val ARG_RESULT_KEY = "result_key"
        private const val ARG_EXPORT_PLAYLIST_IDS = "export_playlist_ids"
        private const val ARG_EXPORT_TOKEN = "export_token"

        fun newInstance(
            title: String,
            options: List<String>,
            selectedIndex: Int,
            resultKey: String? = null,
            exportPlaylistIds: LongArray? = null,
            exportToken: String? = null,
        ): ComposeChoiceDialogFragment =
            ComposeChoiceDialogFragment().apply {
                arguments =
                    Bundle().apply {
                        putString(ARG_TITLE, title)
                        putStringArrayList(ARG_OPTIONS, ArrayList(options))
                        putInt(ARG_SELECTED, selectedIndex)
                        resultKey?.let { putString(ARG_RESULT_KEY, it) }
                        exportPlaylistIds?.let { putLongArray(ARG_EXPORT_PLAYLIST_IDS, it) }
                        exportToken?.let { putString(ARG_EXPORT_TOKEN, it) }
                    }
            }
    }
}

class ComposeConfirmDialogFragment : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        ConfirmModal(
            title = arguments?.getString(ARG_TITLE).orEmpty(),
            message = arguments?.getString(ARG_MESSAGE).orEmpty(),
            confirmLabel = arguments?.getString(ARG_POSITIVE).orEmpty(),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                addShortcut(
                    type =
                        arguments?.getString(ARG_SHORTCUT_TYPE)?.let { name ->
                            ShortcutEntityType.entries.firstOrNull { it.name == name }
                        },
                    id = arguments?.getString(ARG_SHORTCUT_ID).orEmpty(),
                    name = arguments?.getString(ARG_SHORTCUT_NAME).orEmpty(),
                    path = arguments?.getString(ARG_SHORTCUT_PATH),
                )
                dismissAllowingStateLoss()
            },
            onDismissRequest = { dismissAllowingStateLoss() },
        )
    }

    private fun addShortcut(
        type: ShortcutEntityType?,
        id: String,
        name: String,
        path: String?,
    ) {
        if (type == null || id.isBlank() || name.isBlank()) return
        val context = requireContext().applicationContext
        val added = ShortcutHelper.add(context, type, id, name, path)
        context.showToast(if (added) R.string.shortcut_added else R.string.shortcut_limit_reached)
    }

    companion object {
        private const val ARG_TITLE = "title"
        private const val ARG_MESSAGE = "message"
        private const val ARG_POSITIVE = "positive"
        private const val ARG_SHORTCUT_TYPE = "shortcut_type"
        private const val ARG_SHORTCUT_ID = "shortcut_id"
        private const val ARG_SHORTCUT_NAME = "shortcut_name"
        private const val ARG_SHORTCUT_PATH = "shortcut_path"

        fun newInstance(
            title: String,
            message: String,
            positive: String,
            shortcutType: ShortcutEntityType? = null,
            shortcutId: String? = null,
            shortcutName: String? = null,
            shortcutPath: String? = null,
        ): ComposeConfirmDialogFragment =
            ComposeConfirmDialogFragment().apply {
                arguments =
                    Bundle().apply {
                        putString(ARG_TITLE, title)
                        putString(ARG_MESSAGE, message)
                        putString(ARG_POSITIVE, positive)
                        shortcutType?.let {
                            putString(ARG_SHORTCUT_TYPE, it.name)
                            putString(ARG_SHORTCUT_ID, shortcutId)
                            putString(ARG_SHORTCUT_NAME, shortcutName)
                            putString(ARG_SHORTCUT_PATH, shortcutPath)
                        }
                    }
            }
    }
}

fun Fragment.showComposeChoice(
    title: String,
    options: List<String>,
    selectedIndex: Int = -1,
    resultKey: String,
) {
    ComposeChoiceDialogFragment
        .newInstance(title, options, selectedIndex, resultKey)
        .show(parentFragmentManager, "compose-choice-$resultKey")
}

fun Fragment.showExportFormatChoice(playlistIds: List<Long>) {
    val formats = PlaylistExportFormat.entries
    ComposeChoiceDialogFragment
        .newInstance(
            title = getString(R.string.export_format_title),
            options = formats.map { getString(it.titleRes) },
            selectedIndex = -1,
            exportPlaylistIds = playlistIds.toLongArray(),
            exportToken = UUID.randomUUID().toString(),
        ).show(parentFragmentManager, "compose-export-format")
}

fun Fragment.showShortcutConfirm(
    type: ShortcutEntityType,
    id: String,
    name: String,
    path: String? = null,
) {
    ComposeConfirmDialogFragment
        .newInstance(
            title = getString(R.string.shortcut_confirm_title),
            message = getString(R.string.shortcut_confirm_message, name),
            positive = getString(R.string.add_to_home),
            shortcutType = type,
            shortcutId = id,
            shortcutName = name,
            shortcutPath = path,
        ).show(parentFragmentManager, "compose-shortcut-confirm")
}
