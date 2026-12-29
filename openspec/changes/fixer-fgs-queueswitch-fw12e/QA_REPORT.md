# QA_REPORT — fixer-fgs-queueswitch-fw12e (Case 1 retest)

Worker: `fixer-fgs-queueswitch-fw12e` (source fix + silent emulator measurement with sole
lease). Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\fixer-fgs-queueswitch-fw12e`.
Evidence root (retained, excluded from patch):
`runtime/verify/results/run12-fw12e/fixer-fgs-queueswitch-fw12e/` (`evidence/`, `tools/`,
`screenshots/`).

## Verdict

**Case 1 (background + screen off + `deviceidle force-idle` natural queue-end `NextQueue`
switch): PASS.**

Reproduced the exact failing scenario from `qa-playback-fw12e` (Rock queue -> Music queue item
48 "Long Test Chapter", which is in Favorites while "Rock Two" is not, so the favorite-state
change calls `refreshNotificationActions()` during the switch). On the fixed build the switch
completed while backgrounded/screen-off/force-idle with **no FGS denial and no service
teardown**: notification kept `FOREGROUND_SERVICE`, service stayed `isForeground=true`
`types=0x00000002`, uid stayed `4 (FOREGROUND_SERVICE)`, media session stayed `PLAYING` and the
process stayed alive **6m08s after the switch** (still alive at the 20:27 live check). Zero
`Background started FGS: Disallowed` / `ForegroundServiceStartNotAllowedException` /
`Stopping service due to app idle` lines in logcat; zero `FGS_START_DENIED` / `SERVICE_TEARDOWN`
lines in app diagnostics during the run.

## Environment / APK / NO SOUND

- Device: only AVD `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36 x86_64,
  540x1200 @ 210 dpi. Started with own copy of `mcp-emulator.ps1 start` (default GPU,
  `-no-audio`, no snapshot/wipe). Emulator stopped before DONE.
- Measurement APK built through the shared gate (`:app:assembleGithubDebug`):
  `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`,
  71,791,831 B, SHA256
  `c7df3cc75b57741310f5e1fc8e5448cbc9935cd629cd0e14545c00ab3003c224`; installed with
  `adb install -r` only over the QA final debug APK; device `base.apk` SHA256 identical
  (`evidence/measurement-apk.txt`, `install-measurement-apk.txt`,
  `device-apk-verification.txt`).
- NO SOUND: `cmd audio set-volume 3 0` + `cmd audio adj-mute 3` applied at first adb online,
  before playback, after install/launch, and before stop; final state stream 3 = 0,
  `STREAM_MUSIC Muted: true`, all streams match baseline `0=3,1=5,2=5,3=0,4=6,5=5`
  (`final-volumes-after-restore.txt`). PC audio, physical devices, main repo and user Music
  files were never modified; protected ids were never used.

## Data preservation (hard gate) — PASS

