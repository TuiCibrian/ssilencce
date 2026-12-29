# Tasks — emulator-qa-artist-retest-fw12d

- [x] Read inherited `emulator-qa-queue-fw12d/QA_REPORT.md` Case 5 and `fixer-artist-stable-id-fw12d/DOCS_DELTA.md`; copy helper tools/fixtures into own `runtime/verify/results/run12-fw12d/artist-retest/`.
- [x] Start only AVD `ssilencce-mcp` with own helper copy (default GPU, `-no-snapshot -no-boot-anim -no-audio`); apply stream 3 volume 0 + mute at first online and before every launch/relaunch/stop; reuse one MCP session.
- [x] Verify final manifest DebugApk SHA256 (`8842D502...FBBF`) matches local file and installed device `base.apk`; `adb install -r` only (no uninstall/clear).
- [x] Verify populated baseline, force-stop app, capture complete raw app-data tar (incl. WAL/SHM), normalized tree/hashes, counts, ordered/logical dumps, prefs, settings/display, MediaStore audio rows, Music listing.
- [x] Push own removable fixture images (red/blue) and split-artist fixture MP3; verify MediaStore rows; MediaStore scan (blue fixture pending row re-scanned to complete).
- [x] Case 1: default Artists grid (Only album artists ON) and Album artists grid — long-press first card + several others, CAB opens, no crash, More options shows Set Artist image + conditional Reset; scroll/rotate/return from detail with CAB and with custom image set; logcat free of duplicate-stable-id crash — PASS.
- [x] Case 2: Set/Reset via CAB on an album-artist grid entry and real Artists list, immediate refresh list/detail/Home, artist detail navigation from album-artist grid opens the right artist with the right songs — PASS (26/26 + 23/23).
- [x] Case 3: custom image set via detail before cold relaunch remains matched after id scheme change (plus legacy-id filename compatibility check); backup restore of artist images maps to the right artist — PASS (27/27 + 28/28).
- [x] Remove own fixtures and backup files, rescan, verify MediaStore equal to baseline (58 audio / 149 images / 0 videos; Download empty; Music/QA 5 dirs).
- [x] Restore exact full baseline while app stopped; verify raw tar SHA, tree/file hashes, ordered/logical/prefs equality, raw re-extract, guest sync, app stopped; retain archives; restore display/rotation/global settings equal baseline.
- [x] Stop emulator gracefully with own helper `-KillEmulator`; wait actual emulator/qemu exit up to 60 s (~21.7 s, remaining 0); confirm `adb devices` empty.
- [x] Self-review (no source edits; only new `openspec/changes/emulator-qa-artist-retest-fw12d/` + own runtime results), write `QA_REPORT.md`, `DOCS_DELTA.md`, evidence index, `STATUS` DONE.
