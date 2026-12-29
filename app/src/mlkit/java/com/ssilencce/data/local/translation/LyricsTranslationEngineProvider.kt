package com.ssilencce.data.local.translation

import android.content.Context

object LyricsTranslationEngineProvider {
    fun get(context: Context): LyricsTranslationEngine = MlKitLyricsTranslationEngine(context)
}
