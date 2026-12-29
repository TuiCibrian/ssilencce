# QA_REPORT - qa-queue-fw12e (RUN 12 fw12e final QA)

**Worker:** `qa-queue-fw12e` (fresh OpenCode DeepSeek V4.1 Flash MAX session, report-only)
**Date:** 2026-12-21 (host -08:00)
**Overall: FAIL** - Cases 2-5 PASS, Case 1 single-row/drop/autoscroll/clamp/cancel checks pass but the
true multi-select block drag has a genuine post-pickup transient overshoot (up to +54 px) under a
stationary finger; true block middle/bottom pickups and block drop/reveal were not separately proven.
All data restoration, sync and emulator shutdown requirements passed. No source fixes or builds.

**Supplied final APK:** `C:\Users\geode\Documents\Repos\ssilencce-orchestra\qa-artifacts\fw12e\ssilencce-fw12e-github-debug.apk`
(137,545,664 B), SHA256 **`419117fce53205e3d8dc6332e4a76414cd2f999cb79bcc57741345e692c94ea4`**
= manifest `DebugSha256` `419117FCE53205E3D8DC6332E4A76414CD2F999CB79BCC57741345E692C94EA4`.
Installed with `adb -s emulator-5554 install -r` only after baseline capture; installed `base.apk`
sha256 matched (`evidence/apk-verification.txt`, `install-debug.txt`, `device-apk-sha256.txt`).
APK version `1.4.0-beta.3.debug` / versionCode 1400103.

**Evidence root:** `runtime/verify/results/run12-fw12e/qa-queue-fw12e/` (`baseline/`, `fixtures/`,
`evidence/`, `screenshots/`, `final-verification/`, `tools/`). Raw evidence is excluded from patches.

---

## 1. Environment, lease and NO SOUND

- Sole lease: `.orchestra/DEVICE_LEASE.md`; only AVD `ssilencce-mcp` (`emulator-5554`). Every adb call
  (helper, UI, dumps, restore, stop) used `-s emulator-5554`; AVD identity verified before capture/start/
  restore/stop: `emu avd name = ssilencce-mcp + OK`, `ro.boot.qemu.avd_name=ssilencce-mcp`,
  `ro.kernel.qemu=1`, `ro.serialno=EMULATOR37X1X11X0`, Android 16 / API 36, 540x1200 override @ 210 dpi
  (`evidence/identity.txt`, `baseline/identity.txt`).
- Host emulator argv: `emulator.exe -avd ssilencce-mcp -no-snapshot -no-boot-anim -no-audio` and
  `qemu-system-x86_64.exe -avd ssilencce-mcp -no-snapshot -no-boot-anim -no-audio`; default GPU
  (`hw.gpu.enabled=true`, `hw.gpu.mode=host`, `hardware-qemu.ini` captured in
  `baseline/host-avd-hardware-qemu.txt`), no swiftshader/angle/no-window, persistent qcow2.
- Own helper copy `tools/mcp-emulator.ps1` (serial-targeted, based on `scripts/mcp-emulator.ps1`).
  MCP session reused for accessibility state (`tools/mcp-session.txt`), direct adb for input/DB/verify.
  Physical device, main repo and user Music were never accessed; no downloads/forbidden IDs used.
- NO SOUND: launched `-no-audio`; after boot/launch/relaunch and before stop: `cmd audio set-volume 3 0`
  + `cmd audio adj-mute 3`; recorded `AudioManager.getStreamVolume(3) -> 0`, `STREAM_MUSIC Muted: true`,
  `streamVolume:0` (`evidence/audio-mute-*.txt`, `final-audio-mute.txt`, `baseline/audio-dumpsys.txt`).
  PC audio was never changed.

## 2. Populated baseline (captured BEFORE any app mutation/install)

App force-stopped (`pidof` empty) at 06:53:47; baseline directory `baseline/`:

- Raw app-data tar `baseline/app-data.tar`: **1,362,944 B**, 30 files / 6 dirs (36 tree lines), SHA256
  **`7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799`**.
  `baseline/app-data.tar.sha256`, `tree-listing.txt`, `file-hashes.txt`, `extracted-file-hashes.txt`.
