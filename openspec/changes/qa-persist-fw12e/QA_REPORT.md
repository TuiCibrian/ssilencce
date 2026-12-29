# QA REPORT — qa-persist-fw12e (RUN 12 fw12e final QA chunk, fresh resume session)

**Overall: PASS** — all five required close-path cases executed on the supplied final DebugApk with exact
visible/persisted/shuffle order, current song/index/position verified; original baseline restored raw-exact and
logically exact, guest synced, emulator/qemu exited gracefully, lease released. QA-only: no source fixes, no builds,
no maintained docs edits, no commits. Fresh resume evidence root:
`runtime/verify/results/run12-fw12e/qa-persist-fw12e-resume/` (existing interrupted evidence preserved untouched).

- Date/session: 2026-12-21 fresh resume session.
- Device: only AVD `ssilencce-mcp` (`emulator-5554`), every adb/helper call explicitly `-s emulator-5554`.
  Verified `adb -s emulator-5554 get-state=device`, `emu avd name=ssilencce-mcp` (+OK),
  `ro.boot.qemu.avd_name=ssilencce-mcp`, `ro.kernel.qemu=1`, `ro.serialno=EMULATOR37X1X11X0`,
  `ro.product.model=sdk_gphone64_x86_64` / `emu64xa`, Android 16 / API 36
  (`evidence/identity.txt`). Host args `emulator.exe -avd ssilencce-mcp -no-snapshot -no-boot-anim -no-audio`,
  default GPU (`hw.gpu.enabled=true`, `hw.gpu.mode=host`), persistent qcow2 userdata. Physical device
  `ATO10R062314096` never targeted; no physical-device commands.
- NO SOUND: emulator launched/used with `-no-audio`; stream 3 volume 0 + `cmd audio adj-mute 3` before playback and
  after every launch/relaunch; recorded `AudioManager.getStreamVolume(3) -> 0`, `STREAM_MUSIC Muted: true`,
  `streamVolume:0` (`evidence/audio-mute-identity.txt`, `c3pre-audio-mute.txt`, `final-stop-log.txt`); PC audio
  never changed.
- Supplied final DebugApk: `C:\Users\geode\Documents\Repos\ssilencce-orchestra\qa-artifacts\fw12e\ssilencce-fw12e-github-debug.apk`
  SHA256 **`419117FCE53205E3D8DC6332E4A76414CD2F999CB79BCC57741345E692C94EA4`**; host hash verified; on-device
  `pm path` base.apk SHA256 `419117fce53205e3d8dc6332e4a76414cd2f999cb79bcc57741345e692c94ea4` = manifest
  (already installed with `install -r` by interrupted session; no reinstall/uninstall/clear/wipe this session).

## 1. Baseline: interrupted anomalous state preserved, exact original restored and verified

- Interrupted anomalous state captured BEFORE restore for undo only (never adopted):
  `evidence/anomalous-before-restore-app-data.tar`, 1,571,328 B, SHA256
  `e1f626ac805cd487fb5218e2d5f012c95f81cd60de06e8f87258d57666d3eecf`, 31 files/6 dirs; prefs SHA `f686e86b...`,
  ordered-rows SHA `617f5edf...`, full dump SHA `234deac2...` (same population counts but mutated WAL 424,392 B,
  extra `playback_state_v1.json`, widget layouts, prefs/diagnostics).
- Original archive (copy preserved untouched in interrupted evidence and kit; own copy
  `evidence/original-baseline-app-data.tar`): **1,325,568 B, SHA256
  `0990542212780682e9879fb2e46b05ca2cfe87d409c9b3df39e98fbbc0b8a147`**. Extracted original: 30 files / 6 dirs;
  normalized manifest SHA256 `fed98942084223ab5475a5ce47b6ab7bcf9af12d6cc357b450afc6b3cc9622a8`; 18 tables with
  History 56, InclExcl 3, Lyrics 0, NamedQueue 11, NamedQueueItem 129, PlayCount 52, PlayEvent 220, Playlist 2,
  Queue 3, Song 4, TrackPosition 0, android_metadata 1, download_job 0, lyrics_status 0, room_master_table 1,
  song_appearance 0, song_playback_params 0, user_profile 0; ordered rows SHA256
  **`154aab7de402a38ea08009af1fc860553ccce457fb8e92de36c685bf98c60587`** (45,238 B); full SQL dump SHA256
  **`0b516b054b4f30057cc414bfce23b257d18a8481d1190a88a094b320fa210bf5`** (63,103 B); prefs 14,729 B SHA256
  `04cabf5b1d6b3ad7fb7386a270ab07042c618f22b1f1bb6191dac2c969d69182`, 204 keys, setup complete, active queue
  `d33148b5-3fd8-4745-b7eb-9e60f7aa3116` (`Sub Two`, rows `[138,348,337]`, resume_index 2, resume_position_ms 95000,
  shuffle off, repeat 0, mirror `[138,348,337]`).
