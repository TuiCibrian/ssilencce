# Docs delta: album-merge

## `docs/FEATURES.md` — Section 4 (Library & Organization)

Add after the **Multi-disc albums** bullet:

- **Album merge strategy** — Default-off **Merge albums by name** switch in Settings > Library >
  Albums groups songs under the same album name (trimmed, whitespace-collapsed, case-insensitive)
  into one album instead of following the MediaStore album index. When enabled, **Album identity
  fields** (Album artist, Year, Folder) can be required to match as well; with no field selected
  only the name is used, so same-named releases merge and selecting Folder/Year splits albums whose
  tags match. Album name is always part of the identity; unknown/empty album tags stay on the
  MediaStore album. The single `AlbumGroupingPolicy` drives album lists, search, similar albums,
  artist/genre/smart list album groups, Android Auto browsing, album detail (deterministic synthetic
  ids for merged groups), album-weighted smart shuffle and song > Go to album. Covers still use the
  opening song's physical MediaStore album art. Changing either preference reloads the library.
  Default off keeps the exact previous grouping and album ids.

## `docs/MISSING_FEATURES.md` — remove

In **Part 5. Library & browsing**, delete the bullet:

- **Album-merge strategy** — user-configurable fields that decide album equality.

## `docs/CODE_MAP.md`

Add after the `data/local/repository/AlbumRepository.kt` entry:

```markdown
- `data/local/repository/AlbumGroupingPolicy.kt` — single source of truth for album equality.
  - **Purpose:** Decide which songs form an album and give merged groups a stable id without a
    database schema change.
  - **Responsibilities:** Build `AlbumIdentity` from album name plus the user-selected
    `AlbumMergeField`s; return either a MediaStore album group key (merge off) or a merged group
    key; compute deterministic negative synthetic album ids; keep a small cache from synthetic id
    to identity for album-detail/cover/Android Auto lookups; resolve the album-detail id for a
    song (`albumIdFor`).
  - **Inputs:** `Song`, `AlbumGroupingStrategy` (a preference snapshot).
  - **Outputs:** `AlbumGroupKey`, `AlbumIdentity`, synthetic album ids.
  - **Dependencies:** `Preferences`, `AlbumMergeField`, `ArtistNamePolicy`, `Song`, `Album`.
  - **Consumed by:** `RealAlbumRepository`, `ShuffleManager`, `AbsPlayerFragment`,
    `MenuItemClickExt`.
  - **Related files:** `AlbumRepository.kt`, `data/model/Album.kt`, `coil/store/MapperStore.kt`,
    `data/local/MetadataWriter.kt`, `util/Preferences.kt`.
  - **Notes:** Unselected fields are `null`/`0` in the identity. Album name "Unknown Album" is
    treated as missing and keeps the MediaStore grouping. Synthetic ids are below -1 and never
    collide with MediaStore ids; they are deterministic across processes.
```

Add after the `core/model/ArtistNamePolicy.kt` entry:

```markdown
- `core/model/AlbumMergeField.kt` — Extra song fields (Album artist, Year, Folder) that decide
  album equality when album merging is enabled, with their preference values and label resources.
```

Update the `data/local/repository/AlbumRepository.kt` entry:

- **Responsibilities:** add "group songs through `AlbumGroupingPolicy` (MediaStore ids by default,
  configurable name/album-artist/year/folder identity when merging); resolve synthetic merged album
  ids for detail; build the opening-song/cover metadata."
- **Dependencies:** add `AlbumGroupingPolicy`, `AlbumGroupingStrategy`, `AlbumGroupKey`,
  `AlbumMergeField`.
- **Notes:** add "`splitIntoAlbums` groups by `AlbumGroupingPolicy.groupKey`; `album(id)` expands a
  real MediaStore id to its merged group when merging is on and resolves synthetic ids through the
  identity cache or one full rescan; empty/unknown albums keep the historical MediaStore id."

Update the `playback/shuffle/ShuffleManager.kt` entry: "…plus album-artist/composer most-played
strategies. MostPlayedAlbums weights songs by `AlbumGroupingPolicy.groupKey`, so album-weighted
shuffle follows the album merge strategy."

Update the `util/Preferences.kt` entry: add `album_merge_enabled` (default false) and
`album_merge_fields` (default empty, values from `AlbumMergeField`).

Update the `coil/store/MapperStore.kt` entry: "Album covers read artwork with the opening song's
physical MediaStore album id so synthetic merged album ids still show MediaStore art."

Update the `data/model/Album.kt` entry: "`albumCover` resolves the opening song's physical album
artwork (merged albums keep a synthetic id)."

Update the `data/local/MetadataWriter.kt` entry: "`EditTarget.album` stores artwork against the
opening song's physical album id."

## `AGENTS.md` — Repository Code Map

In the `data/` section, append to the `data/local/repository/` line:

> `AlbumGroupingPolicy` (configurable album identity: MediaStore ids by default, or album
> name + optional album-artist/year/folder with deterministic synthetic ids for merged albums).

In the `core/` section, append to the `core/model/` line:

> `AlbumMergeField` (selectable album-identity fields).

In the `playback/ — Playback engine` section, update the `playback/` resilience line or the
`ShuffleManager` reference to note that album-weighted smart shuffle uses the album grouping policy.

## Decisions

- The setting is a default-off master switch plus a multi-select of extra fields rather than a
  fixed preset list. Off reproduces the MediaStore grouping and ids byte-for-byte; on with no field
  selected means album name only.
- Empty/unknown album tags ("Unknown Album") keep the MediaStore grouping instead of merging all
  untagged tracks under one name.
- Merged albums use deterministic synthetic ids below -1; they are not persisted, so a shortcut
  created under a different strategy resolves to an empty album (the normal "target empty" path)
  instead of opening a wrong group.
- Gapless-album detection and ReplayGain album grouping stay on the physical MediaStore album id;
  only browsing/grouping surfaces follow the merge strategy.
- Both preferences trigger `LibraryViewModel.reloadAll()` so every library surface and Android
  Auto agree immediately, matching the existing preference-change handling style.

## ADR-066 (new file `docs/architecture/ADR-066-configurable-album-identity.md`)

```markdown
# ADR-066: Configurable Album Identity with Synthetic Album Ids

## Status

Accepted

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
  `album_merge_fields` (album artist, year, folder).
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
```
