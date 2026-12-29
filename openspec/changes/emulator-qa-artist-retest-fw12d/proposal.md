# emulator-qa-artist-retest-fw12d — RUN 12 fw12d RETEST of queue QA Case 5 (artist image CAB / stable ids)

## Why

`emulator-qa-queue-fw12d` Case 5 failed on the final fw12d integration APK: long-press in
the default Artists grid (`Only album artists` ON) and the Album artists grid crashed with
`IllegalStateException: Two different ViewHolders have the same stable ID` because
`RealArtistRepository.splitIntoAlbumArtists` reused the track artist's MediaStore id for
several album-artist groups. `fixer-artist-stable-id-fw12d` changed album-artist groups to a
deterministic synthetic name-based id (with name-index compatibility for existing custom
artist image files). This fresh QA session retests only that failed case on the final
manifest DebugApk (Tree `8dc28deabf2283e6634947e317b5790ea6213dfc`, SHA256
`8842D502...FBBF`) using only the silent `ssilencce-mcp` AVD.

## What Changes

QA only — no source edits, no fixes, no rebuilds, no commits:
- Verify the manifest DebugApk SHA256, install `-r` only; verify the populated baseline
  (11 named queues / 129 items / 2 playlists / 56 history / 52 playcounts / 220 play events,
  58 MediaStore audio rows, setup complete), capture the complete raw app-data tar incl.
  WAL/SHM + ordered logical dumps + settings before any own removable fixture.
- Case 1: default Artists grid (Only album artists ON) and Album artists grid — long-press
  the first card and several others, CAB opens, no crash, More options shows
  `Set Artist image` and conditional `Reset Artist image`; scroll/rotate/return from detail
  with CAB and with a custom image set, no duplicate-stable-id crash in logcat.
- Case 2: Set and Reset artist image through the CAB on an album-artist grid entry and on
  the real Artists list, immediate refresh of list/detail/Home, artist detail navigation
  from the album-artist grid opens the right artist with the right songs.
- Case 3: custom image set via detail before a cold relaunch stays matched after the id
  scheme change (and legacy-id-named file resolves); backup restore of artist images still
  maps to the right artist.
- Remove own fixtures, rescan, restore the exact full captured baseline with raw hash +
  logical equality + guest sync; gracefully stop the emulator with own helper
  `-KillEmulator`, wait for actual emulator/qemu exit up to 60 s before DONE.
- Write `QA_REPORT.md` (PASS/FAIL/BLOCKED per case), `DOCS_DELTA.md`, `tasks.md`, `STATUS`.
