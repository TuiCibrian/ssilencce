# ux-ime-nav documentation delta

Parent of `ux-ime9a` (search/Back/IME) and `ux-ime9b` (shared chrome spacing/non-search IME).
Both halves are implemented; `merger-ux9` reconciled the halves and the later ui-kit
containers. This file supersedes neither child DOCS_DELTA: it summarises them and adds the
merge-specific contract.

## Search inventory (A — before → after)

| # | Entry | Before | After |
|---|-------|--------|-------|
| 1 | Top-bar library Search | Aurora path used `popUpTo(start){saveState}`, Back landed on Home; no IME room | Pushed on top of the origin; Back = IME → clear query → origin; result list above IME; toolbar arrow closes search |
| 2 | Library bottom pill / inline quick search | Field pinned to navigation only; list ignored IME; Back left the list | Field target is `max(navigation, IME)`; list adds IME + search stack; Back hides IME, clears query, then delegates |
| 3 | Detail-screen inline quick search | Same hidden-field/list issue; no query reset | Same IME target/list room and Back reset through `QuickSearchHost` |
| 4 | Ghost search + PIN gate | No `WindowInsets.ime`; Back popped after the IME | `imePadding()` on content and PIN gate; Back = IME → clear → pop |
| 5 | Settings search | Sheet with no IME padding | `imePadding()` + resize; picker dismiss behaviour unchanged |
| 6 | Queue search | Pill at navigation height; list hidden by IME; Back closed the queue | Pill at `max(navigation, IME) + 8 dp`; list above IME; Back = IME → clear query → close |
| 7 | Add-to-playlist search | No IME handling | `imePadding()` + resize; dismiss behaviour unchanged |
| 8 | Tag-editor MusicBrainz search | Dialog could sit under the keyboard | Resize dialog window; activity declares `adjustResize` |
| 9 | Lyrics search | Fields/buttons covered | `imePadding()` + non-fitting dialog decoration |
| 10 | Search entry points | Mixed paths; Aurora cleared origin | Aurora search uses the push-only path; legacy/Home/detail paths unchanged |

## Screen inventory (B — shared bottom spacing)

- **View library surfaces:** `AbsRecyclerViewFragment` and
  `AbsRecyclerViewCustomGridSizeFragment` (Songs, Albums, Artists, Album artists, Composers,
  Genres, Years, Playlists, Folders list/grid), `QuickSearchHost` (Album/Artist/Genre/Playlist/
  Year/Folder detail and `DetailListFragment`), `HomeFragment`, `SearchFragment`,
  `PlayInfoFragment`, `PreferenceScreenFragment`.
- **View dialogs/sheets:** `ClearQueueActionPreferenceDialog`, `SongClickActionPreferenceDialog`,
  `NamedQueueMergeDialog`, `FolderTransferDialog`, `SetupFolderPicker`,
  `AlbumCoverPickerDialog`; `dialog_recycler_view.xml`, `dialog_multi_check.xml`,
  `dialog_progress_recycler_view.xml` get `clipToPadding="false"`.
- **Compose shell screens:** `CollapsibleAppBarScaffold` (Ghost search, Equalizer, Audio cutter,
  About, Profile, Customize profile), `QueueScreen`, `QueuesFragment`, `QueueBrowseScreen`,
  `GhostSettingsScreen`, `UiCustomizerScreen`, `SongNotesScreen`, `LyricsEditorScreen`,
  `BatchTagEditorScreen`, `SoundSettingsScreen` modal content.
- **Modal top-ups:** `ProfileRecapHubScreen` keeps `safeDrawing` (full-screen dialog, not a
  shell screen).

## IME inventory (B — non-search fields)

- **Compose:** `compose/Dialog.kt` InputDialog, `SongNotesScreen`, `ProfileEditSheet`,
  `BackgroundColorSheet`, `ScrobblingServiceLoginFragment`, `SoundSettingsScreen`/
  `AdvancedTempoControls` (and the Lyrics editor screen bottom bar, `max(chrome, IME)`).
- **DialogFragment windows:** `FolderNameDialog`, `FolderTransferDialog`,
  `PlaylistImportConflictDialog`, `IgnoreKeywordsPreferenceDialog`,
  `TagSplitCustomSeparatorsDialog`, `SeekToDialogFragment`, `CreatePlaylistDialog`,
  `ScrobblingServiceLoginFragment` (sheet).
- **View tag editors:** `AbsTagEditorActivity` scroll padding + focused-field scrolling; save
  FAB uses IME insets.
- **Verified already safe:** `SetupWizardScreen` and `LyricsTranslationEditorDialog`
  (`safeDrawing`); `LyricsSyncEditor` inherits the editor's whole-screen
  `max(floating chrome, IME)` padding.

## Merge reconciliation (merger-ux9)

- `FloatingChromePadding.contentBottomPadding()` / `applyToContent()` gained optional
  `imeBottomInset` + `imeClearance`: the result is `max(chrome, IME + field clearance + 16 dp)`.
  Quick search, search results, detail search and queue search use it, so the keyboard adds
  scroll room without changing the chrome formula or reflowing the screen.
- `AbsRecyclerViewFragment` keeps the ux-ime9a `searchFieldBottomInset` snapshot (pinned field
  + list room) and the ux-ime9b `applyContentBottomPadding()` (single formula). The old
  local search-padding constants are gone. Tab navigation and `navigateAuroraSearch` are
  untouched.
- `QuickSearchSupport` keeps the ux-ime9a measured mini-player fallback and Back reset while
  using the shared helper for list padding (IME included). No duplicated padding path.