- Pre-test restore/verification recorded at 06:08:51 (`evidence/pretest-baseline-verified.md`,
  `restored-pre-test-final-*`): raw device tar SHA256 `0990542...` byte-exact, manifest `fed98942...`, 30/30
  on-device hashes, ordered-rows `154aab7d...`, full dump `0b516b05...`, counts exact, prefs `04cabf5b...`;
  settings secure/system/volumes/deviceidle/power/MediaStore (58 rows, SHA `6398a633...`) equal; global only boot
  counters/time; appops modes 56/56 equal; appops timestamps/thumbnails mtime dynamic.
- Runtime start after app launch (`evidence/prep-*`): active `Sub Two` rows `[138,348,337]`, current Beta Two
  (`337`) index 2, position 20035 ms (app normalized baseline 95000 ms to clip length 20036 ms), paused, shuffle off,
  UI 3/3. Final baseline restore after tests returned exact 95000 ms archive state.

## 2. Per-case results (all executed on final DebugApk; numeric evidence in summary files)

| Case | Close path | Actions exercised | Result |
|---|---|---|---|
| 1 | Back ×2 (to launcher) → relaunch | Single-row drag active named queue | **PASS** |
| 2 | Home → recents → swipe app card → cold relaunch | Block drag (2 selected rows) + shuffle ON | **PASS** (WorkManager process-replacement nuance) |
| 3 | Home → notification shade → Close X → relaunch | Shuffle OFF via player modal + Play next + playback | **PASS** (attempt-1 queue-end jump context documented) |
| 4 | `am force-stop` → cold relaunch | Special shuffle (Most played) | **PASS** (+6 ms paused playhead drift documented) |
| 5 | Home → `am kill` background process death → cold relaunch | Remove from queue + shuffle ON | **PASS** (retry after services finished; attempt-1 am kill no-op documented) |

### Case 1 — single-row drag → Back → relaunch (`evidence/c1-*`, `c1-summary.txt`) — PASS

- Before: UI `['Long Test Chapter','Beta One','Beta Two']` (3/3); persisted rows/mirror `[138,348,337]`,
  resume_index 2, pos 20035, shuffle_enabled 0/shuffle_state off; media session active item id 2 Beta Two 20035
  PAUSED; counts 11/129/2/56/52/220/3/4.
- Drag row0 handle center (50,282) to row1 title center (50,361): UI `['Beta One','Beta Two','Long Test Chapter']`
  (2/3); persisted rows + mirror `[348,337,138]`; resume_index 1 (current Beta Two preserved 337, index 2→1);
  pos 20035; media session active item id 1 Beta Two 20035 PAUSED; shuffle off. Stable +1.5 s.
- Back #1 → MainActivity home; Back #2 → launcher (same pid 5719), saved close evidence `c1-back-close.txt`.
- Relaunch (warm; same pid 5719, new task t631): UI `['Beta One','Beta Two','Long Test Chapter']` (2/3); rows +
  mirror `[348,337,138]`; resume_index 1; pos 20035; playback_state identical (last_index 1, position 20035,
  was_playing false, shuffle off); media session active item id 1 Beta Two 20035 PAUSED queue 3; counts 129.
  Screenshots: `screenshots/c1-before-ui.png`, `c1-after-drag-ui.png`, `c1-after-back1.png`, `c1-after-back2.png`,
  `c1-relaunch-home.png`, `c1-relaunch-queue-ui.png`. Accepted Case 1 PASS (not rerun in resume).

### Case 2 — block drag + shuffle ON → swipe recents → cold relaunch (`evidence/c2-*`, `c2-summary.txt`) — PASS

