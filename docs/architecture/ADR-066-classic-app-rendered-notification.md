# ADR-066: App-Rendered Classic Notification on Android 13+

## Status

Accepted. Partially supersedes ADR-065: the System media style is no longer the default, and the
Classic default is not subject to the Android 13+ custom-layout replacement. The Small/Big custom
styles and the System option remain as ADR-065 described. Partially superseded by ADR-072: System
is the default again and the app-visibility lifecycle governs when any style is posted; the
Classic layout and close behavior below remain in force.

## Context

Android 13 replaced `MediaStyle` media notifications with a System UI media-controls card.
Media3's `MediaNotification.Provider` output is wrapped in `MediaStyle`, and the platform
(`Notification.isMediaNotification()` = media style + session token) hands the card to System UI,
so custom media RemoteViews are ignored there. The product owner wants a Musicolet-like
notification whose layout the app fully controls on Android 13+ (including HyperOS/POCO), with
art, favorite, seek bar, close and centered transport controls, and wants it as the default.

## Decision

Add `NotificationStyle.Classic` and `ClassicMediaNotificationProvider`. It posts a normal
notification built with `NotificationCompat` + `DecoratedCustomViewStyle` and explicit
`setCustomContentView` / `setCustomBigContentView` RemoteViews; it never applies `MediaStyle`
(and therefore no session token through the style). The MediaSession stays alive, so Bluetooth,
headset buttons, Android Auto, widgets and session commands are unaffected.

Favorite reuses `Playback.TOGGLE_FAVORITE`; close reuses `Playback.CLOSE_NOTIFICATION`. Close is a
deliberate teardown rather than an ordinary pause: it pauses without fade, persists the paused
queue and position through `PersistentStorage.persistStateNow()`, removes the foreground
notification, stops the started service and suppresses Media3 notification repaints until the
next play intent. Android cannot destroy a service while an activity is bound to it, so the
activity-open case leaves only the paused service instance alive; the activity stays open paused
and the next explicit play restores the notification. The content intent opens the player, the
delete intent is the Media3 notification-dismissal intent, and `VISIBILITY_PUBLIC` keeps it on the
lock screen.

The seek bar is a `RemoteViews#setProgressBar` refreshed by `PlaybackService` at most once per
second, only while the active player is playing and the screen is interactive; a dynamic
screen on/off receiver restarts or stops the tick. Artwork and palette follow the existing
asynchronous caches; ghost mode masks title, artist and artwork; the existing notification
background setting (theme, cover palette, custom color) drives contrast-safe colors.

Classic becomes the default via the style's stored value, the picker entry order and the XML
default, plus a one-time migration that moves a stored `system` (the old default) to `classic`
and preserves every other explicit style. Classic uses a fixed button layout; the existing
button-arrangement, replace-close and always-expanded preferences stay available for the other
styles.

## Consequences

- Classic renders on API 33-36 because it is a regular custom-view notification, not a media
  notification. Run-2 emulator QA verified the expanded/collapsed layout, favorite toggle,
  paused progress and swipe-away Close on the pre-fix APK.
- The activity-open Close defect found by that QA pass is fixed in source (foreground/started
  state stopped, notification removed, paused queue persisted). The fixed-APK retest was blocked
  by repeated host qemu access-violation crashes, so the user-visible fixed behavior remains
  pending runtime verification; it is not a runtime PASS.
- While Classic is selected the app does not provide the System UI media-controls card/Quick
  Settings media player for that notification; the MediaSession itself still serves media
  buttons, Bluetooth, Android Auto and widgets. Selecting "System media player" restores it.
- The app is responsible for the progress refresh, highlight/contrast, accessibility
  descriptions and 1 Hz update budget; the loop stops on pause, screen off, style change or
  service destroy.
- A plain custom-view notification shows the system notification header above the custom
  content; the chosen `DecoratedCustomViewStyle` keeps that decoration consistent across
  Android versions instead of relying on undocumented header-less behavior.
- New notification actions must be added to the provider's RemoteViews binding and to the
  session command surface.

## Related

- ADR-045 (session commands), ADR-060 (ghost mode), ADR-064 (custom media notification
  provider), ADR-065 (custom notification styles).
- `openspec/changes/notification-classic/`, `openspec/changes/qa-close-notification/`.