- Complete ordered logical rows SHA256 **`619301da9f0261f4b58dc3a02b36680e73d2d6b46c083a73a7ff65aca25ee7d5`**
  (`ordered-rows.txt`); device sqlite3 full logical dump 62,708 B SHA256
  **`a9a3c2ca4e4458bff0bc91aff726cef6032176d90465a4cbcc9f1a370d8d764e`**
  (`logical-dump.sql`), `pragma integrity_check` = `ok`.
- Tables (18 + sqlite_sequence): History 56, InclExcl 3, Lyrics 0, NamedQueue **11**, NamedQueueItem **129**,
  PlayCount **52**, PlayEvent **220**, Playlist **2**, Queue **3**, Song **4**, TrackPosition 0,
  android_metadata 1, download_job 0, lyrics_status 0, room_master_table 1, song_appearance 0,
  song_playback_params 0, sqlite_sequence 3, user_profile 0.
- Prefs `preferences.xml` 14,941 B, `setup_wizard_completed=true`, active
  `d33148b5-3fd8-4745-b7eb-9e60f7aa3116` (`Sub Two`, rows `[138,348,337]`, resume_index 2, shuffle off);
  `playback_state.xml`: last_index 2, position_in_track 95000, was_playing false, queue Sub Two.
- MediaStore audio rows **58**, IDs exact (`mediastore-audio-ids.txt`/`count.txt`); `/sdcard/Music`
  file list captured; settings global/secure/system, audio, deviceidle, appops, display/power/window,
  package info captured (`baseline/*`).
- Not reset/empty: populated counts match the expected populated baseline.

## 3. Case results (all on supplied final DebugApk; muted playback only)

### Case 1 - drag first-frame pickup anchored, compact/autoscroll/drop/reveal - **FAIL (partial)**

Evidence: `evidence/case1-pickups-log.json`, `analysis-c1-*.json`, `c1-*.mp4`, `frames-c1-*`,
`sheet-c1-*.png`, `case1-drop-result.json`, `case1-extra-result.json`, `state-c1-*`, `db-c1-*`,
`screenshots/c1-*.png`.

Long queue = saved `Music` (53 songs; rows `[438,437,436,431,434,433,...]`). Pickup input: DOWN on
`Reorder` handle center, stationary hold, MOVE +14 px (`pointer_y = handle_y + 14`), 900 ms hold, CANCEL
(900 px screenrecord 540x1200 12 Mbps; 700 ms stationary hold for long-press case). Analysis tracks the
picked row title through frames (template matching; first compact frame versus pointer Y).

| Variant (final APK) | Picked row (handle center) | First compact frame | Pointer Y / error | Compact frames / missing | Max abs err | Restored after cancel |
|---|---|---|---|---|---|---|
| Shown non-active `Music` handle top | `Sub Two C` (50,282) | i40 t1.230, y296 | 296 / **0.0 px** | 45 / 0 | 0.0 px | 125 frames |
| Shown non-active handle middle (scrolled) | `Q5 Track 13` (50,502) | i39 t1.202, y517 | 516 / **1.0 px** | 46 / 0 | 1.0 px | 150 |
| Shown non-active handle bottom (scrolled end) | `Sunrise` (50,831) | i37 t1.179, y845 | 845 / **0.0 px** | 8* / 0 | 0.0 px | 1 frame (`y871`, restored) |
| Shown non-active long-press (700 ms hold) middle | `Q5 Track 13` (50,520) | i54 t1.631, y535 | 534 / **1.0 px** | 73 / 0 | 1.0 px | 139 |
| Active `Music` handle top | `Sub Two C` (50,282) | i39 t1.176, y296 | 296 / **0.0 px** | 45 / 0 | 0.0 px | 131 |
| Active handle middle (distinct title) | `QA M4A` (50,522) | i38 t1.162, y536.5 | 536 / **0.5 px** | 46 / 0 | 0.5 px | 5 frames |
| Active handle bottom (scrolled end) | `Sunrise` (50,831) | i37 t1.152, y845 | 845 / **0.0 px** | 43 / 0 | 0.0 px | 1 frame |
| Active long-press (700 ms hold) middle | `QA M4A` (50,531) | i54 t1.607, y545.5 | 545 / **0.5 px** | 71 / 0 | 0.5 px | 7 |
| Active multi-select block top (2 selected) | `Sub Two B` (50,482), pointer 496 | i35 t1.142, y496 | 496 / **0.0 px** | 47 / 0 | **54.0 px** (transient bounce) | 147 |

