/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ssilencce.util

import android.content.Context
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.media3.common.Player
import com.google.android.material.navigation.NavigationBarView
import com.google.android.material.navigation.NavigationBarView.LabelVisibility
import com.ssilencce.R
import com.ssilencce.core.model.AlbumMergeField
import com.ssilencce.core.model.CategoryInfo
import com.ssilencce.core.model.Cutoff
import com.ssilencce.core.model.NotPlayedDaysPolicy
import com.ssilencce.core.model.TagSplitField
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.TagSplitSeparator
import com.ssilencce.core.model.TagSplitSettings
import com.ssilencce.core.model.action.FolderAction
import com.ssilencce.core.model.action.HeadsetButtonAction
import com.ssilencce.core.model.action.HeadsetNextPreviousMode
import com.ssilencce.core.model.action.NowPlayingAction
import com.ssilencce.core.model.action.QueueClearingBehavior
import com.ssilencce.core.model.action.QuickAccessAction
import com.ssilencce.core.model.action.SongClickBehavior
import com.ssilencce.core.model.audiodevice.AudioDevice
import com.ssilencce.core.model.audiodevice.OutputDeviceFilter
import com.ssilencce.core.model.library.PlayAllMode
import com.ssilencce.core.model.library.PlayAllScreenType
import com.ssilencce.core.model.list.SongListInfoField
import com.ssilencce.core.model.list.SongListInfoPolicy
import com.ssilencce.core.model.list.SongTitleMode
import com.ssilencce.core.model.lockscreen.LockScreenWallpaper
import com.ssilencce.core.model.menu.MenuCustomizationGroup
import com.ssilencce.core.model.menu.MenuCustomizationState
import com.ssilencce.core.model.navigation.NavigationCustomizationGroup
import com.ssilencce.core.model.navigation.NavigationCustomizationState
import com.ssilencce.core.model.navigation.navigationCategoryKey
import com.ssilencce.core.model.player.DecoderMode
import com.ssilencce.core.model.player.MetadataField
import com.ssilencce.core.model.player.NotificationBackgroundMode
import com.ssilencce.core.model.player.NotificationButtonLayout
import com.ssilencce.core.model.player.NotificationButtonLayoutPolicy
import com.ssilencce.core.model.player.NotificationStyle
import com.ssilencce.core.model.player.PlayerColorSchemeMode
import com.ssilencce.core.model.player.PlayerTransition
import com.ssilencce.core.model.profile.ProfileSectionState
import com.ssilencce.core.model.queue.QueueSameSourceBehavior
import com.ssilencce.core.model.shuffle.GroupShuffleMode
import com.ssilencce.core.model.shuffle.ShuffleBehavior
import com.ssilencce.core.model.shuffle.ShuffleGroupEntity
import com.ssilencce.core.model.shuffle.ShuffleGroupOrder
import com.ssilencce.core.model.tag.WebsiteInfoMode
import com.ssilencce.core.model.theme.AppTheme
import com.ssilencce.core.model.theme.CoverShape
import com.ssilencce.core.model.theme.NowPlayingScreen
import com.ssilencce.core.model.theme.UiThemePreset
import com.ssilencce.core.model.video.SongVideoDisplayMode
import com.ssilencce.core.sort.IgnoreKeywordPolicy
import com.ssilencce.core.sort.SortField
import com.ssilencce.data.model.lyrics.LyricsTranslationLanguages
import com.ssilencce.extensions.files.getCanonicalPathSafe
import com.ssilencce.extensions.hasQ
import com.ssilencce.extensions.hasS
import com.ssilencce.extensions.intRes
import com.ssilencce.extensions.utilities.calendarSingleton
import com.ssilencce.extensions.utilities.deserialize
import com.ssilencce.extensions.utilities.getCutoffTimeMillis
import com.ssilencce.extensions.utilities.serialize
import com.ssilencce.extensions.utilities.toEnum
import com.ssilencce.playback.HeadsetButtonPolicy
import com.ssilencce.playback.RepeatPolicy
import com.ssilencce.playback.RepeatUiTab
import com.ssilencce.ui.component.views.TopAppBarLayout
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.File
import java.util.Locale

/**
 * @author Christians M. A. (mardous)
 */
object Preferences : KoinComponent {
    private val preferences: SharedPreferences by inject()
    private val DEFAULT_UI_COLOR: Int = UiThemePreset.parseHexColor(UiThemePreset.DEFAULT_COLOR) ?: android.graphics.Color.WHITE

    fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) {
        preferences.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) {
        preferences.unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun getGeneralTheme(isBlackMode: Boolean): String =
        if (isBlackMode) {
            GeneralTheme.BLACK
        } else {
            preferences.requireString(GENERAL_THEME, GeneralTheme.AUTO)
        }

    var generalTheme: String
        get() = getGeneralTheme(blackTheme)
        set(value) = preferences.edit { putString(GENERAL_THEME, value) }

    fun getThemeMode(themeName: String) =
        when (themeName) {
            GeneralTheme.LIGHT -> AppTheme.Mode.Light
            GeneralTheme.DARK -> AppTheme.Mode.Dark
            GeneralTheme.BLACK -> AppTheme.Mode.Black
            else -> AppTheme.Mode.FollowSystem
        }

    fun getDayNightMode(themeName: String = generalTheme) =
        if (isAuroraAppearance) {
            AppCompatDelegate.MODE_NIGHT_YES
        } else {
            when (themeName) {
                GeneralTheme.LIGHT -> {
                    AppCompatDelegate.MODE_NIGHT_NO
                }

                GeneralTheme.DARK,
                GeneralTheme.BLACK,
                -> {
                    AppCompatDelegate.MODE_NIGHT_YES
                }

                else -> {
                    if (hasQ()) {
                        AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    } else {
                        AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY
                    }
                }
            }
        }

    val blackTheme: Boolean
        get() = preferences.getBoolean(BLACK_THEME, false)

    val isAuroraAppearance: Boolean
        get() = preferences.getBoolean(AURORA_APPEARANCE, false)

    val auroraMotion: Boolean
        get() = preferences.getBoolean(AURORA_MOTION, true)

    /**
     * Two or three opaque ARGB stops for the Aurora ribbon. White stops reproduce the original
     * white ribbon, so untouched installations keep the exact same look.
     */
    val auroraColorStops: List<Int>
        get() {
            val first = preferences.getInt(AURORA_COLOR_STOP_1, DEFAULT_UI_COLOR)
            val second = preferences.getInt(AURORA_COLOR_STOP_2, DEFAULT_UI_COLOR)
            val third = if (preferences.contains(AURORA_COLOR_STOP_3)) preferences.getInt(AURORA_COLOR_STOP_3, first) else null
            return if (third != null) listOf(first, second, third) else listOf(first, second)
        }

    val auroraIntensity: Float
        get() = preferences.getFloat(AURORA_INTENSITY, UiThemePreset.DEFAULT_AURORA_INTENSITY).coerceIn(0f, 1f)

    val auroraAmoledBackground: Boolean
        get() = preferences.getBoolean(AURORA_AMOLED_BLACK, false)

    val uiCornerRadius: Int
        get() = preferences.getInt(UI_CORNER_RADIUS, UiThemePreset.DEFAULT_CORNER_RADIUS_DP)

    val uiTextScale: Float
        get() = preferences.getFloat(UI_TEXT_SCALE, UiThemePreset.DEFAULT_TEXT_SCALE).coerceIn(UiThemePreset.MIN_TEXT_SCALE, UiThemePreset.MAX_TEXT_SCALE)

    val coverShape: CoverShape
        get() = CoverShape.fromPreferenceValue(preferences.getString(UI_COVER_SHAPE, null))

    /** Snapshot of the Customize UI values, also reused by the backup feature. */
    fun uiThemePreset(): UiThemePreset =
        UiThemePreset(
            version = UiThemePreset.CURRENT_VERSION,
            auroraColors = auroraColorStops.map(UiThemePreset::toHexColor),
            auroraIntensity = auroraIntensity,
            auroraMotion = auroraMotion,
            accentColor = accentColor.takeIf { it != 0 }?.let(UiThemePreset::toHexColor),
            amoledBackground = auroraAmoledBackground,
            cornerRadiusDp = uiCornerRadius,
            coverShape = coverShape.preferenceValue,
            textScale = uiTextScale,
        )

    /** Applies a validated preset as one edit so every surface flips at the same moment. */
    fun saveUiThemePreset(preset: UiThemePreset) {
        val colors =
            preset
                .auroraColorInts()
                .takeIf { it.size >= 2 }
                ?: UiThemePreset.DEFAULT_AURORA_COLORS.mapNotNull(UiThemePreset::parseHexColor)
        val accent = preset.resolvedAccentColor()
        preferences.edit {
            putInt(AURORA_COLOR_STOP_1, colors[0])
            putInt(AURORA_COLOR_STOP_2, colors[1])
            if (colors.size >= 3) putInt(AURORA_COLOR_STOP_3, colors[2]) else remove(AURORA_COLOR_STOP_3)
            putFloat(AURORA_INTENSITY, preset.auroraIntensity)
            putBoolean(AURORA_MOTION, preset.auroraMotion)
            if (accent == 0) remove(ACCENT_COLOR) else putInt(ACCENT_COLOR, accent)
            putBoolean(AURORA_AMOLED_BLACK, preset.amoledBackground)
            putInt(UI_CORNER_RADIUS, preset.cornerRadiusDp)
            putString(UI_COVER_SHAPE, preset.resolvedCoverShape().preferenceValue)
            putFloat(UI_TEXT_SCALE, preset.textScale)
        }
    }

    fun resetUiTheme() {
        saveUiThemePreset(UiThemePreset.default())
    }

    val isMaterialYouTheme: Boolean
        get() = preferences.getBoolean(MATERIAL_YOU, hasS())

    val isCustomFont: Boolean
        get() = preferences.getBoolean(USE_CUSTOM_FONT, true)

    /**
     * Custom accent color as an ARGB int, or 0 when the theme-derived accent should be used.
     */
    var accentColor: Int
        get() = preferences.getInt(ACCENT_COLOR, 0)
        set(value) =
            preferences.edit {
                if (value == 0) remove(ACCENT_COLOR) else putInt(ACCENT_COLOR, value)
            }

    /**
     * Whether rarely used preferences are shown. Defaults to true so the settings layout is
     * unchanged until the user opts into a simpler list.
     */
    val showUnimportantSettings: Boolean
        get() = preferences.getBoolean(SHOW_UNIMPORTANT_SETTINGS, true)

    /**
     * When true, artwork fetchers skip decoding and the UI falls back to placeholders.
     */
    val disableAlbumArt: Boolean
        get() = preferences.getBoolean(DISABLE_ALBUM_ART, false)

    val appBarMode: TopAppBarLayout.AppBarMode
        get() =
            when (preferences.requireString(APPBAR_MODE, AppBarMode.COMPACT)) {
                AppBarMode.COMPACT -> TopAppBarLayout.AppBarMode.SIMPLE
                AppBarMode.EXPANDED -> TopAppBarLayout.AppBarMode.COLLAPSING
                else -> TopAppBarLayout.AppBarMode.SIMPLE
            }

    var libraryCategories: List<CategoryInfo>
        get() {
            val stored =
                preferences.nullString(LIBRARY_CATEGORIES).deserialize(
                    getDefaultLibraryCategoryInfos(),
                )
            val available = stored.filter { it.category.isAvailable }
            val present = available.map { it.category }.toSet()
            val missing =
                CategoryInfo.Category.entries
                    .filter { it.isAvailable && it !in present }
                    .map { CategoryInfo(it, false) }
            return available + missing
        }
        set(categories) = preferences.edit { putString(LIBRARY_CATEGORIES, categories.serialize()) }

    fun getDefaultLibraryCategoryInfos() =
        CategoryInfo.Category.entries
            .filter { it.isAvailable }
            .mapIndexed { index, category ->
                CategoryInfo(category, index < CategoryInfo.MAX_VISIBLE_CATEGORIES)
            }

    val isRememberLastPage: Boolean
        get() = preferences.getBoolean(REMEMBER_LAST_PAGE, true)

    var lastPage: Int
        get() = preferences.getInt(LAST_PAGE, 0)
        set(value) = preferences.edit { putInt(LAST_PAGE, value) }

    @LabelVisibility
    val bottomTitlesMode: Int
        get() =
            when (preferences.nullString(TAB_TITLES_MODE)) {
                BottomTitlesMode.SELECTED -> NavigationBarView.LABEL_VISIBILITY_SELECTED
                BottomTitlesMode.LABELED -> NavigationBarView.LABEL_VISIBILITY_LABELED
                BottomTitlesMode.UNLABELED -> NavigationBarView.LABEL_VISIBILITY_UNLABELED
                else -> NavigationBarView.LABEL_VISIBILITY_SELECTED
            }

    val holdTabToSearch: Boolean
        get() = preferences.getBoolean(HOLD_TAB_TO_SEARCH, true)

    val ignoreArticlesWhenSorting: Boolean
        get() = preferences.getBoolean(IGNORE_ARTICLES_WHEN_SORTING, false)

    var sortingIgnoreKeywords: Set<String>
        get() =
            IgnoreKeywordPolicy
                .sanitize(preferences.getStringSet(SORTING_IGNORE_KEYWORDS, emptySet()).orEmpty())
                .toSet()
        set(value) =
            preferences.edit {
                putStringSet(
                    SORTING_IGNORE_KEYWORDS,
                    IgnoreKeywordPolicy.sanitize(value).toSet(),
                )
            }

    /**
     * Tag fields ordered with natural (numeric-aware) collation. Every field is enabled by default,
     * which matches the historical numeric-aware ordering; unchecking a field switches it to plain
     * lexical order.
     */
    var sortingNaturalFields: Set<SortField>
        get() {
            if (!preferences.contains(SORTING_NATURAL_FIELDS)) return SortField.entries.toSet()
            val stored = preferences.getStringSet(SORTING_NATURAL_FIELDS, emptySet()).orEmpty()
            return SortField.entries.filterTo(LinkedHashSet()) { it.preferenceValue in stored }
        }
        set(value) =
            preferences.edit {
                putStringSet(SORTING_NATURAL_FIELDS, value.mapTo(HashSet()) { it.preferenceValue })
            }

    fun isNaturalSortEnabled(field: SortField): Boolean = field in sortingNaturalFields

    var lockedPlaylists: Boolean
        get() = preferences.getBoolean(LOCKED_PLAYLISTS, false)
        set(value) = preferences.edit { putBoolean(LOCKED_PLAYLISTS, value) }

    var queueHeight: Boolean
        get() = preferences.getBoolean(QUEUE_HEIGHT, false)
        set(value) = preferences.edit { putBoolean(QUEUE_HEIGHT, value) }

    val largerHeaderImage: Boolean
        get() = preferences.getBoolean(LARGER_HEADER_IMAGE, false)

    var horizontalArtistAlbums: Boolean
        get() = preferences.getBoolean(HORIZONTAL_ARTIST_ALBUMS, true)
        set(value) = preferences.edit { putBoolean(HORIZONTAL_ARTIST_ALBUMS, value) }

    var compactAlbumSongView: Boolean
        get() = preferences.getBoolean(COMPACT_ALBUM_SONG_VIEW, false)
        set(value) = preferences.edit { putBoolean(COMPACT_ALBUM_SONG_VIEW, value) }

    var compactArtistSongView: Boolean
        get() = preferences.getBoolean(COMPACT_ARTIST_SONG_VIEW, false)
        set(value) = preferences.edit { putBoolean(COMPACT_ARTIST_SONG_VIEW, value) }

    var nowPlayingScreen: NowPlayingScreen
        get() = preferences.enumValue(NOW_PLAYING_SCREEN, NowPlayingScreen.Default)
        set(value) = preferences.edit { putString(NOW_PLAYING_SCREEN, value.name) }

    val extraControls: Boolean
        get() = preferences.getBoolean(ADD_EXTRA_CONTROLS, false)

    val adaptiveControls: Boolean
        get() = preferences.getBoolean(ADAPTIVE_CONTROLS, false)

    val squigglySeekBar: Boolean
        get() = preferences.getBoolean(SQUIGGLY_SEEK_BAR, false)

    val swipeDownToDismiss: Boolean
        get() = preferences.getBoolean(SWIPE_DOWN_TO_DISMISS, false)

    var showLyricsOnCover: Boolean
        get() = preferences.getBoolean(LYRICS_ON_COVER, false)
        set(value) = preferences.edit { putBoolean(LYRICS_ON_COVER, value) }

    /**
     * Reaction time subtracted from each tap-sync stamp so the line timestamp reflects when the
     * singer actually started rather than when the user reacted.
     */
    val lyricsTapReactionMs: Int
        get() = preferences.getInt(LYRICS_TAP_REACTION, DEFAULT_LYRICS_TAP_REACTION_MS)

    /** Explicit translation target; null follows the system/app language. */
    var lyricsTranslationLanguage: String?
        get() = preferences.getString(LYRICS_TRANSLATION_LANGUAGE, null)?.takeIf { it.isNotBlank() }
        set(value) =
            preferences.edit {
                if (value.isNullOrBlank()) remove(LYRICS_TRANSLATION_LANGUAGE) else putString(LYRICS_TRANSLATION_LANGUAGE, value)
            }

    val lyricsTranslationTargetLanguage: String
        get() =
            lyricsTranslationLanguage?.let(LyricsTranslationLanguages::normalize)
                ?: LyricsTranslationLanguages.systemLanguageTag()

    /** Ordered favorite translation languages pinned first in the translation language picker. */
    var lyricsTranslationFavoriteLanguages: List<String>
        get() =
            preferences
                .getString(LYRICS_TRANSLATION_FAVORITE_LANGUAGES, null)
                ?.split(',')
                ?.mapNotNull { raw ->
                    raw.trim().takeIf { it.isNotEmpty() }?.let(LyricsTranslationLanguages::normalize)
                }?.distinct()
                .orEmpty()
        set(value) {
            val normalized =
                value
                    .mapNotNull { raw ->
                        raw.trim().takeIf { it.isNotEmpty() }?.let(LyricsTranslationLanguages::normalize)
                    }.distinct()
            preferences.edit {
                if (normalized.isEmpty()) {
                    remove(LYRICS_TRANSLATION_FAVORITE_LANGUAGES)
                } else {
                    putString(LYRICS_TRANSLATION_FAVORITE_LANGUAGES, normalized.joinToString(","))
                }
            }
        }

    /** Download translation models over Wi-Fi only unless the user explicitly opts out. */
    var lyricsTranslationWifiOnly: Boolean
        get() = preferences.getBoolean(LYRICS_TRANSLATION_WIFI_ONLY, true)
        set(value) = preferences.edit { putBoolean(LYRICS_TRANSLATION_WIFI_ONLY, value) }

    /**
     * Role-tagged hosts (for example `transcription:api.groq.com`) the user has explicitly
     * consented to for AI lyrics. A new host or a newly enabled correction target asks for consent
     * again; previously consented targets stay remembered.
     */
    var aiLyricsConsentedTargets: Set<String>
        get() =
            preferences
                .getStringSet(AI_LYRICS_CONSENTED_TARGETS, null)
                ?.mapNotNull { it.trim().lowercase(Locale.ROOT).takeIf(String::isNotEmpty) }
                ?.toSet()
                .orEmpty()
        set(value) {
            val normalized =
                value
                    .mapNotNull { it.trim().lowercase(Locale.ROOT).takeIf(String::isNotEmpty) }
                    .toSet()
            preferences.edit {
                if (normalized.isEmpty()) {
                    remove(AI_LYRICS_CONSENTED_TARGETS)
                } else {
                    putStringSet(AI_LYRICS_CONSENTED_TARGETS, normalized)
                }
            }
        }

    /** Run-12 song downloads run over Wi-Fi only unless the user explicitly opts out. */
    var downloadsWifiOnly: Boolean
        get() = preferences.getBoolean(DOWNLOADS_WIFI_ONLY, true)
        set(value) = preferences.edit { putBoolean(DOWNLOADS_WIFI_ONLY, value) }

    /** True while the whole download queue is paused by the user (survives process death). */
    var downloadsPaused: Boolean
        get() = preferences.getBoolean(DOWNLOADS_PAUSED, false)
        set(value) = preferences.edit { putBoolean(DOWNLOADS_PAUSED, value) }

    /** Whether the one-time downloads responsibility notice has been accepted. */
    var downloadsNoticeShown: Boolean
        get() = preferences.getBoolean(DOWNLOADS_NOTICE_SHOWN, false)
        set(value) = preferences.edit { putBoolean(DOWNLOADS_NOTICE_SHOWN, value) }

    /**
     * Last output folder chosen in the downloads review step (absolute path);
     * null falls back to the configured library root ([startDirectory]).
     */
    var downloadsOutputRoot: String?
        get() = preferences.nullString(DOWNLOADS_OUTPUT_ROOT)?.takeIf { it.isNotBlank() }
        set(value) =
            preferences.edit {
                if (value.isNullOrBlank()) remove(DOWNLOADS_OUTPUT_ROOT) else putString(DOWNLOADS_OUTPUT_ROOT, value)
            }

    /**
     * Default for the review step's "Album folder" checkbox (run-12 fw2). The
     * key is the legacy single-switch key: its stored value already means the
     * album folder (on -> album folder, off -> none), so it carries over.
     */
    var downloadsCreateAlbumFolder: Boolean
        get() = preferences.getBoolean(DOWNLOADS_CREATE_ALBUM_FOLDER, true)
        set(value) = preferences.edit { putBoolean(DOWNLOADS_CREATE_ALBUM_FOLDER, value) }

    /**
     * Default for the review step's "Artist folder" checkbox (run-12 fw2).
     * Until the new key exists it mirrors the legacy single switch
     * ([downloadsCreateAlbumFolder]): on -> artist+album, off -> neither.
     */
    var downloadsCreateArtistFolder: Boolean
        get() =
            if (preferences.contains(DOWNLOADS_CREATE_ARTIST_FOLDER)) {
                preferences.getBoolean(DOWNLOADS_CREATE_ARTIST_FOLDER, true)
            } else {
                downloadsCreateAlbumFolder
            }
        set(value) = preferences.edit { putBoolean(DOWNLOADS_CREATE_ARTIST_FOLDER, value) }

    /**
     * One-time migration of the legacy single downloads folder switch to the
     * two independent switches: writes the artist key from the legacy value
     * once, so the Settings switches (which read the keys directly) and the
     * review defaults agree from the first read.
     */
    fun migrateDownloadsFolderPreferences() {
        if (!preferences.contains(DOWNLOADS_CREATE_ARTIST_FOLDER)) {
            preferences.edit { putBoolean(DOWNLOADS_CREATE_ARTIST_FOLDER, downloadsCreateAlbumFolder) }
        }
    }

    val swipeOnCover: Boolean
        get() = preferences.getBoolean(SWIPE_ON_COVER, true)

    val miniPlayerSwipeToSkip: Boolean
        get() = preferences.getBoolean(MINI_PLAYER_SWIPE_TO_SKIP, true)

    var isQueueLocked: Boolean
        get() = preferences.getBoolean(LOCKED_QUEUE, false)
        set(value) = preferences.edit { putBoolean(LOCKED_QUEUE, value) }

    fun getNowPlayingColorSchemeKey(nps: NowPlayingScreen) = "player_${nps.name.lowercase()}_color_scheme"

    val audioFocusMode: AudioFocusMode
        get() =
            if (preferences.getBoolean(IGNORE_AUDIO_FOCUS, false)) {
                AudioFocusMode.Ignore
            } else {
                AudioFocusMode.fromPreference(preferences.nullString(AUDIO_FOCUS_MODE))
            }

    fun getNowPlayingColorSchemeMode(nps: NowPlayingScreen): PlayerColorSchemeMode {
        val defaultScheme = nps.defaultColorScheme
        val schemeName =
            preferences.nullString(getNowPlayingColorSchemeKey(nps))
                ?: defaultScheme.name
        if (nps.supportedColorSchemes.any { it.name == schemeName }) {
            return schemeName.toEnum<PlayerColorSchemeMode>() ?: defaultScheme
        }
        return defaultScheme
    }

    fun setNowPlayingColorSchemeMode(
        nps: NowPlayingScreen,
        schemeMode: PlayerColorSchemeMode,
    ) {
        val schemeName = schemeMode.name
        if (nps.supportedColorSchemes.any { it.name == schemeName }) {
            preferences.edit {
                putString(getNowPlayingColorSchemeKey(nps), schemeName)
            }
        }
    }

    val isSmallImage: Boolean
        get() = preferences.getBoolean(NOW_PLAYING_SMALL_IMAGE, false)

    fun getNowPlayingImageCornerRadius(context: Context): Int = preferences.getInt(NOW_PLAYING_IMAGE_CORNER_RADIUS, context.intRes(R.integer.now_playing_corner_radius))

    val isCarouselEffect: Boolean
        get() = preferences.getBoolean(CAROUSEL_EFFECT, false)

    fun getNowPlayingTransitionKey(nps: NowPlayingScreen) = "player_${nps.name.lowercase()}_transition"

    fun getNowPlayingTransition(nps: NowPlayingScreen): PlayerTransition {
        val defaultTransition = nps.defaultTransition
        val transitionName =
            preferences.nullString(getNowPlayingTransitionKey(nps))
                ?: defaultTransition.name
        if (nps.supportedTransitions.any { it.name == transitionName }) {
            return transitionName.toEnum<PlayerTransition>() ?: defaultTransition
        }
        return defaultTransition
    }

    fun setNowPlayingTransition(
        nps: NowPlayingScreen,
        transition: PlayerTransition,
    ) {
        if (nps.supportedTransitions.contains(transition)) {
            preferences.edit {
                putString(getNowPlayingTransitionKey(nps), transition.name)
            }
        }
    }

    val coverSingleTapAction: NowPlayingAction
        get() = preferences.enumValue(COVER_SINGLE_TAP_ACTION, NowPlayingAction.Lyrics)

    val coverDoubleTapAction: NowPlayingAction
        get() = preferences.enumValue(COVER_DOUBLE_TAP_ACTION, NowPlayingAction.WebSearch)

    val coverLeftDoubleTapAction: NowPlayingAction
        get() = preferences.enumValue(COVER_LEFT_DOUBLE_TAP_ACTION, NowPlayingAction.SeekBackward)

    val coverRightDoubleTapAction: NowPlayingAction
        get() = preferences.enumValue(COVER_RIGHT_DOUBLE_TAP_ACTION, NowPlayingAction.SeekForward)

    val coverLongPressAction: NowPlayingAction
        get() = preferences.enumValue(COVER_LONG_PRESS_ACTION, NowPlayingAction.SleepTimer)

    val keepScreenOnForNowPlaying: Boolean
        get() = preferences.getBoolean(KEEP_SCREEN_ON_NOW_PLAYING, false)

    val songVideosEnabled: Boolean
        get() = preferences.getBoolean(SONG_VIDEOS_ENABLED, true)

    val songVideosPauseWithMusic: Boolean
        get() = preferences.getBoolean(SONG_VIDEOS_PAUSE_WITH_MUSIC, true)

    var songVideoDisplayMode: SongVideoDisplayMode
        get() = SongVideoDisplayMode.fromPreference(preferences.nullString(SONG_VIDEO_DISPLAY_MODE))
        set(value) = preferences.edit { putString(SONG_VIDEO_DISPLAY_MODE, value.name) }

    var lockScreenPlayerEnabled: Boolean
        get() = preferences.getBoolean(LOCK_SCREEN_PLAYER_ENABLED, false)
        set(value) = preferences.edit { putBoolean(LOCK_SCREEN_PLAYER_ENABLED, value) }

    var lockScreenWallpaper: LockScreenWallpaper
        get() = preferences.enumValue(LOCK_SCREEN_WALLPAPER, LockScreenWallpaper.Cover)
        set(value) = preferences.edit { putString(LOCK_SCREEN_WALLPAPER, value.name) }

    var lockScreenWallpaperUri: String?
        get() = preferences.nullString(LOCK_SCREEN_WALLPAPER_URI)
        set(value) = preferences.edit { putString(LOCK_SCREEN_WALLPAPER_URI, value) }

    var lockScreenSkipWhenUnlocked: Boolean
        get() = preferences.getBoolean(LOCK_SCREEN_SKIP_WHEN_UNLOCKED, true)
        set(value) = preferences.edit { putBoolean(LOCK_SCREEN_SKIP_WHEN_UNLOCKED, value) }

    var lockScreenSkipWhenPaused: Boolean
        get() = preferences.getBoolean(LOCK_SCREEN_SKIP_WHEN_PAUSED, true)
        set(value) = preferences.edit { putBoolean(LOCK_SCREEN_SKIP_WHEN_PAUSED, value) }

    var lockScreenGesturesEnabled: Boolean
        get() = preferences.getBoolean(LOCK_SCREEN_GESTURES, true)
        set(value) = preferences.edit { putBoolean(LOCK_SCREEN_GESTURES, value) }

    var lockScreenShortcutsEnabled: Boolean
        get() = preferences.getBoolean(LOCK_SCREEN_SHORTCUTS, true)
        set(value) = preferences.edit { putBoolean(LOCK_SCREEN_SHORTCUTS, value) }

    val seekBarTouchOnlyOnThumb: Boolean
        get() = preferences.getBoolean(SEEK_BAR_TOUCH_ONLY_ON_THUMB, false)

    var quickAccessActions: List<QuickAccessAction>
        get() = QuickAccessAction.fromPreference(preferences.getString(NOW_PLAYING_QUICK_ACCESS, null))
        set(value) = preferences.edit { putString(NOW_PLAYING_QUICK_ACCESS, QuickAccessAction.toPreference(value)) }

    val quickAccessActionsRaw: String
        get() = preferences.getString(NOW_PLAYING_QUICK_ACCESS, "").orEmpty()

    fun menuCustomization(group: MenuCustomizationGroup): MenuCustomizationState =
        MenuCustomizationState.fromPreference(
            group,
            preferences.getString(group.preferenceKey, null),
        )

    fun setMenuCustomization(
        group: MenuCustomizationGroup,
        state: MenuCustomizationState,
    ) {
        preferences.edit { putString(group.preferenceKey, state.toPreference()) }
    }

    /**
     * Navigation customization. The legacy tabs reuse the library-category preference so the
     * bottom navigation and the existing "Library categories" dialog stay in sync.
     */
    fun navigationCustomization(group: NavigationCustomizationGroup): NavigationCustomizationState =
        if (group == NavigationCustomizationGroup.LegacyTabs) {
            legacyNavigationState()
        } else {
            NavigationCustomizationState.fromPreference(
                group,
                preferences.getString(group.preferenceKey, null),
            )
        }

    fun setNavigationCustomization(
        group: NavigationCustomizationGroup,
        state: NavigationCustomizationState,
    ) {
        if (group == NavigationCustomizationGroup.LegacyTabs) {
            applyLegacyNavigationState(state)
            return
        }
        preferences.edit { putString(group.preferenceKey, state.toPreference()) }
    }

    private fun legacyNavigationState(): NavigationCustomizationState {
        val categories = libraryCategories
        return NavigationCustomizationState(
            order = categories.map { navigationCategoryKey(it.category) },
            hidden = categories.filterNot { it.visible }.map { navigationCategoryKey(it.category) }.toSet(),
        )
    }

    private fun applyLegacyNavigationState(state: NavigationCustomizationState) {
        val known = CategoryInfo.Category.entries.filter { it.isAvailable }
        val ordered =
            state.order
                .mapNotNull { key -> known.firstOrNull { navigationCategoryKey(it) == key } }
                .ifEmpty { known }
        val visible =
            ordered
                .filter { state.isEnabled(navigationCategoryKey(it)) }
                .take(CategoryInfo.MAX_VISIBLE_CATEGORIES)
                .toSet()
                .let { selected ->
                    // A corrupted or restored all-hidden state must never leave the app without tabs.
                    if (selected.isEmpty()) setOf(ordered.first()) else selected
                }
        val missing =
            CategoryInfo.Category.entries
                .filter { it !in ordered }
                .map { CategoryInfo(it, false) }
        libraryCategories = ordered.map { CategoryInfo(it, it in visible) } + missing
    }

    val animateControls: Boolean
        get() = preferences.getBoolean(ANIMATE_PLAYER_CONTROL, true)

    val circularPlayButton: Boolean
        get() = preferences.getBoolean(CIRCLE_PLAY_BUTTON, false)

    val enableScrollingText: Boolean
        get() = preferences.getBoolean(ENABLE_SCROLLING_TEXT, false)

    val displayAlbumTitle
        get() = preferences.getBoolean(DISPLAY_ALBUM_TITLE, true)

    val displayExtraInfo: Boolean
        get() = preferences.getBoolean(DISPLAY_EXTRA_INFO, false)

    var songTitleMode: SongTitleMode
        get() = preferences.enumValue(SONG_TITLE_MODE, SongTitleMode.FollowSort)
        set(value) = preferences.edit { putString(SONG_TITLE_MODE, value.name) }

    val showListDateModified: Boolean
        get() = preferences.getBoolean(SHOW_LIST_DATE_MODIFIED, false)

    /** Extra fields rendered on the dedicated third line of supported song rows. */
    val songListInfoFields: List<SongListInfoField>
        get() = SongListInfoPolicy.decode(preferences.getString(SONG_LIST_INFO_FIELDS, null))

    fun setSongListInfoFields(fields: Iterable<SongListInfoField>) {
        preferences.edit { putString(SONG_LIST_INFO_FIELDS, SongListInfoPolicy.encode(fields)) }
    }

    var hideWebsiteInfoMode: WebsiteInfoMode
        get() = preferences.enumValue(HIDE_WEBSITE_INFO_MODE, WebsiteInfoMode.OFF)
        set(value) = preferences.edit { putString(HIDE_WEBSITE_INFO_MODE, value.name) }

    var advancedTempoMode: Boolean
        get() = preferences.getBoolean(ADVANCED_TEMPO_MODE, false)
        set(value) = preferences.edit { putBoolean(ADVANCED_TEMPO_MODE, value) }

    fun getExtraInfoContent(
        key: String,
        defaultContent: List<MetadataField>,
    ) = preferences.nullString(key).deserialize(defaultContent)

    fun setExtraInfoContent(
        key: String,
        newContent: List<MetadataField>,
    ) {
        preferences.edit { putString(key, newContent.serialize()) }
    }

    fun getDefaultNowPlayingInfo(): List<MetadataField> =
        MetadataField.Content.entries.map { content ->
            MetadataField(
                content,
                content == MetadataField.Content.Format ||
                    content == MetadataField.Content.Bitrate ||
                    content == MetadataField.Content.SampleRate,
            )
        }

    fun getDefaultWidgetInfo(): List<MetadataField> =
        MetadataField.Content.entries.map { tag ->
            MetadataField(tag, tag == MetadataField.Content.Album)
        }

    var preferRemainingTime: Boolean
        get() = preferences.getBoolean(PREFER_REMAINING_TIME, false)
        set(value) = preferences.edit { putBoolean(PREFER_REMAINING_TIME, value) }

    var preferAlbumArtistName: Boolean
        get() = preferences.getBoolean(PREFER_ALBUM_ARTIST_NAME, false)
        set(value) = preferences.edit { putBoolean(PREFER_ALBUM_ARTIST_NAME, value) }

    var useAlbumArtistIfArtistMissing: Boolean
        get() = preferences.getBoolean(USE_ALBUM_ARTIST_IF_ARTIST_MISSING, false)
        set(value) = preferences.edit { putBoolean(USE_ALBUM_ARTIST_IF_ARTIST_MISSING, value) }

    var clearQueueAction: QueueClearingBehavior
        get() = preferences.enumValueByOrdinal(ON_CLEAR_QUEUE_ACTION, QueueClearingBehavior.RemoveAllSongs)
        set(value) = preferences.edit { putInt(ON_CLEAR_QUEUE_ACTION, value.ordinal) }

    /**
     * Two independent repeat choices. Any change is picked up by the playback service through its
     * shared-preferences listener, so it also applies while the settings screen is open.
     */
    var repeatSongEnd: RepeatPolicy.SongEnd
        get() = RepeatPolicy.SongEnd.fromStorage(preferences.getString(REPEAT_SONG_END, null))
        set(value) = preferences.edit { putString(REPEAT_SONG_END, value.storageValue) }

    var repeatQueueEnd: RepeatPolicy.QueueEnd
        get() = RepeatPolicy.QueueEnd.fromStorage(preferences.getString(REPEAT_QUEUE_END, null))
        set(value) = preferences.edit { putString(REPEAT_QUEUE_END, value.storageValue) }

    var repeatJumpToFirstQueue: Boolean
        get() = preferences.getBoolean(REPEAT_JUMP_TO_FIRST_QUEUE, true)
        set(value) = preferences.edit { putBoolean(REPEAT_JUMP_TO_FIRST_QUEUE, value) }

    var repeatResumeNextQueue: Boolean
        get() = preferences.getBoolean(REPEAT_RESUME_NEXT_QUEUE, true)
        set(value) = preferences.edit { putBoolean(REPEAT_RESUME_NEXT_QUEUE, value) }

    var repeatReshuffleOnRepeat: Boolean
        get() = preferences.getBoolean(REPEAT_RESHUFFLE_ON_REPEAT, false)
        set(value) = preferences.edit { putBoolean(REPEAT_RESHUFFLE_ON_REPEAT, value) }

    val repeatState: RepeatPolicy.State
        get() =
            RepeatPolicy.State(
                songEnd = repeatSongEnd,
                queueEnd = repeatQueueEnd,
                jumpToFirstQueue = repeatJumpToFirstQueue,
                resumeNextQueue = repeatResumeNextQueue,
                reshuffleOnRepeat = repeatReshuffleOnRepeat,
            )

    /**
     * Last repeat editor the user confirmed. Without a stored value the current pair decides:
     * Basic for the three presets, Advanced for any other two-axis combination.
     */
    var repeatUiTab: RepeatUiTab
        get() =
            RepeatUiTab.fromStorage(preferences.getString(REPEAT_UI_TAB, null))
                ?: RepeatUiTab.defaultFor(repeatState)
        set(value) = preferences.edit { putString(REPEAT_UI_TAB, value.storageValue) }

    /** Writes both ends at once so preference listeners never observe a mixed pair. */
    fun setRepeatEnds(
        songEnd: RepeatPolicy.SongEnd,
        queueEnd: RepeatPolicy.QueueEnd,
    ) {
        preferences.edit {
            putString(REPEAT_SONG_END, songEnd.storageValue)
            putString(REPEAT_QUEUE_END, queueEnd.storageValue)
        }
    }

    /**
     * Persists the two-axis defaults or migrates the legacy single mode exactly once. The marker
     * is needed because the new build also writes the legacy REPEAT_MODE key on every save; without
     * it, a fresh install would look legacy after its first playback and lose the jump default.
     */
    fun initializeRepeatSettings(
        legacyRepeatMode: Int?,
        legacyLoadNextAndPause: Boolean,
    ) {
        if (preferences.getBoolean(REPEAT_SETTINGS_INITIALIZED, false)) return
        if (preferences.contains(REPEAT_SONG_END) || preferences.contains(REPEAT_QUEUE_END)) {
            // The user already changed a value before the service first migrated/initialized.
            preferences.edit { putBoolean(REPEAT_SETTINGS_INITIALIZED, true) }
            return
        }
        val state =
            if (legacyRepeatMode != null || legacyLoadNextAndPause) {
                RepeatPolicy.fromLegacy(legacyRepeatMode ?: Player.REPEAT_MODE_OFF, legacyLoadNextAndPause)
            } else {
                RepeatPolicy.State()
            }
        preferences.edit {
            putString(REPEAT_SONG_END, state.songEnd.storageValue)
            putString(REPEAT_QUEUE_END, state.queueEnd.storageValue)
            putBoolean(REPEAT_SETTINGS_INITIALIZED, true)
        }
    }

    val autoDeleteOldestNamedQueue: Boolean
        get() = preferences.getBoolean(AUTO_DELETE_OLDEST_NAMED_QUEUE, true)

    val queueSameSourceBehavior: QueueSameSourceBehavior
        get() = preferences.enumValue(QUEUE_SAME_SOURCE_BEHAVIOR, QueueSameSourceBehavior.Replace)

    var songClickAction: SongClickBehavior
        get() = preferences.enumValueByOrdinal(ON_SONG_CLICK_ACTION, SongClickBehavior.PlayWholeList)
        set(value) = preferences.edit { putInt(ON_SONG_CLICK_ACTION, value.ordinal) }

    val playOptionAlwaysVisible: Boolean
        get() = preferences.getBoolean(PLAY_OPTION_ALWAYS_VISIBLE, false)

    val playOptionClickBehavior: SongClickBehavior
        get() =
            if (preferences.getBoolean(PLAY_OPTION_PLAYS_WHOLE_LIST, false)) {
                SongClickBehavior.PlayWholeList
            } else {
                SongClickBehavior.PlayOnlyThisSong
            }

    val playAllSongsWhenSearching: Boolean
        get() = preferences.getBoolean(PLAY_ALL_SONGS_WHEN_SEARCHING, false)

    fun searchHistory(): List<String> =
        preferences
            .getString(SEARCH_HISTORY, null)
            ?.split(SEARCH_HISTORY_SEPARATOR)
            ?.filter { it.isNotBlank() }
            .orEmpty()

    fun addSearchHistory(query: String) {
        val normalized = query.trim()
        if (normalized.isEmpty()) return
        val updated =
            (listOf(normalized) + searchHistory().filterNot { it.equals(normalized, ignoreCase = true) })
                .take(MAX_SEARCH_HISTORY)
        preferences.edit { putString(SEARCH_HISTORY, updated.joinToString(SEARCH_HISTORY_SEPARATOR)) }
    }

    fun removeSearchHistory(query: String) {
        val updated = searchHistory().filterNot { it == query }
        if (updated.isEmpty()) {
            preferences.edit { remove(SEARCH_HISTORY) }
        } else {
            preferences.edit { putString(SEARCH_HISTORY, updated.joinToString(SEARCH_HISTORY_SEPARATOR)) }
        }
    }

    fun clearSearchHistory() {
        preferences.edit { remove(SEARCH_HISTORY) }
    }

    val albumShuffleMode: GroupShuffleMode
        get() = getGroupShuffleMode(ALBUM_SHUFFLE_MODE, SelectedShuffleMode.SHUFFLE_ALBUMS)

    val artistShuffleMode: GroupShuffleMode
        get() = getGroupShuffleMode(ARTIST_SHUFFLE_MODE, SelectedShuffleMode.SHUFFLE_ALL)

    /** Saved play order of a library play-all header, independent for every screen type. */
    fun playAllMode(screenType: PlayAllScreenType): PlayAllMode = PlayAllMode.fromValue(preferences.getString(screenType.preferenceKey, null))

    fun setPlayAllMode(
        screenType: PlayAllScreenType,
        mode: PlayAllMode,
    ) {
        preferences.edit { putString(screenType.preferenceKey, mode.value) }
    }

    /** Saved play order for one tag/value group of the Tags section. */
    fun tagPlayAllMode(
        tagName: String,
        value: String,
    ): PlayAllMode = PlayAllMode.fromValue(preferences.getString(tagPlayAllModeKey(tagName, value), null))

    fun setTagPlayAllMode(
        tagName: String,
        value: String,
        mode: PlayAllMode,
    ) {
        preferences.edit { putString(tagPlayAllModeKey(tagName, value), mode.value) }
    }

    private fun tagPlayAllModeKey(
        tagName: String,
        value: String,
    ): String = "play_all_mode_tag_${Integer.toHexString((tagName + '\u0000' + value).hashCode())}"

    fun shuffleGroupOrder(entity: ShuffleGroupEntity): ShuffleGroupOrder =
        ShuffleGroupOrder.parse(preferences.getString(entity.preferenceKey, null))
            ?: ShuffleGroupOrder(entity.defaultSortKey)

    private fun getGroupShuffleMode(
        key: String,
        default: String,
    ) = when (preferences.requireString(key, default)) {
        SelectedShuffleMode.SHUFFLE_ARTISTS,
        SelectedShuffleMode.SHUFFLE_ALBUMS,
        -> GroupShuffleMode.ByGroup

        SelectedShuffleMode.SHUFFLE_SONGS -> GroupShuffleMode.BySong

        else -> GroupShuffleMode.FullRandom
    }

    fun isResumeOnConnect(bluetooth: Boolean) =
        when {
            bluetooth -> preferences.getBoolean(RESUME_ON_BLUETOOTH_CONNECT, false)
            else -> preferences.getBoolean(RESUME_ON_CONNECT, false)
        }

    fun isPauseOnDisconnect(bluetooth: Boolean) =
        when {
            bluetooth -> preferences.getBoolean(PAUSE_ON_BLUETOOTH_DISCONNECT, false)
            else -> preferences.getBoolean(PAUSE_ON_DISCONNECT, false)
        }

    fun isResumeOnlyIfPausedByDisconnect(): Boolean = preferences.getBoolean(RESUME_ONLY_IF_PAUSED_BY_DISCONNECT, false)

    val preventUnwantedAutoplay: Boolean
        get() = preferences.getBoolean(PREVENT_UNWANTED_AUTOPLAY, false)

    val preventUnwantedAutoplayStrict: Boolean
        get() = preventUnwantedAutoplay && preferences.getBoolean(PREVENT_UNWANTED_AUTOPLAY_STRICT, false)

    val preventPlaybackWhenMuted: Boolean
        get() = preferences.getBoolean(PREVENT_PLAYBACK_WHEN_MUTED, false)

    val fadeInDurationMs: Int
        get() = preferences.getInt(FADE_IN_DURATION, 0).coerceIn(0, MAX_FADE_DURATION_MS)

    val fadeOutDurationMs: Int
        get() = preferences.getInt(FADE_OUT_DURATION, 0).coerceIn(0, MAX_FADE_DURATION_MS)

    val crossfadeDurationMs: Int
        get() = preferences.getInt(CROSSFADE_DURATION, 0).coerceIn(0, MAX_CROSSFADE_DURATION_MS)

    val crossfadeOnManualSkip: Boolean
        get() = preferences.getBoolean(CROSSFADE_ON_MANUAL_SKIP, false)

    val crossfadeRespectsGaplessAlbums: Boolean
        get() = preferences.getBoolean(CROSSFADE_GAPLESS_ALBUMS, true)

    val seekForwardIntervalSeconds: Int
        get() = preferences.getInt(SEEK_FORWARD_INTERVAL, preferences.getInt(SEEK_INTERVAL, 10)).coerceIn(5, 60)

    val seekBackIntervalSeconds: Int
        get() = preferences.getInt(SEEK_BACK_INTERVAL, preferences.getInt(SEEK_INTERVAL, 10)).coerceIn(5, 60)

    /**
     * Minimum current-track duration (ms) required to keep the fast-forward/rewind controls.
     * Zero means the controls are always available.
     */
    val seekControlsMinDurationMs: Long
        get() = (preferences.nullString(SEEK_CONTROLS_MIN_DURATION)?.toIntOrNull() ?: 0).coerceAtLeast(0) * 60_000L

    fun isSeekControlsAvailable(currentDurationMs: Long): Boolean {
        val minDurationMs = seekControlsMinDurationMs
        return minDurationMs <= 0L || currentDurationMs <= 0L || currentDurationMs >= minDurationMs
    }

    fun previousButtonRestartsTrack(): Boolean {
        val configured = preferences.nullString(PREVIOUS_BUTTON_ACTION)
        if (configured != null) {
            return configured != PREVIOUS_BUTTON_ALWAYS_PREVIOUS
        }
        return preferences.getBoolean(REWIND_WITH_BACK, true)
    }

    val shuffleBehavior: ShuffleBehavior
        get() = ShuffleBehavior.fromValue(preferences.nullString(SHUFFLE_BEHAVIOR))

    val shuffleStandardEnabled: Boolean
        get() = preferences.getBoolean(SHUFFLE_STANDARD_ENABLED, true)

    val shuffleRandomizeEnabled: Boolean
        get() = preferences.getBoolean(SHUFFLE_RANDOMIZE_ENABLED, true)

    val isGaplessPlaybackEnabled: Boolean
        get() = preferences.getBoolean(GAPLESS_PLAYBACK, true)

    /**
     * ReplayGain calculation skips songs that already carry a valid track gain tag. Off keeps the
     * historical behavior of measuring and rewriting every selected song.
     */
    var replayGainSkipExistingTags: Boolean
        get() = preferences.getBoolean(REPLAY_GAIN_SKIP_EXISTING_TAGS, false)
        set(value) = preferences.edit { putBoolean(REPLAY_GAIN_SKIP_EXISTING_TAGS, value) }

    /** Decoder backend used to build the player renderers. */
    var decoderMode: DecoderMode
        get() = preferences.enumValue(DECODER_MODE, DecoderMode.Automatic)
        set(value) = preferences.edit { putString(DECODER_MODE, value.name) }

    /**
     * Opt-in MediaCodec asynchronous queueing. Off leaves Media3's own queueing policy in place,
     * so existing installations and hardware codecs that dislike async mode are unaffected.
     */
    val mediaCodecAsynchronousQueueing: Boolean
        get() = preferences.getBoolean(MEDIA_CODEC_ASYNC_QUEUEING, false)

    /**
     * Cast receivers normally fetch the source file. With this enabled the phone decodes the
     * current item through its own pipeline and streams PCM instead. Opt-in, off by default.
     */
    var castDecodeOnDevice: Boolean
        get() = preferences.getBoolean(CAST_DECODE_ON_DEVICE, false)
        set(value) = preferences.edit { putBoolean(CAST_DECODE_ON_DEVICE, value) }

    /**
     * Copies legacy preferences into their replacements once, so the settings screens show the
     * value the player and library actually use.
     */
    fun migrateLegacyPlaybackPreferences() {
        val legacySeekInterval = preferences.getInt(SEEK_INTERVAL, DEFAULT_SEEK_INTERVAL_SECONDS)
        preferences.edit {
            if (!preferences.contains(SEEK_FORWARD_INTERVAL)) {
                putInt(SEEK_FORWARD_INTERVAL, legacySeekInterval)
            }
            if (!preferences.contains(SEEK_BACK_INTERVAL)) {
                putInt(SEEK_BACK_INTERVAL, legacySeekInterval)
            }
            if (!preferences.contains(PREVIOUS_BUTTON_ACTION) &&
                preferences.contains(REWIND_WITH_BACK)
            ) {
                putString(
                    PREVIOUS_BUTTON_ACTION,
                    if (preferences.getBoolean(REWIND_WITH_BACK, true)) {
                        PREVIOUS_BUTTON_RESTART
                    } else {
                        PREVIOUS_BUTTON_ALWAYS_PREVIOUS
                    },
                )
            }
            if (!preferences.getBoolean(NOTIFICATION_STYLE_SYSTEM_MIGRATED, false)) {
                // System (Media3 MediaStyle) is the new default. An untouched old default moves to
                // it: no stored value at all, or the old system value when the Classic migration
                // never ran. A stored Classic after that migration may be an explicit choice, so
                // it is preserved, as is every other explicit style.
                val storedStyle = preferences.nullString(NOTIFICATION_STYLE)
                val classicMigrationDone = preferences.getBoolean(NOTIFICATION_STYLE_CLASSIC_MIGRATED, false)
                val unchangedDefault =
                    storedStyle == null ||
                        (!classicMigrationDone && storedStyle == NotificationStyle.System.storedValue)
                if (unchangedDefault) {
                    putString(NOTIFICATION_STYLE, NotificationStyle.System.storedValue)
                }
                putBoolean(NOTIFICATION_STYLE_CLASSIC_MIGRATED, true)
                putBoolean(NOTIFICATION_STYLE_SYSTEM_MIGRATED, true)
            }
            if (!preferences.getBoolean(HIERARCHY_FOLDER_VIEW_MIGRATED, false)) {
                // Hierarchical browsing is the new default. The old XML default was false, so an
                // untouched value cannot be told apart from an explicit opt-out; migrate it once
                // and keep subsequent choices.
                putBoolean(HIERARCHY_FOLDER_VIEW, true)
                putBoolean(HIERARCHY_FOLDER_VIEW_MIGRATED, true)
            }
            if (!preferences.getBoolean(TAG_SPLIT_DEFAULTS_MIGRATED, false)) {
                // Multi-value splitting became default-on, but older installs persisted
                // defaultValue="false" for all four switches through setDefaultValues, which
                // looks like an explicit opt-out. Migrate once to the new default and keep
                // later choices.
                TagSplitField.entries.forEach { field -> putBoolean(field.preferenceKey, true) }
                putBoolean(TAG_SPLIT_DEFAULTS_MIGRATED, true)
            }
            if (!preferences.getBoolean(NAVIGATION_RIBBON_DOWNLOADS_MIGRATED, false)) {
                // Run-12 fix wave 1: downloads in the ribbon default made the bar seven entries
                // tall, pushing "more" off-screen. Only the untouched run-12 default sequence is
                // migrated (downloads hidden in the ribbon, enabled in More); any other saved
                // state is a deliberate customization and is kept. Runs once, so re-enabling
                // downloads in the ribbon afterwards is preserved.
                val ribbonGroup = NavigationCustomizationGroup.AuroraRibbon
                val ribbonState =
                    NavigationCustomizationState.fromPreference(
                        ribbonGroup,
                        preferences.getString(ribbonGroup.preferenceKey, null),
                    )
                val legacyDefaultOrder = listOf("home", "queue", "player", "folders", "albums", "downloads", "more")
                if (ribbonState.order == legacyDefaultOrder && ribbonState.hidden.isEmpty()) {
                    putString(ribbonGroup.preferenceKey, ribbonState.withEnabled("downloads", false).toPreference())
                    val moreGroup = NavigationCustomizationGroup.AuroraMore
                    val moreState =
                        NavigationCustomizationState.fromPreference(
                            moreGroup,
                            preferences.getString(moreGroup.preferenceKey, null),
                        )
                    val moreOrder =
                        if ("downloads" in moreState.order) {
                            moreState.order
                        } else {
                            val settingsIndex = moreState.order.indexOf("settings")
                            if (settingsIndex >= 0) {
                                moreState.order.toMutableList().apply { add(settingsIndex, "downloads") }
                            } else {
                                moreState.order + "downloads"
                            }
                        }
                    val migratedMore = moreState.copy(order = moreOrder).withEnabled("downloads", true)
                    putString(moreGroup.preferenceKey, migratedMore.toPreference())
                }
                putBoolean(NAVIGATION_RIBBON_DOWNLOADS_MIGRATED, true)
            }
        }
    }

    var headsetSingleClickAction: HeadsetButtonAction
        get() = preferences.enumValue(HEADSET_SINGLE_CLICK_ACTION, HeadsetButtonAction.PlayPause)
        set(value) = preferences.edit { putString(HEADSET_SINGLE_CLICK_ACTION, value.name) }

    var headsetDoubleClickAction: HeadsetButtonAction
        get() = preferences.enumValue(HEADSET_DOUBLE_CLICK_ACTION, HeadsetButtonAction.Next)
        set(value) = preferences.edit { putString(HEADSET_DOUBLE_CLICK_ACTION, value.name) }

    var headsetTripleClickAction: HeadsetButtonAction
        get() = preferences.enumValue(HEADSET_TRIPLE_CLICK_ACTION, HeadsetButtonAction.Previous)
        set(value) = preferences.edit { putString(HEADSET_TRIPLE_CLICK_ACTION, value.name) }

    var headsetLongPressAction: HeadsetButtonAction
        get() = preferences.enumValue(HEADSET_LONG_PRESS_ACTION, HeadsetButtonAction.PlayPause)
        set(value) = preferences.edit { putString(HEADSET_LONG_PRESS_ACTION, value.name) }

    var headsetFourPlusSeekForward: Boolean
        get() = preferences.getBoolean(HEADSET_FOUR_PLUS_SEEK_FORWARD, false)
        set(value) = preferences.edit { putBoolean(HEADSET_FOUR_PLUS_SEEK_FORWARD, value) }

    var headsetClickDelayMs: Int
        get() = HeadsetButtonPolicy.normalizeDelay(preferences.nullString(HEADSET_CLICK_DELAY_MS))
        set(value) =
            preferences.edit {
                putString(
                    HEADSET_CLICK_DELAY_MS,
                    HeadsetButtonPolicy.normalizeDelay(value.toString()).toString(),
                )
            }

    var headsetNextPreviousMode: HeadsetNextPreviousMode
        get() = preferences.enumValue(HEADSET_NEXT_PREVIOUS_MODE, HeadsetNextPreviousMode.SkipTracks)
        set(value) = preferences.edit { putString(HEADSET_NEXT_PREVIOUS_MODE, value.name) }

    var headsetDeviceFilterEnabled: Boolean
        get() = preferences.getBoolean(HEADSET_DEVICE_FILTER_ENABLED, false)
        set(value) = preferences.edit { putBoolean(HEADSET_DEVICE_FILTER_ENABLED, value) }

    var headsetDeviceFilterTokens: Set<String>
        get() = preferences.getStringSet(HEADSET_DEVICE_FILTER, emptySet())?.toSet().orEmpty()
        set(value) = preferences.edit { putStringSet(HEADSET_DEVICE_FILTER, value) }

    /**
     * Whether output-device scoped behavior (headset mapping, resume-on-connect) applies to
     * [device]. Filtering is opt-in; disabled or an empty selection keeps the legacy behavior for
     * every device. A null descriptor means the caller could not identify the output, so the
     * legacy "apply" behavior is preserved instead of silently dropping the feature.
     */
    fun isOutputDeviceAllowed(device: AudioDevice?): Boolean {
        if (!headsetDeviceFilterEnabled) return true
        val tokens = headsetDeviceFilterTokens
        if (tokens.isEmpty()) return true
        return device == null || OutputDeviceFilter.allows(tokens, device)
    }

    fun resetHeadsetDeviceFilter() {
        preferences.edit {
            putBoolean(HEADSET_DEVICE_FILTER_ENABLED, false)
            remove(HEADSET_DEVICE_FILTER)
        }
    }

    fun resetHeadsetButtonMapping() {
        preferences.edit {
            putString(HEADSET_SINGLE_CLICK_ACTION, HeadsetButtonAction.PlayPause.name)
            putString(HEADSET_DOUBLE_CLICK_ACTION, HeadsetButtonAction.Next.name)
            putString(HEADSET_TRIPLE_CLICK_ACTION, HeadsetButtonAction.Previous.name)
            putString(HEADSET_LONG_PRESS_ACTION, HeadsetButtonAction.PlayPause.name)
            putBoolean(HEADSET_FOUR_PLUS_SEEK_FORWARD, false)
            putString(HEADSET_CLICK_DELAY_MS, HeadsetButtonPolicy.DEFAULT_DELAY_MS.toString())
            putString(HEADSET_NEXT_PREVIOUS_MODE, HeadsetNextPreviousMode.SkipTracks.name)
        }
    }

    var notificationButtonLayout: NotificationButtonLayout
        get() =
            NotificationButtonLayoutPolicy.fromPreferences(
                expandedValue = preferences.nullString(NOTIFICATION_EXPANDED_BUTTONS),
                compactValue = preferences.nullString(NOTIFICATION_COMPACT_BUTTONS),
            )
        set(value) {
            val normalized = NotificationButtonLayoutPolicy.normalize(value)
            preferences.edit {
                putString(
                    NOTIFICATION_COMPACT_BUTTONS,
                    normalized.compact.joinToString(",") { it.storedValue },
                )
                putString(
                    NOTIFICATION_EXPANDED_BUTTONS,
                    normalized.expanded.joinToString(",") { it.storedValue },
                )
            }
        }

    fun resetNotificationButtonLayout() {
        preferences.edit {
            remove(NOTIFICATION_COMPACT_BUTTONS)
            remove(NOTIFICATION_EXPANDED_BUTTONS)
        }
    }

    /** Replaces the close notification action with an add-to-playlist action. */
    var notificationReplaceCloseWithAddToPlaylist: Boolean
        get() = preferences.getBoolean(NOTIFICATION_REPLACE_CLOSE_WITH_ADD_TO_PLAYLIST, false)
        set(value) = preferences.edit { putBoolean(NOTIFICATION_REPLACE_CLOSE_WITH_ADD_TO_PLAYLIST, value) }

    /** Includes artwork in the session metadata used by the system lock screen. */
    var notificationBroadcastAlbumArt: Boolean
        get() = preferences.getBoolean(NOTIFICATION_BROADCAST_ALBUM_ART, true)
        set(value) = preferences.edit { putBoolean(NOTIFICATION_BROADCAST_ALBUM_ART, value) }

    /** Notification presentation; [NotificationStyle.System] is the platform media-card default. */
    var notificationStyle: NotificationStyle
        get() =
            NotificationStyle.fromStoredValue(preferences.nullString(NOTIFICATION_STYLE))
                ?: NotificationStyle.System
        set(value) = preferences.edit { putString(NOTIFICATION_STYLE, value.storedValue) }

    /**
     * Layout used by the System media-card provider. The Musicolet-style button order applies
     * while the user never edited the layout; an edited layout is honored as-is.
     */
    val notificationSystemButtonLayout: NotificationButtonLayout
        get() {
            val expandedValue = preferences.nullString(NOTIFICATION_EXPANDED_BUTTONS)
            val compactValue = preferences.nullString(NOTIFICATION_COMPACT_BUTTONS)
            if (expandedValue == null && compactValue == null) {
                return NotificationButtonLayout.SYSTEM_DEFAULT
            }
            return NotificationButtonLayoutPolicy.fromPreferences(expandedValue, compactValue)
        }

    /** Layout to display/edit for [style], including the System provider's untouched default. */
    fun notificationButtonLayoutForStyle(style: NotificationStyle): NotificationButtonLayout = if (style == NotificationStyle.System) notificationSystemButtonLayout else notificationButtonLayout

    /** Background used by the custom notification layouts. */
    var notificationBackgroundMode: NotificationBackgroundMode
        get() =
            NotificationBackgroundMode.fromStoredValue(preferences.nullString(NOTIFICATION_BACKGROUND_MODE))
                ?: NotificationBackgroundMode.Theme
        set(value) = preferences.edit { putString(NOTIFICATION_BACKGROUND_MODE, value.storedValue) }

    /** User-picked custom notification background, or 0 when it was never set. */
    var notificationCustomBackgroundColor: Int
        get() = preferences.getInt(NOTIFICATION_CUSTOM_BACKGROUND_COLOR, 0)
        set(value) = preferences.edit { putInt(NOTIFICATION_CUSTOM_BACKGROUND_COLOR, value) }

    /**
     * Makes the Classic/custom notification follow the same effective color as Now Playing,
     * including a per-song manual color. On by default (run-7 user decision).
     */
    var notificationUseNowPlayingColor: Boolean
        get() = preferences.getBoolean(NOTIFICATION_USE_NOW_PLAYING_COLOR, true)
        set(value) = preferences.edit { putBoolean(NOTIFICATION_USE_NOW_PLAYING_COLOR, value) }

    /** Last custom Now Playing colors, newest first (at most eight). */
    var recentBackgroundColors: List<Int>
        get() =
            preferences
                .getString(BACKGROUND_COLOR_RECENT, null)
                ?.split(',')
                ?.mapNotNull { it.toIntOrNull() }
                ?.take(MAX_RECENT_BACKGROUND_COLORS)
                ?: emptyList()
        set(value) =
            preferences.edit {
                putString(
                    BACKGROUND_COLOR_RECENT,
                    value.distinct().take(MAX_RECENT_BACKGROUND_COLORS).joinToString(","),
                )
            }

    fun rememberBackgroundColor(color: Int) {
        recentBackgroundColors = listOf(color) + recentBackgroundColors.filter { it != color }
    }

    /**
     * Bumped whenever a per-song background changes so notification providers can invalidate
     * their per-song color cache without querying the database on every refresh.
     */
    var songAppearanceRevision: Long
        get() = preferences.getLong(SONG_APPEARANCE_REVISION, 0L)
        set(value) = preferences.edit { putLong(SONG_APPEARANCE_REVISION, value) }

    fun bumpSongAppearanceRevision() {
        songAppearanceRevision += 1L
    }

    /** Uses the big custom layout even while the notification is collapsed. */
    var notificationAlwaysExpanded: Boolean
        get() = preferences.getBoolean(NOTIFICATION_ALWAYS_EXPANDED, false)
        set(value) = preferences.edit { putBoolean(NOTIFICATION_ALWAYS_EXPANDED, value) }

    /** Lists the next queue items inside the expanded Classic notification. */
    var notificationClassicUpNext: Boolean
        get() = preferences.getBoolean(NOTIFICATION_CLASSIC_UP_NEXT, false)
        set(value) = preferences.edit { putBoolean(NOTIFICATION_CLASSIC_UP_NEXT, value) }

    var onlyAlbumArtists: Boolean
        get() = preferences.getBoolean(ONLY_ALBUM_ARTISTS, true)
        set(value) = preferences.edit { putBoolean(ONLY_ALBUM_ARTISTS, value) }

    val trashMusicFiles: Boolean
        get() = preferences.getBoolean(TRASH_MUSIC_FILES, false)

    val recursiveFolderActions: Set<FolderAction>
        get() {
            val notNullSet = mutableSetOf<FolderAction>()
            preferences
                .getStringSet(RECURSIVE_FOLDER_ACTIONS, null)
                ?.mapNotNullTo(notNullSet) { string ->
                    FolderAction.entries.firstOrNull { it.preferenceValue == string }
                }
            return notNullSet
        }

    fun getLastAddedCutoff(context: Context): Cutoff = getCutoff(context, LAST_ADDED_CUTOFF, true)

    fun getHistoryCutoff(context: Context): Cutoff = getCutoff(context, HISTORY_CUTOFF)

    /** Order and visibility of the profile sections. Defaults keep the original PF1 layout. */
    var profileSections: ProfileSectionState
        get() = ProfileSectionState.fromPreference(preferences.nullString(PROFILE_SECTIONS))
        set(value) = preferences.edit { putString(PROFILE_SECTIONS, value.toPreference()) }

    /** Tints the profile header with the artwork of the all-time top song. Off by default. */
    var profileHeaderTint: Boolean
        get() = preferences.getBoolean(PROFILE_HEADER_TINT, false)
        set(value) = preferences.edit { putBoolean(PROFILE_HEADER_TINT, value) }

    /**
     * Stops recording play counts, play events, history and skip statistics while enabled.
     * Playback, scrobbling and the saved resume position are unaffected.
     */
    var pauseListeningHistory: Boolean
        get() = preferences.getBoolean(PROFILE_PAUSE_LISTENING_HISTORY, false)
        set(value) = preferences.edit { putBoolean(PROFILE_PAUSE_LISTENING_HISTORY, value) }

    var notPlayedDays: Int
        get() =
            NotPlayedDaysPolicy.normalizeDays(
                preferences.getInt(NOT_PLAYED_DAYS, NotPlayedDaysPolicy.USE_HISTORY_INTERVAL),
            )
        set(value) =
            preferences.edit {
                putInt(NOT_PLAYED_DAYS, NotPlayedDaysPolicy.normalizeDays(value))
            }

    fun getNotPlayedCutoff(context: Context): Cutoff {
        val days = notPlayedDays
        if (days == NotPlayedDaysPolicy.USE_HISTORY_INTERVAL) {
            return getHistoryCutoff(context)
        }
        val description = context.resources.getQuantityString(R.plurals.not_played_days, days, days)
        return Cutoff(description, NotPlayedDaysPolicy.cutoffMillis(System.currentTimeMillis(), days))
    }

    private fun getCutoff(
        context: Context,
        preferenceKey: String,
        asSeconds: Boolean = false,
    ): Cutoff {
        val cutoff = preferences.requireString(preferenceKey, "")
        val description =
            when (cutoff) {
                PlaylistCutoff.TODAY -> context.getString(R.string.today)
                PlaylistCutoff.YESTERDAY -> context.getString(R.string.yesterday)
                PlaylistCutoff.THIS_WEEK -> context.getString(R.string.this_week)
                PlaylistCutoff.PAST_THREE_MONTHS -> context.getString(R.string.past_three_months)
                PlaylistCutoff.THIS_YEAR -> context.getString(R.string.this_year)
                PlaylistCutoff.THIS_MONTH -> context.getString(R.string.this_month)
                else -> context.getString(R.string.this_month)
            }
        val interval =
            calendarSingleton.getCutoffTimeMillis(cutoff).let { cutoffTimeMillis ->
                if (asSeconds) cutoffTimeMillis / 1000 else cutoffTimeMillis
            }
        return Cutoff(description, interval)
    }

    var ignoreSingles: Boolean
        get() = preferences.getBoolean(IGNORE_SINGLES, false)
        set(value) = preferences.edit { putBoolean(IGNORE_SINGLES, value) }

    var showAlbumDuration: Boolean
        get() = preferences.getBoolean(SHOW_TOTAL_DURATION, false)
        set(value) = preferences.edit { putBoolean(SHOW_TOTAL_DURATION, value) }

    var whitelistEnabled: Boolean
        get() = preferences.getBoolean(WHITELIST_ENABLED, true)
        set(value) = preferences.edit { putBoolean(WHITELIST_ENABLED, value) }

    var blacklistEnabled: Boolean
        get() = preferences.getBoolean(BLACKLIST_ENABLED, true)
        set(value) = preferences.edit { putBoolean(BLACKLIST_ENABLED, value) }

    var ghostModeEnabled: Boolean
        get() = preferences.getBoolean(GHOST_MODE_ENABLED, false)
        set(value) = preferences.edit { putBoolean(GHOST_MODE_ENABLED, value) }

    var ghostFolders: List<String>
        get() = preferences.nullString(GHOST_FOLDERS).deserialize(emptyList())
        set(value) = preferences.edit { putString(GHOST_FOLDERS, value.serialize()) }

    var ghostPinHash: String?
        get() = preferences.nullString(GHOST_PIN_HASH)
        set(value) = preferences.edit { putString(GHOST_PIN_HASH, value) }

    var ghostPinSalt: String?
        get() = preferences.nullString(GHOST_PIN_SALT)
        set(value) = preferences.edit { putString(GHOST_PIN_SALT, value) }

    var autoRescanOnMediaMount: Boolean
        get() = preferences.getBoolean(AUTO_RESCAN_ON_MEDIA_MOUNT, false)
        set(value) = preferences.edit { putBoolean(AUTO_RESCAN_ON_MEDIA_MOUNT, value) }

    var scanOnStart: Boolean
        get() = preferences.getBoolean(SCAN_ON_START, false)
        set(value) = preferences.edit { putBoolean(SCAN_ON_START, value) }

    var scanVideosAsAudio: Boolean
        get() = preferences.getBoolean(SCAN_VIDEOS_AS_AUDIO, false)
        set(value) = preferences.edit { putBoolean(SCAN_VIDEOS_AS_AUDIO, value) }

    var fullFileScanEnabled: Boolean
        get() = preferences.getBoolean(FULL_FILE_SCAN, false)
        set(value) = preferences.edit { putBoolean(FULL_FILE_SCAN, value) }

    var lastLibraryScanTime: Long
        get() = preferences.getLong(LAST_LIBRARY_SCAN_TIME, 0L)
        set(value) = preferences.edit { putLong(LAST_LIBRARY_SCAN_TIME, value) }

    var safVolumeUris: List<String>
        get() = preferences.nullString(SAF_VOLUME_URIS).deserialize(emptyList())
        set(value) = preferences.edit { putString(SAF_VOLUME_URIS, value.serialize()) }

    /** Whether the supplementary index (extra formats, full-file scan or videos) is active. */
    val supplementaryLibraryScanEnabled: Boolean
        get() = extraFormatsScanEnabled || fullFileScanEnabled || scanVideosAsAudio

    var setupWizardCompleted: Boolean
        get() = preferences.getBoolean(SETUP_WIZARD_COMPLETED, true)
        set(value) = preferences.edit { putBoolean(SETUP_WIZARD_COMPLETED, value) }

    val minimumSongCountForArtist: Int
        get() = preferences.getInt(ARTIST_MINIMUM_SONGS, 1)

    val minimumSongCountForAlbum: Int
        get() = preferences.getInt(ALBUM_MINIMUM_SONGS, 1)

    /** Off keeps the MediaStore album index (historical grouping). */
    val albumMergeByName: Boolean
        get() = preferences.getBoolean(ALBUM_MERGE_ENABLED, false)

    /** Extra fields that must also match when [albumMergeByName] is enabled. */
    val albumMergeFields: Set<AlbumMergeField>
        get() =
            preferences
                .getStringSet(ALBUM_MERGE_FIELDS, emptySet())
                .orEmpty()
                .mapNotNull { AlbumMergeField.fromPreferenceValue(it) }
                .toSet()

    /**
     * Snapshot of the multi-value tag settings. Splitting is ON by default for every field:
     * an absent preference key means the user never touched the setting (fresh installs and
     * existing users alike), so the field is enabled. An explicitly stored choice (on or off)
     * is always preserved. The separator set likewise defaults to semicolon-only.
     */
    val tagSplitSettings: TagSplitSettings
        get() {
            val enabledFields =
                TagSplitField.entries
                    .filter { field ->
                        !preferences.contains(field.preferenceKey) ||
                            preferences.getBoolean(field.preferenceKey, false)
                    }.toSet()
            val builtInSeparators =
                preferences
                    .getStringSet(
                        TAG_SPLIT_SEPARATORS,
                        setOf(TagSplitPolicy.DEFAULT_SEPARATOR_PREFERENCE),
                    ).orEmpty()
            val separators =
                TagSplitSeparator.entries
                    .filter { it.preferenceValue in builtInSeparators }
                    .map { it.token } + tagSplitCustomSeparators
            return TagSplitSettings(
                enabledFields = enabledFields,
                separators = separators.distinct(),
            )
        }

    var tagSplitCustomSeparators: List<String>
        get() =
            TagSplitPolicy.sanitizeCustomSeparators(
                preferences.getStringSet(TAG_SPLIT_CUSTOM_SEPARATORS, emptySet()).orEmpty(),
            )
        set(value) =
            preferences.edit {
                putStringSet(
                    TAG_SPLIT_CUSTOM_SEPARATORS,
                    TagSplitPolicy.sanitizeCustomSeparators(value).toSet(),
                )
            }

    val minimumSongDuration: Int
        get() = preferences.getInt(MINIMUM_SONG_DURATION, 15)

    val maximumSongDuration: Int
        get() = preferences.getInt(MAXIMUM_SONG_DURATION, 0)

    var extraFormatsScanEnabled: Boolean
        get() = preferences.getBoolean(EXTRA_FORMATS_SCAN, false)
        set(value) = preferences.edit { putBoolean(EXTRA_FORMATS_SCAN, value) }

    val rotationLockEnabled: Boolean
        get() = preferences.getBoolean(ENABLE_ROTATION_LOCK, false)

    val updateSearchMode: String
        get() = preferences.requireString(UPDATE_SEARCH_MODE, UpdateSearchMode.WEEKLY)

    val experimentalUpdates: Boolean
        get() = preferences.getBoolean(EXPERIMENTAL_UPDATES, false)

    var lastUpdateSearch: Long
        get() = preferences.getLong(LAST_UPDATE_SEARCH, -1)
        set(value) = preferences.edit { putLong(LAST_UPDATE_SEARCH, value) }

    var lastUpdateId: Long
        get() = preferences.getLong(LAST_UPDATE_ID, -1)
        set(value) = preferences.edit { putLong(LAST_UPDATE_ID, value) }

    /**
     * Hierarchical folder browsing is the default. The one-time migration in
     * [migrateLegacyPlaybackPreferences] moves the old default to it; later explicit choices are
     * stored as-is.
     */
    var hierarchyFolderView: Boolean
        get() = preferences.getBoolean(HIERARCHY_FOLDER_VIEW, true)
        set(value) = preferences.edit { putBoolean(HIERARCHY_FOLDER_VIEW, value) }

    /** Last hierarchical folder level, empty for the storage root. */
    var lastFolderPath: String
        get() = preferences.getString(LAST_FOLDER_PATH, "").orEmpty()
        set(value) = preferences.edit { putString(LAST_FOLDER_PATH, value) }

    var startDirectory: File
        get() = File(preferences.requireString(START_DIRECTORY, FileUtil.getDefaultStartDirectory().path))
        set(file) = preferences.edit { putString(START_DIRECTORY, file.getCanonicalPathSafe()) }

    /** True when the main folder was explicitly picked (setup wizard or "Set as start directory"). */
    val isStartDirectoryExplicitlySet: Boolean
        get() = preferences.contains(START_DIRECTORY)

    var savedArtworkCopyrightNoticeShown: Boolean
        get() = preferences.getBoolean(SAVED_ARTWORK_COPYRIGHT_NOTICE_SHOWN, false)
        set(value) = preferences.edit { putBoolean(SAVED_ARTWORK_COPYRIGHT_NOTICE_SHOWN, value) }

    /** True after the one-time Instagram Stories copyright/music-sticker notice. */
    var instagramStoryInfoSeen: Boolean
        get() = preferences.getBoolean(INSTAGRAM_STORY_INFO_SEEN, false)
        set(value) = preferences.edit { putBoolean(INSTAGRAM_STORY_INFO_SEEN, value) }

    /** True once the Now Playing screen has hinted at a non-centered playback balance. */
    var balanceOffCenterHintShown: Boolean
        get() = preferences.getBoolean(BALANCE_OFF_CENTER_HINT_SHOWN, false)
        set(value) = preferences.edit { putBoolean(BALANCE_OFF_CENTER_HINT_SHOWN, value) }

    /** True after the one-time battery-restriction prompt shown after background playback died. */
    var playbackDeathBatteryPromptShown: Boolean
        get() = preferences.getBoolean(PLAYBACK_DEATH_BATTERY_PROMPT_SHOWN, false)
        set(value) = preferences.edit { putBoolean(PLAYBACK_DEATH_BATTERY_PROMPT_SHOWN, value) }

    var initializedBlacklist: Boolean
        get() = preferences.getBoolean(INITIALIZED_BLACKLIST, false)
        set(value) = preferences.edit { putBoolean(INITIALIZED_BLACKLIST, value) }

    var isSwipeAnywhere: Boolean
        get() = preferences.getBoolean(SWIPE_ANYWHERE, false)
        set(value) = preferences.edit { putBoolean(SWIPE_ANYWHERE, value) }

    var isSwipeUpQueue: Boolean
        get() = preferences.getBoolean(SWIPE_UP_QUEUE, false)
        set(value) = preferences.edit { putBoolean(SWIPE_UP_QUEUE, value) }

    var isShowNextSong: Boolean
        get() = preferences.getBoolean(DISPLAY_NEXT_SONG, true)
        set(value) = preferences.edit { putBoolean(DISPLAY_NEXT_SONG, value) }

    var sleepTimerStopMusicOnlyInForeground: Boolean
        get() = preferences.getBoolean(SLEEP_TIMER_STOP_MUSIC_ONLY_IN_FOREGROUND, false)
        set(value) = preferences.edit { putBoolean(SLEEP_TIMER_STOP_MUSIC_ONLY_IN_FOREGROUND, value) }

    fun SharedPreferences.nullString(key: String): String? = getString(key, null)

    fun SharedPreferences.requireString(
        key: String,
        defaultValue: String,
    ): String = requireNotNull(getString(key, defaultValue))

    inline fun <reified T : Enum<T>> SharedPreferences.enumValue(
        key: String,
        defaultValue: T,
    ): T = nullString(key)?.toEnum<T>() ?: defaultValue

    inline fun <reified T : Enum<T>> SharedPreferences.enumValueByOrdinal(
        key: String,
        defaultValue: T,
    ): T = getInt(key, defaultValue.ordinal).toEnum<T>() ?: defaultValue
}

