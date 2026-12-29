package com.ssilencce.ui.component.compose.sharecard

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import com.ssilencce.extensions.fileProviderAuthority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Filesystem side of the share cards: a private `cache/share/` staging folder exposed through the
 * existing [FileProvider], and the optional "save to gallery" path using MediaStore scoped storage.
 *
 * Cache entries older than 24 hours are removed whenever a new card is written. Gallery saves are
 * only offered on API 29+; the legacy public-Pictures path would require a storage permission the
 * app does not request, so it is intentionally not implemented.
 */
object ShareCardStore {
    const val MIME_TYPE = "image/png"
    const val CACHE_DIRECTORY = "share"

    private const val TAG = "ShareCardStore"
    private const val CACHE_MAX_AGE_MS = 24L * 60L * 60L * 1000L
    private const val GALLERY_FOLDER = "ssilencce"
    private const val MAX_BASE_NAME_LENGTH = 80

    fun isGallerySaveSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    /**
     * Writes [bitmap] as a PNG under `cache/share/` and returns its FileProvider URI, or null when
     * the file could not be created. Stale cards are deleted before writing.
     */
    suspend fun writeToCache(
        context: Context,
        bitmap: Bitmap,
        baseName: String,
    ): Uri? =
        withContext(Dispatchers.IO) {
            runCatching {
                val directory = cacheDirectory(context)
                if (!directory.isDirectory && !directory.mkdirs()) {
                    throw IOException("Could not create the share cache directory")
                }
                deleteStaleCards(directory)
                val file = File(directory, "${sanitizeBaseName(baseName)}_${System.currentTimeMillis()}.png")
                file.outputStream().use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        throw IOException("Could not compress the share card")
                    }
                }
                FileProvider.getUriForFile(context, context.fileProviderAuthority, file)
            }.onFailure { error ->
                Log.e(TAG, "Could not stage the share card", error)
            }.getOrNull()
        }

    fun shareIntent(
        context: Context,
        uri: Uri,
        title: String,
    ): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

    /**
     * Saves [bitmap] as a PNG in `Pictures/ssilencce`. Returns false on API 26-28, where the save
     * action is not offered.
     */
    suspend fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        baseName: String,
    ): Boolean =
        withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    saveToGalleryQ(context, bitmap, baseName)
                }.onFailure { error ->
                    Log.e(TAG, "Could not save the share card to the gallery", error)
                }.isSuccess
            } else {
                false
            }
        }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToGalleryQ(
        context: Context,
        bitmap: Bitmap,
        baseName: String,
    ): Boolean {
        val resolver = context.contentResolver
        val values =
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "${sanitizeBaseName(baseName)}_${System.currentTimeMillis()}.png")
                put(MediaStore.Images.Media.MIME_TYPE, MIME_TYPE)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$GALLERY_FOLDER")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        val uri =
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("MediaStore refused the share card insert")
        try {
            resolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IOException("Could not compress the share card")
                }
            } ?: throw IOException("Could not open the share card output stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (error: Exception) {
            resolver.delete(uri, null, null)
            throw error
        }
        return true
    }

    private fun cacheDirectory(context: Context): File = File(context.cacheDir, CACHE_DIRECTORY)

    private fun deleteStaleCards(directory: File) {
        val cutoff = System.currentTimeMillis() - CACHE_MAX_AGE_MS
        directory.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }

    private fun sanitizeBaseName(baseName: String): String {
        val safe =
            baseName
                .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
                .trim()
                .take(MAX_BASE_NAME_LENGTH)
                .trim()
        return safe.ifEmpty { "share_card" }
    }
}
