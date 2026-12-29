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

package com.ssilencce.ui.screen.settings

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode
import androidx.compose.runtime.snapshotFlow
import androidx.core.content.edit
import androidx.core.graphics.drawable.toDrawable
import androidx.core.os.LocaleListCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SeekBarPreference
import androidx.preference.SwitchPreferenceCompat
import coil3.SingletonImageLoader
import com.google.android.material.color.DynamicColors
import com.ssilencce.BuildConfig
import com.ssilencce.R
import com.ssilencce.coil.CoverProvider
import com.ssilencce.core.model.AlbumMergeField
import com.ssilencce.core.model.TagSplitField
import com.ssilencce.core.model.TagSplitSeparator
import com.ssilencce.core.model.audiodevice.OutputDeviceFilter
import com.ssilencce.core.model.lyrics.LyricsViewSettings
import com.ssilencce.core.model.menu.MenuCustomizationGroup
import com.ssilencce.core.model.navigation.NavigationCustomizationPage
import com.ssilencce.core.model.player.NotificationStyle
import com.ssilencce.core.model.video.SongVideoDisplayMode
import com.ssilencce.core.sort.SortField
import com.ssilencce.data.download.DownloadsFeature
import com.ssilencce.data.local.LibraryRescan
import com.ssilencce.data.local.SongDurationFilterPolicy
import com.ssilencce.data.local.extra.ExtraFormatScanner
import com.ssilencce.data.local.lyrics.ai.AiLyricsSettingsStore
import com.ssilencce.data.local.room.InclExclDao
import com.ssilencce.data.model.lyrics.LyricsTranslationLanguages
import com.ssilencce.data.model.network.ScrobblingService
import com.ssilencce.extensions.files.getFormattedFileName
import com.ssilencce.extensions.hasR
import com.ssilencce.extensions.hasS
import com.ssilencce.extensions.isTablet
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.materialSharedAxis
import com.ssilencce.extensions.navigation.findActivityNavController
import com.ssilencce.extensions.requestContext
import com.ssilencce.extensions.showToast
import com.ssilencce.extensions.utilities.dateStr
import com.ssilencce.extensions.utilities.toEnum
import com.ssilencce.ui.component.base.FloatingChromePadding
import com.ssilencce.ui.component.feedback.AuroraFeedback
import com.ssilencce.ui.component.preferences.ProfileCardPreference
import com.ssilencce.ui.component.preferences.ProgressIndicatorPreference
import com.ssilencce.ui.component.preferences.SwitchWithButtonPreference
import com.ssilencce.ui.component.preferences.ThemePreference
import com.ssilencce.ui.component.preferences.dialog.ActionOnCoverPreferenceDialog
import com.ssilencce.ui.component.preferences.dialog.CategoriesPreferenceDialog
import com.ssilencce.ui.component.preferences.dialog.ClearQueueActionPreferenceDialog
import com.ssilencce.ui.component.preferences.dialog.ExtraInfoPreferenceDialog
import com.ssilencce.ui.component.preferences.dialog.HeadsetButtonMappingDialog
import com.ssilencce.ui.component.preferences.dialog.HeadsetDeviceFilterDialog
import com.ssilencce.ui.component.preferences.dialog.IgnoreKeywordsPreferenceDialog
import com.ssilencce.ui.component.preferences.dialog.LyricsFavoriteLanguagesDialog
import com.ssilencce.ui.component.preferences.dialog.MenuCustomizationDialog
import com.ssilencce.ui.component.preferences.dialog.NaturalSortFieldsDialog
import com.ssilencce.ui.component.preferences.dialog.NavigationCustomizationDialog
import com.ssilencce.ui.component.preferences.dialog.NotificationBackgroundColorDialog
import com.ssilencce.ui.component.preferences.dialog.NotificationButtonLayoutDialog
import com.ssilencce.ui.component.preferences.dialog.NowPlayingScreenPreferenceDialog
import com.ssilencce.ui.component.preferences.dialog.QuickAccessPreferenceDialog
import com.ssilencce.ui.component.preferences.dialog.SingleSelectionDialog
import com.ssilencce.ui.component.preferences.dialog.SongClickActionPreferenceDialog
import com.ssilencce.ui.component.preferences.dialog.TagSplitCustomSeparatorsDialog
import com.ssilencce.ui.component.preferences.dialog.titleRes
import com.ssilencce.ui.dialogs.MultiCheckDialog
import com.ssilencce.ui.dialogs.SongListInfoDialog
import com.ssilencce.ui.dialogs.library.BlacklistWhitelistDialog
import com.ssilencce.ui.screen.MainActivity
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.ui.screen.library.ReloadType
import com.ssilencce.ui.screen.lyrics.LyricsViewModel
import com.ssilencce.ui.screen.lyrics.ai.labelRes
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.screen.player.video.SongVideoActions
import com.ssilencce.ui.screen.profile.ARG_PROFILE_OPEN_EDIT
import com.ssilencce.ui.screen.profile.ProfileHeaderViewModel
import com.ssilencce.ui.screen.scrobbling.ScrobblingServiceLoginFragment
import com.ssilencce.ui.screen.settings.backup.BackupOptionsDialogFragment
import com.ssilencce.ui.screen.settings.backup.BackupShareDialogFragment
import com.ssilencce.ui.screen.setup.SetupWizardActivity
import com.ssilencce.ui.screen.update.UpdateSearchResult
import com.ssilencce.ui.screen.update.UpdateViewModel
import com.ssilencce.ui.theme.styleAuroraHierarchy
import com.ssilencce.util.ACCENT_COLOR
import com.ssilencce.util.ADD_EXTRA_CONTROLS
import com.ssilencce.util.ALBUM_MERGE_ENABLED
import com.ssilencce.util.ALBUM_MERGE_FIELDS
import com.ssilencce.util.AUDIO_FOCUS_MODE
import com.ssilencce.util.AURORA_APPEARANCE
import com.ssilencce.util.AudioFocusMode
import com.ssilencce.util.BACKUP_DATA
import com.ssilencce.util.BLACKLIST_ENABLED
import com.ssilencce.util.BLACK_THEME
import com.ssilencce.util.BackupContent
import com.ssilencce.util.BackupCreationResult
import com.ssilencce.util.BackupHelper
import com.ssilencce.util.CAST_DECODE_ON_DEVICE
import com.ssilencce.util.COVER_DOUBLE_TAP_ACTION
import com.ssilencce.util.COVER_LEFT_DOUBLE_TAP_ACTION
import com.ssilencce.util.COVER_LONG_PRESS_ACTION
import com.ssilencce.util.COVER_RIGHT_DOUBLE_TAP_ACTION
import com.ssilencce.util.COVER_SINGLE_TAP_ACTION
import com.ssilencce.util.DISABLE_ALBUM_ART
import com.ssilencce.util.DOWNLOADS_RESET_NOTICE
import com.ssilencce.util.ENABLE_ROTATION_LOCK
import com.ssilencce.util.EXTRA_FORMATS_SCAN
import com.ssilencce.util.FULL_FILE_SCAN
import com.ssilencce.util.GENERAL_THEME
import com.ssilencce.util.GHOST_MODE
import com.ssilencce.util.GhostMode
import com.ssilencce.util.HEADSET_BUTTON_MAPPING
import com.ssilencce.util.HEADSET_CLICK_DELAY_MS
import com.ssilencce.util.HEADSET_DEVICE_FILTER
import com.ssilencce.util.HEADSET_DEVICE_FILTER_ENABLED
import com.ssilencce.util.HEADSET_DOUBLE_CLICK_ACTION
import com.ssilencce.util.HEADSET_FOUR_PLUS_SEEK_FORWARD
import com.ssilencce.util.HEADSET_LONG_PRESS_ACTION
import com.ssilencce.util.HEADSET_SINGLE_CLICK_ACTION
import com.ssilencce.util.HEADSET_TRIPLE_CLICK_ACTION
import com.ssilencce.util.IGNORE_ARTICLES_WHEN_SORTING
import com.ssilencce.util.IGNORE_AUDIO_FOCUS
import com.ssilencce.util.IGNORE_MEDIA_STORE
import com.ssilencce.util.InsufficientFreeSpaceException
import com.ssilencce.util.LANGUAGE_NAME
import com.ssilencce.util.LASTFM_LOGIN
import com.ssilencce.util.LAST_ADDED_CUTOFF
import com.ssilencce.util.LIBRARY_CATEGORIES
import com.ssilencce.util.LIBRARY_RESCAN
import com.ssilencce.util.LISTENBRAINZ_LOGIN
import com.ssilencce.util.LYRICS_TRANSLATION_FAVORITE_LANGUAGES
import com.ssilencce.util.MATERIAL_YOU
import com.ssilencce.util.MAXIMUM_SONG_DURATION
import com.ssilencce.util.MINIMUM_SONG_DURATION
import com.ssilencce.util.NOTIFICATION_ALWAYS_EXPANDED
import com.ssilencce.util.NOTIFICATION_BACKGROUND_MODE
import com.ssilencce.util.NOTIFICATION_BUTTON_LAYOUT
import com.ssilencce.util.NOTIFICATION_CLASSIC_UP_NEXT
import com.ssilencce.util.NOTIFICATION_COMPACT_BUTTONS
import com.ssilencce.util.NOTIFICATION_CUSTOM_BACKGROUND_COLOR
import com.ssilencce.util.NOTIFICATION_EXPANDED_BUTTONS
import com.ssilencce.util.NOTIFICATION_REPLACE_CLOSE_WITH_ADD_TO_PLAYLIST
import com.ssilencce.util.NOTIFICATION_STYLE
import com.ssilencce.util.NOTIFICATION_USE_NOW_PLAYING_COLOR
import com.ssilencce.util.NOW_PLAYING_EXTRA_INFO
import com.ssilencce.util.NOW_PLAYING_QUICK_ACCESS
import com.ssilencce.util.NOW_PLAYING_SCREEN
import com.ssilencce.util.ON_CLEAR_QUEUE_ACTION
import com.ssilencce.util.ON_SONG_CLICK_ACTION
import com.ssilencce.util.PLAYBACK_DIAGNOSTICS
import com.ssilencce.util.PREFERRED_IMAGE_SIZE
import com.ssilencce.util.Preferences
import com.ssilencce.util.REMOVE_MISSING_SONGS
import com.ssilencce.util.RESTORE_DATA
import com.ssilencce.util.SCAN_VIDEOS_AS_AUDIO
import com.ssilencce.util.SETUP_WIZARD
import com.ssilencce.util.SHOW_UNIMPORTANT_SETTINGS
import com.ssilencce.util.SONG_LIST_INFO_FIELDS
import com.ssilencce.util.SORTING_IGNORE_KEYWORDS
import com.ssilencce.util.SORTING_NATURAL_FIELDS
import com.ssilencce.util.TAG_SPLIT_CUSTOM_SEPARATORS
import com.ssilencce.util.TAG_SPLIT_SEPARATORS
import com.ssilencce.util.TRASH_MUSIC_FILES
import com.ssilencce.util.UI_CUSTOMIZER
import com.ssilencce.util.USE_CUSTOM_FONT
import com.ssilencce.util.USE_FOLDER_ART
import com.ssilencce.util.WHITELIST_ENABLED
import com.ssilencce.util.WIDGET_IMAGE_CORNER_RADIUS
import com.ssilencce.util.WIDGET_THIRD_LINE_CONTENT
import com.ssilencce.util.backup.BackupExtra
import com.ssilencce.util.backup.BackupShareStaging
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import java.util.Locale

