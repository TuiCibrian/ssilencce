# DOCS_DELTA - merger-feedback9 (run 9)

Status: merged and compile-green. The imported `openspec/changes/ux-feedback/` records are
preserved unchanged; docs-sync should apply their proposal/DOCS_DELTA as the feature scope, with
the two corrections below. No Room schema change, no version change, English
`values/strings.xml` only, no tests, no new ADR beyond the imported ADR-084 proposal.

## 1. Correction to the imported feedback delta: snackbar offset

The imported ux-feedback DOCS_DELTA says the provider reports the collapsed peek/search/nav
height. The merged implementation instead reuses the shared synchronous chrome foundation:

- `AbsSlidingMusicPanelActivity.feedbackBottomInsetPx()` (in `AbsSlidingMusicPanelActivity.kt`)
  now calls `FloatingChromePadding.contentBottomPadding(resources, navigationHeightWithInsets,
  floatingChromeMargin.value, bottomSearchAccessoryHeight)` and subtracts the navigation-bar
  inset because `AuroraSnackbarOverlay` applies `navigationBarsPadding()` and `imePadding()`
  itself.
- The offset therefore follows the same animated mini-player + bottom-search stack and the
  synchronous navigation height as every list/detail screen, plus the shared 16 dp tap margin.
  There is no second `bottomSheetBehavior.peekHeight`/`navigationHeight` calculation.
- Docs should use this paragraph instead of the "peek height or navigation height" wording in
  `ux-feedback/DOCS_DELTA.md` section 1 and its CODE_MAP entry for
  `AbsSlidingMusicPanelActivity.kt`.

## 2. Correction to the imported loading sweep

Four Compose dialog call sites still used `androidx.compose.material3.CircularProgressIndicator`
after the library/settings dialog integrations. They now use `AuroraLoadingIndicator`, so the
imported claim that all Compose circular loading uses the shared glyph is true:

- `ui/dialogs/library/FolderChooserDialog.kt`
- `ui/dialogs/library/BlacklistWhitelistDialog.kt`
- `ui/dialogs/songs/DeleteSongsDialog.kt`
- `ui/dialogs/playlists/ImportPlaylistDialog.kt`

Add these four files to the `AuroraLoadingIndicator` consumed-by list in the CODE_MAP entry for
`ui/component/compose/AuroraStateViews.kt` (in addition to the screens listed by the imported
delta).

## 3. Merge reconciliation record

- Kept the newer `AuroraModal` / `AuroraSheet` / `AuroraModalContent` migrations and IME-safe
  windows in `FolderInfoDialog`, `FolderTransferDialog`, `RemoveMissingSongsDialog`,
  `ComposeChoiceDialog` and `SetupFolderPicker`; only their feedback-specific content changed
  (loading glyph, shared empty state, `showToast`).
- Kept the `AuroraModal` dialog in `FolderInfoDialog` instead of reintroducing `AlertDialog`;
  kept the `AuroraModalContent` loading shell in `FolderTransferDialog` and
  `RemoveMissingSongsDialog`; kept the `AuroraSheet` folder browser in `SetupFolderPicker`.
- Kept the integrated ux-ime-nav search IME/Back/origin code, `SearchBackCallback`,
  `DialogIme`, `floatingChromeBottomPadding()` and `FloatingChromePadding` unchanged.
- Kept the icon-semantics drawable mappings and shared R2 icon family; the feedback patch only
  changed hit targets/descriptions, not glyph meanings.
- Kept queue manual ordering, active-named activation, `NamedQueueChainPolicy` and the run-8
  features untouched. `NamedQueueRepository.restore()` only re-inserts the captured queue as a
  saved queue; it never re-activates it.

## 4. Decisions

- **Dialog/window feedback:** a resumed app activity gets the Aurora overlay; a visible
  `DialogFragment` gets the same overlay in its own decor; `ComposeChoiceDialog`'s Compose
  `Dialog` window is not detectable, so its shortcut result now routes through `showToast` but
  appears in the activity host behind the dialog (same limitation recorded by the imported
  delta).
- **Background fallback:** `Context.showToast`/`Fragment.showToast` remain the call-site API.
  When no resumed activity exists, `FeedbackHostRegistry` uses the platform Toast; the
  invisible `SongVideoPickerActivity` keeps its direct Toast.
- **Queue Undo:** the Undo action restores the captured `NamedQueueWithItems` snapshot with its
  original id and appends it at the end of the manual order; the source descriptor and scheduled
  play-again counters are not part of that snapshot, so they are not restored.
- **Snackbar vs local hosts:** queue swipe, equalizer and audio-cutter keep their local
  `SnackbarHostState` because the flow needs the action result, but render it with the shared
  `AuroraSnackbarHost` surface.

## 5. Verification

- `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra/build-gate.ps1`:
  `BUILD SUCCESSFUL`, exit 0 (twice: after conflict resolution and after the focused corrections).
- Focused diff review only; no lint, emulator or device run.
