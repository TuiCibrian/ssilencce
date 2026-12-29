# QA_REPORT — qa-playback-fw12e (RUN 12 fw12e final QA, fresh session)

QA-only session; no source edits or fixes. Worktree:
`C:\Users\geode\Documents\Repos\ssilencce-wt\qa-playback-fw12e`.
Evidence root: `runtime/verify/results/run12-fw12e/qa-playback-fw12e/` (`evidence/`,
`screenshots/`, `tools/`, `fixture/`).

## Verdict

| Case | Status | Short result |
|---|---|---|
| 1. Background + screen off >=10 min, `deviceidle force-idle`, `make-uid-idle`, standby bucket restricted: playback continues, notification/FGS stays, no unexpected pause | **FAIL** | FGS was denied on a natural queue-end `NextQueue` switch at 19:17:31 (background, screen off, deep idle); notification lost `FOREGROUND_SERVICE`, uid fell from `4 (FOREGROUND_SERVICE)` to `10 (SERVICE)`, and Android stopped the service due to app idle at 19:18:38 (`SERVICE_TEARDOWN cause=service_destroyed playback_active=true`). Playback stopped **4m12s after screen off** and stayed dead through the 10m30s window; media session, service and notification disappeared. No `PAUSE` entry (service was destroyed). |
| 2. Transient audio focus pauses and RESUMES; ducking only lowers volume | **PASS** | Helper requester transient focus: state `PAUSED` at frozen position, diagnostics `AUDIO_FOCUS_LOSS_TRANSIENT` + `PAUSE cause=audio_focus_loss_transient`; release: `AUDIO_FOCUS_GAIN resume=true` + `PLAY`, position advanced 3,120 ms in 2 s. Duck: state stayed `PLAYING` and advanced 3,030 ms; AudioService log ducked the app AudioTrack via `VolumeShaper [1.0, 0.2]` and undid on release, no `PAUSE`. (Android 16 emulator did not deliver `-3` to the app listener, so no app-level can-duck diagnostic line; see limitations.) Extra permanent-loss probe: paused and stayed paused after release, as expected. |
| 3. Spurious becoming-noisy / speaker route flap ignored; real active-output loss if simulable | **PASS** (with documented AVD limitation) | Two becoming-noisy broadcasts, a headset-unplug route flap and a valid Bluetooth A2DP disconnect broadcast with built-in speaker active all left state `PLAYING` and produced `OUTPUT_DISCONNECT_IGNORED` entries (active/previous `BuiltinSpeaker`); no `PAUSE`. Real active-output loss is not simulable on this AVD (no audio route/device command; output devices only `speaker(2)`), documented as POCO user check (brief says "if simulable"). |
| 4. `am kill` while playing in background then restart: `PROCESS_RESTARTED`, recovery respects playback intent | **PASS** (abrupt-death method documented) | `am kill` does not kill a foreground-service process (pid stayed 6788); used temporary root `kill -9` for an exact abrupt background process death. Playing: next launch logged `PROCESS_RESTARTED cause=previous_process_ended` + `SESSION_RECOVERY cause=opt_in_resume items=53` + `PLAY`, state `PLAYING` and advancing (2,997 ms/2 s). Deliberately paused: session marker deleted, `was_playing=false`; kill/restart restored `PAUSED`, position stable, no `PROCESS_RESTARTED`/`SESSION_RECOVERY`. |
| 5. Settings > Advanced > Playback diagnostics entries + Copy/Share/Clear + bounded size | **PASS** | Dialog lists timestamp/event/cause/visible/screen/output lines. Copy snackbar and clipboard exact (`8443` chars, `53` lines, SHA256 `bf3e5d6c...` = file minus trailing LF). Share opened `com.android.intentresolver/.ChooserActivityLauncher` with full text preview and targets. Clear emptied log (0 bytes) and preserved active session marker (47 B). 215 injected events left exactly 200 lines, max line length 175 (limit 400), newest 200 retained; UI rendered 200 lines. |

**Overall: FAIL** (Case 1 defect; other four cases pass, with the honest AVD limitations below).
No source fixes were made. A separate fixer should address Case 1 and retest; see
`DOCS_DELTA.md` for root-cause notes.

## Environment / APK / NO SOUND

- Manifest: `C:/Users/geode/Documents/Repos/ssilencce-orchestra/qa-artifacts/fw12e/apks.json`
  (BaselineTree `5e589e39bcf419a38132f15f02a5143969e9599b`, SourceTree
  `2d172cabd066fea672b474d04690eac226ab0cd7`).
