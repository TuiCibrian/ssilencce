package com.ssilencce.ui.component.compose.sharecard

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.toBitmap
import com.ssilencce.coil.CoverProvider
import com.ssilencce.data.model.Song
import com.ssilencce.util.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Cover loading for image edits and share-card renders.
 *
 * The on-screen preview can use a small bitmap, but drawing a 512 px cover into a 1080 px canvas
 * visibly softens it. Export renders therefore reload the original artwork (embedded tag, folder
 * image, MediaStore art or the online fallback) bounded to [MAX_EXPORT_COVER_SIZE].
 * [Precision.INEXACT] keeps small covers at their native size instead of upscaling them into an
 * intermediate copy, and the card renderer scales the bitmap once into the 1080 px canvas.
 *
 * Hardware bitmaps are disabled because the card renderers draw into a software canvas. Export
 * bitmaps are decoded without the memory cache and belong to the caller, which should recycle
 * them once the render or export finished; preview bitmaps stay cached and must not be recycled.
 */
object ShareCardCovers {
    /** Preview bitmap bound, matching the previous editor thumbnail size. */
    const val PREVIEW_SIZE = 512

    /** Export bitmap bound; also the largest draft copy stored on disk. */
    const val MAX_EXPORT_COVER_SIZE = 2048

    private const val TAG = "ShareCardCovers"

    /** Small, memory-cached cover for the editor and card previews. Do not recycle the result. */
    suspend fun loadPreview(
        context: Context,
        song: Song,
    ): Bitmap? = load(context, song, PREVIEW_SIZE, cacheInMemory = true)

    /** Full-quality cover for an export render. The caller owns and recycles the result. */
    suspend fun loadExport(
        context: Context,
        song: Song,
    ): Bitmap? = load(context, song, MAX_EXPORT_COVER_SIZE, cacheInMemory = false)

    private suspend fun load(
        context: Context,
        song: Song,
        maxSize: Int,
        cacheInMemory: Boolean,
    ): Bitmap? =
        withContext(Dispatchers.IO) {
            if (song.id == -1L || Preferences.disableAlbumArt) return@withContext null
            val direct =
                try {
                    loadDirect(context, song, maxSize, cacheInMemory)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    Log.e(TAG, "Could not load the artwork for ${song.id}", error)
                    null
                }
            if (direct != null) return@withContext direct
            try {
                loadProviderFallback(context, song, maxSize, cacheInMemory)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Log.e(TAG, "Could not load the cached artwork for ${song.id}", error)
                null
            }
        }

    private suspend fun loadDirect(
        context: Context,
        song: Song,
        maxSize: Int,
        cacheInMemory: Boolean,
    ): Bitmap? =
        execute(
            context = context,
            data = song,
            maxSize = maxSize,
            cacheInMemory = cacheInMemory,
        )

    private suspend fun loadProviderFallback(
        context: Context,
        song: Song,
        maxSize: Int,
        cacheInMemory: Boolean,
    ): Bitmap? {
        val uri = CoverProvider.getImageUri(CoverProvider.SONG_COVER_PATH, song.id, maxSize) ?: return null
        return execute(
            context = context,
            data = uri,
            maxSize = maxSize,
            cacheInMemory = cacheInMemory,
        )
    }

    private suspend fun execute(
        context: Context,
        data: Any,
        maxSize: Int,
        cacheInMemory: Boolean,
    ): Bitmap? {
        val request =
            ImageRequest
                .Builder(context)
                .data(data)
                .size(maxSize)
                .precision(Precision.INEXACT)
                .allowHardware(false)
                .apply {
                    if (!cacheInMemory) {
                        memoryCachePolicy(CachePolicy.DISABLED)
                    }
                }.build()
        return SingletonImageLoader
            .get(context)
            .execute(request)
            .image
            ?.toBitmap()
            ?.let(::softwareBitmap)
    }

    /** The card renderers draw into a software canvas, which cannot sample hardware bitmaps. */
    private fun softwareBitmap(bitmap: Bitmap): Bitmap =
        if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
        } else {
            bitmap
        }
}
