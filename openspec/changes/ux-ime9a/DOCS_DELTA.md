# ux-ime9a documentation delta

Search-only first half of `ux-ime-nav`. Parent brief remains open; do not mark `ux-ime-nav`
complete. `ux-ime9b` owns the remaining text fields and shared floating-chrome bottom padding.

## Search inventory (before → after)

| # | Search entry | Files | Before | After |
|---|--------------|-------|--------|-------|
| 1 | Top-bar library Search | `ui/screen/library/search/SearchFragment.kt`; `ui/component/base/AbsSlidingMusicPanelActivity.kt`; `AndroidManifest.xml` | Aurora entry used `popUpTo(startDestination){saveState}`, so Back landed on Home. Results had no IME bottom room. Back left the screen immediately after the keyboard. | Search is pushed on top of the origin (origin state kept). First Back hides IME, second clears the query, third returns to the origin. Result list adds IME bottom room; MainActivity is `adjustResize`. Toolbar arrow still closes search to the origin. |
| 2 | Library bottom search pill / inline quick search | `ui/component/base/AbsRecyclerViewFragment.kt`; `AbsSlidingMusicPanelActivity.kt` | Field pinned to `navigationHeightWithInsets` only; keyboard covered it. List padding ignored the IME. Back exited the list instead of clearing the query. | Field margin uses `searchFieldBottomInset = max(navigation, IME)`; list padding adds IME + search stack. Shared `SearchBackCallback` hides IME, clears the query (Compose text reseeded), then delegates. Works in Aurora and legacy. |
| 3 | Detail-screen inline quick search | `ui/component/base/QuickSearchSupport.kt`; detail fragments (album/artist/genre/playlist/year/folder/detail list) | Same hidden-field/list issue as #2; no Back query clearing. | `QuickSearchHost` uses the same IME-aware target, list padding and Back reset; category-passed `navigationHeightProvider` remains unchanged. |
| 4 | Ghost search (+ PIN gate) | `ui/screen/ghost/GhostSearchScreen.kt` | No `WindowInsets.ime`; keyboard could cover the list and PIN gate. Back popped the screen after the IME. | `imePadding()` on the content column and PIN gate; `BackHandler` hides the IME, then clears the query, then pops. Locked PIN keyboard is covered by the same handler. |
| 5 | Settings search | `ui/screen/settings/SettingsSearchDialog.kt` | Bottom sheet had no IME padding; keyboard could cover the result list. | `imePadding()` + `SOFT_INPUT_ADJUST_RESIZE`; sheet still dismisses after the IME (picker-like close, query clearing not forced). |
| 6 | Queue search | `ui/screen/queue/QueueScreen.kt`; `QueueFragment.kt` | Pill pinned to `navigationHeightWithInsets + 8 dp`; keyboard covered it and list bottom padding hid rows. Back dismissed the queue. | Pill target is `max(navigation, IME) + 8 dp`; list content padding adds IME + 72 dp. `BackHandler` hides IME, then clears `queueQuery`, then lets the queue close. Dialog window resizes. |
| 7 | Add-to-playlist search | `ui/dialogs/playlists/AddToPlaylistDialog.kt` | Playlist search field and list had no IME handling. | `imePadding()` + `SOFT_INPUT_ADJUST_RESIZE`; picker dismiss behaviour unchanged. |
| 8 | Tag editor MusicBrainz search | `ui/screen/tageditor/SongTagEditorActivity.kt`; `AndroidManifest.xml` | MusicBrainz dialog fields/buttons could sit under the keyboard; activity had no soft-input mode. | Dialog window uses `SOFT_INPUT_ADJUST_RESIZE`; SongTagEditorActivity declares `adjustResize`. |
| 9 | Lyrics search | `ui/screen/lyrics/LyricsEditorScreen.kt` (`LyricsSearchDialog`) | AlertDialog text fields/buttons could be covered by the keyboard. | `Modifier.imePadding()` + `DialogProperties(decorFitsSystemWindows = false)`. |
| 10 | Search entry points | `AbsSlidingMusicPanelActivity`; `AuroraNavigation`; `HomeFragment`; list toolbars; detail fragments | Aurora ribbon/drawer Search, Home search, hold-to-search category and list toolbars reached `nav_search` through mixed paths; the Aurora path cleared the origin. | Aurora paths use the new push-only search navigation; legacy list toolbar/Home and detail fragments already pushed directly and keep doing so. |

