# play-all-header — H3 source header replaces the shuffle FAB

## Why

Every library list still carries a floating shuffle button whose meaning is unclear (shuffle
only, no play-all) and it hides after scrolling. The user chose the H3 header (run 7b): a compact
list header showing the song count and source, with a saved play-order button and a filled Play
button.

## What Changes

- Remove the floating shuffle FAB from the shared recycler layout and every library list/detail
  screen (folders tree, songs, albums, artists, album artists, composers, genres, years,
  playlists, and their detail screens).
- Add one shared Compose `LibraryPlayAllHeader`: left `<N> songs` plus a subtitle with the source
  name (folders also state that subfolders are included), right a 56 dp glass play-order circle
  and a 56 dp filled Play circle.
- Screens with the header: Folders root, Songs list, Albums list and every detail view (folder,
  album, artist, album artist, composer, genre, year, playlist).
- The play-order circle cycles Off -> Shuffle -> Randomize -> Off, only saves the choice (no
  playback) and shows the current mode's icon. The mode is saved per screen type.
- Play reuses the queue-unify source queue in that order. The currently playing song is not
  interrupted when it belongs to that queue; folders play their subfolders too.
- 56 dp circles come from the shared `AuroraDesign.floatingCircleSize` token.
