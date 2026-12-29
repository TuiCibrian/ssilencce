# nav-more-popup

## Why

The home-nav change removed the Aurora "more" ribbon slot and its secondary row so the drawer
could own every non-primary destination. That removed a Musicolet behavior the user wants back:
one tap on the last ribbon item should reveal the secondary navigation row and a compact overflow
menu with system actions at the same time.

## What Changes

- Restore the `more` item as the last Aurora ribbon entry (`NavigationCustomization`, ribbon
  rendering) and remove the home-nav preference migration that dropped saved `more` tokens.
- Restore the Aurora More catalog group so the navigation editor configures the secondary row
  (search, artists, playlists, lyrics, library, settings).
- Tapping More expands the secondary row above the ribbon and, at the same time, shows a
  Musicolet-style floating glass menu anchored bottom-end above that row: Equalizer, Sleep timer,
  Scan, Settings, Help and info and Close app. The mini player slides up with the expanded
  navigation height; a scrim covers the content.
- Scrim tap, a second More tap, Back or choosing any item closes both. The More item shows its
  active state while open; the menu fades/translates/scales in and out.
- Close app stops playback and removes the notification through the existing notification-close
  command and then finishes the task.
- Keep the left-edge swipe drawer and the Home header menu icon from home-nav; the drawer remains
  the library entry.
