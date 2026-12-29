package com.ssilencce.data.model.lyrics

import kotlinx.serialization.Serializable
import java.util.Locale

/**
 * Translations saved for one song and one language. The JSON file is the source of truth; there is
 * no Room table. Lines keep the original text so a later re-alignment can still match a line when
 * the lyrics source changes.
 */
@Serializable
data class LyricsTranslationDocument(
    val songId: Long,
    val language: String,
    val updatedAt: Long,
    val lines: List<LyricsTranslationLine> = emptyList(),
) {
    val hasTranslations: Boolean
        get() = lines.any { it.translation.isNotBlank() }

    /**
     * Returns one translation per original line, positionally aligned when possible and otherwise
     * matched by the trimmed original text (covers chorus lines and reordered documents).
     */
    fun resolvedTranslations(originalLines: List<String>): List<String?> =
        originalLines.mapIndexed { index, original ->
            val text = original.trim()
            if (text.isEmpty()) {
                null
            } else {
                val positional =
                    lines
                        .getOrNull(index)
                        ?.takeIf { it.original.trim() == text }
                        ?.translation
                val matched = positional ?: lines.firstOrNull { it.original.trim() == text }?.translation
                matched?.takeIf { it.isNotBlank() }
            }
        }
}

@Serializable
data class LyricsTranslationLine(
    val original: String,
    val translation: String = "",
)

/**
 * Language helpers shared by the editor, the system-language default and the ML Kit engine.
 */
object LyricsTranslationLanguages {
    const val APPROX_MODEL_SIZE_MB = 30

    /**
     * Languages supported by ML Kit on-device translation. The picker also lets the user pick the
     * system language; this list only feeds that picker and the automatic action.
     */
    val supported: List<String> =
        listOf(
            "af",
            "ar",
            "be",
            "bg",
            "bn",
            "ca",
            "cs",
            "cy",
            "da",
            "de",
            "el",
            "en",
            "eo",
            "es",
            "et",
            "fa",
            "fi",
            "fr",
            "ga",
            "gl",
            "gu",
            "he",
            "hi",
            "hr",
            "hu",
            "id",
            "is",
            "it",
            "ja",
            "ka",
            "kn",
            "ko",
            "lt",
            "lv",
            "mk",
            "ms",
            "mt",
            "nl",
            "no",
            "pl",
            "pt",
            "ro",
            "ru",
            "sk",
            "sl",
            "sq",
            "sr",
            "sv",
            "sw",
            "ta",
            "te",
            "th",
            "tr",
            "uk",
            "ur",
            "vi",
            "zh",
            "zu",
        ).sorted()

    fun systemLanguageTag(): String = normalize(Locale.getDefault().toLanguageTag())

    /** Base BCP-47 language used for storage and ML Kit models (for example es-ES -> es). */
    fun normalize(tag: String?): String {
        val language = Locale.forLanguageTag(tag?.replace('_', '-').orEmpty()).language.lowercase(Locale.ROOT)
        return when (language) {
            "", "und" -> "en"
            "iw" -> "he"
            "in" -> "id"
            "ji" -> "yi"
            else -> language
        }
    }

    fun displayName(tag: String): String {
        val normalized = normalize(tag)
        val name = Locale.forLanguageTag(normalized).getDisplayName(Locale.getDefault())
        return name.ifBlank { normalized }
    }

    fun sortedByDisplayName(): List<String> = supported.sortedBy(::displayName)
}
