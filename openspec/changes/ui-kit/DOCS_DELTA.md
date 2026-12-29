# DOCS_DELTA — ui-kit (run 9)

## 1. Policy — ADR-083 "Modal and sheet standard" (text for docs-sync)

**Status:** Accepted (run 9, explicit user decision).

**Context.** Compose screens and legacy View/XML screens used platform AlertDialogs,
MaterialAlertDialogBuilder, custom full-window `Dialog` + `Surface` cards, Material 3
`ModalBottomSheet`, `BottomSheetDialogFragment` and Material `BottomSheetDialog` side by side.
The same kind of choice looked different depending on the screen, and several dialogs were not
IME-safe.

**Decision.**

- A **centered modal** is the default container for confirmations, single/multi-choice pickers,
  mode pickers, short inputs (rename/new playlist/numbers), info and notices, and small option
  lists of about eight rows or fewer.
- A **bottom sheet** is used only when it is clearly better: contextual actions on a current
  selection (lyrics line selection, multi-select actions); tall or scrolling content and editors
  (color pickers, long lists such as More shuffle modes, queue/source pickers, export
  destinations, long settings forms); drag-to-dismiss media pickers.
- Popup/overflow menus stay menus. Full screens stay screens. Full-screen media viewers and
  editors (full-screen artwork, image/video editor, translation editor, recap story/hub) are not
  modals and keep their own window; they are not converted to the shared pair.
- All modals and sheets share one component pair in
  `ui/component/compose/container/`: a common Aurora surface (glass when Aurora appearance is
  on, MaterialTheme surfaces otherwise), modal radius 18 dp, sheet radius 24 dp top with a drag
  handle, one title style, one row style (20 dp sides, icon + 14 sp semibold label + 12 sp
  summary + radio/check), one button row (dismiss text button + primary filled button), one scrim
  (0.32 black), safe-drawing insets and IME handling.
- View/XML screens use the matching DialogFragment bridge (`AuroraModalDialogFragment`,
  `AuroraSheetDialogFragment`, `AuroraChoiceDialogFragment`) so they show the same composables;
  the platform `BottomSheetDialogFragment` host draws `AuroraSheetSurface` for the same surface
  and radius.
- One icon has one meaning; pickers use the radio glyph for an immediate single choice and the
  checkbox glyph only for multi-select.

**Consequences.** New UI must use the shared pair instead of AlertDialog/MaterialAlertDialog or
raw `ModalBottomSheet`; the remaining ad-hoc containers are inventoried below and owned by the
library and settings migration briefs. `SheetState` is a Material 3 experimental type, so
Compose callers that pass a custom sheet state add `@OptIn(ExperimentalMaterial3Api::class)`.

## 2. Shared components and usage

| Component | Use |
| --- | --- |
| `AuroraModal(title, onDismissRequest, dismissLabel/confirmLabel/onConfirm, supportingText, icon, content)` | Compose centered modal; draws its own scrim and removes the platform dialog dim |
| `AuroraModalContent(...)` | Same content for a transparent `AuroraModalDialogFragment` host or a custom full-window dialog |
| `AuroraSheet(onDismissRequest, title, onBack, content)` | Compose bottom sheet; 24 dp top, drag handle, optional title/back |
| `AuroraSheetSurface { }` | Surface used inside a `BottomSheetDialogFragment` View host (same colours/radius/border) |
| `ConfirmModal(title, message, confirmLabel, onConfirm, destructive)` | Confirmation; `destructive` uses the error container for the primary button |
| `ChoiceModal(title, options, selectedKeys, multiSelect, onSelect, confirmLabel)` | Single/multi picker with `AuroraChoiceOption` (label, summary, icon, enabled, trailing text, dividerAbove) |
| `InputModal(title, initialValue, validation, maxLength, onConfirm)` | Single-line input with live validation, counter, autofocus and IME Done submit; `InputModalContent` for View hosts |
| `AuroraModalDialogFragment`, `AuroraSheetDialogFragment`, `AuroraChoiceDialogFragment` | View/XML bridge; the choice fragment returns the selected index with the FragmentResult API |
| `AuroraChoiceRow`, `AuroraSwitchRow`, `AuroraActionRow`, `AuroraSectionHeader` | Shared row style for custom modal/sheet content |

