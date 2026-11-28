# Docs delta — shuffle-group-sorting

## Decisions

- **Scope:** Advance Shuffle now covers all six list types named in the backlog item. Albums and
  artists already exposed the shuffle FAB; the Genres and Folders lists had `isShuffleVisible =
  false` and their detail-screen Shuffle action only randomizes one entity's songs. To make the
  genre/folder within-group order settings real (not dead preferences), the list FABs are now
  enabled and shuffle all library genres / all library folders by group.
- **Folder scope:** the Folders list FAB shuffles **all library folders** (the flat
  `repository.allFolders()` set), not only the currently navigated directory. This matches the
  library-wide Advance Shuffle semantics of the album/artist lists and works in both hierarchy and
  flat view. Documented as current behavior; a per-directory variant would be a separate change.
- **Defaults preserve current behavior:** albums keep `SortKey.Track` ascending (the old
  `SongSortMode.Dynamic(SortKey.Track)`), and artists, album artists and composers keep
  `SortKey.Name` ascending (the old `SongSortMode.Dynamic(SortKey.Name)`). Genres and folders are
  new group strategies, so their default is `SortKey.Path` ascending (the first option in the
  Musicolet reference ordering).
- **One selector per entity:** each selector stores `<SortKey.value>:<asc|desc>` in a single
  ListPreference instead of a key preference plus a separate descending switch. This keeps six
  settings next to the two Advance Shuffle strategies and still gives every entity an independent
  ascending/descending choice.
- **No ADR:** this reuses the existing `SongSortMode.Dynamic`/`SortKey` ordering, existing
  SharedPreferences persistence and the existing group-shuffle engine; no architecture decision
  changed.
- No Room schema change.

## docs/FEATURES.md

Add this bullet immediately after the **Smart shuffle modes** bullet (section 1):

- **Advance Shuffle order** — Album, Artist, Album artist, Composer, Genre and Folder shuffles keep each group's songs in a configurable order. The order and direction are selected independently per entity under Settings > Playback > Shuffle mode (album: track number / title / date added / file name; artist family: album then track number / title / year; genre and folder: path / title / track number; each ascending or descending). Defaults reproduce the previous fixed order (track number for albums, title for the artist family) and path for the newly enabled genre/folder group shuffle. Genre and Folder list shuffle buttons now shuffle all library genres/folders by group while keeping their songs in order.

## docs/MISSING_FEATURES.md

Remove the whole **Advance Shuffle** bullet from Appendix A (per-entity within-group sorting is no
longer a gap):

- **Advance Shuffle** — album/artist plus album-artist/composer most-played strategies are available; composer strategies require Android 11/API 30+ (matching the Composers category), while album-artist strategies work on all supported versions. Per-entity within-group sorting rules are fixed rather than user-configurable.

## docs/CODE_MAP.md

Add these entries under `core/model/shuffle/` (after `GroupShuffleMode.kt`):

- `core/model/shuffle/ShuffleGroupEntity.kt` — Advance Shuffle entities and their within-group order preferences.
  - **Purpose:** Keep the per-entity preference key and current-order default in one place.
  - **Responsibilities:** Album/Artist/AlbumArtist/Composer/Genre/Folder entities; preference key and default `SortKey` (track for albums, title for the artist family, path for genre/folder).
  - **Inputs:** — (pure enum).
  - **Outputs:** Entity passed to `Preferences.shuffleGroupOrder` and `ShuffleManager.shuffleByProvider`.
  - **Dependencies:** `SortKey` (pure model).
  - **Consumed by:** `util/Preferences.kt`, `playback/shuffle/ShuffleManager.kt`, album/artist/genre/folder list fragments.
  - **Related files:** `core/model/shuffle/ShuffleGroupOrder.kt`, `core/sort/ShuffleGroupSortPolicy.kt`.
  - **Notes:** Defaults preserve the old hardcoded album/artist order; genre and folder defaults apply to the newly enabled group shuffle.

