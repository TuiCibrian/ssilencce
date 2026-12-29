# Tasks — emulator-qa-fgs2-fw12c

- [x] Start only AVD `ssilencce-mcp` via `scripts/mcp-emulator.ps1 start` (default GPU, `-no-audio`); enforce NO SOUND stream 3 volume 0 + mute.
- [x] Capture environment/baselines (volumes, audio, appops, device-idle, prefs, playback state, data backup).
- [x] Install refreshed final integration DebugApk with `adb install -r`; verify on-device base.apk SHA256 matches `apks.json`.
- [x] Case 1: launch / service DI initialization, play, background, `make-uid-idle`; notification, logcat, exit-info consistent; no crash/ANR — PASS.
- [x] Case 2: background media keys 126/127/85; safe denied-start reproduction from inherited evidence; no uncaught `ForegroundServiceStartNotAllowedException` — PASS (System + Classic + handshake).
- [x] Case 3: audio-focus loss/regain with documented emulator `AudioHardening` limits; no repeated invalid Bluetooth broadcasts — PASS (with emulator limits).
- [x] Case 4: swipe from recents, resume by media key/notification with consistent session/notification — PASS.
- [x] Carry release smoke as BLOCKED-SIGNATURE / USER CHECK ON POCO without repeating incompatible install or uninstall/clear.
- [x] Restore changed appops, focus, device-idle, app preferences and adb root state; confirm data preserved.
- [x] Stop emulator with `scripts/mcp-emulator.ps1 stop -KillEmulator`; confirm `adb devices` empty.
- [x] Write `QA_REPORT.md`, `DOCS_DELTA.md`, evidence index and `STATUS`.