Legacy `ConfirmDialog`, `InputDialog` and `BottomSheetDialogSurface` now delegate to these
components, so existing call sites get the standard look without further edits.

## 3. Inventory — every dialog/sheet container

Paths are relative to `app/src/main/java/com/ssilencce/`. “Current” describes the container found
in the baseline; “Target” follows the policy above. Files marked **keep** are full-screen
surfaces, menus or platform-owned dialogs, not modals/sheets.

### 3.1 Shared / ui-kit

| File | Current container | Target container | Owner |
| --- | --- | --- | --- |
| `ui/component/compose/container/AuroraModal.kt` | new | shared centered modal | ui-kit |
| `ui/component/compose/container/AuroraSheet.kt` | new | shared bottom sheet + View surface | ui-kit |
| `ui/component/compose/container/ConfirmModal.kt` | new | confirm helper | ui-kit |
| `ui/component/compose/container/ChoiceModal.kt` | new | choice helper | ui-kit |
| `ui/component/compose/container/InputModal.kt` | new | input helper | ui-kit |
| `ui/component/compose/container/AuroraDialogFragment.kt` | new | View bridges (modal + sheet) | ui-kit |
| `ui/component/compose/container/AuroraChoiceDialogFragment.kt` | new | View bridge choice | ui-kit |
| `ui/component/compose/Dialog.kt` | AlertDialog helpers | delegated to AuroraModal/InputModal | ui-kit |
| `ui/component/compose/Legacy.kt` | custom sheet Surface | delegates to AuroraSheetSurface | ui-kit |
| `ui/component/compose/aurora/AuroraNavigation.kt` | full-screen drawer `Dialog`; custom 18 dp add-section `Dialog` + `Surface` | drawer **keep**; add-section → AuroraModal | ui-kit |
| `ui/component/compose/lyrics/LyricsSelectionSheet.kt` | raw `ModalBottomSheet` | AuroraSheet | ui-kit |
| `ui/component/compose/shuffle/ShuffleModeChooser.kt` | custom centered `Surface` | AuroraModalContent + shared rows; special-mode rows stay in the sheet | ui-kit |
| `ui/component/base/AbsPlayerFragment.kt` | MaterialAlertDialogBuilder share options | AuroraChoiceDialogFragment | ui-kit |
| `ui/component/base/AbsPlayerControlsFragment.kt` | opens repeat dialog | no container (shared dialog) | ui-kit |
| `ui/component/base/AbsSlidingMusicPanelActivity.kt` | MaterialAlertDialogBuilder | ConfirmModal bridge | ui-kit |
| `ui/screen/MainActivity.kt` | hosts repeat/update/add-to-playlist dialogs | no own container | shared |

### 3.2 ui-kit — player