- `core/model/shuffle/ShuffleGroupOrder.kt` — Persisted within-group song order for Advance Shuffle.
  - **Purpose:** Represent one entity's selected sorting key and direction and serialize it for a single preference value.
  - **Responsibilities:** Parse and validate `<SortKey.value>:<asc|desc>`; reject malformed or unknown values so the entity default is used.
  - **Inputs:** Stored preference string, `SortKey`.
  - **Outputs:** `ShuffleGroupOrder(sortKey, descending)`.
  - **Dependencies:** `SortKey` (pure Kotlin/Android model).
  - **Consumed by:** `util/Preferences.kt`, `core/sort/ShuffleGroupSortPolicy.kt`.
  - **Related files:** `ShuffleGroupEntity.kt`, `core/sort/SortMode.kt`.
  - **Notes:** One preference per entity replaces a key preference plus a separate descending switch.

- `core/model/shuffle/ShuffleGroup.kt` — Minimal song group for entities that are not list rows.
  - **Purpose:** Let genre Advance Shuffle pass one genre's songs through the generic `SongProvider` shuffle path.
  - **Responsibilities:** Hold the songs of one group.
  - **Inputs:** `List<Song>`.
  - **Outputs:** `SongProvider`.
  - **Dependencies:** `SongProvider`, `Song`.
  - **Consumed by:** `ui/screen/library/LibraryViewModel.kt`.
  - **Related files:** `ShuffleGroupEntity.kt`, `playback/shuffle/ShuffleManager.kt`.
  - **Notes:** Group identity is not needed; `ShuffleManager` only reads `songs`.

Add this entry under `core/sort/` (after `SortMode.kt`):

- `core/sort/ShuffleGroupSortPolicy.kt` — Resolves an Advance Shuffle entity to its configured `SongSortMode`.
  - **Purpose:** Keep the per-entity preference lookup and `SongSortMode.Dynamic` construction in the sorting layer.
  - **Responsibilities:** Read `Preferences.shuffleGroupOrder(entity)` and return a non-persistent `SongSortMode.Dynamic(sortKey, descending)`.
  - **Inputs:** `ShuffleGroupEntity`.
  - **Outputs:** `SongSortMode`.
  - **Dependencies:** `Preferences`, `SongSortMode`, `SortKey`.
  - **Consumed by:** `playback/shuffle/ShuffleManager.kt`.
  - **Related files:** `core/sort/SortMode.kt`, `core/model/shuffle/ShuffleGroupOrder.kt`, `core/model/shuffle/ShuffleGroupEntity.kt`.
  - **Notes:** Reuses the existing collator, ignore-keyword normalization, play-statistics cache and descending behavior.

Update these existing entries:

- `core/model/shuffle/GroupShuffleMode.kt` — **Consumed by:** `Preferences`, `ShuffleManager`, `GenresListFragment`/`FoldersListFragment`; **Notes:** stored per album/artist shuffle preference, while genre/folder group shuffle always uses `ByGroup`.

- `playback/shuffle/ShuffleManager.kt` — replace **Responsibilities** with: "Weighted shuffle modes via ln weights, combined scoring, expandSongsBatch enrichment, shuffleByProvider group modes using the entity's configured within-group order through ShuffleGroupSortPolicy, and album-artist/composer most-played weighting through ShuffleGroupKeyPolicy." Replace **Inputs** with: "List<Song>, SpecialShuffleMode, providers, GroupShuffleMode, ShuffleGroupEntity, Repository stats." Replace **Dependencies** with: "Repository, ExpandedSong, ShuffleGroupKeyPolicy, ShuffleGroupSortPolicy, SpecialShuffleMode, GroupShuffleMode, ShuffleGroupEntity, SongProvider." Add to **Notes**: "ByGroup sorts each group with the user-selected key/direction; BySong/FullRandom keep their existing per-song random order."

- `util/Preferences.kt` — append to **Responsibilities**: "; per-entity Advance Shuffle within-group order (`shuffle_album_song_order`, `shuffle_artist_song_order`, `shuffle_album_artist_song_order`, `shuffle_composer_song_order`, `shuffle_genre_song_order`, `shuffle_folder_song_order`), parsed as `<SortKey.value>:<asc|desc>` with current-order defaults".

- `ui/screen/library/LibraryViewModel.kt` — append to **Responsibilities**: "; loads genre and folder Advance Shuffle groups (`getGenreShuffleGroups`, `getFolderShuffleGroups`) on IO".

