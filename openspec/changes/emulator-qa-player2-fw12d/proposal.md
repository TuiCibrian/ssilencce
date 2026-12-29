# emulator-qa-player2-fw12d — RUN 12 fw12d FINAL QA-2 resume (player)

## Why

Run 12 fix wave 4 changed Now Playing artwork quality (`np-cover-quality-fw12d`) and the
song-video overlay (`song-video-v2-fw12d`). The previous final QA-2 session
(`emulator-qa-player-fw12d`) completed Case 1 (PASS) and produced partial Case 2-4 evidence
before the Director stopped it. This fresh session resumes the same final manifest DebugApk
QA: Case 1 may cite the prior PASS (same APK SHA), while Cases 2-5 must be run fully.

## What Changes

QA only — no source edits, no instrumentation, no rebuilds, no committed changes.

- Verify the final manifest DebugApk (`qa-artifacts/fw12d/apks.json`, tree
  `8dc28deabf2283e6634947e317b5790ea6213dfc`, `final-debug-x86_64.apk` 77,246,759 B SHA256
  `8842D502492AB17C268629897BC6EE7280469FF8AD51E5268D05985F6AB4FBBF`) is the installed
  package; use only the silent `ssilencce-mcp` AVD.
- Capture the complete populated baseline (11 queues / 129 items / 2 playlists / 56 history /
  52 play counts / 220 events / 58 MediaStore audio rows / setup complete), own removable
  fixtures only, NO SOUND, one reused MCP session.
- Case 2: editor aspect/entry points, pinch/zoom/pan/reset, Done/Cancel, per-song and
  per-mode transform isolation, relaunch persistence, matrix-only transforms.
- Case 3: backup/restore song videos + config + visibility, clip-only compatibility,
  malformed/oversized rejection and metadata clamping.
- Case 4: Show cover/Show video persistence without clip deletion, global switch, real-LRC
  inline/fullscreen lyrics over fullscreen video, InCover release with lyrics, collapse/app
  hidden/screen-off release and safe resume.
- Case 5: byte-identical 1920x1080 MP4 import + 50 MiB cap, GIF full-resolution matrix sizing
  and live animation, bounded memory/lifecycle, feature-measurement provenance for
  decoded/buffer/view numbers.
- Remove own fixtures, rescan, restore the exact full baseline, verify hashes/logical
  equality, gracefully stop the emulator, and record evidence/report.
