package com.ssilencce.data.local.translation

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.ssilencce.BuildConfig
import com.ssilencce.data.model.lyrics.LyricsTranslationLanguages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * GMS flavors only: ML Kit on-device translation. Every blocking task runs on the IO dispatcher;
 * translators are closed after each operation so no native resources stay allocated.
 */
class MlKitLyricsTranslationEngine(
    context: Context,
) : LyricsTranslationEngine {
    private val appContext = context.applicationContext
    private val languageIdentifier by lazy { LanguageIdentification.getClient() }

    override val isAvailable: Boolean = true

    override suspend fun identifyLanguage(text: String): String? =
        withContext(Dispatchers.IO) {
            if (text.isBlank()) return@withContext null
            runCatching {
                val code = Tasks.await(languageIdentifier.identifyLanguage(text.take(IDENTIFY_MAX_CHARS)))
                code.takeIf { it.isNotBlank() && it != "und" }
            }.getOrNull()
        }

    override suspend fun isModelDownloaded(targetLanguage: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val model = TranslateRemoteModel.Builder(mlKitLanguage(targetLanguage)).build()
                Tasks.await(RemoteModelManager.getInstance().isModelDownloaded(model))
            }.getOrDefault(false)
        }

    override suspend fun prepareModel(
        sourceLanguage: String,
        targetLanguage: String,
        wifiOnly: Boolean,
    ): TranslationModelResult =
        withContext(Dispatchers.IO) {
            val source = mlKitLanguage(sourceLanguage)
            val target = mlKitLanguage(targetLanguage)
            if (source == target) return@withContext TranslationModelResult.Ready
            if (wifiOnly && !isUnmeteredConnection()) {
                return@withContext TranslationModelResult.WifiRequired
            }
            runCatching {
                val translator = Translation.getClient(options(source, target))
                try {
                    val conditions =
                        DownloadConditions
                            .Builder()
                            .apply { if (wifiOnly) requireWifi() }
                            .build()
                    Tasks.await(translator.downloadModelIfNeeded(conditions))
                } finally {
                    translator.close()
                }
            }.fold(
                onSuccess = { TranslationModelResult.Ready },
                onFailure = { TranslationModelResult.Failed(it) },
            )
        }

    override suspend fun translate(
        sourceLanguage: String,
        targetLanguage: String,
        lines: List<String>,
    ): List<String> =
        withContext(Dispatchers.IO) {
            val source = mlKitLanguage(sourceLanguage)
            val target = mlKitLanguage(targetLanguage)
            if (source == target) return@withContext lines
            val translator = Translation.getClient(options(source, target))
            try {
                if (BuildConfig.DEBUG) {
                    val translatableLines = lines.filter { it.isNotBlank() }
                    Log.d(
                        TAG,
                        "Whole-song translation attempt: ${translatableLines.size} line(s), " +
                            "${translatableLines.sumOf { it.length }} character(s)",
                    )
                }
                val wholeSongTranslator =
                    WholeSongLyricsTranslator { text ->
                        Tasks.await(translator.translate(text))
                    }
                val translated = wholeSongTranslator.translate(lines)
                if (BuildConfig.DEBUG) {
                    Log.d(
                        TAG,
                        "Translated ${lines.count { it.isNotBlank() }} lyric lines " +
                            "in ${wholeSongTranslator.callCount} ML Kit call(s)",
                    )
                }
                translated
            } finally {
                translator.close()
            }
        }

    override fun approxModelSizeMb(targetLanguage: String): Int = LyricsTranslationLanguages.APPROX_MODEL_SIZE_MB

    private fun options(
        source: String,
        target: String,
    ) = TranslatorOptions
        .Builder()
        .setSourceLanguage(source)
        .setTargetLanguage(target)
        .build()

    private fun mlKitLanguage(tag: String): String {
        val language = LyricsTranslationLanguages.normalize(tag)
        return when (language) {
            "zh" -> TranslateLanguage.CHINESE
            "no" -> TranslateLanguage.NORWEGIAN
            else -> language
        }.lowercase(Locale.ROOT)
    }

    private fun isUnmeteredConnection(): Boolean {
        val manager = appContext.getSystemService(ConnectivityManager::class.java) ?: return true
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    private companion object {
        const val IDENTIFY_MAX_CHARS = 1500
        const val TAG = "LyricsTranslation"
    }
}
