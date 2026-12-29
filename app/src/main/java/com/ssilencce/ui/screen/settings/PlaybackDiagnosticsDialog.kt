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

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import com.ssilencce.R
import com.ssilencce.playback.PlaybackDiagnostics
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.container.AuroraModalContent
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.feedback.AuroraFeedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings > Advanced viewer for the bounded persisted playback diagnostics ring buffer.
 * Copy, Share and Clear all run off the main thread where they touch the diagnostics store.
 */
class PlaybackDiagnosticsDialog : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        val context = LocalContext.current
        var entries by remember { mutableStateOf<List<String>>(emptyList()) }
        var loaded by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val emptyText = stringResource(R.string.playback_diagnostics_empty)
        val copyLabel = stringResource(R.string.playback_diagnostics_copy)
        val copiedText = stringResource(R.string.playback_diagnostics_copied)
        val shareLabel = stringResource(R.string.playback_diagnostics_share)
        val shareTitle = stringResource(R.string.playback_diagnostics_share_title)
        val shareUnavailable = stringResource(R.string.playback_diagnostics_share_unavailable)
        val clearLabel = stringResource(R.string.playback_diagnostics_clear)
        val clearedText = stringResource(R.string.playback_diagnostics_cleared)
        val entriesText = remember(entries) { entries.joinToString("\n") }
        val appContext = context.applicationContext

        LaunchedEffect(Unit) {
            entries = withContext(Dispatchers.IO) { PlaybackDiagnostics.readEntries() }
            loaded = true
        }

        AuroraModalContent(
            title = stringResource(R.string.playback_diagnostics_title),
            onDismissRequest = { dismissAllowingStateLoss() },
            dismissLabel = stringResource(R.string.close_action),
            onDismiss = { dismissAllowingStateLoss() },
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(
                        onClick = {
                            val clipboard = appContext.getSystemService<ClipboardManager>() ?: return@TextButton
                            clipboard.setPrimaryClip(ClipData.newPlainText("Playback diagnostics", entriesText))
                            AuroraFeedback.show(copiedText)
                        },
                        enabled = entriesText.isNotEmpty(),
                    ) {
                        Text(copyLabel)
                    }
                    TextButton(
                        onClick = {
                            val sendIntent =
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, shareTitle)
                                    putExtra(Intent.EXTRA_TEXT, entriesText)
                                }
                            try {
                                startActivity(Intent.createChooser(sendIntent, shareTitle))
                            } catch (_: ActivityNotFoundException) {
                                AuroraFeedback.show(shareUnavailable)
                            }
                        },
                        enabled = entriesText.isNotEmpty(),
                    ) {
                        Text(shareLabel)
                    }
                    TextButton(
                        onClick = {
                            scope.launch {
                                withContext(Dispatchers.IO) { PlaybackDiagnostics.clear() }
                                entries = emptyList()
                                AuroraFeedback.show(clearedText)
                            }
                        },
                        enabled = entries.isNotEmpty(),
                    ) {
                        Text(clearLabel)
                    }
                }
                Spacer(Modifier.height(4.dp))
                when {
                    !loaded -> {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AuroraLoadingIndicator(size = 24.dp)
                        }
                    }

                    entries.isEmpty() -> {
                        Text(
                            text = emptyText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }

                    else -> {
                        SelectionContainer {
                            Text(
                                text = entriesText,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 420.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val TAG = "PlaybackDiagnosticsDialog"
    }
}