| File | Current container | Target container | Owner |
| --- | --- | --- | --- |
| `ui/screen/player/ShuffleModeDialog.kt` | full-window DialogFragment + custom surface | AuroraModalDialogFragment + ChoiceModal rows | ui-kit |
| `ui/screen/player/RepeatOptionsDialog.kt` | BottomSheetDialogFragment | AuroraModalDialogFragment | ui-kit |
| `ui/screen/player/RepeatOptionsSheet.kt` | `ModalBottomSheet` | AuroraModal | ui-kit |
| `ui/screen/player/SeekToDialogFragment.kt` | MaterialAlertDialogBuilder + ComposeView | AuroraModalDialogFragment + InputModalContent | ui-kit |
| `ui/screen/player/ScreencastPickerDialogFragment.kt` | DialogFragment + custom Surface | AuroraModalDialogFragment | ui-kit |
| `ui/screen/player/screencast/ScreencastPickerScreen.kt` | custom Surface | AuroraModalContent | ui-kit |
| `ui/screen/player/BackgroundColorDialogFragment.kt` | DialogFragment hosting M3 sheet | keep host; AuroraSheet content | ui-kit |
| `ui/screen/player/BackgroundColorSheet.kt` | `ModalBottomSheet` | AuroraSheet | ui-kit |
| `ui/screen/player/art/FullScreenArtDialogFragment.kt` | full-screen DialogFragment | **keep** (media viewer) | ui-kit |
| `ui/screen/player/aurora/AuroraPlayerFragment.kt` | opens shared repeat/shuffle | no container | ui-kit |
| `ui/screen/player/styles/*PlayerControlsFragment.kt` (7) | opens shared repeat/shuffle | no container | ui-kit |

### 3.3 ui-kit — lyrics

| File | Current container | Target container | Owner |
| --- | --- | --- | --- |
| `ui/screen/lyrics/LyricsSourceDialog.kt` | AlertDialog radio list | ChoiceModal | ui-kit |
| `ui/screen/lyrics/LyricsEditorScreen.kt` | AlertDialog (manual search, no connection) + selector/search dialogs | ConfirmModal / AuroraModal / ChoiceModal | ui-kit |
| `ui/screen/lyrics/LyricsSyncEditor.kt` | AlertDialog action list | ChoiceModal | ui-kit |
| `ui/screen/lyrics/translation/LyricsTranslationEditorDialog.kt` | full-screen Dialog (editor) + AlertDialog (download, paste, language) | editor **keep**; download/paste → AuroraModal; language list → AuroraSheet | ui-kit |
| `ui/screen/lyrics/card/LyricCardSheet.kt` | `ModalBottomSheet` | AuroraSheet | ui-kit |
| `ui/screen/lyrics/InlineLyrics.kt` | hosts source/translation/edit dialogs | no container | ui-kit |

### 3.4 ui-kit — queue

| File | Current container | Target container | Owner |
| --- | --- | --- | --- |
| `ui/screen/queue/QueueFragment.kt` | BottomSheetDialogFragment | AuroraSheetDialogFragment + AuroraSheetSurface | ui-kit |
| `ui/screen/queue/QueueScreen.kt` | AlertDialog ×6 + custom top-floating `Dialog` (queues manager) | ConfirmModal/ChoiceModal/InputModal; queues manager → AuroraSheet | ui-kit |
| `ui/screen/queue/QueuesFragment.kt` | AlertDialog ×2 | ConfirmModal/InputModal | ui-kit |
| `ui/screen/queue/NamedQueueMergeDialog.kt` | AlertDialog | AuroraModal | ui-kit |

### 3.5 ui-kit — profile / edits / lock screen / notes / sleep timer / other