- Final **DebugApk**: `qa-artifacts/fw12e/ssilencce-fw12e-github-debug.apk`, 137,545,664 B,
  local SHA256 `3b117337cf3404f17cfcfd092a69b89aef223cc5284435effdbd106fbe9761bd` = manifest
  `3B117337CF3404F17CFCFD092A69B89AEF223CC5284435EFFDBD106FBE9761BD`. Verified with
  `adb install -r` only; installed `base.apk` SHA256 identical
  (`evidence/apk-verification.txt`, `install-debug.txt`, `device-sha256-debug.txt`,
  `postinstall-package.txt`). Package `com.ssilencce.debug`, `1.4.0-beta.3.debug`,
  versionCode 1400103; `firstInstallTime=2026-11-25 16:22:38`, `lastUpdateTime=2026-12-20 19:11:40`.
  Preinstall base.apk (old build, SHA256 `22a2c3ea...`) was replaced only after baseline capture.
- Device: only AVD `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36 x86_64,
  540x1200 @ 210 dpi (`device-identity.txt`, `avd-name.txt`). Started with own copy
  `tools/mcp-emulator.ps1 start` (default GPU, `-no-audio`, no snapshot/wipe/read-only).
  Temporarily `adb root` was used for protected broadcasts (Case 3) and abrupt `kill -9`
  (Case 4); `adb unroot` restored shell uid 2000 before stop (`final-restore-summary.txt`).
  Direct adb was used for control; MCP server was left running only as started by the helper.
- NO SOUND: `cmd audio set-volume 3 0` + `cmd audio adj-mute 3` applied at first adb online,
  before playback, after relaunch and before stop; verified `STREAM_MUSIC Muted: true`,
  stream 3 = 0 (`audio-mute-*.txt`, `final-volumes-after-restore.txt`). All stream volumes match
  baseline `0=3,1=5,2=5,3=0,4=6,5=5`. PC audio, physical devices, main repo and user Music files
  were never modified. Protected ids `___5em4BNjg` / `H5eOMgssfbU` were never used.
- Note: emulator clock shown in screenshots is 12h ahead of host time; evidence uses host times.

## Data preservation (hard gate) — PASS

Captured while app was force-stopped (`pidof` empty), **before** installing the final APK:

- Raw app-data tar `baseline-app-data.tar`: 1,287,168 B SHA256
  `9f2ee26d514209903614f44dae3aa652858a99577e626b5fbbd175bb1160e0fb`; 29 files / 6 dirs;
  normalized manifest SHA256 `6d597d64c7a214265aea45093110d2cade3d9a55630ea7346c20b10f06a7aa81`
  (`baseline-capture-summary.txt`, `baseline-tree.txt`, `baseline-tree-manifest.txt`).
- Raw DB/WAL/SHM hashes: `music_database.db` `0f9bb0f60f658c165f47d0a9e15f10bbc7d7fe75c207a5288f260a26b08603e4`,
  `-wal` `5c1cba63ecff79075c90fe2789bf8e184166cc1bd9b18bd043a5270eb524e520`,
  `-shm` `9a631bf6d12065094086e14e5cc91e120d44695ed61eeb4ba0b7f5d06c9d3343`.
- Populated logical baseline: 18 tables; HistoryEntity=56, InclExclEntity=3, LyricsEntity=0,
  NamedQueueEntity=11, NamedQueueItemEntity=129, PlayCountEntity=52, PlayEventEntity=220,
  PlaylistEntity=2, QueueEntity=3, SongEntity=4, TrackPositionEntity=0, android_metadata=1,
  download_job=0, lyrics_status=0, room_master_table=1, song_appearance=0,
  song_playback_params=0, user_profile=0. Ordered rows 45,238 B SHA256
  `dc82292de792b757e9068bf2d90b9da957d4b0bdcea508a1f244fe9a520e38b6`; full dump 63,103 B
  SHA256 `6a1fa0d943a789be0d3230866be44125c2324b8cd886175116a41cd59b068158`
  (`baseline-logical-summary.txt`, `baseline-full-dump.sql`, `baseline-ordered-rows.txt`).
- Preferences `shared_prefs/com.ssilencce.debug_preferences.xml`: 14,729 B SHA256
  `04cabf5b1d6b3ad7fb7386a270ab07042c618f22b1f1bb6191dac2c969d69182`, 204 keys,
  `setup_wizard_completed=true`, active queue `d33148b5-3fd8-4745-b7eb-9e60f7aa3116`.
  Zero-volume/mute policy values recorded: **`pause_on_zero_volume=false`,
  `prevent_playback_when_muted=false`**; audio focus `audio_focus_mode=Normal`,
  `ignore_audio_focus=false`, `session_recovery=false`, `pause_on_disconnect=true`,
  `pause_on_bluetooth_disconnect=true` (`baseline-prefs-summary.txt`).
- External: MediaStore audio rows = 58, normalized SHA256
  `6398a6337b73cd0f2eab1b815d2bf4aa2ff17bb87cc4eba96c5f4cd54c240fbf`; `/sdcard/Music`
  listing; global/secure/system settings; deviceidle, power, appops, audio dumps captured
  (`baseline-*`). Post-install capture was byte-identical to baseline tar SHA (app data
  untouched by `install -r`).

Restoration and verification (`final-restore-summary.txt`, `final-settings-after-restore.txt`,
`final2-app-data.tar`, `stop-final2-summary.txt`):

- Restored exact baseline tar with app force-stopped (`rm -rf shared_prefs databases files`,
  extract baseline tar, remove pushed tar); helper package uninstalled; own temp files removed.
- Raw restored tar SHA256 exactly `9f2ee26d...60e0fb` (byte count 1,287,168 = baseline);
  normalized tree manifest matches 29/29 files; final capture after unroot/sync still exact
  (`final2-app-data.tar` SHA256 = baseline). Logical checks on restored bytes: table counts
  match, ordered rows SHA `dc82292d...38b6` match, full dump SHA `6a1fa0d9...8158` match,
  prefs raw SHA `04cabf5b...9182` match. MediaStore 58 rows match baseline.
- `/sdcard/Music` listing: all user files and directories identical; only `.thumbnails`
  directory mtime changed (2026-12-20 15:38 → 19:39, system-generated thumbnails). No QA
  fixtures were added under Music.
- Settings/state: animation scales restored to baseline `1/1/1`; deviceidle unforced
  (`mState=ACTIVE`, `mForceIdle=false`), bucket active 10, screen awake/home; global settings
  diff vs baseline only system `Phenotype_boot_count` 121→122; secure/system diffs empty.
  App pid empty; helper package absent; shell uid restored to 2000 via `adb unroot`.
  `adb shell sync` exit 0. Final audio stream 3 = 0, `Muted: true`.
- Stop: first `stop -KillEmulator` attempt at 19:40:15 exited 1 before killing because `adb
  unroot` had removed the `tcp:8080` forward (`stop-final-log.txt`); recreated forward and
  reran own helper `stop-graceful.ps1 -Label final2`: helper printed `Emulator stopped`,
  emulator/qemu processes actually exited after **21 s** at 2026-12-20 19:42:01, remaining
  processes none, `adb devices` empty, qcow2 last write 19:41:27 (7,309,688,832 B)
  (`stop-final2-summary.txt`). No premature hard kill.

## Case 1 — FAIL (background/deep-idle playback interrupted by queue-end NextQueue switch)

Evidence: `case1-*`, `case1-idle-samples.txt`, `case1-samples-summary.txt`,
`case1-diagnostics-after-idle.txt`, `case1-logcat-fgs-denial-start.txt`,
`case1-logcat-191731-191838.txt`, `case1-logcat-around.png.txt`,
`case1-state-after-idle.txt`, screenshots `case1-01-background.png`,
`after-case1-wake-app.png`.

Setup:
- 19:13:51.979 playback started in foreground from the 53-item Shuffle-all queue; at 19:14:20
  HOME backgrounded the app: media session `PLAYING`, position advancing, notification id=1
  flags `ONLY_ALERT_ONCE|NO_CLEAR|FOREGROUND_SERVICE`, `PlaybackService` `isForeground=true
  foregroundId=1 types=0x00000002` (`case1-background-*.txt`).
- Screen off (`mWakefulness=Asleep`), `dumpsys deviceidle force-idle` → `mForceIdle=true
  mState=IDLE`, `am make-uid-idle com.ssilencce.debug` accepted; `am set-standby-bucket
  com.ssilencce.debug restricted` returned rc 0 but readback stayed `10` (ACTIVE; usagestats
  `bucket=10 reason=f`) because the app was actively playing in foreground service state
  (`case1-standby-bucket.txt`, `case1-force-idle.txt`, `case1-make-uid-idle.txt`). The
  restriction would not stick on Android 16 while FGS was active; documented limitation.
- Sampling script waited 631 s with screen off/forced idle (19:16:07 → 19:26:38, 12 samples,
  60 s cadence). Screen-off window ≈ 19:14:26 → 19:26:37 (12m11s total).

Observed sequence (diagnostics + logcat + samples):
1. 19:16:07 and 19:17:08 samples: `PLAYING` `Rock Two` queue=2, notification
   `...|FOREGROUND_SERVICE`, uid `4 (FOREGROUND_SERVICE)`, `Asleep`, `IDLE`, bucket 10.
2. **19:17:31.541 `QUEUE_ENDED | cause=queue_end | ... song_end=PlayNext queue_end=NextQueue`**
   while background/screen off. The saved queue ended naturally and the `NextQueue` chain
   switched to the next queue (`Long Test Chapter`, queue 53; `PLAY` was not re-emitted because
   playWhenReady stayed true across `switchNamedQueue`).
3. **19:17:31.882/.887/.902 `FGS_START_DENIED`** (`media_session_service_listener`,
   `foreground_promotion`, `media_session_service_listener`) with
   `ForegroundServiceStartNotAllowedException: Service.startForeground() not allowed due to
   mAllowStartForeground false: service com.ssilencce.debug/com.ssilencce.playback.PlaybackService`.
   Logcat shows Media3 `MediaNotificationManager.updateNotificationInternal` calling
   `ContextCompat.startForegroundService` from background after the player briefly reported
   `STOPPED(1)`/`BUFFERING(6)`; AM logged `Background started FGS: Disallowed ... uidState:
   SVC ... code:DENIED`. The service fallback posted a resumable notification without FGS.
4. 19:18:08 sample: still `PLAYING` `Long Test Chapter` queue=53 at position 383,168 ms, but
   notification flags now only `ONLY_ALERT_ONCE|NO_CLEAR` (**no `FOREGROUND_SERVICE`**), uid
   state `10 (SERVICE)`, service `infoAllowStartForeground ... code:DENIED`.
5. **19:18:38.599** ActivityManager log: `Stopping service due to app idle: u0a219 -6m38s183ms
   com.ssilencce.debug/com.ssilencce.playback.PlaybackService`.
   **19:18:38.601 `SERVICE_TEARDOWN | cause=service_destroyed | visible=background |
   screen=off | output=BuiltinSpeaker | playback_active=true`**; MediaSession released,
   `Sessions Stack - have 0 sessions`; notification removed.
6. Samples 3–11 (19:19:09 → 19:26:37): no media session, no notification, no service, uid
   `15 (LAST_ACTIVITY)`; playback stayed stopped for the rest of the 10-minute window.
7. On next launch, the one-time dialog **"Playback stopped in the background"** appeared
   (`screenshots/after-case1-wake-app.png`), with buttons `Not now` / `Open battery guide`;
   dismissed with `Not now` (`after-dismiss-battery-prompt.png`). This corroborates the
   background death detection path.

Assessment against the brief: playback did **not** continue for 10 minutes (stopped 4m12s
after screen off), notification/FGS did **not** stay (lost FGS at 19:17:31, then removed at
19:18:38), though diagnostics did record the denial/teardown instead of a fake pause. This is
a **FAIL** for Case 1 and the likely fixer target (automatic `NextQueue` queue switch during
background/deep idle drops foreground state; Media3 then cannot re-promote; Android stops the
idle background service). The earlier `FGS_START_DENIED`/non-persistent fallback was observed
for an app-idle service during a queue switch, not for the initial HOME transition (initial FGS
promotion succeeded).

Zero-volume/mute policy checks (no PC/emulator volume increase; stream 3 stayed 0 + muted):
- Baseline: `pause_on_zero_volume=false`, `prevent_playback_when_muted=false`, so playback
  above was allowed while muted.
- `prevent_playback_when_muted=true`: play attempt while muted stayed `PAUSED`; diagnostics
  `PLAY_BLOCKED_MUTED | cause=prevent_playback_when_muted | visible=content_visible |
  screen=on | output=BuiltinSpeaker` (`mute-policy-A-diag.txt`, screenshot
  `mute-policy-A-blocked.png`).
- `pause_on_zero_volume=true` (screen on): `PLAY` then ~0.47 s later
  `MUTE_POLICY_PAUSE | cause=pause_on_zero_volume | ... | screen=on` and `PAUSE |
  cause=pause_on_zero_volume`; state `PAUSED` (`mute-policy-B2-diag.txt`, screenshot
  `mute-policy-B2-paused.png`). A screen-off attempt tore down the paused bound service on
  screen off (`SERVICE_TEARDOWN cause=service_destroyed playback_active=false`) before the play
  key could be delivered, so the two-confirmation screen-off path and resume-on-unmute remain
  POCO user checks (`mute-policy-B-diag.txt`).

## Case 2 — PASS (transient focus pause/resume; ducking only lowers volume)

Evidence: `case2-*`, screenshots none required; helper fixture
`fixture/qa-focus-helper.apk` (own QA helper package
`com.ssilencce.qa.focushelper`, SHA256
`d53b5fd2f8d1a7cfe10e6135af2c7de8c32f88c7bd44e503d8b0ae009036df25`; requests audio focus
only, plays no audio; installed temporarily and removed by restore). Helper logcat
`case2-helper-logcat-all.txt` shows `request op=transient result=1`, `op=duck result=1`,
`op=gain result=1`, `release had=true`.

- Baseline playing: `PLAYING Long Test Chapter` queue=53, position 428,786 → 431,787 in 3 s.
- **Transient**: helper foreground requested `AUDIOFOCUS_GAIN_TRANSIENT`; app state `PAUSED`
  at position 434,080 and stable over 2 s (`434080 → 434080`); diagnostics
  `AUDIO_FOCUS_LOSS_TRANSIENT | cause=transient_focus_loss | ... mode=Normal
  playWhenReady=true`, `PAUSE | cause=audio_focus_loss_transient | ... reason=user_request
  transient_focus=true`. Release broadcast/activity `abandonAudioFocusRequest`: diagnostics
  `AUDIO_FOCUS_GAIN | cause=focus_gain | ... mode=Normal resume=true`, `PLAY |
  cause=play_when_ready | reason=user_request`; state `PLAYING`, position 434,087 → 437,207
  delta 3,120 ms over 2 s. PASS.
- **Ducking**: helper foreground requested `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`; focus stack
  showed app loss `LOSS_TRANSIENT_CAN_DUCK` and helper top `GAIN_TRANSIENT_MAY_DUCK`
  (`case2-duck-focus-stack.txt`); app state stayed `PLAYING`, position 440,211 → 443,241
  delta 3,030 ms; no `PAUSE`. AudioService logcat 19:27:49.599:
  `AS.PlaybackActivityMon: ducking player piid:143 ... VolumeShaper.Configuration{... mVolumes[]
  = [1.0, 0.2]} ...`; release logged `unducking piid:143`; state stayed `PLAYING` at 446,248.
  On this Android 16 emulator `MediaFocusControl` did not invoke the app's
  `onAudioFocusChange(-3)` (focus stack `notified: false`; no app `AUDIO_FOCUS_LOSS_TRANSIENT_CAN_DUCK`
  line) — it ducked the existing AudioTrack directly. The brief requirement "ducking only
  lowers volume" is verified at the system AudioTrack/VolumeShaper level; audible check and
  app-side diagnostic on POCO remain user checks. PASS.
- Extra permanent-loss probe: helper `op gain` granted; diagnostics `AUDIO_FOCUS_LOSS |
  cause=permanent_focus_loss` + `PAUSE | cause=audio_focus_loss | ... transient_focus=false`;
  release left app `PAUSED` at position 449,117 (no auto-resume); media key 126 resumed
  `PLAYING` at 452,248.

## Case 3 — PASS (spurious becoming-noisy / speaker route flaps ignored; real loss not simulable)

Evidence: `case3-*`, `case3-root-stdout.txt`, `case3-diag-after-becoming-noisy1.txt`,
`case3-diag-after-becoming-noisy2.txt`, `case3-diag-after-headset-flap.txt`,
`case3-diag-after-bluetooth-flap.txt`, `case3-cmd-audio-full.txt`,
`case3-adb-emu-help.txt`, `case3-audio-output-devices.txt`.

- Protected broadcasts are rejected from shell uid 2000 (`SecurityException ... not allowed to
  send broadcast ... from uid=2000`, `case3-broadcast-nopkg.txt` and initial `case3-result.txt`);
  `adb root` (uid 0) was used temporarily, then `adb unroot` restored shell at cleanup.
- Two `android.media.AUDIO_BECOMING_NOISY` broadcasts (19:29:51, 19:29:55) with
  `BuiltinSpeaker` active: state stayed `PLAYING` and advanced (555,903 → 558,920, delta
  3,017 ms; 561,924); diagnostics each recorded `BECOMING_NOISY | cause=system_broadcast |
  visible=background | screen=on | output=BuiltinSpeaker | active=BuiltinSpeaker
  previous=BuiltinSpeaker`, `OUTPUT_DISCONNECT_EVENT | cause=becoming_noisy`, and ~300 ms later
  `OUTPUT_DISCONNECT_IGNORED | cause=becoming_noisy | ... active=BuiltinSpeaker
  previous=BuiltinSpeaker`. No `PAUSE`, no state change.
- Spurious `ACTION_HEADSET_PLUG state=0` unplug flap (19:29:57.664): `OUTPUT_DISCONNECT_EVENT |
  cause=headset` then `OUTPUT_DISCONNECT_IGNORED | cause=headset | ... active=BuiltinSpeaker
  previous=BuiltinSpeaker`; state `PLAYING`; MediaSession position sample at 19:30:00/02
  repeated (session updates position ~3 s cadence), next sample 19:30:04 was 567,950
  (continued advancing), no `PAUSE`.
- Valid single Bluetooth A2DP disconnect broadcast (state=0, previous=2, 19:30:01.979):
  `OUTPUT_DISCONNECT_EVENT | cause=bluetooth`, after 900 ms grace
  `OUTPUT_DISCONNECT_IGNORED | cause=bluetooth | ... active=BuiltinSpeaker
  previous=BuiltinSpeaker`; state `PLAYING`.
- Real active-output loss: not simulable on `ssilencce-mcp`. `cmd audio` only exposes
  volume/format/sound-dose/ringer/hardening commands (no route/device connect); emulator console
  commands have no audio route injection; `dumpsys audio` shows only `speaker(2)` output. Brief
  marks this "(if simulable)"; carried as POCO user check (wired/BT active output physically
  disconnected while playing should pause without grace denial and record
  `OUTPUT_DISCONNECTED`).

## Case 4 — PASS (abrupt background death restart, playback intent respected)

Evidence: `case4b-*` (`case4b-result.txt`, `case4b-diag-*.txt`, `case4b-session-*`,
`case4b-stdout.txt`), `case4-pref-edit-proof.txt`, screenshots not needed.
Initial attempt evidence (`case4-*`) is retained: `am kill com.ssilencce.debug` on the
foreground-service process did **not** kill it (pid 6788 stayed; command output empty) because
`am kill` only kills background processes. A temporary root `kill -9 <pid>` (exact abrupt
process death, no `onDestroy`/teardown) was used instead; this is documented as method
substitution and the lease/dev environment was restored (unroot, helper removed, baseline
restored).

- Setup: `session_recovery=true` set while app stopped via pulled/edited/pushed XML, verified
  in `case4-pref-edit-proof.txt` (test-only mutation; baseline restored later). App stopped
  while paused had no session marker, so launch did not log a spurious `PROCESS_RESTARTED`.
- Launch → key 126: `PLAYING Long Test Chapter` queue=53, position 621,616 → 624,633 after 3 s.
  HOME background: notification `ONLY_ALERT_ONCE|NO_CLEAR|FOREGROUND_SERVICE` title
  `Long Test Chapter`; service `isForeground=true types=0x00000002`; active session marker
  `1797823958420|background|on|BuiltinSpeaker`; `playback_state.xml was_playing=true`.
- Abrupt kill at 19:32:43 (root `kill -9 7163`): pid gone; media session stack 0 sessions;
  session marker file survived exactly `1797823958420|background|on|BuiltinSpeaker`.
- Relaunch via MainActivity at 19:32:47 (new pid 7309). New diagnostics lines:
  `19:32:43.801 PROCESS_RESTARTED | cause=previous_process_ended | visible=background |
  screen=on | output=BuiltinSpeaker | previous: visible=background screen=on
  output=BuiltinSpeaker at=1797823958420`,
  `19:32:44.600 SERVICE_CREATED | visible=background ...`,
  `19:32:45.056 SESSION_RECOVERY | cause=opt_in_resume | ... items=53`,
  `19:32:45.091 PLAY | cause=play_when_ready | reason=user_request`.
  State `PLAYING`, position 626,108 → 629,105 in 2 s (delta 2,997 ms); session marker
  re-created (`1797823966660|content_visible|on|BuiltinSpeaker`); `was_playing=true`.
- Paused-intent control: HOME + key 127 pause logged
  `PAUSE | cause=media_button(KEYCODE_MEDIA_PAUSE,device=-1) | ... reason=user_request
  transient_focus=false`; session marker deleted; `was_playing=false`. Root `kill -9 7309`
  while background; relaunch: only `SERVICE_CREATED` in delta (no `PROCESS_RESTARTED`, no
  `SESSION_RECOVERY`), state `PAUSED` position 632,246 stable over 2 s (delta 0). PASS.

## Case 5 — PASS (Playback diagnostics UI, Copy/Share/Clear, bounded size)

Evidence: `case5-*`, UI XML dumps `case5-06-diagnostics-open.xml`,
`case5-10-share-chooser.xml`, `case5-12-after-clear.xml`, `case5-14-dialog-bounded.xml`,
`case5-15c.xml`, screenshots `case5-06-diagnostics-open.png`,
`case5-07-after-copy.png`, `case5-10-share-chooser.png`,
`case5-12-after-clear.png`, `case5-15c-after-clear-active.png`.

- Navigation: Home drawer (hamburger) → scrolled drawer `Settings` →
  `Settings` list scrolled → `Advanced` → `Playback diagnostics`. Dialog title/buttons/entries
  dumped in `case5-06-diagnostics-open.xml`; screenshot shows title `Playback diagnostics`,
  `Copy`, `Share`, `Clear`, `Close`, and monospace scrollable entries with fields:
  timestamp (`yyyy-MM-dd HH:mm:ss.SSS`) `|` event `| cause=... | visible=... | screen=... |
  output=... | detail`. Entries included `SERVICE_CREATED`, `PLAY`, `QUEUE_ENDED`,
  `FGS_START_DENIED`, `SERVICE_TEARDOWN`, `AUDIO_FOCUS_*`, `PAUSE`, `BECOMING_NOISY`,
  `OUTPUT_DISCONNECT_*`, `PROCESS_RESTARTED`, `SESSION_RECOVERY`, `APP_ON_TRIM_MEMORY`.
- **Copy**: tap Copy → snackbar `Playback diagnostics copied.` (`case5-07-after-copy.png`).
  Clipboard verified with the QA helper `op clip` reading the clipboard after window focus:
  `clipboard chars=8443 lines=53 sha256=bf3e5d6c53e8f797bfa447f46720e1fe3f1837df909669d609a8534f1636e7a9`
  (`case5-helper-clipboard-log.txt`, `case5-copy-clipboard-verify2.txt`), exactly the expected
  in-memory ring text (log file 8,444 B minus trailing LF: 8,443 chars, 53 lines, same SHA256,
  same first/last lines; `case5-expected-clipboard.txt`). (First helper version read before
  window focus and logged `clipboard EMPTY` because of its translucent/no-focus start; helper
  was rebuilt to read on window focus with an opaque theme; second read matched exactly.)
- **Share**: tap Share opens system resolver
  `topResumedActivity=com.android.intentresolver/.ChooserActivityLauncher`; UI dump shows
  `Sharing text`, the complete diagnostics text preview (first lines shown), and targets
  `Quick Share`, `ssilencce (Debug)`, `Downloads`, `Android Remote Control MCP`,
  `Android Accessibility Suite`, `Read aloud`, `Chrome` (`case5-10-share-chooser.png`); Back
  returned to the diagnostics dialog.
- **Clear**: tap Clear → snackbar `Playback diagnostics cleared.`, dialog shows
  `No playback events recorded yet.` and disabled Copy/Share/Clear; log file size 0 bytes
  (`case5-12-after-clear.png`, `case5-after-clear-file-size.txt`, `case5-after-clear-files.txt`).
  Reopened dialog while playback was active (`PLAYING`, session marker file 47 B
  `1797824232102|content_visible|on|BuiltinSpeaker`), tapped Clear again: log became 0 bytes
  while session marker file **remained** 47 B (`case5-after-clear-active.txt`,
  `case5-15c-after-clear-active.png`) — clears ring only, preserves active session.
- **Bounded size**: after Clear, injected 215 `AUDIO_BECOMING_NOISY` broadcasts (root uid 0,
  19:36:47→19:36:54) while app active; pulled log `case5-bounded-diagnostics.log` = 35,200 B,
  exactly **200** lines, max line length **175** (source limit `MAX_ENTRIES=200`,
  `MAX_LINE_LENGTH=400`), first retained line `19:36:47.704 BECOMING_NOISY`, last
  `19:36:54.004 BECOMING_NOISY` (oldest evicted; `case5-bounded-summary.txt`). Reopened UI
  dialog text node had exactly 200 lines; first line `19:36:47.735 BECOMING_NOISY`, last
  `19:37:12.095 PLAY` (`case5-14-dialog-bounded.xml`).

## Limitations / honest notes

- Only `ssilencce-mcp` Android 16 AVD was available; no POCO/HyperOS device checks were
  possible and none are claimed as executed. Real HyperOS battery/background policies,
  wired/BT output disconnects and audible ducking remain POCO user checks.
- Standby bucket: `am set-standby-bucket ... restricted` did not stick (readback 10 active,
  reason `f`) while FGS was playing; test still used `deviceidle force-idle` (`IDLE`),
  `make-uid-idle`, screen off and background playback as described. Case 1 failed under those
  conditions regardless.
- Android 16 MediaFocusControl ducked via `VolumeShaper` without notifying the app listener
  (`notified: false`); the app's `AUDIO_FOCUS_LOSS_TRANSIENT_CAN_DUCK` diagnostic is therefore
  not present for the duck sub-check on this emulator, though playback stayed `PLAYING` and
  AudioTrack volume shaping was directly observed.
- `am kill` cannot kill a foreground-service process; Case 4 used root `kill -9` for an exact
  abrupt process death. `am kill` attempt evidence is retained.
- `ACTION_AUDIO_BECOMING_NOISY` and `HEADSET_PLUG` are protected broadcasts; shell uid 2000 is
  denied. Used temporary `adb root` for Case 3 injection and Case 4 SIGKILL, then `adb unroot`.
- Real active-output disconnection (wired/BT) is not simulable on this AVD; carried as POCO
  user check per brief's "if simulable".
- Zero-volume/mute policy: baseline both policies off; policy side verified while muted
  without unmuting PC/emulator (`PLAY_BLOCKED_MUTED`, `MUTE_POLICY_PAUSE`/`PAUSE` screen-on).
  The screen-off two-confirmation path and resume-on-volume-rise were not exercised (paused
  bound service torn down on screen off; unmuting prohibited); POCO user check.
- `/sdcard/Music/.thumbnails` directory mtime changed by system thumbnail generation; all
  user files and MediaStore rows unchanged. First stop attempt hit a missing MCP adb forward
  after `unroot`; recreated forward and graceful stop succeeded with actual qemu exit after 21 s.
- Battery prompt ("Playback stopped in the background") was observed once after Case 1's
  background service death; it was dismissed with `Not now` and baseline prefs restored.

## User checks on POCO

1. **Case 1 retest after fixer**: background playback with screen off/deep idle through a
   natural queue end (`Repeat queue end = Next queue`) and on HyperOS battery-restricted/doze
   conditions; confirm notification keeps `FOREGROUND_SERVICE`, service stays foreground and
   playback continues >=10–15 min; export diagnostics if `FGS_START_DENIED`/`SERVICE_TEARDOWN`
   appears. Also verify whether HyperOS honors restricted standby bucket while FGS is active
   (emulator pinned bucket 10).
2. Audible ducking on POCO: start a navigation/voice prompt or second player that requests
   `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`; confirm music lowers volume, keeps playing, and
   restores; check whether diagnostics records `AUDIO_FOCUS_LOSS_TRANSIENT_CAN_DUCK` on HyperOS.
3. Real wired and Bluetooth active-output loss on POCO: unplug/disconnect the active output
   while playing; confirm pause after grace with `OUTPUT_DISCONNECTED` + `PAUSE` cause
   `becoming_noisy`/`output_disconnect_*`; confirm unrelated BT unplug/speaker route flaps are
   ignored.
4. Actual HyperOS process kill while playing in background (low-memory kill / system reclaim)
   then relaunch; verify `PROCESS_RESTARTED`, `SESSION_RECOVERY`, playback resumes for active
   intent and stays paused after deliberate pause.
5. Zero-volume/mute policy on POCO with real volume changes: enable `Pause on zero volume`,
   screen off, volume to zero (no sound needed if hardware muted externally), confirm two
   confirmations then `MUTE_POLICY_PAUSE`; raise volume and confirm `MUTE_POLICY_RESUME`.
   Confirm "Don't start playback when muted" blocks with `PLAY_BLOCKED_MUTED`.
6. Visual/feel check of Settings > Advanced > Playback diagnostics modal on POCO (scroll of
   up to 200 monospace lines, snackbar placement, share sheet) and one-time battery prompt
   wording/layout.

## Evidence index (`runtime/verify/results/run12-fw12e/qa-playback-fw12e/`)

- Setup/APK/baseline/restore/stop: `evidence/apk-verification.txt`, `install-debug.txt`,
  `device-sha256-debug.txt`, `baseline-*`, `postinstall-*`, `final-*`, `final2-app-data.tar`,
  `stop-final2-*`, `audio-mute-*`, `device-identity.txt`, `avd-name.txt`.
- Case 1: `evidence/case1-*` (incl. `case1-idle-samples.txt`, `case1-samples-summary.txt`,
  `case1-diagnostics-after-idle.txt`, `case1-logcat-*`, `case1-state-after-idle.txt`,
  `case1-background-*`), screenshots `case1-01-background.png`, `after-case1-wake-app.png`,
  `after-dismiss-battery-prompt.png`, mute-policy `mute-policy-*`.
- Case 2: `evidence/case2-*`; fixture `fixture/qa-focus-helper.apk`.
- Case 3: `evidence/case3-*`.
- Case 4: `evidence/case4b-*`, `case4-setup-paused-state-xml.txt`,
  `case4-pref-edit-proof.txt`, initial attempt `case4-*`.
- Case 5: `evidence/case5-*`; screenshots `case5-*.png`; `tools/` scripts and helper sources.