`*` At the scrolled bottom the anchor scroll shortens the list and screenrecord dropped frames during
the heavy scroll animation; 8 compact frames were captured, all at y=845 (0.0 px), with the full row
restored at frame i46 y=871. See `analysis-c1-shown-bottom.json`/`c1-active-bottom.mp4`.

- **Genuine FAIL - block drag anchor not stable after first frame:** in `c1-block2-top` (verified `2 selected`,
  `Cancel` bar; selected `Sub One B`+`Sub Two B`; drag from selected `Sub Two B` handle at (50,482), pointer
  y=496) the first compact frame is anchored (y=496, 0.0 px) but frames 39-57 show the selected block moving
  downward by +8 -> +39 -> **+54 px** (y=504 -> 535 -> 550), then 526/509/504/502/501/500 -> 496 while the
  finger is stationary, before settling. Confirmed in full frames/contact sheet
  `evidence/sheet-c1-block2-top.png` and `analysis-c1-block2-top.json`. This is a real visual bounce, not an
  injection artifact; separate fixer recommended.
- **Coverage limits (bounded, honest):** first raw `c1-block-top/middle/bottom` captures (renamed evidence)
  did not actually enter selection mode (no `2 selected` bar) so they were single-row drags, not block;
  corrected helper verified true block at top only. A single bounded attempt for true block middle did not
  enter selection on long-press (`state` lacked `1 selected`) and was not looped; true block middle/bottom
  pickups and block-drag drop/reveal remain unverified POCO/user checks. A middle capture using `Q5 Track
  13` was ambiguous in the template detector (similar `Q5 Track 1x` prefixes + alpha dimming) and was
  re-captured with distinct `QA M4A`; original files kept under `evidence/superseded-ambiguous-middle/`.
- **Drop / bottom-edge autoscroll / commit-once / reveal (PASS):** active `Music` top row `Sub Two C`
  (`438`, index 0) dragged to bottom edge y=885 and held. DB snapshot during hold = before (no commit
  while dragging); after UP order is one single remove+insert of `438` from index 0 -> **index 52** (all
  other 52 IDs preserved in relative order); post state shows dropped `Sub Two C` visible at bottom
  after reveal. `case1-drop-result.json`, `c1-drop-autoscroll.mp4`, `c1-drop-autoscroll-mid.png`,
  `c1-drop-after-350ms.png`, `c1-drop-after-1.2s.png`, `db-c1-drop-*`.
- **Zero-movement release guard (PASS):** DOWN +14 then MOVE back/UP; queue order unchanged
  (`case1-extra-result.json`, `c1-zero-move.mp4`, `db-c1-extra-after-zero.txt`).
- **Top-of-list clamp (PASS, behavior noted):** active `Music` at top, picked `Sub One B` at y=615 dragged
  to y=270 and held; mid state keeps `Music` header/count visible and top rows compacted at absolute start
  (`state-c1-top-clamp-mid.txt`, `c1-top-clamp-mid.png`, `c1-top-clamp.mp4`), no scroll above top. Gesture
  end committed `434` (`Sub One B`) to index 0 exactly once (rows
  `437,436,431,434,433,...` -> `434,437,436,431,433,...`); note `input motionevent CANCEL` maps to Compose
  drag stop and commits the drop at the clamped top slot (observed, not an assertion failure).
- **Cancel / queue-switch / selection reset (PASS):** cancel pickups restored full rows; block selection
  cleared (`state-c1-block2-top-cleared.txt` has no `2 selected`/`Cancel`); after cancel, switching shown
  queue to `All songs` shows normal header `All songs`/`Not playing` and full handles at y 282/393/504/615
  (`state-c1-queue-switch-reset.txt`, `c1-queue-switch-reset.png`).

### Case 2 - playlist detail fixture with different active queue - **PASS**

Fixtures added after exact baseline restore, DB-only (removable, no media files):
`QA12E List A` `[430,433,436]` (Rock One, Sub One A, Sub Two A), `QA12E List B` `[375,377,379]`
(Q5 Track 01..03). Initial active queue `Sub Two` rows `[138,348,337]`, paused.

