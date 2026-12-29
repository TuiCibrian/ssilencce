# Docs delta — folders-playlists

## FEATURES.md

### Replace the existing `- **Hierarchical folder browsing**` bullet in section 4 with:

- **Hierarchical folder browsing** - The Folders tab opens in Musicolet-style hierarchy by default (the existing `Hierarchy view` switch, also under Settings > Library > Folders, still turns it off). When the setup wizard or the library settings define included folders, the hierarchy starts at those chosen folders instead of the device/storage root: one chosen folder opens directly at that level (its name is the breadcrumb root and back exits the tab instead of going above it), several chosen folders are listed at the top level. Without included folders, an explicitly chosen main/start folder that is a subfolder of a volume is used the same way; an untouched default or a volume-root choice keeps the storage-root list. The last opened path is reused when it is inside the chosen roots and falls back to them otherwise. Every level lists subfolders first (folder or device icon, name only) and then the songs stored directly in the folder; folders without music anywhere below are omitted. A horizontally scrollable breadcrumb (`Internal storage > Music > Persona`) jumps to any level, replaces the former "..." go-up row and auto-scrolls to the current folder; system back goes up one level and exits at the root. The last opened path is remembered across launches and each level's scroll position is restored while navigating. The scan index (direct songs, child folders, folder/song totals and date bounds) is built once per library scan and reused by every level, plain-mode folder queries, folder info and Android Auto browsing (whose folder root lists songs stored at the chosen root as playable items). Playing a song still plays only the songs of the current level; folder long-press/overflow actions are unchanged.

### Update the `- **Folder management**` bullet in section 4 (append at the end):

Folder detail headers no longer print a song-count/duration line, and folder rows no longer show "N folders · M songs" (or item-count) subtitles: rows show only the folder name.

### Update the `- **CRUD**` bullet in section 5 to:

- **CRUD** - Create, rename, edit (name, description, custom cover via Photo Picker), delete playlists; favorites playlist. The cover button opens actions for **Choose image**, **Use album cover** (Compose album grid; copies the chosen album art into the playlist's custom cover) and **Remove cover**, which restores the auto-generated mosaic (or the built-in Favorites cover). Custom covers are stored at a 1024 px display-resolution fill scale.

### Add after the `- **CRUD**` bullet in section 5:

- **Playlist covers** - Custom covers and auto-generated mosaic previews are rendered at the requesting view's pixel size: mosaics request their album tiles at the drawn tile size, generated covers/mosaics report sampled results so Coil's memory cache never serves a small cover to a larger view, and the nested album-art cache key includes the tile size. Memory follows the requested size (a list thumbnail generates a tiny mosaic; only the detail header builds a full-size one) up to a 1024 px cap; larger views reuse the capped image instead of regenerating it, and the old fixed 1600 px mosaic is gone.
- **Favorites cover** - The Favorites playlist has a built-in Aurora-style cover (dark rose gradient with a heart) instead of a random album mosaic. It is used whenever Favorites has no custom image; setting a custom image or picking an album cover replaces it, and removing the custom cover returns to it.

## MISSING_FEATURES.md

No changes: none of the implemented items were listed as gaps.

## CODE_MAP.md

### New file entries

- `coil/util/CoilSizeExt.kt` — `Size.requestedPixels()`: largest pixel side of a Coil request (fallback 1024, clamped 72–1024) used to generate/load covers at the view's real size.
- `ui/dialogs/playlists/AlbumCoverPickerDialog.kt` — Compose bottom-sheet album grid for the playlist "Use album cover" action; returns the chosen album's `CoverProvider` cover URI through a fragment result.
- `ui/dialogs/playlists/PlaylistCoverMenu.kt` — shared popup (Choose image / Use album cover / Remove cover) for the create and edit playlist dialogs.

### Updated entries

- `data/local/repository/FolderTree.kt` — accepts selected library roots (whitelist include paths or an explicit main folder), dedupes/drops nested selections, uses them as hierarchy roots, opens a single selected root directly and blocks navigating above it; unchanged storage-volume fallback when nothing was selected.
- `data/local/repository/SpecialRepository.kt` — resolves the selected library roots (whitelist include paths first, then an explicitly set start directory that is not a volume root) when building the cached folder index.
- `playback/library/LibraryProvider.kt` — Android Auto folder root maps songs stored at a directly-opened selected root as playable items instead of broken folder entries.
- `ui/adapters/FileAdapter.kt` — folder rows show only the folder name (subtitle hidden); the folder/song count subtitle and hierarchy flag were removed.
- `ui/screen/library/folders/FolderDetailFragment.kt` — no song-count/duration header line inside a folder.
- `ui/screen/library/LibraryViewModel.kt` — `updatePlaylist` creates the replacement custom image before deleting the old one and keeps the old cover when creation fails; `null` still clears it.
- `ui/dialogs/playlists/EditPlaylistDialog.kt` / `CreatePlaylistDialog.kt` — cover button opens the shared cover menu, accepts the album-picker result, previews the built-in Favorites cover when applicable, and supports removing the custom cover.
- `coil/CustomPlaylistImageManager.kt` — saves the custom cover as a 1024 px `Scale.FILL` square instead of a 1080 px letterboxed image.
- `coil/fetcher/PlaylistImageFetcher.kt` — requests custom covers at the view's pixel size, renders the built-in Favorites cover when no custom cover exists, falls back to the mosaic/default cover, and reports `isSampled = true`.
- `coil/fetcher/AutoGeneratedImageFetcher.kt` — generates genre/year mosaics at the requested pixel size and reports `isSampled = true`.
- `coil/util/AutoGeneratedImageUtil.kt` — `getImage` takes the requested pixel size, requests album tiles at the drawn tile size and includes tile size/target in the nested cache keys.
- `coil/util/MergedImageUtils.kt` — size-aware mosaic builder: working canvas derived from the target, proportional tile offsets/corner radius, no fixed 1600 px canvas, draws the rotated grid directly into the final square (no rotated bounding-box allocation) and avoids recycling a source bitmap when no scaling is needed.
- `coil/CoverProvider.kt` — the Favorites playlist is servable even with no songs so external clients get its built-in cover.
- `util/Preferences.kt` — `isStartDirectoryExplicitlySet` distinguishes an explicit main-folder choice from the computed default.
- `MainModule.kt` — `RealSpecialRepository` receives `InclExclDao` for the selected library roots.

## Decisions

- **Selected roots source.** Included folders from the setup wizard (`InclExclDao` whitelist while the whitelist switch is on) take precedence and are exclusive. When there are none, an explicitly persisted main folder (`start_directory` written by the wizard or "Set as start directory") is used only when it is a real subfolder rather than a storage-volume root; an untouched/computed default keeps the previous storage-root hierarchy. SAF tree grants remain access permissions and do not define the hierarchy because they have no guaranteed MediaStore path.
- **Counts removed everywhere in the folder browser**, including flat folder rows, so folder rows always show a single line. The folder detail header line is hidden instead of showing 0 songs while the list loads.
- **Album cover picking stores a copy** through the existing custom-cover pipeline (no new Room column), so the favorite/chosen cover survives source deletion and "Remove cover" returns to the generated/default cover.
- **No Room schema change**, no new preference keys besides the read-only `isStartDirectoryExplicitlySet` helper, no ADR (the folder-root source is a UI/query policy, not an architectural stack change).
