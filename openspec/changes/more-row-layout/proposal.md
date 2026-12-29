# More row full-width layout and distinct queue icon

## Why

- After full lyrics was removed from navigation, the default Aurora More row has four entries
  (search, artists, playlists, settings). `NavigationRow` still divided the width by at least five
  slots, so the row was left-packed with an empty fifth slot and its icons did not align with the
  six-entry ribbon below.
- Queue surfaces reused `ic_queue_music_24dp`, the same music-list glyph that `icon_playlist`
  aliases for playlists, so a queue and a playlist were visually indistinguishable.

## What Changes

- `AuroraNavigation.NavigationRow` gives every row with one to six entries equal shares of the
  full width (`slots = itemCount`, `(maxWidth - 4.dp) / itemCount`, centered icons). Horizontal
  scrolling is applied only when the row has more than six entries, where six slots stay visible.
  An empty row returns before any division. User-customized order/visibility, the 64 dp More row,
  the 71 dp ribbon, the 260 ms expand/shrink animation and the drawer are unchanged.
- New original `res/drawable/ic_queue_24dp.xml`: 24 dp/24 viewport, 2.2 dp white stroke with round
  caps and joins, two rounded cards offset up-right behind a front rounded card with a filled play
  triangle, tinted by `?attr/colorControlNormal`.
- Every queue-semantic use now points at `ic_queue_24dp`: Aurora ribbon queue and `drawer_queue`,
  `QueueScreen` header/manager dialog/overflow entry, `QueuesFragment`, the player
  `openQueueButton` in expressive/gradient/M3 portrait and landscape layouts, the Aurora player
  overflow, the lock-screen player, `NowPlayingAction.OpenPlayQueue`,
  `QuickAccessAction.PlayQueue`, `QueueClearingBehavior.RemoveAllSongsExceptCurrentlyPlaying`,
  `CategoryInfo.Queues`, the Now Playing overflow menu, the media-selection play-next/add-to-queue
  entries and the Classic "Up next list" preference icon.
- Playlist surfaces keep the existing music-list glyph: `icon_playlist.xml`,
  `AddToPlaylistDialog`, `ImportPlaylistDialog`, add-to-playlist menu entries and the Aurora
  playlist icon mapping.

## Impact

- Icon-only and layout-only change. No preference keys, strings, Room schema, playback semantics,
  repeat/shuffle controls, lyrics, backdrop, navigation behavior or queue-edge logic are modified.
- `QueueScreen` keeps the already-integrated queue-edge correction; only its three queue icon
  references changed.
- No version, test configuration, translation, README, metadata or contributor changes.
