# ux-ime9b DOCS_DELTA

## Scope

Shared floating-chrome bottom spacing and non-search IME safety. Search entries, search
IME/Back/origin behaviour, the manifest window/IME foundation and any duplicate keyboard work
remain owned by ux-ime9a; they are listed below only as explicit non-changes.

## Decisions

- **One formula.** Shell content bottom padding =
  `navigationHeightWithInsets` (navigation/More row + system navigation bar)
  + animated mini-player margin (`LibraryMargin.margin`, which already contains the bottom
  search field when the mini player is visible)
  + the bottom search field height when the mini player is not carrying it
  + 16 dp.
- **Legacy lists keep their quick-search clearance.** In the non-Aurora View quick-search
  screens the mini-player margin never contains the search field, so the helper receives the
  fixed 56 dp legacy accessory height and is told it is *not* carried by the mini player.
- **Modals do not use shell chrome.** Dialogs/sheets sit above the shell, so their long content
  uses the navigation-bar inset + 16 dp only (`modalBottomPadding()` /
  `FloatingChromePadding.applyToModal`). `ProfileRecapHubScreen` and other full-screen dialogs
  keep their existing `safeDrawing` handling.
- **IME approach.** Compose screens use `WindowInsets.ime` (`imePadding`, or
  `max(floating chrome, IME)` for bottom bars). `DialogFragment` windows that host non-search
  text fields set `SOFT_INPUT_ADJUST_RESIZE` through `applyImeSafeWindow()`. The View tag editors
  recompute insets and scroll the focused field above the keyboard because the activity is
  edge-to-edge and the window is not resized.
- **No new user-facing strings, preferences, Room state or assets.**

## Inventory — bottom padding

### Shared implementation

- New: `app/src/main/java/com/ssilencce/ui/component/base/FloatingChromePadding.kt`
  — `contentBottomPadding()`, `applyToContent()` (RecyclerView; sets `clipToPadding = false`),
  `applyToModal()` (dialog/sheet RecyclerView), `EXTRA_SPACE_DP = 16`,
  `LEGACY_SEARCH_ACCESSORY_DP = 56`, `findSlidingMusicPanelActivity()`.
- New: `app/src/main/java/com/ssilencce/ui/component/compose/FloatingChrome.kt`
  — `floatingChromeBottomPadding()` and `modalBottomPadding()`.
- New: `app/src/main/java/com/ssilencce/ui/component/base/DialogIme.kt`
  — `DialogFragment.applyImeSafeWindow()`.
- `AbsSlidingMusicPanelActivity` exposes `floatingChromeMargin` (the existing animated
  mini-player LiveData) next to the synchronous `navigationHeightWithInsets`.

### View screens covered

- `AbsRecyclerViewFragment` and `AbsRecyclerViewCustomGridSizeFragment`: Songs, Albums, Artists,
  Album artists, Composers, Genres, Years, Playlists, Folders (list and grid); grid item margins
  are preserved on the other sides.
- `QuickSearchHost`: Album detail, Artist detail, Genre detail, Playlist detail, Year detail,
  Folder detail and `DetailListFragment` (Most played / Recently added / related lists).
- `HomeFragment` (home list), `SearchFragment` (search results), `PlayInfoFragment` (song/album
  info scroll view).
- `PreferenceScreenFragment`: all Settings preference screens.
- Dialog/sheet lists: `ClearQueueActionPreferenceDialog`, `SongClickActionPreferenceDialog`,
  `NamedQueueMergeDialog`, `FolderTransferDialog` folder picker, `SetupFolderPicker`,
  `AlbumCoverPickerDialog` grid. `dialog_recycler_view.xml`, `dialog_multi_check.xml` and
  `dialog_progress_recycler_view.xml` also get `android:clipToPadding="false"`.
- `InsetsExt` applies insets idempotently (captured base + current insets), so rotation, the More
  row and IME changes no longer freeze the first inset pass.

### Compose screens covered

- `CollapsibleAppBarScaffold` (shared): Ghost search, Equalizer, Audio cutter, About, Profile,
  Customize profile. The old per-caller `miniPlayerMargin` argument was removed.
- `QueueScreen` (queue destination), `QueuesFragment` (queue manager), `QueueBrowseScreen`
  (saved-queue browser; replaces the hard-coded 120 dp).
- `GhostSettingsScreen`, `UiCustomizerScreen`.
- `SongNotesScreen`, `LyricsEditorScreen`, `BatchTagEditorScreen` (bottom bar above the chrome).
- Modal/sheet content: `SoundSettingsScreen`, plus the dialog/sheet lists above.
- `ProfileRecapHubScreen` intentionally keeps `WindowInsets.safeDrawing` (it is a full-screen
  dialog, not a shell screen).

