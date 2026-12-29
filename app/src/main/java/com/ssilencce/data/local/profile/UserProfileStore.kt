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

package com.ssilencce.data.local.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import com.ssilencce.data.local.room.UserProfileDao
import com.ssilencce.data.local.room.UserProfileEntity
import com.ssilencce.data.model.FavoriteLyricLine
import com.ssilencce.data.model.UserProfile
import com.ssilencce.util.backup.UserProfileBackupEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Owns the single local profile. Identity and the pinned lyric line live in Room; the avatar is a
 * cropped, compressed internal JPEG so image bytes never enter the database.
 */
class UserProfileStore(
    context: Context,
    private val dao: UserProfileDao,
) {
    private val appContext = context.applicationContext
    private val profileDirectory = File(appContext.filesDir, PROFILE_DIRECTORY)
    private val lyricJson =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    val avatarFile: File
        get() = File(profileDirectory, AVATAR_FILE)

    private val favoriteLyricsFile: File
        get() = File(profileDirectory, FAVORITE_LYRICS_FILE)

    suspend fun profile(): UserProfile = withContext(Dispatchers.IO) { loadProfile() }

    suspend fun saveIdentity(
        username: String,
        bio: String,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val cleanUsername = username.trim().take(MAX_USERNAME_CHARS)
            val cleanBio = bio.trim().take(MAX_BIO_CHARS)
            val existing = dao.profile()
            if (existing == null && cleanUsername.isEmpty() && cleanBio.isEmpty() && !avatarFile.isFile) {
                return@withContext true
            }
            val now = System.currentTimeMillis()
            dao.upsert(
                UserProfileEntity(
                    username = cleanUsername,
                    bio = cleanBio,
                    favoriteLyric = existing?.favoriteLyric,
                    favoriteLyricTitle = existing?.favoriteLyricTitle,
                    favoriteLyricArtist = existing?.favoriteLyricArtist,
                    avatarUpdatedAt = existing?.avatarUpdatedAt ?: 0L,
                    updatedAt = now,
                ),
            )
            true
        }

    suspend fun saveAvatar(uri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            val avatarBytes =
                try {
                    createAvatarBytes(uri)
                } catch (error: Exception) {
                    Log.e(TAG, "Could not process the selected profile image", error)
                    null
                } ?: return@withContext false
            val target = avatarFile
            try {
                ensureProfileDirectory()
                val temporary = File(profileDirectory, TEMP_AVATAR_FILE)
                temporary.writeBytes(avatarBytes)
                Files.move(
                    temporary.toPath(),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (error: Exception) {
                Log.e(TAG, "Could not store the profile image", error)
                return@withContext false
            }
            Log.d(TAG, "Stored the profile image (${avatarBytes.size} bytes)")
            touchAvatar()
            true
        }

    suspend fun removeAvatar(): Boolean =
        withContext(Dispatchers.IO) {
            val deleted = !avatarFile.exists() || avatarFile.delete()
            if (deleted) {
                touchAvatar(timestamp = 0L)
            }
            deleted
        }

    /**
     * Adds a pinned lyric line. Up to [FavoriteLyricLine.MAX_LINES] lines rotate on the profile;
     * a repeated line moves to the front. The first line is mirrored into the single profile
     * column so older builds and the backup entry keep seeing a favorite line.
     */
    suspend fun saveFavoriteLyric(
        line: String,
        songTitle: String?,
        artistName: String?,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val cleanLine = sanitizeLyricLine(line) ?: return@withContext false
            val entry =
                FavoriteLyricLine(
                    line = cleanLine,
                    title = sanitizeLyricSource(songTitle),
                    artist = sanitizeLyricSource(artistName),
                )
            updateFavoriteLyrics { current -> listOf(entry) + current.filterNot { it.line == cleanLine } }
                .firstOrNull()
                ?.line == cleanLine
        }

    /** Pinned lines in display order; the first one mirrors the Room column. */
    suspend fun favoriteLyrics(): List<FavoriteLyricLine> = withContext(Dispatchers.IO) { loadFavoriteLyrics() }

    suspend fun removeFavoriteLyric(line: String): List<FavoriteLyricLine> =
        withContext(Dispatchers.IO) {
            updateFavoriteLyrics { current -> current.filterNot { it.line == line } }
        }

    suspend fun moveFavoriteLyric(
        fromIndex: Int,
        toIndex: Int,
    ): List<FavoriteLyricLine> =
        withContext(Dispatchers.IO) {
            updateFavoriteLyrics { current ->
                if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) {
                    current
                } else {
                    current.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
                }
            }
        }

    private suspend fun updateFavoriteLyrics(transform: (List<FavoriteLyricLine>) -> List<FavoriteLyricLine>): List<FavoriteLyricLine> {
        val current = loadFavoriteLyrics()
        val updated = normalizeFavoriteLyrics(transform(current))
        if (updated == current) return current
        return if (persistFavoriteLyrics(updated) && writeFavoriteLyricColumn(updated)) updated else current
    }

    private suspend fun loadFavoriteLyrics(): List<FavoriteLyricLine> {
        val entity = dao.profile()
        val stored = readFavoriteLyricsFile()
        val merged = mutableListOf<FavoriteLyricLine>()
        val pinned = entity?.favoriteLyric?.takeIf { it.isNotBlank() }
        if (pinned != null) {
            merged += FavoriteLyricLine(pinned, entity.favoriteLyricTitle, entity.favoriteLyricArtist)
        }
        stored.forEach { line ->
            if (merged.none { it.line == line.line }) merged += line
        }
        return normalizeFavoriteLyrics(merged)
    }

    private fun readFavoriteLyricsFile(): List<FavoriteLyricLine> =
        runCatching {
            val file = favoriteLyricsFile
            if (!file.isFile) return@runCatching emptyList()
            lyricJson.decodeFromString<List<FavoriteLyricLine>>(file.readText())
        }.onFailure { error ->
            Log.e(TAG, "Could not read the favorite lyric lines", error)
        }.getOrDefault(emptyList())

    private fun persistFavoriteLyrics(lines: List<FavoriteLyricLine>): Boolean =
        try {
            val file = favoriteLyricsFile
            if (lines.isEmpty()) {
                if (file.exists() && !file.delete()) {
                    throw IOException("Could not delete the favorite lyric lines")
                }
                true
            } else {
                ensureProfileDirectory()
                val temporary = File(profileDirectory, TEMP_FAVORITE_LYRICS_FILE)
                temporary.writeText(lyricJson.encodeToString(lines))
                Files.move(
                    temporary.toPath(),
                    file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
                true
            }
        } catch (error: Exception) {
            Log.e(TAG, "Could not store the favorite lyric lines", error)
            false
        }

    private suspend fun writeFavoriteLyricColumn(lines: List<FavoriteLyricLine>): Boolean {
        val first = lines.firstOrNull()
        val now = System.currentTimeMillis()
        return try {
            val existing = dao.profile()
            if (existing == null) {
                if (first == null) return true
                dao.upsert(
                    UserProfileEntity(
                        username = "",
                        bio = "",
                        favoriteLyric = first.line,
                        favoriteLyricTitle = first.title,
                        favoriteLyricArtist = first.artist,
                        avatarUpdatedAt = 0L,
                        updatedAt = now,
                    ),
                )
            } else {
                dao.updateFavoriteLyric(
                    line = first?.line,
                    title = first?.title,
                    artist = first?.artist,
                    updatedAt = now,
                )
            }
            true
        } catch (error: Exception) {
            Log.e(TAG, "Could not mirror the favorite lyric line", error)
            false
        }
    }

    private fun normalizeFavoriteLyrics(lines: List<FavoriteLyricLine>): List<FavoriteLyricLine> =
        lines
            .mapNotNull { line ->
                val cleanLine = sanitizeLyricLine(line.line) ?: return@mapNotNull null
                FavoriteLyricLine(
                    line = cleanLine,
                    title = sanitizeLyricSource(line.title),
                    artist = sanitizeLyricSource(line.artist),
                )
            }.distinctBy { it.line }
            .take(FavoriteLyricLine.MAX_LINES)

    private fun sanitizeLyricLine(line: String): String? = line.trim().take(MAX_FAVORITE_LYRIC_CHARS).takeIf { it.isNotEmpty() }

    private fun sanitizeLyricSource(value: String?): String? = value?.trim()?.take(MAX_LYRIC_SOURCE_CHARS)?.takeIf { it.isNotEmpty() }

    suspend fun restoreProfile(entry: UserProfileBackupEntry): Boolean =
        withContext(Dispatchers.IO) {
            val username = entry.username.trim().take(MAX_USERNAME_CHARS)
            val bio = entry.bio.trim().take(MAX_BIO_CHARS)
            val lyrics = restoredFavoriteLyrics(entry)
            if (username.isEmpty() && bio.isEmpty() && lyrics.isEmpty() && entry.avatarUpdatedAt <= 0L) {
                return@withContext false
            }
            if (!persistFavoriteLyrics(lyrics)) return@withContext false
            val now = System.currentTimeMillis()
            val firstLyric = lyrics.firstOrNull()
            dao.upsert(
                UserProfileEntity(
                    username = username,
                    bio = bio,
                    favoriteLyric = firstLyric?.line,
                    favoriteLyricTitle = firstLyric?.title,
                    favoriteLyricArtist = firstLyric?.artist,
                    avatarUpdatedAt = entry.avatarUpdatedAt.takeIf { it > 0L && avatarFile.isFile } ?: 0L,
                    updatedAt = now,
                ),
            )
            true
        }

    /**
     * Prefers the full list of a newer backup and falls back to the single pinned columns of an
     * older one. Entries keep the same per-line and per-source caps as the live profile.
     */
    private fun restoredFavoriteLyrics(entry: UserProfileBackupEntry): List<FavoriteLyricLine> {
        val fromList = entry.favoriteLyrics
        val fallback =
            entry.favoriteLyric
                ?.takeIf { it.isNotBlank() }
                ?.let { line -> FavoriteLyricLine(line, entry.favoriteLyricTitle, entry.favoriteLyricArtist) }
        val candidates = if (fromList.isNotEmpty()) fromList else listOfNotNull(fallback)
        return normalizeFavoriteLyrics(candidates)
    }

    /**
     * Restores the avatar entry with the same bounds as a user-picked image. The temporary file is
     * only promoted after its size and decode bounds are validated, so a bad archive entry never
     * replaces a working avatar.
     */
    suspend fun restoreAvatar(stream: InputStream): Boolean =
        withContext(Dispatchers.IO) {
            val temporary = File(profileDirectory, RESTORE_TEMP_AVATAR_FILE)
            try {
                ensureProfileDirectory()
                temporary.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        val read = stream.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_BACKUP_AVATAR_BYTES) {
                            throw IOException("Profile avatar entry exceeds its size limit")
                        }
                        output.write(buffer, 0, read)
                    }
                }
                if (temporary.length() == 0L || !isValidAvatar(temporary)) {
                    temporary.delete()
                    return@withContext false
                }
                Files.move(
                    temporary.toPath(),
                    avatarFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
                touchAvatar()
                true
            } catch (error: Exception) {
                temporary.delete()
                Log.e(TAG, "Could not restore the profile image", error)
                false
            }
        }

    private suspend fun loadProfile(): UserProfile {
        val entity = dao.profile()
        val hasAvatar = avatarFile.isFile
        return UserProfile(
            username = entity?.username.orEmpty(),
            bio = entity?.bio.orEmpty(),
            avatarPath = if (hasAvatar) avatarFile.absolutePath else null,
            avatarUpdatedAt = if (hasAvatar) entity?.avatarUpdatedAt ?: 0L else 0L,
            favoriteLyric = entity?.favoriteLyric?.takeIf { it.isNotBlank() },
            favoriteLyricTitle = entity?.favoriteLyricTitle,
            favoriteLyricArtist = entity?.favoriteLyricArtist,
        )
    }

    private suspend fun touchAvatar(timestamp: Long = System.currentTimeMillis()) {
        val now = System.currentTimeMillis()
        if (dao.profile() == null) {
            dao.upsert(
                UserProfileEntity(
                    username = "",
                    bio = "",
                    favoriteLyric = null,
                    favoriteLyricTitle = null,
                    favoriteLyricArtist = null,
                    avatarUpdatedAt = timestamp,
                    updatedAt = now,
                ),
            )
        } else {
            dao.updateAvatarTimestamp(avatarUpdatedAt = timestamp, updatedAt = now)
        }
    }

    private fun ensureProfileDirectory() {
        if (!profileDirectory.isDirectory && !profileDirectory.mkdirs()) {
            throw IOException("Could not create the profile directory")
        }
    }

    private fun isValidAvatar(file: File): Boolean {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        return options.outWidth in 1..MAX_AVATAR_DIMENSION &&
            options.outHeight in 1..MAX_AVATAR_DIMENSION
    }

    private fun createAvatarBytes(uri: Uri): ByteArray? {
        val mimeType = runCatching { appContext.contentResolver.getType(uri) }.getOrNull()
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream =
            appContext.contentResolver.openInputStream(uri) ?: return null.also {
                Log.w(TAG, "Avatar source returned no input stream (mime=$mimeType)")
            }
        boundsStream.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            Log.w(TAG, "Avatar bounds are invalid (${bounds.outWidth}x${bounds.outHeight}, mime=$mimeType)")
            return null
        }
        Log.d(TAG, "Avatar source bounds ${bounds.outWidth}x${bounds.outHeight} (mime=$mimeType)")

        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_DECODE_DIMENSION) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decodeStream =
            appContext.contentResolver.openInputStream(uri) ?: return null.also {
                Log.w(TAG, "Avatar source could not be reopened for decoding (mime=$mimeType)")
            }
        val decoded =
            decodeStream.use { input ->
                BitmapFactory.decodeStream(input, null, options)
            }
        if (decoded == null) {
            Log.w(
                TAG,
                "Avatar decode returned null (${bounds.outWidth}x${bounds.outHeight}, sample=$sampleSize, mime=$mimeType)",
            )
            return null
        }

        val rotation = readExifRotation(uri)
        val oriented =
            if (rotation == 0) {
                decoded
            } else {
                Bitmap
                    .createBitmap(
                        decoded,
                        0,
                        0,
                        decoded.width,
                        decoded.height,
                        Matrix().apply { postRotate(rotation.toFloat()) },
                        true,
                    ).also { rotated ->
                        if (rotated !== decoded) decoded.recycle()
                    }
            }

        val side = minOf(oriented.width, oriented.height)
        if (side <= 0) {
            oriented.recycle()
            return null
        }
        val left = (oriented.width - side) / 2
        val top = (oriented.height - side) / 2
        var square = Bitmap.createBitmap(oriented, left, top, side, side)
        if (square !== oriented) oriented.recycle()
        if (square.width > MAX_AVATAR_DIMENSION) {
            val scaled = Bitmap.createScaledBitmap(square, MAX_AVATAR_DIMENSION, MAX_AVATAR_DIMENSION, true)
            if (scaled !== square) square.recycle()
            square = scaled
        }

        val bytes = compressAvatar(square)
        if (bytes == null) {
            Log.w(TAG, "Avatar compression stayed above the ${MAX_AVATAR_BYTES}-byte cap")
        }
        square.recycle()
        return bytes
    }

    private fun compressAvatar(bitmap: Bitmap): ByteArray? {
        for (quality in intArrayOf(90, 75, 60)) {
            val bytes = bitmap.toJpeg(quality)
            if (bytes.size <= MAX_AVATAR_BYTES) return bytes
        }
        val smaller = Bitmap.createScaledBitmap(bitmap, SMALL_AVATAR_DIMENSION, SMALL_AVATAR_DIMENSION, true)
        val bytes =
            try {
                for (quality in intArrayOf(80, 65)) {
                    val compressed = smaller.toJpeg(quality)
                    if (compressed.size <= MAX_AVATAR_BYTES) return compressed
                }
                null
            } finally {
                if (smaller !== bitmap) smaller.recycle()
            }
        return bytes
    }

    private fun Bitmap.toJpeg(quality: Int): ByteArray =
        ByteArrayOutputStream().use { output ->
            compress(Bitmap.CompressFormat.JPEG, quality, output)
            output.toByteArray()
        }

    private fun readExifRotation(uri: Uri): Int =
        try {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                when (
                    ExifInterface(input).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Exception) {
            0
        }

    companion object {
        const val MAX_USERNAME_CHARS = 64
        const val MAX_BIO_CHARS = 500
        const val MAX_FAVORITE_LYRIC_CHARS = 600
        const val MAX_LYRIC_SOURCE_CHARS = 200
        const val MAX_AVATAR_BYTES = 300 * 1024
        const val MAX_BACKUP_AVATAR_BYTES = 2L * 1024 * 1024
        private const val MAX_AVATAR_DIMENSION = 512
        private const val SMALL_AVATAR_DIMENSION = 384
        private const val MAX_DECODE_DIMENSION = 1600
        private const val PROFILE_DIRECTORY = "profile"
        private const val AVATAR_FILE = "avatar.jpg"
        private const val TEMP_AVATAR_FILE = "avatar.tmp"
        private const val RESTORE_TEMP_AVATAR_FILE = "avatar.restore"
        private const val FAVORITE_LYRICS_FILE = "favorite_lyrics.json"
        private const val TEMP_FAVORITE_LYRICS_FILE = "favorite_lyrics.tmp"
        private const val TAG = "UserProfileStore"
    }
}
