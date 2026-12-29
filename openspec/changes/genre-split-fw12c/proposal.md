# genre-split-fw12c — Genre / album artist / composer split shows no combined entries

## Why

A multi-value genre such as `Pop; Singer & Songwriter` still appeared as its own genre in the
Genres list (and could leak into genre detail, Android Auto browse, search, entity-scoped smart
filters, genre shuffle groups, album artist/composer lists). Two root causes:

1. Existing installs persisted `tag_split_* = false` from the old
   `defaultValue="false"` switches (`PreferenceManager.setDefaultValues` persists the first
   `TwoStatePreference.setChecked`, see the existing `hierarchy_folder_view` migration).
   `artist-split-fw12b` treated only **absent** keys as enabled, so upgraded devices kept
   splitting off and showed the raw combined values.
2. The split genre cache was a per-genre full-library rescan cleared only by opening the
   Genres list, so genre detail/subcategories could reuse stale data after a library change;
   Auto/queue source resolution and artist/album-artist/composer entity search filters still
   used raw combined tag strings or MediaStore ids that do not exist for synthetic split ids.

## What Changes

- One-time preferences migration (`tag_split_defaults_migrated`) writes all four split
  switches to `true` once; later explicit choices are preserved. Splitting is therefore
  actually on by default after an update, not just on fresh installs.
- New `GenreSplitIndexBuilder`/`GenreSplitSnapshot`: one IO scan builds all split genres and
  per-genre song lists keyed by deterministic synthetic ids (`TagSplitPolicy.genreIdForName`,
  40×10⁹ range, normalized-name hash). A song with `Pop; Singer & Songwriter` appears in both
  `Pop` and `Singer & Songwriter` (duplicates across genres are expected). Genres list, genre
  search, genre detail subcategories (Songs/Albums/Artists/Album artists/Composers), genre
  covers and counts reuse the snapshot. The snapshot is cached (signature + short TTL), rebuilt
  off the main thread, and invalidated on MediaStore content changes and genre reload paths
  (including settings changes through `reloadAll`).
- Split genre name resolution for Auto/queue sources (never the raw combined tag string).
- Split-aware entity-scoped search filters (Smart/Basic filter path) for artists, album
  artists and composers so searching inside a split detail view matches songs in its group.
- Keep synthetic ids deterministic and navigation stable; Room stays v12, no schema change.
- Album artists and Composers lists continue to use the existing split paths in
  `ArtistRepository`; with the migration fixed they no longer show combined entries on
  upgraded installs.

## Out of scope

Android < 11 genre/composer splitting stays disabled, matching the existing API 30+ tag
projection and settings visibility.
