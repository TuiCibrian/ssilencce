package com.ssilencce.data.local.edits

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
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
 * Filesystem side of the video and GIF exports: private temporary files under
 * `cache/edit_export/`, MediaStore saves into `Movies/ssilencce` or `Pictures/ssilencce`, and a
 * FileProvider copy under the existing `cache/share/` folder for sharing.
 *
 * All methods that touch the disk run on the IO dispatcher; the caller owns and deletes the
 * temporary output file after saving or sharing it.
 */
object EditExportFiles {
    const val VIDEO_MIME_TYPE = "video/mp4"
    const val GIF_MIME_TYPE = "image/gif"

    private const val TAG = "EditExportFiles"
    private const val TEMP_DIRECTORY = "edit_export"
    private const val SHARE_DIRECTORY = "share"
    private const val GALLERY_FOLDER = "ssilencce"
    private const val MAX_BASE_NAME_LENGTH = 80

    fun isGallerySaveSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    suspend fun createTempFile(
        context: Context,
        extension: String,
    ): File =
        withContext(Dispatchers.IO) {
            val directory = tempDirectory(context)
            if (!directory.isDirectory && !directory.mkdirs()) {
                throw IOException("Could not create the edit export directory")
            }
            deleteStaleTempFiles(directory)
            File(directory, "edit-${System.currentTimeMillis()}-${System.nanoTime()}.$extension")
        }

    suspend fun saveToGallery(
        context: Context,
        file: File,
        mimeType: String,
        baseName: String,
        video: Boolean,
    ): Boolean =
        withContext(Dispatchers.IO) {
            if (!isGallerySaveSupported()) return@withContext false
            runCatching {
                saveToGalleryQ(context, file, mimeType, baseName, video)
            }.onFailure { error ->
                Log.e(TAG, "Could not save the export to the gallery", error)
            }.isSuccess
        }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToGalleryQ(
        context: Context,
        file: File,
        mimeType: String,
        baseName: String,
        video: Boolean,
    ): Boolean {
        val resolver = context.contentResolver
        val displayName = "${sanitizeBaseName(baseName)}_${System.currentTimeMillis()}.${extensionFor(mimeType)}"
        val collection = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val relativePath =
            if (video) {
                "${Environment.DIRECTORY_MOVIES}/$GALLERY_FOLDER"
            } else {
                "${Environment.DIRECTORY_PICTURES}/$GALLERY_FOLDER"
            }
        val values =
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        val uri =
            resolver.insert(collection, values)
                ?: throw IOException("MediaStore refused the export insert")
        try {
            resolver.openOutputStream(uri)?.use { output ->
                file.inputStream().use { input -> input.copyTo(output, COPY_BUFFER_SIZE) }
            } ?: throw IOException("Could not open the export output stream")
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            if (resolver.update(uri, values, null, null) <= 0) {
                throw IOException("MediaStore did not publish the export")
            }
        } catch (error: Exception) {
            resolver.delete(uri, null, null)
            throw error
        }
        return true
    }

    /** Copies [file] under `cache/share/` and returns a FileProvider URI for sharing. */
    suspend fun stageForShare(
        context: Context,
        file: File,
        mimeType: String,
        baseName: String,
    ): Uri? =
        withContext(Dispatchers.IO) {
            runCatching {
                val directory = File(context.cacheDir, SHARE_DIRECTORY)
                if (!directory.isDirectory && !directory.mkdirs()) {
                    throw IOException("Could not create the share cache directory")
                }
                deleteStaleFiles(directory)
                val target =
                    File(
                        directory,
                        "${sanitizeBaseName(baseName)}_${System.currentTimeMillis()}.${extensionFor(mimeType)}",
                    )
                file.inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output, COPY_BUFFER_SIZE) }
                }
                FileProvider.getUriForFile(context, context.fileProviderAuthority, target)
            }.onFailure { error ->
                Log.e(TAG, "Could not stage the export for sharing", error)
            }.getOrNull()
        }

    fun shareIntent(
        context: Context,
        uri: Uri,
        mimeType: String,
        title: String,
    ): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

    suspend fun deleteTemp(
        context: Context,
        file: File?,
    ) {
        if (file == null) return
        withContext(Dispatchers.IO) {
            if (file.exists() && !file.delete()) {
                Log.w(TAG, "Could not delete the temporary export ${file.name}")
            }
            val directory = tempDirectory(context)
            if (directory.isDirectory && directory.listFiles()?.isEmpty() == true) {
                directory.delete()
            }
        }
    }

    fun tempDirectory(context: Context): File = File(context.cacheDir, TEMP_DIRECTORY)

    private fun deleteStaleFiles(directory: File) {
        val cutoff = System.currentTimeMillis() - SHARE_MAX_AGE_MS
        directory.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }

    private fun deleteStaleTempFiles(directory: File) {
        val cutoff = System.currentTimeMillis() - TEMP_MAX_AGE_MS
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
        return safe.ifEmpty { "edit" }
    }

    private fun extensionFor(mimeType: String): String =
        when (mimeType) {
            VIDEO_MIME_TYPE -> "mp4"
            GIF_MIME_TYPE -> "gif"
            else -> "bin"
        }

    private const val COPY_BUFFER_SIZE = 64 * 1024
    private const val SHARE_MAX_AGE_MS = 24L * 60L * 60L * 1000L
    private const val TEMP_MAX_AGE_MS = 60L * 60L * 1000L
}
