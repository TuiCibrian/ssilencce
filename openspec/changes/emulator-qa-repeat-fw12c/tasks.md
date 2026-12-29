# Tasks — emulator-qa-repeat-fw12c

- [x] Start only AVD `ssilencce-mcp` via `scripts/mcp-emulator.ps1 start` (default GPU, `-no-audio`); mute stream 3 before playback/relaunch and verify `Muted: true`, `streamVolume:0`.
- [x] Capture pre-restore contaminated state; restore exact captured baseline from `repeat/evidence/baseline-*` (DB+WAL/SHM, prefs, playback state, extra-tags index, MediaStore fixtures; remove own stale fixtures; widget fixture cache cleared).
- [x] Verify pre-QA restoration: six restored files byte-match baseline; full logical DB dump equals `baseline-full-dump.sql`; table data/queue rows/preferences/playback state verified; MediaStore 58 rows equal baseline.
- [x] Verify DebugApk host + installed device `base.apk` SHA256 matches `apks.json` `36787BD4...CDE8A`; data preserved.
- [x] Case 1: count badge centered on cover corner, unclipped (pixel + bounds checks; screenshot/zoom saved for USER CHECKS ON POCO) — PASS, with POCO visual check note.
- [x] Case 2: long-press count modal on queue and Now Playing; stepper, quick counts 1/2/3/5/10, exact confirm (12), Remove all, Cancel — PASS.
- [x] Case 3: Next via UI and media key preserves count and moves on — PASS.
- [x] Case 4: natural song end consumes exactly one repeat and restarts same item — PASS.
- [x] Case 5: Previous, seek and explicit stop (Pause after this song) do not consume pending count — PASS.
- [x] No crash/ANR/FATAL for `com.ssilencce.debug` in logcat; no source fixes/downloads.
- [x] Cleanup + exact post-QA restoration verified (dump + MediaStore + six hashes), stream 3 muted, app stopped.
- [x] Stop emulator with `scripts/mcp-emulator.ps1 stop -KillEmulator`; confirm `adb devices` empty.
- [x] Write `QA_REPORT.md`, `DOCS_DELTA.md` and `STATUS` with fresh evidence only in `runtime/verify/results/run12-fw12c/repeat-resume-20261216`.
