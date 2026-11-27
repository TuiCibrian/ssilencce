# Classic notification style (Musicolet-like)

## Why

On Android 13+ the platform replaces `MediaStyle` notifications with its own media-controls
card and ignores custom media layouts. Users who want a compact, Musicolet-like notification
(art, favorite, seek bar, close and transport controls) cannot get one today. The human owner
asked for an app-rendered "Classic" style and for it to become the default.

## What Changes

- New `NotificationStyle.Classic` (`classic`) rendered by a new
  `ClassicMediaNotificationProvider` that posts a plain (non-`MediaStyle`) notification with
  `DecoratedCustomViewStyle` plus `setCustomContentView` / `setCustomBigContentView`.
- New layouts `notification_classic.xml` (expanded) and `notification_classic_small.xml`
  (collapsed): artwork + title/subtitle, then favorite / progress+times / close, then
  previous / play-pause (centered) / next; collapsed keeps art, title and four buttons.
- Favorite reuses `Playback.TOGGLE_FAVORITE`; close reuses `Playback.CLOSE_NOTIFICATION`.
  Artwork loading, palette colors, ghost-mode masking and notification background settings are
  reused from the existing custom notification machinery.
- Progress refresh is limited to once per second while playing and the screen is interactive;
  a screen on/off receiver restarts or stops the tick.
- Classic becomes the default style. A one-time migration moves installed users whose stored
  style is the old default (`system`) to Classic; users with another stored style keep it.
- The style picker gets Classic as the first entry; the old default is relabelled
  "System media player". Button-layout customization and always-expanded stay available for the
  other styles and are disabled while Classic is selected (fixed layout).
