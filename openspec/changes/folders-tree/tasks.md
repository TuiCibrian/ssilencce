# Tasks

- [x] Add `FolderTree` scan index (volumes/roots, direct songs, child folders, folder/song totals).
- [x] Cache the index in `RealSpecialRepository`, reuse it for `filesInPath`, `allFolders`,
      `folderByPath` and `songsByFolder`; add explicit invalidation per scan.
- [x] Rework `FileSystemQuery` for a hierarchy root, breadcrumbs and no go-up row.
- [x] Extend `Folder` with display name, icon, total/subfolder counts and aggregate dates.
- [x] Add `Preferences.lastFolderPath` and migrate `hierarchyFolderView` to `true` when untouched.
- [x] Update `LibraryViewModel.navigateToPath` (root/last path, cache reuse, empty-path fallback).
- [x] Folders tab: breadcrumb Compose bar, back-to-parent, scroll position per level.
- [x] File adapter: "N folders · M songs" subtitle, volume icons, sort folders before songs.
- [x] Settings: hierarchy switch default/migration; new strings.
- [x] Compile gate.
- [x] DOCS_DELTA with FEATURES/MISSING_FEATURES/CODE_MAP bullets and decisions.