| File | Current container | Target container | Owner |
| --- | --- | --- | --- |
| `ui/screen/profile/ProfileEditSheet.kt` | `ModalBottomSheet` | AuroraSheet | ui-kit |
| `ui/screen/profile/ProfileShareCardSheet.kt` | `ModalBottomSheet` | AuroraSheet | ui-kit |
| `ui/screen/profile/ProfileFavoriteLyricCarousel.kt` | AlertDialog | AuroraModal | ui-kit |
| `ui/screen/profile/ProfileCustomizeScreen.kt` | legacy `ConfirmDialog` | ConfirmModal via Dialog.kt | ui-kit |
| `ui/screen/profile/ProfileRecapHubScreen.kt` | full-screen `Dialog` | **keep** (recap overlay) | ui-kit |
| `ui/screen/profile/ProfileRecapStory.kt` | full-screen `Dialog` | **keep** (recap story) | ui-kit |
| `ui/screen/edits/ImageEditorScreen.kt` | AlertDialog ×2 | ConfirmModal | ui-kit |
| `ui/screen/edits/ImageEditorExportSheet.kt` | `ModalBottomSheet` | AuroraSheet | ui-kit |
| `ui/screen/edits/ImageEditorDialogFragment.kt` | full-screen DialogFragment | **keep** (editor) | ui-kit |
| `ui/screen/lockscreen/LockScreenPlayerActivity.kt` | opens shared repeat/shuffle | no container | ui-kit |
| `ui/screen/notes/SongNotesScreen.kt` | AlertDialog ×2 | ConfirmModal/AuroraModal | ui-kit |
| `ui/screen/sleeptimer/SleepTimerFragment.kt` | BottomSheetDialogFragment | AuroraSheetDialogFragment | ui-kit |
| `ui/screen/sleeptimer/SleepTimerScreen.kt` | `Dialog` time picker + BottomSheetDialogSurface | AuroraModal + AuroraSheetSurface | ui-kit |
| `ui/screen/other/ShuffleModeFragment.kt` | BottomSheetDialogFragment | AuroraSheetDialogFragment | ui-kit |
| `ui/screen/other/ShuffleModeBottomSheet.kt` | M3 sheet content | AuroraSheetSurface + shared title row | ui-kit |
| `ui/screen/other/DetailListFragment.kt` | MaterialAlertDialogBuilder confirm | ConfirmModal bridge | ui-dialogs-library |
| audiocutter package | no dialogs/sheets | n/a | ui-kit |

### 3.6 ui-dialogs-library — `ui/dialogs/**`

| File | Current container | Target container | Owner |
| --- | --- | --- | --- |
| `ui/dialogs/AudioFocusAskDialog.kt` | DialogFragment + custom Surface confirm | ConfirmModal bridge | ui-dialogs-library |
| `ui/dialogs/ComposeChoiceDialog.kt` | custom Compose choice/confirm DialogFragment | ChoiceModal/ConfirmModal bridge | ui-dialogs-library |
| `ui/dialogs/MultiCheckDialog.kt` | MaterialAlertDialogBuilder multi list | AuroraSheet + AuroraChoiceRow (multi) | ui-dialogs-library |
| `ui/dialogs/NotPlayedDaysDialog.kt` | custom Surface radio + input | AuroraModal/InputModal | ui-dialogs-library |
| `ui/dialogs/SAFDialog.kt` | MaterialAlertDialogBuilder confirm | ConfirmModal bridge | ui-dialogs-library |
| `ui/dialogs/SongListInfoDialog.kt` | DialogFragment list | AuroraModal/AuroraSheet (long list) | ui-dialogs-library |
| `ui/dialogs/WebSearchDialog.kt` | MaterialAlertDialogBuilder input | InputModal | ui-dialogs-library |
| `ui/dialogs/library/BlacklistWhitelistDialog.kt` | MaterialAlertDialogBuilder multi list | AuroraSheet | ui-dialogs-library |
| `ui/dialogs/library/FolderChooserDialog.kt` | MaterialAlertDialogBuilder folder tree | AuroraSheet | ui-dialogs-library |
| `ui/dialogs/playlists/AddToPlaylistDialog.kt` | BottomSheetDialogFragment | AuroraSheetDialogFragment | ui-dialogs-library |
| `ui/dialogs/playlists/AlbumCoverPickerDialog.kt` | BottomSheetDialogFragment | AuroraSheetDialogFragment | ui-dialogs-library |
| `ui/dialogs/playlists/CreatePlaylistDialog.kt` | MaterialAlertDialogBuilder input | InputModal | ui-dialogs-library |
| `ui/dialogs/playlists/DeletePlaylistDialog.kt` | MaterialAlertDialogBuilder confirm | ConfirmModal | ui-dialogs-library |
| `ui/dialogs/playlists/EditPlaylistDialog.kt` | MaterialAlertDialogBuilder input | InputModal | ui-dialogs-library |
| `ui/dialogs/playlists/ImportPlaylistDialog.kt` | MaterialAlertDialogBuilder choice/input | ChoiceModal/InputModal | ui-dialogs-library |
| `ui/dialogs/playlists/PlaylistImportConflictDialog.kt` | DialogFragment choice | ChoiceModal | ui-dialogs-library |
| `ui/dialogs/playlists/RemoveFromPlaylistDialog.kt` | MaterialAlertDialogBuilder confirm | ConfirmModal | ui-dialogs-library |
| `ui/dialogs/playlists/PlaylistCoverMenu.kt` | PopupMenu | **keep** (menu) | ui-dialogs-library |
| `ui/dialogs/songs/DeleteSongsDialog.kt` | MaterialAlertDialogBuilder/AlertDialog confirm + list | ConfirmModal/AuroraSheet | ui-dialogs-library |

