# Docs delta — merger-library9 (run 9)

## Scope

`openspec/changes/ui-dialogs-library/DOCS_DELTA.md` is the authoritative delta for the
library dialog migration: its section 1 inventory table, section 2 `docs/FEATURES.md` bullet,
section 3 `docs/CODE_MAP.md` entries and section 4 missing-features note apply unchanged to
this merged tree. ADR-083 (shared modal and sheet standard, from
`openspec/changes/ui-kit/DOCS_DELTA.md`) covers the architectural decision; no new ADR and no
`docs/agents/domain.md` ADR-count change are required.

The only merged-specific additions/corrections to apply on top of that delta are below.

## `docs/CODE_MAP.md` additions

- `ui/dialogs/SimpleConfirmDialogFragment.kt` — generic shared confirmation modal for View and
  Activity hosts; reports confirmed true/false through the FragmentResult API, guards duplicate
  results and ignores cancel-after-result.
- `ui/dialogs/playlists/PlaylistEditorModal.kt` — shared create/edit playlist form built on
  `AuroraModalContent`; cover preview + action modal, name/description fields with IME
  Next/Done handling and inline name error.
- `ui/screen/tageditor/MusicBrainzSearchDialogFragment.kt` — two-field title/artist Aurora modal
  search form returning the query through FragmentResult; Search stays disabled until both fields
  are filled.

## `docs/CODE_MAP.md` corrections

- `ui/dialogs/MultiCheckDialog.kt` — keeps the `Builder`/`MultiCheckConfig`/
  `MultiCheckCallback2` API; list is now hosted in `AuroraSheetDialogFragment` with
  `AuroraSheetSurface` and multi-select `AuroraChoiceRow`s.
- `ui/dialogs/SongListInfoDialog.kt` — `AuroraSheetDialogFragment` multi-select sheet; the
  2-field cap disables unchecked rows once reached.
- `ui/dialogs/library/FolderChooserDialog.kt` — Compose folder list in an
  `AuroraSheetDialogFragment`; the header back arrow replaces the old `..` row and the folder
  traversal still hides the back arrow at a storage root.
- `ui/dialogs/playlists/ImportPlaylistDialog.kt` — Compose device-playlist list in an
  `AuroraSheetDialogFragment`; the song multi-select uses `ChoiceModal`.
- `ui/dialogs/songs/DeleteSongsDialog.kt` — `AuroraModalDialogFragment`; API 30+ keeps the
  immediate system delete request, below 30 the confirm and progress states use
  `ConfirmModal`/`AuroraModalContent`.
- `ui/screen/tageditor/BatchTagEditorScreen.kt` — per-file field editor is `AuroraSheet` (no
  custom full-window `Dialog`), and the screen keeps its inherited `floatingChromeBottomPadding`
  / IME save-bar clearance.
- `ui/component/base/AbsTagEditorActivity.kt` — image actions and default genre use the
  shared choice rows through `ComposeChoiceDialogFragment`.
- `ui/screen/tageditor/{Song,Album,Artist}TagEditorActivity.kt` — destructive-save and
  MusicBrainz flows use `SimpleConfirmDialogFragment`, `ComposeChoiceDialogFragment` and
  `MusicBrainzSearchDialogFragment`; no platform alert windows remain.

## `docs/FEATURES.md`

Extend the **Shared modal and sheet standard** bullet exactly as in
`openspec/changes/ui-dialogs-library/DOCS_DELTA.md` §2, with one merged clarification:

- Input-bearing migrated dialogs (`FolderNameDialog`, `CreatePlaylistDialog`,
  `PlaylistImportConflictDialog`, `NotPlayedDaysDialog`, `FolderTransferDialog`) also keep the
  ux-ime-nav resize window (`applyImeSafeWindow`) alongside `AuroraModalContent`'s `imePadding`,
  so their last field and action row stay above the keyboard.

## Decisions

- **NotPlayedDaysDialog conflict:** the shared `AuroraModal` radio rows and IME-safe scroll win;
  the inherited `applyImeSafeWindow()` stays in `onStart`.
- **CreatePlaylistDialog conflict:** the shared `PlaylistEditorModal` form wins; the dialog keeps
  its in-memory name/description/cover state, cover action modal, `PlaylistCreatedCallback`
  contract and IME window helper.
- **PlaylistImportConflictDialog conflict:** the shared `AuroraModalContent` radio rows win; the
  applying lock (`setCancelable`, dismiss guards), `onCancel` import cancellation and IME helper
  are preserved.
- **FolderNameDialog conflict:** the shared `AuroraModalContent` input wins; folder
  create/rename, SAF retry and `FolderDetailFragment.onFolderRenamed()` are unchanged, and the
  field still autofocuses.
- **FolderTransferDialog conflict:** the shared loading/picking/running/finished content wins;
  folder operations, SAF retry, progress and original-removal flow are unchanged. The inherited
  `PaddingValues(bottom = 8.dp)` list clearance is restored on the folder picker.
- **BatchTagEditorScreen conflict:** keep the shared `AuroraSheet` per-file editor and the
  inherited screen-level `floatingChromeBottomPadding` + IME save-bar clearance.
- No new string, preference, Room state, version, test, README, metadata, contributor or config
  change. English `values/strings.xml` only (no strings were added).

## Verification

- `.orchestra/build-gate.ps1` (`:app:compileGithubDebugKotlin`) green after the merge.
- One focused diff review against `.orchestra/PATCH_BASE`; only the assigned library-dialog
  files and the two openspec records differ.
