package com.ssilencce.ui.screen.edits

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.edits.EditExportFormat
import com.ssilencce.core.model.edits.EditVideoSource
import com.ssilencce.ui.component.compose.container.AuroraSheet
import com.ssilencce.ui.component.compose.sharecard.ShareCardStore
import com.ssilencce.ui.theme.AuroraDesign

/**
 * Single export destination sheet of the edit editor. It keeps the format and video options of
 * the old export panel and adds the three delivery paths: direct Instagram Stories, the gallery
 * and the Android share sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ImageEditorExportSheet(
    state: ImageEditorUiState,
    instagramAvailable: Boolean,
    onDismiss: () -> Unit,
    onExportFormat: (EditExportFormat) -> Unit,
    onVideoWithAudio: (Boolean) -> Unit,
    onVideoSource: (EditVideoSource) -> Unit,
    onCancelExport: () -> Unit,
    onInstagram: () -> Unit,
    onGallery: () -> Unit,
    onShare: () -> Unit,
) {
    AuroraSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.edit_export_title),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EditExportFormat.entries.forEach { format ->
                    FilterChip(
                        selected = state.exportFormat == format,
                        onClick = { onExportFormat(format) },
                        enabled = !state.exporting,
                        label = { Text(stringResource(format.labelRes())) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(format.iconRes()),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            ExportOptions(
                state = state,
                onVideoWithAudio = onVideoWithAudio,
                onVideoSource = onVideoSource,
            )
            if (state.exporting) {
                if (state.exportFormat == EditExportFormat.Image) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(
                        progress = { state.exportProgress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.edit_export_progress, state.exportProgress),
                            style = MaterialTheme.typography.labelMedium,
                            color = AuroraDesign.secondary,
                        )
                        TextButton(onClick = onCancelExport) {
                            Text(stringResource(R.string.edit_export_cancel))
                        }
                    }
                }
            }
            if (instagramAvailable) {
                DestinationRow(
                    iconRes = R.drawable.ic_share_24dp,
                    title = stringResource(R.string.edit_export_instagram),
                    subtitle = stringResource(R.string.edit_export_instagram_hint),
                    enabled = !state.exporting,
                    onClick = onInstagram,
                )
            }
            if (ShareCardStore.isGallerySaveSupported()) {
                DestinationRow(
                    iconRes = R.drawable.ic_file_save_24dp,
                    title = stringResource(R.string.save_to_gallery),
                    subtitle = stringResource(R.string.edit_export_gallery_hint),
                    enabled = !state.exporting,
                    onClick = onGallery,
                )
            }
            DestinationRow(
                iconRes = R.drawable.ic_open_in_new_24dp,
                title = stringResource(R.string.edit_export_other_apps),
                subtitle = stringResource(R.string.edit_export_other_apps_hint),
                enabled = !state.exporting,
                onClick = onShare,
            )
        }
    }
}

@Composable
private fun ExportOptions(
    state: ImageEditorUiState,
    onVideoWithAudio: (Boolean) -> Unit,
    onVideoSource: (EditVideoSource) -> Unit,
) {
    when (state.exportFormat) {
        EditExportFormat.Image -> {
            ExportHint(R.string.edit_export_hint)
        }

        EditExportFormat.Video -> {
            SwitchRow(
                title = stringResource(R.string.edit_export_no_audio),
                checked = !state.videoWithAudio,
                enabled = !state.exporting,
                onCheckedChange = { noAudio -> onVideoWithAudio(!noAudio) },
            )
            if (state.songVideoAvailable) {
                Text(
                    text = stringResource(R.string.edit_video_source_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = AuroraDesign.secondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditVideoSource.entries.forEach { source ->
                        FilterChip(
                            selected = state.videoSource == source,
                            onClick = { onVideoSource(source) },
                            enabled = !state.exporting,
                            label = { Text(stringResource(source.labelRes())) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            ExportHint(R.string.edit_export_video_hint)
        }

        EditExportFormat.Gif -> {
            ExportHint(R.string.edit_export_gif_hint)
        }
    }
}

@Composable
private fun ExportHint(
    @StringRes textRes: Int,
) {
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.bodySmall,
        color = AuroraDesign.muted,
    )
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = AuroraDesign.foreground,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
private fun DestinationRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (enabled) AuroraDesign.glass else AuroraDesign.glass.copy(alpha = .45f))
                .border(1.dp, AuroraDesign.border, RoundedCornerShape(16.dp))
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AuroraDesign.glassStrong),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (enabled) AuroraDesign.foreground else AuroraDesign.muted,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) AuroraDesign.foreground else AuroraDesign.muted,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AuroraDesign.muted,
            )
        }
    }
}

@StringRes
internal fun EditExportFormat.labelRes(): Int =
    when (this) {
        EditExportFormat.Image -> R.string.edit_export_image
        EditExportFormat.Video -> R.string.edit_export_video
        EditExportFormat.Gif -> R.string.edit_export_gif
    }

@DrawableRes
internal fun EditExportFormat.iconRes(): Int =
    when (this) {
        EditExportFormat.Image -> R.drawable.ic_image_24dp
        EditExportFormat.Video -> R.drawable.ic_song_video_24dp
        EditExportFormat.Gif -> R.drawable.ic_song_video_24dp
    }

@StringRes
internal fun EditVideoSource.labelRes(): Int =
    when (this) {
        EditVideoSource.Template -> R.string.edit_video_source_template
        EditVideoSource.SongVideo -> R.string.edit_video_source_song_video
    }