- Before: rows/mirror `[348,337,138]`, resume_index 1 Beta Two, pos 20035, shuffle off.
- Selection long-press row0 + tap row1 (`2 selected`); block-drag compact geometry (row0_top 323, press (50,371),
  target row2, compact pitch 38.06, grab_extra 29.62, end_y 447.8) moved block `[348,337]` after `138`:
  rows/mirror `[138,348,337]`, resume_index 2 Beta Two, pos 20035, UI `['Long Test Chapter','Beta One','Beta Two']`
  3/3, media session active item id 2 Beta Two 20035 PAUSED.
- Header overflow "Shuffle off" tapped → shuffle_enabled 1, shuffle_mode true, shuffle_state `shuffle`,
  shuffle_order `{"data":[2,0,1],"seed":-6020123841598401900}`; UI visible order applied permutation
  `['Beta Two','Long Test Chapter','Beta One']` 1/3; current/index/pos preserved (index 2, pos 20035); stable
  +1.5 s.
- Home → recents: app card bounds 87,189..453,1002 center (270,595); swipe up to y=120. Logcat
  (`c2-recents-kill-logcat.txt`): `06:15:48.414 ActivityManager: Killing 5719:com.ssilencce.debug/u0a219
  (adj 250): remove task`; `06:15:48.471 Start proc 6522:com.ssilencce.debug for service SystemJobService`
  (WorkManager spawned empty background process). No task, no PlaybackService, no media session
  (`session_count=0`), `NO_APP_NOTIFICATION`; top launcher (`c2-recents-swipe-close.txt`). The old app process was
  killed; the strict empty-pid check was superseded by this kill+replacement proof (re-evaluation appended in
  `c2-summary.txt`).
- Cold relaunch fresh task t632 pid 6522: UI `['Beta Two','Long Test Chapter','Beta One']` 1/3; rows + mirror
  `[138,348,337]`; resume_index 2; pos 20035; shuffle flags preserved (`shuffle_enabled=1`, `shuffle=true`,
  `shuffle_state=shuffle`), permutation data preserved `[2,0,1]` (wrapper seed regenerated
  -6020123841598401900 → 4226112462582090738); media session PAUSED active item id 2 Beta Two 20035 queue 3;
  counts 129. Screenshots: `c2-before-ui.png`, `c2-selection-1.png`, `c2-selection-2.png`,
  `c2-after-block-drag-ui.png`, `c2-shuffle-menu.png`, `c2-after-shuffle-ui.png`, `c2-home.png`, `c2-recents.png`,
  `c2-after-swipe-recents.png`, `c2-relaunch-home.png`, `c2-relaunch-queue-ui.png`.

### Case 3 — shuffle OFF + Play next + playback notification Close X → relaunch (`evidence/c3-*`, `c3-summary.txt`) — PASS

- Before: active Sub Two rows `[138,348,337]`, shuffle on state above. Player Shuffle mode modal → `Off`:
  shuffle_enabled 0, shuffle_mode false, shuffle_state off, no shuffle_order; rows/current/pos unchanged
  `[138,348,337]`, index 2, pos 20035; UI timeline 3/3.
- Play next on row1 Beta One (348) with current Beta Two index 2: rows/mirror `[138,337,348]`, UI
  `['Long Test Chapter','Beta Two','Beta One']` 2/3, resume_index 1 Beta Two, pos 20035, media session active item
  id 1 Beta Two 20035 PAUSED; stable +1.5 s.
- **Attempt-1 context (preserved under `evidence/attempt1-queue-end/`, `screenshots/attempt1-queue-end/`,
  `tools/attempt1-case3.py`)**: starting playback (muted) from Beta Two at pos 20035/20036 ms immediately crossed
  track end, played Beta One to its end, then at 06:19:10 diagnostics recorded
  `QUEUE_ENDED | cause=queue_end | song_end=PlayNext queue_end=NextQueue`. Because baseline repeat policy is
  queue-end `jump_to_next_queue` (`repeat_resume_next_queue=true`), the app switched active queue to `Favorites`
  (`b889e60e-...`), altering active queue/rows/position and adding one play event (220→221). This is app queue-end
  policy, not a persistence failure of Sub Two; the notification X exercised then closed `Favorites`. Evidence
  retained, not counted as the Case 3 result.
- Recovery to test case intent on active Sub Two: queue title dropdown `Favorites` → sheet → `Sub Two` (shows
  `Not playing`, rows `[Long Test Chapter, Beta Two, Beta One]`) → `Resume selected queue`; started Long Test
  Chapter (12 min, index 0, pos ~0, muted).