- Playlist detail `QA12E List A` shown rows `Rock One`, `Sub One A`, `Sub Two A`; tap `Sub One A` (shown
  index 1): active named queue `QA12E List A` (id `745701f6-e29b-4a0e-bb34-dd1294e134c2`), rows
  **`[430,433,436]`**, `resume_index=1`, `shuffle_mode=false`, `shuffle_state=off`, `shuffle_enabled=0`,
  `was_playing=true`; MediaSession PLAYING active item id=1 description `Sub One A`.
- Media Next -> `last_index=2` (`Sub Two A`), order unchanged; Media Previous -> `last_index=1`
  (`Sub One A`), order unchanged.
- Second tap `Rock One` (index 0) while current song `Sub One A` belonged to the same shown playlist:
  `resume_index=0`, rows unchanged `[430,433,436]`, playing (tapped song honored; preserve-current bypassed).
- `QA12E List B` detail rows shown `[Q5 Track 01, Q5 Track 02, Q5 Track 03]`; tap `Q5 Track 02` (index 1):
  active queue `QA12E List B` (id `1e9cab37-2f78-4689-9c8f-f48446f1a0fd`), rows `[375,377,379]`,
  resume_index 1, shuffle off, playing; Next -> index 2, Previous -> index 1.
- Evidence: `evidence/case2-results.json`, `c2-*.txt`, `screenshots/c2-*.png`.

### Case 3 - shown non-active saved queue tap, exact row/order, no mixes/no reorder flash, Next/Previous - **PASS**

Fixture saved queue `qa12e-saved-shuffle` (`QA12E Saved Shuffle`) rows `[436,430,433,375,377]` with
`shuffle_enabled=1` (stored order deliberately non-shuffled-UI test). Active queue before tap `Sub Two`
(or `QA12E List B` in first run; clean run after fixture reset uses `Sub Two`).

- Shown queue header `QA12E Saved Shuffle` + `Not playing`, `5 songs`, rows displayed in stored order
  `Sub Two A, Rock One, Sub One A, Q5 Track 01, Q5 Track 02`.
- Tap `Q5 Track 01` (stored index 3, bounds [154,567,266,599]) -> active named queue
  `qa12e-saved-shuffle` rows **`[436,430,433,375,377]` unchanged**, `resume_index=3`, `shuffle_mode=false`,
  `shuffle_state=off`, queue `shuffle_enabled` 0, `was_playing=true`, MediaSession PLAYING active item id=3
  description `Q5 Track 01`.
- Media Next -> `resume_index=4` (`Q5 Track 02`, active item id 4); Media Previous -> `resume_index=3`
  (`Q5 Track 01`); rows never permuted, no mixes.
- Screenrecord `evidence/c3r-flash.mp4` + contact sheet `c3r-flash-contact-sheet.png`: across the whole
  tap/transition and Next/Previous window the same five stored rows remain in stored order, header
  `QA12E Saved Shuffle` `4/5`/`5/5`, no departed-list rows, no reorder flash. Screenshots
  `screenshots/c3r-after-tap-200ms.png`, `c3r-after-tap.png`, `c3r-after-next.png`, `c3r-after-previous.png`.
- First attempt (`c3-*`) was contaminated by slow MCP state sampling (~2.7 s/call) letting 18 s
  `Q5 Track 01` auto-advance to index 4 then Media Next hit queue-end `NextQueue` chain to `Long Album`;
  retained as raw evidence but not counted. Clean rerun `c3r-*` after restoring baseline+fixtures passed:
  `evidence/case3r-results.json`.

### Case 4 - smart playlist + one other list tap, consistent shown order/queue identity - **PASS**

- Smart playlist `Favorites` detail shown rows: `Long Test Chapter` (index 0), `Beta Two` (index 1),
  `Beta One` (index 2). Tapped `Beta Two` (index 1): active named queue id
  `5a479c92-87c5-4f99-91db-2d06ef317fdb`, name **`Favorites (2)`** (existing saved `Favorites` queue name
  deduped), rows **`[138,337,348]`** matching shown order, `resume_index=1`, shuffle off, playing,
  MediaSession active item id=1 description `Beta Two`; Queue tab header `Favorites (2)`. Next ->
  `resume_index=2` (`Beta One`), Previous -> `resume_index=1`; rows/identity unchanged.
