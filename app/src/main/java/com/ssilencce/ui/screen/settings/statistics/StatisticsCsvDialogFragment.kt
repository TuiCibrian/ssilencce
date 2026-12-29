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

package com.ssilencce.ui.screen.settings.statistics

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.ssilencce.R
import com.ssilencce.ui.component.compose.container.AuroraChoiceRow
import com.ssilencce.ui.component.compose.container.AuroraModalButtonRow
import com.ssilencce.ui.component.compose.container.AuroraSectionHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.AuroraSheetHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetSurface
import com.ssilencce.ui.component.compose.container.AuroraSwitchRow
import com.ssilencce.util.statistics.StatisticsCsvCadence
import com.ssilencce.util.statistics.StatisticsCsvController
import com.ssilencce.util.statistics.StatisticsCsvFailure
import com.ssilencce.util.statistics.StatisticsCsvLastResult
import java.text.DateFormat
import java.util.Date

class StatisticsCsvDialogFragment : AuroraSheetDialogFragment() {
    private val controller by lazy { StatisticsCsvController(requireContext()) }

    @Composable
    override fun SheetContent() {
        StatisticsCsvSheet(
            controller = controller,
            onDismiss = { dismissAllowingStateLoss() },
        )
    }

    companion object {
        const val TAG = "StatisticsCsvDialog"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatisticsCsvSheet(
    controller: StatisticsCsvController,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val failureMessage = stringResource(R.string.automatic_statistics_csv_failure)
    val folderRequiredMessage = stringResource(R.string.automatic_statistics_csv_folder_required)
    val state by controller.state.collectAsState()
    var enabled by remember { mutableStateOf(state.enabled) }
    var cadence by remember { mutableStateOf(state.cadence) }
    var destination by remember { mutableStateOf(state.destination) }
    var destinationName by remember { mutableStateOf(state.destinationName) }
    var error by remember { mutableStateOf<String?>(null) }

    val folderPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            if (controller.rememberDestination(uri)) {
                destination = uri
                destinationName = resolveFolderName(context, uri)
                error = null
            } else {
                error = failureMessage
            }
        }

    AuroraSheetSurface {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
        ) {
            BottomSheetDefaults.DragHandle(Modifier.align(Alignment.CenterHorizontally))
            AuroraSheetHeader(
                title = stringResource(R.string.automatic_statistics_csv_title),
                onBack = null,
            )
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
            ) {
                Text(
                    text = stringResource(R.string.automatic_statistics_csv_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.stats_history_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(12.dp))
                AuroraSwitchRow(
                    title = stringResource(R.string.automatic_statistics_csv_title),
                    summary = stringResource(R.string.automatic_statistics_csv_summary),
                    checked = enabled,
                    onCheckedChange = {
                        enabled = it
                        error = null
                    },
                )

                Spacer(Modifier.height(12.dp))
                AuroraSectionHeader(stringResource(R.string.automatic_statistics_csv_frequency_title))
                StatisticsCsvCadence.entries.forEach { option ->
                    AuroraChoiceRow(
                        label = stringResource(option.labelRes()),
                        selected = cadence == option,
                        onClick = { cadence = option },
                    )
                }

                Spacer(Modifier.height(12.dp))
                AuroraSectionHeader(stringResource(R.string.automatic_statistics_csv_folder_title))
                Text(
                    text = destinationName ?: stringResource(R.string.automatic_statistics_csv_folder_none),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
                OutlinedButton(
                    onClick = { folderPicker.launch(null) },
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Text(stringResource(R.string.automatic_statistics_csv_choose_folder))
                }

                Spacer(Modifier.height(12.dp))
                LastRunStatus(state.lastAttemptAt, state.lastResult, state.lastError)

                error?.let { message ->
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            AuroraModalButtonRow(
                dismissLabel = stringResource(R.string.action_cancel),
                confirmLabel = stringResource(R.string.action_save),
                onDismiss = onDismiss,
                onConfirm = {
                    error = null
                    when (controller.configure(enabled, cadence, destination)) {
                        StatisticsCsvController.ConfigureResult.Success -> onDismiss()
                        StatisticsCsvController.ConfigureResult.MissingFolder -> error = folderRequiredMessage
                        StatisticsCsvController.ConfigureResult.PermissionDenied -> error = failureMessage
                    }
                },
            )
        }
    }
}

@Composable
private fun LastRunStatus(
    lastAttemptAt: Long,
    result: StatisticsCsvLastResult,
    lastError: String?,
) {
    if (lastAttemptAt == 0L) {
        Text(
            text = stringResource(R.string.automatic_statistics_csv_never_run),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val formatted =
        remember(lastAttemptAt) {
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(lastAttemptAt))
        }
    Text(
        text = stringResource(R.string.automatic_statistics_csv_last_run, formatted),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    when (result) {
        StatisticsCsvLastResult.Success -> {
            Text(
                text = stringResource(R.string.automatic_statistics_csv_success),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        StatisticsCsvLastResult.NoData -> {
            Text(
                text = stringResource(R.string.automatic_statistics_csv_no_data),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        StatisticsCsvLastResult.Failure -> {
            Text(
                text = stringResource(R.string.automatic_statistics_csv_failure),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 2.dp),
            )
            StatisticsCsvFailure.fromStorageValue(lastError)?.let { failure ->
                Text(
                    text = stringResource(failure.messageRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }

        StatisticsCsvLastResult.None -> {
            Unit
        }
    }
}

private fun resolveFolderName(
    context: Context,
    uri: Uri,
): String =
    runCatching { DocumentFile.fromTreeUri(context, uri)?.name }.getOrNull()
        ?: uri.lastPathSegment
        ?: context.getString(R.string.automatic_statistics_csv_folder_none)
