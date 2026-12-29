# Foreground-safe notification refreshes and timeline switches (fw12e)

## Why

Case 1 of `qa-playback-fw12e` failed: with the app backgrounded, screen off and deep idle
(`deviceidle force-idle`), a natural queue end with `queue_end = NextQueue` switched to the next
saved queue, the notification lost `FOREGROUND_SERVICE`, the service uid fell from
`FOREGROUND_SERVICE` to `SERVICE`, the next foreground promotion was rejected with
`ForegroundServiceStartNotAllowedException`, and ActivityManager stopped the idle background
service about one minute later (`SERVICE_TEARDOWN playback_active=true`).

Root cause: `PlaybackService.refreshNotificationActions()` called
`onUpdateNotification(session, startInForegroundRequired = false)`. Media3 interprets `false` as
`stopForeground(STOP_FOREGROUND_DETACH)` (`MediaNotificationManager.updateNotificationInternal`),
even while playback continues in the background. In the QA repro the queue switch selected a
favorite song, so `buildPlaybackState()` detected the favorite-state change and called
`refreshNotificationActions()` right after the timeline replacement; the same path also runs for
Classic/Big notification progress ticks every second, seek updates, shuffle/favorite changes and
preference changes in the background. Once detached, the next Media3 notification update tried to
re-promote the service from the background and was denied. (The player never passed through
`STATE_IDLE`: the platform `STOPPED(1)` state is Media3's mapping of `Player.STATE_ENDED`;
`STATE_IDLE` maps to `STATE_NONE(0)`.)

## What Changes

- `refreshNotificationActions()` now computes the foreground requirement instead of passing
  `false`: keep the foreground while playback is engaged (READY/BUFFERING with playWhenReady),
  in a transient audio-focus pause, with active playback intent, or during a timeline switch that
  keeps playback; never re-promote while a promotion is already blocked; stay `false` for a real
  pause or ended queue so Media3's normal foreground timeout still demotes the service.
- `onUpdateNotification()` guards Media3's own updates: while playback is expected to stay in the
  foreground, a `startInForegroundRequired=false` snapshot is upgraded to `true` so a transient
  non-engaged snapshot cannot detach the service.
- A bounded `timelineSwitchForegroundHold` (15 s safety timeout, cleared when the new timeline is
  READY/playing or on IDLE/ENDED/error, no polling/wakelocks) covers the queue-end `NextQueue`
  resolution, `switchNamedQueue` and Cast handback (`isCasting` true -> false in `onEvents`).
- `switchNamedQueue` sets `playWhenReady = true` immediately after `setMediaItems` (same main
  looper turn as repeat/shuffle setup and `prepare()`) so the session never reports a
  paused/ended timeline between the old and new queue.
- Crossfade audit: crossfade commits via the main player's `seekTo` (no timeline replacement,
  playWhenReady stays true and BUFFERING counts as engaged) and a separate secondary ExoPlayer
  that is not the session player, so it has no idle gap or foreground drop path; the engaged
  guard covers any transient update.
- No settings, strings, UI, Room schema or version changes.
