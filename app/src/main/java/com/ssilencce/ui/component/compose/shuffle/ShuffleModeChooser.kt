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

package com.ssilencce.ui.component.compose.shuffle

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.shuffle.ShuffleModeState
import com.ssilencce.core.model.shuffle.SpecialShuffleMode
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraChoiceRow
import com.ssilencce.ui.component.compose.container.AuroraModalContent

/**
 * One of the three direct shuffle choices shared by the Now Playing shuffle dialog and the
 * library play-all chooser.
 */
enum class ShuffleDirectMode(
    val state: ShuffleModeState,
    @StringRes val labelRes: Int,
    @StringRes val summaryRes: Int,
    @DrawableRes val iconRes: Int,
) {
    Off(
        ShuffleModeState.Off,
        R.string.shuffle_mode_off_title,
        R.string.shuffle_mode_off_summary,
        R.drawable.ic_play_in_order_24dp,
    ),
    Shuffle(
        ShuffleModeState.Shuffle,
        R.string.shuffle_mode_shuffle_title,
        R.string.shuffle_mode_shuffle_summary,
        R.drawable.ic_shuffle_on_24dp,
    ),
    Randomize(
        ShuffleModeState.Randomize,
        R.string.shuffle_mode_randomize_title,
        R.string.shuffle_mode_randomize_summary,
        R.drawable.ic_randomize_24dp,
    ),
}

/**
 * Centred shuffle-mode card. Used as-is by the Now Playing dialog and by every library play-all
 * header, so both surfaces share the same title, rows, icons, summary, radio buttons, divider,
 * "More shuffle modes" entry and scrim.
 *
 * [selected] is null when a special shuffle mode owns the choice; no direct row is checked then.
 */
@Composable
fun ShuffleModeDialogContent(
    selected: ShuffleDirectMode?,
    onSelect: (ShuffleDirectMode) -> Unit,
    onMoreModes: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AuroraModalContent(
        title = stringResource(R.string.shuffle_mode_header),
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        ShuffleDirectMode.entries.forEach { choice ->
            AuroraChoiceRow(
                label = stringResource(choice.labelRes),
                summary = stringResource(choice.summaryRes),
                selected = choice == selected,
                iconRes = choice.iconRes,
                onClick = { onSelect(choice) },
            )
        }
        HorizontalDivider(Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        AuroraActionRow(
            label = stringResource(R.string.shuffle_more_modes),
            iconRes = R.drawable.ic_more_modes_24dp,
            showChevron = true,
            onClick = onMoreModes,
        )
        Spacer(Modifier.height(4.dp))
    }
}

/**
 * The scrollable special-mode list shared by the Now Playing bottom sheet and the library
 * play-all chooser. The container (drag handle, sheet surface) stays owned by the host.
 */
@Composable
fun SpecialShuffleModeRows(
    availableModes: List<SpecialShuffleMode>,
    canApply: Boolean,
    isBusy: Boolean,
    busyMode: SpecialShuffleMode?,
    selectedMode: SpecialShuffleMode?,
    @StringRes hintRes: Int,
    onModeClick: (SpecialShuffleMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var maxItemHeight by remember { mutableIntStateOf(0) }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .wrapContentHeight(),
    ) {
        Text(
            text = stringResource(hintRes),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        )
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp)),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(availableModes) { mode ->
                SpecialShuffleModeRow(
                    mode = mode,
                    isEnabled = canApply && !isBusy,
                    isLoading = mode == busyMode,
                    isSelected = mode == selectedMode,
                    onClick = { onModeClick(mode) },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .then(
                                if (maxItemHeight > 0) {
                                    with(LocalDensity.current) {
                                        Modifier.height(maxItemHeight.toDp())
                                    }
                                } else {
                                    Modifier
                                },
                            ).onGloballyPositioned { coordinates ->
                                val height = coordinates.size.height
                                if (height > maxItemHeight) {
                                    maxItemHeight = height
                                }
                            },
                )
            }
        }
    }
}

@Composable
private fun SpecialShuffleModeRow(
    mode: SpecialShuffleMode,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    isLoading: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
) {
    val animatedAlpha by animateFloatAsState(
        targetValue = if (isEnabled) 1f else 0.5f,
        animationSpec = tween(500),
    )
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = .75f),
        shape = RoundedCornerShape(4.dp),
        modifier =
            modifier
                .semantics { selected = isSelected }
                .clickable(enabled = isEnabled, role = Role.RadioButton, onClick = onClick),
    ) {
        Row(
            modifier =
                Modifier
                    .alpha(animatedAlpha)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Crossfade(
                targetState = isLoading,
                animationSpec = tween(500),
            ) { loading ->
                if (loading) {
                    AuroraLoadingIndicator(size = 24.dp)
                } else {
                    Icon(
                        painter = painterResource(mode.iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(mode.titleRes),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(mode.descriptionRes),
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (isSelected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
