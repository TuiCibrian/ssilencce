# ADR-067: Configurable Album Identity with Synthetic Album Ids

## Status

Accepted.

## Context

MediaStore is the library source of truth (ADR-007), and albums are in-memory aggregations over
song rows keyed by `MediaStore.Audio.Media.ALBUM_ID`. That key is chosen by Android (roughly album
name + album artist) and cannot express Musicolet's album-merge strategy: users cannot merge
same-named releases nor split ones that share name/artist but differ by folder or year. Merging
cannot change MediaStore, and ADR-007 forbids a persisted catalog; Room changes are also out of
scope (no schema change allowed for this feature).

## Decision

- Add one `AlbumGroupingPolicy` in `data/local/repository` that maps a song to an album group key.
  With the default-off `album_merge_enabled` preference it returns the MediaStore album id, exactly
  preserving previous behavior. With it on, the key is the album name plus the fields selected in
  `album_merge_fields` (album artist, year, folder). Album names are trimmed, whitespace-collapsed
  and compared case-insensitively.
- Give merged groups a deterministic synthetic album id derived from the identity (FNV-1a, mapped
  below -1, outside the MediaStore id space). The id is stable across processes so detail
  navigation, shortcuts and Android Auto media ids survive restarts.
- Keep a bounded process cache from synthetic id to identity for fast `albumById` lookups; a cache
  miss rebuilds the groups from the same song query once. Real MediaStore ids expand to their
  merged group in `albumById`, so song context menus and external album ids still open the group.
- Keep MediaStore artwork authoritative for the physical album: `Album.albumCover`, the Coil album
  mapper and album tag-editor artwork writes use the opening song's MediaStore album id.
- Apply the policy in album lists, search filters, similar albums, artist/genre/smart grouping,
  album-weighted smart shuffle and song > Go to album. Gapless detection and ReplayGain album
  grouping intentionally remain physical-album based.

## Consequences

- No database or MediaStore schema change; the grouping is recomputed from song rows like every
  other aggregation and follows MediaStore change notifications.
- Album ids are no longer always MediaStore ids while merging is enabled; code that needs physical
  artwork must use the song's `albumId` (the cover paths do). A shortcut pointing at a merged album
  resolves to empty after the identity changes (different fields/strategy or removed songs).
- `albumById(synthetic)` can cost one full song query when the identity cache is cold; normal album
  list/detail and Android Auto browsing warm it.
- Unknown/empty album tags keep the MediaStore grouping to avoid collapsing every untagged track
  into one album.
- Run-2 QA confirmed the settings/defaults in preferences and the wiring in code, but no
  same-name/different-album-artist fixture or runtime toggle test was completed because the host
  emulator crashed repeatedly.

## Related

- ADR-007 (MediaStore source of truth), ADR-010 (repository facade), ADR-018 (smart shuffle),
  ADR-025 (cover hierarchy).
- `openspec/changes/album-merge/`.
