# DOCS_DELTA — genre-split-fw12c

## Root causes found

1. **Splitting stayed off on upgraded installs.** The older XML used
   `app:defaultValue="false"` for `tag_split_artist` / `tag_split_album_artist` /
   `tag_split_composer` / `tag_split_genre`; `PreferenceManager.setDefaultValues` persists the
   first `TwoStatePreference.setChecked`, so existing installs already stored `false` for all
   four keys. `artist-split-fw12b` only treated *absent* keys as enabled, so the raw combined
   genre / album artist / composer values kept showing. Fixed with a one-time
   `tag_split_defaults_migrated` migration in `Preferences.migrateLegacyPlaybackPreferences()`
   that writes all four switches `true` once (later explicit choices are preserved).
2. **Genre split cache was per-genre and stale.** Each genre cover/detail query rescanned the
   whole library and the cache was cleared only when the Genres list loaded, so genre detail /
   subcategories could show stale data after a library change and cover grids rescanned all
   songs per genre. Replaced by one shared `GenreSplitSnapshot` built from a single scan, cached
   under a settings/filter signature and invalidated on MediaStore content changes, genre
   reloads, reload-all and genre-detail media refreshes.
3. **Auto/queue genre source names used the raw tag.** `PlaybackService.namedQueueSourceForPath`
   took `repository.songByGenre(id).genreName` (the combined raw tag); it now resolves the split
   genre name via `Repository.genreNameById` (with a split fallback).
4. **Entity-scoped smart filters used raw SQL/MediaStore ids.** `Artist.searchFilter` used
   `ARTIST_ID=?` (synthetic split artist ids never match) or exact `ALBUM_ARTIST=?` (combined
   `"A; B"` never matches `"A"`), and composers fell into the artist branch. Replaced by a
   split-aware tag filter (`BasicSearchFilter` artist/album-artist/composer arguments +
   `SearchRepository.searchByTag`).
5. **Downloads album pick passed the raw combined genre.** `AlbumListFragment.confirmAlbumPick`
   now picks the most common *split* genre name (the TCON genre field stays one value).

## docs/FEATURES.md

In the Library section, replace the "Multi-value tags" bullet with:

- **Multi-value tags** — Artist, album artist, composer and genre tags containing a selected
  separator are split into separate library entries and statistics credits (a song by
  `A; B` counts once for A and once for B). Splitting is ON by default for all four fields with
  semicolon as the default separator (`; ` is written/read as the semicolon separator); an absent
  setting means on, and a one-time migration moves older installs that persisted the old
  `defaultValue="false"` defaults to on while preserving later explicit choices. A multi-value
  genre combination is never its own genre: each split value gets a deterministic synthetic id
  (`40×10⁹` range, normalized-name hash, same stability idea as `AlbumGroupingPolicy`) and the
  song appears in EVERY split genre (duplicates across genres are expected). Genres list, genre
  search, genre detail and its Songs/Albums/Artists/Album artists/Composers subcategories, genre
  covers/counts, Auto browse, search and entity-scoped search filters all use the split values;
  album artists and composers lists split the same way. Split genre results are built from one
  cached snapshot off the main thread and invalidated on library changes. Single-line surfaces
  display multi-value artists joined with `, ` (display-only; raw tags keep the original string);
  composer and genre splitting require Android 11/API 30+ because those columns are projected
  only there. Split results are cached per raw value and separator signature; derived ids are
  synthetic (artist 30×10⁹ range, genre 40×10⁹ range) so no MediaStore/Room row is added. The
  album composer filter also lists and matches split composer values. Play-statistics artist
  attribution remains keyed by the recorded raw artist name.

## docs/CODE_MAP.md

- **New** `data/local/repository/GenreSplitIndex.kt`:
  - Purpose: build one immutable split-genre snapshot from a library song scan.
  - Responsibilities: split each song's genre tag through `TagSplitResolver.genreNames()`,
    group by normalized key (case-insensitive, first display name wins), key each genre by the
    deterministic synthetic `TagSplitPolicy.genreIdForName()` id, put a song in each of its
    genres (duplicates across genres expected), sort each genre's songs with
    `SongSortMode.GenreSongs`, merge hash-collision ids safely, remember genre names.
  - Inputs: `List<Song>`, `TagSplitSettings`, cache signature, build timestamp.
  - Outputs: `GenreSplitSnapshot` (`genresById`, first-occurrence `genres`, `songsById`).
  - Dependencies: `TagSplitPolicy`, `TagSplitResolver`, `Genre`, `Song`, sort modes.
  - Consumed by: `RealGenreRepository` (Genres list, genre search, genre detail and
    subcategories, covers/Auto through `songsByGenre`).
