# ux-ime9b tasks

## Shared helper

- [x] Add `ui/component/base/FloatingChromePadding.kt`: one formula for shell content padding
  (navigation/More height with insets + animated mini player + search field when not already in
  the mini-player margin + 16 dp), `applyToContent()` for View RecyclerViews (forces
  `clipToPadding = false`) and `applyToModal()` for dialog/sheet RecyclerViews.
- [x] Add `ui/component/compose/FloatingChrome.kt`:
  `floatingChromeBottomPadding()` for shell screens and `modalBottomPadding()` for modal/sheet
  content. Both use the existing synchronous navigation and mini-player state.
- [x] Expose `AbsSlidingMusicPanelActivity.floatingChromeMargin` (the existing animated
  mini-player LiveData) and `findSlidingMusicPanelActivity()` for the Compose helper.

## View surfaces

- [x] `AbsRecyclerViewFragment`: shared helper for every top-level list/grid; legacy quick-search
  field height preserved through the new `searchAccessoryCarriedByMiniPlayer` flag.
- [x] `AbsRecyclerViewCustomGridSizeFragment`: grid item margins are kept and the helper replaces
  only the bottom side.
- [x] `QuickSearchHost`: detail screens share the helper; removed the measured mini-player
  fallback and hard-coded 56/72 dp values.
- [x] `HomeFragment`, `SearchFragment`, `PlayInfoFragment`: replaced screen-local mini-player
  padding with the helper; all re-apply when the navigation/More height changes.
- [x] `PreferenceScreenFragment`: every Settings screen uses the helper instead of
  `getWithSpace(includeNavigation = true)` (which lost the navigation height when the mini
  player was hidden).
- [x] `InsetsExt`: inset application is now idempotent (captured base + current insets) so IME,
  rotation and navigation changes update layout instead of being ignored after the first pass.

## Compose surfaces

- [x] `CollapsibleAppBarScaffold`: shared helper replaces the per-caller `miniPlayerMargin`
  parameter; covers Ghost search, Equalizer, Audio cutter, About, Profile and Customize profile.
- [x] Queue (`QueueScreen`), queue manager (`QueuesFragment`) and queue browser
  (`QueueBrowseScreen`): helper replaces per-screen / hard-coded bottom values.
- [x] `ProfileScreen` / `ProfileCustomizeScreen` through the shared scaffold; `ProfileRecapHub`
  stays a modal (already inside `safeDrawing`).
- [x] `GhostSettingsScreen`, `UiCustomizerScreen`: navigation-bar padding replaced by the helper.
- [x] `SongNotesScreen`: shared content padding and IME padding.
- [x] `LyricsEditorScreen`: bottom bar uses `max(floating chrome, IME)`.
- [x] `BatchTagEditorScreen`: zero scaffold insets, save bar above
  `max(floating chrome, IME)`, content clear of the bar.
- [x] Long dialog/sheet lists in the audit: `ClearQueueActionPreferenceDialog`,
  `SongClickActionPreferenceDialog`, `NamedQueueMergeDialog`, `FolderTransferDialog` picker,
  `SetupFolderPicker`, `AlbumCoverPickerDialog` grid.

## IME safety (non-search fields)

- [x] Compose `InputDialog` (compose/Dialog.kt) scroll column gets IME padding.
- [x] `SongNotesScreen`, `ProfileEditSheet`, `BackgroundColorSheet`, `ScrobblingServiceLoginFragment`,
  `SoundSettingsScreen` (advanced tempo): `imePadding`.
- [x] `NotPlayedDaysDialogFragment`: window resize + scrollable content.
- [x] In-app DialogFragment windows with text fields call `applyImeSafeWindow()`:
  `FolderNameDialog`, `FolderTransferDialog`, `PlaylistImportConflictDialog`,
  `IgnoreKeywordsPreferenceDialog`, `TagSplitCustomSeparatorsDialog`, `SeekToDialogFragment`,
  `CreatePlaylistDialog`, `ScrobblingServiceLoginFragment` (bottom sheet).
- [x] View tag editors (`AbsTagEditorActivity`): IME-aware scroll padding plus focused-field
  scrolling; save FAB uses IME insets.
- Already safe, verified: `SetupWizardScreen` and `LyricsTranslationEditorDialog` use
  `WindowInsets.safeDrawing`; nested selection dialogs are standard Compose/platform dialogs.

## Verification / documentation

- [x] `.orchestra/build-gate.ps1` green.
- [x] One focused self-review against `.orchestra/PATCH_BASE`.
- [x] `DOCS_DELTA.md` lists the covered screens, decisions and the exact helper usage contract
  for the parallel ui-kit containers.
- [ ] Parent `ux-ime-nav` completion is intentionally not marked: ux-ime9a still integrates
  search/Back/manifest work.
