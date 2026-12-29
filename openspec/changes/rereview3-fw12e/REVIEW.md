# REVIEW — rereview3-fw12e (tiny re-review of fixer-fgs-queueswitch-fw12e)

- **Reviewer:** `rereview3-fw12e` (read-only; no source edits, no device, no build/lint,
  no subagents).
- **Brief:** review only the `fixer-fgs-queueswitch-fw12e` change in
  `app/src/main/java/com/ssilencce/playback/PlaybackService.kt`; read
  `openspec/changes/fixer-fgs-queueswitch-fw12e/*` and
  `qa-artifacts/fw12e/qa-playback-fw12e.md` Case 1.
- **Delta inspected:** fixer worktree unstaged diff of `PlaybackService.kt`
  (`10b7235c` -> `9a3cf689`, +106/-2 lines, 10 hunks). The post-fixer blob
  `9a3cf6893d2f26472b772b065f12e02096709941` is present unchanged in this tree; no other
  source file is in the fixer delta.
- **Fixer records read:** `fixer-fgs-queueswitch-fw12e/{proposal,tasks,DOCS_DELTA,QA_REPORT,STATUS}`
  (STATUS `DONE fixer-fgs-queueswitch-fw12e`).
- **Platform evidence (read-only, local Gradle cache):** Media3 1.10.1 bytecode via
  `javap` for `androidx.media3.session.MediaSessionService`,
  `MediaNotificationManager` and `androidx.media3.exoplayer.ExoPlayerImpl`.

## VERDICT: FAIL

The Case 1 root-cause fix is sound and the reproduced scenario is fixed: manual
notification refreshes no longer pass `startInForegroundRequired = false` while
playback is active, Media3's own non-engaged update snapshots are upgraded, and the
NextQueue chain / named-queue switch / Cast handback keep the service foreground while
the new timeline starts. However, the new foreground-expectation predicate
(`isPlaybackForegroundExpected()`) treats `playbackIntentActive` as sufficient
**even when the player is not play-when-ready**, and the pre-existing
`playbackIntentActive` flag is not cleared when a pause or permanent focus loss lands
while playback is already paused by transient audio-focus loss (no
`onPlayWhenReadyChanged` callback is emitted). In that state the service re-promotes
itself to foreground forever while the user has paused, directly violating the
"real user pause/stop still drops foreground and lets Android reclaim (battery rule 6)"
check. The switching hold is also not directly cleared on pause/stop/empty/Cast-start
(bounded 15 s fallback only).

---

## Checklist against the brief

