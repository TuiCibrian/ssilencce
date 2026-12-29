# DOCS_DELTA — ui-dialogs-settings (run 9)

Scope: every settings-owned modal/sheet now uses the shared ui-kit pair (ADR-083):
`AuroraModal`/`AuroraModalContent` (centered) or `AuroraSheet`/`AuroraSheetSurface`
(bottom sheet), through the `AuroraModalDialogFragment`/`AuroraSheetDialogFragment`
bridges where a Fragment is still required. Behaviour and persistence are unchanged.

## 1. Inventory rows (ui-kit DOCS_DELTA §3.8) — done

| File | New container |
| --- | --- |
| `ui/component/preferences/dialog/ActionOnCoverPreferenceDialog.kt` | `ChoiceModal` in modal bridge |
| `ui/component/preferences/dialog/CategoriesPreferenceDialog.kt` | `AuroraSheet` + sheet bridge (drag list preserved) |
| `ui/component/preferences/dialog/ClearQueueActionPreferenceDialog.kt` | `ChoiceModal` in modal bridge |
| `ui/component/preferences/dialog/ExtraInfoPreferenceDialog.kt` | `AuroraSheet` + sheet bridge (drag list preserved) |
| `ui/component/preferences/dialog/HeadsetButtonMappingDialog.kt` | `AuroraSheet` + sheet bridge; nested `ChoiceModal` |
| `ui/component/preferences/dialog/HeadsetDeviceFilterDialog.kt` | `AuroraSheet` + sheet bridge |
| `ui/component/preferences/dialog/IgnoreKeywordsPreferenceDialog.kt` | `AuroraSheet` + sheet bridge; IME-safe input |
| `ui/component/preferences/dialog/MenuCustomizationDialog.kt` | `AuroraSheet` + shared reorder rows |
| `ui/component/preferences/dialog/NaturalSortFieldsDialog.kt` | `AuroraSheet` + shared check rows |
| `ui/component/preferences/dialog/NavigationCustomizationDialog.kt` | `AuroraSheet` + shared reorder rows |
| `ui/component/preferences/dialog/NotificationBackgroundColorDialog.kt` | `AuroraSheet` + sheet bridge |
| `ui/component/preferences/dialog/NotificationButtonLayoutDialog.kt` | `AuroraSheet` + nested `ChoiceModal` |
| `ui/component/preferences/dialog/NowPlayingScreenPreferenceDialog.kt` | `AuroraSheet` + sheet bridge (ViewPager preview kept via `AndroidView`; pickers are `ChoiceModal`) |
| `ui/component/preferences/dialog/QuickAccessPreferenceDialog.kt` | `AuroraSheet` + shared reorder rows |
| `ui/component/preferences/dialog/SingleSelectionDialog.kt` | `ChoiceModal` in modal bridge |
| `ui/component/preferences/dialog/SongClickActionPreferenceDialog.kt` | `ChoiceModal` in modal bridge |
| `ui/component/preferences/dialog/TagSplitCustomSeparatorsDialog.kt` | `AuroraModalContent` + `AuroraModalDialogFragment` |
| `ui/screen/settings/AccentColorDialog.kt` | `AuroraSheetDialogFragment` + shared color-picker sheet |
| `ui/screen/settings/SettingsSearchDialog.kt` | `AuroraSheetDialogFragment` |
| `ui/screen/settings/PreferencesScreenFragment.kt` | rescan confirm → `SettingsConfirmDialog` (`ConfirmModal`) |
| `ui/screen/settings/RemoveMissingSongsDialog.kt` | `AuroraModalDialogFragment` + `AuroraModalContent` |
| `ui/screen/settings/GhostSettingsScreen.kt` | PIN setup → `AuroraModal`; remove PIN → `ConfirmModal` |
| `ui/screen/settings/customizer/ThemeColorPickerDialog.kt` | `AuroraSheetDialogFragment` + shared color-picker sheet |
| `ui/screen/settings/backup/BackupOptionsDialogFragment.kt` | `ChoiceModal` (multi-select) in modal bridge |
| `ui/screen/settings/backup/BackupShareDialogFragment.kt` | `AuroraSheetDialogFragment` |
| `ui/screen/settings/backup/ScheduledBackupDialogFragment.kt` | `AuroraSheetDialogFragment` |
| `ui/screen/settings/statistics/StatisticsCsvDialogFragment.kt` | `AuroraSheetDialogFragment` |
| `ui/screen/equalizer/EqualizerScreen.kt` | profile selector → `AuroraSheet`; profile check/engine picker → `AuroraModal` |
| `ui/screen/sound/SoundSettingsFragment.kt` | `AuroraSheetDialogFragment` + shared header |
| `ui/screen/scrobbling/ScrobblingServiceLoginFragment.kt` | `AuroraSheetDialogFragment` + shared header |
| `ui/screen/about/AboutScreen.kt` | translators/licenses → `AuroraSheet` |
| `ui/screen/info/SongDetailFragment.kt` | `AuroraSheetDialogFragment` |
| `ui/screen/update/UpdateDialog.kt` | `AuroraModalDialogFragment` (update + up-to-date states) |
| `ui/screen/setup/SetupFolderPicker.kt` | `AuroraSheet` |

