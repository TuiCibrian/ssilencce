# DOCS_DELTA — qa-playback-fw12e (QA only; no maintained docs edited)

QA-only session. No changes to `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`,
`docs/CODE_MAP.md`, `AGENTS.md`, `docs/agents/domain.md` or ADRs. No documentation edit is
required for the QA itself. Findings for the subdirector / separate fixer:

## FAIL for fixer — Case 1: background queue-end NextQueue switch loses FGS and stops service

- Repro on final DebugApk (`3b117337...761bd`): play any queue in foreground, HOME, screen
  off, `dumpsys deviceidle force-idle`, `am make-uid-idle com.ssilencce.debug`; let the queue
  end naturally with `queueEnd = NextQueue` (baseline prefs). Observed at 19:17:31.541
  `QUEUE_ENDED cause=queue_end queue_end=NextQueue` while background/screen-off/deep-idle;
  `PlaybackService` then logged `FGS_START_DENIED` x3 at 19:17:31.882/.887/.902
  (`ForegroundServiceStartNotAllowedException: Service.startForeground() not allowed due to
  mAllowStartForeground false`), notification flags lost `FOREGROUND_SERVICE` at 19:18:08 and
  uid fell from `4 (FOREGROUND_SERVICE)` to `10 (SERVICE)`. At 19:18:38.599 ActivityManager:
  `Stopping service due to app idle: u0a219 -6m38s183ms ...PlaybackService`; 19:18:38.601
  `SERVICE_TEARDOWN | cause=service_destroyed | playback_active=true`; media session and
  notification disappeared; playback stayed dead through the 10m30s window (stopped 4m12s
  after screen off).
- Trigger trace (read-only source): `PlaybackService.maybeJumpToNextNamedQueue()`
  (`PlaybackService.kt:3873-3969`) calls `switchNamedQueue(extras)` (`4076-4259`) at
  `Player.STATE_ENDED`. During `setMediaItems`/`playWhenReady` transition Media3 reports
  `STOPPED(1)`/`BUFFERING(6)` and `MediaNotificationManager.updateNotificationInternal`
  (`MediaNotificationManager.java:345/525`) calls `ContextCompat.startForegroundService` from
  background; AM denies because app uid is background/idle (no allowlist). The existing
  fallback (`PlaybackService.onNotificationPromotionBlocked`, `PlaybackService.kt:745-767`)
  posts a resumable non-FGS notification; while the app uid is idle/destroyed, ordinary
  background service limits then stop `PlaybackService` (~67s later). Fix likely needs to keep
  the service in foreground across queue-end transitions (avoid Media3 dropping/re-requesting
  FGS while background) or otherwise avoid the FGS denial; QA does not prescribe source changes.
- Evidence: `runtime/verify/results/run12-fw12e/qa-playback-fw12e/evidence/case1-*`
  (`case1-idle-samples.txt`, `case1-diagnostics-after-idle.txt`,
  `case1-logcat-fgs-denial-start.txt`, `case1-logcat-191731-191838.txt`,
  `case1-state-after-idle.txt`), screenshots `screenshots/after-case1-wake-app.png`
  (one-time "Playback stopped in the background" prompt appeared on next launch).
- Not the cause: initial HOME background transition FGS promotion succeeded and stayed FGS
  through the first 3+ minutes (samples 0-1 at 19:16:07/19:17:08 had `FOREGROUND_SERVICE`,
  uid 4, `isForeground=true`); failure starts exactly at the natural queue-end NextQueue switch.

## Decisions / interpretations recorded

- `am set-standby-bucket com.ssilencce.debug restricted` returned rc 0 but readback stayed
  `10` (ACTIVE; `dumpsys usagestats ... bucket=10 reason=f`) while FGS was active; the app
  cannot be seen as restricted-bucket while its audio FGS is running on this Android 16
  emulator. Case 1 still exercised `deviceidle force-idle` (`IDLE`), `make-uid-idle`, screen
  off and background playback; the failure is independent of the bucket readback.
