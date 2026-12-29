# Tasks — emulator-qa-queue-fw12d

- [x] Start only AVD `ssilencce-mcp` (`-no-audio`, default GPU); apply stream 3 volume 0 + mute immediately and before every playback/relaunch; reuse one MCP session.
- [x] Verify and install `-r` only the manifest final DebugApk (`qa-artifacts/fw12d/apks.json`, SHA256 `2639CF99...A7E7`); confirm device `base.apk` SHA256.
- [x] Capture complete populated baseline (tar, DB/WAL/SHM, normalized tree/hashes, ordered + logical dumps, counts, prefs, settings/display, MediaStore 58 rows, Music listing) before fixtures/mutations; stop and report if unexpectedly empty.
- [x] Case 1: shuffle OFF and ON A->B via selector, Queues manager and library entry; initial frame/recording, row tap, Next/Previous, duplicate-row identity; no stale A flash or late jump — PASS.
- [x] Case 2: special/randomize, same-source Replace and Merge, shown-non-active Resume, cold relaunch bounded ordering matrix — PASS.
- [x] Case 3: one compact drag, one swipe + Undo, Locate, scheduled-repeat manual-Next sanity — PASS.
- [x] Case 4: selection uniform rounding/insets/height/playing stroke active + shown-non-active, light/dark/AMOLED, shared affected lists — PASS.
- [x] Case 5: artist image Set/Reset via system picker (detail + row/grid menus), real/album/split identities, immediate refresh (list/detail/home/drawer), conditional reset, persistence/cancel/backup compatibility; own removable fixture images — FAIL (deterministic Album artists/default Artists grid long-press CAB stable-ID crash; all other sub-checks PASS).
- [x] Remove own fixtures, rescan MediaStore, restore exact full baseline (hash + logical equality + raw re-extract + guest sync), verify app stopped.
- [x] Stop emulator with own helper `-KillEmulator`, wait actual qemu exit up to 60 s, confirm `adb devices` empty.
- [x] Write `QA_REPORT.md`, `DOCS_DELTA.md`, evidence index and `STATUS` DONE.
