# fgs-crash-fw12c — foreground-service start crashes and detached quick-search callbacks

## Why

The release build crashes on the POCO C75 (HyperOS 3 / Android 16, SDK 36) with
`android.app.ForegroundServiceStartNotAllowedException: startForegroundService() not allowed due
to mAllowStartForeground false: service com.ssilencce/.playback.PlaybackService`, including while
the app is in the background. The crash screen shows the exception rethrown through
`Parcel.createException`, and background deaths are reported as `SIGNALED status 9` because the
crash handler cannot display its activity.

Two earlier detached-view crashes are also in scope: `AbsMainActivityFragment.getMainActivity`
called from a `QuickSearchHost.searchFieldBottomInset` / `applyMargins` callback after the
fragment is detached.

## Root causes

1. **Uncaught Media3 async notification callbacks.** Media3 1.10.1 catches
   `ForegroundServiceStartNotAllowedException` only for the `MediaSessionService.onUpdateNotification()`
   future path. A provider callback (`DefaultMediaNotificationProvider`'s asynchronous bitmap
   future — the default System style — and the custom/classic artwork, palette and per-song-color
   `rebuild()` callbacks) reaches `MediaNotificationManager.onNotificationUpdated()` directly.
   That calls `startForeground()` → `ContextCompat.startForegroundService()` on the playback
   service with no catch. When the app is in the background / not allowed to start a foreground
   service, the exception propagates on the main thread to the crash handler.
   This also bypassed the visible-UI/closed/paused notification gate and could re-post a hidden
   notification.
2. **Listener fallback retried the rejected promotion.** `PlaybackService.onForegroundStartBlocked()`
   called `super.onUpdateNotification(session, false)`. `MediaNotificationManager` recomputes
   `shouldRunInForeground(false)` as `true` while a session is playing/ready, so the fallback
   called `startForeground()`/`startForegroundService()` again, failing again and posting another
   listener callback — an endless main-thread retry loop (and battery/AMS churn) on background
   resume paths (audio-focus regain, resume-on-connect, session recovery, queue/crossfade
   transitions, Cast, playback resumption).
3. **Incomplete startForegroundService handshake.** The run-9 handshake only handled
   `ACTION_MEDIA_BUTTON` while the app UI was visible. MediaButtonReceiver, notification play
   actions and widget `PendingIntent.getForegroundService` actions can start the service in the
   background too, and widget Next/Previous use custom service actions. A start that suppresses
   the real notification (visible UI, closed notification, paused background) or whose Media3
   promotion is rejected left the platform foreground-start obligation unfulfilled
   (`ForegroundServiceDidNotStartInTimeException` / ANR).
   `stopSelfSafely()` in Media3 can also call `startForeground()` uncaught from `onStartCommand()`.
4. **Detached quick-search callbacks.** `QuickSearchHost` posted margin runnables, observed
   LiveData and registered an activity IME frame listener that called the fragment's
   `navigationHeightProvider` (`mainActivity` → `requireActivity()`) and `fragment.resources`
   after the fragment was detached or its view destroyed. `AbsRecyclerViewFragment` and
   `SearchFragment` had the same `mainActivity` access in `snapshotFlow`/inset callbacks.

## What Changes

- Wrap every installed Media3 notification provider in a new
  `SafeMediaNotificationProvider`: dispatch provider callbacks on the main thread, drop them while
  the service notification must stay hidden (visible UI, closed notification, paused background),
  cache the latest built notification, and catch a rejected foreground promotion from the
  callback path so it degrades through the service fallback instead of crashing.
- Replace the retrying `onForegroundStartBlocked()` fallback with a non-retrying one: try a direct
  typed `startForeground()` (allowed when the service already has a foreground-start allowance),
  otherwise post the built media notification with `NotificationManager.notify()` so the media
  session and controls stay reachable. Stop the per-second progress refresh while promotion is
  blocked, and reset the blocked state on visibility changes.
- Broaden the `onStartCommand` foreground-start handshake to all non-Media3-custom/self-start
  intents: use the current media notification when it may be shown, otherwise run the deferred
  secret placeholder start/stop; catch a rejected `startForeground()` from `super.onStartCommand()`
  (Media3 `stopSelfSafely()`).
- Harden `QuickSearchHost`, `AbsRecyclerViewFragment` and `SearchFragment` so asynchronous
  margin/inset/IME callbacks resolve the host activity safely and bail out when the fragment is
  detached or its view is destroyed.
- No notification redesign, no preference/schema changes, no new flavor behavior.
