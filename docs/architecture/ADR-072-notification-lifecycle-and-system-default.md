# ADR-072: Notification Lifecycle and System (MediaStyle) Default

## Status

Accepted (run 5; amended run 12 fw3 for foreground-start hardening, policy unchanged).
Partially supersedes ADR-066: the System media style is the default
notification style again, and the app-visibility lifecycle below governs when any style is
posted. Classic remains available with the layout and close behavior defined by ADR-066.
Related decisions: ADR-045 (session commands), ADR-060 (ghost mode), ADR-064 (configurable
Media3 notification provider) and ADR-065 (custom notification styles).

## Context

The media notification appeared as soon as the app opened, because the restored queue prepared
and the internal MediaController connected. Users expect no media card while they are looking
at the app. They also expect playback to survive swiping the app from recents until they close
it from the notification, and HyperOS/Android 13+ should show the native media card that
Musicolet produces (favorite, previous, play/pause, next, close, progress) instead of the
app-drawn Classic card. The platform also restricts background foreground-service starts on
Android 12+.

## Decision

- `AppVisibility` exposes `isAppContentVisible` (started activities minus opted-out overlays)
  and change listeners; `isUiVisible` keeps its any-activity meaning for the sleep timer and
  autoplay policy. The keyguard player activity opts out so screen-off playback keeps its
  foreground notification.
- `PlaybackService.onUpdateNotification` suppresses the notification and foreground promotion
  while app content is visible. The last activity stop posts and promotes from the Media3
  provider inside the platform grace period; returning to the app removes the notification while
  the started/bound service stays alive. A `pausedNotificationSuppressed` gate keeps the
  notification absent after leaving while paused until the next play intent.
- A refused foreground promotion is reported through `MediaSessionService.Listener` and falls
  back to a notification-only update.
- `onTaskRemoved` keeps playing and promotes the notification for active playback; paused
  sessions and the `stop_when_closed_from_recents` opt-in pause all players, remove the
  notification and stop the service. Close from the notification keeps its existing semantics:
  pause without fade, persist, remove the notification and stop the started service while
  keeping the queue loaded.
- `NotificationStyle.System` is the default (`system` stored value, picker/XML default and
  fallback). Its untouched button layout is `NotificationButtonLayout.SYSTEM_DEFAULT` =
  favorite, previous, play/pause, next, close (compact previous/play/pause/next); an edited
  layout is honored for System and the Small/Big styles. `notification_style_system_migrated`
  moves untouched defaults only, preserving explicit styles and a stored Classic from the run-4
  migration.
- The System provider's repeat action is replaced with a direct `MainActivity` repeat-options
  `PendingIntent`; the app-rendered Custom provider builds the same activity intent directly.
  Classic's fixed layout has no repeat action. Android 12+ notification-trampoline restrictions
  are the reason the action does not start the playback service.
- Android 13+ SystemUI renders the native card from the session media button preferences, not
  from the provider's notification actions. `SystemMediaButtons` builds one ordered list from
  `Preferences.notificationSystemButtonLayout`; `PlaybackService` assigns it to the media
  notification controller on connection and on every button-preference refresh, while
  `SsilencceMediaNotificationProvider` uses the same builder for the notification actions. Android
  Auto keeps `AutoMediaButtons`. SystemUI owns the final card placement and presentation, so the
  preferences request the configured buttons and state rather than guarantee an exact order or
  layout across platforms.
- The native card's repeat action is `Playback.CYCLE_REPEAT`: it cycles only the song-end mode.
  SystemUI sends native-card custom actions to the session, and a session custom action cannot
  open an activity (background activity launch), so the Repeat options sheet is not reachable
  from the native card. The provider notification action keeps its separate direct
  `MainActivity.ACTION_OPEN_REPEAT_OPTIONS` activity `PendingIntent`, which can open the sheet
  outside the session. Favorite requests `SLOT_BACK_SECONDARY` and close requests
  `SLOT_FORWARD_SECONDARY`, each with `SLOT_OVERFLOW` as fallback because the legacy platform
  session only exports back/forward/overflow buttons; Media3's default slots cover
  previous/play-pause/next.
