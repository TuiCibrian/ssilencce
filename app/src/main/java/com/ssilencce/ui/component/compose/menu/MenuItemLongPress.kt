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

package com.ssilencce.ui.component.compose.menu

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * Dropdown menu row that supports both the normal tap and an optional long-press action. Used for
 * rows whose long-press opens a secondary editor (scheduled "Play again" counts) while Material3's
 * [androidx.compose.material3.DropdownMenuItem] only exposes a single click callback.
 */
@Composable
fun LongPressMenuItem(
    text: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    showIcon: Boolean = true,
    dangerous: Boolean = false,
    enabled: Boolean = true,
    onLongClickLabel: String? = null,
) {
    val contentColor =
        when {
            dangerous -> MaterialTheme.colorScheme.error
            else -> LocalContentColor.current
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .combinedClickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                    onLongClickLabel = onLongClickLabel,
                    onLongClick = onLongClick,
                ).padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) {
            if (icon != null) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = if (enabled) contentColor else contentColor.copy(alpha = .38f),
                )
            } else {
                Spacer(Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = text,
            color =
                when {
                    !enabled -> contentColor.copy(alpha = .38f)
                    dangerous -> MaterialTheme.colorScheme.error
                    else -> Color.Unspecified
                },
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}
