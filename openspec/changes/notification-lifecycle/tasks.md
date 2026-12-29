# Tasks

- [x] Add visibility listeners and non-UI activity exclusion to `AppVisibility`.
- [x] Gate `PlaybackService.onUpdateNotification` on app visibility; post/promote on the last
      activity stop and remove when the app returns.
- [x] Handle `ForegroundServiceStartNotAllowedException` via `MediaSessionService.Listener` with a
      notification-only fallback.
- [x] Keep playback on task removal while playing; stop and remove everything when paused or when
      `stop_when_closed_from_recents` is enabled. Suspend provider rebuilds during teardown.
- [x] Make System the default notification style and migrate untouched old defaults only.
- [x] Add the System default button order (favorite, previous, play/pause, next, close) while
      keeping the configurable layout for users who edited it.
- [x] Allow Classic/Custom providers to suspend late artwork rebuilds while the UI is visible.
- [x] Exclude the lock-screen player activity from the "app UI visible" signal so the foreground
      notification survives screen-off playback.
- [x] Update notification settings strings/array order for the new default.
- [x] Compile gate passes.
