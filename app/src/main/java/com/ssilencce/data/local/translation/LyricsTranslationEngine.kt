package com.ssilencce.data.local.translation

/**
 * On-device automatic lyrics translation. Implemented only by the GMS flavors (`src/mlkit`); the
 * fdroid flavor ships a no-op implementation so the rest of the app compiles without ML Kit.
 */
interface LyricsTranslationEngine {
    val isAvailable: Boolean

    suspend fun identifyLanguage(text: String): String?

    suspend fun isModelDownloaded(targetLanguage: String): Boolean

    suspend fun prepareModel(
        sourceLanguage: String,
        targetLanguage: String,
        wifiOnly: Boolean,
    ): TranslationModelResult

    /**
     * Translates the lyrics as a whole (as few engine requests as possible) and returns exactly
     * one translation per input line. Blank lines are returned unchanged; the result is always
     * positionally aligned with [lines] and is never shorter or shifted.
     */
    suspend fun translate(
        sourceLanguage: String,
        targetLanguage: String,
        lines: List<String>,
    ): List<String>

    fun approxModelSizeMb(targetLanguage: String): Int
}

sealed interface TranslationModelResult {
    data object Ready : TranslationModelResult

    data object WifiRequired : TranslationModelResult

    data class Failed(
        val cause: Throwable? = null,
    ) : TranslationModelResult
}
