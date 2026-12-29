package com.ssilencce.ui.screen.settings.backup

import android.os.Bundle
import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.ssilencce.R
import com.ssilencce.data.local.video.SongVideoStore
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.util.backup.BackupExtra
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Manual-backup content picker. Extras are listed from [BackupExtra] and every
 * default-on extra starts checked; the caller receives the selected names through
 * the FragmentResult API so a recreated dialog still reports to a live listener.
 */
class BackupOptionsDialogFragment : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        var checkedMask by rememberSaveable {
            mutableIntStateOf(arguments?.getInt(ARG_SELECTED_MASK) ?: defaultBackupMask())
        }
        val context = LocalContext.current
        val songVideoUsage by
            produceState<SongVideoUsage?>(initialValue = null, context) {
                val appContext = context.applicationContext
                value =
                    withContext(Dispatchers.IO) {
                        val files = SongVideoStore.videoFiles(appContext)
                        if (files.isEmpty()) {
                            null
                        } else {
                            SongVideoUsage(count = files.size, bytes = files.sumOf { it.length() })
                        }
                    }
            }
        val songVideoSummary =
            songVideoUsage?.let { usage ->
                stringResource(
                    R.string.backup_song_videos_summary_sized,
                    Formatter.formatShortFileSize(context, usage.bytes),
                    usage.count,
                )
            }
        ChoiceModal(
            title = stringResource(R.string.backup_options_title),
            supportingText = stringResource(R.string.backup_options_message),
            options =
                BackupExtra.entries.mapIndexed { index, extra ->
                    AuroraChoiceOption(
                        key = index.toString(),
                        label = stringResource(extra.titleRes),
                        summary =
                            if (extra == BackupExtra.SongVideos && songVideoSummary != null) {
                                songVideoSummary
                            } else {
                                stringResource(extra.summaryRes)
                            },
                    )
                },
            selectedKeys =
                BackupExtra.entries.indices
                    .filter { index -> checkedMask and (1 shl index) != 0 }
                    .map { it.toString() }
                    .toSet(),
            multiSelect = true,
            onDismissRequest = { dismissAllowingStateLoss() },
            onSelect = { option ->
                val index = option.key.toInt()
                checkedMask =
                    if (checkedMask and (1 shl index) != 0) {
                        checkedMask and (1 shl index).inv()
                    } else {
                        checkedMask or (1 shl index)
                    }
            },
            confirmLabel = stringResource(R.string.backup_create_action),
            onConfirm = {
                submit(
                    BackupExtra.entries.filterIndexed { index, _ ->
                        checkedMask and (1 shl index) != 0
                    },
                )
            },
        )
    }

    private fun submit(selected: List<BackupExtra>) {
        parentFragmentManager.setFragmentResult(
            RESULT_KEY,
            Bundle().apply { putStringArrayList(RESULT_EXTRAS, ArrayList(selected.map { it.name })) },
        )
        dismissAllowingStateLoss()
    }

    companion object {
        const val TAG = "BackupOptionsDialog"
        const val RESULT_KEY = "backup_options_result"
        const val RESULT_EXTRAS = "backup_options_extras"

        private const val ARG_SELECTED_MASK = "backup_options_mask"

        fun newInstance(
            defaults: Collection<BackupExtra> = BackupExtra.entries.filter { it.includedByDefault },
        ): BackupOptionsDialogFragment {
            var mask = 0
            defaults.forEach { extra ->
                val index = BackupExtra.entries.indexOf(extra)
                if (index >= 0) mask = mask or (1 shl index)
            }
            return BackupOptionsDialogFragment().apply {
                arguments = Bundle().apply { putInt(ARG_SELECTED_MASK, mask) }
            }
        }
    }
}

private fun defaultBackupMask(): Int =
    BackupExtra.entries
        .filter { it.includedByDefault }
        .fold(0) { result, extra -> result or (1 shl BackupExtra.entries.indexOf(extra)) }

private data class SongVideoUsage(
    val count: Int,
    val bytes: Long,
)
