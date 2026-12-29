# Tasks — emulator-qa-player2-fw12d

- [x] Read prior QA report, FW12D final scope, feature QA reports/DOCS_DELTAs and measurement provenance; copy helper tools/fixtures into own `runtime/verify/results/run12-fw12d/player2/`.
- [x] Start only AVD `ssilencce-mcp` with own helper copy (default GPU, `-no-snapshot -no-boot-anim -no-audio`); apply stream 3 volume 0 + mute before every playback/relaunch/stop; reuse one MCP session.
- [x] Verify final manifest DebugApk SHA256 (`8842D502...FBBF`) matches installed device base.apk; no rebuild/reinstall/source edits.
- [x] Capture complete populated baseline (tar `1fd48588...`, 1,287,168 B, DB/WAL/SHM raw, tree/hashes, ordered/logical dumps, prefs, settings/display, 58 audio / 149 image rows, setup complete) while app stopped.
- [x] Push own removable audio/lyrics/video/GIF fixtures; verify MediaStore rows; use real UI flows only.
- [x] Case 1: cite prior PASS for same APK SHA (`emulator-qa-player-fw12d/QA_REPORT.md` + screenshots/evidence) — not rerun.
- [x] Case 2: global toggle / per-song cycle / Adjust video / Settings display entry open editor at panel/cover aspect; pinch 1..4 clamp, pan, Reset button, double-tap reset; Done/Cancel semantics; per-song + per-mode isolation; relaunch persistence; RELAUNCH/CANCEL proof — PASS.
- [x] Case 3: backup with Song videos entry (3 clips + config with showVideo:false + transforms); remove clips via UI; restore roundtrip exact clip/config hashes; old clip-only archive compatibility; malformed/oversized config-only rejected unchanged; out-of-range metadata clamped (corrected 1850-key archive after toolcraft used legacy id 1829) — PASS.
- [x] Case 4: Show cover <-> Show video per song with clip hash unchanged, isolation, relaunch persistence; global Song videos switch OFF/ON static cover vs moving video; real LRC inline + fullscreen lyrics over fullscreen video scrim metrics/contrast/motion; InCover lyrics clip release (static cover background); collapse/app-hidden/screen-off safe resume with motion proof and no crashes — PASS.
- [x] Case 5: 1920x1080 MP4 imported byte-identically (1850/1852) + render/motion; 50 MiB cap rejection toast/no file; 12-frame 1920x1080 GIF byte-identical import, fullscreen/InCover matrix geometry, live animation, bounded PSS memory, screen-off resume live animation; 30-frame GIF rejected by intended budget; feature-measurement decoded/buffer/view provenance quoted; no snapshot — PASS.
- [x] Remove own fixtures/backups/tmp, rescan, verify MediaStore 58 audio / 0 video / 149 image rows equal baseline, Music/QA 5 dirs, Download empty.
- [x] Restore exact full baseline tar while app stopped; verify tar SHA `1fd48588...` equal before/after sync, tree/file hashes, ordered/logical/prefs equality, raw re-extract, guest sync, wm overrides unchanged, app stopped.
- [x] Gracefully stop emulator with own helper `-KillEmulator`; actual emulator/qemu processes exited after ~21.7 s, `adb devices` empty.
- [x] Write `QA_REPORT.md`, `DOCS_DELTA.md`, screenshots list for USER CHECKS, `STATUS`.
