# QA_REPORT — fixer-rereview3-fw12e (B1/B2 re-review fixes + narrow Case 1 preservation)

Worker: `fixer-rereview3-fw12e` (source fix + silent emulator measurements with sole lease).
Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\fixer-rereview3-fw12e`.
Evidence root (retained, excluded from patch):
`runtime/verify/results/run12-fw12e/fixer-rereview3-fw12e/` (`evidence/`, `tools/`,
`screenshots/`).

## Verdict

**B1 and B2 source fixes compile for all three flavors; focused silent measurements PASS on
`ssilencce-mcp`; previous Case 1 background switch preservation PASS.**

- **Case A (transient focus loss -> explicit pause while already paused): PASS.**
  During the transient pause the service kept the foreground (`FOREGROUND_SERVICE` flag,
  `isForeground=true`, uid `4`). The explicit media pause (keyevent 127) while already paused
  produced **no second `onPlayWhenReadyChanged`**, was caught by the new focus seam, logged
  `PAUSE cause=media_button(KEYCODE_MEDIA_PAUSE,device=-1) ... reason=noop_pause
  transient_focus=false intent_revoked=true`, and the service followed normal demotion
  immediately (notification lost `FOREGROUND_SERVICE`, `isForeground` line gone, uid `5` ->
  `8`), position stayed 144729 ms, and helper release did not auto-resume.
- **Case B (transient focus loss -> permanent focus loss while already paused): PASS.**
  Injected a permanent `AUDIOFOCUS_GAIN` request while the helper's transient request was still
  active. App logged `AUDIO_FOCUS_LOSS ... playWhenReady=false` followed by `PAUSE
  cause=audio_focus_loss ... reason=noop_pause transient_focus=false intent_revoked=true`;
  notification lost `FOREGROUND_SERVICE`, service demoted (uid `5` -> `8`), position stayed
  169580 ms, helper release did not auto-resume.
- **Case C (genuine transient focus pause/resume, old Case 2 focus path): PASS.**
  Transient loss paused at 178364 ms with FGS kept (`FOREGROUND_SERVICE`, `isForeground=true`,
  uid `4`); helper release produced `AUDIO_FOCUS_GAIN ... resume=true` + `PLAY`, state
  `PLAYING` and position advanced 178396 -> 181467 ms in 2 s with FGS kept.
- **Case D (real pause / stop): PASS for hold/intent lifecycle (static + measured).**
  Normal pause via `cmd media_session dispatch pause` logged normal `PAUSE ...
  reason=user_request transient_focus=false`, state `PAUSED`; `dispatch stop` logged
  `STOPPED_IDLE cause=stop(ui)`. This AVD keeps Media3's normal paused/stopped foreground
  timeout behavior; app teardown stop/close/empty/Cast hold clears are source-audited (Cast and
  empty timeline are not reproducible on this AVD).
- **Case E (previous Case 1 background NextQueue preservation): PASS.**
  Active Favorites queue (`[138,348,337]`), item 2 `Beta Two` (a favorite), natural queue end
  with HOME + screen off + `deviceidle force-idle` + `am make-uid-idle` switched to the next
  saved queue `Search: Rock` item 3 `Sub One B` (non-favorite, so the favorite state changes
  and calls `refreshNotificationActions()` during the switch, the original Case 1 trigger).
  Diagnostic `QUEUE_ENDED ... song_end=PlayNext queue_end=NextQueue` at 21:34:35; every
  2 s sample from setup through 21:35:59 (+84 s after switch) kept `FOREGROUND_SERVICE`,
  `isForeground=true types=0x00000002`, uid `4`, app PID alive, screen `Asleep`,
  `mForceIdle=true mState=IDLE`; position advanced continuously (e.g. 1044 -> 28144 -> 82359
  ms for `Sub One B`). Zero FGS denial / idle-stop / teardown lines in logcat
  (`caseE-logcat-denials.txt`, count 0) and diagnostics only recorded `QUEUE_ENDED`.

## Environment / APK / NO SOUND

- Device: only AVD `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36 x86_64,
  540x1200 @ 210 dpi. Started with own local copy of `mcp-emulator.ps1 start` (default GPU,
  `-no-audio`, no snapshot/wipe). A physical device (`ATO10R062314096`) was visible to adb;
  it was **never** operated — every adb call used `-s emulator-5554`. Emulator stopped before
  DONE.
- Measurement APK built through the shared 1-slot gate (`:app:assembleGithubDebug`):
  `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`,
  71,791,831 B, SHA256
  `995a8251aa82f129b8d4280f6e2306cc13c05667b58b33be58304236e904faa9`; installed with
  `adb install -r` only over the previous measurement APK; device `base.apk` SHA256 identical
  (`evidence/measurement-apk.txt`, `install-measurement-apk.txt`,
  `device-apk-verification.txt`).
