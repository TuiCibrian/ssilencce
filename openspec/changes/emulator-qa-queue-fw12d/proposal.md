# emulator-qa-queue-fw12d — RUN 12 fix wave 4 FINAL QA (queue, selection shape, artist image)

## Why

Run 12 fix wave 4 changed the queue A->B switch ordering, queue selection row shapes and
custom artist image reachability/identity. The five-brief logical wave (queue-order-switch,
queue-select-shape, np-cover-quality, song-video-v2, artist-image) reached a documented,
gated final integration tree (`fb7f4bfbee4985473fce65c92445ad44441c0801`) with a verified
final DebugApk manifest. This fresh QA session verifies the five repacked queue QA cases on
that final integration DebugApk using only the silent `ssilencce-mcp` AVD.

## What Changes

QA only — no source edits, no fixes:
- Verify the manifest DebugApk SHA256, install `-r` only, preserve the populated baseline
  (11 queues / 129 items / 2 playlists / 56 history / 52 playcounts / 220 play events /
  58 MediaStore rows / setup complete) with a complete raw tar + DB/WAL/SHM + ordered logical
  dump + settings/display capture, NO SOUND (stream 3 volume 0 + muted before every
  playback/relaunch), reuse one MCP session.
- Case 1: shuffle OFF and ON A->B switches through the selector, Queues manager and library
  entry; verify initial settled frames (screen recordings), tap on a row, Next/Previous order
  and duplicate-row identity with no stale A flash or late jump.
- Case 2: bounded ordering matrix for special shuffle/randomize, same-source Replace and
  Merge, shown-non-active Resume and cold relaunch persistence.
- Case 3: one compact drag, one swipe + Undo, Locate pill, scheduled-play-again manual-Next
  regression sanity only.
- Case 4: queue selection uniform rounding/insets/height/playing stroke for active and
  shown-non-active queues in light/dark/AMOLED, plus the shared affected legacy lists.
- Case 5: artist image Set/Reset through the system picker from artist detail and row/grid
  menus for real, album and split artist identities, immediate list/detail/home refresh,
  conditional Reset, cancel/persistence and backup compatibility where feasible, using own
  removable fixture images.
- Remove own fixtures, rescan MediaStore, restore the exact full captured baseline with raw
  hashes + logical equality + raw re-extract + guest sync, stop the emulator gracefully
  (`-KillEmulator`) and wait for actual qemu exit before `DONE`.
