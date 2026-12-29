# Re-review 3 foreground/audio-focus fixes (fw12e)

## Why

`rereview3-fw12e` found two blockers in the previous Case 1 foreground fix:

- **B1:** after a transient audio-focus pause, an explicit pause or a permanent focus loss while the
  player is already paused makes ExoPlayer's `updatePlayWhenReady(false, USER_REQUEST)` a no-op
  with no `onPlayWhenReadyChanged` callback. `PlaybackService.playbackIntentActive` stayed true and
  `isPlaybackForegroundExpected()` treated bare `playbackIntentActive` (and bare
  `isInTransientFocusLoss`) as foreground-eligible, so the service could keep the FGS forever while
  paused, keep the persisted `wasPlaying`/session marker active, and never follow normal paused
  demotion. A transient loss while already paused (without armed auto-resume) had the same
  foreground retention.
- **B2:** `timelineSwitchForegroundHold` was only cleared on READY/IDLE/ENDED/playing/error,
  switch failure/cancellation, `onDestroy` and the 15 s timeout. Pause, close, stop, terminal empty
  timeline and Cast start (local->remote) did not clear it, so a hold could survive up to 15 s
  while paused/stopped/empty/casting.

## What Changes

- `AudioFocusController`:
  - `isResumeArmedAfterTransientLoss` (`transientLoss && resumeOnGain`) distinguishes a genuine
    transient pause that will auto-resume on gain from a bare transient loss while paused.
  - `onUserPause(cause)` now notifies the service when explicit pause lands while the player is
    already paused; `AUDIOFOCUS_LOSS` does the same when `playWhenReady` was already false.
  - New optional `onPlaybackIntentRevoked(cause)` seam; no other controller behavior changed.
- `PlaybackService`:
  - `isPlaybackForegroundExpected()` requires a non-empty timeline and accepts only engaged
    playback, `playbackIntentActive` together with `playWhenReady` or armed transient resume, or
    the timeline-switch hold. `isPlaybackActive()` uses the same armed-resume condition.
  - `revokePlaybackIntentWhilePaused(cause)` clears `playbackIntentActive`, records a
    `PAUSE` diagnostic with `reason=noop_pause ... intent_revoked=true`, clears the diagnostics
    session marker, persists `markNotPlaying()` + `saveState()`, clears the hold and issues the
    same normal notification demotion update Media3's paused timeout would issue.
  - `timelineSwitchForegroundHold` now also clears on `onPlayWhenReadyChanged(false)`, the
    `AdvancedForwardingPlayer` pause-intent seam, `pausePlayback`, `pausePlaybackForClose`,
    `closePlaybackFromNotification`, `stopPlaybackServiceAndNotification`, sleep-timer service
    quit, terminal empty timelines (`onTimelineChanged`, `onEvents` empty count,
    `clearMediaItems()` branch), Cast start local->remote in `onEvents`, and the no-op revoke
    helper. READY/playing/switch failure/Cast handback hold and the 15 s safety timeout remain.
- No settings, strings, UI, Room schema or version changes; all three flavors compile.