private const val CAST_SETTINGS_KEY = "cast_settings"
private const val STATE_BACKUP_EXTRAS = "state_backup_extras"
private const val AI_LYRICS_ENTRY_KEY = "ai_lyrics_settings"

/**
 * Restore feedback captured before the Settings activity is recreated and consumed once by the
 * recreated screen. Kept outside the fragment/saved state so later rotations do not repeat it.
 */
private object PendingRestoreFeedback {
    private val lock = Any()
    private var messageRes: Int? = null

    fun set(
        @StringRes resId: Int,
    ) {
        synchronized(lock) {
            messageRes = resId
        }
    }

    fun take(): Int? =
        synchronized(lock) {
            val resId = messageRes
            messageRes = null
            resId
        }
}

class AppearancePreferencesFragment : PreferenceScreenFragment() {
    private val playerViewModel: PlayerViewModel by activityViewModel()

    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        addPreferencesFromResource(R.xml.preferences_screen_appearance)
        findPreference<Preference>(UI_CUSTOMIZER)?.setOnPreferenceClickListener {
            findNavController().navigate(R.id.nav_ui_customizer)
            true
        }
        findPreference<ListPreference>("song_video_display_mode")?.setOnPreferenceChangeListener { _, newValue ->
            if (newValue == SongVideoDisplayMode.FullscreenBackground.name) {
                view?.post {
                    val song = playerViewModel.currentSong
                    if (song.id <= 0L) return@post
                    SongVideoActions.openAdjustIfFullscreenActive(
                        this@AppearancePreferencesFragment,
                        song,
                        SongVideoDisplayMode.FullscreenBackground,
                    )
                }
            }
            true
        }
    }
}

class NowPlayingPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        addPreferencesFromResource(R.xml.preferences_screen_now_playing)
    }
}

