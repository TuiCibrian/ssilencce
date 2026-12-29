/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of
 * the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.compose.rememberConstraintsSizeResolver
import coil3.request.ImageRequest
import com.ssilencce.R
import com.ssilencce.data.model.Artist
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences

/** Shared glass card of the profile sections, following the Aurora palette when enabled. */
@Composable
fun ProfileGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val aurora = Preferences.isAuroraAppearance
    Box(
        modifier =
            modifier
                .clip(shape)
                .background(if (aurora) AuroraDesign.glass else MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, if (aurora) AuroraDesign.border else MaterialTheme.colorScheme.outlineVariant, shape),
    ) {
        content()
    }
}

/** Section heading shared by the profile blocks. */
@Composable
fun ProfileSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(top = 4.dp),
    )
}

/** Muted foreground of the profile, matching the active theme. */
@Composable
fun profileMutedColor(): Color = if (Preferences.isAuroraAppearance) AuroraDesign.muted else MaterialTheme.colorScheme.onSurfaceVariant

/** Card used by sections without data. */
@Composable
fun ProfileEmptyCard(
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
) {
    ProfileGlassCard(modifier = modifier) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = profileMutedColor(),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/**
 * Artist image of profile rows through the same Coil pipeline as the Artists list: the [Artist]
 * model is mapped by `ArtistMapper`, keyed by `ArtistImageKeyer` (custom image signature) and
 * fetched by `ArtistImageFetcher` (custom image, Deezer fallback, cover fallback). [revision]
 * rebuilds the request when a custom artist image is set or reset.
 *
 * The constraints size resolver stays attached to the root node in every state, like `MediaImage`.
 */
@Composable
fun ProfileArtistImage(
    artist: Artist?,
    revision: Long,
    modifier: Modifier = Modifier,
    iconSize: Dp = 18.dp,
) {
    if (artist == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_artist_24dp),
                contentDescription = null,
                tint = profileMutedColor(),
                modifier = Modifier.size(iconSize),
            )
        }
        return
    }
    val context = LocalPlatformContext.current
    val sizeResolver = rememberConstraintsSizeResolver()
    val request =
        remember(artist, revision, context, sizeResolver) {
            ImageRequest
                .Builder(context)
                .data(artist)
                .size(sizeResolver)
                .build()
        }
    val painter = rememberAsyncImagePainter(model = request, contentScale = ContentScale.Crop)
    val state by painter.state.collectAsState()
    Box(modifier.then(sizeResolver), contentAlignment = Alignment.Center) {
        if (state is AsyncImagePainter.State.Success) {
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_artist_24dp),
                contentDescription = null,
                tint = profileMutedColor(),
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
