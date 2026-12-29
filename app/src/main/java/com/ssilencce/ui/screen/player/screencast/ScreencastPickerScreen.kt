package com.ssilencce.ui.screen.player.screencast

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraChoiceRow
import com.ssilencce.ui.component.compose.container.AuroraModalContent
import com.ssilencce.ui.component.compose.container.AuroraSectionHeader
import com.ssilencce.ui.component.compose.container.AuroraSwitchRow

@Composable
fun ScreencastPickerScreen(
    displays: List<ScreencastDisplayInfo>,
    activeDisplayId: Int?,
    onToggle: (Boolean) -> Unit,
    onSelectDisplay: (Int) -> Unit,
    onFindDisplays: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
) {
    val unknownDisplay = stringResource(R.string.screencast_display_unknown, activeDisplayId ?: 0)
    AuroraModalContent(
        title = stringResource(R.string.screencast_title),
        onDismissRequest = onClose,
        dismissLabel = stringResource(R.string.screencast_close),
        onDismiss = onClose,
        icon = painterResource(R.drawable.ic_screencast_24dp),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 4.dp),
        ) {
            Text(
                text = stringResource(R.string.screencast_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            val toggleEnabled = displays.isNotEmpty() || activeDisplayId != null
            val activeName =
                displays
                    .firstOrNull { it.id == activeDisplayId }
                    ?.name
                    ?.takeIf { it.isNotBlank() }
                    ?: unknownDisplay
            AuroraSwitchRow(
                title = stringResource(R.string.screencast_enable_title),
                summary =
                    if (activeDisplayId == null) {
                        stringResource(R.string.screencast_enable_summary_off)
                    } else {
                        stringResource(R.string.screencast_enable_summary_on, activeName)
                    },
                checked = activeDisplayId != null,
                enabled = toggleEnabled,
                onCheckedChange = onToggle,
            )
            if (displays.isEmpty()) {
                Text(
                    text = stringResource(R.string.screencast_no_displays),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            } else {
                AuroraSectionHeader(stringResource(R.string.screencast_displays_header))
                displays.forEach { display ->
                    AuroraChoiceRow(
                        label =
                            display.name.ifBlank {
                                stringResource(
                                    R.string.screencast_display_unknown,
                                    display.id,
                                )
                            },
                        summary =
                            if (display.widthPx > 0 && display.heightPx > 0) {
                                stringResource(
                                    R.string.screencast_display_resolution,
                                    display.widthPx,
                                    display.heightPx,
                                )
                            } else {
                                null
                            },
                        selected = display.id == activeDisplayId,
                        onClick = { onSelectDisplay(display.id) },
                    )
                }
            }
            AuroraActionRow(
                label = stringResource(R.string.screencast_find_displays),
                iconRes = R.drawable.ic_search_24dp,
                onClick = onFindDisplays,
            )
            AuroraActionRow(
                label = stringResource(R.string.screencast_display_settings),
                iconRes = R.drawable.ic_settings_24dp,
                onClick = onOpenSettings,
            )
        }
    }
}