- `ui/screen/library/albums/AlbumListFragment.kt` — replace dependency `SongSortMode.Dynamic(SortKey.Track)` with `ShuffleGroupEntity.Album`; append to **Responsibilities**: "shuffle through `PlayerViewModel.openShuffle(entity = ShuffleGroupEntity.Album)` so the configured album song order applies".

- `ui/screen/library/artists/ArtistListFragment.kt` — replace dependency `SongSortMode.Dynamic(SortKey.Name)` with `ShuffleGroupEntity`; append to **Responsibilities**: "shuffle through the entity matching `ArtistListKind` (Artist, AlbumArtist, Composer) so each tab uses its own configured song order".

- `ui/screen/library/genres/GenresListFragment.kt` — replace **Dependencies** with: "AbsRecyclerViewCustomGridSizeFragment, GenreAdapter, GenreSortMode, GroupShuffleMode, ShuffleGroupEntity." Replace **Notes** "No shuffle button (isShuffleVisible=false)." with: "Shuffle FAB shuffles all visible genres by group (`GroupShuffleMode.ByGroup`, `ShuffleGroupEntity.Genre`), loading each genre's songs on IO; the within-group order comes from the Genre song order setting." Append to **Responsibilities**: "; Advance Shuffle of all visible genres".

- `ui/screen/library/folders/FoldersListFragment.kt` — replace **Dependencies** with: "AbsRecyclerViewCustomGridSizeFragment, FileAdapter, FileSortMode, GroupShuffleMode, ShuffleGroupEntity, IFileCallback, IBackConsumer." Append to **Responsibilities**: "Advance Shuffle of all library folders (flat `repository.allFolders()` set) through `GroupShuffleMode.ByGroup` and `ShuffleGroupEntity.Folder`"; replace **Notes** with: "Handles back press to navigate up; grid size persisted. The shuffle FAB uses the library-wide folder set, not only the current directory."

- `ui/screen/player/PlayerViewModel.kt` (the summary entry at the end of the file) — append to its summary: "openShuffle receives the `ShuffleGroupEntity` and delegates the within-group order to `ShuffleGroupSortPolicy`." Also replace the final note line "`openShuffle()` path is unchanged." with: "`openShuffle()` now receives a `ShuffleGroupEntity` and reads the within-group order from `ShuffleGroupSortPolicy`; queue building and playback behavior are unchanged."

Add a feature bullet in the changes/run notes section (after the existing `playback/shuffle/ShuffleManager.kt` line):

- `core/model/shuffle/ShuffleGroupEntity.kt`, `ShuffleGroupOrder.kt`, `ShuffleGroup.kt`, `core/sort/ShuffleGroupSortPolicy.kt` — per-entity Advance Shuffle within-group order and direction; genre/folder group shuffle enabled; defaults preserve the old track/title order.

Also update the existing `res/values/arrays.xml` / `res/values/strings.xml` / `res/xml/preferences_screen_playback.xml` entries if the docs list them: add `pref_shuffle_album_song_order_*`, `pref_shuffle_artist_song_order_*`, `pref_shuffle_path_song_order_*` arrays, the six order ListPreferences, and the `shuffle_*_song_order_title` / `shuffle_order_*` / `genres_shuffle` / `folders_shuffle` strings.

## AGENTS.md

In the condensed Repository Code Map:

- `core/model/` — change "shuffle/ (three-state model and behavior)" to "shuffle/ (three-state model and behavior, group-shuffle entity/order model)".
- `core/sort/` — change "Locale-aware sorting (SortCollator, SortMode, SongPlayStatisticsCache)." to "Locale-aware sorting (SortCollator, SortMode, SongPlayStatisticsCache, ShuffleGroupSortPolicy)."
- `playback/shuffle/` — change "— MediaItem resolution (incl. AAOS, folders, composers and current queue), Auto media buttons and smart shuffle modes." to "— MediaItem resolution (incl. AAOS, folders, composers and current queue), Auto media buttons and smart shuffle modes; Advance Shuffle within-group order per entity."
- `util/Preferences.kt` — append "per-entity Advance Shuffle within-group order" to the settings list.
- `ui/screen/library/` — append to the library bullet: "Genres and Folders lists expose Advance Shuffle by group, with per-entity within-group order."

## docs/agents/domain.md

No change: no ADR was added or superseded; the ADR count is unchanged.
