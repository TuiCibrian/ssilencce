# Classic notification: opt-in Up next list and background colors

## Why

The Classic notification is the default app-rendered layout and remains intentionally simple:
artwork, title/artist, favorite/progress/close and transport controls. Users asked for a quick
look at what plays next without opening the app, and for a notification background that matches
their preference (cover colors, theme or a custom color) with readable content.

## What Changes

- Add an opt-in **Up next** section to the expanded Classic notification, below the transport
  row. It lists up to three upcoming queue items (`title - artist`, single line, ellipsized) in
  the active shuffle order, wraps when repeat-all is enabled, and hides individual ghost-mode
  songs behind a "Hidden track" label.
- Tapping an Up next row sends a new app-internal session command that seeks to that queue item,
  validates the item id (so a stale notification cannot jump to the wrong song) and starts
  playback.
- Add the `notification_classic_up_next` switch to the notification settings (disabled for
  styles other than Classic); the default is off, so current behavior is unchanged.
- Reuse the existing notification background preference for Classic (cover-derived / theme /
  custom color) and its automatic luminance-based text and icon colors. This part already
  exists and is verified, not duplicated.
- Cache the Up next list and rebuild it from player queue/media-item/metadata/repeat/shuffle
  events, so the existing one-second seek-bar refresh reuses the rows instead of polling or
  fingerprinting the queue on every tick.
