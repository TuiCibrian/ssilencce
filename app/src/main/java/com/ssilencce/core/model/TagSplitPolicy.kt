/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.core.model

import androidx.annotation.StringRes
import com.ssilencce.R
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Tag fields whose values can be split into several library entries.
 */
enum class TagSplitField(
    val preferenceKey: String,
) {
    Artist("tag_split_artist"),
    AlbumArtist("tag_split_album_artist"),
    Composer("tag_split_composer"),
    Genre("tag_split_genre"),
}

/**
 * Built-in separators offered in the settings screen. The preference stores symbolic values so
 * the actual token can evolve without breaking saved settings.
 */
enum class TagSplitSeparator(
    val preferenceValue: String,
    val token: String,
    @StringRes val labelRes: Int,
) {
    Semicolon("semicolon", ";", R.string.tag_split_separator_semicolon),
    Slash("slash", "/", R.string.tag_split_separator_slash),
    Comma("comma", ",", R.string.tag_split_separator_comma),
    Ampersand("ampersand", "&", R.string.tag_split_separator_ampersand),
    Featuring("featuring", " feat. ", R.string.tag_split_separator_featuring),
}

/**
 * Snapshot of the user selection so a repository operation reads the preferences only once.
 */
data class TagSplitSettings(
    val enabledFields: Set<TagSplitField>,
    val separators: List<String>,
) {
    fun isEnabled(field: TagSplitField): Boolean = field in enabledFields
}

sealed interface TagSplitSeparatorAddResult {
    data class Added(
        val separators: List<String>,
    ) : TagSplitSeparatorAddResult

    data object Blank : TagSplitSeparatorAddResult

    data object TooLong : TagSplitSeparatorAddResult

    data object Duplicate : TagSplitSeparatorAddResult

    data object Full : TagSplitSeparatorAddResult
}

/**
 * Splits raw tag strings into their individual values and keeps the derived name/id mapping used
 * by library entries that no longer correspond to a MediaStore row.
 *
 * Splitting is only performed with the separators provided by [TagSplitSettings]; callers decide
 * whether the field is enabled. Results are cached per raw value and separator set to avoid
 * re-tokenizing the same tag for every library refresh.
 */
object TagSplitPolicy {
    const val MAX_CUSTOM_SEPARATOR_LENGTH = 20
    const val MAX_CUSTOM_SEPARATOR_COUNT = 20
    const val DEFAULT_SEPARATOR_PREFERENCE = "semicolon"

    private const val MAX_SPLIT_CACHE_ENTRIES = 20_000
    private const val MAX_SPLIT_NAME_ENTRIES = 8_192
    private const val ARTIST_ID_OFFSET = 30_000_000_000L
    private const val GENRE_ID_OFFSET = 40_000_000_000L
    private const val SYNTHETIC_ID_RANGE = 0x1_0000_0000L

    private val whitespace = Regex("\\s+")
    private val splitCache = ConcurrentHashMap<String, List<String>>()
    private val splitArtistNames = ConcurrentHashMap<Long, String>()
    private val splitGenreNames = ConcurrentHashMap<Long, String>()

    @Volatile
    private var cacheSignature: String? = null

    fun normalizeName(value: String?): String? = value?.trim()?.replace(whitespace, " ")?.takeIf { it.isNotEmpty() }

    fun key(value: String?): String? = normalizeName(value)?.lowercase(Locale.ROOT)

    /**
     * Returns the distinct non-empty values contained in [value]. A value without any of the
     * separators is returned unchanged (normalized) so callers can use the result uniformly.
     */
    fun split(
        value: String?,
        settings: TagSplitSettings,
    ): List<String> = split(value, settings.separators)

    fun split(
        value: String?,
        separators: List<String>,
    ): List<String> {
        val normalizedValue = normalizeName(value) ?: return emptyList()
        val activeSeparators = separators.filter { it.isNotEmpty() }.distinct()
        if (activeSeparators.isEmpty()) return listOf(normalizedValue)

        val signature = activeSeparators.joinToString("\u0000")
        if (cacheSignature != signature) {
            splitCache.clear()
            cacheSignature = signature
        }
        val cacheKey = "$signature\u0001$normalizedValue"
        splitCache[cacheKey]?.let { return it }

        var parts = listOf(normalizedValue)
        activeSeparators
            .sortedByDescending { it.length }
            .forEach { separator ->
                parts = parts.flatMap { part -> part.split(separator, ignoreCase = true) }
            }
        val result =
            parts
                .mapNotNull { normalizeName(it) }
                .distinctBy { it.lowercase(Locale.ROOT) }
        if (splitCache.size >= MAX_SPLIT_CACHE_ENTRIES) {
            splitCache.clear()
        }
        splitCache[cacheKey] = result
        return result
    }

