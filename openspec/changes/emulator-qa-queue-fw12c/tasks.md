# Tasks — emulator-qa-queue-fw12c

- [x] Start only AVD `ssilencce-mcp` via `scripts/mcp-emulator.ps1 start` (default GPU, `-no-audio`); verify DebugApk SHA256 matches `apks.json` on host and device; mute stream 3 before playback/relaunch.
- [x] Case 1: Play next on already-played row in active queue (long/long+icon order + persistence) — PASS.
- [x] Case 1: Play next on shown non-active saved queue (`All songs`, `Beta Album`) keeps expected stored order, resume row, non-activation and persistence — PASS.
- [x] Case 2: only one Play next action across active/non-active queue row menus, song menu, Now Playing overflow (none) and Song menu customization — PASS.
- [x] Case 3: temporary 220-track fixture with distinct embedded covers; 273-row active queue; covers load at top/mid/bottom, bounded memory scroll, no OOM/crash — PASS.
- [x] Case 4: compact drag screenshot, edge auto-scroll + reorder on drop (145 -> 272), commit-once check (DB unchanged while held, changed once after drop), persistence after relaunch — PASS.
- [x] Case 5: Locate pill spacing with mini player measured; without-mini-player state and IME motion recorded as BLOCKED on this AVD (Gboard floating toolbar/keyboard; POCO visual check) — BLOCKED (spacing PASS).
- [x] Remove own fixture folder, rescan MediaStore, restore baseline prefs/playback state/queue DB rows, restore Gboard secure setting; confirm no sound (stream 3 muted) and data preserved.
- [x] Stop emulator with `scripts/mcp-emulator.ps1 stop -KillEmulator`; confirm `adb devices` empty and no qemu/emulator process.
- [x] Write `QA_REPORT.md`, `DOCS_DELTA.md`, evidence index and `STATUS`.