## Inventory — IME safety (non-search fields)

- `ui/component/compose/Dialog.kt` InputDialog — IME padding on the scrollable text column.
- `SongNotesScreen`, `ProfileEditSheet`, `BackgroundColorSheet`,
  `ScrobblingServiceLoginFragment`, `SoundSettingsScreen`/`AdvancedTempoControls` — `imePadding`
  and scrollable content.
- `NotPlayedDaysDialogFragment` — resize window + scrollable content column.
- `applyImeSafeWindow()` in `onStart`: `FolderNameDialog`, `FolderTransferDialog`,
  `PlaylistImportConflictDialog`, `IgnoreKeywordsPreferenceDialog`,
  `TagSplitCustomSeparatorsDialog`, `SeekToDialogFragment`, `CreatePlaylistDialog`,
  `ScrobblingServiceLoginFragment`.
- `AbsTagEditorActivity` (single song / album / artist tag editors): scroll container uses
  `applyImeScrollableInsets()` (padding + focused-field scrolling), save FAB uses `ime = true`.
- Already IME-safe and verified, not changed: `SetupWizardScreen` and
  `LyricsTranslationEditorDialog` use `WindowInsets.safeDrawing`; inner option/paste dialogs are
  standard Compose/platform dialogs that resize for the keyboard.

## Missed-screen sweep findings (fixed)

- Home list used mini-player margin only (no navigation row/search inset).
- Search result list used the fixed `fab_size_padding` margin instead of the full chrome.
- Play info scroll view only reserved the system bar; content could end under the navigation row.
- Queue browser used a hard-coded 120 dp bottom pad; the queue manager list used a flat 16 dp.
- Settings preference list lost the navigation/search space whenever the mini player was hidden.
- Equalizer passed its own mini-player value to the shared scaffold; now all scaffold users share
  the helper.
- Ghost search had a hard-coded 96 dp list pad; the shared scaffold now provides the chrome.
- Song notes used Scaffold default insets with no shell clearance; batch tag editor content and
  save bar sat under the chrome and ignored the keyboard; sound settings sheet had only 16 dp
  bottom and no IME padding.
- `InsetsExt` applied insets once and ignored later IME dispatches (root cause for View editors).

## Deliberately not changed (owned by ux-ime9a)

- `QuickSearchBar`, search focus/ime behaviour of `SearchFragment`, `GhostSearchScreen` text
  field, `SettingsSearchDialog`, Queue search fields, `AddToPlaylistDialog` search and
  MusicBrainz search.
- Manifest `windowSoftInputMode` and the shared search/Back/navigation origin fix.
- No navigation graph, search `popUpTo`, or icon changes.

## Helper usage contract for the parallel ui-kit containers

- **Screen list/grid/scroll content (Compose):**
  `contentPadding = PaddingValues(..., bottom = floatingChromeBottomPadding())`.
  Do not add a second navigation-bar padding on the same container.
- **Long sheet/modal content (Compose):**
  `contentPadding = PaddingValues(..., bottom = modalBottomPadding())`; when the content hosts
  a text field add `Modifier.imePadding()` (or a bottom bar bounded by
  `max(modalBottomPadding(), WindowInsets.ime...)`). Never use `floatingChromeBottomPadding()`
  inside `AuroraModal`/`AuroraSheet`, because the shell chrome is behind the scrim.
- **View RecyclerView behind the shell:**
  `FloatingChromePadding.applyToContent(recyclerView, resources, navigationHeightWithInsets, margin, searchAccessoryHeight, searchAccessoryCarriedByMiniPlayer, extraBottomPadding)`.
  Do not set its bottom padding separately; the helper forces `clipToPadding = false`.
- **View RecyclerView inside a dialog/sheet:** `FloatingChromePadding.applyToModal(recyclerView, resources)`.
- **DialogFragment with text fields:** call `applyImeSafeWindow()` from `onStart()`; keep the
  content scrollable if it can be taller than the resized window.
- **Full-screen editor with a bottom bar:** bottom padding =
  `max(floatingChromeBottomPadding(), WindowInsets.ime.asPaddingValues().calculateBottomPadding())`.

## docs/FEATURES.md — add to section 9 (UI, Themes & System)

- **Shared floating-chrome spacing** — every scrollable library list/grid, entity detail,
  Settings screen, queue screen and long sheet reserves one shared bottom inset: the animated
  mini player + bottom search field + navigation/More row + system navigation bar + 16 dp.
  View lists use `FloatingChromePadding.applyToContent` (with `clipToPadding = false`); Compose
  screens use `floatingChromeBottomPadding()`; modal/sheet content uses
  `modalBottomPadding()`. The last row can always be scrolled clear of the overflowing chrome,
  and the rule follows the navigation/More and mini-player animations instead of per-screen
  constants.
