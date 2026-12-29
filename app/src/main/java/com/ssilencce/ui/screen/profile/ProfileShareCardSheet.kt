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

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.data.model.UserProfile
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.container.AuroraSheet
import com.ssilencce.ui.component.compose.sharecard.ProfileShareCardLabels
import com.ssilencce.ui.component.compose.sharecard.ProfileShareCardSpec
import com.ssilencce.ui.component.compose.sharecard.ShareCardAspect
import com.ssilencce.ui.component.compose.sharecard.ShareCardRenderer
import com.ssilencce.ui.component.compose.sharecard.ShareCardStore
import com.ssilencce.ui.component.compose.sharecard.drawProfileShareCard
import com.ssilencce.ui.component.compose.sharecard.loadArtistImageBitmap
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "ProfileShareCard"
private const val MAX_AVATAR_SIZE = 512
private const val CARD_ARTIST_IMAGE_SIZE = 256

private enum class CardAction {
    Share,
    Save,
}

/** 4:5 profile card editor: preview, share and optional gallery save. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileShareCardSheet(
    profile: UserProfile,
    stats: ProfileStats,
    favorites: ProfileFavorites,
    topArtists: List<ProfileRankedArtist>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val appName = stringResource(R.string.app_name)
    val defaultName = stringResource(R.string.profile_default_name)
    val labels =
        ProfileShareCardLabels(
            hours = stringResource(R.string.profile_stat_time_listened),
            streak = stringResource(R.string.profile_stat_day_streak),
            topSong = stringResource(R.string.profile_favorite_song),
            topArtist = stringResource(R.string.profile_favorite_artist),
            topArtists = stringResource(R.string.profile_share_card_top_artists),
            noData = stringResource(R.string.profile_favorite_empty),
        )
    val previewLabel = stringResource(R.string.profile_share_card_preview_content_description)
    val shareLabel = stringResource(R.string.action_share)
    val saveLabel = stringResource(R.string.save_to_gallery)
    val streak = pluralStringResource(R.plurals.profile_days, stats.currentStreakDays, stats.currentStreakDays)
    val name = profile.username.ifBlank { defaultName }
    val displayArtist = favorites.topSong?.artistName.orEmpty()
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val previewMeasurer =
        remember(fontFamilyResolver) {
            TextMeasurer(
                defaultFontFamilyResolver = fontFamilyResolver,
                defaultDensity = Density(1f),
                defaultLayoutDirection = LayoutDirection.Ltr,
            )
        }

    var avatar by remember(profile.avatarPath) { mutableStateOf<Bitmap?>(null) }
    var topArtistImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var topArtistImages by remember { mutableStateOf<List<ImageBitmap?>>(emptyList()) }
    var busyAction by remember { mutableStateOf<CardAction?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(profile.avatarPath) {
        avatar =
            if (profile.avatarPath == null) {
                null
            } else {
                withContext(Dispatchers.IO) { loadAvatarBitmap(profile.avatarPath) }
            }
    }

    val topArtistModel = favorites.topArtist?.artist
    val topThreeModels = topArtists.take(3).map { it.artist }
    val topArtistKey = topArtistModel?.let { Triple(it.id, it.name, it.albums.firstOrNull()?.id) }
    val topThreeKeys = topThreeModels.map { artist -> artist?.let { Triple(it.id, it.name, it.albums.firstOrNull()?.id) } }
    LaunchedEffect(topArtistKey) {
        topArtistImage = loadArtistImageBitmap(context, topArtistModel, CARD_ARTIST_IMAGE_SIZE)
    }
    LaunchedEffect(topThreeKeys) {
        topArtistImages =
            topThreeModels.map { artist ->
                loadArtistImageBitmap(context, artist, CARD_ARTIST_IMAGE_SIZE)
            }
    }

    val spec =
        ProfileShareCardSpec(
            name = name,
            monogram = profile.monogram.ifEmpty { defaultName.firstOrNull()?.uppercase().orEmpty() },
            bio = profile.bio,
            hoursValue = stats.totalListeningTimeMs.asReadableDuration(readableFormat = true),
            streakValue = streak,
            topSongTitle =
                favorites.topSong
                    ?.song
                    ?.title
                    .orEmpty(),
            topSongArtist = displayArtist,
            topArtist = favorites.topArtist?.name.orEmpty(),
            topArtists = topArtists.take(3).map { it.name },
            avatar = avatar?.asImageBitmap(),
            appName = appName,
            labels = labels,
            topArtistImage = topArtistImage,
            topArtistImages = topArtistImages,
        )

    fun shareCard() {
        if (busyAction != null) return
        busyAction = CardAction.Share
        scope.launch {
            try {
                val bitmap = renderCard(context, spec)
                val uri =
                    try {
                        withContext(Dispatchers.IO) {
                            ShareCardStore.writeToCache(context, bitmap, "ssilencce_profile_$name")
                        }
                    } finally {
                        bitmap.recycle()
                    }
                if (uri == null) {
                    context.showToast(R.string.profile_share_card_share_failed)
                    return@launch
                }
                runCatching {
                    context.startActivity(Intent.createChooser(ShareCardStore.shareIntent(context, uri, shareLabel), shareLabel))
                }.onFailure { error ->
                    Log.e(TAG, "Could not open the share sheet", error)
                    context.showToast(R.string.profile_share_card_share_failed)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Log.e(TAG, "Could not render the profile card", error)
                context.showToast(R.string.profile_share_card_share_failed)
            } finally {
                busyAction = null
            }
        }
    }

    fun saveCard() {
        if (busyAction != null || !ShareCardStore.isGallerySaveSupported()) return
        busyAction = CardAction.Save
        scope.launch {
            try {
                val bitmap = renderCard(context, spec)
                val saved =
                    try {
                        withContext(Dispatchers.IO) {
                            ShareCardStore.saveToGallery(context, bitmap, "ssilencce_profile_$name")
                        }
                    } finally {
                        bitmap.recycle()
                    }
                context.showToast(
                    if (saved) R.string.profile_share_card_saved_to_gallery else R.string.profile_share_card_save_failed,
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Log.e(TAG, "Could not save the profile card", error)
                context.showToast(R.string.profile_share_card_save_failed)
            } finally {
                busyAction = null
            }
        }
    }

    AuroraSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.profile_share_card_title),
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
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier =
                        Modifier
                            .widthIn(max = 360.dp)
                            .fillMaxWidth(.86f)
                            .aspectRatio(ShareCardAspect.Post.width.toFloat() / ShareCardAspect.Post.height.toFloat())
                            .shadow(14.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black)
                            .semantics { contentDescription = previewLabel },
                ) {
                    drawProfileShareCard(spec, previewMeasurer)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().feedbackBottomChromeAnchor().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { shareCard() },
                    enabled = busyAction == null,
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
                        enabled = busyAction == null,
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
    spec: ProfileShareCardSpec,
): Bitmap =
    withContext(Dispatchers.Default) {
        ShareCardRenderer.render(context, ShareCardAspect.Post.width, ShareCardAspect.Post.height) { measurer ->
            drawProfileShareCard(spec, measurer)
        }
    }

private fun loadAvatarBitmap(path: String?): Bitmap? =
    runCatching {
        if (path == null) return@runCatching null
        val file = File(path)
        if (!file.isFile) return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_AVATAR_SIZE) {
            sampleSize *= 2
        }
        BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sampleSize },
        )
    }.getOrNull()
