# PROGRESS — fixer-rereview3-fw12e

## Phase: device measurements complete; restore + final gate pending

- Source: `PlaybackService.kt` + `AudioFocusController.kt` edited for B1 (revoke no-op
  pause/permanent-loss stale intent, predicate requires active play intent/playWhenReady or
  armed transient resume, session marker/persistence cleared, immediate normal demotion refresh)
  and B2 (hold cleared on pause/wrapper intent/close/stop/queue-empty timeline+events/Cast start/
  destroy; timeout kept only as safety). Formatted with project ktlint.
- Gate: earlier 3-flavor compile passed; after the last small predicate/close edits,
  `assembleGithubDebug` passed through shared 1-slot gate (measurement APK SHA256
  `995a8251aa82f129b8d4280f6e2306cc13c05667b58b33be58304236e904faa9`, device base.apk verified).
  Still need to rerun `compileFdroidDebugKotlin` + `compilePlaystoreDebugKotlin` (and github
  up-to-date) through shared gate after final source, then DOCS_DELTA/QA_REPORT/STATUS.
- Measured on silent `ssilencce-mcp` (own APK, stream3=0+mute every launch, screen/lock unchanged
  baseline):
  - Case A transient focus loss -> explicit pause keyevent 127 while already paused: transient
    PAUSE kept FGS (`FOREGROUND_SERVICE`, service isForeground=true, uid 4); explicit pause logged
    `PAUSE cause=media_button(KEYCODE_MEDIA_PAUSE...) reason=noop_pause transient_focus=false
    intent_revoked=true`, notification lost `FOREGROUND_SERVICE`, service demoted (uid 5->8),
    position stable 144729; helper release did not auto-resume.
  - Case B transient focus loss -> permanent loss while already paused (`op permanent`): logged
    `AUDIO_FOCUS_LOSS ... playWhenReady=false` + `PAUSE cause=audio_focus_loss
    reason=noop_pause transient_focus=false intent_revoked=true`; FGS demoted, position stable
    169580, helper release did not auto-resume.
  - Case C genuine transient focus pause/resume: PAUSED with FGS kept/uid 4 during loss; release
    produced `AUDIO_FOCUS_GAIN resume=true` + `PLAY`, state PLAYING advancing 3071 ms/2 s, FGS
    kept (old Case 2 focus path preserved).
  - Case D real pause via `cmd media_session dispatch pause`: normal `PAUSE ... reason=user_request
    transient_focus=false`; state PAUSED (Media3 normal paused foreground timeout, no steal).
    `dispatch stop`: `STOPPED_IDLE cause=stop(ui)` (stop path clears hold via IDLE; app
    stop/close/empty/Cast hold clears verified by source audit, Cast/empty not reproducible on
    this AVD).
  - Case E previous Case1 preservation: active Favorites queue [138,348,337] -> item 2 Beta Two
    (favorite) natural queue end while HOME/screen off/`force-idle`/`make-uid-idle` switched to
    Search: Rock item 3 "Sub One B" (non-favorite, favorite state change calls
    `refreshNotificationActions()` during hold); diag `QUEUE_ENDED ... song_end=PlayNext
    queue_end=NextQueue`; all samples through +30 s after switch kept `FOREGROUND_SERVICE`,
    service isForeground=true types 0x00000002, uid 4, PID alive, screen Asleep, force-idle IDLE;
    zero FGS denial/idle-stop lines in logcat/diag (old Case1 fix preserved).
- Baseline/restore: complete populated app-data baseline captured before install
  (`baseline-app-data.tar` 1,325,568 B SHA256
  `e7dba4903dca1583ff7c13105273f6c41b6133216dd56e66a185fc2f9d92c9ea`, 30 files/6 dirs, tree
  manifest `3685d0e8...ad8`; logical counts History=56, NamedQueue=11, NamedQueueItem=129,
  PlayCount=52, PlayEvent=220, Playlist=2, Queue=3, Song=4; prefs raw `04cabf5b...69182`;
  MediaStore 58). Own focus helper APK currently installed; app data mutated by tests.
  NOT yet restored. Remaining: force-stop, uninstall own helper, restore exact baseline tar,
  sync, re-capture raw+logical+settings verify, volume3=0+mute, graceful `-KillEmulator`
  stop + wait actual qemu exit, write `.orchestra/DEVICE_RELEASED`; final 3-flavor shared gate;
  QA_REPORT/proposal/tasks/DOCS_DELTA/STATUS DONE.