| Check | Result | Notes |
|---|---|---|
| Service never leaves foreground during a timeline replacement while playing | **PASS** | `refreshNotificationActions()` passes the computed requirement (`:4497-4502`); `onUpdateNotification()` keeps foreground while `isPlaybackForegroundExpected()` (`:1447-1463`); hold covers NextQueue (`maybeJumpToNextNamedQueue :3964`), `switchNamedQueue` (`:4266`, `playWhenReady=true` right after `setMediaItems` `:4271-4277`) and Cast handback (`onEvents :3520-3526`); ready/playing clears. Crossfade is a seek on the main player with `playWhenReady` kept; Play-again restart returns before clearing intent; session recovery sets `playWhenReady` and clears the request; all keep the service foreground. |
| Switching guard always cleared (READY/playing, error, stop, pause, queue empty, Cast handoff, onDestroy) | **FAIL** | Cleared on READY/IDLE/ENDED (`:2817-2822`), playing (`:3015-3017`), error (`:3497`), onDestroy (`:1582`), timeout (`:1499-1505`), and failure/cancel paths. **Not** cleared on `onPlayWhenReadyChanged(false)` / `pausePlayback` / `closePlaybackFromNotification` / `stopPlaybackServiceAndNotification`, on a queue empty without a state change, or when casting starts (`onEvents` only handles remote->local). See B2. |
| Real user pause/stop drops foreground and lets Android reclaim (battery rule 6) | **FAIL** | Stop/close paths remove the notification and stop the service, but the new predicate holds foreground indefinitely after a pause in the transient-focus stale-intent scenario (B1). Hold not cleared directly on pause (B2). |
| No FGS start attempt from background | **PASS** (in the fixed path) | While playing background, the service stays foreground so Media3's `startForeground` self-call (`ContextCompat.startForegroundService` + `Service.startForeground`) is allowed from uid state FGS; the fallback blocks manual retries (`!foregroundPromotionBlocked`). Media3-initiated `startInForegroundRequired=true` updates still retry through the unchanged `SafeMediaNotificationProvider`/`onForegroundStartBlocked` fallback (pre-existing behavior, caught). No new background attempt is introduced. |
| No leaks / timers / polling / wakelocks | **PASS** (timer) / see B1 state leak | One one-shot 15 s `uiHandler.postDelayed` per hold, cancelling the previous timeout on re-begin and removing it on end/onDestroy (`:1495-1513`, `:1582`). No polling, no wakelocks, no per-frame work. The unbounded foreground retention in B1 is a state bug, not a timer leak. |
| Notification-only fallback still works | **PASS** | `onNotificationPromotionBlocked` path untouched; manual refreshes pass `false` while `foregroundPromotionBlocked` (`:1490-1493`) so they do not retry rejected promotions; Media3's own retries are caught by the provider wrapper/listener and converted to the non-FGS notification. |
| Close-from-notification X still works | **PASS** | `closePlaybackFromNotification` unchanged: sets `notificationClosed`, suspends providers, pauses, removes notification, `stopSelf`; `shouldSuppressNotification()` is checked first in `onUpdateNotification` (`:1451-1454`), and `shouldKeepForegroundForNotificationRefresh()` also returns false when suppressed. |
| Thread safety on main looper | **PASS** | All new fields (`timelineSwitchForegroundHold`, `…Timeout`, `lastObservedCasting`) are touched only on the main looper: `serviceScope = CoroutineScope(Job() + Dispatchers.Main)` (`:249`), `uiHandler` main (`:251`), player/session callbacks on the main application looper, `buildPlaybackState` refresh wrapped in `withContext(Main)` (`:3868-3871`). Timeout Runnable runs on `uiHandler`. |

---

## Findings

### B1 (blocking) — Paused playback keeps the service in foreground forever when `playbackIntentActive` is stale

- **Location:** `app/src/main/java/com/ssilencce/playback/PlaybackService.kt:1471-1484`
  (`isPlaybackForegroundExpected()`), branch
  `playbackIntentActive || isInTransientFocusLoss || timelineSwitchForegroundHold`
  (`:1480-1483`); used by `onUpdateNotification` (`:1459-1462`) and
  `shouldKeepForegroundForNotificationRefresh` (`:1490-1493`). Related pre-existing
  state: `playbackIntentActive` (`:383`, set on transient pause at `:2926-2930`).
- **Trigger (real pause while already paused by transient focus loss):**
  1. Playback is playing (`playbackIntentActive = true`). A transient audio-focus loss
     arrives (navigation prompt, call, etc.). `AudioFocusController.onFocusChanged`
     (`AudioFocusController.kt:246-273`) sets `transientLoss = true`,
     `resumeOnGain = true`, then pauses `exoPlayer` directly. `PlaybackService` gets
     `onPlayWhenReadyChanged(false, …)`, computes `transientFocus = true`, and keeps
     `playbackIntentActive = true` (`:2926-2930`) so the gain can resume.
  2. While still paused, either:
     - the user issues an explicit pause (`AdvancedForwardingPlayer.setPlayWhenReady(false)`
       / `pausePlayback` from a car/Bluetooth/headset explicit-pause controller or an
       output-disconnect policy): `onPlaybackIntent(false)` ->
       `AudioFocusController.onUserPause()` -> `abandonFocus()` clears
       `transientLoss`/`resumeOnGain`; or
     - a permanent audio-focus loss arrives: `AudioFocusController.onFocusChanged(LOSS)`
       sets `transientLoss = false`, `resumeOnGain = false`, calls `player.pause()`
       again.
  3. In both cases `ExoPlayerImpl.updatePlayWhenReady(false, PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)`
     early-returns without dispatching `onPlayWhenReadyChanged` because
     `(playWhenReady=false, suppressionReason=NONE, changeReason=USER_REQUEST)` is
     unchanged (verified in Media3 1.10.1 bytecode; the app never sets
     `playbackSuppressionReason`). So `PlaybackService.playbackIntentActive` is never
     cleared by `onPlayWhenReadyChanged(false)`.
  4. Now: `playWhenReady=false`, `playbackIntentActive=true`, `transientLoss=false`,
     no hold. `isPlaybackForegroundExpected()` still returns `true` because of
     `playbackIntentActive`.
  5. Media3's 2-minute foreground/user-engaged timeout (`MediaNotificationManager.handleMessage(1)`
     -> `onUpdateNotificationInternal(session, false)` -> `shouldRunInForeground(false)`
     returns false for paused playback) calls `onUpdateNotification(session, false)`.
     The override computes `keepForeground = false || (!foregroundPromotionBlocked &&
     isPlaybackForegroundExpected()) = true` and calls
     `super.onUpdateNotification(session, true)` -> `MediaNotificationManager.updateNotificationInternal(…, true)`
     -> `startForeground(...)`. The foreground demotion is cancelled; no further timeout
     is scheduled; the service remains in the foreground indefinitely while paused
     (and every manual refresh also keeps it foreground).
  This is the exact battery-rule-6 failure the re-review asks to exclude: the user has
  paused (or another app owns permanent focus / the player was paused), yet the app
  keeps an FGS and notification forever and Android cannot reclaim the idle service.