## Implementation notes

- New shared file `app/src/main/java/com/ssilencce/ui/component/base/SearchBackCallback.kt`:
  `SearchBackCallback` (IME → query → delegate, disabled while its fragment is not resumed)
  plus `View.isImeVisible()` / `View.hideIme()`.
- `AbsSlidingMusicPanelActivity` now exposes snapshot-backed `imeBottomInset`,
  `searchFieldBottomInset` and `isSearchSurfaceVisible`; `refreshImeBottomInset()` is fed by the
  existing window-insets listener. Search callbacks defer while an Aurora overlay or an
  expanded player sheet owns Back, so a hidden query is never cleared by accident. No polling
  or background work.
- `navigateAuroraDestination` keeps its existing tab behaviour. Only `R.id.nav_search` takes
  the new push path (`navigateAuroraSearch`); a category search requested while Search is open
  replaces the search screen without removing the origin.
- No new strings, no Room/schema change, no version/README/metadata change, no modal/sheet
  container migration.

## Decisions

- **Second Back clears the query, third leaves the origin.** The brief says "second
  clears/closes search"; for dedicated Search this means clearing the active query first.
  The toolbar arrow is treated as "close search" and still returns to the origin immediately.
- **Transient pickers do not clear their query on Back.** Settings search and add-to-playlist
  are dismissed by Back after the IME; forcing a query-clear step would break their existing
  picker contract. Dedicated and inline search surfaces follow the full three-step order.
- **Bottom-sheet windows use `adjustResize` in addition to Compose `imePadding`.** The two are
  mutually exclusive in practice: a resizing window reports no IME inset, and an edge-to-edge
  window reports the inset. This covers both Material `BottomSheetDialog` modes without a
  container migration.
- **Search IME state is published by the shell, not by a new global utility.** This keeps the
  change inside the existing View/Compose bridge and gives ux-ime9b a single state to reuse for
  the shared bottom-padding helper.

## DOCS: `docs/CODE_MAP.md`

Add a new entry:

- `ui/component/base/SearchBackCallback.kt` — Shared search Back contract. **Purpose:** keep
  search Back order consistent (IME → clear query → origin) across View and Compose search
  surfaces. **Responsibilities:** resumed-screen guard, delegate to the next back callback,
  `View.isImeVisible()` and `View.hideIme()` helpers. **Inputs:** host fragment, field visibility,
  IME/query predicates, clear/hide callbacks. **Outputs:** none. **Dependencies:**
  `OnBackPressedCallback`, `WindowInsetsCompat`. **Consumed by:** `SearchFragment`,
  `AbsRecyclerViewFragment`, `QuickSearchHost`. **Related files:** `AbsSlidingMusicPanelActivity`,
  `QuickSearchSupport.kt`.

Update these existing entries with the search IME/Back behaviour:

- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — add `imeBottomInset` /
  `searchFieldBottomInset` snapshot state and the push-only `nav_search` path.
- `ui/component/base/AbsRecyclerViewFragment.kt` — bottom search pill is IME-aware; list bottom
  padding clears the keyboard; Back clears search before leaving.
- `ui/component/base/QuickSearchSupport.kt` — detail quick search uses the same IME target and
  Back reset.
- `ui/screen/library/search/SearchFragment.kt` — IME-aware result list and three-step Back.
- `ui/screen/ghost/GhostSearchScreen.kt` — IME padding for content/PIN gate and Back order.
- `ui/screen/queue/QueueScreen.kt`, `ui/screen/queue/QueueFragment.kt` — IME-aware queue search
  pill/list and Back order; dialog resizes.
- `ui/screen/settings/SettingsSearchDialog.kt` — IME-safe settings search sheet.
- `ui/dialogs/playlists/AddToPlaylistDialog.kt` — IME-safe playlist search sheet.
- `ui/screen/tageditor/SongTagEditorActivity.kt` — MusicBrainz search dialog resizes for the IME.
- `ui/screen/lyrics/LyricsEditorScreen.kt` — lyrics search dialog is IME-safe.
- `AndroidManifest.xml` — MainActivity and SongTagEditorActivity declare `adjustResize`.

## DOCS: `docs/FEATURES.md`

Add/append to section 7 (Search and library):

- **Global search** — append: "Search opens on top of the originating screen; system Back first
  hides the keyboard, then clears the query, then returns to that screen with its scroll/tab/
  folder state. The result list scrolls above the keyboard. The toolbar arrow closes the search
  directly."
