/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.download

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.data.local.MetadataReader
import com.ssilencce.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * One library song already owned by the user (run-12 fw2, 4A/5A). Holds the
 * [Song] itself so the review step can read its embedded cover read-only for
 * the 6A cover choice; the file is never modified.
 */
data class OwnedSongRef(
    val song: Song,
) {
    val songId: Long get() = song.id
    val path: String get() = song.data
}

/** Normalized library-index entry, computed once per index build. */
internal data class OwnedIndexEntry(
    val song: Song,
    val titleNorm: String,
    val artistNorm: String,
)

/** Max |duration diff| for an owned match (4A). */
internal const val OWNED_DURATION_TOLERANCE_MS = 3_000L

private val COMBINING_MARKS = Regex("\\p{Mn}+")
private val NON_ALNUM = Regex("[^a-z0-9]+")
private val SPACES = Regex("\\s+")
private val BRACKET_GROUP = Regex("\\(([^)]*)\\)|\\[([^]]*)]")
private val TITLE_FEAT_CUT = Regex("\\s+(feat\\.?|ft\\.?|featuring)\\b.*$")
private val ARTIST_CREDIT_CUT = Regex("\\s+(feat\\.?|ft\\.?|featuring|with)\\b.*$")

/** Suffix keywords (4A): a parenthesized/bracketed group or dash tail starting with one is version decoration. */
private val SUFFIX_KEYWORD_REGEX = Regex("\\b(remaster\\w*|live|radio|version|feat\\.?|featuring|ft\\.?)\\b")
private val SUFFIX_DASH_PREFIXES = listOf("remaster", "live", "radio", "version")

private fun stripDiacritics(raw: String): String = Normalizer.normalize(raw, Normalizer.Form.NFD).replace(COMBINING_MARKS, "")

private fun collapse(raw: String): String =
    raw
        .lowercase(Locale.ROOT)
        .replace(NON_ALNUM, " ")
        .replace(SPACES, " ")
        .trim()

/**
 * 4A title normalization: case/accents/punctuation-insensitive, feat. credits
 * removed, and version suffixes (Remastered, Remaster YYYY, Live, Radio Edit,
 * Version…) stripped whether they sit in parentheses/brackets or after a dash.
 */
internal fun normalizeOwnedTitle(raw: String): String {
    var text = stripDiacritics(raw).lowercase(Locale.ROOT)
    text =
        BRACKET_GROUP.replace(text) { match ->
            val content = (match.groupValues[1].ifBlank { match.groupValues[2] })
            if (SUFFIX_KEYWORD_REGEX.containsMatchIn(content)) " " else " $content "
        }
    // Dash suffixes: cut at the first " - " whose tail starts with a suffix keyword.
    var cut = text.length
    var searchFrom = 0
    while (true) {
        val dash = text.indexOf(" - ", searchFrom)
        if (dash < 0) break
        val tail = text.substring(dash + 3).trimStart()
        if (SUFFIX_DASH_PREFIXES.any { tail.startsWith(it) }) {
            cut = dash
            break
        }
        searchFrom = dash + 3
    }
    text = text.substring(0, cut)
    text = text.replace(TITLE_FEAT_CUT, "")
    return collapse(text)
}

/**
 * 4A primary-artist normalization: case/accents/punctuation-insensitive, the
 * first credited artist only, feat./ft./featuring/with credits stripped.
 */
internal fun normalizeOwnedArtist(raw: String): String {
    var text = stripDiacritics(raw).lowercase(Locale.ROOT)
    text = text.replace(ARTIST_CREDIT_CUT, "")
    val primary =
        text
            .substringBefore('/')
            .substringBefore(',')
            .substringBefore(';')
            .substringBefore('&')
    return collapse(primary)
}

internal fun catalogPrimaryArtist(metadata: DownloadTrackMetadata): String =
    metadata.artists.firstOrNull()?.takeIf { it.isNotBlank() }
        ?: metadata.albumArtist?.takeIf { it.isNotBlank() }
        ?: ""

internal fun libraryPrimaryArtist(song: Song): String {
    val artist = song.artistName.takeIf { it.isNotBlank() && it.lowercase(Locale.ROOT) != "unknown" }
    if (artist != null) return artist
    return song.albumArtistName.orEmpty()
}

/** Builds the bounded (title|artist) index from one library snapshot; IO caller required. */
internal fun buildOwnedIndex(songs: List<Song>): Map<String, List<OwnedIndexEntry>> =
    songs
        .groupBy { song ->
            normalizeOwnedTitle(song.title) + "|" + normalizeOwnedArtist(libraryPrimaryArtist(song))
        }.mapValues { (_, group) ->
            group.map { song ->
                OwnedIndexEntry(
                    song = song,
                    titleNorm = normalizeOwnedTitle(song.title),
                    artistNorm = normalizeOwnedArtist(libraryPrimaryArtist(song)),
                )
            }
        }

/**
 * Finds the library song=this catalog track (4A): normalized title and
 * normalized primary artist equal AND durations known and within ±3 s.
 */