interface GeneralTheme {
    companion object {
        const val LIGHT = "light"
        const val DARK = "dark"
        const val BLACK = "black"
        const val AUTO = "auto"
    }
}

interface BottomTitlesMode {
    companion object {
        const val SELECTED = "selected"
        const val LABELED = "labeled"
        const val UNLABELED = "unlabeled"
    }
}

interface AppBarMode {
    companion object {
        const val COMPACT = "compact"
        const val EXPANDED = "expanded"
    }
}

interface PlayOnStartupMode {
    companion object {
        const val NEVER = "never"
        const val WITH_MINIMIZED_PLAYER = "with_minimized_player"
        const val WITH_EXPANDED_PLAYER = "with_expanded_player"
    }
}

interface SelectedShuffleMode {
    companion object {
        const val SHUFFLE_ARTISTS = "shuffle_artists"
        const val SHUFFLE_ALBUMS = "shuffle_albums"
        const val SHUFFLE_SONGS = "shuffle_songs"
        const val SHUFFLE_ALL = "shuffle_all"
    }
}

interface PlaylistCutoff {
    companion object {
        const val TODAY = "today"
        const val YESTERDAY = "yesterday"
        const val THIS_WEEK = "this_week"
        const val THIS_MONTH = "this_month"
        const val PAST_THREE_MONTHS = "past_three_months"
        const val THIS_YEAR = "this_year"
    }
}