- **Ghost search** — append: "The ghost search field and PIN gate stay above the keyboard; Back
  hides the IME, clears the query, then leaves the screen."
- **Settings search** — append: "The search sheet resizes above the keyboard."
- **Standard search field** — replace "The queue search pill is bottom-pinned at
  `navigationHeightWithInsets + 8 dp`..." with "The queue search pill and the library quick-
  search pill are bottom-pinned at `max(navigationHeightWithInsets, IME) + 8 dp` and animate with
  the shared 260 ms FastOutSlowIn curve; while the keyboard is visible, list padding clears the
  IME and the pill, otherwise it clears the mini player and the bottom search accessory."

Add to the queue section (section 8, **Queue screen**):

- "The queue search pill sits above the keyboard; Back hides the IME, then clears the queue
  query, then closes the queue."

Add to the tag editor / lyrics areas:

- "MusicBrainz search (song tag editor) and the lyrics search dialog keep their fields and
  actions above the keyboard."

## DOCS: `docs/MISSING_FEATURES.md`

No feature can be removed for this half; the audit items were defects, not missing Musicolet
features. The ux-ime9b handoff below must be applied before the parent `ux-ime-nav` can be
marked complete.

## ADR note (for docs-sync / ui-kit ADR-083)

No separate ADR. When ADR-083 is written for the modal/sheet standard and IME/bottom-padding
helpers, include this search contract:

- Search surfaces are pushed on top of their origin, and Back order is IME → clear query →
  origin; transient pickers close after the IME.
- The shell publishes `imeBottomInset` / `searchFieldBottomInset`; pinned search fields use the
  max of navigation and IME, and their lists add IME scroll room without reflowing the screen.
- Modal/sheet containers keep their existing implementations in this half; only IME padding or
  window soft-input mode is added.

## Exact remaining handoff for ux-ime9b

Do not redo the search fixes above. Remaining work owned by ux-ime9b:

1. **Shared floating-chrome bottom padding:** implement one helper (Compose modifier/PaddingValues
   + View RecyclerView decoration with `clipToPadding=false`) driven by the existing synchronous
   navigation-height/mini-player state, equal to the visible bottom chrome (mini player,
   navigation/More row, bottom search pill, FABs) + navigation-bar inset + 16 dp. Apply it to
   every list, grid, settings screen, detail screen and long sheet. Replace the search-local
   padding in `AbsRecyclerViewFragment`, `QuickSearchSupport`, `QueueScreen`, `SearchFragment`
   and the hard-coded Ghost 96 dp/other margins where the shared helper supersedes them.
2. **Non-search text fields/dialogs from the parent audit:** `FolderNameDialog`,
   `FolderTransferDialog`, `NotPlayedDaysDialog`, `IgnoreKeywordsPreferenceDialog`,
   `TagSplitCustomSeparatorsDialog`, `PlaylistImportConflictDialog`, `LyricsSyncEditor`,
   `LyricsTranslationEditorDialog`, `SongNotesScreen`, `BackgroundColorSheet` hex field,
   `SeekToDialogFragment`, `ProfileEditSheet`, `ScrobblingServiceLoginFragment`,
   `GhostSettingsScreen`, `SetupWizardScreen`, `AdvancedTempoControls`, `BatchTagEditorScreen`,
   `ui/component/compose/Dialog.kt`, `QueuesFragment` rename field, and the remaining
   `AddToPlaylistDialog` create-playlist flow. Use the same `adjustResize` + `WindowInsets.ime`
   foundation; do not migrate their containers (ui-kit owns that).
3. **View list bottoms:** add `clipToPadding=false` and the shared bottom decoration/padding to
   the View RecyclerViews that still lack it (only the three `dialog_*` list layouts have it
   today).
4. **Do not change:** `SearchBackCallback`, `navigateAuroraSearch`, the search inventory rows
   above, `AbsSlidingMusicPanelActivity.imeBottomInset/searchFieldBottomInset`, or the existing
   tab popUpTo/restoreState behaviour.

## Verification

- `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1` →
  BUILD SUCCESSFUL (`:app:compileGithubDebugKotlin`, 0 errors). No lint, emulator or tests run.
- Focused self-review against `.orchestra/PATCH_BASE`: only search/IME/navigation files above
  were touched; inherited wave-1 code was preserved.
