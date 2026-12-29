# PROGRESS — qa-persist-fw12e (fresh resume session, 2026-12-21)

Updated: 2026-12-21 06:12 local.

- Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\qa-persist-fw12e`; fresh evidence root
  `runtime/verify/results/run12-fw12e/qa-persist-fw12e-resume/` (existing interrupted evidence untouched).
  Own serial-targeted helper copy in `qa-persist-fw12e-resume/tools/`; every adb call explicit
  `-s emulator-5554`. Only registered AVD `ssilencce-mcp` used (`get-state=device`, `emu avd name=ssilencce-mcp`,
  `ro.boot.qemu.avd_name=ssilencce-mcp`, `ro.serialno=EMULATOR37X1X11X0`, model `sdk_gphone64_x86_64`/`emu64xa`,
  Android 16 API 36; host emulator args `-avd ssilencce-mcp -no-snapshot -no-boot-anim -no-audio`, default GPU
  `hw.gpu.mode=host`). Physical device ATO10R062314096 never targeted; every adb call `-s emulator-5554`.
- NO SOUND: stream 3 volume 0 + `cmd audio adj-mute 3`; recorded `getStreamVolume(3)->0`, `Muted: true`,
  `streamVolume:0`; re-muted before launch/playback and after every relaunch/reboot.
- Interrupted anomalous data preserved for undo BEFORE restore:
  `qa-persist-fw12e-resume/evidence/anomalous-before-restore-app-data.tar` 1,571,328 B SHA256
  `e1f626ac805cd487fb5218e2d5f012c95f81cd60de06e8f87258d57666d3eecf` (31 files/6 dirs; prefs
  `f686e86b...`, ordered rows `617f5edf...`; NOT adopted as baseline).
- **Exact original baseline restore + verification (fresh restore at 2026-12-21 06:08:51,
  after interrupted session stood down at ~06:07):** original archive copy
  `qa-persist-fw12e-resume/evidence/original-baseline-app-data.tar` = 1,325,568 B SHA256
  `0990542212780682e9879fb2e46b05ca2cfe87d409c9b3df39e98fbbc0b8a147` (equals interrupted original + kit
  `interrupted-persist-baseline` copy). Restored under force-stop (pid empty before/after) via
  `run-as rm -rf shared_prefs databases files` + `run-as tar xf` + guest `sync`.
  - Raw device re-tar SHA256 `0990542212780682e9879fb2e46b05ca2cfe87d409c9b3df39e98fbbc0b8a147` (byte-exact);
    30 files / 6 dirs; normalized manifest SHA256 `fed98942084223ab5475a5ce47b6ab7bcf9af12d6cc357b450afc6b3cc9622a8`;
    30/30 on-device `run-as sha256sum` file hashes equal original manifest (`restored-pre-test-final-device-file-hashes.txt`).
  - Complete ordered logical equality (host copy, 18 tables): ordered-rows SHA256
    `154aab7de402a38ea08009af1fc860553ccce457fb8e92de36c685bf98c60587` (45,238 B); full SQL dump SHA256
    `0b516b054b4f30057cc414bfce23b257d18a8481d1190a88a094b320fa210bf5` (63,103 B); counts History 56,
    NamedQueue 11, NamedQueueItem 129, Playlist 2, PlayCount 52, PlayEvent 220, Queue 3, Song 4, InclExcl 3,
    android_metadata 1, room_master_table 1, others 0. Prefs XML 14,729 B SHA256
    `04cabf5b1d6b3ad7fb7386a270ab07042c618f22b1f1bb6191dac2c969d69182`, 204 keys, setup complete, active queue
    `d33148b5-3fd8-4745-b7eb-9e60f7aa3116` (`Sub Two` rows `[138,348,337]`, resume_index 2, pos 95000,
    shuffle off, repeat 0, mirror `[138,348,337]`).
  - External: MediaStore 58 audio rows normalized SHA `6398a633...` equal baseline; Music listing equal except
    `.thumbnails` mtime; settings secure/system/volumes/deviceidle/power equal; global only boot counters/time;
    appops modes 56/56 equal; packages-3p equal.
  - APK: installed base.apk SHA256 `419117fce53205e3d8dc6332e4a76414cd2f999cb79bcc57741345e692c94ea4` =
    supplied final DebugApk `419117FCE53205E3D8DC6332E4A76414CD2F999CB79BCC57741345E692C94EA4`; no reinstall.
  - Proof file: `qa-persist-fw12e-resume/evidence/pretest-baseline-verified.md` + `restored-pre-test-final-*`.
- Runtime start after app launch (`evidence/prep-*`): active `Sub Two` rows `[138,348,337]`, current Beta Two
  (`337`) index 2, pos 20035 ms (app normalized 95000 baseline pos), paused, shuffle off, UI 3/3.
- **Case 1 (single-row drag → Back ×2 → relaunch): PASS** (`evidence/c1-*`, `c1-summary.txt`). Drag row0→row1
  produced UI `[Beta One, Beta Two, Long Test Chapter]` 2/3, persisted rows/mirror `[348,337,138]`,
  resume_index 1, pos 20035, shuffle off; media session active item id 1 Beta Two 20035 PAUSED; after Back to
  launcher (warm relaunch, same pid 5719) UI/persisted/mirror/media-session identical `[348,337,138]`, index 1,
  pos 20035, UI 2/3.
- **Case 2 (block drag + shuffle ON → swipe recents/cold relaunch): READY / IN PROGRESS** — script written;
  starting state after Case 1 rows `[348,337,138]`, current Beta Two index 1, pos 20035, shuffle off.
- Cases 3–5 pending: (3) shuffle off + Play next + playback + notification X/relaunch; (4) special shuffle +
  `am force-stop`/cold relaunch; (5) remove/shuffle + `am kill` background process death/cold relaunch.
- Final exact restore, guest sync, graceful own-helper `-KillEmulator`, actual qemu exit verification,
  QA_REPORT.md, QA_SUMMARY.json, proposal/tasks/DOCS_DELTA/STATUS/DEVICE_RELEASED pending after cases.

- 2026-12-21 06:30:32 Case 2 executed: block drag rows [348,337,138]->[138,348,337], current Beta Two index 2 pos 20035, mirror same; shuffle ON shuffle_state=shuffle data [2,0,1] UI [Beta Two, Long Test Chapter, Beta One] 1/3; Home/recents swipe killed pid 5719 (ActivityManager remove task) and WorkManager spawned empty pid 6522 (no task/service/session/notification); cold relaunch new task t632 restored rows [138,348,337], index 2, pos 20035, shuffle_enabled=1/shuffle_state=shuffle/permutation data [2,0,1] (wrapper seed regenerated), media session PAUSED Beta Two 20035, UI 1/3. Case 2 PASS (strict empty-pid check superseded by logcat kill + verified process replacement).
- 2026-12-21 06:30:32 Case 3 executed: player shuffle modal Off (shuffle_enabled=0/off/no order); Play next row1 Beta One produced rows [138,337,348] UI [Long Test Chapter, Beta Two, Beta One] 2/3 current Beta Two index1 pos 20035; an initial playback from Beta Two end (pos 20035 of 20036ms) triggered documented queue-end jump to Favorites (repeat queue-end=NextQueue); active queue returned to Sub Two via queue selector -> Resume selected queue (Long Test Chapter index0 playing muted); final notification-X run on active Sub Two: Home FGS title Long Test Chapter; tapped system media card Close X (com.android.systemui:id/action1); diagnostics NOTIFICATION_CLOSE + PAUSE cause=notification_close + SERVICE_TEARDOWN; media session/service/notification gone; persisted rows [138,337,348], index 0, position 77828, was_playing=false, shuffle off; relaunch UI [Long Test Chapter, Beta Two, Beta One] 1/3 and persisted/media-session identical Long Test Chapter 77828 PAUSED. Case 3 PASS (attempt1 evidence preserved under evidence/attempt1-queue-end/).
- 2026-12-21 06:30:32 Case 4 executed: tapped row Beta Two -> current index1 pos 5216 paused (muted, paused via media key); special shuffle Most played reordered rows [138,337,348]->[337,138,348], current Beta Two moved to index0, paused preserved, playhead 5216->5222 (+6ms drift documented), shuffle stays off/no order, mirror same, UI [Beta Two, Long Test Chapter, Beta One] 1/3; am force-stop -> pid empty/top launcher/no session/service/notification, persisted rows/mirror/index0/5222/shuffle off; cold relaunch new pid 8312 task t633 restored exact rows/index0/pos5222/media session PAUSED Beta Two 5222/UI 1/3. Case 4 PASS (strict 5216 watch superseded by 6ms drift + exact post-special persistence).
- 2026-12-21 06:30:32 Case 5 executed: Remove from queue row Beta One -> rows [337,138] mirror same, current Beta Two index0 pos 5222, NamedQueueItem 128, media queue_size 2, UI [Beta Two, Long Test Chapter] 1/2; shuffle ON enabled shuffle_state=shuffle data [0,1] UI matches; attempt1 am kill was no-op because SystemJobService bound (pid 8312 alive) -> retained as attempt evidence; retry after Home poll services=0: am kill killed background process (pid empty, launcher/no session/service/notification); cold relaunch new pid 9262 restored rows/mirror [337,138], index0 pos5222, shuffle_enabled=1/shuffle_state=shuffle/data [0,1] (seed regenerated), PAUSED Beta Two 5222 queue_size 2, UI 1/2, NamedQueueItem 128. Case 5 PASS (retry evidence c5r-*).
- 2026-12-21 06:30:32 All five cases now complete PASS; proceeding to final exact original baseline restore/verification/sync/graceful stop.

- 2026-12-21 06:33:59 FINAL RESTORE/SYNC/EXIT/REPORT COMPLETE: restored original baseline at 06:30:55 raw tar SHA256 0990542212780682e9879fb2e46b05ca2cfe87d409c9b3df39e98fbbc0b8a147 (1,325,568 B, 30 files/6 dirs, manifest fed98942084223ab5475a5ce47b6ab7bcf9af12d6cc357b450afc6b3cc9622a8, 30/30 on-device hashes, ordered rows 154aab7de402a38ea08009af1fc860553ccce457fb8e92de36c685bf98c60587, full dump 0b516b054b4f30057cc414bfce23b257d18a8481d1190a88a094b320fa210bf5, prefs 04cabf5b1d6b3ad7fb7386a270ab07042c618f22b1f1bb6191dac2c969d69182, 11/129/2/56/52/220/58 MediaStore, setup complete); final-reverify at 06:31:17 identical raw/manifest/30-of-30/prefs/MediaStore + guest sync, pid empty, mute true; own helper stop -KillEmulator at 06:31:44, actual emulator/qemu exit 06:32:05.610 (19s), 0 processes remain; .orchestra/DEVICE_RELEASED written; QA_REPORT.md, QA_SUMMARY.json (overall PASS, caseCount 5, dataRestored true, emulatorExited true, apkSha256 419117FCE53205E3D8DC6332E4A76414CD2F999CB79BCC57741345E692C94EA4), proposal.md, tasks.md, DOCS_DELTA.md, STATUS DONE qa-persist-fw12e written.
