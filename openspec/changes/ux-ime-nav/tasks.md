# ux-ime-nav tasks

## A — search origin, Back order and search IME (ux-ime9a)

- [x] Inventory every search entry before/after (`ux-ime9a/DOCS_DELTA.md`).
- [x] Add `SearchBackCallback` (IME → clear query → origin) with a resumed-screen guard.
- [x] Publish `imeBottomInset` / `searchFieldBottomInset` from `AbsSlidingMusicPanelActivity`.
- [x] Push `nav_search` on top of the origin; keep tab popUpTo/restoreState unchanged.
- [x] Top-bar Search, library quick search, detail quick search: IME-aware field/list and Back.
- [x] Ghost search + PIN gate, Settings search, queue search, Add-to-playlist search,
      MusicBrainz search, lyrics search: keep fields above the keyboard.
- [x] Manifest `adjustResize` on MainActivity and SongTagEditorActivity.

## B — shared bottom spacing and non-search IME (ux-ime9b)

- [x] Add `FloatingChromePadding` (Views) and `floatingChromeBottomPadding()` /
      `modalBottomPadding()` (Compose) with one formula.
- [x] Apply it to every library list/grid/detail, Home, Search, Settings, Play info, queue
      screens, Ghost/Equalizer/Audio cutter/About/Profile/Customize, notes and editors.
- [x] Apply `applyToModal` / bottom padding to the audited dialog and sheet lists.
- [x] `InsetsExt` idempotent inset application; `AbsTagEditorActivity` focused-field scrolling.
- [x] Non-search Compose editors/sheets use `WindowInsets.ime`; dialog windows with text fields
      resize (`applyImeSafeWindow`).

## Merge reconciliation and parent completion (merger-ux9)

- [x] Apply `ux-ime9b.patch` with 3-way application; preserve ux-ime9a search fixes.
- [x] Resolve all conflicts by keeping the search IME target/Back contract and the shared
      chrome helper together (no duplicate insets, no navigation revert).
- [x] Extend the helper contract to `AuroraModal` / `AuroraSheet` / legacy bridges: modal and
      sheet fields stay above the IME, long content stays inside the inset window.
- [x] Reconcile the new ui-kit containers with the View dialog/sheet padding helper.
- [x] Sweep the parent audit once for remaining gaps (documented in
      `ux-ime-nav/DOCS_DELTA.md`; no unrelated migrations).
- [x] Compile gate green (`:app:compileGithubDebugKotlin`).
- [x] Focused self-review against `.orchestra/PATCH_BASE`.
- [x] Parent `STATUS` = `DONE` (A and B implemented).
