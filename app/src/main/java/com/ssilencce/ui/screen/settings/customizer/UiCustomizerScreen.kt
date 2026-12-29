package com.ssilencce.ui.screen.settings.customizer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssilencce.R
import com.ssilencce.core.model.theme.CoverShape
import com.ssilencce.core.model.theme.UiThemePreset
import com.ssilencce.ui.component.compose.aurora.AuroraRibbon
import com.ssilencce.ui.component.compose.floatingChromeBottomPadding
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import kotlin.math.roundToInt

/**
 * Layout UC1: a live mini Now Playing preview on top of the grouped, instantly applied controls.
 */
@Composable
fun UiCustomizerScreen(
    values: UiThemePreset,
    message: UiCustomizerMessage?,
    onAuroraColorsChange: (List<String>) -> Unit,
    onColorStopClick: (Int, Int) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onMotionChange: (Boolean) -> Unit,
    onAccentClick: () -> Unit,
    onAmoledChange: (Boolean) -> Unit,
    onCornerRadiusChange: (Int) -> Unit,
    onCoverShapeChange: (CoverShape) -> Unit,
    onTextScaleChange: (Float) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onReset: () -> Unit,
    onDismissMessage: () -> Unit,
) {
    val aurora = Preferences.isAuroraAppearance
    val colorInts = values.auroraColorInts()
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = floatingChromeBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PreviewCard(values = values, colorInts = colorInts)
        message?.let {
            MessageCard(message = it, onDismiss = onDismissMessage)
        }

        SectionHeader(stringResource(R.string.ui_customizer_group_aurora))
        SettingsCard(aurora = aurora, cornerRadius = values.cornerRadiusDp) {
            ColorStopsSetting(
                colors = colorInts,
                onColorClick = { stopIndex ->
                    val current = colorInts.getOrElse(stopIndex) { colorInts.last() }
                    onColorStopClick(stopIndex, current)
                },
                thirdStopEnabled = colorInts.size >= 3,
                onThirdStopChange = { enabled ->
                    val next = colorInts.take(2).toMutableList()
                    if (enabled) next += colorInts.getOrElse(1) { colorInts.last() }
                    onAuroraColorsChange(next.map(UiThemePreset::toHexColor))
                },
            )
            RowDivider()
            SliderSetting(
                title = stringResource(R.string.ui_customizer_intensity_title),
                summary = stringResource(R.string.ui_customizer_intensity_summary),
                valueText = stringResource(R.string.ui_customizer_percent, (values.auroraIntensity * 100).roundToInt()),
                value = values.auroraIntensity,
                valueRange = 0f..1f,
                onValueChange = onIntensityChange,
            )
            RowDivider()
            SwitchSetting(
                title = stringResource(R.string.aurora_motion_title),
                summary = stringResource(R.string.aurora_motion_summary),
                checked = values.auroraMotion,
                onCheckedChange = onMotionChange,
            )
        }

        SectionHeader(stringResource(R.string.ui_customizer_group_theme))
        SettingsCard(aurora = aurora, cornerRadius = values.cornerRadiusDp) {
            AccentSetting(
                accentColor = values.resolvedAccentColor(),
                onClick = onAccentClick,
            )
            RowDivider()
            SwitchSetting(
                title = stringResource(R.string.ui_customizer_amoled_title),
                summary = stringResource(R.string.ui_customizer_amoled_summary),
                checked = values.amoledBackground,
                onCheckedChange = onAmoledChange,
            )
        }

        SectionHeader(stringResource(R.string.ui_customizer_group_layout))
        SettingsCard(aurora = aurora, cornerRadius = values.cornerRadiusDp) {
            SliderSetting(
                title = stringResource(R.string.ui_customizer_corner_radius_title),
                summary = stringResource(R.string.ui_customizer_corner_radius_summary),
                valueText = stringResource(R.string.ui_customizer_dp, values.cornerRadiusDp),
                value = values.cornerRadiusDp.toFloat(),
                valueRange = UiThemePreset.MIN_CORNER_RADIUS_DP.toFloat()..UiThemePreset.MAX_CORNER_RADIUS_DP.toFloat(),
                steps = UiThemePreset.MAX_CORNER_RADIUS_DP - UiThemePreset.MIN_CORNER_RADIUS_DP - 1,
                onValueChange = { onCornerRadiusChange(it.roundToInt()) },
            )
            RowDivider()
            CoverShapeSetting(
                selected = values.resolvedCoverShape(),
                onSelect = onCoverShapeChange,
            )
            RowDivider()
            SliderSetting(
                title = stringResource(R.string.ui_customizer_text_size_title),
                summary = stringResource(R.string.ui_customizer_text_size_summary),
                valueText = stringResource(R.string.ui_customizer_percent, (values.textScale * 100).roundToInt()),
                value = values.textScale,
                valueRange = UiThemePreset.MIN_TEXT_SCALE..UiThemePreset.MAX_TEXT_SCALE,
                steps = 5,
                onValueChange = onTextScaleChange,
            )
        }

        SectionHeader(stringResource(R.string.ui_customizer_group_presets))
        SettingsCard(aurora = aurora, cornerRadius = values.cornerRadiusDp) {
            ActionSetting(
                icon = R.drawable.ic_file_save_24dp,
                title = stringResource(R.string.ui_customizer_export_title),
                summary = stringResource(R.string.ui_customizer_export_summary),
                onClick = onExport,
            )
            RowDivider()
            ActionSetting(
                icon = R.drawable.ic_file_open_24dp,
                title = stringResource(R.string.ui_customizer_import_title),
                summary = stringResource(R.string.ui_customizer_import_summary),
                onClick = onImport,
            )
            RowDivider()
            ActionSetting(
                icon = R.drawable.ic_restart_alt_24dp,
                title = stringResource(R.string.ui_customizer_reset_title),
                summary = stringResource(R.string.ui_customizer_reset_summary),
                onClick = onReset,
            )
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PreviewCard(
    values: UiThemePreset,
    colorInts: List<Int>,
) {
    val albumColors = colorInts.map { Color(it) }
    val previewToggleLabel = stringResource(R.string.ui_customizer_preview_toggle)
    var playing by rememberSaveable { mutableStateOf(true) }
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(196.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(BorderStroke(1.dp, AuroraDesign.border), RoundedCornerShape(20.dp)),
    ) {
        AuroraRibbon(Modifier.fillMaxSize(), visible = values.auroraMotion)
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = .10f),
                            .55f to Color.Black.copy(alpha = .28f),
                            1f to Color.Black.copy(alpha = .68f),
                        ),
                    ).padding(16.dp),
        ) {
            Text(
                text = stringResource(R.string.ui_customizer_preview_label).uppercase(),
                fontSize = 10.sp,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.SemiBold,
                color = AuroraDesign.muted,
            )
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CoverThumbnail(
                    colors = albumColors,
                    shape = values.resolvedCoverShape(),
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ui_customizer_preview_title),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.ui_customizer_preview_artist),
                        color = AuroraDesign.muted,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .size(48.dp)
                            .clickable { playing = !playing }
                            .semantics {
                                contentDescription = previewToggleLabel
                            },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(AuroraDesign.glassStrong)
                                .border(BorderStroke(1.dp, AuroraDesign.border), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(if (playing) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { .38f },
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.White.copy(alpha = .18f),
            )
        }
    }
}