- Baseline `pause_on_zero_volume=false` and `prevent_playback_when_muted=false` (recorded).
  Policy tested without unmuting PC/emulator: `prevent_playback_when_muted=true` gave
  `PLAY_BLOCKED_MUTED` + PAUSED; `pause_on_zero_volume=true` gave `MUTE_POLICY_PAUSE` +
  `PAUSE` after ~0.47s (screen-on path). Screen-off two-confirmation path and resume-on-unmute
  not executed because paused bound service was torn down on screen off and unmuting is
  prohibited; POCO user checks.
- Case 2 ducking: Android 16 emulator's `MediaFocusControl` ducked the app AudioTrack via
  `AS.PlaybackActivityMon ... VolumeShaper [1.0, 0.2]` without calling the app's
  `onAudioFocusChange(-3)` (focus stack `notified: false`), so the app diagnostics has no
  `AUDIO_FOCUS_LOSS_TRANSIENT_CAN_DUCK` entry on this emulator; playback stayed `PLAYING`
  and advancing, and unducking was logged on release. Use of a custom QA helper APK
  `com.ssilencce.qa.focushelper` (no audio output) only requested focus; installed
  temporarily and removed by baseline restore.
- Case 3 protected broadcasts (`AUDIO_BECOMING_NOISY`, `HEADSET_PLUG`, Bluetooth A2DP
  disconnect) are rejected for shell uid 2000 (SecurityException); used temporary `adb root`
  for valid single injections, then `adb unroot`. Real active-output loss is not simulable on
  this AVD (`cmd audio` has no route/device commands; console commands have no audio route;
  only `speaker(2)` output) -> POCO user check per brief "(if simulable)".
- Case 4: `am kill` does not kill a foreground-service process (pid unchanged after command);
  used temporary root `kill -9` to produce exact abrupt background process death. Recovery
  verified active intent resumes (`PROCESS_RESTARTED` + `SESSION_RECOVERY` + `PLAY`) and
  deliberate pause stays paused (no `PROCESS_RESTARTED`, no `SESSION_RECOVERY`, `PAUSED`).
- Case 5 clipboard verified via helper reading clipboard after window focus (opaque helper
  theme after translucent/no-focus read returned EMPTY); expected text is log file minus
  trailing LF: 8,443 chars / 53 lines SHA256
  `bf3e5d6c53e8f797bfa447f46720e1fe3f1837df909669d609a8534f1636e7a9`.
- Restoration: final raw device tar SHA256 equals baseline
  `9f2ee26d514209903614f44dae3aa652858a99577e626b5fbbd175bb1160e0fb`; logical ordered rows
  `dc82292de792b757e9068bf2d90b9da957d4b0bdcea508a1f244fe9a520e38b6`; full dump
  `6a1fa0d943a789be0d3230866be44125c2324b8cd886175116a41cd59b068158`; prefs raw SHA
  `04cabf5b1d6b3ad7fb7386a270ab07042c618f22b1f1bb6191dac2c969d69182`; MediaStore 58 rows match.
  `/sdcard/Music/.thumbnails` directory mtime changed by system thumbnails; all user files and
  directories unchanged. Only global settings diff vs baseline is system `Phenotype_boot_count`
  121→122; animation scales restored 1/1/1; helper uninstalled; adb unrooted to shell;
  sync exit 0; app stopped; emulator stopped gracefully, qemu exited after 21 s, adb devices
  empty, `.orchestra/DEVICE_RELEASED` written.

## Suggested maintained-doc updates (for docs-sync after fixer retest, if any)

- No user-facing documentation change from QA itself. After the Case 1 fixer lands, the
  `playback-interrupt-fw12e` reliability statement should be qualified until background
  queue-end/NextQueue FGS retention is retested, and the device-QA section of
  `docs/architecture/ADR-089-playback-interruption-diagnostics-and-resilience.md` can record
  the verified emulator behavior (FGS denial on queue switch in deep idle was found and fixed;
  diagnostics `FGS_START_DENIED`/`SERVICE_TEARDOWN` remain the troubleshooting signals).