internal fun findOwnedSong(
    metadata: DownloadTrackMetadata,
    index: Map<String, List<OwnedIndexEntry>>,
): OwnedSongRef? {
    val titleNorm = normalizeOwnedTitle(metadata.title)
    if (titleNorm.isBlank()) return null
    val artistNorm = normalizeOwnedArtist(catalogPrimaryArtist(metadata))
    if (artistNorm.isBlank()) return null
    val candidates = index["$titleNorm|$artistNorm"] ?: return null
    if (metadata.durationMs <= 0L) return null
    val match =
        candidates.firstOrNull { entry ->
            entry.song.duration > 0L && abs(entry.song.duration - metadata.durationMs) <= OWNED_DURATION_TOLERANCE_MS
        }
    return match?.let { OwnedSongRef(it.song) }
}

// ---------------------------------------------------------------- cover compare (6A)

private const val MAX_COVER_BYTES = 8 * 1024 * 1024
private const val MAX_EMBEDDED_BYTES = 10 * 1024 * 1024
private const val HASH_GRID = 8
private const val HASH_DIFFER_THRESHOLD = 10

/** Same internal directory the pipeline accepts picked covers from. */
private const val LOCAL_COVERS_DIR_NAME = "download_covers"

/**
 * Compares the owned [song]'s embedded cover against the catalog cover at
 * [catalogCoverUrl] with a bounded average hash (6A). Returns an app-internal
 * bounded JPEG copy of the library cover when they differ (for display and,
 * if the user chooses it, tagging of the new downloads), or null when they
 * match or either cover cannot be read/compared. The library file is only
 * ever read. Runs on IO; never throws.
 */
internal suspend fun compareOwnedCover(
    context: Context,
    song: Song,
    catalogCoverUrl: String?,
): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val embedded = embeddedCoverBytes(song) ?: return@runCatching null
            val catalogUrl = catalogCoverUrl?.takeIf { it.isNotBlank() } ?: return@runCatching null
            val catalogBytes = fetchCatalogCoverBytes(catalogUrl) ?: return@runCatching null
            val embeddedHash = averageHash(decodeBounded(embedded, 256)) ?: return@runCatching null
            val catalogHash = averageHash(decodeBounded(catalogBytes, 256)) ?: return@runCatching null
            if (java.lang.Long.bitCount(embeddedHash xor catalogHash) <= HASH_DIFFER_THRESHOLD) {
                return@runCatching null
            }
            // Differ: materialize a bounded internal JPEG copy of the library
            // cover (read-only w.r.t. the library file) for display/tagging.
            val bitmap = decodeBounded(embedded, 1024) ?: return@runCatching null
            try {
                val dir = File(context.filesDir, LOCAL_COVERS_DIR_NAME).apply { mkdirs() }
                val target = File(dir, "owned-${song.id}-${System.currentTimeMillis()}.jpg")
                val written =
                    FileOutputStream(target).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                if (written && target.length() > 0L) target.absolutePath else null
            } finally {
                bitmap.recycle()
            }
        }.getOrNull()
    }

private fun embeddedCoverBytes(song: Song): ByteArray? =
    runCatching {
        val data = MetadataReader(song.uri, readPictures = true).frontCover()?.data
        data?.takeIf { it.isNotEmpty() && it.size <= MAX_EMBEDDED_BYTES }
    }.getOrNull()

private fun fetchCatalogCoverBytes(url: String): ByteArray? =
    runCatching {
        val connection = (URL(url).openConnection() as? HttpURLConnection) ?: return null
        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(64 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_COVER_BYTES) return null
                    out.write(buffer, 0, read)
                }
                out.toByteArray().takeIf { it.isNotEmpty() }
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

/** Sampled decode bounded to [maxDimension]; the caller recycles non-null results. */
private fun decodeBounded(
    bytes: ByteArray,
    maxDimension: Int,
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
        sample *= 2
    }
    return BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        BitmapFactory.Options().apply { inSampleSize = sample },
    )
}

/** 8x8 average hash of [bitmap] (recycled scaled copy); null when unhashable. */
private fun averageHash(bitmap: Bitmap?): Long? {
    if (bitmap == null) return null
    return try {
        val scaled = Bitmap.createScaledBitmap(bitmap, HASH_GRID, HASH_GRID, true)
        try {
            val luminance = IntArray(HASH_GRID * HASH_GRID)
            var sum = 0L
            for (y in 0 until HASH_GRID) {
                for (x in 0 until HASH_GRID) {
                    val pixel = scaled.getPixel(x, y)
                    val value =
                        ((pixel shr 16 and 0xFF) * 299 + (pixel shr 8 and 0xFF) * 587 + (pixel and 0xFF) * 114) / 1000
                    luminance[y * HASH_GRID + x] = value
                    sum += value
                }
            }
            val mean = sum / (HASH_GRID * HASH_GRID)
            var hash = 0L
            for (value in luminance) {
                hash = (hash shl 1) or (if (value > mean) 1L else 0L)
            }
            hash
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    } finally {
        bitmap.recycle()
    }
}