- Other list: Albums -> `Alpha Album` (Alpha Artist) detail rows `Alpha One`, `Alpha Two`; tap `Alpha Two`
  (index 1): active named queue `Alpha Album` id `29d6b0a5-1612-44ca-94c6-417635d6d868`, rows
  **`[334,335]`**, `resume_index=1`, shuffle off, playing, MediaSession active item id=1 description
  `Alpha Two`; Previous -> index 0 (`Alpha One`, active item id 0), Next -> index 1; Queue header
  `Alpha Album`.
- Evidence: `evidence/case4-results.json`, `state-c4-*`, `screenshots/c4-*.png`.

### Case 5 - quick playback/queues/playlists/stats smoke - **PASS**

- Playback transport: MediaSession `PLAYING` `Alpha Two` position **1389 ms -> 4503 ms** (+3114 ms
  while playing); pause -> `PAUSED` position **4955 -> 4955 ms** stable over 1.2 s;
  `case5-media-*.txt`, `case5-results.json`.
- Queue: active queue screen header `Alpha Album`; manager sheet lists saved queues including
  `QA12E Saved Shuffle`, `Music`, `All songs`, `Q5 Sync`, etc.; shown non-active `Search: Rock` displays
  `Not playing` and its rows `Rock One, Rock Two,...`; `screenshots/c5-queue-active.png`,
  `c5-queues-manager.png`, `c5-shown-search-rock.png`.
- Playlists: Playlists root tab shows smart lists and `Your playlists` including fixture
  `QA12E List A`/`QA12E List B` plus smart Favorites detail loaded (`screenshots/c5-playlists-fixtures.png`,
  `c5-playlists-root.png`, `c5-playlistB-detail.png`); no crash.
- Stats/Profile: Home -> Profile shows populated listening stats: `2 h 3 m 48 s` time listened,
  `1 day` streak, `53 songs` library, `225 plays`, `Top song: Alpha One`, Top Album `Alpha Album`,
  Top Artist `Alpha Artist`, Top Genre `Synthwave`, Discoveries list; `screenshots/c5-profile.png`,
  `c5-profile-scrolled.png`.
- Logcat fatal/ANR scan over last 1200 lines: **0** `FATAL EXCEPTION`/`ANR in com.ssilencce.debug`/
  `Process: com.ssilencce.debug` lines (`evidence/case5-logcat-fatal-check.txt`).
- Pre-restore app DB counts after smoke: History 56, NamedQueue 13, NamedQueueItem 137, PlayCount 52,
  PlayEvent 225, Playlist 4, Queue 2, Song 10, InclExcl 3 (all rolled back by exact baseline restore).

## 4. Final restoration, verification, cleanup and graceful stop

- Restored exact `baseline/app-data.tar` with app force-stopped (`restore-baseline.ps1`: `rm -rf
  shared_prefs databases files`, extract baseline tar, remove pushed tar). All DB-only fixtures rolled back.
- `verify-restore.ps1` on restored device (app stopped, `pidof` empty):
  - device tar and post-SQLite re-extract tar SHA256 **`7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799`**
    = baseline tar exact (`raw_tar_equal=True`, `reextract_raw_equal=True`), 1,362,944 B;
  - tree 36 lines equal, device 30-file hashes equal, extracted 30-file hashes equal, re-extracted
    30-file hashes equal (`extracted_file_hashes_equal=True`, `reextract_file_hashes_equal=True`);
  - ordered logical rows SHA256 **`619301da9f0261f4b58dc3a02b36680e73d2d6b46c083a73a7ff65aca25ee7d5`**
    exact; device sqlite3 full dump 62,708 B SHA256
    **`a9a3c2ca4e4458bff0bc91aff726cef6032176d90465a4cbcc9f1a370d8d764e`** exact; 18 table counts exact;
    `integrity_check ok`;
  - settings global/secure/system diff **NONE** (global inclusive: no boot-counter change this session);
    prefs `04cabf5b...69182`; playback_state `dde40c3c...`; raw DB `0f9bb0f6...`, WAL `01e43ba3...`,
    SHM `a825db48...` all match baseline;
  - MediaStore audio rows 58 IDs equal, `/sdcard/Music` file list equal, audio stream 3 = 0.