- **New ui-kit containers:**
  - `AuroraModal` / `AuroraModalContent` apply system-bar insets and `imePadding()` once.
  - `AuroraSheet` now wraps its content with `imePadding()` at the container level, so a text
    field can never be covered; `ProfileEditSheet` and `BackgroundColorSheet` dropped their
    inner `imePadding()` to avoid a double inset.
  - `AuroraModalDialogFragment` keeps `SOFT_INPUT_ADJUST_RESIZE`; `AuroraSheetDialogFragment`
    now also resizes for the IME. Modal/sheet lists use the platform inset window, never the
    shell `floatingChromeBottomPadding()` (the shell is behind the scrim).
- `InsetsExt` remains idempotent; no new inset wrapper is stacked on the same view.

## Audit gaps checked (no code change)

- `SingleSelectionDialog` and `ActionOnCoverPreferenceDialog`: platform AlertDialogs with a
  symmetric 24 dp vertical list padding and platform inset decoration; container migration is
  owned by the later dialogs briefs.
- `ClearQueueActionPreferenceDialog` / `SongClickActionPreferenceDialog`: platform dialogs
  already got the audited 24 dp bottom padding.
- `ShuffleModeBottomSheet` (legacy `BottomSheetDialogFragment`) is a short list inside a
  platform sheet with navigation-bar handling and 16 dp bottom.
- `LyricsSyncEditor` is hosted by `LyricsEditorScreen`, whose whole scaffold is padded by
  `max(floating chrome, IME)`; its offset field and list stay above the keyboard.

## docs/CODE_MAP.md

Add:

- `ui/component/base/FloatingChromePadding.kt` — one bottom-padding rule for content behind
  the shell; `applyToContent` (force `clipToPadding = false`), `applyToModal`; optional
  IME inset/clearance.
- `ui/component/compose/FloatingChrome.kt` — `floatingChromeBottomPadding()` and
  `modalBottomPadding()`.
- `ui/component/base/DialogIme.kt` — `DialogFragment.applyImeSafeWindow()`.
- `ui/component/base/SearchBackCallback.kt` — IME → clear query → origin Back contract plus
  `isImeVisible()` / `hideIme()`.

Update:

- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — search IME snapshot state, push-only
  search path and `floatingChromeMargin`.
- `ui/component/base/AbsRecyclerViewFragment.kt` — shared chrome + IME list padding, search
  Back.
- `ui/component/base/QuickSearchSupport.kt` — shared chrome + IME target, search Back.
- `ui/component/base/AbsRecyclerViewCustomGridSizeFragment.kt`,
  `ui/component/base/AbsTagEditorActivity.kt`, `extensions/InsetsExt.kt` — shared helper /
  idempotent IME insets.
- `ui/component/compose/CollapsibleAppBar.kt` — scaffold bottom inset from the helper.
- `ui/component/compose/container/AuroraSheet.kt` — container-level `imePadding()`.
- `ui/component/compose/container/AuroraDialogFragment.kt` — IME resize for the modal and
  sheet bridges.
- `ui/screen/library/search/SearchFragment.kt`, `ui/screen/ghost/GhostSearchScreen.kt`,
  `ui/screen/queue/QueueScreen.kt`, `ui/screen/queue/QueueFragment.kt`,
  `ui/screen/queue/QueuesFragment.kt`, `ui/screen/settings/SettingsSearchDialog.kt`,
  `ui/dialogs/playlists/AddToPlaylistDialog.kt`,
  `ui/screen/tageditor/SongTagEditorActivity.kt`,
  `ui/screen/lyrics/LyricsEditorScreen.kt` — search/IME/Back or shared bottom spacing.
- AndroidManifest — `adjustResize` for MainActivity and SongTagEditorActivity.

## docs/FEATURES.md

Add to section 7 (Search and library):

- **Global and inline search** — search opens on top of its origin; Back hides the keyboard,
  clears the query, then returns to the origin with scroll/tab/folder state; results scroll
  above the keyboard.
- **Ghost/settings/queue/playlist/lyrics/tag search** — fields and results stay above the
  keyboard; transient pickers dismiss after the IME.

Add to section 8 (Queue): the queue search pill sits above the keyboard and Back hides the IME,
then clears the query, then closes the queue.

Add to section 9 (UI, Themes & System):

- **Shared floating-chrome spacing** — every shell list/grid/detail/settings/queue screen and
  long sheet reserves one bottom inset: animated mini player + bottom search field +
  navigation/More row + navigation bar + 16 dp. View lists use
  `FloatingChromePadding.applyToContent`; Compose uses `floatingChromeBottomPadding()`; modal
  content uses `modalBottomPadding()` and never the shell value.
- **Keyboard-safe fields** — Compose editors/sheets use `WindowInsets.ime`; dialog windows
  resize; View tag editors scroll the focused field above the keyboard; shared modal/sheet
  containers add the IME inset once.
- **Search Back contract** — IME first, then the query, then the origin screen.

## docs/MISSING_FEATURES.md

No change: these were defects, not missing Musicolet features.

## ADR-083 input (docs-sync)

Include in "Modal and sheet standard + IME/bottom-padding helpers":

- Shell content bottom padding = navigation row + animated mini player + bottom search field
  (when not carried by the mini player) + navigation-bar inset + 16 dp; one helper, no
  per-screen constants, no double inset.
- `max(chrome, IME + field clearance + 16 dp)` when a search field is focused.
- Modal/sheet content uses the container's system-bar + IME insets, never the shell chrome.
- Search Back order is IME → clear query → origin; search is pushed on top of its origin;
  transient pickers close after the IME.
- `AuroraModal`/`AuroraSheet` and their DialogFragment bridges own the IME inset; inner
  content must not add a second one.

## Verification

- `.orchestra/build-gate.ps1` → `:app:compileGithubDebugKotlin` green.
- One focused self-review against `.orchestra/PATCH_BASE`; no lint, emulator or test run.
