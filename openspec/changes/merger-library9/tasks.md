# Tasks — merger-library9

- [x] Read `AGENTS.md`, the run-9 protocol, the ui-dialogs-library records and the inherited
      ux-ime-nav/ui-kit helpers.
- [x] Apply `patches/ui-dialogs-library.patch` with `git apply --3way`.
- [x] Resolve `NotPlayedDaysDialog.kt`: shared `AuroraModal` radio rows + IME-safe scroll; keep
      `applyImeSafeWindow()` on the dialog host.
- [x] Resolve `CreatePlaylistDialog.kt`: shared playlist editor modal; keep inline state, cover
      actions, callback contract and the IME window helper.
- [x] Resolve `PlaylistImportConflictDialog.kt`: shared `AuroraModalContent` radio rows; keep the
      applying lock, cancel contract and IME window helper.
- [x] Resolve `FolderNameDialog.kt`: shared input content with focus request; keep folder
      create/rename, SAF retry and IME window helper.
- [x] Resolve `FolderTransferDialog.kt`: shared picker/progress/result content and
      `AuroraChoiceRow`; keep SAF retry, folder operations, IME helper and the inherited 8 dp
      list bottom padding.
- [x] Resolve `BatchTagEditorScreen.kt`: per-file `AuroraSheet` plus the inherited
      `floatingChromeBottomPadding` screenshot bar clearance.
- [x] Verify the remaining migrations (`AudioFocusAskDialog`, `ComposeChoiceDialog`,
      `MultiCheckDialog`, `SAFDialog`, `SongListInfoDialog`, `WebSearchDialog`,
      `BlacklistWhitelistDialog`, `FolderChooserDialog`, `AddToPlaylistDialog`,
      `AlbumCoverPickerDialog`, `EditPlaylistDialog`, `ImportPlaylistDialog`,
      `DeletePlaylistDialog`, `RemoveFromPlaylistDialog`, `DeleteSongsDialog`,
      `ExcludeFolderDialog`, `FolderInfoDialog`, `HideSongsDialog`, `SimpleConfirmDialogFragment`,
      `PlaylistEditorModal`, `MusicBrainzSearchDialogFragment` and the tag-editor callers).
- [x] Compile gate green (`.orchestra/build-gate.ps1`).
- [x] Focused diff self-review against `.orchestra/PATCH_BASE`; no unrelated edits.
- [x] Preserve `openspec/changes/ui-dialogs-library/{proposal,tasks,DOCS_DELTA,STATUS}`.
- [x] Write this checklist, `DOCS_DELTA.md` and `STATUS`.
