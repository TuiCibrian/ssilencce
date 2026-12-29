package com.ssilencce.data.local.translation

import android.content.Context
import com.ssilencce.data.model.lyrics.LyricsTranslationLanguages

/** fdroid build: no ML Kit dependency, so automatic translation is hidden. */
private object UnavailableLyricsTranslationEngine : LyricsTranslationEngine {
    override val isAvailable: Boolean = false

    override suspend fun identifyLanguage(text: String): String? = null

    override suspend fun isModelDownloaded(targetLanguage: String): Boolean = false

    override suspend fun prepareModel(
        sourceLanguage: String,
        targetLanguage: String,
        wifiOnly: Boolean,
    ): TranslationModelResult = TranslationModelResult.Failed()

    override suspend fun translate(
        sourceLanguage: String,
        targetLanguage: String,
        lines: List<String>,
    ): List<String> = lines

    override fun approxModelSizeMb(targetLanguage: String): Int = LyricsTranslationLanguages.APPROX_MODEL_SIZE_MB
}

object LyricsTranslationEngineProvider {
    fun get(context: Context): LyricsTranslationEngine = UnavailableLyricsTranslationEngine
}
