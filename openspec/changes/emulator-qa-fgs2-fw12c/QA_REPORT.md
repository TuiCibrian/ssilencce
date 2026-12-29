# RUN12 fw12c FGS retest — emulator-qa-fgs2-fw12c

QA-only fresh retest of the four failed/blocked required FGS cases from
`qa-artifacts/fw12c/QA-FGS-initial.md` on the refreshed final integration build
(Tree `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`). No source fixes or source edits were made.

## Verdict

| Case | Status | Short result |
|---|---|---|
| 1. Launch/service DI init, play, background, `make-uid-idle`, notification/logcat/exit-info consistent | **PASS** | Cold launch reaches `MainActivity`; play → background media notification + foreground `PlaybackService` (mediaPlayback, foregroundId=1); `make-uid-idle` accepted, uid remains `4 (FOREGROUND_SERVICE)`, playback continues; no crash/ANR. |
| 2. Background media keys 126/127/85 + safe denied-start reproduction, no uncaught `ForegroundServiceStartNotAllowedException` | **PASS** | Keys 127/126/85 pause/resume as expected with consistent notification/foreground service. Safe denied-start reproduction (inherited `fgs-crash-fw12c` evidence: paused background + `HEADSET_PLUG` with `resume_on_connect=true`, `ignore_audio_focus=true`) is caught in System and Classic notification styles; resumable notification posted without `FOREGROUND_SERVICE`; session stays `PLAYING`; no uncaught exception / FATAL / ANR. Inherited `start-foreground-service` handshake also passes after >44 s. |
| 3. Audio-focus loss/regain with documented emulator `AudioHardening` limits; no repeated invalid Bluetooth broadcasts | **PASS (with documented emulator limits)** | Foreground playback holds `AUDIOFOCUS_GAIN`; active call (`MODE_IN_CALL`) delivers `onAudioFocusChange(-2)` → `PAUSED`; ending call delivers `onAudioFocusChange(+1)` → auto-resumes `PLAYING` with consistent session/notification/foreground service; no crash. Emulator limits documented below. Only valid `HEADSET_PLUG` was broadcast (3 total, once per scenario); no Bluetooth broadcasts were sent. |
| 4. Swipe from recents, resume by media key/notification with consistent session/notification | **PASS** | Swiping task #475 away removes it from recents; playback keeps `PLAYING`, session/foreground service/media notification remain consistent. Pause/resume via media keys 127/126/85 and resume via the SystemUI media-notification Play control all keep session and notification consistent; no crash/ANR. |
| 5. Release smoke | **BLOCKED-SIGNATURE / USER CHECK ON POCO** | Carried from chunk 1; not retried. Supplied ReleaseApk is debug-signed (`allowDebugSigning=true`, non-production) while pre-existing `com.ssilencce` has a different signature (`b03cf8cb`); install/uninstall/clear was prohibited. Pre-existing release package left untouched (not uninstalled, not cleared, not used as candidate). No physical POCO was available to this worker. |

No new source crash, Koin `StackOverflowError`, uncaught
`ForegroundServiceStartNotAllowedException`, `ForegroundServiceDidNotStartInTimeException`,
`FATAL EXCEPTION`, or ANR was observed for `com.ssilencce.debug` in any case.

## Environment and artifacts

- Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\emulator-qa-fgs2-fw12c` (QA only).
- Device: ONLY AVD `ssilencce-mcp` (emulator-5554), Android 16 / API 36, x86_64,
  540x1200 @ 210 dpi, launched with `scripts/mcp-emulator.ps1 start` (default GPU,
  `-no-audio`). Stopped with `scripts/mcp-emulator.ps1 stop -KillEmulator`; final
  `adb devices` is empty. No physical device, main repo, or user Music folder was accessed.
- Supplied manifest: `C:/Users/geode/Documents/Repos/ssilencce-orchestra/qa-artifacts/fw12c/apks.json`
  (Tree `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`).
- **DebugApk** `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration12\app\build\outputs\apk\github\debug\ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`
  - Supplied SHA256 `36787BD4AFEF303557A33351C1465787E757AB7EE4F67BF3FCC93488C18CDE8A`:
    local file hash **MATCH**; installed device `base.apk` sha256
    `36787bd4afef303557a33351c1465787e757ab7ee4f67bf3fcc93488c18cde8a` **MATCH**
    (`evidence/device-sha256-debug.txt`).
  - Installed path `/data/app/~~h5KH7rPs-RlhgRmScMIPiA==/com.ssilencce.debug-wvOEdlVSN1qITjfGdhRrEg==/base.apk`.
  - Package `com.ssilencce.debug`, versionName `1.4.0-beta.3.debug`, versionCode `1400103`;
    `adb install -r` used (data preserved; `firstInstallTime=2026-11-25 16:22:38` unchanged,
    `lastUpdateTime=2026-12-15 19:47:05`; pre-install backup `evidence/backup-debug-data.tar`).
  - Pre-install device hash was the previous chunk's build
    `1b82d040a5918287c1259e786eac3c298c5b16f0dceced9e94b85cf16cb3b44f`
    (`evidence/preinstall-debug-sha256.txt`), confirming the refreshed APK was installed.
- **ReleaseApk** (`1A99FE587F7968A106B5FB1E781FA374BA1B7C4DDC5641F1CFDE829391B7D037`,
  `allowDebugSigning=true`) was NOT installed or retried. Pre-existing `com.ssilencce`
  remains version `1.4.0-beta.3`, `lastUpdateTime=2026-12-01 10:02:11`, signature
  `b03cf8cb`, install path `~~FFrho9-yOth5-RTBvXab7w==` (`evidence/post-package-release.txt`,
  `evidence/post-packages.txt`).
- NO SOUND: `adb shell cmd audio set-volume 3 0` and `adb shell cmd audio adj-mute 3`
  before every launch/relaunch/playback and after the emulator launch. `STREAM_MUSIC`
  remained `volume 0`, `Muted: true` (`evidence/post-dumpsys-audio.txt`,
  `evidence/post-stream3.txt`). For the call test only, ring/notification streams 2 and 5
  were temporarily muted to 0 and restored to 5 afterwards; all stream volumes match
  baseline at the end (`0=3, 1=5, 2=5, 3=0, 4=6, 5=5`). PC audio was untouched.
- Two temporary app-preference mutations were used only for the Case 2 denied-start
  reproduction (`resume_on_connect=true`, `ignore_audio_focus=true`, plus Classic
  `notification_style=classic`); baseline preferences were restored before Case 3 and
  verified identical after cleanup.
- Screenshots in `screenshots/` are emulator captures only (no POCO screenshots).
  `case4-overview*.png` render black in `screencap` on this AVD (overview screens are
  represented by the launcher's black capture surface); overview state and swipe were
  verified through `dumpsys`, logcat `StateManager`/`RecentsView`, and task-list changes.

## Case details

### Case 1 — PASS

Evidence: `case1-launch.txt`, `case1-launch-ui.xml`, `case1-launch-logcat.txt`,
`case1-foreground-play-logcat.txt`, `case1-fg-play*`, `case1-bg*`,
`case1-make-uid-idle.txt`, `case1-uid-idle-logcat.txt`, `case1-final-exitinfo.txt`,
`screenshots/case1-launch.png`, `screenshots/case1-bg.png`.

```
adb shell am force-stop com.ssilencce.debug
adb shell am start -W -n com.ssilencce.debug/com.ssilencce.activities.MainActivity
# Status ok, LaunchState COLD, TotalTime 3419 ms
# topResumedActivity=...com.ssilencce.activities.MainActivity, pid 4216 alive
# tap mini-player play/pause (476,943)
# tap HOME (keyevent 3)
adb shell am make-uid-idle com.ssilencce.debug
```

- DI initialization: cold launch succeeded; no `StackOverflowError` or Koin error; UI
  hierarchy shows the Home library (`Genres`, `Electronic`, `Synthwave`, mini player).
- Foreground play: media session `state=PLAYING(3)`, session active; while app content is
  visible the notification is suppressed by policy and the bound service is not foreground.
- Background play (HOME): notification `id=1`, channel `playing_notification`, flags
  `FOREGROUND_SERVICE` posted; `PlaybackService` `isForeground=true foregroundId=1
  types=0x00000002` (mediaPlayback), `startForegroundCount=1`; session `PLAYING`.
- `am make-uid-idle com.ssilencce.debug`: command accepted with no state change;
  `cmd activity get-uid-state 10219` → `4 (FOREGROUND_SERVICE)`; session stayed
  `PLAYING` (position advanced), notification/foreground service unchanged; no crash/ANR.
- `dumpsys activity exit-info com.ssilencce.debug`: newest entries are our test
  force-stops and previous-chunk crashes; no new crash entry during the test.
- Observation: benign `E/AudioCoverFetcher` / `RealImageLoader` stack traces
  (`FileNotFoundException: No album art found`) occur for the fixture MP3 without embedded
  album art; they are handled image-loader errors, not app crashes.

### Case 2 — PASS

Evidence: `case2-key126-*`, `case2-key127-*`, `case2-key85-*`,
`case2b-bg-playing-system*`, `case2b-paused-bg*`, `case2b-headset-broadcast.txt`,
`case2b-denied-system*`, `case2c-*`, `case2d-*`, `case2-handshake-*`,
`case2-prefs-system.xml`, `case2-classic-prefs.xml`.

Background media keys (from HOME with background playback healthy):

```
adb shell input keyevent 127   # PAUSE: state PAUSED, notification still posted, isForeground=true
adb shell input keyevent 126   # PLAY:  state PLAYING, notification + foreground consistent
adb shell input keyevent 85    # PLAY_PAUSE: PAUSED
adb shell input keyevent 85    # PLAY_PAUSE: PLAYING
```

- Each transition updated `dumpsys media_session` playback state and kept notification id=1
  `FOREGROUND_SERVICE` + `isForeground=true foregroundId=1 types=0x00000002`; no
  `FATAL EXCEPTION`, `AndroidRuntime` crash, `ANR in`, or FGS exception.
- Safe denied-start reproduction (inherited `fgs-crash-fw12c/evidence-logcat.txt` section 1):
  1. Launch app, play, HOME while playing → foreground media service normally.
  2. Re-open app, pause in UI, HOME while paused (paused notification suppressed / removed).
  3. `adb root`; broadcast `am broadcast -a android.intent.action.HEADSET_PLUG --ei state 1
     --ei microphone 0 --es name headset` with `resume_on_connect=true` and
     `ignore_audio_focus=true` so the headset receiver resumes playback in the background
     and reaches the Media3 foreground-promotion path.
- **System notification style** (`case2b-denied-system-logcat.txt`):
  - AM: `Background started FGS: Disallowed ... uidState: SVC ... code:DENIED`;
    `startForegroundService() not allowed due to mAllowStartForeground false`.
  - `E/MSessionService`: caught `android.app.ForegroundServiceStartNotAllowedException`
    in Media3; listener routed to PlaybackService.
  - AM: `Service.startForeground() not allowed ...`; PlaybackService logged
    `Unable to promote playback service to foreground` (caught) and **once**
    `Foreground service start not allowed; posting resumable notification`.
  - Post-state: pid 5059 alive; session `PLAYING` (position advanced); notification id=1
    `flags=ONLY_ALERT_ONCE|NO_CLEAR` (no `FOREGROUND_SERVICE`); service record alive,
    `infoAllowStartForeground ... code:DENIED`; **FATAL=0, AndroidRuntime=0,
    resumable log=1, Unable-to-promote=1, no retry loop**.
- **Classic notification style** (`case2d-denied-classic-logcat.txt`):
  - First attempt at 19:57 (`case2c-*`) was `Background started FGS: Allowed` because
    only 4 s had passed since HOME (`ACTIVITY_VISIBILITY_GRACE_PERIOD`), so it did not
    reach the denied path; the flow was repeated after waiting 25 s for the grace period
    to expire (documented setup note, not a failure).
  - Repeat: AM `Background started FGS: Disallowed`, `MSessionService` caught exception,
    PlaybackService logged `Unable to promote playback service to foreground` and
    `Foreground service start not allowed; posting resumable notification` once each.
  - Post-state: pid 5666 alive; session `PLAYING` (position advanced); resumable Classic
    notification `contentView=com.ssilencce.debug/0x7f0d0332`,
    `flags=ONGOING_EVENT|ONLY_ALERT_ONCE` (no `FOREGROUND_SERVICE`); service alive;
    no FATAL/AndroidRuntime/ANR.
- Inherited evidence section 2 handshake: after force-stop,
  `adb shell am start-foreground-service -n com.ssilencce.debug/com.ssilencce.playback.PlaybackService -a androidx.media3.session.MediaSessionService`
  → at 3 s and 48 s: pid 5920 alive, service record present,
  `startForegroundCount=1`, `infoAllowStartForeground=null` (placeholder handshake
  satisfied); no `ForegroundServiceDidNotStartInTimeException`, `RemoteServiceException`,
  `FATAL EXCEPTION`, or `ANR in`.

### Case 3 — PASS (with emulator limits)

Evidence: `case3-fg-focus-stack.txt`, `case3-fg-play-logcat.txt`,
`case3-gsm-call.txt`, `case3-gsm-accept.txt`, `case3-gsm-cancel.txt`,
`case3-call-loss-logcat.txt`, `case3-call-active-logcat.txt`,
`case3-call-active-*`, `case3-call-regain-logcat.txt`, `case3-after-call-*`.

- Baseline prefs restored before this case (`audio_focus_mode=Normal`,
  `ignore_audio_focus=false`).
- Foreground playback: focus stack top is `com.ssilencce.debug` (uid 10219,
  `usage=USAGE_MEDIA`, `gain: GAIN`, `loss: none`, `notified: true`); session `PLAYING`.
- HOME background playback: notification `FOREGROUND_SERVICE` + service `isForeground=true`.
  Logcat AudioHardening note: `AS.AudioService: AudioHardening background playback would be
  muted for com.ssilencce.debug (10219), level: full` (emulator hardening mutes background
  output; session/notification/foreground state continues normally).
- `adb emu gsm call 5551234` rings (telecom state RINGING); by itself audio mode stays
  `MODE_NORMAL` and focus is unchanged on this emulator image. `adb emu gsm accept 5551234`
  moves telecom to ACTIVE, sets `MODE_IN_CALL`, telecom requests
  `AUDIOFOCUS_GAIN_TRANSIENT` (LOCK); focus stack shows our client `loss: LOSS_TRANSIENT`,
  `In ring or call: true`; `AudioManager` dispatches `onAudioFocusChange(-2)` to
  `AudioFocusController`; media session becomes `PAUSED(2)` at 132293 ms.
  Service remains foreground (`isForeground=true foregroundId=1 types=0x00000002`) and
  notification remains posted (`FOREGROUND_SERVICE`).
- `adb emu gsm cancel 5551234`: call ends, mode returns `MODE_NORMAL`, `In ring or call:
  false`; focus stack returns to `com.ssilencce.debug gain: GAIN loss: none`; `AudioManager`
  dispatches `onAudioFocusChange(1)`; media session automatically resumes `PLAYING(3)`
  (position 132293 → 135361 over 3 s); notification/foreground service consistent;
  no FATAL/AndroidRuntime/FGS exception/ANR.
- Emulator limits documented: Android 16 emulator `AudioHardening` blocks background
  audio-focus requests for a background app (inherited evidence/PROGRESS) and mutes
  background playback output (observed log above); the test obtained focus while in the
  foreground and retained it across `AUDIOFOCUS_LOSS_TRANSIENT`, so regain needed no
  background focus request. `-no-audio` plus muted stream 3 kept the test silent.
- Bluetooth/broadcast hygiene: no Bluetooth/A2DP broadcasts were sent; only valid
  `HEADSET_PLUG` broadcasts (state=1) were delivered in Case 2 (3 total, one per scenario);
  no repeated invalid broadcasts.

### Case 4 — PASS

Evidence: `case4-recents*`, `case4-overview*`, `case4-before-swipe*`,
`case4-swipe-logcat.txt`, `case4-after-swipe*`, `case4-key127-pause-logcat.txt`,
`case4-paused-after-swipe*`, `case4-key126-resume-logcat.txt`, `case4-key126-resumed*`,
`case4-notification-shade.png`, `case4-notification-ui.xml`,
`case4-notification-after-play2.png`, `case4-notification-resume-logcat.txt`,
`case4-notification-resumed*`, `case4-final*`.

- Precondition: background playback `PLAYING(3)`, task #475
  (`com.ssilencce.debug/.activities.MainActivity`) present in recents, service
  `isForeground=true foregroundId=1 types=0x00000002`, notification id=1
  `FOREGROUND_SERVICE`.
- Opened overview with `adb shell input keyevent 187` (launcher logcat shows
  `StateManager goToState Normal → Overview`), then swiped task card up
  `adb shell input swipe 270 800 270 100 250`. Recents log: `LAUNCHER_TASK_DISMISS_SWIPE_UP`,
  `RecentsView onTaskRemoved: 475`; task #475 absent from `dumpsys activity recents`.
- Post-swipe: media session still has 1 session and stays `PLAYING(3)` (position
  281006 → 284015); service still `isForeground=true foregroundId=1 types=0x00000002`;
  notification id=1 `FOREGROUND_SERVICE` present; pid 6206 alive; exit-info has no new
  crash entry; no FATAL/ANR/FGS exception. Media3 performed a brief
  remove/repost notification update during the `onTaskRemoved` promotion
  (`ACTIVITY_VISIBILITY_GRACE_PERIOD` allowed).
- Paused with key 127: `PAUSED(2)`, notification still posted `FOREGROUND_SERVICE`,
  service foreground. Resumed with key 126: `PLAYING(3)`, notification/foreground
  consistent. Paused with key 85: `PAUSED(2)`.
- Expanded notification shade (`adb shell cmd statusbar expand-notifications`); SystemUI
  media card (`com.android.systemui:id/qs_media_controls`) showed title `Long Test Chapter`,
  artist `Audiobook Author`, `actionPlayPause` bounds `[435,341][498,404]` with Play state.
  Tapped (466,372): media session became `PLAYING(3)` (position 299312 → 302411 → 332444
  over 3 s); screenshot `case4-notification-after-play2.png` shows the pause icon and
  advancing progress; notification record remains foreground media notification; no
  FATAL/AndroidRuntime/ANR. Observation: the uiautomator `content-desc` for
  `actionPlayPause` lingered as `Play` after resume while the rendered notification showed
  the pause icon.

## Cleanup / state restoration

- App preferences: `post-prefs.xml` is byte-identical to `baseline-prefs.xml`;
  `post-playback-state.xml` restored byte-identical to `baseline-playback-state.xml`;
  `custom_activity_on_crash.xml` unchanged. (`post-run-prefs-before-restore.xml` confirms
  no pref changes survived the test run; only `playback_state.xml` changed from test
  playback and was restored.)
- Appops: no appop values were modified in this retest; normalized mode diff
  baseline → post is empty for `com.ssilencce.debug` and `com.ssilencce`
  (`post-appops-debug.txt`, `post-appops-release.txt`).
- Device-idle: never forced in this retest; post state `mState=ACTIVE mLightState=ACTIVE`
  equals baseline (`post-deviceidle.txt` vs `baseline-deviceidle.txt`).
- Audio: stream 3 volume 0 + muted (`STREAM_MUSIC Muted: true`); all stream volumes equal
  baseline (`0=3, 1=5, 2=5, 3=0, 4=6, 5=5`, `post-stream-volumes.txt`). `stay_on_while_plugged_in`
  restored to 15 and `screen_off_timeout` remains 2147483647.
- `adb unroot` restored adbd to non-root (`restarting adbd as non root`, `adb shell id` →
  `uid=2000(shell)` in session output). `/sdcard/ui.xml` test dump removed. No files
  created in user Music; emulator `/sdcard/Music` untouched.
- Both packages force-stopped: final pids empty for `com.ssilencce.debug` and
  `com.ssilencce`; 0 media sessions; 0 notification records for `com.ssilencce.debug`;
  0 `ServiceRecord`s (`post-services.txt`, `post-exitinfo.txt`). (WorkManager restarted
  `SystemJobService` once right after the first force-stop; a second force-stop left the
  process stopped.)
- Data preservation: refreshed DebugApk installed with `-r` (no uninstall/clear);
  library/queue/statistics database retained (test playback updated play history/DB rows;
  no data was cleared); pre-existing release package `com.ssilencce` untouched and not
  launched as candidate.
- Emulator stopped via `scripts/mcp-emulator.ps1 stop -KillEmulator`; note the first stop
  call hit a missing `tcp:8080` forward after `adb root` restarted adbd, so the forward was
  recreated and `stop -KillEmulator` was run again (plus `adb emu kill`); final
  `adb devices` is empty (`post-stop-adb-devices.txt`) and no emulator/qemu processes remain.

## Limitations / caveats

- Only `ssilencce-mcp` (Android 16/API 36 x86_64) was leased; no POCO C75/HyperOS device
  was available, so OEM/HyperOS behavior is not claimed.
- Emulator `AudioHardening` blocks background audio-focus requests and mutes background
  playback output on the emulator; focus loss/regain was verified through the foreground
  focus acquisition + retained-focus transient-loss path, with session/notification state
  checked via `dumpsys`, not by audible output (NO SOUND).
- The `RINGING` state of an emulated GSM call did not by itself alter audio mode/focus;
  `gsm accept` (ACTIVE call / `MODE_IN_CALL`) was required to deliver
  `AUDIOFOCUS_LOSS_TRANSIENT`.
- Overview screenshots render black in emulator `screencap`; overview state and swipe
  dismissal were verified via launcher/dumpsys/logcat and final task/playback state.
- Release smoke remains **BLOCKED-SIGNATURE / USER CHECK ON POCO** (not retried; no
  release uninstall/clear).

## Evidence index (`runtime/verify/results/run12-fw12c/fgs-retest/`)

- Tools: `tools/qa.ps1`.
- Environment/baseline: `evidence/environment-device.txt`, `environment-packages.txt`,
  `baseline-*`, `preinstall-*`, `install-debug.txt`, `device-sha256-debug.txt`,
  `postinstall-*`, `backup-debug-data.tar`.
- Case 1: `evidence/case1-*`, `screenshots/case1-launch.png`, `screenshots/case1-bg.png`.
- Case 2: `evidence/case2-*`, `evidence/case2b-*`, `evidence/case2c-*`,
  `evidence/case2d-*`, `screenshots/case2*.png` (if any).
- Case 3: `evidence/case3-*`.
- Case 4: `evidence/case4-*`, `screenshots/case4-*.png`.
- Cleanup: `evidence/post-*`.