- **Impact:** Unbounded foreground-service retention and battery drain in a paused
  state; concern for HyperOS/POCO background management (the same class of problem as
  Case 1, inverted). Stop/close still tear down via `removePlaybackNotification()` +
  `stopSelf()`, but ordinary pause does not.
- **Smallest fix:** Do not treat bare `playbackIntentActive` as foreground-eligible
  when the player is not play-when-ready. Keep the transient-focus and hold windows:
  e.g. `return engaged || (playbackIntentActive && target.playWhenReady) ||
  isInTransientFocusLoss || timelineSwitchForegroundHold`. (Alternatively/additionally
  clear `playbackIntentActive` when a user pause or permanent focus loss lands while
  already paused, e.g. notify the service from `onUserPause`/`onFocusChanged` or clear
  it in `pausePlayback` when `!activePlayer.playWhenReady`.) The fix preserves QA Case 2
  resume because `isInTransientFocusLoss` still keeps foreground during the actual
  transient loss.

### B2 (secondary, required by the brief's "always cleared" list) — switching hold has no direct clear on pause, stop, queue-empty or Cast-start transitions

- **Location:** `beginTimelineSwitchForegroundHold`/`endTimelineSwitchForegroundHold`
  (`:1495-1513`); clear call sites are only `onPlaybackStateChanged` READY/IDLE/ENDED
  (`:2817-2822`), `onIsPlayingChanged(true)` (`:3015-3017`), `onPlayerError` (`:3497`),
  `onDestroy` (`:1582`), switch failure/abort/cancellation (`:4046-4055`, `:4310-4355`)
  and the 15 s timeout.
- **Missing transitions:** `onPlayWhenReadyChanged(false)` / `pausePlayback` /
  `pausePlaybackForClose` / `closePlaybackFromNotification`,
  `stopPlaybackServiceAndNotification` / `pauseAllPlayersAndStopSelf`, an empty-timeline
  `clearMediaItems()` on an already-ENDED player (no state-change callback), and Cast
  start (local->remote) in `onEvents` (only remote->local begins the hold).
- **Impact:** A user pause (or stop/queue-empty/Cast-start) during an active hold (for
  example, a Cast handback that produces no new READY/isPlaying event, followed by an
  immediate pause; or a manual queue switch while buffering) leaves
  `timelineSwitchForegroundHold=true` for up to the 15 s timeout. During that window
  `isPlaybackForegroundExpected()` returns true while paused, manual refreshes pass
  `true`, and the service re-promotes/keeps foreground. The 15 s timeout bounds it
  (so it is not the unbounded leak of B1), but it does not satisfy "the switching guard
  is always cleared (… pause … stop … queue empty … Cast handoff …)".
- **Smallest fix:** Add `endTimelineSwitchForegroundHold()` to
  `onPlayWhenReadyChanged(playWhenReady = false)`, `pausePlayback`,
  `closePlaybackFromNotification`, `stopPlaybackServiceAndNotification` (or the close/
  `pauseAllPlayersAndStopSelf` helpers), the queue-empty/clear-media-items path, and in
  `onEvents` when `castingNow` becomes true; keep the timeout as a safety net.

---

## Verified fixed behavior (no finding)