interface ImageSize {
    companion object {
        const val LARGE = "large"
        const val MEDIUM = "medium"
        const val SMALL = "small"
    }
}

interface UpdateSearchMode {
    companion object {
        const val EVERY_DAY = "every_day"
        const val WEEKLY = "weekly"
        const val EVERY_FIFTEEN_DAYS = "every_fifteen_days"
        const val MONTHLY = "monthly"
        const val NEVER = "never"
    }
}

const val BLACK_THEME = "black_theme"
const val MATERIAL_YOU = "material_you"
const val ACCENT_COLOR = "accent_color"
const val USE_CUSTOM_FONT = "use_custom_font"
const val APPBAR_MODE = "appbar_mode"
const val GENERAL_THEME = "general_theme"
const val LIBRARY_CATEGORIES = "library_categories"
const val REMEMBER_LAST_PAGE = "remember_last_page"
const val TAB_TITLES_MODE = "tab_titles_mode"
const val HOLD_TAB_TO_SEARCH = "hold_tab_to_search"
const val IGNORE_ARTICLES_WHEN_SORTING = "ignore_articles_when_sorting"
const val SORTING_IGNORE_KEYWORDS = "sorting_ignore_keywords"
const val SORTING_NATURAL_FIELDS = "sorting_natural_fields"
const val LAST_PAGE = "last_page"
const val LARGER_HEADER_IMAGE = "larger_header_image"
const val HORIZONTAL_ARTIST_ALBUMS = "horizontal_artist_albums"
const val COMPACT_ALBUM_SONG_VIEW = "compact_album_song_view"
const val COMPACT_ARTIST_SONG_VIEW = "compact_artist_song_view"
const val NOW_PLAYING_SCREEN = "now_playing_screen"
const val OPEN_ON_PLAY = "open_on_play"
const val ADD_EXTRA_CONTROLS = "add_extra_controls"
const val ADAPTIVE_CONTROLS = "adaptive_controls"
const val SQUIGGLY_SEEK_BAR = "squiggly_seek_bar"
const val SWIPE_DOWN_TO_DISMISS = "swipe_down_to_dismiss"
const val LYRICS_ON_COVER = "lyrics_on_cover"
const val LYRICS_TAP_REACTION = "lyrics_tap_reaction_ms"
const val DEFAULT_LYRICS_TAP_REACTION_MS = 150
const val LYRICS_TRANSLATION_LANGUAGE = "lyrics_translation_language"
const val LYRICS_TRANSLATION_WIFI_ONLY = "lyrics_translation_wifi_only"
const val LYRICS_TRANSLATION_FAVORITE_LANGUAGES = "lyrics_translation_favorite_languages"
const val AI_LYRICS_ENABLED = "ai_lyrics_enabled"
const val AI_LYRICS_TRANSCRIPTION_PRESET = "ai_lyrics_transcription_preset"
const val AI_LYRICS_TRANSCRIPTION_BASE_URL = "ai_lyrics_transcription_base_url"
const val AI_LYRICS_TRANSCRIPTION_MODEL = "ai_lyrics_transcription_model"
const val AI_LYRICS_LANGUAGE = "ai_lyrics_language"
const val AI_LYRICS_CORRECTION_ENABLED = "ai_lyrics_correction_enabled"
const val AI_LYRICS_CORRECTION_BASE_URL = "ai_lyrics_correction_base_url"
const val AI_LYRICS_CORRECTION_MODEL = "ai_lyrics_correction_model"
const val AI_LYRICS_CORRECTION_USE_TRANSCRIPTION_KEY = "ai_lyrics_correction_use_transcription_key"
const val AI_LYRICS_CONSENTED_TARGETS = "ai_lyrics_consented_targets"
const val DOWNLOADS_WIFI_ONLY = "downloads_wifi_only"
const val DOWNLOADS_PAUSED = "downloads_paused"
const val DOWNLOADS_NOTICE_SHOWN = "downloads_notice_shown"
const val DOWNLOADS_RESET_NOTICE = "downloads_reset_notice"
const val DOWNLOADS_OUTPUT_ROOT = "downloads_output_root"
const val DOWNLOADS_CREATE_ALBUM_FOLDER = "downloads_create_album_folder"
const val DOWNLOADS_CREATE_ARTIST_FOLDER = "downloads_create_artist_folder"
const val SWIPE_ON_COVER = "swipe_on_cover"
const val MINI_PLAYER_SWIPE_TO_SKIP = "mini_player_swipe_to_skip"
const val NOW_PLAYING_SMALL_IMAGE = "now_playing_small_image"
const val NOW_PLAYING_IMAGE_CORNER_RADIUS = "now_playing_corner_radius"
const val PLAYER_BLUR_RADIUS = "player_blur_radius"
const val CAROUSEL_EFFECT = "carousel_effect"
const val COVER_SINGLE_TAP_ACTION = "cover_single_tap_action"
const val COVER_DOUBLE_TAP_ACTION = "cover_double_tap_action"
const val COVER_LEFT_DOUBLE_TAP_ACTION = "cover_left_double_tap_action"
const val COVER_RIGHT_DOUBLE_TAP_ACTION = "cover_right_double_tap_action"
const val COVER_LONG_PRESS_ACTION = "cover_long_press_action"
const val KEEP_SCREEN_ON_NOW_PLAYING = "keep_screen_on_now_playing"
const val SONG_VIDEOS_ENABLED = "song_videos_enabled"
const val SONG_VIDEOS_PAUSE_WITH_MUSIC = "song_videos_pause_with_music"
const val SONG_VIDEO_DISPLAY_MODE = "song_video_display_mode"
const val LOCK_SCREEN_PLAYER_ENABLED = "lock_screen_player_enabled"
const val LOCK_SCREEN_WALLPAPER = "lock_screen_wallpaper"
const val LOCK_SCREEN_WALLPAPER_URI = "lock_screen_wallpaper_uri"
const val LOCK_SCREEN_SKIP_WHEN_UNLOCKED = "lock_screen_skip_when_unlocked"
const val LOCK_SCREEN_SKIP_WHEN_PAUSED = "lock_screen_skip_when_paused"
const val LOCK_SCREEN_GESTURES = "lock_screen_gestures"
const val LOCK_SCREEN_SHORTCUTS = "lock_screen_shortcuts"
const val SEEK_BAR_TOUCH_ONLY_ON_THUMB = "seek_bar_touch_only_on_thumb"
const val NOW_PLAYING_QUICK_ACCESS = "now_playing_quick_access"
const val ANIMATE_PLAYER_CONTROL = "animate_player_control"
const val CIRCLE_PLAY_BUTTON = "circle_play_button"
const val ENABLE_SCROLLING_TEXT = "enable_scrolling_text"
const val DISPLAY_ALBUM_TITLE = "display_album_title"
const val SONG_TITLE_MODE = "song_title_mode"
const val HIDE_WEBSITE_INFO_MODE = "hide_website_info_mode"
const val ADVANCED_TEMPO_MODE = "advanced_tempo_mode"
const val SHOW_LIST_DATE_MODIFIED = "show_list_date_modified"
const val SONG_LIST_INFO_FIELDS = "song_list_info_fields"
const val DISPLAY_EXTRA_INFO = "display_extra_info"
const val NOW_PLAYING_EXTRA_INFO = "now_playing_extra_info"
const val WIDGET_DYNAMIC_COLORS = "widget_dynamic_colors"
const val WIDGET_SMALL_LAYOUT_STYLE = "widget_small_layout_style"
const val WIDGET_IMAGE_CORNER_RADIUS = "widget_image_corner_radius"
const val WIDGET_THIRD_LINE_CONTENT = "widget_third_line_content"
const val PREFER_REMAINING_TIME = "prefer_remaining_time"
const val PREFER_ALBUM_ARTIST_NAME = "prefer_album_artist_name_on_np"
const val USE_ALBUM_ARTIST_IF_ARTIST_MISSING = "use_album_artist_if_artist_missing"

