# merger-video-fw12d

## Why

Integrate the completed `song-video-v2-fw12d` work onto the seeded fw12d integration tree
`5eb6a677` (queue selection/order merger, cover quality and artist images inherited) without
losing either side of the overlapping search-row menu code.

## What Changes

- Apply the complete 33-file `song-video-v2-fw12d.patch` with `git apply --3way`.
- Resolve `SearchAdapter.kt` preserving both inherited artist-image menu preparation
  (`ArtistImageMenu.prepare` on artist rows) and new song-video menu preparation
  (`SongVideoActions.prepareSongMenu` on song rows).
- Focused both-sides verification of the merged `AbsPlayerFragment`, `ImageFragment`,
  `BackupHelper` and `MenuItemClickExt`.
- Format touched Kotlin files and pass the shared three-flavor compile gate.
