package com.ssilencce.ui.screen.lyrics

/**
 * One-shot editor events emitted by [LyricsViewModel] for automatic translation. The editor shows
 * the explicit model-download confirmation for [ModelDownloadRequired]; every other outcome is a
 * toast through the translation message channel.
 */
sealed interface LyricsTranslationEvent {
    data class ModelDownloadRequired(
        val language: String,
        val approxSizeMb: Int,
    ) : LyricsTranslationEvent
}