class LyricsPreferencesFragment : PreferenceScreenFragment() {
    private val aiLyricsSettingsStore: AiLyricsSettingsStore by inject()

    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        addPreferencesFromResource(R.xml.preferences_screen_lyrics)
        findPreference<Preference>(AI_LYRICS_ENTRY_KEY)?.setOnPreferenceClickListener {
            findNavController().navigate(R.id.nav_ai_lyrics_settings)
            true
        }
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        if (arguments?.getString(PreferenceScreenFragment.ARG_SCROLL_TO_PREFERENCE) == AI_LYRICS_ENTRY_KEY) {
            arguments?.remove(PreferenceScreenFragment.ARG_SCROLL_TO_PREFERENCE)
            view.post {
                if (isAdded) {
                    findNavController().navigate(R.id.nav_ai_lyrics_settings)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateAiLyricsSummary()
    }

    private fun updateAiLyricsSummary() {
        val preference = findPreference<Preference>(AI_LYRICS_ENTRY_KEY) ?: return
        val settings = aiLyricsSettingsStore.load()
        preference.summary =
            if (settings.enabled) {
                getString(
                    R.string.ai_lyrics_summary_enabled,
                    getString(settings.transcriptionPreset.labelRes()),
                    settings.transcriptionModel,
                )
            } else {
                getString(R.string.ai_lyrics_summary)
            }
    }
}

class PlaybackPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        addPreferencesFromResource(R.xml.preferences_screen_playback)
        if (!resources.getBoolean(R.bool.enable_cast_playback)) {
            findPreference<Preference>(CAST_DECODE_ON_DEVICE)?.isVisible = false
            findPreference<Preference>(CAST_SETTINGS_KEY)?.let { preferenceScreen?.removePreference(it) }
        }
    }
}

class LibraryPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        addPreferencesFromResource(R.xml.preferences_screen_library)

        findPreference<Preference>(TagSplitField.Composer.preferenceKey)?.isVisible = hasR()
        findPreference<Preference>(TagSplitField.Genre.preferenceKey)?.isVisible = hasR()

        findPreference<SeekBarPreference>(MAXIMUM_SONG_DURATION)?.setOnPreferenceChangeListener { _, newValue ->
            val maximum = newValue as? Int ?: return@setOnPreferenceChangeListener false
            if (!SongDurationFilterPolicy.isValidRange(Preferences.minimumSongDuration, maximum)) {
                showToast(R.string.duration_filter_range_invalid)
                false
            } else {
                true
            }
        }

        findPreference<SeekBarPreference>(MINIMUM_SONG_DURATION)?.setOnPreferenceChangeListener { _, newValue ->
            val minimum = newValue as? Int ?: return@setOnPreferenceChangeListener false
            if (!SongDurationFilterPolicy.isValidRange(minimum, Preferences.maximumSongDuration)) {
                showToast(R.string.duration_filter_range_invalid)
                false
            } else {
                true
            }
        }
    }
}

class NetworkPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        addPreferencesFromResource(R.xml.preferences_screen_network)
    }
}

class DownloadsPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        // Legacy single folder switch -> two switches (run-12 fw2): migrate
        // before inflation so both switches bind the migrated values.
        Preferences.migrateDownloadsFolderPreferences()
        addPreferencesFromResource(R.xml.preferences_screen_downloads)
        findPreference<Preference>(DOWNLOADS_RESET_NOTICE)?.setOnPreferenceClickListener {
            Preferences.downloadsNoticeShown = false
            showToast(R.string.downloads_notice_reset_done)
            true
        }
    }
}

class AdvancedPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        addPreferencesFromResource(R.xml.preferences_screen_advanced)
        findPreference<Preference>(PLAYBACK_DIAGNOSTICS)?.setOnPreferenceClickListener {
            if (childFragmentManager.findFragmentByTag(PlaybackDiagnosticsDialog.TAG) == null) {
                PlaybackDiagnosticsDialog().show(childFragmentManager, PlaybackDiagnosticsDialog.TAG)
            }
            true
        }
    }
}

