# profile-artists-fw12e — Current-song artist attribution and profile artist images

## Why

Profile/insights/recap/favorites/share-card rows still show artist strings joined by `/` or `\`
(for example `A/B`). The library was retagged to `; ` but profile statistics read old artist
snapshots stored in Room (`PlayCountEntity`) and recorded event strings (`PlayEventEntity`) or
expand them only with the configured separators, so pre-retag names never resolve to the
current library artists. In addition, profile artist tiles/rows/showcases draw the artist's
album cover or a generic icon instead of the artist image pipeline used by the Artists list.

## What Changes

- Add a profile artist resolver that resolves each played song by its id through the current
  library song and `TagSplitResolver` (configured splits only; `/` and `\` are never global
  separators). Stored artist strings are used only when the song is no longer in the library,
  and those legacy strings are split with the configured separators plus the documented legacy
  list (`/`, `\`).
- Profile favorites, top lists, recap pages, discoveries, achievement artist counts, chart
  dates and the share profile card all use the resolved split artist names and current song
  metadata (titles, albums, covers, artists).
- Every profile artist surface (favorite artist card, top artist rows, discovery rows, recap
  top-artist and discovery rows, share-card top artist and top-three rail, and the Recap
  template in the image editor) loads the artist image through the same Coil
  `ArtistImageKeyer`/`ArtistImageFetcher` pipeline as the Artists list (custom images via
  `CustomArtistImageManager`, Deezer fallback, cover fallback), refreshing live after a custom
  image change.
- No Room schema change (DAO queries only), no new preferences/strings, no version change.
