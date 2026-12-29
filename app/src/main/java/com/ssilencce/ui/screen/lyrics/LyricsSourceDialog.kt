/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ssilencce.R
import com.ssilencce.data.model.lyrics.LyricsSourceChoice
import com.ssilencce.data.model.lyrics.LyricsSourceSelection
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.ChoiceModal

/**
 * Per-song lyrics source picker. Radio items apply immediately; the file row opens SAF and the
 * resulting document becomes the song's chosen lyrics file.
 */
@Composable
fun LyricsSourceDialog(
    selection: LyricsSourceSelection,
    onDismissRequest: () -> Unit,
    onSourceSelected: (LyricsSourceChoice) -> Unit,
    onPickFile: () -> Unit,
) {
    val choices = LyricsSourceChoice.entries
    val fileSummary = selection.fileName ?: stringResource(LyricsSourceChoice.File.summaryRes)
    val options =
        choices.map { choice ->
            AuroraChoiceOption(
                key = choice.name,
                label = stringResource(choice.titleRes),
                summary = if (choice == LyricsSourceChoice.File) fileSummary else stringResource(choice.summaryRes),
                dividerAbove = choice == LyricsSourceChoice.File,
            )
        }
    ChoiceModal(
        title = stringResource(R.string.lyrics_source_title),
        options = options,
        selectedKeys = setOf(selection.source.name),
        onDismissRequest = onDismissRequest,
        dismissLabel = stringResource(R.string.close_action),
        onSelect = { option ->
            val choice = choices.first { it.name == option.key }
            if (choice == LyricsSourceChoice.File) {
                onPickFile()
            } else {
                onSourceSelected(choice)
            }
        },
    )
}