const val SEARCH_HISTORY = "search_history"
private const val SEARCH_HISTORY_SEPARATOR = "\u001F"
private const val MAX_SEARCH_HISTORY = 20
private const val MAX_RECENT_BACKGROUND_COLORS = 8
const val REWIND_WITH_BACK = "rewind_with_back"
const val SEEK_INTERVAL = "seek_interval"
const val SEEK_FORWARD_INTERVAL = "seek_forward_interval"
const val SEEK_BACK_INTERVAL = "seek_back_interval"
const val SEEK_CONTROLS_MIN_DURATION = "seek_controls_min_duration"
const val PREVIOUS_BUTTON_ACTION = "previous_button_action"
const val FADE_IN_DURATION = "playback_fade_in_duration"
const val FADE_OUT_DURATION = "playback_fade_out_duration"
const val CROSSFADE_DURATION = "playback_crossfade_duration"
const val CROSSFADE_ON_MANUAL_SKIP = "playback_crossfade_on_manual_skip"
const val CROSSFADE_GAPLESS_ALBUMS = "playback_crossfade_gapless_albums"
const val GAPLESS_PLAYBACK = "gapless_playback"
const val REPLAY_GAIN_SKIP_EXISTING_TAGS = "replay_gain_skip_existing_tags"
const val DECODER_MODE = "decoder_mode"
const val MEDIA_CODEC_ASYNC_QUEUEING = "media_codec_async_queueing"
const val CAST_DECODE_ON_DEVICE = "cast_decode_on_device"
const val PREVIOUS_BUTTON_RESTART = "restart"
const val PREVIOUS_BUTTON_ALWAYS_PREVIOUS = "previous"
const val MAX_FADE_DURATION_MS = 4000
const val MAX_CROSSFADE_DURATION_MS = 12_000