open class PreferenceScreenFragment :
    PreferenceFragmentCompat(),
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val lyricsViewModel: LyricsViewModel by activityViewModel()
    private val updateViewModel: UpdateViewModel by activityViewModel()
    private val profileHeaderViewModel: ProfileHeaderViewModel by viewModel()

    private val importFontLauncher: ActivityResultLauncher<Array<String>> =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                lyricsViewModel
                    .importCustomFont(requireContext(), uri)
                    .observe(viewLifecycleOwner) { success ->
                        if (success) {
                            showToast(R.string.font_imported_successfully)
                        } else {
                            showToast(R.string.could_not_import_font)
                        }
                    }
            }
        }

    @OptIn(DelicateCoroutinesApi::class)
    private val createBackupLauncher: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/*")) { uri ->
            if (uri != null) {
                val appContext = requireContext().applicationContext
                GlobalScope.launch {
                    when (val result = BackupHelper.createBackupFile(appContext, uri, pendingBackupExtras)) {
                        is BackupCreationResult.Success -> {
                            val stageResult = BackupShareStaging.stageFromSaf(appContext, uri)
                            withContext(Dispatchers.Main) {
                                if (result.skippedMediaFiles.isNotEmpty()) {
                                    appContext.showToast(
                                        appContext.getString(
                                            R.string.backup_successful_with_skipped,
                                            result.skippedMediaFiles.size,
                                        ),
                                    )
                                }
                                when (stageResult) {
                                    is BackupShareStaging.StageResult.Staged -> {
                                        showManualBackupResult(appContext, stageResult.backup)
                                    }

                                    BackupShareStaging.StageResult.TooLarge -> {
                                        appContext.showToast(R.string.backup_saved_too_large_to_share)
                                    }

                                    BackupShareStaging.StageResult.Failed -> {
                                        appContext.showToast(R.string.backup_saved_share_unavailable)
                                    }
                                }
                            }
                        }

                        is BackupCreationResult.Failure -> {
                            withContext(Dispatchers.Main) {
                                val messageRes =
                                    if (result.throwable is InsufficientFreeSpaceException) {
                                        R.string.backup_failed_no_space
                                    } else {
                                        R.string.backup_failed
                                    }
                                appContext.showToast(messageRes)
                            }
                        }
                    }
                }
            }
        }

    @OptIn(DelicateCoroutinesApi::class)
    private val selectBackupLauncher: ActivityResultLauncher<Array<String>> =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { selection ->
            if (selection != null) {
                val items =
                    BackupContent.entries.map {
                        getString(it.titleRes)
                    }
                val multiCheckDialog =
                    MultiCheckDialog
                        .Builder(requireContext())
                        .title(R.string.select_content_to_restore)
                        .items(items)
                        .createDialog { _, whichPos, _ ->
                            val content =
                                BackupContent.entries.filterIndexed { i, _ ->
                                    whichPos.contains(i)
                                }
                            val context = requireContext()
                            val hostActivity = activity
                            GlobalScope.launch {
                                val result = BackupHelper.restoreBackup(context, selection, content)
                                withContext(Dispatchers.Main) {
                                    if (result.requiresRecreate &&
                                        hostActivity != null &&
                                        !hostActivity.isFinishing &&
                                        !hostActivity.isDestroyed
                                    ) {
                                        PendingRestoreFeedback.set(result.messageRes)
                                        hostActivity.recreate()
                                    } else {
                                        AuroraFeedback.show(result.messageRes)
                                    }
                                }
                            }
                            true
                        }
                multiCheckDialog.show(childFragmentManager, "RESTORE_DIALOG")
            }
        }

    private val videoScanPermissionLauncher: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Preferences.scanVideosAsAudio = granted
            if (!isAdded || view == null) return@registerForActivityResult
            if (granted) {
                findPreference<SwitchPreferenceCompat>(SCAN_VIDEOS_AS_AUDIO)?.isChecked = true
                rescanSupplementaryLibrary(showResult = true)
            } else {
                showToast(R.string.scan_videos_permission_denied)
            }
        }

    private val preferences: SharedPreferences by inject()
    private val downloadsFeature: DownloadsFeature by inject()
    private val affectedCategories = hashMapOf<Preference, Boolean>()
    private var pendingBackupExtras: Set<BackupExtra> = BackupExtra.entries.filter { it.includedByDefault }.toSet()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingBackupExtras =
            savedInstanceState
                ?.getStringArrayList(STATE_BACKUP_EXTRAS)
                ?.mapNotNullTo(mutableSetOf()) { name -> BackupExtra.entries.firstOrNull { it.name == name } }
                ?: BackupExtra.entries.filter { it.includedByDefault }.toSet()
        childFragmentManager.setFragmentResultListener(BackupOptionsDialogFragment.RESULT_KEY, this) { _, result ->
            val selected = result.getStringArrayList(BackupOptionsDialogFragment.RESULT_EXTRAS).orEmpty()
            pendingBackupExtras = BackupExtra.entries.filter { it.name in selected }.toSet()
            createBackupLauncher.launch(
                getFormattedFileName(
                    "Backup",
                    BackupHelper.BACKUP_EXTENSION,
                ),
            )
        }
        childFragmentManager.setFragmentResultListener(RESCAN_CONFIRM_REQUEST, this) { _, _ ->
            rescanLibrary()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putStringArrayList(STATE_BACKUP_EXTRAS, ArrayList(pendingBackupExtras.map { it.name }))
        super.onSaveInstanceState(outState)
    }

    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        addPreferencesFromResource(R.xml.preferences)
        findPreference<Preference>("downloads")?.isVisible = downloadsFeature.isAvailable
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        preferences.registerOnSharedPreferenceChangeListener(this)
        libraryViewModel.getMiniPlayerMargin().observe(viewLifecycleOwner) {
            applyContentBottomPadding()
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            snapshotFlow { (requireActivity() as MainActivity).navigationHeightWithInsets }.collect {
                applyContentBottomPadding()
            }
        }
        setDivider(Color.TRANSPARENT.toDrawable())
        materialSharedAxis(view)
        preparePreferences()
        styleAuroraHierarchy(view)
        arguments?.getString(ARG_SCROLL_TO_PREFERENCE)?.let { preferenceKey ->
            listView.post {
                findPreference<Preference>(preferenceKey)?.let { scrollToPreference(it) }
            }
        }
    }

    private fun applyContentBottomPadding() {
        val activity = requireActivity() as MainActivity
        FloatingChromePadding.applyToContent(
            recyclerView = listView,
            resources = resources,
            navigationHeightWithInsets = activity.navigationHeightWithInsets,
            margin = libraryViewModel.getMiniPlayerMargin().value,
            searchAccessoryHeight = activity.bottomSearchAccessoryHeight,
        )
    }

    override fun onResume() {
        super.onResume()
        showPendingRestoreFeedback()
        findPreference<Preference>(GHOST_MODE)?.summary = ghostModeSummary()
        if (findPreference<ProfileCardPreference>(ProfileCardPreference.KEY) != null) {
            profileHeaderViewModel.refresh()
        }
    }

    private fun showPendingRestoreFeedback() {
        val messageRes = PendingRestoreFeedback.take() ?: return
        Handler(Looper.getMainLooper()).post {
            AuroraFeedback.show(messageRes)
        }
    }

    fun preparePreferences() {
        findPreference<ProfileCardPreference>(ProfileCardPreference.KEY)?.apply {
            viewModel = profileHeaderViewModel
            onOpenProfile = ::openProfile
        }
        // Aurora ignores the saved theme and black toggles but honours the interactive accent.
        listOf(GENERAL_THEME, MATERIAL_YOU, BLACK_THEME).forEach { key ->
            findPreference<Preference>(key)?.isEnabled = !Preferences.isAuroraAppearance
        }
        findPreference<Preference>("about")?.summary =
            getString(R.string.about_summary, BuildConfig.VERSION_NAME)

        findPreference<Preference>(ACCENT_COLOR)?.apply {
            setOnPreferenceClickListener {
                AccentColorDialog().show(childFragmentManager, AccentColorDialog.TAG)
                true
            }
        }
        onUpdateAccentColor()
        onUpdateAlbumMerge()
        onUpdateTagSplit()

        findPreference<Preference>(NOTIFICATION_CUSTOM_BACKGROUND_COLOR)?.apply {
            setOnPreferenceClickListener {
                NotificationBackgroundColorDialog().show(
                    childFragmentManager,
                    NotificationBackgroundColorDialog.TAG,
                )
                true
            }
        }

        findPreference<Preference>("battery")?.apply {
            setOnPreferenceClickListener {
                findNavController().navigate(R.id.nav_battery_preferences)
                true
            }
        }

        findPreference<ThemePreference>(GENERAL_THEME)?.apply {
            customCallback =
                object : ThemePreference.Callback {
                    override fun onThemeSelected(themeName: String) {
                        Preferences.generalTheme = themeName
                        setDefaultNightMode(Preferences.getDayNightMode(themeName))
                        restartActivity()
                    }
                }
        }

        findPreference<Preference>(BLACK_THEME)?.apply {
            setOnPreferenceChangeListener { _, newValue ->
                val themeName = Preferences.getGeneralTheme((newValue as Boolean))
                setDefaultNightMode(Preferences.getDayNightMode(themeName))
                requireActivity().recreate()
                true
            }
        }

        findPreference<Preference>(MATERIAL_YOU)?.apply {
            isVisible = hasS()
            setOnPreferenceChangeListener { _, newValue ->
                val activity = requireActivity()
                if (newValue as Boolean) {
                    DynamicColors.applyToActivityIfAvailable(activity)
                }
                activity.recreate()
                true
            }
        }

        findPreference<Preference>(USE_CUSTOM_FONT)?.setOnPreferenceChangeListener { _, _ ->
            requireActivity().recreate()
            true
        }

        findPreference<Preference>(WIDGET_IMAGE_CORNER_RADIUS)?.isVisible = hasS()
        findPreference<Preference>(ADD_EXTRA_CONTROLS)?.isVisible = !resources.isTablet

        findPreference<Preference>(LyricsViewSettings.Key.BLUR_EFFECT)
            ?.isVisible = hasS()

        findPreference<Preference>(LyricsViewSettings.Key.SELECTED_CUSTOM_FONT)
            ?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                importFontLauncher.launch(
                    arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf"),
                )
                true
            }

        findPreference<Preference>(LYRICS_TRANSLATION_FAVORITE_LANGUAGES)?.apply {
            setOnPreferenceClickListener {
                if (childFragmentManager.findFragmentByTag(LyricsFavoriteLanguagesDialog.TAG) == null) {
                    LyricsFavoriteLanguagesDialog()
                        .show(childFragmentManager, LyricsFavoriteLanguagesDialog.TAG)
                }
                true
            }
            onUpdateLyricsTranslationFavorites(this)
        }

        findPreference<Preference>("clear_lyrics")
            ?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                lyricsViewModel.deleteLyrics()
                showToast(R.string.lyrics_cleared)
                true
            }

        if (!hasR()) {
            findPreference<Preference>(TRASH_MUSIC_FILES)?.isVisible = false
        }

        findPreference<Preference>(LAST_ADDED_CUTOFF)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                libraryViewModel.forceReload(ReloadType.Suggestions)
                true
            }

        findPreference<SwitchWithButtonPreference>(WHITELIST_ENABLED)?.apply {
            setButtonPressedListener(
                object : SwitchWithButtonPreference.OnButtonPressedListener {
                    override fun onButtonPressed() {
                        showLibraryFolderSelector(InclExclDao.WHITELIST)
                    }
                },
            )
        }

        findPreference<SwitchWithButtonPreference>(BLACKLIST_ENABLED)?.apply {
            setButtonPressedListener(
                object : SwitchWithButtonPreference.OnButtonPressedListener {
                    override fun onButtonPressed() {
                        showLibraryFolderSelector(InclExclDao.BLACKLIST)
                    }
                },
            )
        }

        findPreference<Preference>(GHOST_MODE)?.summary = ghostModeSummary()

        findPreference<Preference>(LIBRARY_RESCAN)?.apply {
            setOnPreferenceClickListener {
                confirmLibraryRescan()
                true
            }
        }

        findPreference<Preference>(EXTRA_FORMATS_SCAN)?.setOnPreferenceChangeListener { _, newValue ->
            val enabled = newValue == true
            Preferences.extraFormatsScanEnabled = enabled
            rescanSupplementaryLibrary(showResult = enabled)
            true
        }

        findPreference<Preference>(FULL_FILE_SCAN)?.setOnPreferenceChangeListener { _, newValue ->
            val enabled = newValue == true
            Preferences.fullFileScanEnabled = enabled
            rescanSupplementaryLibrary(showResult = enabled)
            true
        }

        findPreference<Preference>(SCAN_VIDEOS_AS_AUDIO)?.setOnPreferenceChangeListener { _, newValue ->
            val enabled = newValue == true
            if (!enabled) {
                Preferences.scanVideosAsAudio = false
                rescanSupplementaryLibrary(showResult = false)
                return@setOnPreferenceChangeListener true
            }
            if (ExtraFormatScanner.hasVideoScanPermission(requireContext())) {
                Preferences.scanVideosAsAudio = true
                rescanSupplementaryLibrary(showResult = true)
                true
            } else {
                videoScanPermissionLauncher.launch(ExtraFormatScanner.videoScanPermission())
                false
            }
        }

        findPreference<Preference>(SETUP_WIZARD)?.apply {
            setOnPreferenceClickListener {
                startActivity(
                    Intent(requireContext(), SetupWizardActivity::class.java)
                        .putExtra(SetupWizardActivity.EXTRA_FROM_SETTINGS, true),
                )
                true
            }
        }

        findPreference<Preference>(IGNORE_MEDIA_STORE)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                clearImageLoaderCache()
                true
            }

        findPreference<Preference>(PREFERRED_IMAGE_SIZE)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                clearImageLoaderCache()
                true
            }

        findPreference<Preference>(USE_FOLDER_ART)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                clearImageLoaderCache()
                true
            }

        findPreference<Preference>(LANGUAGE_NAME)?.setOnPreferenceChangeListener { _, newValue ->
            val languageTag = (newValue as? String)
            if (languageTag == null || languageTag == "auto") {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
            } else {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
            }
            true
        }

        findPreference<Preference>(BACKUP_DATA)?.setOnPreferenceClickListener {
            if (childFragmentManager.findFragmentByTag(BackupOptionsDialogFragment.TAG) == null) {
                BackupOptionsDialogFragment
                    .newInstance()
                    .show(childFragmentManager, BackupOptionsDialogFragment.TAG)
            }
            true
        }

        findPreference<Preference>(RESTORE_DATA)?.setOnPreferenceClickListener {
            selectBackupLauncher.launch(arrayOf("application/*"))
            true
        }

        findPreference<Preference>(ENABLE_ROTATION_LOCK)?.isVisible = !resources.isTablet

        findPreference<ListPreference>(AUDIO_FOCUS_MODE)?.apply {
            if (Preferences.audioFocusMode != AudioFocusMode.fromPreference(value)) {
                value = Preferences.audioFocusMode.name
            }
            setOnPreferenceChangeListener { _, _ ->
                preferences.edit { putBoolean(IGNORE_AUDIO_FOCUS, false) }
                true
            }
        }

        val updateSearchPreference = findPreference<ProgressIndicatorPreference>("search_for_update")
        if (updateSearchPreference != null) {
            updateSearchPreference.onPreferenceClickListener =
                Preference.OnPreferenceClickListener {
                    updateViewModel.searchForUpdate(true)
                    true
                }

            updateViewModel.updateEventObservable.observe(viewLifecycleOwner) {
                val result = it.peekContent()
                when (result.state) {
                    UpdateSearchResult.State.Searching -> {
                        updateSearchPreference.showProgressIndicator()
                        updateSearchPreference.isEnabled = false
                        updateSearchPreference.summary = getString(R.string.checking_please_wait)
                    }

                    UpdateSearchResult.State.Completed,
                    UpdateSearchResult.State.Failed,
                    -> {
                        updateSearchState(updateSearchPreference, result.executedAtMillis)
                    }

                    else -> {
                        updateSearchState(updateSearchPreference, Preferences.lastUpdateSearch)
                    }
                }
            }
        }

        onUpdateNowPlayingScreen()
        onUpdateCoverActions()
        onUpdateQuickAccess()
        onUpdateMenuCustomization()
        onUpdateHeadsetMapping()
        onUpdateHeadsetDeviceFilter()
        onUpdateNotificationButtons()
        onUpdateNotificationAppearance()
        onUpdateQueuePreferences()
        onUpdateSortingIgnoreKeywords()
        onUpdateNaturalSortFields()
        onUpdateSongListInfo()
        applyUnimportantSettingsVisibility()
    }

    private fun openProfile(create: Boolean) {
        findActivityNavController(R.id.fragment_container)
            .navigate(R.id.nav_profile, bundleOf(ARG_PROFILE_OPEN_EDIT to create))
    }

    private fun applyUnimportantSettingsVisibility() {
        val screen = preferenceScreen ?: return
        SettingsVisibilityPolicy.apply(
            screen = screen,
            showUnimportant = Preferences.showUnimportantSettings,
            affectedCategories = affectedCategories,
        )
    }

    private fun onUpdateAccentColor() {
        findPreference<Preference>(ACCENT_COLOR)?.summary =
            if (Preferences.accentColor == 0) {
                getString(R.string.accent_color_summary_default)
            } else {
                getString(
                    R.string.accent_color_summary_custom,
                    String.format(Locale.ROOT, "#%06X", 0xFFFFFF and Preferences.accentColor),
                )
            }
    }

    private fun showManualBackupResult(
        appContext: Context,
        staged: BackupShareStaging.StagedBackup,
    ) {
        if (!isAdded || view == null || childFragmentManager.isStateSaved) {
            appContext.showToast(R.string.backup_successful)
            return
        }
        try {
            BackupShareDialogFragment
                .newInstance(staged.uri, staged.file, staged.displayName)
                .show(childFragmentManager, BackupShareDialogFragment.TAG)
        } catch (error: IllegalStateException) {
            Log.e("Settings", "Could not show the backup share dialog", error)
            appContext.showToast(R.string.backup_successful)
        }
    }

    @Suppress("DEPRECATION")
    override fun onDisplayPreferenceDialog(preference: Preference) {
        val navigationPage = NavigationCustomizationPage.fromPreferenceKey(preference.key)
        if (navigationPage != null) {
            NavigationCustomizationDialog
                .newInstance(navigationPage)
                .show(childFragmentManager, NavigationCustomizationDialog.TAG)
            return
        }
        val menuCustomizationGroup = MenuCustomizationGroup.fromPreferenceKey(preference.key)
        if (menuCustomizationGroup != null) {
            MenuCustomizationDialog
                .newInstance(menuCustomizationGroup)
                .show(childFragmentManager, MenuCustomizationDialog.TAG)
            return
        }
        if (preference is ListPreference) {
            val dialogFragment = SingleSelectionDialog.newInstance(preference.key)
            dialogFragment.setTargetFragment(this, 0)
            dialogFragment.show(parentFragmentManager, "androidx.preference.PreferenceFragment.DIALOG")
        } else {
            val dialogFragment: DialogFragment? =
                when (preference.key) {
                    LIBRARY_CATEGORIES -> CategoriesPreferenceDialog()

                    NOW_PLAYING_SCREEN -> NowPlayingScreenPreferenceDialog()

                    NOW_PLAYING_EXTRA_INFO -> ExtraInfoPreferenceDialog.nowPlaying(requireContext())

                    NOW_PLAYING_QUICK_ACCESS -> QuickAccessPreferenceDialog()

                    WIDGET_THIRD_LINE_CONTENT -> ExtraInfoPreferenceDialog.appWidgets(requireContext())

                    ON_SONG_CLICK_ACTION -> SongClickActionPreferenceDialog()

                    ON_CLEAR_QUEUE_ACTION -> ClearQueueActionPreferenceDialog()

                    HEADSET_BUTTON_MAPPING -> HeadsetButtonMappingDialog()

                    HEADSET_DEVICE_FILTER -> HeadsetDeviceFilterDialog()

                    NOTIFICATION_BUTTON_LAYOUT -> NotificationButtonLayoutDialog()

                    SORTING_IGNORE_KEYWORDS -> IgnoreKeywordsPreferenceDialog()

                    SORTING_NATURAL_FIELDS -> NaturalSortFieldsDialog()

                    SONG_LIST_INFO_FIELDS -> SongListInfoDialog.newInstance(Preferences.songListInfoFields)

                    TAG_SPLIT_CUSTOM_SEPARATORS -> TagSplitCustomSeparatorsDialog()

                    COVER_DOUBLE_TAP_ACTION,
                    COVER_SINGLE_TAP_ACTION,
                    COVER_LONG_PRESS_ACTION,
                    COVER_LEFT_DOUBLE_TAP_ACTION,
                    COVER_RIGHT_DOUBLE_TAP_ACTION,
                    -> ActionOnCoverPreferenceDialog.newInstance(preference.key, preference.title.toString())

                    LASTFM_LOGIN -> ScrobblingServiceLoginFragment.create(ScrobblingService.Lastfm)

                    LISTENBRAINZ_LOGIN -> ScrobblingServiceLoginFragment.create(ScrobblingService.ListenBrainz)

                    else -> null
                }
            if (dialogFragment != null) {
                dialogFragment.show(childFragmentManager, "androidx.preference.PreferenceFragment.DIALOG")
            } else {
                super.onDisplayPreferenceDialog(preference)
            }
        }
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        val settingsScreen = preference.key.toEnum<SettingsScreen>()
        return when {
            settingsScreen != null -> {
                findNavController().navigate(settingsScreen.navAction)
                true
            }

            preference.key == "about" -> {
                findActivityNavController(R.id.fragment_container).navigate(R.id.nav_about)
                true
            }

            preference.key == REMOVE_MISSING_SONGS -> {
                RemoveMissingSongsDialog().show(childFragmentManager, RemoveMissingSongsDialog.TAG)
                true
            }

            preference.key == GHOST_MODE -> {
                findNavController().navigate(R.id.nav_ghost_settings)
                true
            }

            else -> {
                super.onPreferenceTreeClick(preference)
            }
        }
    }

    override fun onSharedPreferenceChanged(
        preferences: SharedPreferences,
        key: String?,
    ) {
        if (!isAdded || view == null) return
        when (key) {
            AURORA_APPEARANCE -> {
                setDefaultNightMode(Preferences.getDayNightMode())
                requireActivity().recreate()
            }

            ACCENT_COLOR -> {
                onUpdateAccentColor()
                requireActivity().recreate()
            }

            SHOW_UNIMPORTANT_SETTINGS -> {
                applyUnimportantSettingsVisibility()
            }

            DISABLE_ALBUM_ART -> {
                clearImageLoaderCache()
                requireActivity().recreate()
            }

            NOW_PLAYING_SCREEN -> {
                onUpdateNowPlayingScreen()
            }

            COVER_DOUBLE_TAP_ACTION,
            COVER_SINGLE_TAP_ACTION,
            COVER_LEFT_DOUBLE_TAP_ACTION,
            COVER_RIGHT_DOUBLE_TAP_ACTION,
            COVER_LONG_PRESS_ACTION,
            -> {
                onUpdateCoverActions()
            }

            NOW_PLAYING_QUICK_ACCESS -> {
                onUpdateQuickAccess()
            }

            ON_SONG_CLICK_ACTION,
            ON_CLEAR_QUEUE_ACTION,
            -> {
                onUpdateQueuePreferences()
            }

            HEADSET_SINGLE_CLICK_ACTION,
            HEADSET_DOUBLE_CLICK_ACTION,
            HEADSET_TRIPLE_CLICK_ACTION,
            HEADSET_LONG_PRESS_ACTION,
            HEADSET_FOUR_PLUS_SEEK_FORWARD,
            HEADSET_CLICK_DELAY_MS,
            -> {
                onUpdateHeadsetMapping()
            }

            HEADSET_DEVICE_FILTER_ENABLED,
            HEADSET_DEVICE_FILTER,
            -> {
                onUpdateHeadsetDeviceFilter()
            }

            IGNORE_ARTICLES_WHEN_SORTING,
            SORTING_IGNORE_KEYWORDS,
            -> {
                onUpdateSortingIgnoreKeywords()
            }

            SORTING_NATURAL_FIELDS -> {
                onUpdateNaturalSortFields()
                libraryViewModel.reloadAll()
            }

            ALBUM_MERGE_ENABLED,
            ALBUM_MERGE_FIELDS,
            -> {
                onUpdateAlbumMerge()
                libraryViewModel.reloadAll()
            }

            SONG_LIST_INFO_FIELDS -> {
                onUpdateSongListInfo()
            }

            LYRICS_TRANSLATION_FAVORITE_LANGUAGES -> {
                findPreference<Preference>(LYRICS_TRANSLATION_FAVORITE_LANGUAGES)?.let(::onUpdateLyricsTranslationFavorites)
            }

            TAG_SPLIT_SEPARATORS,
            TAG_SPLIT_CUSTOM_SEPARATORS,
            TagSplitField.Artist.preferenceKey,
            TagSplitField.AlbumArtist.preferenceKey,
            TagSplitField.Composer.preferenceKey,
            TagSplitField.Genre.preferenceKey,
            -> {
                onUpdateTagSplit()
                libraryViewModel.reloadAll()
            }

            NOTIFICATION_COMPACT_BUTTONS,
            NOTIFICATION_EXPANDED_BUTTONS,
            -> {
                onUpdateNotificationButtons()
            }

            NOTIFICATION_STYLE -> {
                onUpdateNotificationAppearance()
                onUpdateNotificationButtons()
            }

            NOTIFICATION_CUSTOM_BACKGROUND_COLOR,
            NOTIFICATION_USE_NOW_PLAYING_COLOR,
            -> {
                onUpdateNotificationAppearance()
            }

            else -> {
                if (MenuCustomizationGroup.fromPreferenceKey(key) != null) {
                    onUpdateMenuCustomization()
                }
            }
        }
    }

    private fun onUpdateNotificationButtons() {
        val style = Preferences.notificationStyle
        val classic = style == NotificationStyle.Classic
        findPreference<Preference>(NOTIFICATION_BUTTON_LAYOUT)?.apply {
            isEnabled = !classic
            summary =
                if (classic) {
                    getString(R.string.notification_button_layout_summary_classic)
                } else {
                    val names =
                        Preferences.notificationButtonLayoutForStyle(style).compact.map { getString(it.labelRes) }
                    if (names.isEmpty()) {
                        getString(R.string.notification_button_layout_summary)
                    } else {
                        getString(R.string.notification_button_layout_summary_value, names.joinToString(", "))
                    }
                }
        }
    }

    private fun onUpdateNotificationAppearance() {
        val style = Preferences.notificationStyle
        findPreference<Preference>(NOTIFICATION_STYLE)?.summary =
            when (style) {
                NotificationStyle.Classic -> {
                    getString(R.string.notification_style_summary_classic)
                }

                NotificationStyle.System -> {
                    getString(R.string.notification_style_summary_system)
                }

                else -> {
                    getString(
                        R.string.notification_style_summary_value,
                        getString(style.labelRes),
                    )
                }
            }
        val useNowPlayingColor = Preferences.notificationUseNowPlayingColor
        findPreference<Preference>(NOTIFICATION_USE_NOW_PLAYING_COLOR)?.isEnabled = style.isCustom
        listOf(
            NOTIFICATION_BACKGROUND_MODE,
            NOTIFICATION_CUSTOM_BACKGROUND_COLOR,
        ).forEach { key ->
            findPreference<Preference>(key)?.isEnabled = style.isCustom && !useNowPlayingColor
        }
        val fixedLayout = style == NotificationStyle.Classic
        findPreference<Preference>(NOTIFICATION_REPLACE_CLOSE_WITH_ADD_TO_PLAYLIST)?.isEnabled = !fixedLayout
        findPreference<Preference>(NOTIFICATION_ALWAYS_EXPANDED)?.isEnabled = style.supportsAlwaysExpanded
        findPreference<Preference>(NOTIFICATION_CLASSIC_UP_NEXT)?.isEnabled = fixedLayout
        val customColor = Preferences.notificationCustomBackgroundColor
        findPreference<Preference>(NOTIFICATION_CUSTOM_BACKGROUND_COLOR)?.summary =
            if (customColor == 0) {
                getString(R.string.notification_background_custom_summary)
            } else {
                getString(
                    R.string.notification_background_custom_summary_value,
                    String.format(Locale.ROOT, "#%06X", 0xFFFFFF and customColor),
                )
            }
    }

    private fun onUpdateNowPlayingScreen() {
        findPreference<Preference>(NOW_PLAYING_SCREEN)?.summary =
            getString(Preferences.nowPlayingScreen.titleRes)
    }

    private fun onUpdateCoverActions() {
        findPreference<Preference>(COVER_SINGLE_TAP_ACTION)?.summary =
            getString(Preferences.coverSingleTapAction.titleRes)

        findPreference<Preference>(COVER_DOUBLE_TAP_ACTION)?.summary =
            getString(Preferences.coverDoubleTapAction.titleRes)

        findPreference<Preference>(COVER_LEFT_DOUBLE_TAP_ACTION)?.summary =
            getString(Preferences.coverLeftDoubleTapAction.titleRes)

        findPreference<Preference>(COVER_RIGHT_DOUBLE_TAP_ACTION)?.summary =
            getString(Preferences.coverRightDoubleTapAction.titleRes)

        findPreference<Preference>(COVER_LONG_PRESS_ACTION)?.summary =
            getString(Preferences.coverLongPressAction.titleRes)
    }

    private fun onUpdateQuickAccess() {
        val count = Preferences.quickAccessActions.size
        findPreference<Preference>(NOW_PLAYING_QUICK_ACCESS)?.summary =
            if (count == 0) {
                getString(R.string.quick_access_actions_summary)
            } else {
                getString(R.string.quick_access_actions_summary_count, count)
            }
    }

    private fun onUpdateMenuCustomization() {
        MenuCustomizationGroup.entries.forEach { group ->
            val state = Preferences.menuCustomization(group)
            val enabledCount = group.items.count { state.isEnabled(it.key) }
            findPreference<Preference>(group.preferenceKey)?.summary =
                if (enabledCount == group.items.size) {
                    getString(R.string.menu_customization_all_shown)
                } else {
                    getString(R.string.menu_customization_count, enabledCount, group.items.size)
                }
        }
    }

    private fun onUpdateHeadsetMapping() {
        findPreference<Preference>(HEADSET_BUTTON_MAPPING)?.summary =
            getString(
                R.string.headset_button_mapping_summary,
                getString(Preferences.headsetSingleClickAction.titleRes),
                getString(Preferences.headsetDoubleClickAction.titleRes),
                getString(Preferences.headsetTripleClickAction.titleRes),
                getString(Preferences.headsetLongPressAction.titleRes),
            )
    }

    private fun onUpdateHeadsetDeviceFilter() {
        val tokens = Preferences.headsetDeviceFilterTokens
        findPreference<Preference>(HEADSET_DEVICE_FILTER)?.summary =
            if (!Preferences.headsetDeviceFilterEnabled || tokens.isEmpty()) {
                getString(R.string.headset_device_filter_summary_default)
            } else {
                getString(
                    R.string.headset_device_filter_summary_selected,
                    OutputDeviceFilter.selectionCount(tokens),
                )
            }
    }

    private fun onUpdateQueuePreferences() {
        findPreference<Preference>(ON_SONG_CLICK_ACTION)
            ?.summary = getString(Preferences.songClickAction.titleRes)
        findPreference<Preference>(ON_CLEAR_QUEUE_ACTION)
            ?.summary = getString(Preferences.clearQueueAction.titleRes)
    }

    private fun onUpdateAlbumMerge() {
        val selected = Preferences.albumMergeFields
        findPreference<Preference>(ALBUM_MERGE_FIELDS)?.summary =
            if (selected.isEmpty()) {
                getString(R.string.album_merge_fields_summary)
            } else {
                val labels =
                    AlbumMergeField.entries
                        .filter { it in selected }
                        .joinToString(", ") { getString(it.titleRes) }
                getString(R.string.album_merge_fields_summary_selected, labels)
            }
    }

    private fun onUpdateTagSplit() {
        val separators = Preferences.tagSplitSettings.separators
        val labels =
            TagSplitSeparator.entries
                .filter { it.token in separators }
                .map { getString(it.labelRes) }
        val customCount = Preferences.tagSplitCustomSeparators.size
        val selectedLabels =
            if (customCount == 0) {
                labels
            } else {
                labels + getString(R.string.tag_split_custom_separators_summary_count, customCount)
            }
        findPreference<Preference>(TAG_SPLIT_SEPARATORS)?.summary =
            if (selectedLabels.isEmpty()) {
                getString(R.string.tag_split_separators_summary)
            } else {
                getString(R.string.tag_split_separators_summary_selected, selectedLabels.joinToString(", "))
            }
        findPreference<Preference>(TAG_SPLIT_CUSTOM_SEPARATORS)?.summary =
            if (customCount == 0) {
                getString(R.string.tag_split_custom_separators_summary)
            } else {
                getString(R.string.tag_split_custom_separators_summary_count, customCount)
            }
    }

    private fun onUpdateSortingIgnoreKeywords() {
        val count = Preferences.sortingIgnoreKeywords.size
        findPreference<Preference>(SORTING_IGNORE_KEYWORDS)?.summary =
            if (count == 0) {
                getString(R.string.sorting_ignore_keywords_summary)
            } else {
                getString(R.string.sorting_ignore_keywords_summary_count, count)
            }
    }

    private fun onUpdateNaturalSortFields() {
        val selected = Preferences.sortingNaturalFields
        val summary =
            when {
                selected.size == SortField.entries.size -> {
                    getString(R.string.natural_sort_fields_summary_all)
                }

                selected.isEmpty() -> {
                    getString(R.string.natural_sort_fields_summary_none)
                }

                else -> {
                    getString(
                        R.string.natural_sort_fields_summary_selected,
                        SortField.entries
                            .filter { it in selected }
                            .joinToString(", ") { getString(it.titleRes) },
                    )
                }
            }
        findPreference<Preference>(SORTING_NATURAL_FIELDS)?.summary = summary
    }

    private fun onUpdateLyricsTranslationFavorites(preference: Preference) {
        val languages = Preferences.lyricsTranslationFavoriteLanguages
        preference.summary =
            if (languages.isEmpty()) {
                getString(R.string.lyrics_translation_favorite_languages_summary)
            } else {
                getString(
                    R.string.lyrics_translation_favorite_languages_summary_selected,
                    languages.joinToString(", ") { LyricsTranslationLanguages.displayName(it) },
                )
            }
    }

    private fun onUpdateSongListInfo() {
        val fields = Preferences.songListInfoFields
        findPreference<Preference>(SONG_LIST_INFO_FIELDS)?.summary =
            if (fields.isEmpty()) {
                getString(R.string.song_list_info_fields_summary)
            } else {
                getString(
                    R.string.song_list_info_fields_summary_value,
                    fields.joinToString(", ") { getString(it.labelRes) },
                )
            }
    }

    private fun ghostModeSummary(): CharSequence {
        val folderCount = GhostMode.folderPaths.size
        return when {
            !Preferences.ghostModeEnabled || folderCount == 0 -> getString(R.string.ghost_mode_summary_settings)
            else -> resources.getQuantityString(R.plurals.ghost_mode_summary_folders, folderCount, folderCount)
        }
    }

    private fun showLibraryFolderSelector(type: Int) {
        BlacklistWhitelistDialog.newInstance(type).show(childFragmentManager, "LIBRARY_PATHS_PREFERENCE")
    }

    private fun confirmLibraryRescan() {
        SettingsConfirmDialog.show(
            manager = childFragmentManager,
            requestKey = RESCAN_CONFIRM_REQUEST,
            title = getString(R.string.rescan_library_title),
            message = getString(R.string.rescan_library_message),
            confirmLabel = getString(R.string.rescan_library_action),
        )
    }

    private fun rescanLibrary() {
        val context = requireContext().applicationContext
        context.showToast(R.string.rescan_library_started)
        LibraryRescan.scanAsync(context) {
            context.showToast(R.string.scan_finished)
        }
    }

    private fun rescanSupplementaryLibrary(showResult: Boolean) {
        ExtraFormatScanner.scanAsync { count ->
            if (isAdded) {
                if (showResult) {
                    showToast(getString(R.string.supplementary_scan_finished, count))
                }
                libraryViewModel.forceReload(ReloadType.Songs)
            }
        }
    }

    private fun clearImageLoaderCache() =
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                CoverProvider.clearCache(requireContext())

                val imageLoader = SingletonImageLoader.get(requireContext())
                imageLoader.memoryCache?.clear()
                imageLoader.diskCache?.clear()
            } catch (e: Exception) {
                Log.e("Settings", "Failed to clear image loader cache", e)
            }
        }

    private fun updateSearchState(
        preference: ProgressIndicatorPreference?,
        lastUpdateSearch: Long,
    ) {
        requestContext {
            preference?.hideProgressIndicator()
            preference?.isEnabled = true
            preference?.summary = getString(R.string.last_update_search_x, it.dateStr(lastUpdateSearch))
        }
    }

    private fun restartActivity() {
        activity?.recreate()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        preferences.unregisterOnSharedPreferenceChangeListener(this)
    }

    companion object {
        const val ARG_SCROLL_TO_PREFERENCE = "scroll_to_preference"
        private const val RESCAN_CONFIRM_REQUEST = "rescan_confirm_result"
    }
}