- **Non-search keyboard safety** — non-search text fields in dialogs, sheets and editors stay
  above the keyboard: Compose editors use `WindowInsets.ime`, dialog windows resize, and the
  View tag editors pad and scroll the focused field above the IME.

## docs/CODE_MAP.md — add/update

### Add

- `ui/component/base/FloatingChromePadding.kt` — Purpose: one bottom-padding rule for content
  behind the floating shell chrome. Responsibilities: compute navigation + mini player +
  bottom-search + 16 dp; apply it to View RecyclerViews (`clipToPadding = false`); provide the
  modal navigation-bar variant; locate the sliding shell activity. Consumed by
  `AbsRecyclerViewFragment`, `QuickSearchHost`, `HomeFragment`, `SearchFragment`,
  `PlayInfoFragment`, `PreferenceScreenFragment`, the Compose helper and future ui-kit
  containers. Notes: legacy quick search is 56 dp and is never carried by the mini-player margin.
- `ui/component/compose/FloatingChrome.kt` — Purpose: Compose access to the shared floating-chrome
  spacing. Responsibilities: `floatingChromeBottomPadding()` (reads
  `AbsSlidingMusicPanelActivity.navigationHeightWithInsets`, `floatingChromeMargin` and
  `bottomSearchAccessoryHeight`), `modalBottomPadding()` for sheets/dialogs. Consumed by
  `CollapsibleAppBarScaffold`, queue screens, profile, settings, notes and editors.
- `ui/component/base/DialogIme.kt` — Purpose: resize dialog/sheet windows that host non-search
  text fields. Responsibilities: `DialogFragment.applyImeSafeWindow()` sets
  `SOFT_INPUT_ADJUST_RESIZE`. Consumed by the folder, playlist, sort-keyword, seek, queue-name
  style dialogs and the scrobbling login sheet.

### Update

- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — also exposes `floatingChromeMargin`
  (animated mini-player margin LiveData) for the shared bottom-padding helper.
- `ui/component/base/AbsRecyclerViewFragment.kt` — bottom padding now comes from
  `FloatingChromePadding` and re-applies on navigation-height changes; the legacy search
  constant is gone.
- `ui/component/base/AbsRecyclerViewCustomGridSizeFragment.kt` — keeps grid margins and delegates
  the bottom side to the shared helper.
- `ui/component/base/QuickSearchSupport.kt` — detail quick-search host uses the shared helper for
  the list padding; the measured mini-player fallback and 56/72 dp literals were removed.
- `ui/component/base/AbsTagEditorActivity.kt` — IME-aware scroll container and save FAB.
- `ui/component/compose/CollapsibleAppBar.kt` — scaffold bottom inset now comes from
  `floatingChromeBottomPadding()`; `miniPlayerMargin` parameter removed.
- `extensions/InsetsExt.kt` — inset application is idempotent and supports IME; adds
  `applyImeScrollableInsets()` for edge-to-edge View scroll containers.
- `ui/screen/settings/PreferencesScreenFragment.kt` — Settings lists use the shared helper.
- `ui/screen/library/home/HomeFragment.kt`, `ui/screen/library/search/SearchFragment.kt`,
  `ui/screen/info/PlayInfoFragment.kt` — mini-player-only padding replaced by the shared helper.
- `ui/screen/queue/QueueScreen.kt`, `ui/screen/queue/QueuesFragment.kt`,
  `ui/screen/queue/QueueBrowseScreen.kt` — shared helper; hard-coded bottom pads removed.
- `ui/screen/settings/GhostSettingsScreen.kt`, `ui/screen/settings/customizer/UiCustomizerScreen.kt`,
  `ui/screen/notes/SongNotesScreen.kt`, `ui/screen/lyrics/LyricsEditorScreen.kt`,
  `ui/screen/tageditor/BatchTagEditorScreen.kt` — shared helper and IME handling.

## docs/MISSING_FEATURES.md

No change: the document has no open keyboard/bottom-padding gap bullet for this area.

## ADR

No new ADR in this worker. The shared helper is part of the planned ADR-083 "Modal and sheet
standard + IME/bottom-padding helpers" that docs-sync owns; the usage contract above is the
input for that ADR.

## Verification

- `.orchestra/build-gate.ps1` (`:app:compileGithubDebugKotlin`) green.
- No lint, emulator or device run (per worker protocol).
- Parent `ux-ime-nav` remains open until ux-ime9a integrates search/Back/manifest work.
