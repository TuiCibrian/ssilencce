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

package com.ssilencce.ui.component.compose.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.library.PlayAllMode
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences

/**
 * Data of one library play-all header; the owner rebuilds it when the list or mode changes.
 * [showSourceName] is false when the source name is already the fixed screen title (Folders).
 */
data class LibraryPlayAllHeaderSpec(
    val songCount: Int,
    val sourceName: String,
    val mode: PlayAllMode,
    val includeSubfolders: Boolean = false,
    val showSourceName: Boolean = true,
    val onModeSelected: (PlayAllMode) -> Unit,
    val onPlay: () -> Unit,
)

/**
 * H3 library header: song count and source on the left, the saved play-order circle and a
 * filled Play circle on the right. Both circles use the shared Aurora floating-circle size.
 * Tapping the order circle opens the Now Playing shuffle chooser; selecting a mode persists it
 * through [LibraryPlayAllHeaderSpec.onModeSelected].
 */
@Composable
fun LibraryPlayAllHeader(
    spec: LibraryPlayAllHeaderSpec,
    modifier: Modifier = Modifier,
) {
    val aurora = Preferences.isAuroraAppearance
    val modeContainer = if (aurora) AuroraDesign.glass else MaterialTheme.colorScheme.surfaceContainerHigh
    val modeBorder = if (aurora) AuroraDesign.border else MaterialTheme.colorScheme.outlineVariant
    val modeActive = spec.mode != PlayAllMode.Off
    val modeIcon =
        when (val mode = spec.mode) {
            PlayAllMode.Off -> R.drawable.ic_play_in_order_24dp
            PlayAllMode.Shuffle -> R.drawable.ic_shuffle_on_24dp
            PlayAllMode.Randomize -> R.drawable.ic_randomize_24dp
            is PlayAllMode.Special -> mode.mode.iconRes
        }
    val modeIconTint =
        if (modeActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    var showModeDialog by rememberSaveable { mutableStateOf(false) }
    var showMoreModes by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = pluralStringResource(R.plurals.x_songs, spec.songCount, spec.songCount),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    when {
                        !spec.showSourceName && spec.includeSubfolders -> {
                            stringResource(R.string.play_all_includes_subfolders)
                        }

                        spec.includeSubfolders -> {
                            stringResource(R.string.play_all_subtitle_with_subfolders, spec.sourceName)
                        }

                        else -> {
                            spec.sourceName
                        }
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(AuroraDesign.floatingCircleSize)
                        .clip(CircleShape)
                        .background(modeContainer)
                        .border(1.dp, modeBorder, CircleShape)
                        .clickable(role = Role.Button) { showModeDialog = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(modeIcon),
                    contentDescription =
                        stringResource(
                            R.string.play_all_mode_label,
                            stringResource(spec.mode.labelRes()),
                        ),
                    tint = modeIconTint,
                    modifier = Modifier.size(24.dp),
                )
            }
            Box(
                modifier =
                    Modifier
                        .size(AuroraDesign.floatingCircleSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(role = Role.Button, onClick = spec.onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_play_24dp),
                    contentDescription = stringResource(R.string.action_play_all),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
    if (showModeDialog) {
        PlayAllModeDialog(
            mode = spec.mode,
            onModeSelected = { mode ->
                showModeDialog = false
                if (mode != spec.mode) spec.onModeSelected(mode)
            },
            onMoreModes = {
                showModeDialog = false
                showMoreModes = true
            },
            onDismiss = { showModeDialog = false },
        )
    }
    if (showMoreModes) {
        PlayAllSpecialModeSheet(
            selectedMode = spec.mode.specialMode,
            canApply = spec.songCount >= 2,
            onModeSelected = { mode ->
                showMoreModes = false
                val selected = PlayAllMode.Special(mode)
                if (selected != spec.mode) spec.onModeSelected(selected)
            },
            onDismiss = { showMoreModes = false },
        )
    }
}

private fun PlayAllMode.labelRes(): Int =
    when (this) {
        PlayAllMode.Off -> R.string.shuffle_mode_off_title
        PlayAllMode.Shuffle -> R.string.shuffle_mode_shuffle_title
        PlayAllMode.Randomize -> R.string.shuffle_mode_randomize_title
        is PlayAllMode.Special -> mode.titleRes
    }
