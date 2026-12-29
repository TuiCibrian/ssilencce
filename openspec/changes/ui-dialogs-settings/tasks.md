# Tasks — ui-dialogs-settings

## Shared pieces

- [x] Add `PreferenceSheetScaffold` (drag handle + shared header + shared button row + IME padding) and shared reorder/check rows in `ui/component/preferences/dialog/PreferenceDialogComponents.kt`.
- [x] Keep every dialog's persistence/behaviour unchanged.

## Preference dialogs (`ui/component/preferences/dialog`)

- [x] `ActionOnCoverPreferenceDialog` → `ChoiceModal` bridge.
- [x] `CategoriesPreferenceDialog` → `AuroraSheet` (drag list preserved).
- [x] `ClearQueueActionPreferenceDialog` → `ChoiceModal`.
- [x] `ExtraInfoPreferenceDialog` → `AuroraSheet` (drag list preserved).
- [x] `HeadsetButtonMappingDialog` → `AuroraSheet` + nested `ChoiceModal` action picker.
- [x] `HeadsetDeviceFilterDialog` → `AuroraSheet`.
- [x] `IgnoreKeywordsPreferenceDialog` → `AuroraSheet`.
- [x] `MenuCustomizationDialog` → `AuroraSheet` with shared reorder rows.
- [x] `NaturalSortFieldsDialog` → `AuroraSheet` with shared check rows.
- [x] `NavigationCustomizationDialog` → `AuroraSheet` with shared reorder rows.
- [x] `NotificationBackgroundColorDialog` → `AuroraSheet`.
- [x] `NotificationButtonLayoutDialog` → `AuroraSheet` + nested `ChoiceModal`.
- [x] `NowPlayingScreenPreferenceDialog` → `AuroraSheet` (view pager preserved via AndroidView).
- [x] `QuickAccessPreferenceDialog` → `AuroraSheet` with shared reorder rows.
- [x] `SingleSelectionDialog` → `ChoiceModal` bridge.
- [x] `SongClickActionPreferenceDialog` → `ChoiceModal`.
- [x] `TagSplitCustomSeparatorsDialog` → centered `AuroraModal` input + list.

## Settings screens / tools

- [x] `AccentColorDialog` + `ThemeColorPickerDialog` → `AuroraSheetDialogFragment`.
- [x] `SettingsSearchDialog` → `AuroraSheetDialogFragment`.
- [x] `PreferencesScreenFragment` rescan confirm → `ConfirmModal` bridge.
- [x] `RemoveMissingSongsDialog` → `AuroraModalDialogFragment` + `AuroraModalContent`.
- [x] `GhostSettingsScreen` PIN setup/remove → `AuroraModalContent`/`ConfirmModal`.
- [x] `BackupOptionsDialogFragment` → `ChoiceModal` multi-select bridge.
- [x] `BackupShareDialogFragment` → `AuroraSheetDialogFragment`.
- [x] `ScheduledBackupDialogFragment` → `AuroraSheetDialogFragment`.
- [x] `StatisticsCsvDialogFragment` → `AuroraSheetDialogFragment`.
- [x] `EqualizerScreen` profile selector → `AuroraSheet`; profile check/engine pickers → shared modal.
- [x] `SoundSettingsFragment` → `AuroraSheetDialogFragment` + shared header.
- [x] `ScrobblingServiceLoginFragment` → `AuroraSheetDialogFragment` + shared header.
- [x] `AboutScreen` translators/licenses → `AuroraSheet`.
- [x] `SongDetailFragment` → `AuroraSheetDialogFragment` + shared header.
- [x] `UpdateDialog` → `AuroraModalDialogFragment` / up-to-date modal.
- [x] `SetupFolderPicker` → `AuroraSheet`.

## Verification

- [x] Compile gate green (latest run: `BUILD SUCCESSFUL`).
- [x] Diff self-review (no debug code, unused imports removed, unrelated edits excluded).
- [x] DOCS_DELTA with inventory rows and sweep findings.