### 3.7 ui-dialogs-library — library folders/tag editor/callers

| File | Current container | Target container | Owner |
| --- | --- | --- | --- |
| `ui/screen/library/folders/ExcludeFolderDialog.kt` | AlertDialog confirm | ConfirmModal | ui-dialogs-library |
| `ui/screen/library/folders/FolderInfoDialog.kt` | AlertDialog info | AuroraModal | ui-dialogs-library |
| `ui/screen/library/folders/FolderNameDialog.kt` | AlertDialog input | InputModal | ui-dialogs-library |
| `ui/screen/library/folders/FolderTransferDialog.kt` | AlertDialog progress/confirm | AuroraModal | ui-dialogs-library |
| `ui/screen/library/folders/HideSongsDialog.kt` | AlertDialog multi list | AuroraSheet | ui-dialogs-library |
| `ui/screen/library/albums/AlbumListFragment.kt` | opens composer choice | no container | ui-dialogs-library |
| `ui/screen/library/playlists/PlaylistListFragment.kt` | opens playlist dialogs | no container | ui-dialogs-library |
| `ui/screen/library/genres/GenreDetailFragment.kt` | opens list dialogs | no container | ui-dialogs-library |
| `ui/screen/tageditor/SongTagEditorActivity.kt` | MaterialAlertDialogBuilder confirms | ConfirmModal bridge | ui-dialogs-library |
| `ui/screen/tageditor/AlbumTagEditorActivity.kt` | MaterialAlertDialogBuilder confirm | ConfirmModal bridge | ui-dialogs-library |
| `ui/screen/tageditor/ArtistTagEditorActivity.kt` | MaterialAlertDialogBuilder confirm | ConfirmModal bridge | ui-dialogs-library |
| `ui/screen/tageditor/BatchTagEditorScreen.kt` | `Dialog` confirmations | AuroraModal/ConfirmModal | ui-dialogs-library |
| `ui/component/base/AbsTagEditorActivity.kt` | MaterialAlertDialogBuilder confirms | ConfirmModal bridge | ui-dialogs-library |
| `ui/component/base/AbsRecyclerViewFragment.kt` | hosts playlist import/export dialogs | no container | ui-dialogs-library |
| `ui/component/compose/library/PlayAllModePicker.kt` | custom full-window Dialog + BottomSheetDialogSurface | **already shared content** (ShuffleModeDialogContent/AuroraSheetSurface) | ui-dialogs-library |
| `ui/component/compose/library/LibraryPlayAllHeader.kt` | hosts PlayAllModePicker | no container | ui-dialogs-library |

### 3.8 ui-dialogs-settings — preferences and settings screens

