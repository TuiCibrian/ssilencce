package com.ssilencce.ui.component.compose

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImagePainter.State
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.compose.rememberConstraintsSizeResolver
import coil3.request.ImageRequest
import com.ssilencce.R

/**
 * Decodes [model] at the size this composable is laid out with and shows [placeholderIcon] until
 * the image is ready.
 *
 * The constraints size resolver must stay attached to the root layout node in every state: Coil
 * suspends the request until its first layout constraints arrive, so detaching the resolver while
 * the loading placeholder is shown would leave the request waiting forever.
 */
@Composable
fun MediaImage(
    model: Any?,
    placeholderIcon: Int = R.drawable.ic_music_note_24dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalPlatformContext.current
    val sizeResolver = rememberConstraintsSizeResolver()
    val request =
        remember(model, context, sizeResolver) {
            ImageRequest
                .Builder(context)
                .data(model)
                .size(sizeResolver)
                .build()
        }
    val painter =
        rememberAsyncImagePainter(
            model = request,
            contentScale = ContentScale.Crop,
        )
    val state by painter.state.collectAsState()
    Box(modifier.then(sizeResolver), contentAlignment = Alignment.Center) {
        if (state is State.Success) {
            Image(
                painter = painter,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            MediaPlaceholder(
                iconRes = placeholderIcon,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun MediaPlaceholder(
    @DrawableRes iconRes: Int,
    iconScale: Float = 0.5f,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
                Modifier
                    .fillMaxSize(iconScale),
        )
    }
}
