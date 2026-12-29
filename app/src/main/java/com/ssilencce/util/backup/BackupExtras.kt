package com.ssilencce.util.backup

import androidx.annotation.StringRes
import com.ssilencce.R

/**
 * Optional content a manual backup may include. The list is intentionally closed
 * but extensible: per-song videos/GIFs or translations only need a new entry and
 * its provider in [com.ssilencce.util.BackupHelper]; the dialog renders whatever
 * entries exist, so no empty rows are ever shown.
 */
enum class BackupExtra(
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    val includedByDefault: Boolean = true,
) {
    ProfilePhoto(
        titleRes = R.string.backup_profile_photo,
        summaryRes = R.string.backup_profile_photo_summary,
    ),
    UiCustomization(
        titleRes = R.string.backup_ui_customization,
        summaryRes = R.string.backup_ui_customization_summary,
    ),
    LyricsTranslations(
        titleRes = R.string.backup_lyrics_translations,
        summaryRes = R.string.backup_lyrics_translations_summary,
    ),
    SongVideos(
        titleRes = R.string.backup_song_videos,
        summaryRes = R.string.backup_song_videos_summary,
        includedByDefault = false,
    ),
}
