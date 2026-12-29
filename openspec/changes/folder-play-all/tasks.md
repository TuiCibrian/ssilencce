# folder-play-all — tasks

- [x] Carry the recursive song count of the current level from the cached `FolderTree` through
  `FileSystemQuery.totalSongCount` (no new MediaStore query).
- [x] Add the Compose `FolderPlayAllRow` header (circular accent play icon, title, "Includes
  subfolders · N songs" subtitle, trailing shuffle icon button).
- [x] Let `FileAdapter` host an optional full-width header row without affecting file positions,
  stable ids, selection or span sizes.
- [x] Show the header in the hierarchical Folders tab for real folder levels and for a virtual root
  that maps to a single folder; hide it in flat view, multi-root roots, empty levels and while a
  quick search is active.
- [x] Play the folder and all its subfolders recursively on tap (normal play path with
  `QueueSource.folder`), and the same set shuffled from the trailing button.
- [x] Add the new strings in `res/values/strings.xml` (reusing the existing `action_play_all`).
- [x] Compile gate passes.
