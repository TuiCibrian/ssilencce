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

package com.ssilencce.ui.component.compose.sharecard

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.toBitmap
import com.ssilencce.coil.CoverProvider
import com.ssilencce.coil.model.ArtistImage
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.profile.RecapArtistImageRef
import com.ssilencce.data.model.Artist
import com.ssilencce.extensions.media.asAlbumCoverUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "RecapCovers"

/** Map key of a recap/share-card artist image inside [ProfileRecapPageSpec.artistImages]. */
fun profileArtistImageKey(name: String): String = TagSplitPolicy.key(name) ?: name

/**
 * Loads the album covers referenced by recap story rows at a bounded size. The cover provider
 * returns a cached, bounded bitmap; the decode runs on IO and a missing cover is simply skipped.
 *
 * Shared by the recap story reader and the image editor Recap prefill. A later share-edits merge
 * keeps this function as the only cover loader for recap pages.
 */
suspend fun loadRecapCoverBitmaps(
    context: Context,
    albumIds: Collection<Long>,
    sizePx: Int = 320,
): Map<Long, ImageBitmap> =
    withContext(Dispatchers.IO) {
        albumIds
            .asSequence()
            .filter { it > 0L }
            .distinct()
            .mapNotNull { albumId ->
                runCatching {
                    val uri =
                        CoverProvider.getImageUri(CoverProvider.ALBUM_COVER_PATH, albumId, sizePx)
                            ?: return@runCatching null
                    val bitmap =
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        } ?: return@runCatching null
                    albumId to bitmap.asImageBitmap()
                }.onFailure { error ->
                    Log.e(TAG, "Could not load the recap cover $albumId", error)
                }.getOrNull()
            }.toMap()
    }

/**
 * Loads recap artist row images through the Artists-list Coil pipeline (custom image via
 * `CustomArtistImageManager`, Deezer fallback, album cover fallback), keyed by
 * [profileArtistImageKey]. Missing images are skipped and draw as the placeholder tile.
 */
suspend fun loadRecapArtistBitmaps(
    context: Context,
    artists: Collection<RecapArtistImageRef>,
    sizePx: Int = 320,
): Map<String, ImageBitmap> =
    withContext(Dispatchers.IO) {
        val result = LinkedHashMap<String, ImageBitmap>()
        val seen = HashSet<String>()
        for (ref in artists) {
            if (ref.name.isBlank()) continue
            val key = profileArtistImageKey(ref.name)
            if (!seen.add(key)) continue
            try {
                val model =
                    ArtistImage(
                        id = ref.id,
                        coverUri = ref.coverAlbumId?.takeIf { it > 0L }?.asAlbumCoverUri() ?: Uri.EMPTY,
                        name = ref.name,
                    )
                val bitmap = executeArtistRequest(context, model, sizePx)
                if (bitmap != null) result[key] = bitmap
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Log.e(TAG, "Could not load the recap artist image for ${ref.name}", error)
            }
        }
        result
    }

/** Loads one profile artist image bitmap through the Artists-list Coil request pipeline. */
suspend fun loadArtistImageBitmap(
    context: Context,
    artist: Artist?,
    sizePx: Int = 256,
): ImageBitmap? {
    if (artist == null) return null
    return withContext(Dispatchers.IO) {
        try {
            executeArtistRequest(context, artist, sizePx)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Log.e(TAG, "Could not load the profile artist image for ${artist.name}", error)
            null
        }
    }
}

private suspend fun executeArtistRequest(
    context: Context,
    data: Any,
    sizePx: Int,
): ImageBitmap? {
    val request =
        ImageRequest
            .Builder(context)
            .data(data)
            .size(sizePx)
            .precision(Precision.INEXACT)
            .allowHardware(false)
            .build()
    val bitmap =
        SingletonImageLoader
            .get(context)
            .execute(request)
            .image
            ?.toBitmap() ?: return null
    return bitmap.asImageBitmap()
}
