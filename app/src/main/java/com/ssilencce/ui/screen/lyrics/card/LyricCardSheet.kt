package com.ssilencce.ui.screen.lyrics.card

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ssilencce.R
import com.ssilencce.core.palette.PaletteProcessor
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.container.AuroraSheet
import com.ssilencce.ui.component.compose.sharecard.LYRIC_CARD_MAX_LINES
import com.ssilencce.ui.component.compose.sharecard.LyricShareCardSpec
import com.ssilencce.ui.component.compose.sharecard.ShareCardAspect
import com.ssilencce.ui.component.compose.sharecard.ShareCardBackground
import com.ssilencce.ui.component.compose.sharecard.ShareCardCovers
import com.ssilencce.ui.component.compose.sharecard.ShareCardRenderer
import com.ssilencce.ui.component.compose.sharecard.ShareCardStore
import com.ssilencce.ui.component.compose.sharecard.drawLyricShareCard
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "LyricCardSheet"
private const val BLUR_SOURCE_SIZE = 72

private enum class CardAction {
    Share,
    Save,
}

/**
 * Editor for the selected-lines share card. Shows a live preview at the chosen aspect ratio and
 * renders the exported PNG with the exact same drawing code through [ShareCardRenderer].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricCardSheet(
    song: Song,
    lines: List<String>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val aurora = Preferences.isAuroraAppearance
    val muted = if (aurora) AuroraDesign.secondary else MaterialTheme.colorScheme.onSurfaceVariant
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val scope = rememberCoroutineScope()
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val previewMeasurer =
        remember(fontFamilyResolver) {
            TextMeasurer(
                defaultFontFamilyResolver = fontFamilyResolver,
                defaultDensity = Density(1f),
                defaultLayoutDirection = LayoutDirection.Ltr,
            )
        }

    val appName = stringResource(R.string.app_name)
    val titleLabel = stringResource(R.string.lyric_card_title)
    val previewLabel = stringResource(R.string.lyric_card_preview_content_description)
    val sizeLabel = stringResource(R.string.lyric_card_size_title)
    val backgroundLabel = stringResource(R.string.lyric_card_background_title)
    val shareLabel = stringResource(R.string.action_share)
    val saveLabel = stringResource(R.string.save_to_gallery)
    val hiddenHint = stringResource(R.string.lyric_card_hidden_lines_hint, LYRIC_CARD_MAX_LINES)
    val postLabel = stringResource(R.string.lyric_card_size_post)
    val storyLabel = stringResource(R.string.lyric_card_size_story)
    val post = ShareCardAspect.Post
    val story = ShareCardAspect.Story
    val backgroundOptions =
        listOf(
            Triple(ShareCardBackground.CoverBlur, stringResource(R.string.lyric_card_background_cover_blur), R.drawable.ic_blur_on_24dp),
            Triple(ShareCardBackground.Palette, stringResource(R.string.lyric_card_background_palette), R.drawable.ic_palette_24dp),
            Triple(ShareCardBackground.Dark, stringResource(R.string.lyric_card_background_dark), R.drawable.ic_dark_mode_24dp),
        )

    var aspect by remember { mutableStateOf(post) }
    var background by remember { mutableStateOf(ShareCardBackground.CoverBlur) }
    var coverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var blurredBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var paletteColor by remember { mutableStateOf<Int?>(null) }
    var loading by remember { mutableStateOf(true) }
    var busyAction by remember { mutableStateOf<CardAction?>(null) }

    val visibleLines = remember(lines) { lines.map { it.trim() }.filter { it.isNotBlank() }.take(LYRIC_CARD_MAX_LINES) }
    val hiddenLines = (lines.count { it.isNotBlank() } - visibleLines.size).coerceAtLeast(0)
    val truncationNote =
        if (hiddenLines > 0) {
            pluralStringResource(R.plurals.lyric_card_more_lines, hiddenLines, hiddenLines)
        } else {
            null
        }
    val hasSong = song != Song.emptySong
    val cardTitle = if (hasSong) song.title else appName
    val cardArtist = if (hasSong) song.artistName else ""
    val appMark = remember(context) { loadAppMark(context) }
    val coverImage = remember(coverBitmap) { coverBitmap?.asImageBitmap() }
    val blurImage = remember(blurredBitmap) { blurredBitmap?.asImageBitmap() }
    val baseName = remember(song.id) { "ssilencce_lyric_${song.title}_${song.artistName}" }

    val spec =
        remember(aspect, background, visibleLines, truncationNote, cardTitle, cardArtist, coverImage, blurImage, paletteColor, appName, appMark) {
            LyricShareCardSpec(
                aspect = aspect,
                background = background,
                lines = visibleLines,
                truncationNote = truncationNote,
                title = cardTitle,
                artist = cardArtist,
                cover = coverImage,
                blurredCover = blurImage,
                paletteColor = paletteColor,
                appName = appName,
                appMark = appMark,
            )
        }

    LaunchedEffect(song.id) {
        loading = true
        coverBitmap = null
        blurredBitmap = null
        paletteColor = null
        try {
            if (song.id != -1L && !Preferences.disableAlbumArt) {
                val cover = ShareCardCovers.loadPreview(context, song)
                if (cover != null) {
                    val blurred = withContext(Dispatchers.Default) { Bitmap.createScaledBitmap(cover, BLUR_SOURCE_SIZE, BLUR_SOURCE_SIZE, true) }
                    val palette = PaletteProcessor.getPaletteColor(context, cover).backgroundColor
                    coverBitmap = cover
                    blurredBitmap = blurred
                    paletteColor = palette
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Log.e(TAG, "Could not prepare the lyric card artwork", error)
        } finally {
            loading = false
        }
    }

    fun shareCard() {
        if (busyAction != null || loading || spec.lines.isEmpty()) return
        busyAction = CardAction.Share
        scope.launch {
            try {
                val bitmap = renderCard(context, spec, song)
                val uri =
                    try {
                        withContext(Dispatchers.IO) { ShareCardStore.writeToCache(context, bitmap, baseName) }
                    } finally {
                        bitmap.recycle()
                    }
                if (uri == null) {
                    context.showToast(R.string.lyric_card_share_failed)
                    return@launch
                }
                runCatching {
                    context.startActivity(Intent.createChooser(ShareCardStore.shareIntent(context, uri, shareLabel), shareLabel))
                }.onFailure { error ->
                    Log.e(TAG, "Could not open the share sheet", error)
                    context.showToast(R.string.lyric_card_share_failed)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Log.e(TAG, "Could not render the lyric card", error)
                context.showToast(R.string.lyric_card_share_failed)
            } finally {
                busyAction = null
            }
        }
    }

    fun saveCard() {
        if (busyAction != null || loading || spec.lines.isEmpty() || !ShareCardStore.isGallerySaveSupported()) return
        busyAction = CardAction.Save
        scope.launch {
            try {
                val bitmap = renderCard(context, spec, song)
                val saved =
                    try {
                        withContext(Dispatchers.IO) { ShareCardStore.saveToGallery(context, bitmap, baseName) }
                    } finally {
                        bitmap.recycle()
                    }
                context.showToast(if (saved) R.string.lyric_card_saved_to_gallery else R.string.lyric_card_save_failed)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Log.e(TAG, "Could not save the lyric card", error)
                context.showToast(R.string.lyric_card_save_failed)
            } finally {
                busyAction = null
            }
        }
    }

    AuroraSheet(
        onDismissRequest = onDismiss,
        title = titleLabel,
        sheetState = sheetState,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier =
                        Modifier
                            .widthIn(max = 360.dp)
                            .fillMaxWidth(.86f)
                            .aspectRatio(aspect.width.toFloat() / aspect.height.toFloat())
                            .shadow(14.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black)
                            .semantics { contentDescription = previewLabel },
                ) {
                    drawLyricShareCard(spec, previewMeasurer)
                }
                if (loading) {
                    AuroraLoadingIndicator(size = 28.dp)
                }
            }

            Text(
                text = sizeLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilterChip(
                    selected = aspect == post,
                    onClick = { aspect = post },
                    label = { Text(postLabel) },
                )
                FilterChip(
                    selected = aspect == story,
                    onClick = { aspect = story },
                    label = { Text(storyLabel) },
                )
            }

            Text(
                text = backgroundLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                backgroundOptions.forEach { (option, label, iconRes) ->
                    FilterChip(
                        selected = background == option,
                        onClick = { background = option },
                        label = { Text(label) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }

            if (hiddenLines > 0) {
                Text(
                    text = hiddenHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().feedbackBottomChromeAnchor().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { shareCard() },
                    enabled = busyAction == null && !loading && spec.lines.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    if (busyAction == CardAction.Share) {
                        AuroraLoadingIndicator(
                            size = 18.dp,
                            color = LocalContentColor.current,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_share_24dp),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    Text(shareLabel)
                }
                if (ShareCardStore.isGallerySaveSupported()) {
                    OutlinedButton(
                        onClick = { saveCard() },
                        enabled = busyAction == null && !loading && spec.lines.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (busyAction == CardAction.Save) {
                            AuroraLoadingIndicator(
                                size = 18.dp,
                                color = LocalContentColor.current,
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_file_save_24dp),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.size(8.dp))
                        Text(saveLabel)
                    }
                }
            }
        }
    }
}

private suspend fun renderCard(
    context: Context,
    spec: LyricShareCardSpec,
    song: Song,
): Bitmap {
    val fullCover =
        if (song.id != -1L && !Preferences.disableAlbumArt) {
            ShareCardCovers.loadExport(context, song)
        } else {
            null
        }
    return try {
        val exportSpec =
            if (fullCover != null) {
                spec.copy(cover = fullCover.asImageBitmap())
            } else {
                spec
            }
        withContext(Dispatchers.Default) {
            ShareCardRenderer.render(context, exportSpec.aspect.width, exportSpec.aspect.height) { measurer ->
                drawLyricShareCard(exportSpec, measurer)
            }
        }
    } finally {
        fullCover?.recycle()
    }
}

private fun loadAppMark(context: Context): ImageBitmap? =
    runCatching {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        ContextCompat.getDrawable(context, R.drawable.app_logo_mark)?.let { drawable ->
            drawable.setBounds(0, 0, size, size)
            drawable.draw(android.graphics.Canvas(bitmap))
        }
        bitmap.asImageBitmap()
    }.getOrNull()
