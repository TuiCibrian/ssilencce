# DOCS_DELTA — ui-dialogs-library (run 9)

## 1. Inventory rows now done (ui-kit DOCS_DELTA §3.6 and §3.7)

All rows owned by `ui-dialogs-library` are migrated. Final containers:

| File | Final container |
| --- | --- |
| `ui/dialogs/AudioFocusAskDialog.kt` | `AuroraModalDialogFragment` + `ConfirmModal` |
| `ui/dialogs/ComposeChoiceDialog.kt` | `AuroraModalDialogFragment` + `ChoiceModal` / `AuroraActionRow` / `ConfirmModal` |
| `ui/dialogs/MultiCheckDialog.kt` | `AuroraSheetDialogFragment` + `AuroraSheetSurface` + `AuroraChoiceRow` (multi) |
| `ui/dialogs/NotPlayedDaysDialog.kt` | `AuroraModalDialogFragment` + `AuroraModal` + `AuroraChoiceRow` + IME-safe field |
| `ui/dialogs/SAFDialog.kt` | `AuroraModalDialogFragment` + `ConfirmModal` |
| `ui/dialogs/SongListInfoDialog.kt` | `AuroraSheetDialogFragment` + `AuroraSheetSurface` + `AuroraChoiceRow` (multi) |
| `ui/dialogs/WebSearchDialog.kt` | `AuroraModalDialogFragment` + `AuroraActionRow` |
| `ui/dialogs/library/BlacklistWhitelistDialog.kt` | `AuroraSheetDialogFragment` + `AuroraSheetSurface` (nested `ConfirmModal`) |
| `ui/dialogs/library/FolderChooserDialog.kt` | `AuroraSheetDialogFragment` + `AuroraSheetSurface` |
| `ui/dialogs/playlists/AddToPlaylistDialog.kt` | `AuroraSheetDialogFragment` + `AuroraSheetSurface` |
| `ui/dialogs/playlists/AlbumCoverPickerDialog.kt` | `AuroraSheetDialogFragment` + `AuroraSheetSurface` |
| `ui/dialogs/playlists/CreatePlaylistDialog.kt` | `AuroraModalDialogFragment` + `AuroraModalContent` form |
| `ui/dialogs/playlists/DeletePlaylistDialog.kt` | `AuroraModalDialogFragment` + `ConfirmModal` (destructive) |
| `ui/dialogs/playlists/EditPlaylistDialog.kt` | `AuroraModalDialogFragment` + `AuroraModalContent` form |
| `ui/dialogs/playlists/ImportPlaylistDialog.kt` | `AuroraSheetDialogFragment` + `AuroraSheetSurface` (song picker = `ChoiceModal`) |
| `ui/dialogs/playlists/PlaylistImportConflictDialog.kt` | `AuroraModalDialogFragment` + `AuroraModalContent` + `AuroraChoiceRow` |
| `ui/dialogs/playlists/RemoveFromPlaylistDialog.kt` | `AuroraModalDialogFragment` + `ConfirmModal` |
| `ui/dialogs/playlists/PlaylistCoverMenu.kt` | **keep** (PopupMenu helper; no longer used by the migrated create/edit forms) |
| `ui/dialogs/songs/DeleteSongsDialog.kt` | `AuroraModalDialogFragment` + `ConfirmModal` / `AuroraModalContent` progress |
| `ui/screen/library/folders/ExcludeFolderDialog.kt` | `AuroraModalDialogFragment` + `AuroraModal` confirm |
| `ui/screen/library/folders/FolderInfoDialog.kt` | `AuroraModalDialogFragment` + `AuroraModal` info |
| `ui/screen/library/folders/FolderNameDialog.kt` | `AuroraModalDialogFragment` + `AuroraModalContent` input |
| `ui/screen/library/folders/FolderTransferDialog.kt` | `AuroraModalDialogFragment` + `AuroraModalContent` (pick/progress/result) |
| `ui/screen/library/folders/HideSongsDialog.kt` | `AuroraModalDialogFragment` + `AuroraModal` confirm |
| `ui/screen/library/albums/AlbumListFragment.kt` | no container; composer picker now `ComposeChoiceDialogFragment` |
| `ui/screen/library/playlists/PlaylistListFragment.kt` | no container; uses the migrated playlist dialogs |
| `ui/screen/library/genres/GenreDetailFragment.kt` | no container; subcategory picker now `ComposeChoiceDialogFragment` |
| `ui/screen/tageditor/SongTagEditorActivity.kt` | `SimpleConfirmDialogFragment` + `ComposeChoiceDialogFragment` + `MusicBrainzSearchDialogFragment` |
| `ui/screen/tageditor/AlbumTagEditorActivity.kt` | `SimpleConfirmDialogFragment` |
| `ui/screen/tageditor/ArtistTagEditorActivity.kt` | `SimpleConfirmDialogFragment` + `ComposeChoiceDialogFragment` |
| `ui/screen/tageditor/BatchTagEditorScreen.kt` | `AuroraSheet` per-file editor |
| `ui/component/base/AbsTagEditorActivity.kt` | `ComposeChoiceDialogFragment` (image actions, default genre) |
| `ui/component/base/AbsRecyclerViewFragment.kt` | no container; hosts the migrated import/export dialogs |
| `ui/component/compose/library/PlayAllModePicker.kt` | already shared content; no change |
| `ui/component/compose/library/LibraryPlayAllHeader.kt` | no container; hosts the picker |
| `ui/screen/other/DetailListFragment.kt` | `SimpleConfirmDialogFragment` for the history removal confirmation |

