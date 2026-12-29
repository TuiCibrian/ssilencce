package com.ssilencce.core.model.video

/**
 * Where the per-song muted clip is drawn on Now Playing.
 *
 * [InCover] replaces the cover inside the cover bounds; [FullscreenBackground] fills the whole
 * Now Playing panel behind the UI. New installations default to [InCover] (existing behaviour).
 */
enum class SongVideoDisplayMode {
    InCover,
    FullscreenBackground,
    ;

    companion object {
        fun fromPreference(value: String?): SongVideoDisplayMode = entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: InCover
    }
}