- Classic and Custom providers suspend asynchronous artwork/palette rebuilds while the
  notification is closed or app content is visible, so a late bitmap callback cannot recreate
  the notification. A stale System-provider bitmap callback is swept once after returning to
  the app.
- Run-12 fw3 foreground-start hardening (same visible-UI/closed/paused policy): all three
  Media3 notification providers are wrapped in `SafeMediaNotificationProvider`, which normalizes
  provider callbacks to the main thread, ignores stale callbacks after a style switch, drops
  callbacks while the service suppresses notifications, caches the latest built notification and
  catches `ForegroundServiceStartNotAllowedException` from provider callbacks (Media3 1.10.1 only
  catches rejected promotions on the `MediaSessionService.onUpdateNotification()` future path).
  A rejected promotion degrades to a non-retrying fallback: try a direct typed
  `Util.setForegroundServiceNotification` when the service already has an allowance, otherwise
  post the built notification with `NotificationManager.notify()` and keep the MediaSession
  controls resumable; logs are throttled, the periodic progress refresh pauses retries while
  blocked, and the blocked state resets on visibility changes. `onStartCommand` satisfies the
  background start-foreground obligation for every non-Media3-custom/self-start intent: promote
  with the media notification when it may be shown and exists, otherwise run the deferred secret
  placeholder start/stop handshake; `super.onStartCommand()` is wrapped for a rejected promotion
  from Media3 `stopSelfSafely()`. Media3 custom-action and self-start intents are skipped because
  they carry no new start-foreground obligation. Notification layouts, visibility policy, close
  semantics and provider behavior are unchanged; manifest checks confirm `FOREGROUND_SERVICE`,
  `FOREGROUND_SERVICE_MEDIA_PLAYBACK` and `android:foregroundServiceType="mediaPlayback"` are
  present in the merged manifest.

## Consequences

- No notification or foreground service while the user is in the app; playback still requires a
  foreground service in the background, started from the activity-stop callback (best effort on
  Android 12+; failures leave a notification-only card).
- The notification is rebuilt when the last activity stops, so the first background frame can
  briefly lack artwork while the provider loads it asynchronously.
- Users who explicitly chose Classic keep it; new installs and untouched old defaults get the
  native card. The Classic layout and its close semantics are unchanged.
- Swiping recents while playing keeps the service and notification; swiping while paused removes
  them. The opt-in stop-on-recents behavior still tears down active playback.
- The System style's native card cannot render a custom Up next list, custom background or the
  Classic seek-bar refresh; those remain Classic/Small/Big features.
- Runtime QA on the silent API 36 AVD (installed APK SHA-256 `2395AD88…`) verified three
  lifecycle points: no `com.ssilencce.debug` notification record while app content was visible
  and music was playing; the native System card appearing after leaving to Home while playback
  continued; and pausing on the card followed by a recents swipe removing the notification and
  media session and stopping the service. HyperOS card replacement, a refused foreground
  promotion and the Classic activity-open Close retest remain untested. The native-fix APK
  (`4AEE7EBC…`) shows favorite, previous, play/pause, next and close on the Android 16 card with
  the untouched System layout, and its favorite heart toggles in place and close removes the
  card/session while keeping the queue. The follow-up build (`C1AC59C1…`) applies the explicit
  favorite/close slots and the `CYCLE_REPEAT` native route; with repeat added to the layout it
  changes only the song-end mode and opens no activity. Official silent QA remains pending.

## Related

- ADR-045 (session commands), ADR-060 (ghost mode), ADR-064 (custom media notification
  provider), ADR-065 (custom notification styles), ADR-066 (Classic app-rendered notification).
- `openspec/changes/notification-lifecycle/`, `openspec/changes/notification-plus/`,
  `openspec/changes/classic-upcoming/`, `openspec/changes/fgs-crash-fw12c/`,
  `openspec/changes/docs-sync-fw12c/`.
