# home-nav

## Why

The Aurora home and primary navigation still diverge from the requested Musicolet-style reference:
the shuffle tile label is ambiguous, artist rail circles are clipped, the ribbon keeps a redundant
"More" slot, and the Playlists tab has no shortcut header above the user playlists.

## What Changes

- Home tiles: rename the shuffle tile to "Shuffle all" through the new `shuffle_all_action` string
  (the shared `shuffle_action` key is untouched) while keeping the real library song-count subtitle.
- Home artist rails: add an Aurora `item_artist_rail` layout whose square image is sized to the
  112 dp rail child, so the shapeable image renders as a full circle with a centered title. The
  legacy 156 dp `item_artist` layout and its other callers are unchanged.
- Aurora navigation: remove the "more" ribbon entry, the expansion row and the scrim; keep the
  library drawer and open it from the Home header menu icon and from a left-edge swipe on library
  top-level screens (player sheet, queue swipe rows and non-library screens are excluded). Move the
  former More-row destinations into the drawer (lyrics is added to the Sound & system group; search,
  artists, playlists and settings were already there; the drawer itself is the library entry).
- Navigation editor: drop the retired "more" entry and More group from the catalog and editor, and
  migrate saved ribbon states by removing the stale token at read time.
- Playlists tab: add a full-span header above the user playlists with All songs, Favorites,
  Recently added, Recently played, Most played and Not played shortcut rows, a "Your playlists"
  section title, a New playlist button and an inline no-playlists state. Header rows use the same
  `nav_detail_list` + `detailArgs(ContentType.X)` route as Home; All songs opens `nav_songs`.
