# Tasks — `qa-persist-fw12e` (fresh resume session)

- [x] Read `.orchestra/RESUME_FW12E.md`, `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`, kit `QA_COMMON.md` and `apks.json`.
- [x] Verify final supplied DebugApk SHA256 `419117FCE53205E3D8DC6332E4A76414CD2F999CB79BCC57741345E692C94EA4`; verify installed device `base.apk` hash; no uninstall/clear/wipe.
- [x] Verify only AVD `ssilencce-mcp` (`emulator-5554`, default GPU, `-no-audio`), every adb/helper call explicit `-s emulator-5554`; physical device never targeted; stream 3 volume 0 + mute before playback/after every launch/relaunch.
- [x] Preserve interrupted anomalous state for undo; restore and verify exact original archive (`09905422...`, 1,325,568 B, 30 files/6 dirs, manifest `fed98942...`, ordered rows `154aab7d...`, full dump `0b516b05...`, prefs `04cabf5b...`, 11 named queues/129 items/2 playlists/56 history/52 playcounts/220 events, 58 MediaStore rows, setup complete) BEFORE testing.
- [x] Case 1: single-row drag -> Back x2 -> relaunch (warm) — **PASS** (accepted; not rerun).
- [x] Case 2: block drag + shuffle ON -> Home/recents swipe -> cold relaunch — **PASS** (old pid killed by recents remove task, WorkManager spawned empty process; exact state/permutation restored).
- [x] Case 3: shuffle OFF via player modal + Play next + playback -> Home notification Close X -> teardown -> relaunch — **PASS** (attempt-1 queue-end jump to Favorites documented/preserved; final X run on active Sub Two exact).
- [x] Case 4: special shuffle Most played -> `am force-stop` -> cold relaunch — **PASS** (rows reordered, current moved to index 0, paused; +6 ms playhead drift documented; exact post-force-stop/relaunch).
- [x] Case 5: Remove from queue + shuffle ON -> Home -> `am kill` background process death -> cold relaunch — **PASS** (attempt-1 am kill no-op due to bound WorkManager service documented; retry after services=0 killed process, new pid exact restore).
- [x] Final exact original baseline restore (`restored-final-*`, `final-reverify-*`): raw tar `09905422...`, manifest `fed98942...`, 30/30 device hashes, ordered rows `154aab7d...`, full dump `0b516b05...`, 18 table counts, prefs `04cabf5b...`, MediaStore 58 rows, affected settings equal; guest `sync`.
- [x] Gracefully stop emulator via own helper `-KillEmulator`; wait actual emulator/qemu exit (06:32:05.610 after 19 s, 0 processes); write `.orchestra/DEVICE_RELEASED` with proof paths/hash.
- [x] Write `QA_REPORT.md`, `QA_SUMMARY.json`, `DOCS_DELTA.md`, `PROGRESS.md`, `STATUS`.