- Final Case 3 run (`c3-summary.txt`): active Sub Two rows/mirror `[138,337,348]`, current Long Test Chapter index 0,
  shuffle off, UI `['Long Test Chapter','Beta Two','Beta One']` 1/3. Muted playback resumed/held: media session
  PLAYING, pos 57287 → 75302 ms; Home → FGS notification `isForeground=true`, notification title `Long Test
  Chapter`, text `Audiobook Author`, media_session PLAYING. Opened shade; system media card Close X
  (`com.android.systemui:id/action1`, bounds 456,425..519,488) tapped. Diagnostics (`c3-diagnostics-after-x.txt`):
  `NOTIFICATION_CLOSE | cause=user_close_notification`, `PAUSE | cause=notification_close | reason=noop_pause
  transient_focus=false intent_revoked=true`, `PAUSE | cause=user_request`, and
  `SERVICE_TEARDOWN | cause=notification_close | playback_active=false` at 06:22:15.155. After teardown:
  notification `NO_APP_NOTIFICATION`, media session absent (`session_count=0`), PlaybackService gone; persisted rows
  + mirror `[138,337,348]`, resume_index 0, resume_position_ms 77828, playback_state `last_index=0`,
  `position_in_track=77828`, `was_playing=false`, shuffle_state off; saved pos close to close-time pos
  (75302→77828).
- Relaunch (muted): UI `['Long Test Chapter','Beta Two','Beta One']` 1/3; rows/mirror `[138,337,348]`,
  resume_index 0, pos 77828; playback_state identical; media session PAUSED active item id 0 Long Test Chapter
  77828 queue 3; shuffle off; counts 129 (PlayEvent 221 from the one track played in attempt 1; final restore
  returns 220). Screenshots: `c3-before-ui.png`, `c3-shuffle-modal.png`, `c3-shuffle-modal-after-off.png`,
  `c3-after-shuffle-off-ui.png`, `c3-after-playnext-ui.png`, `c3-home.png`, `c3-notification-shade.png`,
  `c3-after-notification-x-shade.png`, `c3-after-notification-x-home.png`, `c3-relaunch-home.png`,
  `c3-relaunch-queue-ui.png`.

### Case 4 — special shuffle (Most played) → `am force-stop` → cold relaunch (`evidence/c4-*`, `c4-summary.txt`) — PASS

- Before: active Sub Two rows/mirror `[138,337,348]`, current Long Test Chapter index 0 pos 77828, shuffle off.
  Tapped row 1 Beta Two (337) while muted → current Beta Two index 1, pos 284→3297 playing; paused via media key
  127 → paused, pos 5216, media session PAUSED Beta Two 5216; UI 2/3.
- Now Playing → `Shuffle mode` → `More shuffle modes` → `Most played` (node at 154,408). Special shuffle reordered
  active queue rows `[138,337,348]` → `[337,138,348]` (current Beta Two moved from index 1 to first row index 0;
  remaining rows weighted-shuffled as `[138,348]`), mirror same; current identity Beta Two preserved; paused
  preserved (`was_playing=false`, media session PAUSED); playhead 5216→5222 ms (+6 ms paused coalescing drift);
  shuffle remains off (`shuffle_enabled=0`, `shuffle_mode=false`, `shuffle_state=off`, no `shuffle_order`).
  Closed sheet via one Back; UI `['Beta Two','Long Test Chapter','Beta One']` 1/3 matching persisted.
- `am force-stop com.ssilencce.debug` (muted): top launcher, pid empty, no media session, no service, no app
  notification; persisted rows/mirror `[337,138,348]`, resume_index 0, pos 5222, shuffle off, was_playing false.
- Cold relaunch new pid 8312, task t633 (muted): UI `['Beta Two','Long Test Chapter','Beta One']` 1/3; rows/mirror
  `[337,138,348]`, resume_index 0, pos 5222, playback_state identical (`last_index=0`, `position_in_track=5222`,
  `was_playing=false`, shuffle off); media session PAUSED active item id 0 Beta Two 5222 queue 3; counts 129.
