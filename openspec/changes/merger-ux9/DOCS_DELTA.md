# merger-ux9 DOCS_DELTA

## Scope

This is a merge record, not a new feature. The documentation to apply is in
`openspec/changes/ux-ime-nav/DOCS_DELTA.md` (parent) plus the preserved child deltas
`ux-ime9a/DOCS_DELTA.md` and `ux-ime9b/DOCS_DELTA.md`. No additional FEATURES/CODE_MAP bullets
are needed beyond that parent file.

## Conflicts resolved (11 files)

| File | Resolution |
|------|------------|
| `AbsRecyclerViewFragment.kt` | Kept ux-ime9a `searchFieldBottomInset` flow + Back; adopted `applyContentBottomPadding()`; helper now receives IME inset/clearance; removed the old local constants/function |
| `AbsSlidingMusicPanelActivity.kt` | Kept `imeBottomInset` / `searchFieldBottomInset`; added `floatingChromeMargin` |
| `QuickSearchSupport.kt` | Kept ux-ime9a bar target, mini-player fallback, reset revision and Back callback; list padding now `FloatingChromePadding` with IME room |
| `compose/Dialog.kt` | Kept ui-kit `AuroraModal`/`InputModal`; dropped ux-ime9b's pre-ui-kit dialog body (the shared modal is IME-safe) |
| `SearchFragment.kt` | Kept SearchBackCallback and helper; replaced the custom IME inset listener with the shared helper + `searchFieldBottomInset` flow |
| `LyricsEditorScreen.kt` | Union: ui-kit modal imports + `floatingChromeBottomPadding` (already used by the screen) |
| `SongNotesScreen.kt` | Union: ui-kit modal imports + shared chrome padding; `imePadding()` kept |
| `SeekToDialogFragment.kt` | Kept `AuroraModalDialogFragment` + `InputModalContent`; kept `applyImeSafeWindow()` |
| `NamedQueueMergeDialog.kt` | Kept ui-kit `AuroraModal` + scrollable rows; dropped ux-ime9b's old inline dialog body |
| `QueueScreen.kt` | Union: ui-kit containers + shared chrome padding; ux-ime9a IME pill/list/Back preserved |
| `QueuesFragment.kt` | Union: ui-kit InputModal/ConfirmModal + shared chrome padding |

## Decisions

- **One search-list rule.** `contentBottomPadding = max(chrome, ime + field clearance + 16 dp)`.
  The keyboard adds scroll room; it never reflows the background or changes the chrome formula.
- **AuroraModal/AuroraSheet own the IME inset.** Modal content already uses system bars +
  `imePadding`; `AuroraSheet` now adds `imePadding()` once at container level. The two sheet
  editors that had their own `imePadding()` (profile edit and background color) dropped it to
  avoid duplicate space. Modal/sheet lists never use `floatingChromeBottomPadding()`.
- **Legacy bridges match.** `AuroraModalDialogFragment` already resized; the unused
  `AuroraSheetDialogFragment` bridge was brought to the same `SOFT_INPUT_ADJUST_RESIZE` rule.
- **No navigation or icon changes.** `navigateAuroraSearch`, tab `popUpTo`/`restoreState`, the
  search inventory rows and all inherited ui-kit/icon-semantics work are unchanged.
- **Platform choice dialogs left as-is.** `SingleSelectionDialog` and
  `ActionOnCoverPreferenceDialog` already have a symmetric 24 dp list padding inside a
  platform-inset AlertDialog; migrating their container is owned by the later dialogs briefs.
- **`LyricsSyncEditor` needs no local inset.** Its parent `LyricsEditorScreen` pads the whole
  scaffold by `max(chrome, IME)`; adding another inset would duplicate it.
- **Parent complete.** `ux-ime-nav/STATUS` = DONE because A (search/Back/IME) and B (shared
  bottom spacing/non-search IME) are both implemented after this merge.

## Verification

- `.orchestra/build-gate.ps1` → BUILD SUCCESSFUL (`:app:compileGithubDebugKotlin`).
- One focused diff review against `.orchestra/PATCH_BASE`; no lint, emulator, device or test
  run. No main-repo/other-worktree/config/history/version/README/metadata change.