    /**
     * Joins the split values of [value] with ", " for single-line display (rows, now playing,
     * notifications). Display-only: the stored tag value is never rewritten from this. Callers
     * gate on the relevant [TagSplitField] being enabled.
     */
    fun joinedForDisplay(
        value: String?,
        settings: TagSplitSettings,
    ): String {
        val normalized = normalizeName(value) ?: return ""
        return split(normalized, settings).joinToString(", ")
    }

    /**
     * Joins [values] with the first configured separator for writing a single tag value
     * (e.g. downloads). The semicolon token is written as "; " (the library-wide separator);
     * when no separator is configured the default is likewise "; ".
     */
    fun joinForWriting(
        values: Collection<String>,
        settings: TagSplitSettings,
    ): String {
        val distinct =
            values
                .mapNotNull { normalizeName(it) }
                .distinctBy { it.lowercase(Locale.ROOT) }
        if (distinct.isEmpty()) return ""
        val separator = settings.separators.firstOrNull { it.isNotEmpty() } ?: ";"
        val writeSeparator = if (separator == ";") "; " else separator
        return distinct.joinToString(writeSeparator)
    }

    fun sanitizeCustomSeparators(values: Iterable<String>): List<String> {
        val result = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        for (raw in values) {
            val separator = normalizeName(raw) ?: continue
            if (separator.length > MAX_CUSTOM_SEPARATOR_LENGTH) continue
            if (seen.add(separator.lowercase(Locale.ROOT))) {
                result += separator
                if (result.size == MAX_CUSTOM_SEPARATOR_COUNT) break
            }
        }
        return result
    }

    fun addCustomSeparator(
        existing: Collection<String>,
        raw: String,
    ): TagSplitSeparatorAddResult {
        val separator = normalizeName(raw) ?: return TagSplitSeparatorAddResult.Blank
        if (separator.length > MAX_CUSTOM_SEPARATOR_LENGTH) return TagSplitSeparatorAddResult.TooLong
        val current = sanitizeCustomSeparators(existing)
        if (current.any { it.equals(separator, ignoreCase = true) }) {
            return TagSplitSeparatorAddResult.Duplicate
        }
        if (current.size >= MAX_CUSTOM_SEPARATOR_COUNT) return TagSplitSeparatorAddResult.Full
        return TagSplitSeparatorAddResult.Added(current + separator)
    }

    fun removeCustomSeparator(
        existing: Collection<String>,
        separator: String,
    ): List<String> = sanitizeCustomSeparators(existing).filterNot { it.equals(separator, ignoreCase = true) }

    fun artistIdForName(name: String): Long = syntheticId(ARTIST_ID_OFFSET, name)

    fun genreIdForName(name: String): Long = syntheticId(GENRE_ID_OFFSET, name)

    fun isSplitArtistId(id: Long): Boolean = id in ARTIST_ID_OFFSET until (ARTIST_ID_OFFSET + SYNTHETIC_ID_RANGE)

    fun isSplitGenreId(id: Long): Boolean = id in GENRE_ID_OFFSET until (GENRE_ID_OFFSET + SYNTHETIC_ID_RANGE)

    fun rememberSplitArtist(
        id: Long,
        name: String,
    ) {
        val normalized = normalizeName(name) ?: return
        if (splitArtistNames.size >= MAX_SPLIT_NAME_ENTRIES && !splitArtistNames.containsKey(id)) {
            splitArtistNames.clear()
        }
        splitArtistNames[id] = normalized
    }

    fun splitArtistName(id: Long): String? = splitArtistNames[id]

    fun rememberSplitGenre(
        id: Long,
        name: String,
    ) {
        val normalized = normalizeName(name) ?: return
        if (splitGenreNames.size >= MAX_SPLIT_NAME_ENTRIES && !splitGenreNames.containsKey(id)) {
            splitGenreNames.clear()
        }
        splitGenreNames[id] = normalized
    }

    fun splitGenreName(id: Long): String? = splitGenreNames[id]

    private fun syntheticId(
        offset: Long,
        name: String,
    ): Long {
        val key = key(name) ?: return -1L
        return offset + (key.hashCode().toLong() and 0xFFFFFFFFL)
    }
}
