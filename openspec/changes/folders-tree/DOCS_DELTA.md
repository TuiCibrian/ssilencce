# Docs delta — folders-tree

Apply these bullets when merging the run-5 folders-tree lane.

## docs/FEATURES.md

**§2 Media collections** — after the existing **Folder management** bullet, add:

- **Hierarchical folder browsing** — The Folders tab opens in Musicolet-style hierarchy by default
  (the existing `Hierarchy view` switch, also under Settings > Library > Folders, still turns it
  off). The root lists the mounted storage volumes that contain music ("Internal storage", SD
  card, plus synthetic roots for unscanned volumes); every level lists subfolders first (folder or
  device icon, name, "N folders · M songs" subtitle) and then the songs stored directly in the
  folder. Folders without music anywhere below are omitted. A horizontally scrollable breadcrumb
  (`Internal storage › Music › Persona`) jumps to any level, replaces the former "..." go-up row and
  auto-scrolls to the current folder; system back goes up one level and exits at the root. The last
  opened path is remembered across launches and each level's scroll position is restored while
  navigating. The scan index (direct songs, child folders, folder/song totals and date bounds) is
  built once per library scan on the IO dispatcher and reused by every level, plain-mode folder
  queries, folder info and Android Auto browsing. Playing a song still plays only the songs of the
  current level; folder long-press/overflow actions are unchanged.

**§2 Media collections** — update the **Folder management** bullet's first sentence to:

- **Folder management** — The Folders tab keeps the linear/hierarchical toggle (also in
  Settings > Library > Folders) and starts in hierarchical mode by default.

## docs/MISSING_FEATURES.md

No removals or rewording needed: the sheet never listed hierarchical folder browsing as missing,
and the Android Auto folder bullet already says "flat or hierarchical".

## docs/CODE_MAP.md

Replace the `core/model/filesystem/FileSystemItem.kt` **Outputs** line:

- **Outputs:** Implemented by Song, Folder, StorageDevice; Folder carries optional display name,
  device icon, total song/folder counts and date bounds.

Replace the `core/model/filesystem/FileSystemQuery.kt` entry:

- `core/model/filesystem/FileSystemQuery.kt` — One level of folder navigation (name, path, parent,
  children) for the flat and hierarchical Folders tab.
  - **Purpose:** Represent one folder-browser level and its breadcrumb path.
  - **Responsibilities:** Sort children with `FileSortMode`, distinguish flat/root/hierarchy levels,
    expose `canGoUp`, carry `Breadcrumb(name, path)` entries for the hierarchical bar.
  - **Inputs:** Path, parent path, children list, `isHierarchyRoot`, breadcrumbs, sort mode.
  - **Outputs:** Navigable child list and breadcrumbs.
  - **Dependencies:** FileSortMode.
  - **Consumed by:** SpecialRepository/FolderTree, Repository, FoldersListFragment, FolderInfoProvider.
  - **Related files:** data/local/repository/SpecialRepository.kt,
    data/local/repository/FolderTree.kt, ui/screen/library/folders/FoldersListFragment.kt.
  - **Notes:** Hierarchy root has `path == null` with `isHierarchyRoot = true` and no "..." row;
    volume-root levels use `parentPath == ""` so back returns to the root list.

Add a new entry next to `data/local/repository/SpecialRepository.kt`:

- `data/local/repository/FolderTree.kt` — Immutable per-scan folder index for hierarchical browsing.
  - **Purpose:** Answer hierarchy levels without rescanning MediaStore on every navigation.
  - **Responsibilities:** Group library songs by folder (case-insensitive keys, original spelling
    for display), resolve storage volumes and synthetic roots with music, build child-folder links,
    total song/folder counts and date bounds, and produce root/level `FileSystemQuery` objects plus
    breadcrumbs.
  - **Inputs:** All library songs from `RealSongRepository.songs()`, storage volumes from
    `StorageUtil.refreshStorageVolumes()`.
  - **Outputs:** `rootQuery()`, `query(path)`, `flatQuery()`, `folderByPath`, `songsIn`.
  - **Dependencies:** FileSystemQuery, StorageDevice, Folder, Song.
  - **Consumed by:** RealSpecialRepository (cached, invalidated per scan).
  - **Related files:** SpecialRepository.kt, FileSystemQuery.kt, Folder.kt, StorageUtil.kt.
  - **Notes:** Built and cached off the main thread behind a Mutex with a generation guard; counts
    are precomputed so level changes never rescan. Empty tree when the library is empty.

