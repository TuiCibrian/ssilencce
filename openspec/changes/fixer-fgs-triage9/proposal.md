# Fixer FGS triage 9

## Why

QA evidence `R9-F2-2` recorded a cold SystemUI media-key start that raised
`Context.startForegroundService() did not then call Service.startForeground()` for
`com.ssilencce.playback.PlaybackService` (caller `com.android.systemui`). The current
app-visible notification gate suppresses the media3 notification update, so the service never
promotes itself while the app UI is visible.

## What Changes

- `PlaybackService.onStartCommand` recognises a media-button start
  (`Intent.ACTION_MEDIA_BUTTON`) while `AppVisibility.isAppContentVisible` and satisfies the
  platform foreground-start requirement with a deferred placeholder notification, then leaves the
  foreground state immediately.
- The visible-UI notification policy, close/stop semantics and queue/active-named behavior are
  unchanged.
- No runtime PASS is claimed: the exact QA reproduction remains pending.
