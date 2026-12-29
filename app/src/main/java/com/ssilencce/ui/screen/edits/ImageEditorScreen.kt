package com.ssilencce.ui.screen.edits

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.core.model.edits.EditBackground
import com.ssilencce.core.model.edits.EditFormat
import com.ssilencce.core.model.edits.EditTemplate
import com.ssilencce.core.model.edits.EditTextAlignment
import com.ssilencce.core.model.edits.EditTextSize
import com.ssilencce.core.model.edits.ImageEdit
import com.ssilencce.data.local.edits.EditExportFiles
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.container.ConfirmModal
import com.ssilencce.ui.component.compose.sharecard.drawImageEditCard
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import com.ssilencce.ui.screen.imagecrop.ImageCropPresets
import com.ssilencce.ui.screen.imagecrop.rememberImageCropPickerLauncher
import com.ssilencce.ui.screen.player.share.InstagramStoryShare
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import kotlin.math.min

private enum class EditorTool {
    None,
    Text,
    Lines,
    Background,
    Audio,
    Format,
    Recent,
}

/**
 * Full-screen image editor: a live card preview, the template carousel and the Text, Lines,
 * Background, Audio and Format tools. The top-bar Export action opens the destination sheet
 * (Instagram Stories, gallery or the Android share sheet). The preview and the exported PNG share
 * the exact drawing code through [ImageEditorUiState.toCardSpec] and [drawImageEditCard].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageEditorScreen(
    viewModel: ImageEditorViewModel,
    onClose: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val shareLabel = stringResource(R.string.action_share)
    val currentShareLabel by rememberUpdatedState(shareLabel)
    val currentOnClose by rememberUpdatedState(onClose)
    var tool by rememberSaveable { mutableStateOf(EditorTool.None) }
    var lastTool by remember { mutableStateOf(tool) }
    var showExportSheet by rememberSaveable { mutableStateOf(false) }
    var showInstagramInfo by rememberSaveable { mutableStateOf(false) }
    var showManualUpload by rememberSaveable { mutableStateOf(false) }
    val instagramAvailable = remember(context) { InstagramStoryShare.isAvailable(context) }
    LaunchedEffect(tool) {
        if (tool != EditorTool.None) {
            lastTool = tool
        }
    }

    val imagePicker =
        rememberImageCropPickerLauncher(spec = ImageCropPresets.EditBackground) { uri ->
            viewModel.importGalleryImage(uri)
        }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ImageEditorEvent.Close -> {
                    currentOnClose()
                }

                is ImageEditorEvent.Share -> {
                    showExportSheet = false
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(
                                EditExportFiles.shareIntent(context, event.uri, event.mimeType, currentShareLabel),
                                currentShareLabel,
                            ),
                        )
                    }.onFailure {
                        context.showToast(R.string.edit_share_failed)
                    }
                }

                ImageEditorEvent.InstagramShared -> {
                    showExportSheet = false
                }

                ImageEditorEvent.InstagramManualUpload -> {
                    showExportSheet = false
                    showManualUpload = true
                }

                is ImageEditorEvent.Message -> {
                    context.showToast(event.messageRes)
                }
            }
        }
    }

    val appName = stringResource(R.string.app_name)
    val previewLabel = stringResource(R.string.edit_preview_content_description)
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val previewMeasurer =
        remember(fontFamilyResolver) {
            TextMeasurer(
                defaultFontFamilyResolver = fontFamilyResolver,
                defaultDensity = Density(1f),
                defaultLayoutDirection = LayoutDirection.Ltr,
            )
        }
    val spec =
        remember(
            state.edit,
            state.cover,
            state.blurredCover,
            state.gallery,
            state.appMark,
            state.recapCovers,
            state.recapArtistImages,
            appName,
        ) {
            state.toCardSpec(appName)
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(AuroraDesign.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
    ) {
        EditorTopBar(
            exporting = state.exporting,
            loading = state.loading || state.importing,
            recentSelected = tool == EditorTool.Recent,
            onClose = { viewModel.requestClose() },
            onRecent = { tool = if (tool == EditorTool.Recent) EditorTool.None else EditorTool.Recent },
            onExport = { showExportSheet = true },
        )

        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds(),
        ) {
            BoxWithConstraints(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                val ratio = state.edit.format.aspectRatio
                val cardWidth = min(maxWidth.value, maxHeight.value * ratio).dp
                val cardHeight = (cardWidth.value / ratio).dp
                Box(
                    modifier =
                        Modifier
                            .size(cardWidth, cardHeight)
                            .shadow(18.dp, RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black),
                ) {
                    Canvas(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .semantics { contentDescription = previewLabel },
                    ) {
                        drawImageEditCard(spec, previewMeasurer)
                    }
                    if (state.loading || state.importing) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = .45f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            AuroraLoadingIndicator(
                                size = 28.dp,
                                color = AuroraDesign.foreground,
                            )
                        }
                    }
                }
            }

            EditorToolOverlay(
                visible = tool != EditorTool.None,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .feedbackBottomChromeAnchor(enabled = tool != EditorTool.None)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                ToolPanel(
                    tool = if (tool != EditorTool.None) tool else lastTool,
                    state = state,
                    onTextTool = { viewModel.setShowTitle(it) },
                    onArtistTool = { viewModel.setShowArtist(it) },
                    onCaption = viewModel::setCaption,
                    onTextSize = viewModel::setTextSize,
                    onTextAlignment = viewModel::setTextAlignment,
                    onToggleLine = viewModel::toggleLine,
                    onClearLines = viewModel::clearLines,
                    onBackground = { background ->
                        viewModel.setBackground(background)
                        if (background == EditBackground.Gallery && state.edit.backgroundImage == null) {
                            imagePicker()
                        }
                    },
                    onPickGallery = {
                        imagePicker()
                    },
                    onAudioRange = viewModel::setAudioRange,
                    onFormat = viewModel::setFormat,
                    onOpenRecent = { edit ->
                        tool = EditorTool.None
                        viewModel.openRecent(edit)
                    },
                    onDeleteRecent = viewModel::deleteRecent,
                    currentEditId = state.edit.id,
                )
            }
        }

        if (tool == EditorTool.None) {
            TemplateCarousel(
                selected = state.edit.template,
                templates = state.availableTemplates(),
                onSelect = { template ->
                    viewModel.setTemplate(template)
                },
            )
        }

        EditorToolbar(
            selected = tool,
            onTool = { selected ->
                tool = if (tool == selected) EditorTool.None else selected
            },
        )
    }

    if (showExportSheet) {
        ImageEditorExportSheet(
            state = state,
            instagramAvailable = instagramAvailable,
            onDismiss = { if (!state.exporting) showExportSheet = false },
            onExportFormat = viewModel::setExportFormat,
            onVideoWithAudio = viewModel::setVideoWithAudio,
            onVideoSource = viewModel::setVideoSource,
            onCancelExport = viewModel::cancelExport,
            onInstagram = {
                if (Preferences.instagramStoryInfoSeen) {
                    viewModel.shareToInstagram()
                } else {
                    showInstagramInfo = true
                }
            },
            onGallery = viewModel::exportToGallery,
            onShare = viewModel::shareEdit,
        )
    }

    if (showInstagramInfo) {
        ConfirmModal(
            title = stringResource(R.string.edit_instagram_info_title),
            message = stringResource(R.string.edit_instagram_info_message),
            confirmLabel = stringResource(R.string.edit_instagram_info_continue),
            onConfirm = {
                Preferences.instagramStoryInfoSeen = true
                showInstagramInfo = false
                viewModel.shareToInstagram()
            },
            onDismissRequest = { showInstagramInfo = false },
        )
    }

    if (showManualUpload) {
        ConfirmModal(
            title = stringResource(R.string.edit_instagram_manual_title),
            message = stringResource(R.string.edit_instagram_manual_message),
            confirmLabel = stringResource(R.string.edit_instagram_manual_open),
            dismissLabel = stringResource(R.string.edit_instagram_manual_later),
            onConfirm = {
                showManualUpload = false
                if (!InstagramStoryShare.openInstagram(context)) {
                    context.showToast(R.string.edit_instagram_failed)
                }
            },
            onDismissRequest = { showManualUpload = false },
        )
    }
}

@Composable
private fun EditorToolOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 3 },
        exit = fadeOut() + slideOutVertically { it / 3 },
    ) {
        content()
    }
}

@Composable
private fun EditorTopBar(
    exporting: Boolean,
    loading: Boolean,
    recentSelected: Boolean,
    onClose: () -> Unit,
    onRecent: () -> Unit,
    onExport: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassCircleButton(
            iconRes = R.drawable.ic_close_24dp,
            contentDescription = stringResource(R.string.close_action),
            onClick = onClose,
        )
        Text(
            text = stringResource(R.string.edit_create_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = AuroraDesign.foreground,
            modifier = Modifier.weight(1f).padding(start = 12.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        GlassCircleButton(
            iconRes = R.drawable.ic_history_24dp,
            contentDescription = stringResource(R.string.edit_recent_title),
            selected = recentSelected,
            onClick = onRecent,
        )
        Spacer(Modifier.width(10.dp))
        Button(
            onClick = onExport,
            enabled = !exporting && !loading,
            shape = RoundedCornerShape(50),
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = AuroraDesign.foreground,
                    contentColor = AuroraDesign.background,
                ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        ) {
            if (exporting) {
                AuroraLoadingIndicator(
                    size = 16.dp,
                    color = AuroraDesign.background,
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_file_export_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(text = stringResource(R.string.edit_export), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun GlassCircleButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    Box(
        modifier =
            Modifier
                .size(AuroraDesign.floatingCircleSize)
                .clip(CircleShape)
                .background(if (selected) Color.White.copy(alpha = .16f) else AuroraDesign.glass)
                .border(
                    width = 1.dp,
                    color = if (selected) Color.White.copy(alpha = .55f) else AuroraDesign.border,
                    shape = CircleShape,
                ).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = AuroraDesign.foreground,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun TemplateCarousel(
    selected: EditTemplate,
    templates: List<EditTemplate>,
    onSelect: (EditTemplate) -> Unit,
) {
    Text(
        text = stringResource(R.string.edit_templates_title),
        style = MaterialTheme.typography.labelLarge,
        color = AuroraDesign.secondary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 6.dp),
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(templates) { template ->
            TemplateCard(
                template = template,
                selected = template == selected,
                onClick = { onSelect(template) },
            )
        }
    }
}

@Composable
private fun TemplateCard(
    template: EditTemplate,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier =
            Modifier
                .width(78.dp)
                .clip(shape)
                .background(if (selected) Color.White.copy(alpha = .10f) else AuroraDesign.glass)
                .border(
                    width = 1.dp,
                    color = if (selected) Color.White.copy(alpha = .65f) else AuroraDesign.border,
                    shape = shape,
                ).clickable(onClick = onClick)
                .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(template.iconRes()),
            contentDescription = null,
            tint = if (selected) AuroraDesign.foreground else AuroraDesign.muted,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = stringResource(template.labelRes()),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) AuroraDesign.foreground else AuroraDesign.secondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ToolPanel(
    tool: EditorTool,
    state: ImageEditorUiState,
    onTextTool: (Boolean) -> Unit,
    onArtistTool: (Boolean) -> Unit,
    onCaption: (String) -> Unit,
    onTextSize: (EditTextSize) -> Unit,
    onTextAlignment: (EditTextAlignment) -> Unit,
    onToggleLine: (String) -> Unit,
    onClearLines: () -> Unit,
    onBackground: (EditBackground) -> Unit,
    onPickGallery: () -> Unit,
    onAudioRange: (Long, Long) -> Unit,
    onFormat: (EditFormat) -> Unit,
    onOpenRecent: (ImageEdit) -> Unit,
    onDeleteRecent: (ImageEdit) -> Unit,
    currentEditId: String,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(AuroraDesign.glassStrong)
                .border(1.dp, AuroraDesign.border, RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val recapPage = state.edit.template == EditTemplate.Recap
        if (recapPage &&
            (
                tool == EditorTool.Text ||
                    tool == EditorTool.Lines ||
                    tool == EditorTool.Background ||
                    tool == EditorTool.Audio
            )
        ) {
            Text(
                text = stringResource(R.string.edit_recap_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = AuroraDesign.secondary,
            )
        } else {
            when (tool) {
                EditorTool.None -> {
                    Unit
                }

                EditorTool.Text -> {
                    TextPanel(
                        edit = state.edit,
                        onTextTool = onTextTool,
                        onArtistTool = onArtistTool,
                        onCaption = onCaption,
                        onTextSize = onTextSize,
                        onTextAlignment = onTextAlignment,
                    )
                }

                EditorTool.Lines -> {
                    LinesPanel(
                        edit = state.edit,
                        availableLines = state.availableLines,
                        onToggleLine = onToggleLine,
                        onClearLines = onClearLines,
                    )
                }

                EditorTool.Background -> {
                    BackgroundPanel(
                        edit = state.edit,
                        importing = state.importing,
                        onBackground = onBackground,
                        onPickGallery = onPickGallery,
                    )
                }

                EditorTool.Audio -> {
                    AudioPanel(
                        edit = state.edit,
                        onAudioRange = onAudioRange,
                    )
                }

                EditorTool.Format -> {
                    FormatPanel(
                        edit = state.edit,
                        onFormat = onFormat,
                    )
                }

                EditorTool.Recent -> {
                    RecentPanel(
                        recent = state.recent,
                        currentEditId = currentEditId,
                        onOpenRecent = onOpenRecent,
                        onDeleteRecent = onDeleteRecent,
                    )
                }
            }
        }
    }
}

@Composable
private fun TextPanel(
    edit: ImageEdit,
    onTextTool: (Boolean) -> Unit,
    onArtistTool: (Boolean) -> Unit,
    onCaption: (String) -> Unit,
    onTextSize: (EditTextSize) -> Unit,
    onTextAlignment: (EditTextAlignment) -> Unit,
) {
    PanelTitle(R.string.edit_text_title)
    SwitchRow(
        title = stringResource(R.string.edit_text_show_title),
        checked = edit.showTitle,
        onCheckedChange = onTextTool,
    )
    SwitchRow(
        title = stringResource(R.string.edit_text_show_artist),
        checked = edit.showArtist,
        onCheckedChange = onArtistTool,
    )
    OutlinedTextField(
        value = edit.caption,
        onValueChange = onCaption,
        label = { Text(stringResource(R.string.edit_caption)) },
        modifier = Modifier.fillMaxWidth(),
        maxLines = 2,
        minLines = 1,
        textStyle = MaterialTheme.typography.bodyMedium,
    )
    Text(
        text = stringResource(R.string.edit_text_size_title),
        style = MaterialTheme.typography.labelLarge,
        color = AuroraDesign.secondary,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EditTextSize.entries.forEach { size ->
            FilterChip(
                selected = edit.textSize == size,
                onClick = { onTextSize(size) },
                label = { Text(stringResource(size.labelRes())) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    Text(
        text = stringResource(R.string.edit_text_alignment_title),
        style = MaterialTheme.typography.labelLarge,
        color = AuroraDesign.secondary,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EditTextAlignment.entries.forEach { alignment ->
            FilterChip(
                selected = edit.textAlignment == alignment,
                onClick = { onTextAlignment(alignment) },
                label = { Text(stringResource(alignment.labelRes())) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LinesPanel(
    edit: ImageEdit,
    availableLines: List<String>,
    onToggleLine: (String) -> Unit,
    onClearLines: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PanelTitle(R.string.edit_lines_title, Modifier.weight(1f))
        Text(
            text = stringResource(R.string.edit_lines_count, edit.lines.size, ImageEdit.MAX_LINES),
            style = MaterialTheme.typography.labelMedium,
            color = AuroraDesign.secondary,
        )
        TextButton(onClick = onClearLines, enabled = edit.lines.isNotEmpty()) {
            Text(stringResource(R.string.edit_lines_clear))
        }
    }
    if (availableLines.isEmpty()) {
        Text(
            text = stringResource(R.string.edit_lines_empty),
            style = MaterialTheme.typography.bodySmall,
            color = AuroraDesign.muted,
        )
        return
    }
    Column(
        modifier =
            Modifier
                .fillMaxWidth(),
    ) {
        availableLines.forEach { line ->
            val checked = line in edit.lines
            val enabled = checked || edit.lines.size < ImageEdit.MAX_LINES
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = enabled) { onToggleLine(line) }
                        .padding(vertical = 2.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggleLine(line) },
                    enabled = enabled,
                )
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) AuroraDesign.foreground else AuroraDesign.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
    Text(
        text = stringResource(R.string.edit_lines_hint, ImageEdit.MAX_LINES),
        style = MaterialTheme.typography.bodySmall,
        color = AuroraDesign.muted,
    )
}

@Composable
private fun BackgroundPanel(
    edit: ImageEdit,
    importing: Boolean,
    onBackground: (EditBackground) -> Unit,
    onPickGallery: () -> Unit,
) {
    PanelTitle(R.string.edit_background_title)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EditBackground.entries.forEach { background ->
            FilterChip(
                selected = edit.background == background,
                onClick = { onBackground(background) },
                label = { Text(stringResource(background.labelRes())) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(background.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
    }
    if (edit.background == EditBackground.Gallery) {
        OutlinedButton(
            onClick = onPickGallery,
            enabled = !importing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (importing) {
                AuroraLoadingIndicator(size = 18.dp)
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_image_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(
                    if (edit.backgroundImage == null) {
                        R.string.edit_background_choose
                    } else {
                        R.string.edit_background_replace
                    },
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AudioPanel(
    edit: ImageEdit,
    onAudioRange: (Long, Long) -> Unit,
) {
    PanelTitle(R.string.edit_audio_title)
    val duration = edit.durationMs
    if (duration <= 0L) {
        Text(
            text = stringResource(R.string.edit_audio_unavailable),
            style = MaterialTheme.typography.bodySmall,
            color = AuroraDesign.muted,
        )
        return
    }
    val start = edit.audioStartMs.coerceIn(0L, duration)
    val end = edit.audioEndMs.coerceIn(start, duration)
    RangeSlider(
        value = start.toFloat()..end.toFloat(),
        onValueChange = { range ->
            onAudioRange(range.start.toLong(), range.endInclusive.toLong())
        },
        valueRange = 0f..duration.toFloat(),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.audio_cutter_start_label, start.asReadableDuration()),
            style = MaterialTheme.typography.bodyMedium,
            color = AuroraDesign.foreground,
        )
        Text(
            text = stringResource(R.string.audio_cutter_end_label, end.asReadableDuration()),
            style = MaterialTheme.typography.bodyMedium,
            color = AuroraDesign.foreground,
        )
    }
    Text(
        text =
            stringResource(
                R.string.audio_cutter_length_label,
                (end - start).coerceAtLeast(0L).asReadableDuration(),
            ),
        style = MaterialTheme.typography.labelLarge,
        color = AuroraDesign.secondary,
    )
    Text(
        text = stringResource(R.string.edit_audio_hint),
        style = MaterialTheme.typography.bodySmall,
        color = AuroraDesign.muted,
    )
}

@Composable
private fun FormatPanel(
    edit: ImageEdit,
    onFormat: (EditFormat) -> Unit,
) {
    PanelTitle(R.string.edit_format_title)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EditFormat.entries.forEach { format ->
            FilterChip(
                selected = edit.format == format,
                onClick = { onFormat(format) },
                label = { Text(stringResource(format.labelRes())) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    Text(
        text = stringResource(R.string.edit_format_size, edit.format.width, edit.format.height),
        style = MaterialTheme.typography.bodySmall,
        color = AuroraDesign.muted,
    )
}

@Composable
private fun RecentPanel(
    recent: List<ImageEdit>,
    currentEditId: String,
    onOpenRecent: (ImageEdit) -> Unit,
    onDeleteRecent: (ImageEdit) -> Unit,
) {
    PanelTitle(R.string.edit_recent_title)
    if (recent.isEmpty()) {
        Text(
            text = stringResource(R.string.edit_recent_empty),
            style = MaterialTheme.typography.bodySmall,
            color = AuroraDesign.muted,
        )
        return
    }
    Column(
        modifier =
            Modifier
                .fillMaxWidth(),
    ) {
        recent.forEach { edit ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenRecent(edit) }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AuroraDesign.glass),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(edit.template.iconRes()),
                        contentDescription = null,
                        tint = AuroraDesign.foreground,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = edit.title.ifBlank { stringResource(R.string.edit_untitled) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = AuroraDesign.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text =
                            stringResource(
                                R.string.edit_recent_meta,
                                stringResource(edit.template.labelRes()),
                                stringResource(edit.format.labelRes()),
                            ),
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraDesign.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { onDeleteRecent(edit) },
                    enabled = edit.id != currentEditId,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete_24dp),
                        contentDescription = stringResource(R.string.edit_recent_delete),
                        tint = AuroraDesign.muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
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
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PanelTitle(
    @StringRes titleRes: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = AuroraDesign.foreground,
        modifier = modifier,
    )
}

@Composable
private fun EditorToolbar(
    selected: EditorTool,
    onTool: (EditorTool) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().feedbackBottomChromeAnchor().padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        ToolButton(EditorTool.Text, R.drawable.ic_text_fields_24dp, R.string.edit_tool_text, selected, onTool, Modifier.weight(1f))
        ToolButton(EditorTool.Lines, R.drawable.ic_lyrics_24dp, R.string.edit_tool_lines, selected, onTool, Modifier.weight(1f))
        ToolButton(EditorTool.Background, R.drawable.ic_palette_24dp, R.string.edit_tool_background, selected, onTool, Modifier.weight(1f))
        ToolButton(EditorTool.Audio, R.drawable.ic_audio_file_24dp, R.string.edit_tool_audio, selected, onTool, Modifier.weight(1f))
        ToolButton(EditorTool.Format, R.drawable.ic_aspect_ratio_24dp, R.string.edit_tool_format, selected, onTool, Modifier.weight(1f))
    }
}

@Composable
private fun ToolButton(
    tool: EditorTool,
    @DrawableRes iconRes: Int,
    @StringRes labelRes: Int,
    selected: EditorTool,
    onTool: (EditorTool) -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = selected == tool
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (active) Color.White.copy(alpha = .10f) else Color.Transparent)
                .clickable { onTool(tool) }
                .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (active) AuroraDesign.foreground else AuroraDesign.muted,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = if (active) AuroraDesign.foreground else AuroraDesign.muted,
            maxLines = 1,
        )
    }
}

@StringRes
private fun EditTemplate.labelRes(): Int =
    when (this) {
        EditTemplate.Card -> R.string.edit_template_card
        EditTemplate.Karaoke -> R.string.edit_template_karaoke
        EditTemplate.CoverLoop -> R.string.edit_template_cover_loop
        EditTemplate.Minimal -> R.string.edit_template_minimal
        EditTemplate.Recap -> R.string.edit_template_recap
    }

private fun EditTemplate.iconRes(): Int =
    when (this) {
        EditTemplate.Card -> R.drawable.ic_image_24dp
        EditTemplate.Karaoke -> R.drawable.ic_lyrics_24dp
        EditTemplate.CoverLoop -> R.drawable.ic_album_24dp
        EditTemplate.Minimal -> R.drawable.ic_text_fields_24dp
        EditTemplate.Recap -> R.drawable.ic_trending_up_24dp
    }

@StringRes
private fun EditFormat.labelRes(): Int =
    when (this) {
        EditFormat.Story -> R.string.edit_format_story
        EditFormat.Portrait -> R.string.edit_format_portrait
        EditFormat.Square -> R.string.edit_format_square
    }

@StringRes
private fun EditBackground.labelRes(): Int =
    when (this) {
        EditBackground.CoverBlur -> R.string.edit_background_cover_blur
        EditBackground.Palette -> R.string.edit_background_palette
        EditBackground.Solid -> R.string.edit_background_solid
        EditBackground.Gallery -> R.string.edit_background_gallery
    }

private fun EditBackground.iconRes(): Int =
    when (this) {
        EditBackground.CoverBlur -> R.drawable.ic_blur_on_24dp
        EditBackground.Palette -> R.drawable.ic_palette_24dp
        EditBackground.Solid -> R.drawable.ic_colorize_24dp
        EditBackground.Gallery -> R.drawable.ic_image_24dp
    }

@StringRes
private fun EditTextSize.labelRes(): Int =
    when (this) {
        EditTextSize.Small -> R.string.edit_text_size_small
        EditTextSize.Medium -> R.string.edit_text_size_medium
        EditTextSize.Large -> R.string.edit_text_size_large
    }

@StringRes
private fun EditTextAlignment.labelRes(): Int =
    when (this) {
        EditTextAlignment.Start -> R.string.edit_text_align_start
        EditTextAlignment.Center -> R.string.edit_text_align_center
        EditTextAlignment.End -> R.string.edit_text_align_end
    }

/** The Recap template chip only exists for recap-page drafts, which keep that layout. */
private fun ImageEditorUiState.availableTemplates(): List<EditTemplate> =
    if (edit.recapPage != null) {
        listOf(EditTemplate.Recap)
    } else {
        EditTemplate.entries.filterNot { it == EditTemplate.Recap }
    }