| File | Current container | Target container | Owner |
| --- | --- | --- | --- |
| `ui/component/preferences/dialog/ActionOnCoverPreferenceDialog.kt` | DialogFragment radio list | ChoiceModal | ui-dialogs-settings |
| `ui/component/preferences/dialog/CategoriesPreferenceDialog.kt` | DialogFragment drag list | AuroraSheet | ui-dialogs-settings |
| `ui/component/preferences/dialog/ClearQueueActionPreferenceDialog.kt` | DialogFragment radio list | ChoiceModal | ui-dialogs-settings |
| `ui/component/preferences/dialog/ExtraInfoPreferenceDialog.kt` | DialogFragment drag list | AuroraSheet | ui-dialogs-settings |
| `ui/component/preferences/dialog/HeadsetButtonMappingDialog.kt` | DialogFragment long form | AuroraSheet | ui-dialogs-settings |
| `ui/component/preferences/dialog/HeadsetDeviceFilterDialog.kt` | DialogFragment multi list | AuroraSheet | ui-dialogs-settings |
| `ui/component/preferences/dialog/IgnoreKeywordsPreferenceDialog.kt` | DialogFragment list/input | AuroraSheet/InputModal | ui-dialogs-settings |
| `ui/component/preferences/dialog/MenuCustomizationDialog.kt` | DialogFragment list editor | AuroraSheet | ui-dialogs-settings |
| `ui/component/preferences/dialog/NaturalSortFieldsDialog.kt` | DialogFragment checkbox list | AuroraSheet | ui-dialogs-settings |
| `ui/component/preferences/dialog/NavigationCustomizationDialog.kt` | DialogFragment list editor | AuroraSheet | ui-dialogs-settings |
| `ui/component/preferences/dialog/NotificationBackgroundColorDialog.kt` | BottomSheetDialogFragment | AuroraSheet | ui-dialogs-settings |
| `ui/component/preferences/dialog/NotificationButtonLayoutDialog.kt` | DialogFragment multi list | AuroraSheet | ui-dialogs-settings |
| `ui/component/preferences/dialog/NowPlayingScreenPreferenceDialog.kt` | DialogFragment pager preview | AuroraSheet | ui-dialogs-settings |
| `ui/component/preferences/dialog/QuickAccessPreferenceDialog.kt` | DialogFragment multi list | AuroraSheet | ui-dialogs-settings |
| `ui/component/preferences/dialog/SingleSelectionDialog.kt` | PreferenceDialogFragmentCompat + platform AlertDialog | ChoiceModal | ui-dialogs-settings |
| `ui/component/preferences/dialog/SongClickActionPreferenceDialog.kt` | DialogFragment radio list | ChoiceModal | ui-dialogs-settings |
| `ui/component/preferences/dialog/TagSplitCustomSeparatorsDialog.kt` | DialogFragment input | InputModal | ui-dialogs-settings |
| `ui/screen/settings/AccentColorDialog.kt` | BottomSheetDialogFragment | AuroraSheet | ui-dialogs-settings |
| `ui/screen/settings/SettingsSearchDialog.kt` | BottomSheetDialogFragment | AuroraSheet | ui-dialogs-settings |
| `ui/screen/settings/PreferencesScreenFragment.kt` | MaterialAlertDialogBuilder confirm | ConfirmModal bridge | ui-dialogs-settings |
| `ui/screen/settings/RemoveMissingSongsDialog.kt` | AlertDialog list/confirm | AuroraModal/AuroraSheet | ui-dialogs-settings |
| `ui/screen/settings/GhostSettingsScreen.kt` | AlertDialog ×2 | ConfirmModal/InputModal | ui-dialogs-settings |
| `ui/screen/settings/customizer/ThemeColorPickerDialog.kt` | BottomSheetDialogFragment | AuroraSheet | ui-dialogs-settings |
| `ui/screen/settings/customizer/UiCustomizerFragment.kt` | hosts pickers | no container | ui-dialogs-settings |
| `ui/screen/settings/backup/BackupOptionsDialogFragment.kt` | DialogFragment choice | AuroraModalDialogFragment/ChoiceModal | ui-dialogs-settings |
| `ui/screen/settings/backup/BackupShareDialogFragment.kt` | BottomSheetDialogFragment | AuroraSheetDialogFragment | ui-dialogs-settings |
| `ui/screen/settings/backup/ScheduledBackupDialogFragment.kt` | BottomSheetDialogFragment | AuroraSheetDialogFragment | ui-dialogs-settings |
| `ui/screen/settings/statistics/StatisticsCsvDialogFragment.kt` | BottomSheetDialogFragment | AuroraSheetDialogFragment | ui-dialogs-settings |
| `ui/screen/equalizer/EqualizerScreen.kt` | `ModalBottomSheet` + AlertDialog ×2 | AuroraSheet/AuroraModal/ConfirmModal/InputModal | ui-dialogs-settings |
| `ui/screen/sound/SoundSettingsFragment.kt` | BottomSheetDialogFragment | AuroraSheetDialogFragment | ui-dialogs-settings |
| `ui/screen/scrobbling/ScrobblingServiceLoginFragment.kt` | BottomSheetDialogFragment | AuroraSheetDialogFragment | ui-dialogs-settings |
| `ui/screen/about/AboutScreen.kt` | `ModalBottomSheet` ×2 | AuroraSheet | ui-dialogs-settings |
| `ui/screen/info/SongDetailFragment.kt` | BottomSheetDialogFragment | AuroraSheetDialogFragment | ui-dialogs-settings |
| `ui/screen/update/UpdateDialog.kt` | BottomSheetDialogFragment + MaterialAlertDialogBuilder | AuroraSheetDialogFragment/AuroraModal | ui-dialogs-settings |
| `ui/screen/setup/SetupFolderPicker.kt` | full-window `Dialog` folder picker | AuroraSheet | ui-dialogs-settings |
| `ui/screen/setup/SetupWizardScreen.kt` | hosts folder picker | no container | ui-dialogs-settings |
| `ui/screen/settings/SettingsFragment.kt` | hosts settings dialogs | no container | ui-dialogs-settings |
| `ui/screen/settings/GhostSettingsFragment.kt` | hosts ghost screen | no container | ui-dialogs-settings |
| `ui/screen/settings/backup/ScheduledBackupPreference.kt` | hosts scheduled dialog | no container | ui-dialogs-settings |
| `ui/screen/settings/statistics/StatisticsCsvPreference.kt` | hosts statistics dialog | no container | ui-dialogs-settings |