- **Case 1 root cause and fix:** In Media3 1.10.1
  `MediaSessionService.onUpdateNotification(session, false)` ->
  `MediaNotificationManager.updateNotification(..., false)` ->
  `updateNotificationInternal(..., false)` calls
  `NotificationManager.notify(...)` + `Util.stopForeground(service, false)`
  (`STOP_FOREGROUND_DETACH`). The old `refreshNotificationActions()` always passed
  `false`, matching the Case 1 log (`FOREGROUND_SERVICE` lost right after the
  favorite-change refresh during the NextQueue switch; next promotion denied with
  `ForegroundServiceStartNotAllowedException`). The new computation keeps `true` while
  playing/engaged, during transient focus loss, while a queue-switch hold is active and
  while playback intent is active; a real paused/ended state passes `false` so Media3's
  normal demotion still happens. The fixer's measurement (`QA_REPORT.md`) reproduces
  the exact Rock Two -> Long Test Chapter NextQueue favorite-change switch under
  background/screen-off/force-idle and reports `FOREGROUND_SERVICE` kept for 6m08s+,
  zero `FGS_START_DENIED`/`SERVICE_TEARDOWN` and zero platform denial/idle-stop lines;
  the code matches that path.
- **NextQueue / switchNamedQueue / Cast handback / hold mechanics:**
  `maybeJumpToNextNamedQueue` begins the hold before launching the async lookup and
  clears it on every early return/failure/cancel through the `switchStarted` flag and
  `finally`; `switchNamedQueue` begins the hold only when `shouldStartPlayback`,
  sets `playWhenReady = true` immediately after `setMediaItems` in the same main-looper
  turn as `applyRepeatSettingsToPlayer`/`setStandardShuffleEnabled`/`prepare`, clears
  on failure/abort/cancel/throw, and the hold is also cleared by
  READY/IDLE/ENDED/playing/error/timeout/destroy. `onUpdateNotification` also upgrades a
  transient non-engaged snapshot (e.g. `STATE_ENDED` between queues) to `true` while
  the hold/intent expects playback. Media3's async provider callback path can still
  recompute `shouldRunInForeground` inside `MediaNotificationManager.onNotificationUpdated`
  and is caught by the existing `SafeMediaNotificationProvider` wrapper when a
  promotion is rejected; during engaged playback it evaluates true.
- **Crossfade / Play again / session recovery audit:** `CrossfadeController` commits
  with the main player's `seekTo` while `playWhenReady` stays true (BUFFERING counts as
  engaged) and uses a separate secondary ExoPlayer that is not the exposed session
  player; `maybeReplayScheduledRepeatAtQueueEnd` returns before clearing
  `playbackIntentActive` and restarts via seek/play; session recovery calls
  `activePlayer.play()` after `prepare()`, setting `playWhenReady` and the intent; all
  remain foreground under the fixed predicate (for Play again/session recovery the
  hold is not needed because the intent/engaged check covers them).
- **Notification-only fallback and close X:** `onNotificationPromotionBlocked`/
  `postNotificationWithoutForeground`/`startForegroundSafely` and
  `SafeMediaNotificationProvider` are untouched; when blocked, manual refresh computes
  `false` (`!foregroundPromotionBlocked`) and `onUpdateNotification` keeps the fallback
  rather than retrying every tick; `notificationClosed` still suppresses every update
  and removes the notification immediately.
- **Thread safety:** new mutable state is main-looper-confined as detailed in the
  checklist; no `@Volatile` needed because `begin`/`end`/timeout, `onEvents`,
  `onPlaybackStateChanged`, `onIsPlayingChanged`, `onPlayerError`, `onDestroy` and all
  coroutine continuations run on `Dispatchers.Main`/`uiHandler`; only the existing
  `latestNotification`/`latestNotificationId` remain volatile.

## Evidence limits

- Static source review plus Media3 1.10.1 bytecode inspection from the local Gradle
  cache and the fixer's recorded QA measurement; no emulator/device was operated, no
  APK was built or installed, and no runtime measurement was invented by this reviewer.
- The fixer's measurement covers the Case 1 queue-end switch and the Classic/Big
  progress-tick code path only by code audit; the transient-focus-then-pause edge in B1
  and Cast handback path were not measured on device (as the fixer's QA_REPORT itself
  notes for Cast and Classic). B1 is derived from the exact code paths and verified
  ExoPlayer no-op pause behavior.