const val DEFAULT_SEEK_INTERVAL_SECONDS = 10
const val QUEUE_NEXT_MODE = "queue_next_mode"
const val PLAY_ON_STARTUP_MODE = "play_on_startup_mode"
const val ON_SONG_CLICK_ACTION = "on_song_click_action"
const val ON_CLEAR_QUEUE_ACTION = "on_clear_queue_action"
const val PLAY_OPTION_ALWAYS_VISIBLE = "play_option_always_visible"
const val PLAY_OPTION_PLAYS_WHOLE_LIST = "play_option_whole_list"
const val PLAY_ALL_SONGS_WHEN_SEARCHING = "play_all_songs_when_searching"
const val CLEAR_QUEUE_ON_COMPLETION = "clear_queue_on_completion"
const val REPEAT_LOAD_NEXT_AND_PAUSE_AVAILABLE = "repeat_load_next_and_pause_available"
const val REPEAT_LOAD_NEXT_AND_PAUSE_ACTIVE = "repeat_load_next_and_pause_active"
const val REPEAT_SONG_END = "repeat_song_end"
const val REPEAT_QUEUE_END = "repeat_queue_end"
const val REPEAT_JUMP_TO_FIRST_QUEUE = "repeat_jump_to_first_queue"
const val REPEAT_RESUME_NEXT_QUEUE = "repeat_resume_next_queue"
const val REPEAT_RESHUFFLE_ON_REPEAT = "repeat_reshuffle_on_repeat"
const val REPEAT_SETTINGS_INITIALIZED = "repeat_settings_initialized"
const val REPEAT_UI_TAB = "repeat_ui_tab"
const val AUTO_DELETE_OLDEST_NAMED_QUEUE = "auto_delete_oldest_named_queue"
const val QUEUE_SAME_SOURCE_BEHAVIOR = "queue_same_source_behavior"
const val LEGACY_PLAYING_QUEUE_MIGRATED = "legacy_playing_queue_migrated"
const val REMEMBER_SHUFFLE_MODE = "remember_shuffle_mode"
const val SHUFFLE_BEHAVIOR = "shuffle_behavior"
const val SHUFFLE_STANDARD_ENABLED = "shuffle_standard_enabled"
const val SHUFFLE_RANDOMIZE_ENABLED = "shuffle_randomize_enabled"
const val ALBUM_SHUFFLE_MODE = "album_shuffle_mode"
const val ARTIST_SHUFFLE_MODE = "artist_shuffle_mode"
const val RESUME_ON_CONNECT = "resume_on_connect"
const val PAUSE_ON_DISCONNECT = "pause_on_disconnect"
const val RESUME_ONLY_IF_PAUSED_BY_DISCONNECT = "resume_only_if_paused_by_disconnect"
const val PREVENT_UNWANTED_AUTOPLAY = "prevent_unwanted_autoplay"
const val PREVENT_UNWANTED_AUTOPLAY_STRICT = "prevent_unwanted_autoplay_strict"
const val RESUME_ON_BLUETOOTH_CONNECT = "resume_on_bluetooth_connect"
const val PAUSE_ON_BLUETOOTH_DISCONNECT = "pause_on_bluetooth_disconnect"
const val HEADSET_SINGLE_CLICK_ACTION = "headset_single_click_action"
const val HEADSET_DOUBLE_CLICK_ACTION = "headset_double_click_action"
const val HEADSET_TRIPLE_CLICK_ACTION = "headset_triple_click_action"
const val HEADSET_LONG_PRESS_ACTION = "headset_long_press_action"
const val HEADSET_FOUR_PLUS_SEEK_FORWARD = "headset_four_plus_seek_forward"
const val HEADSET_CLICK_DELAY_MS = "headset_click_delay_ms"
const val HEADSET_NEXT_PREVIOUS_MODE = "headset_next_previous_mode"
const val HEADSET_DEVICE_FILTER_ENABLED = "headset_device_filter_enabled"
const val HEADSET_DEVICE_FILTER = "headset_device_filter"
const val HEADSET_BUTTON_MAPPING = "headset_button_mapping"
const val NOTIFICATION_BUTTON_LAYOUT = "notification_button_layout"
const val NOTIFICATION_COMPACT_BUTTONS = "notification_compact_buttons"
const val NOTIFICATION_EXPANDED_BUTTONS = "notification_expanded_buttons"
const val NOTIFICATION_REPLACE_CLOSE_WITH_ADD_TO_PLAYLIST = "notification_replace_close_with_add_to_playlist"
const val NOTIFICATION_BROADCAST_ALBUM_ART = "notification_broadcast_album_art"
const val NOTIFICATION_STYLE = "notification_style"
const val NOTIFICATION_STYLE_CLASSIC_MIGRATED = "notification_style_classic_migrated"
const val NOTIFICATION_STYLE_SYSTEM_MIGRATED = "notification_style_system_migrated"
const val NOTIFICATION_BACKGROUND_MODE = "notification_background"
const val NOTIFICATION_CUSTOM_BACKGROUND_COLOR = "notification_background_color"
const val NOTIFICATION_USE_NOW_PLAYING_COLOR = "notification_use_now_playing_color"
const val NOTIFICATION_ALWAYS_EXPANDED = "notification_always_expanded"
const val NOTIFICATION_CLASSIC_UP_NEXT = "notification_classic_up_next"
const val BACKGROUND_COLOR_RECENT = "background_color_recent"
const val SONG_APPEARANCE_REVISION = "song_appearance_revision"
const val IGNORE_AUDIO_FOCUS = "ignore_audio_focus"
const val PAUSE_ON_ZERO_VOLUME = "pause_on_zero_volume"
const val PREVENT_PLAYBACK_WHEN_MUTED = "prevent_playback_when_muted"
const val MP3_INDEX_SEEKING = "mp3_index_seeking"
const val IGNORE_MEDIA_STORE = "ignore_media_store"
const val USE_FOLDER_ART = "use_folder_art"
const val DISABLE_ALBUM_ART = "disable_album_art"
const val PREFERRED_IMAGE_SIZE = "preferred_image_size"
const val ONLY_ALBUM_ARTISTS = "only_album_artists"
const val TRASH_MUSIC_FILES = "trash_music_files"
const val RECURSIVE_FOLDER_ACTIONS = "recursive_folder_actions"
const val ENABLE_HISTORY = "enable_history_playlist"
const val HISTORY_CUTOFF = "history_interval"
const val PROFILE_SECTIONS = "profile_sections"
const val PROFILE_HEADER_TINT = "profile_header_tint"
const val PROFILE_PAUSE_LISTENING_HISTORY = "profile_pause_listening_history"
const val LAST_ADDED_CUTOFF = "last_added_interval"
const val NOT_PLAYED_DAYS = "not_played_days"
const val IGNORE_SINGLES = "ignore_singles"
const val SHOW_TOTAL_DURATION = "show_total_duration"
const val WHITELIST_ENABLED = "whitelist_enabled"
const val BLACKLIST_ENABLED = "blacklist_enabled"
const val GHOST_MODE = "ghost_mode"
const val GHOST_MODE_ENABLED = "ghost_mode_enabled"
const val GHOST_FOLDERS = "ghost_folders"
const val GHOST_PIN_HASH = "ghost_pin_hash"
const val GHOST_PIN_SALT = "ghost_pin_salt"
const val AUTO_RESCAN_ON_MEDIA_MOUNT = "auto_rescan_on_media_mount"
const val SCAN_ON_START = "scan_on_start"
const val SCAN_VIDEOS_AS_AUDIO = "scan_videos_as_audio"
const val FULL_FILE_SCAN = "full_file_scan"
const val SAF_VOLUME_URIS = "saf_volume_uris"
const val LAST_LIBRARY_SCAN_TIME = "last_library_scan_time"
const val SETUP_WIZARD_COMPLETED = "setup_wizard_completed"
const val LIBRARY_RESCAN = "library_rescan"
const val SETUP_WIZARD = "setup_wizard"
const val ARTIST_MINIMUM_SONGS = "artist_minimum_songs"
const val ALBUM_MINIMUM_SONGS = "album_minimum_songs"
const val ALBUM_MERGE_ENABLED = "album_merge_enabled"
const val ALBUM_MERGE_FIELDS = "album_merge_fields"
const val TAG_SPLIT_SEPARATORS = "tag_split_separators"
const val TAG_SPLIT_CUSTOM_SEPARATORS = "tag_split_custom_separators"
const val TAG_SPLIT_DEFAULTS_MIGRATED = "tag_split_defaults_migrated"
const val MINIMUM_SONG_DURATION = "minimum_song_duration"
const val MAXIMUM_SONG_DURATION = "maximum_song_duration"
const val EXTRA_FORMATS_SCAN = "extra_formats_scan"
const val ENABLE_ROTATION_LOCK = "enable_rotation_lock"
const val SHOW_UNIMPORTANT_SETTINGS = "show_unimportant_settings"
const val STOP_WHEN_CLOSED_FROM_RECENTS = "stop_when_closed_from_recents"
const val SLEEP_TIMER_STOP_MUSIC_ONLY_IN_FOREGROUND = "sleep_timer_stop_music_only_in_foreground"
const val LANGUAGE_NAME = "language_name"
const val BACKUP_DATA = "backup_data"
const val RESTORE_DATA = "restore_data"
const val REMOVE_MISSING_SONGS = "remove_missing_songs"
const val UPDATE_SEARCH_MODE = "update_search_mode"
const val ONLY_WIFI = "update_only_wifi"
const val LAST_UPDATE_SEARCH = "last_update_search"
const val LAST_UPDATE_ID = "last_update_id"
const val EXPERIMENTAL_UPDATES = "experimental_updates"
const val START_DIRECTORY = "start_directory"
const val SAVED_ARTWORK_COPYRIGHT_NOTICE_SHOWN = "saved_artwork_copyright_notice_shown"
const val INSTAGRAM_STORY_INFO_SEEN = "instagram_story_info_seen"
const val BALANCE_OFF_CENTER_HINT_SHOWN = "balance_off_center_hint_shown"
const val PLAYBACK_DEATH_BATTERY_PROMPT_SHOWN = "playback_death_battery_prompt_shown"

