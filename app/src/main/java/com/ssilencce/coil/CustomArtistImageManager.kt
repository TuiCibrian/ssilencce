package com.ssilencce.coil

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.MediaStore.Audio.Artists
import android.util.Log
import androidx.core.content.edit
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import com.ssilencce.coil.model.ArtistImage
import com.ssilencce.data.model.Artist
import com.ssilencce.extensions.resources.toJPG
import com.ssilencce.extensions.utilities.sanitize
import com.ssilencce.util.FileUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.Locale

class CustomArtistImageManager(
    private val context: Context,
) {
    private val contentResolver get() = context.contentResolver
    private val prefsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            nameIndex = null
        }
    private val imagesPreferences by lazy {
        context.getSharedPreferences(IMAGES_PREFERENCES, Context.MODE_PRIVATE).also {
            it.registerOnSharedPreferenceChangeListener(prefsListener)
        }
    }
    private val signaturesPreferences by lazy {
        context.getSharedPreferences(SIGNATURES_PREFERENCES, Context.MODE_PRIVATE)
    }

    private val indexLock = Any()

    @Volatile
    private var nameIndex: Map<String, List<String>>? = null

    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val changes: SharedFlow<Unit> = _changes.asSharedFlow()

    @Volatile
    var revision: Long = 0L
        private set

    // shared prefs saves us many IO operations
    fun hasCustomImage(image: ArtistImage) = hasCustomImage(image.id, image.name)

    fun hasCustomImage(
        artistId: Long,
        artistName: String,
    ): Boolean = resolveExistingFileName(artistId, artistName) != null

    fun getSignature(image: ArtistImage): String {
        val key = signatureKey(image.name)
        val preferences = signaturesPreferences
        val value =
            if (preferences.contains(key)) {
                preferences.getLong(key, 0L)
            } else {
                // Legacy signature saved under the raw artist name.
                preferences.getLong(image.name, 0L)
            }
        return value.toString()
    }

    fun getCustomImageFile(image: ArtistImage) = getCustomImageFile(image.id, image.name)

    fun getCustomImageFile(artist: Artist) = getCustomImageFile(artist.id, artist.name)

    private fun getCustomImageFile(
        artistId: Long,
        artistName: String,
    ): File? =
        FileUtil.customArtistImagesDirectory()?.let { dir ->
            val fileName = resolveExistingFileName(artistId, artistName) ?: getFileName(artistId, artistName)
            File(dir, fileName)
        }

    suspend fun setCustomImage(
        artist: Artist,
        uri: Uri,
    ): Boolean = setCustomImage(artist.id, artist.name, uri)

    suspend fun setCustomImage(
        artistId: Long,
        artistName: String,
        uri: Uri,
    ): Boolean =
        try {
            val result =
                SingletonImageLoader
                    .get(context)
                    .execute(
                        ImageRequest
                            .Builder(context)
                            .data(uri)
                            .memoryCachePolicy(CachePolicy.DISABLED)
                            .size(2048)
                            .build(),
                    )
            if (result !is SuccessResult) {
                false
            } else {
                withContext(Dispatchers.IO) {
                    val imageFile = getOrCreateCustomImageFile(artistId, artistName)
                    if (imageFile == null) {
                        false
                    } else {
                        val imageCreated =
                            try {
                                imageFile
                                    .outputStream()
                                    .buffered()
                                    .use { stream ->
                                        result.image.toBitmap().toJPG(100, stream)
                                    }
                            } catch (t: Throwable) {
                                Log.e(TAG, "Cannot write artist image", t)
                                false
                            }
                        if (imageCreated) {
                            markCustomImage(artistId, artistName, imageFile.name)
                        } else {
                            imageFile.deleteQuietly()
                        }
                        imageCreated
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Cannot set artist image", t)
            false
        }

    suspend fun removeCustomImage(artist: Artist): Boolean = removeCustomImage(artist.id, artist.name)

    suspend fun removeCustomImage(
        artistId: Long,
        artistName: String,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val fileNames = matchingFileNames(artistId, artistName)
            if (fileNames.isEmpty()) {
                return@withContext false
            }
            var removed = fileNames.any { imagesPreferences.getBoolean(it, false) }
            imagesPreferences.edit(true) {
                fileNames.forEach { remove(it) }
            }
            FileUtil.customArtistImagesDirectory()?.let { dir ->
                fileNames.forEach { fileName ->
                    val file = File(dir, fileName)
                    if (file.exists() && file.deleteQuietly()) {
                        removed = true
                    }
                }
            }
            if (!removed) {
                invalidateIndex()
                return@withContext false
            }
            bumpSignature(artistName)
            invalidateIndex()
            notifyContentChanged()
            emitChange()
            true
        }

    /**
     * Called after restoring Artist images from a backup. Bumps signatures for every known
     * custom image so Coil requests use fresh keys for the restored files.
     */
    fun onArtistImagesRestored() {
        val keys = mutableSetOf<String>()
        imagesPreferences.all.forEach { (fileName, value) ->
            if (value == true) {
                fileNameSuffixKey(fileName)?.let { keys.add(it) }
            }
        }
        keys.addAll(signaturesPreferences.all.keys)
        if (keys.isNotEmpty()) {
            val base =
                maxOf(
                    System.currentTimeMillis(),
                    (
                        signaturesPreferences.all.values
                            .filterIsInstance<Long>()
                            .maxOrNull() ?: 0L
                    ) + 1L,
                )
            signaturesPreferences.edit(true) {
                keys.forEachIndexed { index, key -> putLong(key, base + index) }
            }
        }
        invalidateIndex()
        notifyContentChanged()
        emitChange()
    }

    private fun getOrCreateCustomImageFile(
        artistId: Long,
        artistName: String,
    ): File? {
        val dir = FileUtil.customArtistImagesDirectory() ?: return null
        val fileName = resolveExistingFileName(artistId, artistName) ?: getFileName(artistId, artistName)
        return File(dir, fileName)
    }

    private fun markCustomImage(
        artistId: Long,
        artistName: String,
        fileName: String,
    ) {
        val otherFileNames = matchingFileNames(artistId, artistName).filter { it != fileName }
        imagesPreferences.edit(true) {
            otherFileNames.forEach { remove(it) }
            putBoolean(fileName, true)
        }
        FileUtil.customArtistImagesDirectory()?.let { dir ->
            otherFileNames.forEach { other -> File(dir, other).deleteQuietly() }
        }
        bumpSignature(artistName)
        invalidateIndex()
        notifyContentChanged()
        emitChange()
    }

    private fun resolveExistingFileName(
        artistId: Long,
        artistName: String,
    ): String? {
        val exactName = getFileName(artistId, artistName)
        if (imagesPreferences.getBoolean(exactName, false)) {
            return exactName
        }
        return indexedFileNames(artistName).firstOrNull()
    }

    private fun matchingFileNames(
        artistId: Long,
        artistName: String,
    ): List<String> {
        val result = LinkedHashSet<String>()
        val exactName = getFileName(artistId, artistName)
        if (imagesPreferences.getBoolean(exactName, false)) {
            result.add(exactName)
        }
        result.addAll(indexedFileNames(artistName))
        return result.toList()
    }

    private fun indexedFileNames(artistName: String): List<String> = imageIndex()[displaySuffixKey(artistName)].orEmpty()

    private fun imageIndex(): Map<String, List<String>> {
        nameIndex?.let { return it }
        synchronized(indexLock) {
            nameIndex?.let { return it }
            val index = HashMap<String, MutableList<String>>()
            imagesPreferences.all.forEach { (fileName, value) ->
                if (value == true) {
                    fileNameSuffixKey(fileName)?.let { key ->
                        index.getOrPut(key) { mutableListOf() }.add(fileName)
                    }
                }
            }
            return index.also { nameIndex = it }
        }
    }

    private fun invalidateIndex() {
        nameIndex = null
    }

    private fun bumpSignature(artistName: String) {
        val key = signatureKey(artistName)
        val next = maxOf(System.currentTimeMillis(), signaturesPreferences.getLong(key, 0L) + 1L)
        signaturesPreferences.edit(true) {
            putLong(key, next)
        }
    }

    private fun notifyContentChanged() {
        // trigger media store changed to force artist image reload
        contentResolver.notifyChange(Artists.EXTERNAL_CONTENT_URI, null)
    }

    private fun emitChange() {
        revision++
        _changes.tryEmit(Unit)
    }

    private fun signatureKey(artistName: String): String = displaySuffixKey(artistName)

    private fun displaySuffixKey(artistName: String): String = normalizedBaseKey(artistName.sanitize()) + IMAGE_SUFFIX

    private fun fileNameSuffixKey(fileName: String): String? {
        val separator = fileName.indexOf('#', 1)
        if (separator < 0) return null
        val suffix = fileName.substring(separator + 1)
        val base = if (suffix.endsWith(IMAGE_SUFFIX, ignoreCase = true)) suffix.dropLast(IMAGE_SUFFIX.length) else suffix
        return normalizedBaseKey(base) + IMAGE_SUFFIX
    }

    private fun normalizedBaseKey(base: String): String = base.replace(WHITESPACE_REGEX, " ").trim().lowercase(Locale.ROOT)

    private fun getFileName(
        artistId: Long,
        artistName: String,
    ): String = String.format(Locale.US, "#%d#%s.jpeg", artistId, artistName).sanitize()

    private fun File.deleteQuietly() =
        try {
            this.delete()
        } catch (e: IOException) {
            Log.e(TAG, "Unable to delete file $this", e)
            false
        }

    companion object {
        const val IMAGES_PREFERENCES = "custom_artist_images"
        const val SIGNATURES_PREFERENCES = "artist_signatures"
        private const val TAG = "CustomArtistImageManager"
        private const val IMAGE_SUFFIX = ".jpeg"
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}
