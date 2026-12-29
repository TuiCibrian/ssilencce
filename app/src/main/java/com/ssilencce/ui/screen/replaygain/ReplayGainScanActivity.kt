package com.ssilencce.ui.screen.replaygain

import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.READ_MEDIA_AUDIO
import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.content.Intent
import android.os.Bundle
import android.provider.MediaStore
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.extensions.hasR
import com.ssilencce.extensions.hasT
import com.ssilencce.ui.component.base.AbsBaseActivity
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.util.Preferences
import org.koin.androidx.viewmodel.ext.android.viewModel

class ReplayGainScanActivity : AbsBaseActivity() {
    private val viewModel: ReplayGainScanViewModel by viewModel()

    private var permissionRequested = false
    private var prepared = false
    private var writeRequestInFlight = false

    private val writeRequestLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            writeRequestInFlight = false
            if (result.resultCode == RESULT_OK) {
                viewModel.start(Preferences.replayGainSkipExistingTags)
            } else {
                viewModel.onWritePermissionDenied()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            SsilencceTheme {
                val state by viewModel.state.collectAsState()
                ReplayGainScanScreen(
                    state = state,
                    onStart = ::startScan,
                    onCancel = viewModel::cancel,
                    onClose = ::finish,
                )
            }
        }
        prepareIfPermitted()
    }

    override fun getPermissionsToRequest(): Array<String> =
        buildList {
            if (hasT()) add(READ_MEDIA_AUDIO) else add(READ_EXTERNAL_STORAGE)
            if (!hasR()) add(WRITE_EXTERNAL_STORAGE)
        }.toTypedArray()

    override fun onHasPermissionsChanged(hasPermissions: Boolean) {
        if (hasPermissions) {
            prepareIfPermitted()
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            viewModel.cancel()
        }
        super.onDestroy()
    }

    private fun prepareIfPermitted() {
        if (!hasPermissions()) {
            if (!permissionRequested) {
                permissionRequested = true
                requestPermissions()
            }
            return
        }
        if (prepared) return
        prepared = true
        viewModel.prepare(intent.getLongArrayExtra(EXTRA_SONG_IDS) ?: longArrayOf())
    }

    private fun startScan() {
        if (writeRequestInFlight) return
        val ready = viewModel.state.value as? ReplayGainScanUiState.Ready ?: return
        if (!hasR()) {
            viewModel.start(Preferences.replayGainSkipExistingTags)
            return
        }
        val uris = ready.songs.map { it.uri }
        if (uris.isEmpty()) {
            viewModel.onWritePermissionDenied()
            return
        }
        runCatching {
            MediaStore.createWriteRequest(contentResolver, uris)
        }.onSuccess { pendingIntent ->
            writeRequestInFlight = true
            writeRequestLauncher.launch(IntentSenderRequest.Builder(pendingIntent).build())
        }.onFailure {
            viewModel.onWritePermissionDenied()
        }
    }

    companion object {
        const val EXTRA_SONG_IDS = "extra_song_ids"

        fun intent(
            context: android.content.Context,
            songIds: LongArray,
        ): Intent =
            Intent(context, ReplayGainScanActivity::class.java)
                .putExtra(EXTRA_SONG_IDS, songIds.distinct().toLongArray())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReplayGainScanScreen(
    state: ReplayGainScanUiState,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onClose: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.replay_gain_scan_title)) })
        },
    ) { contentPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            var skipExistingTags by rememberSaveable {
                mutableStateOf(Preferences.replayGainSkipExistingTags)
            }
            when (state) {
                ReplayGainScanUiState.Loading -> {
                    AuroraLoadingIndicator()
                    Text(stringResource(R.string.replay_gain_scan_loading))
                }

                is ReplayGainScanUiState.Ready -> {
                    Text(
                        text =
                            stringResource(
                                if (skipExistingTags) {
                                    R.string.replay_gain_scan_summary_skip
                                } else {
                                    R.string.replay_gain_scan_summary
                                },
                                state.songs.size,
                            ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(R.string.replay_gain_scan_album_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.rg_skip_existing_tags),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = stringResource(R.string.rg_skip_existing_tags_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = skipExistingTags,
                            onCheckedChange = { checked ->
                                skipExistingTags = checked
                                Preferences.replayGainSkipExistingTags = checked
                            },
                        )
                    }
                    Button(
                        onClick = onStart,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.replay_gain_scan_start))
                    }
                    TextButton(onClick = onClose) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }

                is ReplayGainScanUiState.Running -> {
                    Text(
                        text =
                            stringResource(
                                R.string.replay_gain_scan_progress,
                                state.completed,
                                state.total,
                            ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    state.currentTitle?.let { title ->
                        Text(
                            text = stringResource(R.string.replay_gain_scan_analyzing, title),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.failed > 0) {
                        Text(
                            text = stringResource(R.string.replay_gain_scan_failed_count, state.failed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (state.skipped > 0) {
                        Text(
                            text =
                                stringResource(
                                    R.string.replay_gain_scan_skipped_count,
                                    state.skipped,
                                ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }

                is ReplayGainScanUiState.Finished -> {
                    Text(
                        text =
                            if (state.cancelled) {
                                stringResource(R.string.replay_gain_scan_cancelled, state.written)
                            } else {
                                stringResource(
                                    R.string.replay_gain_scan_finished,
                                    state.written,
                                    state.failed,
                                )
                            },
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    if (state.skipped > 0) {
                        Text(
                            text =
                                stringResource(
                                    R.string.replay_gain_scan_skipped_count,
                                    state.skipped,
                                ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.failures.isNotEmpty()) {
                        Text(
                            text =
                                stringResource(
                                    R.string.replay_gain_scan_failed_count,
                                    state.failures.size,
                                ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        state.failures.forEach { failure ->
                            Text(
                                text =
                                    stringResource(
                                        R.string.replay_gain_scan_failure_detail,
                                        failure.title,
                                        failure.reason,
                                    ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    Button(
                        onClick = onClose,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.close_action))
                    }
                }

                ReplayGainScanUiState.Empty -> {
                    Text(
                        text = stringResource(R.string.replay_gain_scan_empty),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Button(
                        onClick = onClose,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.close_action))
                    }
                }

                is ReplayGainScanUiState.Error -> {
                    Text(
                        text =
                            when (state.error) {
                                ReplayGainScanError.PermissionDenied -> {
                                    stringResource(R.string.replay_gain_scan_permission_denied)
                                }

                                ReplayGainScanError.Unexpected -> {
                                    stringResource(
                                        R.string.replay_gain_scan_error,
                                        state.detail.orEmpty(),
                                    )
                                }
                            },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = onClose,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.close_action))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
