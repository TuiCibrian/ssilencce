# Proposal: Unique stable ids for album-artist and fallback artist list items (RUN 12 fw12d)

## Why

`RealArtistRepository.splitIntoAlbumArtists` gave untouched album-artist groups the MediaStore
`Album.artistId`. That value is the track artist's MediaStore id, not the album artist's, so two
different album-artist groups sharing a track artist (for example `Alpha Album Artist` and
`Alpha Artist`) received the same id. `ArtistAdapter` uses `setHasStableIds(true)`, so long-press
selection in the default Artists grid (album artists) and the Album artists grid crashed with
`IllegalStateException: Two different ViewHolders have the same stable ID`.

## What Changes

- Album-artist list items (both the split and non-split paths) now always use the deterministic
  name-based synthetic id `Artist.albumArtistFallbackId(name)` (the existing `10×10⁹` range),
  except `Various Artists` (`-2`). The same id is returned by `albumArtist(name)` and
  `splitAlbumArtist(...)`, and recorded in `splitAlbumArtistNames` for fast lookup; cold lookup
  still resolves via `resolveAlbumArtistName`.
- `splitArtistId` now reuses a MediaStore artist id only when the raw stored artist tag itself
  matches the group name, so album-artist-fallback artist entries sharing the raw missing-artist
  MediaStore id get distinct synthetic split ids.
- No strings, preferences, Room schema, versions, docs or tests were changed.
