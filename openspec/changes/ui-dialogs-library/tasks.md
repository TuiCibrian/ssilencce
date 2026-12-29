# Tasks - ui-dialogs-library

## Simple modals / confirms
- [x] `AudioFocusAskDialog` -> `ConfirmModal` bridge
- [x] `SAFDialog` -> `ConfirmModal` bridge
- [x] `DeletePlaylistDialog`, `RemoveFromPlaylistDialog` -> `ConfirmModal`
- [x] `ExcludeFolderDialog`, `HideSongsDialog` -> shared confirm modal
- [x] `WebSearchDialog` -> `AuroraModal` action rows
- [x] `NotPlayedDaysDialog` -> `AuroraModalContent` (shared radio row + IME-safe field)

## Choice / list modals
- [x] `ComposeChoiceDialog` / `ComposeConfirmDialog` -> shared choice/action modal + `ConfirmModal`
- [x] `MultiCheckDialog` -> `AuroraSheet` + `AuroraChoiceRow` (multi)
- [x] `SongListInfoDialog` -> `AuroraSheet` + `AuroraChoiceRow` (multi, 2-field cap)
- [x] `PlaylistImportConflictDialog` -> `AuroraModal` with shared radio rows

## Sheets
- [x] `AddToPlaylistDialog` -> `AuroraSheetDialogFragment` + `AuroraSheetSurface`
- [x] `AlbumCoverPickerDialog` -> `AuroraSheetDialogFragment` + `AuroraSheetSurface`
- [x] `ImportPlaylistDialog` -> `AuroraSheetDialogFragment` (Compose list + song multi-check)
- [x] `BlacklistWhitelistDialog` -> `AuroraSheetDialogFragment` (Compose list, nested confirms)
- [x] `FolderChooserDialog` -> `AuroraSheetDialogFragment` (Compose folder list)
- [x] `BatchTagEditorScreen` per-file dialog -> `AuroraSheet`

## Playlist / folder editors
- [x] `CreatePlaylistDialog` / `EditPlaylistDialog` -> `AuroraModal` form with cover actions
- [x] `FolderInfoDialog` -> `AuroraModal` info content
- [x] `FolderNameDialog` -> `AuroraModal` input + IME
- [x] `FolderTransferDialog` -> `AuroraModal` for pick/progress/result
- [x] `DeleteSongsDialog` -> `AuroraModal` confirm/progress

## Tag editor / callers
- [x] `AbsTagEditorActivity` image actions + default genre -> shared choice modal
- [x] Song/Album/Artist tag editor confirms -> `ConfirmModal` bridge
- [x] `DetailListFragment` history confirm -> `ConfirmModal` bridge

## Sweep + verification
- [x] Search area for remaining ad-hoc dialogs/sheets and fix
- [x] IME / insets / drag-handle pass on every migrated sheet
- [x] Compile gate green
- [x] DOCS_DELTA + STATUS
