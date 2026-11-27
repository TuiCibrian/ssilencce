# Fix Classic Close with the activity open

## Why

Emulator QA BUG-1: with the app activity open, the Classic notification Close pauses playback
but leaves the notification and the started playback service alive. The activity's
`MediaController` keeps `PlaybackService` bound, so Media3's `pauseAllPlayersAndStopSelf()` can
clear the started state but cannot destroy the service; Media3 then keeps/repaints the paused
notification. The swipe-away case already passes because no binding survives.

## What Changes

- Route `Playback.CLOSE_NOTIFICATION` through a close-specific path instead of the inherited
  `pauseAllPlayersAndStopSelf()`: pause all active players immediately (also arming the existing
  no-auto-resume policy), persist the paused queue/position without the debounce, remove the
  foreground notification explicitly, and call `stopSelf()`.
- Gate Media3 notification refreshes while the user has closed the notification by overriding
  `MediaSessionService.onUpdateNotification(session, foregroundRequired)`. The Classic provider
  also suspends late asynchronous artwork/palette rebuilds in that state.
- Clear the gate on the next play intent and request a notification refresh, so explicit later
  playback restores the notification and playback normally.
- Ordinary pause, sleep-timer stop and stop-when-swiped-from-recents behavior are unchanged.
