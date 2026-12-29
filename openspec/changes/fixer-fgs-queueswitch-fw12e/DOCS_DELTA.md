# Documentation delta — fixer-fgs-queueswitch-fw12e

Per fw12e rules this worker did not edit `docs/`, `AGENTS.md` or create an ADR. Apply the
following additions in the docs-sync pass.

## Root cause (record for docs / future debugging)

- `PlaybackService.refreshNotificationActions()` called
  `onUpdateNotification(session, startInForegroundRequired = false)`. In Media3 1.10.1
  `MediaSessionService.onUpdateNotification(session, false)` calls
  `MediaNotificationManager.updateNotification(session, false)` ->
  `updateNotificationInternal(..., false)` -> `NotificationManager.notify(...)` +
  `Util.stopForeground(service, false)` (`STOP_FOREGROUND_DETACH`). That removes the service from
  the foreground state (notification loses `FOREGROUND_SERVICE`, uid drops from
  `FOREGROUND_SERVICE` to `SERVICE`) while playback continues in the background. The next Media3
  notification refresh computes `shouldRunInForeground = true` and calls
  `ContextCompat.startForegroundService(...)` from the background, which Android 12+ rejects with
  `ForegroundServiceStartNotAllowedException`; the app's fallback posts a non-FGS notification and
  ActivityManager later stops the idle background service (`Stopping service due to app idle`,
  `SERVICE_TEARDOWN playback_active=true`).
- QA Case 1 trigger: after the natural `NextQueue` switch to the Music queue item 48 ("Long Test
  Chapter", mediaId 138, which is in Favorites), `onMediaItemTransition` ->
  `updateWidgets(force = true)` -> `buildPlaybackState()` saw `currentSongIsFavorite` change
  (old song "Rock Two" was not favorite) and called `refreshNotificationActions()` at
  ~19:17:31.8. The same defect affected every background manual refresh: Classic/Big notification
  progress ticks (`notificationProgressRunnable`, every 1 s), seek discontinuities, shuffle and
  favorite changes and notification preference changes.
- The player did **not** pass through `STATE_IDLE`: the platform `STOPPED(1)` observed during the
  switch is Media3's mapping of `Player.STATE_ENDED` (`LegacyConversions`); `STATE_IDLE` maps to
  `STATE_NONE(0)`. The transition was `STATE_ENDED` -> `STATE_BUFFERING` -> `STATE_READY`.

## Fix summary (for docs/CODE_MAP.md and AGENTS.md)

- `PlaybackService.refreshNotificationActions()` now passes
  `shouldKeepForegroundForNotificationRefresh()` instead of `false`: foreground is kept while
  playback is engaged (`playWhenReady` and READY/BUFFERING), in a transient audio-focus pause,
  with active playback intent or during a timeline-switch hold; it never retries a promotion
  while `foregroundPromotionBlocked`; a real pause or ended queue keeps passing `false` so
  Media3's normal 2-minute foreground timeout still demotes the service.
- `PlaybackService.onUpdateNotification()` upgrades Media3's
  `startInForegroundRequired = false` to `true` while `isPlaybackForegroundExpected()` (engaged,
  transient focus loss, active playback intent or `timelineSwitchForegroundHold`), so a transient
  non-engaged controller snapshot cannot detach the service.
- `timelineSwitchForegroundHold` (bounded 15 s safety runnable, cleared on READY/playing,
  IDLE/ENDED, player error, hold failure and `onDestroy`; no polling/wakelocks) is set by
  `maybeJumpToNextNamedQueue()` (queue-end `NextQueue` resolution), `switchNamedQueue()` before
  `setMediaItems` when playback continues, and `onEvents()` when `isCasting` transitions from
  remote to local (Cast handback).
- `switchNamedQueue()` sets `player.playWhenReady = true` immediately after `setMediaItems` in
  the same main-looper turn as repeat/shuffle setup and `prepare()`, keeping the play intent
  continuous across the replacement; it still clears the hold on validation failure, aborted
  switch, error or cancellation.
- Crossfade audit: `CrossfadeController` commits with the main player's `seekTo` (no timeline
  replacement; `playWhenReady` stays true and `BUFFERING` counts as engaged) and uses a separate
  secondary ExoPlayer that is not the session player; no idle gap or foreground drop path, and
  the engaged guard covers transient updates. Play again restart uses `seekTo` + `play()` in the
  queue-end handler (no timeline replacement) and session recovery sets items/prepares/plays in
  the same restore callback; both are covered by the engaged guard and Media3's pending timeout.
- No new settings, preference keys, strings, UI or Room schema changes; no version change.

## Decisions

- Kept `foregroundPromotionBlocked` fallback behavior unchanged: if a real background promotion
  was already denied, Media3's retry path and `SafeMediaNotificationProvider`/`onNotificationPromotionBlocked`
  fallback remain, and manual refreshes do not attempt a new promotion while blocked.
- Foreground hold timeout is 15 s (safety only; normally cleared by READY/playing or
  IDLE/ENDED/error).
- No new ADR: this is a bug fix consistent with ADR-072 (notification lifecycle) and ADR-089
  (playback interruption resilience); `docs/agents/domain.md` needs no change.

## `docs/FEATURES.md`

Add to Section 1 (Playback & Audio), near the existing background-start resilience / playback
diagnostics bullets:

- **Foreground continuity across background queue switches**: automatic `Next Queue` chain
  transitions, manual saved-queue switches and Cast handback keep the playback service in the
  foreground across the timeline replacement; manual notification refreshes (progress ticks,
  seek, shuffle/favorite/preference changes) no longer detach the foreground service while
  playback continues in the background. No `FGS_START_DENIED` / service-idle teardown occurs when
  a natural queue end switches queues with the screen off and the device force-idled. ADR-072,
  ADR-089.

## `docs/CODE_MAP.md`

Update the `playback/PlaybackService.kt` entry (Responsibilities / Notes) with:

- `refreshNotificationActions()` passes the computed foreground requirement instead of `false`;
  `onUpdateNotification()` keeps `startInForegroundRequired=true` while playback is expected in
  the foreground (engaged READY/BUFFERING with playWhenReady, transient audio-focus loss, active
  playback intent, or `timelineSwitchForegroundHold`); the bounded 15 s timeline-switch hold
  covers `maybeJumpToNextNamedQueue()`, `switchNamedQueue()` and Cast handback (`onEvents`), and
  `switchNamedQueue()` sets `playWhenReady=true` right after `setMediaItems` before
  repeat/shuffle setup and `prepare()`. Manual notification refreshes in the background never
  call Media3 with `startInForegroundRequired=false` while playback is active.

## `AGENTS.md`

In the `playback/PlaybackService.kt` bullet of the Repository Code Map, append:

- Manual notification refreshes and timeline replacements while playing (NextQueue chain, saved
  queue switch, Cast handback) never let Media3 detach the foreground service: refreshes compute
  the foreground requirement, `onUpdateNotification` keeps foreground while playback is expected
  (including a bounded 15 s timeline-switch hold cleared on READY/playing or failure), and
  `switchNamedQueue` keeps `playWhenReady` set across `setMediaItems` + `prepare` in one looper
  turn.

## `docs/MISSING_FEATURES.md`

No change.

## `docs/agents/domain.md`

No change (no new ADR).