- Focus fixture: own copy of the QA focus helper source under
  `tools/focushelper/src/...`, rebuilt into own signed `tools/focushelper/qa-focus-helper.apk`
  (`com.ssilencce.qa.focushelper`); added a `permanent` op that requests a new GAIN focus
  request while keeping the transient request active so permanent loss while already paused is
  injectible. Installed only for Cases A/B/C and uninstalled by the restore script.
- NO SOUND: `cmd audio set-volume 3 0` + `cmd audio adj-mute 3` applied at boot, before/after
  playback setup, after every launch, and before stop. Final `final-volumes-after-restore.txt`:
  stream 3 = 0, `STREAM_MUSIC Muted: true`, all streams match baseline
  `0=3,1=5,2=5,3=0,4=6,5=5`. PC audio, physical device, main repo and user Music files were
  never modified; protected ids were never used.

## Final verification through the shared gate

- `:app:compileFdroidDebugKotlin` — BUILD SUCCESSFUL (45 s, after final source edits).
- `:app:compilePlaystoreDebugKotlin` — BUILD SUCCESSFUL (34 s, after final source edits).
- `:app:compileGithubDebugKotlin` — BUILD SUCCESSFUL (up-to-date, after final source edits).
- `:app:assembleGithubDebug` (measurement APK) — BUILD SUCCESSFUL earlier through the same gate.
- Gate runs stop the Gradle daemon inside the lock; no manual `gradlew --stop` was run.
- Source diff is confined to `AudioFocusController.kt` (+20/-5 approx) and
  `PlaybackService.kt` (+83/-16 approx); project ktlint formatted both touched files.

## Case details (evidence files in `evidence/`)

- **Case A**: `caseA-result.txt`, `caseA-00..05-*.txt`, `caseA-diag-*.txt`,
  `caseA-logcat-final.txt`. Transient loss at 21:25:35 paused with FGS kept; explicit
  keyevent 127 at 21:25:37 produced the no-op `PAUSE ... intent_revoked=true`, notification
  flags `ONLY_ALERT_ONCE|NO_CLEAR`, uid 5/8, position stable through helper release.
- **Case B**: `caseB-result.txt`, `caseB-00..04-*.txt`, `caseB-diag-*.txt`,
  `caseB-focus-stack.txt`, `caseB-logcat-final.txt`. Permanent loss at 21:26:57 while paused;
  `AUDIO_FOCUS_LOSS` + no-op `PAUSE cause=audio_focus_loss ... intent_revoked=true`; FGS
  demoted immediately; position stable through helper release.
- **Case C**: `caseC-result.txt`, `caseC-00..02-*.txt`, `caseC-diag-*.txt`,
  `caseC-logcat-final.txt`. FGS kept during transient pause; `AUDIO_FOCUS_GAIN resume=true` +
  `PLAY`, position advanced 3071 ms in 2 s.
- **Case D**: `caseD-result.txt`, `caseD-00..03-*.txt`, `caseD-diag-*.txt`. Normal pause and
  media-session stop diagnostics and states recorded above. Notification/foreground timeout for
  ordinary paused/stopped states was not waited out (pre-existing Media3 behavior, outside the
  no-op focus seam); `stopPlaybackServiceAndNotification` / `closePlaybackFromNotification` /
  `pausePlaybackForClose` / sleep-timer quit / empty timeline / Cast start hold clears are
  verified by source audit.
- **Case E**: `caseE-result.txt`, `caseE-samples.txt`, `caseE-diag-after-E1.txt`,
  `caseE-post-switch-30s.txt`, `caseE-logcat-denials.txt` (0 lines), `caseE-denial-count.txt`.
  All samples show `FGS=true svcFg=true uid=4` from FGS background playing through the switch
  and 84 s later with screen off and force-idle `IDLE`.

## Data preservation (hard gate) — PASS