New settings-local shared piece: `ui/component/preferences/dialog/PreferenceDialogComponents.kt`
(`PreferenceSheetScaffold`, `PreferenceReorderRow`, `PreferenceCheckRow`) built on the ui-kit
surfaces/rows. It is settings-owned; no ui-kit file changed.

Notes: seekbar preferences are inline `SeekBarPreference` rows (no modal), and ReplayGain is
an inline mode selector inside the equalizer screen (no modal); there was no container to
migrate for either. The restore-content picker calls `MultiCheckDialog` (ui-dialogs-library
ownership, target shared sheet), so no settings-owned container remains for it.

New file: `ui/screen/settings/SettingsConfirmDialog.kt` (generic `ConfirmModal` View bridge
with a FragmentResult confirm).

## 2. Sweep findings in this area

- **Keyboard:** `SettingsSearchDialog` now requests focus and opens the IME, keeps
  `SOFT_INPUT_ADJUST_RESIZE` and `imePadding`; `IgnoreKeywordsPreferenceDialog` is IME-safe
  (adjust-resize, scaffold `imePadding`, IME Done adds the keyword and hides the keyboard);
  the tag-separator input adds on IME Done as well.
- **Back:** every migrated sheet uses the platform bottom-sheet back handling and every modal
  the shared dialog; nested choice modals inside sheets close first. No custom Back routing.
- **Bottom inset:** color picker, notification background, backup share, scheduled backup and
  statistics sheets apply navigation-bar padding; the remaining sheets rely on the platform
  sheet inset like the ui-kit-migrated sheets.
- **Same job / same look:** all preference editors now share the same sheet title, drag handle,
  button row and reorder/check rows. Radio/check pickers use `AuroraChoiceRow`; tap-to-open
  pickers use `AuroraActionRow`; immediate single choice uses `ChoiceModal` with a Close
  dismiss label.
- **Icons:** no changed meanings. Reorder rows keep the up/down arrows, direct selections keep
  radio glyphs and multi-select keeps checkboxes; the ad-hoc per-sheet close "X" icons were
  removed in favour of the shared sheet header/drag/scrim (Close text remains on modals).

## 3. Decisions

- The restore-content picker still calls `MultiCheckDialog`, which is owned by the
  `ui-dialogs-library` brief (its target is the shared sheet); changing it here would duplicate
  that migration. No settings-owned container remains for it.
- `SingleSelectionDialog` is now a plain `AuroraModalDialogFragment`: it resolves the target
  `ListPreference` through the target `PreferenceFragmentCompat` and applies the value through
  `callChangeListener(value)` + `setValue(value)`, preserving the old preference semantics.
- Editors that persisted immediately keep doing so; their Done button only closes the sheet.
  `NaturalSortFieldsDialog` still commits the selection only on Done (Cancel/dismiss discards),
  as before.
