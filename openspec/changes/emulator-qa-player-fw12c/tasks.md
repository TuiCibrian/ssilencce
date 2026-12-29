# Tasks — emulator-qa-player-fw12c

- [x] Started only AVD `ssilencce-mcp` via `scripts/mcp-emulator.ps1 start` (default GPU, `-no-audio`); muted stream 3 before playback/relaunch; verified host and device DebugApk SHA256 against `apks.json`.
- [x] Captured complete baseline: Room DB + WAL + SHM, app prefs, playback_state.xml, extra_tags_index.json, MediaStore (58 rows), settings, audio state.
- [x] Case 1: Aurora + legacy, portrait + landscape 16:9 1280x720 MP4 In cover — PASS (pixel-verified exact cover fill/centre crop, no gaps/offset).
- [x] Case 2: Aurora + legacy fullscreen background fill/cover hidden/readable controls/scrim; global setting and quick toggle persist after relaunch — PASS.
- [x] Case 3: 20 s same-length clip sync after seek/pause/resume/screen-on; 6 s dissimilar clip loops; clip ExoPlayer releases on lyrics overlay and HOME while music session continues — PASS.
- [x] Case 4: cancel-pill drag cancels without seek in Aurora (Compose) and legacy (MusicSlider), emits TYPE_ANNOUNCEMENT `Seek cancelled`; normal release still commits — PASS.
- [x] Case 5: sharp full-size cover, GIF in-cover and fullscreen sizing, mode/song switching — PASS (with POCO visual checks requested).
- [x] Removed own fixture folder/MediaStore rows/internal song_media; restored exact captured baseline files (all six SHA256 match); verified MediaStore 58 rows and no QA fixture rows; final stream 3 muted; app force-stopped.
- [x] Stopped emulator with `scripts/mcp-emulator.ps1 stop -KillEmulator`; confirmed `adb devices` empty and no emulator/qemu processes.
- [x] Wrote `QA_REPORT.md`, `DOCS_DELTA.md`, proposal/tasks/STATUS.
