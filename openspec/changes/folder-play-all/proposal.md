# folder-play-all

## Why

Browsing the hierarchical Folders tab plays one song at a time; there is no way to start a whole
folder, and a folder with subfolders requires opening every level. Musicolet-style folder browsing
offers a single "Play all" entry at the top of every folder level that covers the folder and its
subfolders.

## What Changes

- The hierarchical Folders tab shows a "Play all" header as the first row under the breadcrumb for
  any concrete folder level (including a virtual root that maps to a single folder). The row shows a
  circular accent play icon, the "Play all" title, the "Includes subfolders · N songs" subtitle and a
  trailing shuffle icon button.
- Tapping the row plays every song of the folder and all its subfolders through the normal play path
  with a folder queue source, so automatic source-named queues get the folder name; the shuffle
  button plays the same set shuffled.
- The recursive song count is read from the cached `FolderTree` and carried by the folder level
  query, so no extra MediaStore scan runs per level or per scroll.
- The header is hidden in the flat folder view, at multi-volume virtual roots and while a quick
  search query is active.
