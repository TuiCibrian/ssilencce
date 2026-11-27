# Docs delta — notification-classic

## `docs/FEATURES.md`

Replace the **Notification styles** bullet (currently in section 9, line ~151) with:

```
- **Notification styles** - Classic (default), System media player, Small, Big simple and Big with
  upcoming songs. Classic is drawn entirely by the app as a plain custom-view notification (no
  `MediaStyle`), so Android 13+ renders it instead of the system media-controls card: artwork,
  title and artist/album, then favorite / progress with elapsed and total time / close, then
  previous / play-pause centered / next; the collapsed view keeps artwork, title and
  previous/play-pause/next/close. Favorite reuses the session favorite toggle and close reuses the
  Close notification command (pauses, persists and stops the service). The seek bar refreshes at
  most once per second while playing and the screen is interactive, and stops when paused or the
  screen turns off. Backgrounds can follow the app theme, the cover palette or a custom color.
  The System style keeps the Media3 media-controls notification; Small/Big styles keep the custom
  Media3 RemoteViews provider and remain subject to the Android 13+ system media replacement.
  Always-expanded applies to the Big styles; Classic has a fixed button layout. A one-time
  migration moves users of the old default (`system`) to Classic while preserving explicit
  Small/Big choices.
```

Append to the **Media notification** bullet (currently line ~150), at the end:

```
  The configurable button arrangement applies to the System and Small/Big styles; Classic uses
  its fixed layout described under Notification styles.
```

## `docs/MISSING_FEATURES.md`

Replace the section 11 bullet:

```
- Android 13 and later may ignore custom notification layouts and show the system media
  controls instead; the custom styles apply only where the platform honors custom media
  RemoteViews.
```

with:

```
- The Classic style is rendered by the app as a plain custom-view notification (no `MediaStyle`)
  and is therefore honored on Android 13 and later, including HyperOS/POCO. The opt-in Small /
  Big simple / Big with upcoming songs styles still depend on the platform honoring custom media
  RemoteViews, so Android 13+ may show the system media controls for those styles.
```

Update Appendix A section 15 (Media notifications) paragraph:

```
- ssilencce: custom Media3 notification provider with configurable compact/expanded buttons
  (previous, next, play/pause, favorite, FF, RW, close, shuffle, repeat), a favorite toggle,
  Close/Add-to-playlist replacement and an optional lock-screen artwork broadcast; opt-in
  Small / Big simple / Big with upcoming songs custom RemoteViews styles add a seek bar,
  always-expanded and theme / cover-palette / custom notification backgrounds. Android 13+
  may use system media controls instead of the custom layouts. Custom notification sizes/styles,
  notification background colors and upcoming songs remain missing from the system style; the
  system media style cannot render an upcoming list.
```

with:

```
- ssilencce: Classic (default) app-rendered notification with artwork, favorite, seek bar,
  close and previous/play-pause/next that is honored on Android 13+; plus a custom Media3
  notification provider with configurable compact/expanded buttons (previous, next, play/pause,
  favorite, FF, RW, close, shuffle, repeat), a favorite toggle, Close/Add-to-playlist
  replacement and an optional lock-screen artwork broadcast; opt-in Small / Big simple / Big
  with upcoming songs RemoteViews styles add a seek bar, always-expanded and theme /
  cover-palette / custom notification backgrounds, and still depend on the platform honoring
  custom media RemoteViews (Android 13+ may show system media controls for them). The system
  media style cannot render an upcoming list or a custom background.
```

## `docs/CODE_MAP.md`

Add an entry after `playback/notification/CustomLayoutMediaNotificationProvider.kt`:

```
#### `playback/notification/ClassicMediaNotificationProvider.kt`
- Purpose: Default app-rendered notification style ("Classic").
- Responsibilities: Builds the expanded/collapsed RemoteViews notification for
  `NotificationStyle.Classic`; plain `DecoratedCustomViewStyle` + custom content views (no
  MediaStyle) so Android 13+ honors it; favorite/close/transport pending intents through the
  Media3 action factory; async cached artwork and cover-palette colors; ghost-mode masking;
  ongoing flag while playing; delete intent and session content intent.
- Inputs: `MediaSession`, `MediaNotification.ActionFactory`, favorite state provider, seek
  availability provider, notification channel id/name, notification id provider.
- Outputs: `MediaNotification` with the Classic RemoteViews notification.
- Dependencies: Media3 session, `NotificationCompat`, `PaletteProcessor`, `Preferences`,
  `NotificationBackgroundMode`, layouts `notification_classic.xml` /
  `notification_classic_small.xml`.
- Consumed by: `PlaybackService.applyNotificationStyle`.
- Related files: `CustomLayoutMediaNotificationProvider.kt`,
  `SsilencceMediaNotificationProvider.kt`, `core/model/player/NotificationStyle.kt`.
```

Add to the `PlaybackService.kt` entry (Responsibilities): mention three notification providers,
the Classic seek-bar screen-interactive gate and its screen on/off receiver.

Add to the `core/model/player/NotificationStyle.kt` entry: `Classic` value, default
`supportsAlwaysExpanded`, and the Classic fixed button set in `NotificationStylePolicy`.

## `AGENTS.md`

Update the Condensed Repository Code Map recipes:

- Under `playback/notification/` note: "classic app-rendered (default, plain custom-view, Android
  13+ safe), system Media3 and custom RemoteViews providers".
- Under `PlaybackService` note the three-way provider selection and that Classic progress
  refreshes only while playing with the screen interactive.

## ADR draft — `docs/architecture/ADR-066-classic-app-rendered-notification.md`

```
# ADR-066: App-Rendered Classic Notification on Android 13+

## Status

Accepted. Supersedes the "System stays the default / Android 13+ may replace custom layouts"
parts of ADR-065 for the default style.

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

Favorite reuses `Playback.TOGGLE_FAVORITE`, close reuses `Playback.CLOSE_NOTIFICATION`
(`pauseAllPlayersAndStopSelf`), the content intent opens the player, the delete intent is the
Media3 notification-dismissal intent, and `VISIBILITY_PUBLIC` keeps it on the lock screen.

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
  notification; no emulator/device was available in the worker lane (the protocol forbids
  launching them), so visual verification remains pending.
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
- `openspec/changes/notification-classic/`.
```

## Decisions

- **Style choice:** `androidx.core.app.NotificationCompat.DecoratedCustomViewStyle` (rather than
  no style) because it is the documented container for custom content views and keeps the
  standard header/expand behavior consistent on API 26-36. Verified by compile only: no
  emulator/device runs are allowed in the worker protocol.
- **Button customization:** the button-layout, replace-close and always-expanded preferences
  remain functional for System/Small/Big styles and are disabled (with a fixed-layout summary)
  while Classic is selected. The Classic summary string documents the fixed layout.
- **Progress gating:** the screen-interactive gate applies to Classic only, leaving the older
  Big styles' refresh behavior untouched.
- **Migration:** a stored `system` value (old default) moves to `classic` exactly once via
  `notification_style_classic_migrated`; explicit `small`, `big_simple` and `big_advanced`
  values are preserved, and a later explicit selection of any style is never overridden.
- **Artwork broadcast:** `notificationBroadcastAlbumArt` still controls whether Classic receives
  artwork, because the provider loads art from the session metadata like the other providers.
