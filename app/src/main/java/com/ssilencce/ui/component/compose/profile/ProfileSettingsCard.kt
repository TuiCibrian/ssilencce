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

package com.ssilencce.ui.component.compose.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.ui.screen.profile.ProfileHeaderSummary
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import java.text.NumberFormat

/**
 * Profile entry point shown at the top of the settings root: avatar or monogram, name (or
 * "Create your profile" before an identity exists), listening totals and a View profile chevron.
 */
@Composable
fun ProfileSettingsCard(
    summary: ProfileHeaderSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    val aurora = Preferences.isAuroraAppearance
    val title =
        when {
            !summary.loaded -> stringResource(R.string.profile_default_name)
            summary.hasProfile -> summary.profile.username.ifBlank { stringResource(R.string.profile_default_name) }
            else -> stringResource(R.string.profile_card_create)
        }
    val summaryText =
        when {
            !summary.loaded -> {
                ""
            }

            summary.hasProfile -> {
                val hours =
                    remember(summary.totalListeningTimeMs) {
                        val formatter = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }
                        formatter.format(summary.totalListeningTimeMs / MILLIS_PER_HOUR)
                    }
                stringResource(R.string.profile_card_summary, hours, summary.currentStreakDays)
            }

            else -> {
                stringResource(R.string.profile_card_create_hint)
            }
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(shape)
                .background(if (aurora) AuroraDesign.glass else MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, if (aurora) AuroraDesign.border else MaterialTheme.colorScheme.outlineVariant, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileAvatar(
            profile = summary.profile,
            size = 64.dp,
        )
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = profileCardMuted(),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.profile_card_view_profile),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (aurora) AuroraDesign.foreground else MaterialTheme.colorScheme.primary,
                )
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right_24dp),
                    contentDescription = null,
                    tint = profileCardMuted(),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun profileCardMuted(): Color = if (Preferences.isAuroraAppearance) AuroraDesign.muted else MaterialTheme.colorScheme.onSurfaceVariant

private const val MILLIS_PER_HOUR = 3_600_000.0