- Baseline captured while app was force-stopped before installing the measurement APK:
  raw app-data tar `baseline-app-data.tar` 1,325,568 B SHA256
  `e7dba4903dca1583ff7c13105273f6c41b6133216dd56e66a185fc2f9d92c9ea`, 30 files / 6 dirs, tree
  manifest SHA256 `3685d0e85bf67193309273116335d1b6f80e9263cb0651ffc258aeff25d4fad8`
  (`baseline-capture-summary.txt`, `baseline-tree.txt`, `baseline-tree-manifest.txt`).
  Populated logical baseline: 18 tables; HistoryEntity=56, InclExclEntity=3, LyricsEntity=0,
  NamedQueueEntity=11, NamedQueueItemEntity=129, PlayCountEntity=52, PlayEventEntity=220,
  PlaylistEntity=2, QueueEntity=3, SongEntity=4, TrackPositionEntity=0, android_metadata=1,
  download_job=0, lyrics_status=0, room_master_table=1, song_appearance=0,
  song_playback_params=0, user_profile=0. DB raw SHA `0f9bb0f6...603e4`; ordered rows SHA
  `154aab7d...60587` (45,238 B); full dump SHA `0b516b05...10bf5` (63,103 B); prefs raw SHA
  `04cabf5b...69182` (204 keys, setup complete, active queue `d33148b5-...3116`); MediaStore
  audio rows 58 normalized SHA `6398a633...40fbf`.
- Restored exact baseline tar with app force-stopped (`rm -rf shared_prefs databases files`;
  extract baseline tar; remove pushed tar; `adb shell sync`) at 21:37:02. Re-captured raw tar
  SHA256 identical to baseline; tree manifest 30/30 files; logical counts, ordered rows, full
  dump, prefs raw SHA identical; MediaStore 58 rows identical; `/sdcard/Music` diff vs baseline
  is only the `.thumbnails` directory mtime (20:21 -> 21:36, system-generated); own helper
  package uninstalled; own `/sdcard/ui_home.xml`/`ui.xml` removed (pre-existing ui dumps left
  untouched). Final state: app pid empty, animation scales 1/1/1, `mForceIdle=false`,
  `mState=ACTIVE`, standby bucket 10, screen awake/home, shell uid 2000; global settings diff
  only `Phenotype_boot_count` 123 -> 124 (system boot counter), secure/system diff 0.
  (`final-restore-summary.txt`, `final-restored-tree-diff.txt`, `final-restored-*`,
  `final-settings-global/secure/system.txt`, `final-deviceidle.txt`, `final-power.txt`,
  `final-audio.txt`, `final-volumes-after-restore.txt`).
- The device still has our measurement APK installed (data baseline exact; QA final will
  `install -r` its own APK); no uninstall/clear of app data was performed.
- Stop: own `stop-graceful.ps1 -Label final` called the local `mcp-emulator.ps1 stop
  -KillEmulator` (patched local copy to pass `-s emulator-5554` because the physical device was
  also visible to adb; first attempt failed before kill on a missing tcp:8080 forward, fixed
  locally; second attempt succeeded). Helper printed `Emulator stopped` at 21:39:30;
  emulator/qemu processes actually exited at 21:39:51 (21.2 s); remaining processes none;
  `adb devices` shows only the untouched physical device; qcow2 last write 21:39:29
  (`stop-final-summary.txt`). `.orchestra/DEVICE_RELEASED` written.

## Limitations / honest notes

- Only the silent Android 16 AVD `ssilencce-mcp` was measured; no POCO/HyperOS, audible,
  physical-device or Cast-receiver check.
- Focus Cases A/B/C and D ran with the screen on and app backgrounded so notification/FGS state
  was directly visible; Case E ran screen off + force-idle (`mState=IDLE`) and `make-uid-idle`;
  `am set-standby-bucket restricted` was issued but not read back (previous fixer noted it does
  not stick while an FGS is active).
- Case B's "permanent loss while already paused" injection used a second helper GAIN request
  with the transient request still active (confirmed in diagnostics as `AUDIO_FOCUS_LOSS ...
  playWhenReady=false`); real call/navigation focus loss follows the same `AUDIOFOCUS_LOSS`
  branch.
- The `files/playback_diagnostics.session` marker was observed present (43 B) while playing; its
  removal on the no-op revoke is source-verified (`PlaybackDiagnostics.setSessionActive(false)`
  in the revoke helper) and not separately re-captured before restore (snapshot shell glob was
  also insufficient); the persisted `wasPlaying` change is likewise source-verified.
- Cast start departure and terminal empty `clearMediaItems()` hold clears are source-audited
  because no Cast receiver / clear-queue UI action is reproducible on this AVD; normal
  `dispatch stop` was measured (`STOPPED_IDLE`, hold cleared on IDLE) but Media3's ordinary
  paused/stopped 2-minute timeout was not waited out.
- The Case E measured switch (Favorites -> Search: Rock, favorite -> non-favorite) exercised
  the original favorite-change refresh trigger; the exact previous Rock -> Music queue pair was
  not re-selected via UI (app UI hierarchy dump was blocked by continuous animations), but the
  same NextQueue chain + favorite-change refresh path ran in background/screen-off/force-idle
  with FGS kept and zero denial/teardown lines for 84 s after the switch.