Replace the `data/local/repository/SpecialRepository.kt` entry:

- `data/local/repository/SpecialRepository.kt` — Release years and cached hierarchical folder index.
  - **Purpose:** Release years and filesystem folder browsing.
  - **Responsibilities:** Group songs by year; own the `FolderTree` cache (build, reuse,
    invalidate); answer `musicFolders`, `filesInPath` and `songsByFolder` from the cached tree;
    folder searches still use MediaStore.
  - **Inputs:** Years, paths, queries, recursive flag.
  - **Outputs:** ReleaseYears, Folders, FileSystemQuery.
  - **Dependencies:** RealSongRepository, StorageUtil, FolderTree, kotlinx Mutex.
  - **Consumed by:** RealRepository, RealSearchRepository, BasicSearchFilter, FoldersListFragment.
  - **Related files:** FolderTree.kt, SongRepository.kt, FileSystemQuery.kt, Folder.kt.
  - **Notes:** `invalidateFolderCache()` drops the index; `LibraryViewModel.forceReload(Folders)`
    and `reloadAll()` call it once per scan. `musicFilesInPath` ignores the legacy
    `recursiveSubfolders` flag because the tree already returns exactly one level.

Replace the `data/model/Folder.kt` entry:

- `data/model/Folder.kt` — Music folder row with direct songs, totals, display name, icon and dates.
  - **Purpose:** Filesystem folder containing music files.
  - **Responsibilities:** fileName (optional display override), songs filter, direct `songCount`
    data plus `totalSongCount`/`subfolderCount` for the tree rows, optional device icon and
    aggregate date bounds, file wrapper.
  - **Inputs:** filePath, direct `musicFiles`, optional totals/display name/icon/date bounds.
  - **Outputs:** Folder implementing FileSystemItem contract.
  - **Dependencies:** FileSystemItem, SongProvider, DrawableRes, File.
  - **Consumed by:** SpecialRepository/FolderTree, FoldersListFragment, FolderDetailFragment/ViewModel,
    FileAdapter, SearchFilterMapper.
  - **Related files:** FileSystemItem.kt, Song.kt, FolderTree.kt, FolderDetailFragment.kt.
  - **Notes:** `musicFiles` now holds only the songs stored directly in the folder; recursive
    listings come from the repository/tree. `songCount` returns the total below the folder.

Replace the `ui/adapters/FileAdapter.kt` entry:

- `ui/adapters/FileAdapter.kt` — Multi-select adapter for the file explorer (folders, songs,
  storage devices).
  - **Purpose:** Bind mixed filesystem rows (StorageDevice, Folder, Song) in the folder explorer.
  - **Responsibilities:** View-type dispatch (folder/song/other), device/folder icons, Coil covers
    for songs, sort-aware titles, hierarchical "N folders · M songs" subtitles, popup menus,
    multi-select.
  - **Inputs:** List<FileSystemItem>, FileSortMode, SongClickBehavior, IFileCallback, hierarchy flag
    on `submitList`.
  - **Outputs:** fileClick/fileMenuItemClick/filesMenuItemClick; submitList refresh.
  - **Dependencies:** AbsMultiSelectAdapter, MediaEntryViewHolder, OnClickMenu,
    placeholderDrawableRes.
  - **Consumed by:** FoldersListFragment.
  - **Related files:** FoldersListFragment.kt, FileSystemItem.kt, Folder.kt, FolderTree.kt.
  - **Notes:** Play menu visibility honors songClickBehavior and playOptionAlwaysVisible; the flat
    view keeps the legacy "N items" subtitle.

Replace the `ui/screen/library/folders/FoldersListFragment.kt` entry:

