# DOCS_DELTA — merger-video-fw12d

Integration merge of `song-video-v2-fw12d` onto the seeded fw12d tree
`5eb6a677e6312a4a43f822d1571bbefcd1e099c0` (inherited queue selection/order merger, cover
quality and artist images). No maintained docs, source outside the 33-file patch, version,
schema, preferences, tests or non-English strings changed.

## What was merged

- The complete `song-video-v2-fw12d` patch: 28 source/resource files plus the five
  `openspec/changes/song-video-v2-fw12d/` artifacts (DOCS_DELTA, QA_REPORT with the actual
  1920x1080 numeric measurements, proposal, tasks, STATUS). All original video model/store
  (`SongVideoTransform`, `SongVideoStore` config), crop editor (`SongVideoCropActivity`,
  `SongVideoCropScreen`), `SongVideoActions`, `SongVideoView` transform/quality, track
  selector, lyrics-over-video scrim/lifecycle, import, backup config entry and menu changes
  are present unchanged.
- 32 of 33 files applied cleanly. `SearchAdapter.kt` was the only conflict, in
  `onPreparePopup`: resolution keeps the inherited artist-image preparation
  (`if (menuRes == R.menu.menu_item_artist) ... ArtistImageMenu.prepare(menu, artist)`) and
  then runs the new song-video preparation
  (`val item = dataSet.getOrNull(bindingAdapterPosition) as? Song ?: return;
  SongVideoActions.prepareSongMenu(menu, itemView.context, item.id)`). Artist rows prepare
  artist-image actions and return (not a Song); song rows prepare Show cover/Show video and
  Adjust actions. Artist/song click dispatch still routes through
  `callback.artistMenuItemClick`/`callback.songMenuItemClick` → `onArtistMenu`/`onSongMenu`.
- Focused both-sides check:
  - `AbsPlayerFragment.kt`: inherited blurred-backdrop ARGB_8888 policy remains; video
    `revision` observer, per-song visibility/Adjust/display-cycle menu state, cover-size
    bridge and global Fullscreen editor launch are all present.
  - `ImageFragment.kt`: inherited view-sized `crispCoverArtwork()` FILL/EXACT cover load and
    `coverViewSize` coexist with per-song effective-mode/Show video checks and the In cover
    transform binding.
  - `BackupHelper.kt`: inherited custom-artist image/prefs backup/restore remains; Song
    videos zip adds `songVideos/song_video_config.json` (`fileContent`), restored through
    `SongVideoStore.restore`, plus the inherited `RestoreEntryKind.SongVideos` path.
  - `MenuItemClickExt.kt`: `Song.onSongMenu` has both new visibility/adjust entries
    (`action_song_video_visibility`, `action_song_video_adjust`) and existing pick/remove;
    `Artist.onArtistMenu` keeps set/reset artist image actions.

## For docs-sync

Apply the existing deltas in this tree:

- `openspec/changes/artist-image-fw12d/DOCS_DELTA.md`
- `openspec/changes/np-cover-quality-fw12d/DOCS_DELTA.md`
- `openspec/changes/merger-queue-fw12d/DOCS_DELTA.md` (plus
  `queue-select-shape-fw12d/DOCS_DELTA.md` and `queue-order-switch-fw12d/DOCS_DELTA.md`)
- `openspec/changes/song-video-v2-fw12d/DOCS_DELTA.md`

With these combined clarifications for the overlapping search-row menu code:

- `docs/CODE_MAP.md` `ui/adapters/SearchAdapter.kt` entry: the row popup prepares
  `ArtistImageMenu` actions on artist rows (inherited artist-image brief) and
  `SongVideoActions.prepareSongMenu` show-cover/video/adjust actions on song rows (video-v2
  brief); both preparations run in `onPreparePopup` after `action_play` is removed.
- `docs/FEATURES.md`: no extra behavior beyond the two deltas; search song rows expose the
  Show cover/video + Adjust video actions and artist rows expose Set/Reset artist image as
  described in their respective deltas.
- `AGENTS.md` condensed code map: apply both delta additions; `MenuItemClickExt` handles
  artist-image and song-video actions; `SearchAdapter` prepares both menus.
- No new ADR and no ADR-count change (video-v2 extends file-backed `song_media` storage
  notes already in its delta; inherited briefs already accounted for).

## Decisions

- Conflict resolution keeps the new video menu preparation after the artist-only block with
  an early `return` for non-Song rows, so artist-image visibility/actions and song-video
  visibility/actions are mutually exclusive per row type and neither is dropped.
- No emulator/device/QA work in this merger; source-only integration per brief.

## Verification

- Formatted all 23 touched Kotlin files with `scripts/ktlint.ps1` (no diff).
- Shared two-slot compile gate with `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin`: first attempt hit a
  transient Kotlin compiler heap OOM on playstore (github/fdroid compiled); retry passed
  (`BUILD SUCCESSFUL`, log `merger-video-fw12d.log`).
- Focused self-review vs `PATCH_BASE` (`5eb6a677`): only the 33 patch files and this
  merger's openspec directory differ; no conflict markers; no unrelated edits.