- Note: four raw checks expecting exact 5216 were too strict; re-evaluation appended in `c4-summary.txt` documents
  6 ms drift while paused before the action and exact post-special persistence across force-stop/relaunch.
  Screenshots: `c4-before-ui.png`, `c4-player.png`, `c4-shuffle-dialog.png`, `c4-special-sheet.png`,
  `c4-after-special-sheet.png`, `c4-after-special-ui.png`, `c4-after-force-stop.png`, `c4-relaunch-home.png`,
  `c4-relaunch-queue-ui.png`.

### Case 5 — remove + shuffle ON → Home → `am kill` background process death → cold relaunch (`evidence/c5-*`, `c5r-*`, `c5r-summary.txt`) — PASS

- Before: active Sub Two rows/mirror `[337,138,348]`, current Beta Two index 0 pos 5222, shuffle off.
- Row 2 (Beta One 348) overflow menu `Remove from queue`: rows/mirror `[337,138]`; NamedQueueItemEntity 128;
  QueueEntity/mirror 2; media session queue_size 2; current Beta Two index 0 pos 5222; UI
  `['Beta Two','Long Test Chapter']` 1/2; stable +1.2 s.
- Header overflow "Shuffle off" tapped → shuffle_enabled 1, shuffle_mode true, shuffle_state `shuffle`,
  shuffle_order `{"data":[0,1],"seed":-5195731609828441793}`; UI `['Beta Two','Long Test Chapter']` 1/2 matches
  permutation; current/index/pos preserved (0, 5222); stable +1.5 s.
- Attempt 1 (`c5-*`): Home, media session absent; `am kill com.ssilencce.debug` did NOT kill pid 8312 because
  `SystemJobService` (WorkManager job) was bound/running; relaunch reused same pid (no process death). Attempt 1
  evidence kept; not counted as process death.
- Retry (`c5r-*`): from same persisted state (rows `[337,138]`, current Beta Two index 0, pos 5222,
  shuffle_enabled 1, shuffle_state shuffle, data `[0,1]`), Home, poll until own services count = 0 (WorkManager job
  finished; `poll 1: services=0 pid=8312`), media session absent; `am kill com.ssilencce.debug` → pid empty, top
  launcher, no service/media session/notification (`c5r-am-kill`). Persisted while process dead: rows/mirror
  `[337,138]`, index 0, pos 5222, shuffle_enabled 1, shuffle_state shuffle, permutation data `[0,1]` (seed changed
  between service saves -4415... → 3556...), playback_state last_index 0/position 5222/was_playing false.
- Cold relaunch new pid 9262 (old 8312), task t633 (muted): UI `['Beta Two','Long Test Chapter']` 1/2; rows/mirror
  `[337,138]`; resume_index 0; pos 5222; shuffle_enabled 1, shuffle_mode true, shuffle_state shuffle, permutation
  data `[0,1]` preserved (seed regenerated 3556... → 1855...); media session PAUSED active item id 0 Beta Two 5222
  queue 2; counts NamedQueueItem 128, QueueEntity 2. Screenshots: `c5-before-ui.png`, `c5-remove-menu.png`,
  `c5-after-remove-ui.png`, `c5-shuffle-menu.png`, `c5-after-shuffle-ui.png`, `c5-home.png`, `c5-after-am-kill.png`,
  `c5-relaunch-queue-ui.png`, `c5r-before-ui.png`, `c5r-home.png`, `c5r-after-am-kill.png`,
  `c5r-relaunch-home.png`, `c5r-relaunch-queue-ui.png`.

## 3. Observations / limitations (no false PASS, no source fixes)

- Shuffle wrapper seed (`shuffle_order` JSON `seed`) regenerates on cold restore/service relaunch/process-restart
  (observed Case 2 -6020123841598401900→4226112462582090738; Case 5 -4415...→3556...→1855...) while the persisted
  permutation `data` array, UI visible order, current item/index/position, flags and state remain identical.
  Reported as an internal implementation detail; not a visible order change.
- Recents swipe on Android 16 emulator killed the old process (ActivityManager `Killing 5719 ... remove task`);
  WorkManager's `SystemJobService` immediately spawned a new empty process with no task/service/session/notification
  before relaunch. Cold relaunch used that new process/task; all queue state was restored exactly.
- `am kill` only kills processes with no running/bound services; the app's WorkManager `SystemJobService` must
  finish (/no own ServiceRecord) first. Retry after services=0 achieved real background process death.
- Special shuffle (Most played) is weighted-random over remaining rows and preserves the current item first;
  paused playhead moved 5216→5222 ms (+6 ms) between pre-action and post-action snapshots, then remained exact
  through `am force-stop` and cold relaunch.
