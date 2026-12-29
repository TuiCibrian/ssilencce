/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.lyrics.ai

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.ssilencce.R
import com.ssilencce.data.local.lyrics.ai.AiMeteredUploadConfirmation
import com.ssilencce.ui.component.compose.container.AuroraModal

/**
 * Shared metered-network confirmation for AI requests (transcription and alignment). The lyrics
 * host and the sync editor each show it for their own request kind so a pending confirmation is
 * never displayed twice.
 */
@Composable
internal fun AiMeteredConfirmationModal(
    metered: AiMeteredUploadConfirmation,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val approxText = metered.approxBytes?.let { bytes -> Formatter.formatShortFileSize(context, bytes) }
    val message =
        if (approxText != null) {
            stringResource(R.string.ai_lyrics_metered_message, approxText)
        } else {
            stringResource(R.string.ai_lyrics_metered_message_unknown_size)
        }
    AuroraModal(
        title = stringResource(R.string.ai_lyrics_metered_title),
        onDismissRequest = onCancel,
        supportingText = message,
        dismissLabel = stringResource(R.string.action_cancel),
        confirmLabel = stringResource(R.string.ai_lyrics_metered_continue),
        onDismiss = onCancel,
        onConfirm = onConfirm,
    )
}
