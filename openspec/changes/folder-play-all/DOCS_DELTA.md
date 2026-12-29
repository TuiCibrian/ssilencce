# Documentation delta for folder-play-all

Apply these to the docs after merging. Do not copy this file itself into the docs.

## docs/FEATURES.md

### §4 Library (folders) — append to the "Hierarchical folder browsing" bullet

- **Folder "Play all" header** — Every concrete folder level of the hierarchical Folders tab starts
  with a "Play all" row under the breadcrumb: a circular accent play icon, the "Play all" title, the
  "Includes subfolders · N songs" subtitle and a trailing shuffle icon button. Tapping the row plays
  the folder and every subfolder below it (ghost/exclusion-filtered, in the folder song sort order)
  through the normal play path, so the automatic named queue takes the folder name; the shuffle
  button plays the same set shuffled. The recursive count comes from the cached folder index (no
  extra MediaStore scan), and the row also appears at a virtual root that maps to a single folder.
  It is hidden in the flat folder view, at multi-volume roots and while a quick search is active.

## docs/MISSING_FEATURES.md

No bullet to remove: the folder section never listed a recursive "play all" gap. The Appendix 14
(Android Auto) folder line is unrelated and stays unchanged.

## docs/CODE_MAP.md

Add entry (folders section, next to `FolderBreadcrumbBar.kt`):

- `ui/screen/library/folders/FolderPlayAllRow.kt`
  - **Purpose:** Compose "Play all" header for the hierarchical Folders tab.
  - **Responsibilities:** Render the circular accent play icon, "Play all" title, "Includes
    subfolders · N songs" subtitle and the trailing shuffle icon button; forward play/shuffle taps.
  - **Inputs:** Recursive `songCount`, `onPlayAll` and `onShuffle` callbacks.
  - **Outputs:** Header row hosted by `FileAdapter` at position 0.
  - **Dependencies:** Compose Material3, `R.string.action_play_all`, `R.plurals.x_songs`,
    `ic_play_24dp`, `ic_shuffle_24dp`.
  - **Consumed by:** `FoldersListFragment`.
  - **Related files:** `FoldersListFragment.kt`, `FileAdapter.kt`, `FolderTree.kt`.
  - **Notes:** New UI is Compose; the shuffle icon is the existing app icon (the R2 icon family is
    owned by the player-modes brief and was not present in this worktree).

Update existing entries:

- `core/model/filesystem/FileSystemQuery.kt` — new `totalSongCount` field (songs in the level's
  folder and below; 0 outside a concrete folder level).
- `data/local/repository/FolderTree.kt` — `levelQuery`/`rootQuery` fill `totalSongCount` from the
  precomputed `totalSongCounts`, so the "Play all" count needs no extra scan.
- `ui/adapters/FileAdapter.kt` — optional full-width `headerView` at position 0 (header view type,
  stable id, offset-aware file lookup, selection and span-size support); only used by the Folders tab.
- `ui/screen/library/folders/FoldersListFragment.kt` — resolves the "Play all" target for the
  current level, hosts the Compose header, hides it during quick search, and plays the folder
  recursively (or shuffled) with `QueueSource.folder`.
- `ui/screen/library/LibraryViewModel.kt` — `songsByFolder(path, includeSubfolders)` one-shot
  suspend lookup for folder playback.

## AGENTS.md

In the `ui/screen/` bullet, in the folders clause, add: "every hierarchical folder level starts with
a Compose 'Play all' header that plays the folder plus its subfolders (or the same set shuffled)
with a folder queue source".

## docs/agents/domain.md

No change: no new architectural decision (the cached folder index and the normal play path are
reused).

## Decisions

- **Scope is the hierarchical tree only.** `FolderDetailFragment` (the flat-view folder detail) keeps
  its existing header Play/Shuffle buttons, which play the direct songs of that folder; the brief
  describes the row "under the breadcrumb", which only exists in the hierarchy screen.
- **The header is hidden while a quick search query is active** so the base empty state still shows
  for no-match searches and the row never plays songs outside the visible results.
- **The recursive count travels in `FileSystemQuery`.** `FolderTree` already precomputes
  `totalSongCounts`; carrying the value on the level query keeps it off the main thread and avoids a
  second repository round-trip.
- **The shuffle icon is the existing `ic_shuffle_24dp`.** The R2 icon family is created by the
  `player-modes` brief; this worktree does not contain those drawables, so the brief's fallback is
  used. A later pass can swap it for the R2 shuffle drawable once that patch is merged.
- **Flat-view virtual root with a single root folder also shows the row**, per the brief; multi-root
  virtual roots and the flat list do not.
