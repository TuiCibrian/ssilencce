package com.ssilencce.data.local.edits

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.ssilencce.core.model.edits.ImageEdit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import kotlin.math.roundToInt

/**
 * Filesystem storage for image edits: the last ten drafts as a JSON document under
 * `files/edits/` and the cover/gallery bitmaps they reference under `files/edits/images/`.
 *
 * Keeping the images inside the app directory is what lets a draft reopen identically after
 * the original MediaStore artwork or picked gallery document disappears. All calls are safe to
 * invoke from the main thread; the work always runs on the IO dispatcher.
 */
class ImageEditStore(
    private val context: Context,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }
    private val lock = Any()
    private val editsDirectory = File(context.filesDir, EDITS_DIRECTORY)
    private val imagesDirectory = File(editsDirectory, IMAGES_DIRECTORY)
    private val recentFile = File(editsDirectory, RECENT_FILE)

    suspend fun loadRecent(): List<ImageEdit> =
        withContext(Dispatchers.IO) {
            synchronized(lock) { readRecent() }
        }

    /** Inserts or replaces [edit], keeps the newest [MAX_RECENT] drafts and returns the list. */
    suspend fun saveRecent(edit: ImageEdit): List<ImageEdit> =
        withContext(Dispatchers.IO) {
            synchronized(lock) {
                val current = readRecent()
                val merged = edit.withStoredAssets(current.firstOrNull { it.id == edit.id })
                val updated =
                    (listOf(merged) + current.filterNot { it.id == merged.id })
                        .sortedByDescending { it.updatedAt }
                        .take(MAX_RECENT)
                writeRecent(updated)
                pruneImages(updated)
                updated
            }
        }

    suspend fun deleteRecent(id: String): List<ImageEdit> =
        withContext(Dispatchers.IO) {
            synchronized(lock) {
                val updated = readRecent().filterNot { it.id == id }
                writeRecent(updated)
                deleteImagesFor(id)
                updated
            }
        }

    /** Writes the 512 px cover used by the card header and the draft preview. */
    suspend fun saveCover(
        editId: String,
        bitmap: Bitmap,
    ): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureImagesDirectory()
                val name = "${sanitizeId(editId)}_cover.jpg"
                writeBitmap(File(imagesDirectory, name), bitmap)
                name
            }.onFailure { error ->
                Log.e(TAG, "Could not store the edit cover", error)
            }.getOrNull()
        }

    /**
     * Writes a full-quality cover copy, capped at 2048 px by the caller, so a draft can still
     * export sharply after the original artwork or gallery document disappears.
     */
    suspend fun saveFullCover(
        editId: String,
        bitmap: Bitmap,
    ): String? =
        withContext(Dispatchers.IO) {
            synchronized(lock) {
                runCatching {
                    ensureImagesDirectory()
                    val name = "${sanitizeId(editId)}$FULL_COVER_SUFFIX"
                    val target = File(imagesDirectory, name)
                    val temp = File(imagesDirectory, "$name.tmp")
                    try {
                        writeBitmap(temp, bitmap, FULL_COVER_JPEG_QUALITY)
                        if (target.exists() && !target.delete()) {
                            Log.w(TAG, "Could not replace the full-quality edit cover")
                        }
                        if (!temp.renameTo(target)) {
                            temp.copyTo(target, overwrite = true)
                        }
                    } finally {
                        temp.delete()
                    }
                    name
                }.onFailure { error ->
                    Log.e(TAG, "Could not store the full-quality edit cover", error)
                }.getOrNull()
            }
        }

    /**
     * Copies the picked gallery document into the app directory and returns the stored file name.
     *
     * A final JPEG produced by the shared crop editor in `cacheDir/image_crops` is validated
     * (file location, JPEG markers and bounded dimensions) and copied as-is so the already
     * cropped 1600 px / quality-92 output is not encoded a second time. Any other URI keeps the
     * bounded decode and JPEG 92 re-encode path. Both paths replace the stored file atomically
     * and leave the previous image untouched on failure.
     */
    suspend fun importGalleryImage(
        editId: String,
        uri: Uri,
    ): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureImagesDirectory()
                val name = "${sanitizeId(editId)}_gallery.jpg"
                val target = File(imagesDirectory, name)
                when (val handoff = inspectFinalCrop(uri)) {
                    FinalCropInspection.Invalid -> {
                        throw IOException("The cropped image is not a valid final JPEG")
                    }

                    is FinalCropInspection.Valid -> {
                        copyFinalCrop(handoff.file, target)
                    }

                    FinalCropInspection.NotFinalCrop -> {
                        val bitmap =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                decodeBoundedP(uri)
                            } else {
                                decodeBounded(uri)
                            } ?: throw IOException("Could not decode the picked image")
                        try {
                            writeBitmapAtomically(target, bitmap)
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
                name
            }.onFailure { error ->
                Log.e(TAG, "Could not import the gallery image", error)
            }.getOrNull()
        }

    /** Loads a stored cover/gallery bitmap by the file name saved in the model. */
    suspend fun loadBitmap(name: String?): Bitmap? =
        withContext(Dispatchers.IO) {
            if (name.isNullOrBlank()) return@withContext null
            val file = File(imagesDirectory, name)
            if (!file.isFile) return@withContext null
            runCatching { BitmapFactory.decodeFile(file.absolutePath) }
                .onFailure { error ->
                    Log.e(TAG, "Could not read the edit image $name", error)
                }.getOrNull()
        }

    private fun readRecent(): List<ImageEdit> {
        if (!recentFile.isFile) return emptyList()
        return runCatching {
            json
                .decodeFromString(RecentEdits.serializer(), recentFile.readText())
                .edits
                .filter { it.id.isNotBlank() }
                .sortedByDescending { it.updatedAt }
                .take(MAX_RECENT)
                .map { edit -> edit.withDetectedFullCover() }
        }.onFailure { error ->
            Log.e(TAG, "Could not read recent edits", error)
        }.getOrDefault(emptyList())
    }

    private fun writeRecent(edits: List<ImageEdit>) {
        if (!editsDirectory.isDirectory && !editsDirectory.mkdirs()) {
            throw IOException("Could not create the edits directory")
        }
        val content = json.encodeToString(RecentEdits.serializer(), RecentEdits(edits = edits))
        val temp = File(editsDirectory, "$RECENT_FILE.tmp")
        temp.writeText(content)
        if (recentFile.exists() && !recentFile.delete()) {
            Log.w(TAG, "Could not replace the recent edits document")
        }
        if (!temp.renameTo(recentFile)) {
            recentFile.writeText(content)
            temp.delete()
        }
    }

    private fun pruneImages(edits: List<ImageEdit>) {
        val keep =
            edits
                .flatMap { edit -> listOfNotNull(edit.coverImage, edit.fullCoverImage, edit.backgroundImage) }
                .toSet()
        // A per-draft image can be written before its draft document references it (a background
        // prefetch or a save that races the next document write). Keep it while its draft is still
        // in the list so the next save can attach it instead of deleting a valid file.
        val keepIds = edits.mapTo(HashSet()) { edit -> sanitizeId(edit.id) }
        imagesDirectory.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            val pendingAsset =
                DRAFT_IMAGE_SUFFIXES.any { suffix ->
                    file.name.endsWith(suffix) && file.name.removeSuffix(suffix) in keepIds
                }
            if (file.name !in keep && !pendingAsset) {
                file.delete()
            }
        }
    }

    /**
     * Keeps the per-draft image references of the stored document when a concurrent writer saved a
     * snapshot without them, and re-attaches a full-quality copy that already exists on disk.
     */
    private fun ImageEdit.withStoredAssets(stored: ImageEdit?): ImageEdit {
        val merged =
            copy(
                coverImage = coverImage ?: stored?.coverImage,
                fullCoverImage = fullCoverImage ?: stored?.fullCoverImage,
                backgroundImage = backgroundImage ?: stored?.backgroundImage,
            )
        return merged.withDetectedFullCover()
    }

    private fun ImageEdit.withDetectedFullCover(): ImageEdit {
        if (fullCoverImage != null) return this
        val name = "${sanitizeId(id)}$FULL_COVER_SUFFIX"
        return if (File(imagesDirectory, name).isFile) copy(fullCoverImage = name) else this
    }

    private fun deleteImagesFor(editId: String) {
        val prefix = "${sanitizeId(editId)}_"
        imagesDirectory.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith(prefix)) {
                file.delete()
            }
        }
    }

    private fun ensureImagesDirectory() {
        if (!imagesDirectory.isDirectory && !imagesDirectory.mkdirs()) {
            throw IOException("Could not create the edit images directory")
        }
    }

    private fun writeBitmap(
        file: File,
        bitmap: Bitmap,
        quality: Int = JPEG_QUALITY,
    ) {
        file.outputStream().use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)) {
                throw IOException("Could not compress the edit image")
            }
        }
    }

    private fun writeBitmapAtomically(
        target: File,
        bitmap: Bitmap,
        quality: Int = JPEG_QUALITY,
    ) {
        val temp = File(target.parentFile, "${target.name}.tmp")
        try {
            writeBitmap(temp, bitmap, quality)
            replaceFile(temp, target)
        } finally {
            temp.delete()
        }
    }

    private fun inspectFinalCrop(uri: Uri): FinalCropInspection {
        if (uri.scheme != ContentResolver.SCHEME_FILE) return FinalCropInspection.NotFinalCrop
        val file =
            runCatching { uri.path?.let { path -> File(path).canonicalFile } }.getOrNull()
                ?: return FinalCropInspection.NotFinalCrop
        val cropDir =
            runCatching {
                File(context.applicationContext.cacheDir, CROP_CACHE_SUBDIR).canonicalFile
            }.getOrNull() ?: return FinalCropInspection.NotFinalCrop
        if (file.parentFile != cropDir) return FinalCropInspection.NotFinalCrop
        if (!isValidFinalCrop(file)) return FinalCropInspection.Invalid
        return FinalCropInspection.Valid(file)
    }

    private fun isValidFinalCrop(file: File): Boolean {
        if (!file.isFile || file.length() <= MIN_JPEG_BYTES) return false
        val hasJpegMarkers =
            runCatching {
                RandomAccessFile(file, "r").use { input ->
                    val header = ByteArray(3)
                    if (input.read(header) != header.size) {
                        false
                    } else if (header[0] != JPEG_SOI_0 || header[1] != JPEG_SOI_1 || header[2] != JPEG_MARKER) {
                        false
                    } else {
                        input.seek(file.length() - 2)
                        val trailer = ByteArray(2)
                        input.read(trailer) == trailer.size &&
                            trailer[0] == JPEG_MARKER &&
                            trailer[1] == JPEG_EOI
                    }
                }
            }.getOrDefault(false)
        if (!hasJpegMarkers) return false
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val width = bounds.outWidth
        val height = bounds.outHeight
        return width in 1..MAX_IMAGE_SIZE && height in 1..MAX_IMAGE_SIZE
    }

    private fun copyFinalCrop(
        source: File,
        target: File,
    ) {
        val temp = File(target.parentFile, "${target.name}.tmp")
        try {
            source.copyTo(temp, overwrite = true)
            if (temp.length() <= 0L || temp.length() != source.length()) {
                throw IOException("Could not copy the cropped image")
            }
            replaceFile(temp, target)
        } finally {
            temp.delete()
        }
    }

    private fun replaceFile(
        source: File,
        target: File,
    ) {
        if (source.renameTo(target)) return
        if (target.exists() && !target.delete()) {
            throw IOException("Could not replace the edit image")
        }
        if (!source.renameTo(target)) {
            source.copyTo(target, overwrite = true)
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeBoundedP(uri: Uri): Bitmap? {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val size = info.size
            val largest = maxOf(size.width, size.height)
            if (largest > MAX_IMAGE_SIZE) {
                val scale = MAX_IMAGE_SIZE.toFloat() / largest
                decoder.setTargetSize(
                    (size.width * scale).roundToInt().coerceAtLeast(1),
                    (size.height * scale).roundToInt().coerceAtLeast(1),
                )
            }
        }
    }

    private fun decodeBounded(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds =
            BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return null
        var sample = 1
        while (width / sample > MAX_IMAGE_SIZE || height / sample > MAX_IMAGE_SIZE) {
            sample *= 2
        }
        val options =
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        return resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }

    private fun sanitizeId(id: String): String = id.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "edit" }

    @Serializable
    private data class RecentEdits(
        val version: Int = 1,
        val edits: List<ImageEdit> = emptyList(),
    )

    private sealed interface FinalCropInspection {
        data class Valid(
            val file: File,
        ) : FinalCropInspection

        data object Invalid : FinalCropInspection

        data object NotFinalCrop : FinalCropInspection
    }

    companion object {
        const val MAX_RECENT = 10
        const val MAX_IMAGE_SIZE = 1600
        const val CROP_CACHE_SUBDIR = "image_crops"
        private const val TAG = "ImageEditStore"
        private const val EDITS_DIRECTORY = "edits"
        private const val IMAGES_DIRECTORY = "images"
        private const val RECENT_FILE = "recent.json"
        private const val JPEG_QUALITY = 92
        private const val FULL_COVER_JPEG_QUALITY = 95
        private const val FULL_COVER_SUFFIX = "_cover_full.jpg"
        private const val MIN_JPEG_BYTES = 4L
        private const val JPEG_SOI_0: Byte = 0xFF.toByte()
        private const val JPEG_SOI_1: Byte = 0xD8.toByte()
        private const val JPEG_MARKER: Byte = 0xFF.toByte()
        private const val JPEG_EOI: Byte = 0xD9.toByte()
        private val DRAFT_IMAGE_SUFFIXES = listOf("_cover.jpg", FULL_COVER_SUFFIX, "_gallery.jpg")
    }
}
