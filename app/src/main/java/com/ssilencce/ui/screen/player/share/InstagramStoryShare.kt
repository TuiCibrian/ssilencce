package com.ssilencce.ui.screen.player.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.ssilencce.BuildConfig
import com.ssilencce.extensions.files.getContentUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.Locale

/**
 * Direct Instagram Stories hand-over for the whole edit.
 *
 * The entry is offered only when the build carries the public Facebook App ID and Instagram
 * resolves [ACTION_ADD_TO_STORY] for image or video. Images are written as 1080x1920 JPEGs and
 * videos are copied to a FileProvider-backed cache folder; both URIs get an explicit read grant,
 * `source_application` and the edit palette colors. Failures return false so the caller can show
 * a toast instead of crashing.
 */
object InstagramStoryShare {
    const val INSTAGRAM_PACKAGE = "com.instagram.android"
    const val ACTION_ADD_TO_STORY = "com.instagram.share.ADD_TO_STORY"

    const val IMAGE_MIME_TYPE = "image/jpeg"
    const val VIDEO_MIME_TYPE = "video/mp4"

    private const val TAG = "InstagramStoryShare"
    private const val CACHE_FOLDER = "instagram_story"
    private const val JPEG_QUALITY = 95
    private const val CACHE_MAX_AGE_MS = 24L * 60L * 60L * 1000L
    private const val IMAGE_QUERY_MIME_TYPE = "image/*"
    private const val VIDEO_QUERY_MIME_TYPE = "video/*"

    /**
     * True when this build has an App ID and Instagram advertises the Stories action for images or
     * videos. Also logs the resolution result in debug builds so the user can report what the
     * device does.
     */
    fun isAvailable(context: Context): Boolean {
        val hasAppId = BuildConfig.FACEBOOK_APP_ID.isNotBlank()
        if (!hasAppId) return false
        val imageResolver = resolve(context, IMAGE_QUERY_MIME_TYPE)
        val videoResolver = resolve(context, VIDEO_QUERY_MIME_TYPE)
        if (BuildConfig.DEBUG) {
            val component =
                (imageResolver ?: videoResolver)?.activityInfo?.let { "${it.packageName}/${it.name}" }
                    ?: "none"
            Log.d(
                TAG,
                "Instagram Stories appId=present, instagram=${packageVersion(context)}, " +
                    "image=${imageResolver != null}, video=${videoResolver != null}, resolver=$component",
            )
        }
        return imageResolver != null || videoResolver != null
    }

    /**
     * Compresses [bitmap] and launches the Stories editor. The bitmap is owned by the caller and
     * is not recycled here.
     */
    suspend fun shareImage(
        context: Context,
        bitmap: Bitmap,
        topColor: Int,
        bottomColor: Int,
    ): Boolean {
        if (!canShare(context, IMAGE_QUERY_MIME_TYPE)) return false
        return try {
            val uri = withContext(Dispatchers.IO) { writeImage(context, bitmap) }
            launchStories(context, uri, IMAGE_MIME_TYPE, topColor, bottomColor)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Log.e(TAG, "Could not share the edit image to Instagram Stories", error)
            false
        }
    }

    /**
     * Copies [file] into the shared cache and launches the Stories editor. The caller still owns
     * and deletes [file].
     */
    suspend fun shareVideo(
        context: Context,
        file: File,
        topColor: Int,
        bottomColor: Int,
    ): Boolean {
        if (!canShare(context, VIDEO_QUERY_MIME_TYPE)) return false
        return try {
            val uri = withContext(Dispatchers.IO) { copyVideo(context, file) }
            launchStories(context, uri, VIDEO_MIME_TYPE, topColor, bottomColor)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Log.e(TAG, "Could not share the edit video to Instagram Stories", error)
            false
        }
    }

    /** Opens the Instagram launcher so the user can pick the gallery export manually. */
    fun openInstagram(context: Context): Boolean {
        return try {
            val intent =
                context.packageManager.getLaunchIntentForPackage(INSTAGRAM_PACKAGE)
                    ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (error: Exception) {
            Log.e(TAG, "Could not open Instagram", error)
            false
        }
    }

    private fun canShare(
        context: Context,
        mimeType: String,
    ): Boolean = BuildConfig.FACEBOOK_APP_ID.isNotBlank() && resolve(context, mimeType) != null

    private fun resolve(
        context: Context,
        mimeType: String,
    ) = runCatching {
        context.packageManager.resolveActivity(
            Intent(ACTION_ADD_TO_STORY).apply {
                setPackage(INSTAGRAM_PACKAGE)
                type = mimeType
            },
            0,
        )
    }.getOrNull()

    private fun launchStories(
        context: Context,
        uri: Uri,
        mimeType: String,
        topColor: Int,
        bottomColor: Int,
    ): Boolean {
        val intent =
            Intent(ACTION_ADD_TO_STORY).apply {
                setPackage(INSTAGRAM_PACKAGE)
                setDataAndType(uri, mimeType)
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra("source_application", BuildConfig.FACEBOOK_APP_ID)
                putExtra("top_background_color", topColor.toStoryColor())
                putExtra("bottom_background_color", bottomColor.toStoryColor())
                clipData = ClipData.newUri(context.contentResolver, "Instagram Story", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.grantUriPermission(INSTAGRAM_PACKAGE, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (BuildConfig.DEBUG) {
            Log.d(
                TAG,
                "Launching Instagram Story: uri=$uri, type=$mimeType, " +
                    "top=${topColor.toStoryColor()}, bottom=${bottomColor.toStoryColor()}",
            )
        }
        context.startActivity(intent)
        return true
    }

    private fun writeImage(
        context: Context,
        bitmap: Bitmap,
    ): Uri {
        val folder = prepareCache(context)
        val file = File(folder, "instagram_story_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)) {
                file.delete()
                throw IOException("Could not compress the Instagram Story image")
            }
        }
        return file.getContentUri(context)
    }

    private fun copyVideo(
        context: Context,
        source: File,
    ): Uri {
        val folder = prepareCache(context)
        val target = File(folder, "instagram_story_${System.currentTimeMillis()}.mp4")
        try {
            source.inputStream().use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output, COPY_BUFFER_SIZE)
                }
            }
        } catch (error: Exception) {
            target.delete()
            throw error
        }
        return target.getContentUri(context)
    }

    private fun prepareCache(context: Context): File {
        val folder = File(context.cacheDir, CACHE_FOLDER)
        if (!folder.isDirectory && !folder.mkdirs()) {
            throw IOException("Could not create the Instagram Story cache folder")
        }
        val cutoff = System.currentTimeMillis() - CACHE_MAX_AGE_MS
        folder.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                file.delete()
            }
        }
        return folder
    }

    private fun Int.toStoryColor(): String = String.format(Locale.ROOT, "#%06X", this and 0xFFFFFF)

    @Suppress("DEPRECATION")
    private fun packageVersion(context: Context): String =
        runCatching {
            context.packageManager.getPackageInfo(INSTAGRAM_PACKAGE, 0).versionName ?: "installed"
        }.getOrNull() ?: "not installed"

    private const val COPY_BUFFER_SIZE = 64 * 1024
}
