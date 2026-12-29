# progress-refresh-r11

## Why

Reopening the app after playing/pausing with media keys in the background left Now Playing
(Elapsed time, seek bar and current lyric line) on the stale position from before leaving the app
(UI 4:17, session 4:25). `PlayerViewModel.setMediaController` only published the controller's
position/duration while one of the flows was still `C.TIME_UNSET`, so a reconnected controller
kept the old values; while paused the progress observer never runs to correct them.

## What Changes

- `PlayerViewModel.setMediaController` publishes the connected controller's current
  `contentPosition` and `contentDuration` on every new controller connection, regardless of the
  previous flow values. `contentDuration` keeps `C.TIME_UNSET` for an empty timeline or unknown
  duration; no polling/timer is added while paused.