- `ui/screen/library/folders/FoldersListFragment.kt` — Filesystem explorer fragment (FileAdapter,
  IFileCallback) with hierarchical and flat navigation.
  - **Purpose:** Browse folders/files in hierarchy or flat view.
  - **Responsibilities:** FileAdapter over FileSystemQuery, Compose breadcrumb bar in the app bar,
    back navigation via IBackConsumer (parent level, root last), song/folder click handling,
    per-level scroll restoration, blacklist/scan/start-directory actions, FileSortMode menu; Advance
    Shuffle of all library folders through `GroupShuffleMode.ByGroup` and `ShuffleGroupEntity.Folder`.
  - **Inputs:** LibraryViewModel fileSystem, Preferences (hierarchyFolderView, lastFolderPath,
    songClickAction), filesystem items.
  - **Outputs:** navigateToPath/openHierarchyPath, openSongs, folderDetailArgs navigation,
    blacklistPath, scanPaths.
  - **Dependencies:** AbsRecyclerViewCustomGridSizeFragment, FileAdapter, FolderBreadcrumbBar,
    FileSortMode, GroupShuffleMode, ShuffleGroupEntity, IFileCallback, IBackConsumer, ComposeView.
  - **Consumed by:** NavHost graph (nav_folders).
  - **Related files:** FolderBreadcrumbBar.kt, FolderDetailFragment, LibraryViewModel.
  - **Notes:** The breadcrumb replaces the old "..." row; flat mode hides it. Grid size persisted.
    The shuffle FAB uses the library-wide folder set, not only the current directory.

Add a new entry next to `FoldersListFragment`:

- `ui/screen/library/folders/FolderBreadcrumbBar.kt` — Compose breadcrumb bar for hierarchical folders.
  - **Purpose:** Show and navigate the current folder path.
  - **Responsibilities:** Horizontally scrollable crumb row with separators, clickable ancestors,
    highlighted current folder and automatic scroll to the end when the path changes.
  - **Inputs:** `List<FileSystemQuery.Breadcrumb>`, crumb click callback.
  - **Outputs:** Compose UI.
  - **Dependencies:** Compose foundation/material3, string/plural resources.
  - **Consumed by:** FoldersListFragment.
  - **Related files:** FoldersListFragment.kt, FileSystemQuery.kt.
  - **Notes:** Empty list renders nothing (root and flat mode have no bar).

Replace the `ui/screen/library/LibraryViewModel.kt` entry's **Responsibilities** and **Notes**:

- **Responsibilities:** ... `navigateToPath` restores the hierarchy root/last remembered path,
  keeps the current level on reloads and falls back to the root when a remembered path is empty;
  `forceReload(Folders)`/`reloadAll()` invalidate the folder-tree cache before reloading.
- **Notes:** Init initializes blacklist and deletes missing content; declares ReloadType enum.
  Pending import state may be lost on process death without DB mutation. Backup restore does not
  call these methods. Hierarchy navigation persists `Preferences.lastFolderPath`.

## docs/agents/domain.md

No ADR count change; this is a feature-level change, not an architectural decision.

## Other doc-worthy code changes

- `playback/PlaybackService.kt`: the existing `MediaStoreObserver` callback now also calls
  `repository.invalidateFolderCache()` before broadcasting `MediaContentChanged`, so Android Auto
  and folder info never serve a cached tree after an external media change. Add this sentence to the
  PlaybackService CODE_MAP notes if that entry is being touched.
- `values/strings.xml`: two setup-wizard summaries now describe the main folder as the scan folder
  and the Folders tab start-directory shortcut instead of the initial Folders tab level.

## Decisions

- **Migration scope.** The old hierarchy preference default was `false`, and `PreferenceManager`
  wrote that default into SharedPreferences on first settings visit, so a stored `false` cannot be
  distinguished from an explicit opt-out. The one-time migration in
  `Preferences.migrateLegacyPlaybackPreferences()` therefore turns hierarchy on for existing
  installations once; any later toggle is preserved.
- **Initial level.** The Folders tab opens at the last opened hierarchy path, or at the storage
  root on first use. The configured start directory is no longer the initial hierarchy level; it
  remains available through **Go to start directory** and is still used for scans.
- **Folder semantics.** A hierarchy row's `Folder.musicFiles` holds the songs stored directly in
  that folder (recursive listings come from the repository/tree); this makes plain "play this
  folder" actions play only that folder, while the existing recursive actions still include
  subfolders.
- **Cache lifetime.** The folder-tree index is rebuilt when the Folders surface reloads (resume,
  media change, mode toggle) and reused for navigation, folder info and Android Auto browsing in
  between.
