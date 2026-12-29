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

package com.ssilencce.ui.component.preferences.dialog

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.player.NotificationButton
import com.ssilencce.core.model.player.NotificationButtonLayout
import com.ssilencce.core.model.player.NotificationButtonLayoutPolicy
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraSectionHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.util.GhostMode
import com.ssilencce.util.Preferences

/**
 * Playback settings sheet for the compact and expanded notification button arrangement.
 * Changes persist immediately; Reset restores the previous default layout.
 */
class NotificationButtonLayoutDialog : AuroraSheetDialogFragment() {
    @Composable
    override fun SheetContent() {
        NotificationButtonLayoutScreen(onClose = { dismissAllowingStateLoss() })
    }
}

private enum class SlotSection {
    Compact,
    Expanded,
}

private data class SlotTarget(
    val section: SlotSection,
    val index: Int,
)

@Composable
private fun NotificationButtonLayoutScreen(onClose: () -> Unit) {
    val style = remember { Preferences.notificationStyle }
    var layout by remember { mutableStateOf(Preferences.notificationButtonLayoutForStyle(style)) }
    var editingSlot by remember { mutableStateOf<SlotTarget?>(null) }

    fun updateLayout(updated: NotificationButtonLayout) {
        layout = NotificationButtonLayoutPolicy.normalize(updated)
        Preferences.notificationButtonLayout = layout
    }

    PreferenceSheetScaffold(
        title = stringResource(R.string.notification_button_layout_title),
        onDone = onClose,
    ) {
        AuroraSectionHeader(stringResource(R.string.notification_button_layout_compact_title))
        Text(
            text = stringResource(R.string.notification_button_layout_compact_summary),
            modifier = Modifier.padding(bottom = 4.dp),
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
        )
        repeat(NotificationButtonLayoutPolicy.MAX_COMPACT_BUTTONS) { index ->
            ButtonSlotRow(
                label = stringResource(R.string.notification_button_slot, index + 1),
                button = layout.compact.getOrNull(index),
                onClick = { editingSlot = SlotTarget(SlotSection.Compact, index) },
            )
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        AuroraSectionHeader(stringResource(R.string.notification_button_layout_expanded_title))
        Text(
            text = stringResource(R.string.notification_button_layout_expanded_summary),
            modifier = Modifier.padding(bottom = 4.dp),
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
        )
        repeat(NotificationButtonLayoutPolicy.MAX_EXPANDED_BUTTONS) { index ->
            ButtonSlotRow(
                label = stringResource(R.string.notification_button_slot, index + 1),
                button = layout.expanded.getOrNull(index),
                onClick = { editingSlot = SlotTarget(SlotSection.Expanded, index) },
            )
        }

        TextButton(
            onClick = {
                Preferences.resetNotificationButtonLayout()
                layout = Preferences.notificationButtonLayoutForStyle(style)
            },
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Text(stringResource(R.string.notification_button_layout_reset))
        }
    }

    editingSlot?.let { slot ->
        val current =
            when (slot.section) {
                SlotSection.Compact -> layout.compact.getOrNull(slot.index)
                SlotSection.Expanded -> layout.expanded.getOrNull(slot.index)
            }
        val buttons =
            NotificationButton.entries
                .filter { it != NotificationButton.GhostSearch || GhostMode.isEnabled }
        ChoiceModal(
            title = stringResource(R.string.notification_button_slot, slot.index + 1),
            options =
                buildList {
                    add(
                        AuroraChoiceOption(
                            key = EMPTY_BUTTON_KEY,
                            label = stringResource(R.string.notification_button_empty),
                        ),
                    )
                    buttons.forEach { button ->
                        add(
                            AuroraChoiceOption(
                                key = button.name,
                                label = stringResource(button.labelRes),
                            ),
                        )
                    }
                },
            selectedKeys = setOf(current?.name ?: EMPTY_BUTTON_KEY),
            onDismissRequest = { editingSlot = null },
            dismissLabel = stringResource(R.string.close_action),
            onSelect = { option ->
                val button =
                    if (option.key == EMPTY_BUTTON_KEY) {
                        null
                    } else {
                        buttons.firstOrNull { it.name == option.key }
                    }
                val updated =
                    when (slot.section) {
                        SlotSection.Compact -> {
                            NotificationButtonLayoutPolicy.setCompactSlot(layout, slot.index, button)
                        }

                        SlotSection.Expanded -> {
                            NotificationButtonLayoutPolicy.setExpandedSlot(layout, slot.index, button)
                        }
                    }
                updateLayout(updated)
                editingSlot = null
            },
        )
    }
}

@Composable
private fun ButtonSlotRow(
    label: String,
    button: NotificationButton?,
    onClick: () -> Unit,
) {
    AuroraActionRow(
        label = label,
        summary =
            if (button != null) {
                stringResource(button.labelRes)
            } else {
                stringResource(R.string.notification_button_empty)
            },
        showChevron = true,
        onClick = onClick,
    )
}

private const val EMPTY_BUTTON_KEY = "__empty__"
