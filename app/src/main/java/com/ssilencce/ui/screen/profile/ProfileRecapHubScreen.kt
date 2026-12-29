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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ssilencce.R
import com.ssilencce.core.model.profile.RecapPeriod
import com.ssilencce.core.model.profile.RecapScope
import com.ssilencce.core.model.profile.isFullYear
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.feedback.AuroraFeedbackWindowHost
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle

/**
 * Recap hub: the previous month and the current year as featured cards, then every past month
 * and year with recorded plays. The hub itself only lists periods; the story reader computes the
 * selected period on demand.
 */
@Composable
fun ProfileRecapHubScreen(
    state: ProfileRecapHubUiState,
    onLoad: () -> Unit,
    onSelectPeriod: (RecapPeriod) -> Unit,
    onDismiss: () -> Unit,
) {
    val closeLabel = stringResource(R.string.close_action)
    val openLabel = stringResource(R.string.profile_recap_open)
    val paused = Preferences.pauseListeningHistory
    LaunchedEffect(Unit) { onLoad() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.profile_recap_hub_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier =
                            Modifier
                                .size(AuroraDesign.floatingCircleSize)
                                .clip(CircleShape)
                                .background(
                                    if (Preferences.isAuroraAppearance) {
                                        AuroraDesign.glass
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close_24dp),
                            contentDescription = closeLabel,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                val hub = state.hub
                if (hub == null) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state.loading) {
                            AuroraLoadingIndicator()
                        } else {
                            ProfileEmptyCard(
                                title = stringResource(R.string.profile_recap_hub_empty_title),
                                summary = stringResource(R.string.profile_recap_hub_empty_summary),
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "previous-month") {
                            FeaturedRecapCard(
                                summary = hub.previousMonth,
                                label = stringResource(R.string.profile_recap_hub_previous_month),
                                openLabel = openLabel,
                                onClick = { onSelectPeriod(hub.previousMonth.period) },
                            )
                        }
                        item(key = "year") {
                            FeaturedRecapCard(
                                summary = hub.year,
                                label = stringResource(R.string.profile_recap_hub_this_year),
                                openLabel = openLabel,
                                onClick = { onSelectPeriod(hub.year.period) },
                            )
                        }
                        if (hub.pastMonths.isNotEmpty()) {
                            item(key = "past-months-title") {
                                ProfileSectionTitle(stringResource(R.string.profile_recap_hub_past_months))
                            }
                            items(hub.pastMonths, key = { "month-${it.period.key}" }) { summary ->
                                PastRecapRow(
                                    summary = summary,
                                    openLabel = openLabel,
                                    onClick = { onSelectPeriod(summary.period) },
                                )
                            }
                        }
                        if (hub.pastYears.isNotEmpty()) {
                            item(key = "past-years-title") {
                                ProfileSectionTitle(stringResource(R.string.profile_recap_hub_past_years))
                            }
                            items(hub.pastYears, key = { "year-${it.period.key}" }) { summary ->
                                PastRecapRow(
                                    summary = summary,
                                    openLabel = openLabel,
                                    onClick = { onSelectPeriod(summary.period) },
                                )
                            }
                        }
                        if (!hub.hasAnyData) {
                            item(key = "empty") {
                                ProfileEmptyCard(
                                    title = stringResource(R.string.profile_recap_hub_empty_title),
                                    summary = stringResource(R.string.profile_recap_hub_empty_summary),
                                )
                            }
                        }
                        if (paused) {
                            item(key = "paused") {
                                Text(
                                    text = stringResource(R.string.profile_recap_hub_paused),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = profileMutedColor(),
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
            AuroraFeedbackWindowHost(modifier = Modifier.matchParentSize(), useWindowBaseline = true)
        }
    }
}

@Composable
private fun FeaturedRecapCard(
    summary: ProfileRecapSummary,
    label: String,
    openLabel: String,
    onClick: () -> Unit,
) {
    val hours = summary.listeningTimeMs?.asReadableDuration(readableFormat = true)
    val plays = pluralStringResource(R.plurals.x_plays, summary.playCount.toInt(), summary.playCount.toInt())
    ProfileGlassCard(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = profileMutedColor(),
                    )
                    Text(
                        text = recapPeriodLabel(summary.period),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right_24dp),
                    contentDescription = null,
                    tint = profileMutedColor(),
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            if (summary.hasData && hours != null) {
                Text(
                    text = hours,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = plays,
                    style = MaterialTheme.typography.bodyMedium,
                    color = profileMutedColor(),
                )
            } else {
                Text(
                    text = stringResource(R.string.profile_recap_empty_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = profileMutedColor(),
                )
            }
        }
    }
}

@Composable
private fun PastRecapRow(
    summary: ProfileRecapSummary,
    openLabel: String,
    onClick: () -> Unit,
) {
    val plays = pluralStringResource(R.plurals.x_plays, summary.playCount.toInt(), summary.playCount.toInt())
    ProfileGlassCard(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = recapPeriodLabel(summary.period),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = plays,
                style = MaterialTheme.typography.labelMedium,
                color = profileMutedColor(),
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right_24dp),
                contentDescription = null,
                tint = profileMutedColor(),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** Localized label of a recap period: "November 2026", "2026 so far" or "2026". */
@Composable
fun recapPeriodLabel(period: RecapPeriod): String {
    val locale = LocalResources.current.configuration.locales[0]
    return when (period.scope) {
        RecapScope.Month -> {
            val month = Month.of(period.month).getDisplayName(TextStyle.FULL, locale)
            stringResource(R.string.profile_recap_month_label, month, period.year)
        }

        RecapScope.Year -> {
            if (period.year == LocalDate.now().year && !period.isFullYear()) {
                stringResource(R.string.profile_recap_year_to_date, period.year)
            } else {
                period.year.toString()
            }
        }
    }
}