@Composable
private fun CoverThumbnail(
    colors: List<Color>,
    shape: CoverShape,
    modifier: Modifier = Modifier,
) {
    val coverShape =
        when (shape) {
            CoverShape.Square -> RoundedCornerShape(0.dp)
            CoverShape.Rounded -> RoundedCornerShape(12.dp)
            CoverShape.Circle -> CircleShape
        }
    val brushColors = if (colors.size >= 2) colors else listOf(Color.White, Color.White)
    val iconTint = if (brushColors.first().luminance() > .5f) Color.Black else Color.White
    Box(
        modifier =
            modifier
                .clip(coverShape)
                .background(Brush.linearGradient(brushColors))
                .border(BorderStroke(1.dp, Color.White.copy(alpha = .16f)), coverShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_album_24dp),
            contentDescription = null,
            tint = iconTint.copy(alpha = .82f),
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun ColorStopsSetting(
    colors: List<Int>,
    onColorClick: (Int) -> Unit,
    thirdStopEnabled: Boolean,
    onThirdStopChange: (Boolean) -> Unit,
) {
    Column(Modifier.padding(vertical = 14.dp)) {
        Text(
            text = stringResource(R.string.ui_customizer_color_stops_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.ui_customizer_color_stops_summary),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            colors.forEachIndexed { index, colorInt ->
                val color = Color(colorInt)
                val label = stringResource(R.string.ui_customizer_color_stop, index + 1)
                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = .24f)), CircleShape)
                            .clickable { onColorClick(index) }
                            .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${index + 1}",
                        color = if (color.luminance() > .5f) Color.Black else Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onThirdStopChange(!thirdStopEnabled) }
                    .padding(vertical = 8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ui_customizer_third_stop_title),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stringResource(R.string.ui_customizer_third_stop_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = thirdStopEnabled, onCheckedChange = null)
        }
    }
}