- Attempt-1 Case 3 showed baseline repeat queue-end policy (`jump_to_next_queue`, `repeat_resume_next_queue=true`):
  playing a near-ended queue item through queue end switched the active named queue to the next saved queue
  (`Favorites`) and incremented play events 220→221. This is expected queue-end behavior under baseline prefs,
  not a persistence regression; the final Case 3 notification-X run was performed on active Sub Two.
- No physical POCO device used; visual feel/gesture injection nuances and HyperOS process-lifecycle behavior need
  POCO checks (see QA_SUMMARY `userChecksOnPoco`). No fixtures were added; MediaStore stayed 58 rows; no files
  changed in emulator library, user Music or main checkout; forbidden YouTube IDs were never referenced.

## 4. Final restoration, sync, graceful exit and lease release

- After all cases: app force-stopped, original archive restored (`evidence/restored-final-*`, 06:30:55) and verified:
  raw device tar 1,325,568 B SHA256 `0990542212780682e9879fb2e46b05ca2cfe87d409c9b3df39e98fbbc0b8a147` byte-exact,
  manifest `fed98942084223ab5475a5ce47b6ab7bcf9af12d6cc357b450afc6b3cc9622a8`, 30/30 device hashes, ordered rows
  `154aab7de402a38ea08009af1fc860553ccce457fb8e92de36c685bf98c60587`, full dump
  `0b516b054b4f30057cc414bfce23b257d18a8481d1190a88a094b320fa210bf5`, all 18 table counts exact, prefs
  `04cabf5b1d6b3ad7fb7386a270ab07042c618f22b1f1bb6191dac2c969d69182` 204 keys/setup complete; secure/system/volumes/
  appops modes/deviceidle/power/MediaStore equal baseline (global only boot counters/time; Music listing only
  `.thumbnails` mtime).
- Re-extract after logical verification (`evidence/final-reverify-*`, 06:31:17): raw tar SHA exact `0990542...`,
  manifest `fed98942...`, 30/30 hashes, prefs `04cabf5b...`, 58 MediaStore rows; guest `sync`; pid empty; audio mute
  true.
- Graceful stop (`evidence/final-stop-log.txt`): own helper copy `stop -KillEmulator` at 06:31:44 after sync;
  emulator/qemu actually exited **2026-12-21 06:32:05.610** after 19 s; 0 remaining emulator/qemu processes; adb
  `-s emulator-5554 get-state` device not found; qcow2 mtime `2026-12-21 06:31:18.112`. `.orchestra/DEVICE_RELEASED`
  written with proof paths/hashes. Full proof: `evidence/final-restoration-proof.md`.

## 5. Evidence index

- Root: `runtime/verify/results/run12-fw12e/qa-persist-fw12e-resume/`
  - `evidence/` (403 files): `identity.txt`, `pretest-baseline-verified.md`, `original-baseline-*`,
    `anomalous-before-restore-*`, `restored-pre-test-final-*`, `prep-*`, `c1-*`/`c1-summary.txt`,
    `c2-*`/`c2-summary.txt` (+ `c2-recents-kill-logcat.txt`), `c3-*`/`c3-summary.txt` (+ `attempt1-queue-end/`),
    `c4-*`/`c4-summary.txt`, `c5-*`/`c5r-*`/`c5r-summary.txt`, `restored-final-*`, `final-reverify-*`,
    `final-stop-log.txt`, `final-restoration-proof.md`, `original-baseline-app-data.tar`.
  - `screenshots/` (77 PNGs): per-case UI before/after/relaunch/notification/recents/force-stop and attempt-1
    archive under `attempt1-queue-end/`.
  - `tools/`: own serial-targeted helper copies (`mcp-emulator.ps1`, `common.ps1`, `snapshot.py`, `ui.py`,
    `flows.py`, `dbproof.py`, `capture-baseline.ps1`, `restore-baseline.ps1`, `capture-system.ps1`,
    `collect-identity.ps1`, `stop-final.ps1`) and case scripts `case1.py`–`case5.py`, `case5_retry.py`,
    `attempt1-case3.py`.
- Report artifacts: `openspec/changes/qa-persist-fw12e/{proposal.md,tasks.md,DOCS_DELTA.md,PROGRESS.md,QA_REPORT.md,QA_SUMMARY.json,STATUS}`.
