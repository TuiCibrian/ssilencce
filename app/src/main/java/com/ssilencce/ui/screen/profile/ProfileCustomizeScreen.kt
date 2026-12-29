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

package com.ssilencce.ui.screen.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.profile.ProfileSection
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.CollapsibleAppBarScaffold
import com.ssilencce.ui.component.compose.ConfirmDialog
import com.ssilencce.ui.component.compose.ObserveAsEvent
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

private val SECTION_ROW_HEIGHT = 56.dp

/** Profile customization: section order/visibility, header tint, history pause and statistics. */
@Composable
fun ProfileCustomizeScreen(
    onBack: () -> Unit,
    viewModel: ProfileCustomizeViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    var sections by remember { mutableStateOf(Preferences.profileSections) }
    var headerTint by remember { mutableStateOf(Preferences.profileHeaderTint) }
    var pauseHistory by remember { mutableStateOf(Preferences.pauseListeningHistory) }
    var showClearDialog by remember { mutableStateOf(false) }

    ObserveAsEvent(viewModel.messages) { messageRes ->
        context.showToast(messageRes)
    }

    CollapsibleAppBarScaffold(
        title = stringResource(R.string.profile_customize_title),
        onBackClick = onBack,
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(contentPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { CustomizeSectionTitle(stringResource(R.string.profile_customize_sections_title)) }
            item {
                val visibleSections = sections.customizableSections()
                Column {
                    visibleSections.forEachIndexed { index, section ->
                        ProfileSectionRow(
                            section = section,
                            visible = sections.isVisible(section),
                            index = index,
                            lastIndex = visibleSections.lastIndex,
                            onToggle = { checked ->
                                sections = sections.withVisible(section, checked)
                                Preferences.profileSections = sections
                            },
                            onMove = { targetIndex ->
                                val target = visibleSections.getOrNull(targetIndex)
                                if (target != null) {
                                    sections = sections.movedTo(section.key, target.key)
                                    Preferences.profileSections = sections
                                }
                            },
                        )
                    }
                }
            }
            item {
                Text(
                    text = stringResource(R.string.profile_customize_sections_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = customizeColorMuted(),
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            item {
                CustomizeSectionTitle(stringResource(R.string.profile_customize_appearance_title))
            }
            item {
                SwitchOptionRow(
                    title = stringResource(R.string.profile_header_tint_title),
                    summary = stringResource(R.string.profile_header_tint_summary),
                    checked = headerTint,
                    onCheckedChange = { checked ->
                        headerTint = checked
                        Preferences.profileHeaderTint = checked
                    },
                )
            }
            item {
                SwitchOptionRow(
                    title = stringResource(R.string.profile_pause_history_title),
                    summary =
                        stringResource(
                            if (pauseHistory) R.string.profile_pause_history_on else R.string.profile_pause_history_off,
                        ),
                    checked = pauseHistory,
                    onCheckedChange = { checked ->
                        pauseHistory = checked
                        Preferences.pauseListeningHistory = checked
                    },
                )
            }

            item {
                CustomizeSectionTitle(stringResource(R.string.profile_customize_statistics_title))
            }
            item {
                ClearStatisticsRow(onClick = { showClearDialog = true })
            }
        }
    }

    if (showClearDialog) {
        ConfirmDialog(
            onConfirm = {
                showClearDialog = false
                viewModel.clearStatistics()
            },
            onDismiss = { showClearDialog = false },
            title = stringResource(R.string.profile_clear_statistics_dialog_title),
            message = stringResource(R.string.profile_clear_statistics_dialog_message),
            confirmButton = stringResource(R.string.profile_clear_statistics_action),
        )
    }
}

@Composable
private fun CustomizeSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}

@Composable
private fun ProfileSectionRow(
    section: ProfileSection,
    visible: Boolean,
    index: Int,
    lastIndex: Int,
    onToggle: (Boolean) -> Unit,
    onMove: (Int) -> Unit,
) {
    val rowHeightPx = with(LocalDensity.current) { SECTION_ROW_HEIGHT.toPx() }
    var dragOffset by remember(section.key) { mutableFloatStateOf(0f) }
    var dragging by remember(section.key) { mutableStateOf(false) }
    val reorderLabel = stringResource(R.string.profile_section_reorder, stringResource(section.titleRes))
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(SECTION_ROW_HEIGHT)
                .graphicsLayer { translationY = dragOffset }
                .toggleable(
                    value = visible,
                    role = Role.Switch,
                    onValueChange = onToggle,
                ).padding(start = 4.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .pointerInput(section.key, index, lastIndex) {
                        detectDragGestures(
                            onDragStart = { dragging = true },
                            onDragCancel = {
                                dragging = false
                                dragOffset = 0f
                            },
                            onDragEnd = {
                                val target = (index + (dragOffset / rowHeightPx).roundToInt()).coerceIn(0, lastIndex)
                                dragging = false
                                dragOffset = 0f
                                if (target != index) onMove(target)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffset += dragAmount.y
                            },
                        )
                    },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_drag_handle_24dp),
                contentDescription = reorderLabel,
                tint = if (dragging) AuroraDesign.foreground else customizeColorMuted(),
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(section.titleRes),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = visible,
            onCheckedChange = null,
        )
    }
}

@Composable
private fun SwitchOptionRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(CUSTOMIZE_SHAPE)
                .background(customizeCardColor())
                .border(1.dp, customizeBorderColor(), CUSTOMIZE_SHAPE)
                .toggleable(
                    value = checked,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                ).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = customizeColorMuted(),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
        )
    }
}

@Composable
private fun ClearStatisticsRow(onClick: () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(CUSTOMIZE_SHAPE)
                .background(customizeCardColor())
                .border(1.dp, customizeBorderColor(), CUSTOMIZE_SHAPE)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.profile_clear_statistics_title),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
        )
        Text(
            text = stringResource(R.string.profile_clear_statistics_summary),
            style = MaterialTheme.typography.bodySmall,
            color = customizeColorMuted(),
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

private val CUSTOMIZE_SHAPE = RoundedCornerShape(18.dp)

@Composable
private fun customizeCardColor(): Color = if (Preferences.isAuroraAppearance) AuroraDesign.glass else MaterialTheme.colorScheme.surfaceContainerLow

@Composable
private fun customizeBorderColor(): Color = if (Preferences.isAuroraAppearance) AuroraDesign.border else MaterialTheme.colorScheme.outlineVariant

@Composable
private fun customizeColorMuted(): Color = if (Preferences.isAuroraAppearance) AuroraDesign.muted else MaterialTheme.colorScheme.onSurfaceVariant