const val INITIALIZED_BLACKLIST = "initialized_blacklist"
const val HIERARCHY_FOLDER_VIEW = "hierarchy_folder_view"
const val HIERARCHY_FOLDER_VIEW_MIGRATED = "hierarchy_folder_view_migrated"
const val NAVIGATION_RIBBON_DOWNLOADS_MIGRATED = "navigation_ribbon_downloads_migrated"
const val LAST_FOLDER_PATH = "last_folder_path"
const val SWIPE_ANYWHERE = "swipe_anywhere"
const val SWIPE_UP_QUEUE = "swipe_up_queue"
const val DISPLAY_NEXT_SONG = "display_next_song"
const val LOCKED_QUEUE = "locked_queue"
const val LOCKED_PLAYLISTS = "locked_playlists"
const val QUEUE_HEIGHT = "queue_height"
const val ACTIVE_NAMED_QUEUE_ID = "active_named_queue_id"
const val REMEMBER_TRACK_POSITION = "remember_track_position"
const val AUDIO_FOCUS_MODE = "audio_focus_mode"
const val SESSION_RECOVERY = "session_recovery"
const val PLAYBACK_DIAGNOSTICS = "playback_diagnostics"
const val LASTFM_LOGIN = "lastfm_login"
const val LISTENBRAINZ_LOGIN = "listenbrainz_login"