- New strings (English, `values/strings.xml`): `player_color_scheme_title`,
  `player_transition_title` (the two former spinner selections now need labelled rows).
- No preference key, default or Room schema changed.

## 4. Docs deltas for docs-sync

### 4.1 `docs/FEATURES.md`

Add under the settings/appearance area:

- **Settings dialogs use the shared modal and sheet standard** - Preference editors (cover
  actions, song-click/clear-queue, list preferences, categories, extra info, headset mapping and
  device filter, ignore keywords, menu/navigation customization, notification background/button
  layout, Now Playing style preview, quick access, tag separators), accent/customizer color
  pickers, settings search, rescan confirmation, remove-missing-songs, ghost PIN,
  backup-content/share/scheduled-backup/statistics sheets, equalizer profile/engine pickers,
  sound, scrobbling login, about sheets, song details, update check and the setup folder picker
  all use the shared centered modal or bottom sheet with one header, row and button style.
  Direct selections use radio rows and Close; multi-select uses checkboxes and a primary
  confirm; editors keep a single Done action.

### 4.2 `docs/CODE_MAP.md`

Add/update under `ui/component/preferences/dialog/`:

- `PreferenceDialogComponents.kt` — settings-local `PreferenceSheetScaffold` (drag handle,
  shared header, optional scroll, shared button row, IME padding) plus `PreferenceReorderRow`
  and `PreferenceCheckRow` built on the shared Aurora rows.
- Update `ActionOnCoverPreferenceDialog.kt`, `ClearQueueActionPreferenceDialog.kt`,
  `SingleSelectionDialog.kt`, `SongClickActionPreferenceDialog.kt`: now
  `AuroraModalDialogFragment` + `ChoiceModal`.
- Update `CategoriesPreferenceDialog.kt` and `ExtraInfoPreferenceDialog.kt`: `AuroraSheet`
  bridge hosting the existing draggable checklists.
- Update `HeadsetButtonMappingDialog.kt`, `HeadsetDeviceFilterDialog.kt`,
  `IgnoreKeywordsPreferenceDialog.kt`, `MenuCustomizationDialog.kt`,
  `NaturalSortFieldsDialog.kt`, `NavigationCustomizationDialog.kt`,
  `NotificationBackgroundColorDialog.kt`, `NotificationButtonLayoutDialog.kt`,
  `NowPlayingScreenPreferenceDialog.kt`, `QuickAccessPreferenceDialog.kt`: shared Aurora
  sheet, header, rows and nested `ChoiceModal` pickers.
- Update `TagSplitCustomSeparatorsDialog.kt`: `AuroraModalContent` + modal bridge.
- Add `ui/screen/settings/SettingsConfirmDialog.kt` — `ConfirmModal` View bridge for the
  settings rescan confirmation.
- Update `ui/screen/settings/AccentColorDialog.kt`, `SettingsSearchDialog.kt`,
  `customizer/ThemeColorPickerDialog.kt`, `backup/BackupOptionsDialogFragment.kt`,
  `backup/BackupShareDialogFragment.kt`, `backup/ScheduledBackupDialogFragment.kt`,
  `statistics/StatisticsCsvDialogFragment.kt`, `RemoveMissingSongsDialog.kt`,
  `GhostSettingsScreen.kt`, `ui/screen/equalizer/EqualizerScreen.kt`,
  `ui/screen/sound/SoundSettingsFragment.kt`,
  `ui/screen/scrobbling/ScrobblingServiceLoginFragment.kt`,
  `ui/screen/about/AboutScreen.kt`, `ui/screen/info/SongDetailFragment.kt`,
  `ui/screen/update/UpdateDialog.kt`, `ui/screen/setup/SetupFolderPicker.kt`: name the shared
  modal/sheet container instead of the old AlertDialog/MaterialAlertDialog/custom surface.

### 4.3 `docs/MISSING_FEATURES.md`

No entry removed; this is a container migration with no feature change.

### 4.4 ADR

None. This brief applies ADR-083 (modal and sheet standard) and does not create a new
architectural decision.