- Baseline captured while app was force-stopped, before installing the measurement APK:
  raw app-data tar `baseline-app-data.tar` 1,325,568 B SHA256
  `e7dba4903dca1583ff7c13105273f6c41b6133216dd56e66a185fc2f9d92c9ea`, 30 files / 6 dirs,
  tree manifest SHA256 `3685d0e85bf67193309273116335d1b6f80e9263cb0651ffc258aeff25d4fad8`
  (`baseline-capture-summary.txt`, `baseline-tree.txt`, `baseline-tree-manifest.txt`).
  (30 files vs QA's earlier 29: the emulator booted the app's `PlaybackService` once at
  20:12:16 and destroyed it at 20:12:18 with `playback_active=false`, writing the 274 B
  `files/playback_diagnostics.log` and touching one history row timestamp; logical counts are
  identical to QA's baseline.)
- Populated logical baseline: 18 tables; HistoryEntity=56, InclExclEntity=3, LyricsEntity=0,
  NamedQueueEntity=11, NamedQueueItemEntity=129, PlayCountEntity=52, PlayEventEntity=220,
  PlaylistEntity=2, QueueEntity=3, SongEntity=4, TrackPositionEntity=0, android_metadata=1,
  download_job=0, lyrics_status=0, room_master_table=1, song_appearance=0,
  song_playback_params=0, user_profile=0. DB raw SHA `0f9bb0f6...603e4`; ordered rows SHA
  `154aab7d...60587`; full dump SHA `0b516b05...10bf5`; prefs raw SHA
  `04cabf5b...69182` (204 keys, `setup_wizard_completed=true`, active queue
  `d33148b5-...3116`); MediaStore 58 audio rows normalized SHA `6398a633...40fbf`
  (`baseline-logical-summary.txt`, `baseline-prefs-summary.txt`,
  `baseline-mediastore-summary.txt`).
- Restored exact baseline tar with app force-stopped (`rm -rf shared_prefs databases files`,
  extract baseline tar, remove pushed tar, `adb shell sync`). Re-captured raw tar SHA256
  **identical** to baseline (`e7dba490...c9ea`, 1,325,568 B); tree manifest matches 30/30 files;
  logical counts, ordered rows, full dump and prefs raw SHA match; MediaStore 58 rows match;
  `/sdcard/Music` diff vs baseline is only `.thumbnails` directory mtime (20:21 vs 20:12,
  system-generated thumbnails); no user files changed
  (`final-restore-summary.txt`, `final-restored-tree-diff.txt`, `final-restored-*`).
- Final state: app pid empty, animation scales 1/1/1, `deviceidle` unforced
  (`mForceIdle=false`, `mState=ACTIVE`), standby bucket 10, screen awake/home, shell uid 2000
  (never rooted), stream 3 = 0 + muted (`final-settings-after-restore.txt`,
  `final-volumes-after-restore.txt`).
- Stop: own `stop-graceful.ps1 -Label final` called `mcp-emulator.ps1 stop -KillEmulator`; helper
  printed `Emulator stopped` at 20:27:04, emulator/qemu processes actually exited at 20:27:24
  (21 s), remaining processes none, `adb devices` empty, qcow2 last write 20:27:01
  (`stop-final-summary.txt`). No premature hard kill.

## Case 1 retest detail

Setup (silent, muted): launched app, Queue tab -> saved queue "Rock" -> tapped "Rock Two"
(active queue switched to `28e4db94-...8b3a`), opened Now Playing and tapped the seek bar to
126,249 ms (53.8 s remaining; duration 180,036 ms). Baseline prefs: `repeat_queue_end =
jump_to_next_queue`, `repeat_resume_next_queue=true`, `repeat_jump_to_first_queue=true`,
`notification_style=system`. Next queue in saved order is Music (`56e7cde9-...03a7`) at
resume index 48 = mediaId 138 "Long Test Chapter" (Favorites), old item mediaId 431 "Rock Two"
(not favorite) — the exact favorite-change refresh trigger.

- 20:18:35 HOME (`input keyevent 3`), 20:18:37 screen off (`input keyevent 26`),
  `dumpsys deviceidle force-idle` -> `mForceIdle=true mState=IDLE`, `am make-uid-idle
  com.ssilencce.debug`, `am set-standby-bucket ... restricted` (bucket readback stays 10 while
  FGS is active, same AVD limitation as QA). At 20:18:37: screen `Asleep`, force-idle `IDLE`,
  media `PLAYING Rock Two pos=133082 item=1`, notification
  `flags=ONLY_ALERT_ONCE|NO_CLEAR|FOREGROUND_SERVICE`, service `isForeground=true
  foregroundId=1 types=0x00000002`, uid `4 (FOREGROUND_SERVICE)`.
- 20:19:21.607 app diagnostics: `QUEUE_ENDED | cause=queue_end | visible=background |
  screen=off | ... | song_end=PlayNext queue_end=NextQueue`.
  Logcat platform session: `20:19:21.610 STOPPED(1)` (Media3 mapping of `STATE_ENDED`,
  `position=180042`) -> `20:19:21.728 BUFFERING(6)` (`active item id=48`, `position=8165`) ->
  `20:19:21.994 PLAYING(3)` (`position=8176`), metadata "Long Test Chapter".
- Sampling 20:18:50 -> 20:25:30 (29 samples; 5 s cadence for 90 s then 30 s; 60 s cadence
  after switch): every sample has notification flags containing `FOREGROUND_SERVICE`, service
  `isForeground=true types=0x00000002`, uid `4 (FOREGROUND_SERVICE)`, app pid 3897 alive,
  media `PLAYING` with position advancing 8,176 -> 374,436 ms (Long Test Chapter), deviceidle
  `mForceIdle=true mState=IDLE` (`case1-idle-samples.txt`, `case1-summary.txt`).
- Logcat denial/idle-stop lines: **0**; app diagnostics `FGS_START_DENIED`/`SERVICE_TEARDOWN`
  lines since the run: **0**; only `SERVICE_CREATED`, `PLAY`, `QUEUE_ENDED` (x2) and
  `*_ON_TRIM_MEMORY` entries (`case1-logcat.txt`, `case1-diagnostics-after-idle.txt`).
- Live check at ~20:27 before restore: pid 3897 still alive, `PLAYING Long Test Chapter
  pos=412409`, notification `flags=ONLY_ALERT_ONCE|NO_CLEAR|FOREGROUND_SERVICE`, service
  `isForeground=true types=0x00000002`, uid `4 (FOREGROUND_SERVICE)`, stream 3 = 0 + muted.
  This is 6m08s+ after the switch and ~8.5 min after HOME/screen-off.

## Limitations / honest notes

- Only the silent Android 16 AVD `ssilencce-mcp` was used; no POCO/HyperOS device check and no
  audible check. Standby bucket `restricted` did not stick while FGS was active (readback 10),
  same as QA; `deviceidle force-idle` (`IDLE`) and `make-uid-idle` were active for the switch.
- The emulator screen woke at 20:21:24 (~2 min after the switch) while `mForceIdle=true` /
  `mState=IDLE` remained; the switch itself happened while `Asleep` + force-idle and the
  service/notification stayed foreground and playing through 6m08s+ after the switch. This
  screen-wake behaviour is an AVD observation, not an app event (no app wake lock or activity
  launch).
- Classic/Big notification style progress ticks (the other caller of the fixed
  `refreshNotificationActions()` path) and Cast handback were verified by code audit and the
  shared guarded path, not separately on-device (no Cast receiver on this AVD).
- Crossfade was audited by source (main-player `seekTo`, playWhenReady kept, separate secondary
  player not exposed to the session); not separately measured on device.
- Lint/compile/format were run through the shared gate; no tests were added (project rule).