@Composable
private fun AccentSetting(
    accentColor: Int,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 14.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (accentColor == 0) MaterialTheme.colorScheme.primary else Color(accentColor))
                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), CircleShape),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.accent_color_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text =
                    if (accentColor == 0) {
                        stringResource(R.string.accent_color_summary_default)
                    } else {
                        stringResource(R.string.accent_color_summary_custom, UiThemePreset.toHexColor(accentColor))
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CoverShapeSetting(
    selected: CoverShape,
    onSelect: (CoverShape) -> Unit,
) {
    Column(Modifier.padding(vertical = 14.dp)) {
        Text(
            text = stringResource(R.string.ui_customizer_cover_shape_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.ui_customizer_cover_shape_summary),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        val options =
            listOf(
                CoverShape.Square to stringResource(R.string.ui_customizer_cover_square),
                CoverShape.Rounded to stringResource(R.string.ui_customizer_cover_rounded),
                CoverShape.Circle to stringResource(R.string.ui_customizer_cover_circle),
            )
        SegmentedOptions(options = options, selected = selected, onSelect = onSelect)
    }
}

@Composable
private fun <T> SegmentedOptions(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(AuroraDesign.glassStrong)
                .border(BorderStroke(1.dp, AuroraDesign.border), RoundedCornerShape(14.dp))
                .padding(3.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSelected) Color.White.copy(alpha = .16f) else Color.Transparent)
                        .clickable { onSelect(value) }
                        .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) Color.White else AuroraDesign.muted,
                )
            }
        }
    }
}

@Composable
private fun SliderSetting(
    title: String,
    summary: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    steps: Int = 0,
) {
    Column(Modifier.padding(vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
        )
    }
}

@Composable
private fun SwitchSetting(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(vertical = 14.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(16.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun ActionSetting(
    icon: Int,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 14.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MessageCard(
    message: UiCustomizerMessage,
    onDismiss: () -> Unit,
) {
    val accent = if (message.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val dismissLabel = stringResource(R.string.ui_customizer_dismiss_message)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = .10f))
                .border(BorderStroke(1.dp, accent.copy(alpha = .35f)), RoundedCornerShape(14.dp))
                .padding(14.dp),
    ) {
        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = accent,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .semantics { contentDescription = dismissLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close_24dp),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        fontWeight = FontWeight.SemiBold,
        color = AuroraDesign.muted,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun SettingsCard(
    aurora: Boolean,
    cornerRadius: Int,
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(cornerRadius.dp))
                .background(if (aurora) AuroraDesign.glass else MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(
                    if (aurora) {
                        Modifier.border(BorderStroke(1.dp, AuroraDesign.border), RoundedCornerShape(cornerRadius.dp))
                    } else {
                        Modifier
                    },
                ).padding(horizontal = 16.dp),
    ) {
        content()
    }
}

@Composable
private fun RowDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f)),
    )
}

data class UiCustomizerMessage(
    val text: String,
    val isError: Boolean,
)