## 2. `docs/FEATURES.md`

Extend the **Shared modal and sheet standard** bullet (Appearance / UI) with:

- The library area follows the same standard: song/playlist deletion and removal confirmation, playlist create/edit (cover action list, name and description, IME-safe), playlist import (device list + song multi-select), playlist cover album grid, folder info/create/rename/transfer/copy/move/hide/exclude, blacklist/whitelist path manager, folder chooser, SAF prompt, web-search engine picker, song-list info fields, multi-content restore picker, Not recently played window, tag-editor image/genre actions and destructive-save confirmation, the MusicBrainz two-field search and the batch per-file tag editor all use the shared Aurora modal/sheet pair. Long list pickers (multi-check, song-list info, folder chooser, import, blacklist/whitelist, album cover) are sheets with drag handle and bottom inset padding; confirmations, short inputs and short option lists are centered 18 dp modals. Playlist and batch editors are IME-safe and keep the last row above the keyboard and navigation bar.

## 3. `docs/CODE_MAP.md`

Add under `ui/dialogs/`:

- `SimpleConfirmDialogFragment.kt` — generic shared confirmation modal for View/Activity hosts; returns confirmed true/false through the FragmentResult API and never double-sends on cancel.
- `playlists/PlaylistEditorModal.kt` — shared create/edit playlist form (`AuroraModalContent`), cover preview and action list, name/description fields with IME handling.
- `tageditor/MusicBrainzSearchDialogFragment.kt` — two-field (title/artist) Aurora search form returning the query through FragmentResult.

Update the entries for the migrated files listed in section 1 so their "container" description names the shared Aurora modal/sheet instead of the old `MaterialAlertDialogBuilder`, Material3 `AlertDialog`, custom `Dialog` + `Surface` or `BottomSheetDialogFragment` surface.

Also note:

- `ui/dialogs/MultiCheckDialog.kt` keeps the `Builder`/`MultiCheckConfig`/`MultiCheckCallback2` API and now hosts the list in `AuroraSheetDialogFragment`.
- `ui/dialogs/playlists/ImportPlaylistDialog.kt` now renders its device list in Compose and uses `ChoiceModal` for the song multi-select.
- `ui/dialogs/library/FolderChooserDialog.kt` renders its folder list in Compose; the header back arrow replaces the old `..` row.
- `ui/screen/tageditor/BatchTagEditorScreen.kt` per-file editor is now `AuroraSheet` instead of a custom full-window `Dialog` + `Surface`.

## 4. `docs/MISSING_FEATURES.md`

No entry was listed as missing; no removal required.

## 5. ADRs / domain docs

No new ADR. This brief applies ADR-083 (shared modal and sheet standard) to the library
area; do not add a separate ADR. `docs/agents/domain.md` needs no ADR-count change.

## 6. Decisions

- `SAFDialog` now dismisses itself after a successful tree selection; on a cancelled picker
  it stays open so the user can retry. The listener callback still runs first.
- `DeleteSongsDialog` failures now use the existing localized `saf_delete_failed` string
  instead of the old hard-coded English failure message.
- `FolderChooserDialog` shows the parent navigation as the shared header back arrow instead
  of a `..` list row; the storage-root title remains `Select storage`.
- `MultiCheckDialog` and `SongListInfoDialog` are sheets (their lists are 16 and 9 rows,
  above the ~8-row modal threshold); destructive/short confirmations stay centered modals.
- `ComposeChoiceDialogFragment` action lists (image actions, export format, recording
  selection, engine picker) use `AuroraActionRow` without radio glyphs; real single-choice
  lists keep radios. This preserves the old `selectedIndex < 0` action semantics.
- The native `PlaylistCoverMenu` is kept (inventory says keep) but the migrated create/edit
  forms use the shared small action modal so they match the modal policy.
- `MusicBrainzSearchDialogFragment` disables Search until both title and artist are filled,
  instead of showing the old toast after submitting an empty field.

## 7. Sweep findings in this area (fixed)

- **Keyboard hiding fields:** playlist create/edit, folder name, transfer search, Not
  recently played and MusicBrainz forms now use `AuroraModalContent` (`imePadding`) or a
  sheet with `imePadding`; the playlist forms no longer rely on a platform dialog window.
- **Last rows under chrome:** every migrated sheet uses `navigationBarsPadding()`; playlist
  add-to-playlist keeps its `imePadding` + `navigationBarsPadding` and its 116 dp action
  clearance.
- **Same job, different look:** all confirmations now use `ConfirmModal`; all single-choice
  lists use `ChoiceModal`; all multi-select lists use `AuroraChoiceRow`; all short inputs use
  the shared modal surface. No ad-hoc `MaterialAlertDialogBuilder` / `AlertDialog` remains in
  `ui/dialogs/**`, the folder dialogs, the tag editor or `DetailListFragment`.
- **One icon, one meaning:** image actions use the image icon, album-cover actions the album
  icon, removal the remove icon, folders the folder icon and playlists the music-list icon;
  radio glyphs are used only for immediate single choice and checkboxes only for multi-select.
- **Back behaviour:** folder traversal uses the sheet's header back arrow; confirm/cancel
  buttons and scrim taps dismiss the same way everywhere. No screen-level Back changes were
  required in this area.

## 8. Verification

- Compile gate `:app:compileGithubDebugKotlin` green.
- Only strings from `values/strings.xml`; no new strings were needed.
- No Room schema, preference, version, test, README, metadata or contributor changes.