### 3.9 Platform-owned / non-modal (keep)

| File | Current container | Target container | Owner |
| --- | --- | --- | --- |
| `util/oem/SystemMediaControlResolver.kt` | system media-output dialog | **keep** (platform UI) | shared |
| `extensions/FragmentExt.kt` | dialog cast helpers | no container | shared |
| `ui/screen/player/screencast/ScreencastManager.kt` | system display chooser | **keep** (platform UI) | ui-kit |
| `ui/dialogs/playlists/PlaylistCoverMenu.kt` | PopupMenu | **keep** (menu) | ui-dialogs-library |
| `ui/component/compose/aurora/AuroraNavigation.kt` drawer | full-screen Dialog | **keep** (navigation surface) | ui-kit |
| `ui/screen/MainActivity.kt` | hosts dialogs | no container | shared |

## 4. Documentation delta

### 4.1 `docs/architecture/ADR-083-modal-and-sheet-standard.md` (new)

Create the ADR from section 1 above (Status: Accepted; Context; Decision: centered modal default,
sheet exceptions, one container pair, 18 dp modal / 24 dp sheet, shared title/row/button/scrim,
View bridge, one-icon-one-meaning; Consequences: new UI must use the pair, experimental
`SheetState` opt-in, remaining inventory owners).

### 4.2 `docs/FEATURES.md`

Add to the **Appearance / UI** area:

