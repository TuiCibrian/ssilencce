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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.ssilencce.R
import com.ssilencce.data.model.UserProfile
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import java.io.File

/**
 * Circular local avatar. Without an image it falls back to the username monogram, or to a person
 * glyph when no username exists yet.
 */
@Composable
fun ProfileAvatar(
    profile: UserProfile,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = CircleShape
    val base = modifier.size(size).clip(shape)
    val avatarPath = profile.avatarPath
    val fallbackDescription = stringResource(R.string.profile_avatar_content_description)
    if (avatarPath != null) {
        AsyncImage(
            model =
                ImageRequest
                    .Builder(context)
                    .data(File(avatarPath))
                    .memoryCacheKey("profile-avatar-${profile.avatarUpdatedAt}-${avatarPath.hashCode()}")
                    .diskCacheKey("profile-avatar-${profile.avatarUpdatedAt}-${avatarPath.hashCode()}")
                    .build(),
            contentDescription = fallbackDescription,
            contentScale = ContentScale.Crop,
            modifier =
                base
                    .border(1.dp, if (Preferences.isAuroraAppearance) AuroraDesign.border else MaterialTheme.colorScheme.outlineVariant, shape),
        )
    } else {
        Box(
            modifier =
                base
                    .background(if (Preferences.isAuroraAppearance) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.primaryContainer)
                    .border(1.dp, if (Preferences.isAuroraAppearance) AuroraDesign.border else MaterialTheme.colorScheme.outlineVariant, shape)
                    .semantics { contentDescription = fallbackDescription },
            contentAlignment = Alignment.Center,
        ) {
            val monogram = profile.monogram
            if (monogram.isNotEmpty()) {
                Text(
                    text = monogram,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (size.value * .42f).sp,
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_person_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxSize(.5f),
                )
            }
        }
    }
}