- Cleanup: removed owned `/sdcard/qa-queue-fw12e` (screenrecord/UI temp) and `/data/local/tmp/qa-queue-fw12e*` /
  `qa-fw12e-dump*`; app cache baseline copy already removed; no media files added; no fixtures remain.
  Final post-cleanup raw app-data tar (`evidence/final-after-cleanup-app-data.tar`) SHA256 equals baseline
  `7960f2e0...` again; `final-audio-mute.txt`: stream 3 = 0, `Muted: true`; app pid empty.
- Guest `adb -s emulator-5554 shell sync` exit 0 (`evidence/final-guest-sync.txt`).
- Graceful stop: own helper `mcp-emulator.ps1 stop -KillEmulator` at `2026-12-21T07:45:46-08:00`;
  emulator/qemu processes actually exited after **21.1 s** at `2026-12-21T07:46:07-08:00`
  (`emulator_qemu_exited=True`), no emulator/qemu processes remain, `adb devices` empty, `emulator-5554`
  not found (`evidence/final-stop.txt`, `final-stop-helper.txt`). `.orchestra/DEVICE_RELEASED` written
  after exit with proof paths/hashes.

## 5. Evidence index (root `runtime/verify/results/run12-fw12e/qa-queue-fw12e/`)

- `baseline/`: `app-data.tar`, `app-data.tar.sha256`, `tree-listing.txt`, `file-hashes.txt`,
  `extracted-file-hashes.txt`, `ordered-rows.txt`, `ordered-rows.sha256`, `logical-dump.sql`,
  `logical-dump.sha256`, `table counts`, `preferences.xml`, `playback_state.xml`, `settings-*.txt`,
  `mediastore-audio-*`, `music-*`, `identity.txt`, `baseline-capture-summary.txt`, `installed-apk-info.txt`.
- `fixtures/`: `fixture-data.tar`, `fixture-build/` (removable DB-only fixture source), `build-fixtures.txt`.
- `evidence/`: `apk-verification.txt`, `install-debug.txt`, `device-apk-sha256.txt`, `identity.txt`,
  `case1-pickups-log.json`, `analysis-c1-*.json`, `c1-*.mp4`/`.timing.json`, `frames-c1-*`, `sheet-c1-*`,
  `case1-drop-result.json`, `case1-extra-result.json`, `state-c1-*`, `db-c1-*`, `case2-results.json`,
  `c2-*`, `case3r-results.json`, `c3r-flash.mp4`, `c3r-flash-contact-sheet.png`, `case4-results.json`,
  `case5-results.json`, `case5-media-*.txt`, `case5-logcat-fatal-check.txt`, `restored-final-*`,
  `final-after-cleanup-app-data.tar`, `final-guest-sync.txt`, `final-audio-mute.txt`, `final-stop*.txt`,
  `restored-final-verify.txt`.
- `screenshots/`: `01-launch.png`, `02-queue-baseline.png`, `03-queues-manager.png`, `04-music-shown.png`,
  `c1-*`, `c2-*`, `c3r-*`, `c4-*`, `c5-*`.
- `final-verification/`: `VERIFY_RESULT.txt`, `app-data-restored.tar`, `app-data-reextract.tar`,
  `logical-dump.sql`, `ordered-rows.txt`, `table-counts.txt`, `settings-diff.txt`, `sqlite-integrity.txt`.
- `tools/`: own serial-targeted helper, `qakit.py`, `dragcap.py`, `analyze_capture.py`, case scripts,
  `capture-baseline.ps1`, `restore-baseline.ps1`, `verify-restore.ps1`, `build_fixtures.py`.

## 6. User checks on POCO (no physical device used)

1. Multi-select block drag on POCO: confirm whether the up-to-+54 px transient downward bounce during
   compaction (before settling back under the finger) is visible/acceptable; a separate fixer may be needed.
2. True multi-select block drag middle/bottom pickup and block-drag drop/reveal with real fingers
   (bounded emulator automation did not enter selection reliably for those positions).
3. Single-row handle/long-press pickup feel on real hardware, especially bottom-edge held autoscroll
   (emulator screenrecord dropped frames during the anchor scroll animation; first compact frame was 0.0 px).
4. Shown non-active saved-queue tap visual feel/no-reorder-flash on POCO and smart Favorites queue label
   `Favorites (2)` dedupe naming.
5. General real-device visual feel for Cases 2-5 (playlist tap transitions, queue manager sheet, playlist
   list, Profile stats layout) and logcat crash-free behavior.
