package com.ssilencce.data.local.tags

import android.net.Uri
import com.ssilencce.core.model.tag.CustomTagRules
import com.ssilencce.core.model.tag.CustomTagValue
import com.ssilencce.data.local.MetadataReader
import java.util.Locale

/** Compact per-song extra tag data shared by the Tags section and sort-name search. */
data class SongExtraTags(
    val sortTitle: String? = null,
    val sortArtist: String? = null,
    val sortAlbum: String? = null,
    val sortAlbumArtist: String? = null,
    val customTags: Map<String, List<String>> = emptyMap(),
) {
    val hasSortNames: Boolean
        get() =
            !sortTitle.isNullOrBlank() ||
                !sortArtist.isNullOrBlank() ||
                !sortAlbum.isNullOrBlank() ||
                !sortAlbumArtist.isNullOrBlank()

    val isEmpty: Boolean
        get() = !hasSortNames && customTags.isEmpty()
}

/** Case/accent-insensitive matching used for sort-name search. */
object ExtraTagsNormalizer {
    private val COMBINING_MARKS = Regex("\\p{M}+")
    private val WHITESPACE = Regex("\\s+")

    fun normalize(raw: String): String =
        java.text.Normalizer
            .normalize(raw, java.text.Normalizer.Form.NFD)
            .replace(COMBINING_MARKS, "")
            .lowercase(Locale.ROOT)
            .replace(WHITESPACE, " ")
            .trim()

    fun matches(
        value: String?,
        normalizedQuery: String,
    ): Boolean = !value.isNullOrBlank() && normalizedQuery.isNotEmpty() && normalize(value).contains(normalizedQuery)
}

/** Reads custom tags and sort-name tags from one file through TagLib (off the main thread). */
object ExtraTagsReader {
    private val TITLE_SORT_KEYS = listOf("TITLESORT", "TSOT", "TITLE SORT", "TITLE_SORT")
    private val ARTIST_SORT_KEYS = listOf("ARTISTSORT", "TSOP", "ARTIST SORT", "ARTIST_SORT")
    private val ALBUM_SORT_KEYS = listOf("ALBUMSORT", "TSOA", "ALBUM SORT", "ALBUM_SORT")
    private val ALBUM_ARTIST_SORT_KEYS =
        listOf("ALBUMARTISTSORT", "TSO2", "ALBUM ARTIST SORT", "ALBUM_ARTIST_SORT")

    fun read(uri: Uri): SongExtraTags {
        val reader = runCatching { MetadataReader(uri, readPictures = false) }.getOrNull()
        if (reader == null || !reader.hasMetadata) {
            return SongExtraTags()
        }
        return fromPropertyMap(reader.all())
    }

    fun fromPropertyMap(properties: Map<String, Array<String>>): SongExtraTags {
        val byKey = HashMap<String, Array<String>>(properties.size)
        properties.forEach { (key, values) ->
            byKey[key.trim().uppercase(Locale.ROOT)] = values
            // Also accept raw prefixed keys if a TagLib version exposes them.
            val canonical = CustomTagRules.canonicalName(key)
            if (canonical.isNotEmpty() && canonical !in byKey) {
                byKey[canonical] = values
            }
        }

        val custom = HashMap<String, MutableList<String>>()
        properties.forEach { (rawKey, values) ->
            if (!CustomTagRules.isCustomTagKey(rawKey)) return@forEach
            val name = CustomTagRules.canonicalName(rawKey)
            if (name.isEmpty()) return@forEach
            val cleaned =
                values
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            if (cleaned.isEmpty()) return@forEach
            val target = custom.getOrPut(name) { mutableListOf() }
            cleaned.forEach { value -> if (value !in target) target.add(value) }
        }
        val sortedCustom =
            custom
                .toSortedMap(String.CASE_INSENSITIVE_ORDER)
                .mapValues { (_, values) -> values.toList() }

        return SongExtraTags(
            sortTitle = firstValue(byKey, TITLE_SORT_KEYS),
            sortArtist = firstValue(byKey, ARTIST_SORT_KEYS),
            sortAlbum = firstValue(byKey, ALBUM_SORT_KEYS),
            sortAlbumArtist = firstValue(byKey, ALBUM_ARTIST_SORT_KEYS),
            customTags = sortedCustom,
        )
    }

    /** Custom tags of one property map as a list sorted by tag name. */
    fun customTags(properties: Map<String, Array<String>>): List<CustomTagValue> = fromPropertyMap(properties).customTags.map { (name, values) -> CustomTagValue(name, values) }

    private fun firstValue(
        byKey: Map<String, Array<String>>,
        keys: List<String>,
    ): String? =
        keys
            .firstNotNullOfOrNull { key ->
                byKey[key]?.firstOrNull { it.isNotBlank() }?.trim()
            }?.takeIf { it.isNotEmpty() }
}