- **Shared modal and sheet standard** - Every migration target uses one modal/sheet component pair. Confirmations, mode/choice pickers, short inputs, notices and lists of about eight rows are centered Aurora modals (18 dp, glass, 0.32 scrim, dismiss + primary buttons, safe insets and IME padding); tall editors, long pickers, media pickers and contextual selection actions use the shared bottom sheet (24 dp top, drag handle, optional title/back). Rows share icon/14 sp label/12 sp summary/radio-check styling, and View/XML screens show the same surfaces through DialogFragment bridges. The repeat options modal, shuffle chooser, seek-to, sleep-timer time picker, lyrics source/editor/sync/translation dialogs, queue pickers and rename/confirm dialogs, profile and edit dialogs, song notes and the shuffle-mode sheet all use the standard.

Update the repeat-mode bullet: replace “Tapping repeat always opens the tabbed repeat modal” with
“Tapping repeat always opens the tabbed repeat modal (a centered Aurora modal; its Basic and
Advanced sections scroll inside the modal)”; replace “the sheet stays open” with “the modal stays
open”.

Update the per-song background-color bullet if it says “Material 3 modal bottom sheet” (keep the
sheet wording, but mention it uses the shared Aurora sheet surface).

### 4.3 `docs/CODE_MAP.md`

Add under `ui/component/compose/`:

- `container/AuroraModal.kt` — centered shared modal plus its content and button row; own scrim, safe insets, IME, 18 dp glass surface; tokens in `AuroraContainerTokens`.
- `container/AuroraSheet.kt` — shared bottom sheet, title/back header and the matching `AuroraSheetSurface` for platform `BottomSheetDialogFragment` hosts; 24 dp top.
- `container/AuroraRows.kt` — `AuroraChoiceOption`/`AuroraChoiceRow`, `AuroraSwitchRow`, `AuroraActionRow`, `AuroraSectionHeader`.
- `container/ConfirmModal.kt` — confirmation helper with destructive primary variant.
- `container/ChoiceModal.kt` — hoisted single/multi choice helper.
- `container/InputModal.kt` — validation/autofocus/IME input helper plus `InputModalContent`.
- `container/AuroraDialogFragment.kt` — transparent View/XML bridges for modal and sheet content.
- `container/AuroraChoiceDialogFragment.kt` — FragmentResult choice bridge for View/XML screens.
- Update `ui/component/compose/Dialog.kt`: ConfirmDialog/InputDialog now delegate to the shared pair.
- Update `ui/component/compose/Legacy.kt`: `BottomSheetDialogSurface` delegates to `AuroraSheetSurface`.

Update the entries for the migrated player/lyrics/queue/profile/edit/notes/sleep-timer/shuffle
files to name their new container instead of the old AlertDialog/ModalBottomSheet/custom
DialogFragment surface.

### 4.4 `docs/MISSING_FEATURES.md`

No entry was listed as missing; no removal required.

## 5. Decisions

- The repeat-options surface is now a centered modal (explicit run-9 brief example). Its
  Basic/Advanced tabs and the three advanced switches scroll inside the modal; selection still
  applies immediately and the Done button dismisses.
- The lyrics source picker is a centered modal (small list); the lyrics selection actions stay a
  sheet (contextual actions on a live selection) and the language picker moved to a sheet (long
  list).
- The named-queue manager moved from a custom top-floating card to `AuroraSheet` because it is a
  tall queue/source picker; row drag/reorder and the nested confirm/input modals are unchanged.
- Full-screen surfaces (full-screen artwork, image editor, translation editor, recap hub/story)
  are intentionally not converted to modals.
- `AuroraSheet` exposes the Material 3 `SheetState`; callers passing a custom state must opt in to
  `ExperimentalMaterial3Api` (background color, lyric card, lyrics selection, profile/edit,
  export, queues manager, translation language).
- No new preference or Room state was required. Legacy `ConfirmDialog`/`InputDialog` keep their
  signatures and now route through the standard components.