- `data/local/repository/GenreRepository.kt` — Responsibilities: `genres()`/`genres(query)`,
  `genre(song)`, `songs(id)`, `songs(id, query)`, `song(id)` and new `genreName(id)` use one
  cached `GenreSplitSnapshot` (signature + 10 s TTL, IO dispatchers) instead of per-genre
  rescans; `invalidateCache()` drops the snapshot; legacy MediaStore path kept when genre
  splitting is off (including API < 30) and for unknown/legacy ids. Notes: in-memory query
  filter for `songs(id, query)` mirrors the title/artist/album search pattern; legacy
  lyrics-status markers excluded as before.
- `data/local/repository/Repository.kt` — add `suspend fun genreNameById(genreId: Long): String?`
  and `fun invalidateGenreCache()` delegating to `GenreRepository` (used by PlaybackService and
  library reload paths).
- `core/model/TagSplitPolicy.kt` — Notes: the split artist/genre name maps are bounded
  (`MAX_SPLIT_NAME_ENTRIES = 8192`, cleared on overflow); synthetic id scheme unchanged.
- `util/Preferences.kt` — Notes: `migrateLegacyPlaybackPreferences()` adds the one-time
  `tag_split_defaults_migrated` migration writing all `TagSplitField` keys `true` once; constant
  `TAG_SPLIT_DEFAULTS_MIGRATED`.
- `playback/PlaybackService.kt` — MediaStore observer now also calls
  `repository.invalidateGenreCache()`; Auto/AAOS genre queue source display name uses
  `genreDisplayName(id)` (split name from `genreNameById`, never the raw combined tag).
- `data/local/repository/SearchRepository.kt` — add `searchByTag(tagType, tagValue, mode,
  query)`: SQL raw-column LIKE prefilter for artist/album-artist/composer followed by a
  split-aware membership check (`TagSplitResolver`/`ComposerNamePolicy`, album-artist fallback
  for missing artists) and title/album query matching; composer path skipped below API 30.
- `data/local/search/BasicSearchFilter.kt` — new `Argument` types `ARTIST` (5), `ALBUM_ARTIST`
  (6), `COMPOSER` (7); Songs+Albums compatible modes; routes to `SearchRepository.searchByTag`.
- `data/mapper/SearchFilterMapper.kt` — `Artist.searchFilter()` returns `BasicSearchFilter`
  with the artist/album-artist/composer argument storing the split display name instead of
  `SmartSearchFilter` with raw `ARTIST_ID=?` / `ALBUM_ARTIST=?`.
- `ui/screen/library/LibraryViewModel.kt` — `forceReload(ReloadType.Genres)` and `reloadAll()`
  invalidate the genre split cache before fetching.
- `ui/screen/library/genres/GenreDetailViewModel.kt` / `GenreDetailFragment.kt` —
  `reloadAfterMediaChange()` invalidates the genre cache before reloading content on
  `MediaEvent.MediaContentChanged`.
- `ui/screen/library/albums/AlbumListFragment.kt` — album pick returns the most common split
  genre (when genre splitting is enabled) instead of the raw combined tag.

## docs/MISSING_FEATURES.md

No change (no Musicolet gap closed/opened by this fix).

## docs/agents/domain.md / ADR

No new ADR and no schema change (Room stays v12). This is a behavior/cache fix inside the
existing multi-value-tags design (`TagSplitPolicy`/`TagSplitResolver`), not an architectural
decision.

## Decisions

- Migration writes `true` for all four `tag_split_*` fields once when
  `tag_split_defaults_migrated` is absent. Stored `false` values from older builds cannot be
  distinguished from old default seeds; a deliberate opt-out made after this migration is
  preserved on every later launch.
- Android 11/API 30+ gate for genre/composer splitting is retained (existing `AudioColumns.GENRE`
  / `MediaColumns.COMPOSER` projection and settings-row visibility); archive/extra-format songs
  are not added to genre lists (existing MediaStore genre source behavior).
- Split genre synthetic id formula is unchanged (`40_000_000_000L + (normalized lowercase key
  hashCode & 0xFFFFFFFF)`), so existing saved genre references remain stable. Hash-collision ids
  merge their song sets rather than dropping a genre.
- Duplicate songs across split genres are expected; `genres(query)` keeps first-occurrence order
  while `genres()` sorts with `GenreSortMode.AllGenres` on every call so a sort change does not
  need a cache rebuild.
- Smart filter membership is decided on split names in Kotlin after a raw-column LIKE prefilter
  (SQLite LIKE is only an index-friendly prefilter and may over-match `%`/`_` in a tag); the
  existing Songs/Albums query columns are preserved.
- `GenreSplitSnapshot` has a 10 s safety TTL in addition to explicit invalidation so a missed
  external MediaStore change cannot stay stale indefinitely.
