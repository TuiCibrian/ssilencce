# Documentation delta — fixer-rereview3-fw12e

No maintained docs, AGENTS.md or ADRs were edited. Exact incremental deltas for the docs-sync pass.

## Root causes (for docs / future debugging)

- **B1 stale playback intent after no-op pause/permanent focus loss:** after a transient focus
  pause `AudioFocusController` sets `transientLoss=true, resumeOnGain=true` and pauses the local
  `exoPlayer` directly. `PlaybackService.onPlayWhenReadyChanged(false)` keeps
  `playbackIntentActive=true` because the pause is transient. If the user explicitly pauses or a
  permanent `AUDIOFOCUS_LOSS` arrives while the player is already paused, ExoPlayer 1.10.1
  `updatePlayWhenReady(false, USER_REQUEST)` early-returns (playWhenReady/suppression/reason
  unchanged) and emits no second `onPlayWhenReadyChanged`, so the service never cleared
  `playbackIntentActive`, its diagnostics session marker or persisted `wasPlaying`. The previous
  fixer predicate treated bare `playbackIntentActive` (and bare `isInTransientFocusLoss`) as
  foreground-eligible: Media3's paused foreground timeout called `onUpdateNotification(session,
  false)`, the override upgraded it back to `true`, no further timeout was scheduled and the FGS
  stayed forever while paused. A transient loss arriving while already paused with no auto-resume
  had the same issue.
- **B2 hold lifecycle gaps:** `timelineSwitchForegroundHold` was only cleared on
  READY/IDLE/ENDED/playing/error, switch failure/cancel, `onDestroy` and its 15 s timeout, so a
  pause, close, stop, terminal empty timeline (`clearMediaItems()` on already-ENDED), or Cast start
  (local->remote) could leave the hold active up to 15 s.

## Contract / source fix summary (for CODE_MAP.md and AGENTS.md)

- `playback/AudioFocusController.kt`: new `isResumeArmedAfterTransientLoss` (`transientLoss &&
  resumeOnGain`); `onUserPause(cause)` now signals no-op explicit pause while `!player.playWhenReady`;
  permanent `AUDIOFOCUS_LOSS` signals when `playWhenReady` was already false; optional
  `onPlaybackIntentRevoked(cause)` callback. Genuine transient pause/auto-resume on GAIN unchanged.
- `playback/PlaybackService.kt`:
  - `isPlaybackForegroundExpected()` requires `activePlayer.mediaItemCount > 0` and returns true
    only for engaged READY/BUFFERING with `playWhenReady`, `playbackIntentActive` together with
    `playWhenReady` or armed transient resume, or `timelineSwitchForegroundHold`.
    `isPlaybackActive()` uses `playWhenReady || (playbackIntentActive &&
    isTransientFocusResumePending)`.
  - `revokePlaybackIntentWhilePaused(cause)` is wired to `AudioFocusController.onPlaybackIntentRevoked`:
    clears hold + `playbackIntentActive`, logs `PAUSE` with
    `reason=noop_pause transient_focus=false intent_revoked=true`, calls
    `PlaybackDiagnostics.setSessionActive(false)`, `persistentStorage.markNotPlaying()` +
    `saveState()` and `refreshNotificationActions()` so the paused service follows the same normal
    Media3 demotion update as its timeout, immediately.
  - `timelineSwitchForegroundHold` is now also cleared on `onPlayWhenReadyChanged(false)`, the
    `player.onPlaybackIntent(false)` seam, `pausePlayback`, `pausePlaybackForClose`,
    `closePlaybackFromNotification`, `stopPlaybackServiceAndNotification`, sleep-timer service
    quit, terminal empty timeline (`onTimelineChanged` `timeline.isEmpty`, `onEvents`
    `mediaItemCount == 0`, `clearMediaItems()` completion branch), Cast start
    (`!lastObservedCasting && castingNow` in `onEvents`) and the no-op revoke helper. The remote->
    local Cast handback, NextQueue/`switchNamedQueue` hold bridging and READY/playing hold clear are
    preserved; the 15 s runnable remains a safety net only.
  - No new settings, strings, UI, Room columns or version changes.

## `docs/FEATURES.md`

Update the existing Section 1 bullet **"Foreground continuity across background queue switches"**
(or append to it):

- Paused/revoked states stay out of the foreground: an explicit pause or permanent focus loss
  while already paused under a transient audio-focus loss revokes the stale play intent and
  persisted was-playing state, and the service follows Media3's normal paused demotion (also when
  a transient loss arrives without armed auto-resume). The timeline-switch foreground hold is
  cleared on real pause/close/stop, terminal empty queue, Cast start and destruction, not only by
  its safety timeout; genuine transient focus pause with auto-resume still keeps the foreground
  and resumes on gain. ADR-072, ADR-089.

## `docs/CODE_MAP.md`

Update the `playback/PlaybackService.kt` entry responsibilities/notes with:

- `isPlaybackForegroundExpected()` requires a non-empty timeline; accepts engaged playback,
  `playbackIntentActive` only with `playWhenReady` or armed transient focus resume, or
  `timelineSwitchForegroundHold`. `AudioFocusController.onPlaybackIntentRevoked` invokes
  `revokePlaybackIntentWhilePaused` for explicit no-op pause/permanent loss while paused (clears
  intent, diagnostics session marker, persisted was-playing state, logs `PAUSE
  reason=noop_pause...intent_revoked=true` and refreshes notification for normal paused
  demotion). Hold clears also cover pause/close/stop/sleep-timer quit, wrapper pause intent,
  terminal empty timeline, Cast start and destroy; Cast handback/NextQueue/queue-switch bridging
  and 15 s safety timeout remain.

Update the `playback/AudioFocusController.kt` entry with:

- `isResumeArmedAfterTransientLoss` and `onPlaybackIntentRevoked(cause)` seam: explicit no-op
  `onUserPause` while the player is already paused and permanent `AUDIOFOCUS_LOSS` with
  `playWhenReady=false` notify the service because ExoPlayer emits no second
  `onPlayWhenReadyChanged`; genuine transient pause still resumes on `AUDIOFOCUS_GAIN`.

## `AGENTS.md`

In the `playback/PlaybackService.kt` bullet append:

- Foreground expectation requires active `playWhenReady`/engaged playback or armed transient focus
  resume (a bare paused intent or transient loss no longer keeps the FGS); explicit no-op pause or
  permanent focus loss while paused revokes `playbackIntentActive`, clears the diagnostics session
  and persisted `wasPlaying` and follows normal paused demotion; the timeline-switch hold also
  clears on pause/close/stop/no-op revoke/empty timeline/Cast start and keeps NextQueue/queue-switch
  /Cast-handback bridging plus the 15 s safety timeout.

In the `playback/AudioFocusController.kt` summary mention the optional
`onPlaybackIntentRevoked(cause)` no-op pause/permanent-loss notification seam.

## `docs/MISSING_FEATURES.md`

No change.

## `docs/agents/domain.md`

No change (no new ADR required).

## Decisions

- Kept `foregroundPromotionBlocked` fallback and provider wrapper behavior unchanged.
- After revoking a no-op pause intent, the service calls `refreshNotificationActions()` directly
  (same `onUpdateNotification(session, false)` path Media3's paused timeout uses) so the normal
  demotion happens immediately (`PAUSE`/FGS evidence in QA_REPORT) rather than waiting up to 2 min.
- Did not add polling, timers or wakelocks; the existing one-shot 15 s hold timeout remains a
  safety net only.
- Cast start and terminal empty queue hold clears are verified by source audit (not reproducible
  on this AVD without a Cast receiver/clear-queue UI action); pause/stop/close teardown paths are
  source-audited plus device pause/NextQueue/focus measurements.
- Old QA cases 2-5 remain accepted except the directly impacted focus path (genuine transient
  pause/resume) which was re-measured in Case C; Case 1 background switch preservation was
  re-measured in Case E.
