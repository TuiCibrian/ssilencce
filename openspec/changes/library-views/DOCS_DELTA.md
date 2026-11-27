# Docs delta — library-views

## docs/FEATURES.md

Add to **5. Library & browsing** (same bullet style):

- **Artist album grouping** — Regular artist details split albums into **Albums** (the artist is the
  album artist) and **Appears on** (another album artist), in both grid and horizontal album modes.
  Album rows show the number of the artist's songs in that album. Album-artist and composer details
  keep a single album list, and the appearance section is omitted when empty.
- **Genre album artists and composers** — Genre detail's View selector adds **Album artists** and
  **Composers** beside Songs/Albums/Artists, derived from the same genre song snapshot. Composers
  uses the API 30+ composer column and is hidden below Android 11, matching the Composers category.
- **Song row extra info** — Settings > Library offers a multi-field picker (up to two of: date
  modified, date added, duration, bitrate and format, play count, last played, year, track number,
  file name) rendered on a dedicated extra line in song lists, compact/detailed album and artist
  song rows, folder song rows, search results and Home song suggestions. The default empty selection
  preserves the existing rows. Play count and last played use the existing play-statistics snapshot
  without querying the database on the main thread.

## docs/MISSING_FEATURES.md

- Remove the **Sub-categorization** bullet in section **5. Library & browsing** (artist album
  grouping, artists-by-albums via the albums-first artist detail with counts, and genre
  album-artist/composer subcategories are now present; album composer filtering and genre
  Songs/Albums/Artists already existed).
- Remove the **Third-line list info** bullet in section **5. Library & browsing** (the configurable
  multi-field picker and the compact/Home extra line are now present).

## docs/CODE_MAP.md

Add new per-file entries using the existing Purpose / Responsibilities / Inputs / Outputs /
Dependencies / Consumed by / Related files / Notes format:

- `core/model/ArtistAlbumGrouping.kt` — Pure grouping of an artist's albums into album-artist
  albums and track-artist appearances; album-artist/composer details return a single group.
- `core/model/list/SongListInfo.kt` — Optional song-row fields and their formatting; preference
  encode/decode capped at two fields; reads play count/last played from values supplied by the
  caller; approximate kbps from file size/duration and file-extension format.
- `ui/adapters/song/SongListInfoBinder.kt` — Binds the optional extra line in song rows; reads the
  preference, requests a non-blocking play-statistics refresh and hides the line when empty.
- `ui/dialogs/SongListInfoDialog.kt` — Compose multi-select dialog with a two-field limit and the
  Settings > Library entry point.

Update existing entries:

- `core/model/GenreSubcategory.kt` — add `AlbumArtists` and `Composers`.
- `data/model/GenreContent.kt` — add `albumArtists`/`composers` collections.
- `data/local/repository/ArtistRepository.kt` — add `albumArtistsForSongs()` and
  `composersForSongs()` genre-snapshot grouping.
- `data/local/repository/Repository.kt` — `genreContent()` also derives album-artist and composer
  groups.
- `core/sort/SongPlayStatisticsCache.kt` — add `snapshotOrEmpty()` and `ensureLoaded()`; blocking
  snapshot stays for sorting, UI reads are non-blocking.
- `ui/screen/library/artists/ArtistDetailFragment.kt` — Albums/Appears on sections in grid and
  horizontal modes, concat-adapter rebuild policy, album song counts.
- `ui/screen/library/genres/GenreDetailFragment.kt` — album-artist/composer adapters, sorting,
  quick search, playback and menu handling; composers hidden below API 30.
- `ui/adapters/album/SimpleAlbumAdapter.kt` — optional `showSongCount` row text.
- `ui/adapters/song/SongAdapter.kt`, `ui/adapters/SearchAdapter.kt`, `ui/adapters/FileAdapter.kt` —
  bind the extra line and avoid duplicate date-modified suffixes.
- `ui/component/base/MediaEntryViewHolder.kt` — expose the optional `text_extra` view.
- `util/Preferences.kt` — `song_list_info_fields` preference.
- `extensions/media/DataExt.kt` — add `Song.listDateAdded()`.
- Layouts `item_list.xml`, `item_song.xml`, `item_song_detailed.xml`, `item_image.xml` — add the
  hidden-by-default extra text line.
- Layout `item_image_text.xml` — horizontal album card with a secondary text line used by artist
  detail so album song counts remain visible in horizontal album mode.
- `App.kt` — warm the play-statistics cache only when the selected fields need it.

## docs/agents/domain.md

No ADR count change: this is UI/library behavior on the existing data layer, with no new
architectural decision that needs an ADR.

## AGENTS.md

Update the Repository Code Map bullets:

- `core/model/` — mention `ArtistAlbumGrouping` (album-artist vs track-artist album grouping).
- `core/model/list/` — mention configurable song-row info fields (`SongListInfoField`).
- `data/local/repository/` — mention `albumArtistsForSongs()`/`composersForSongs()` and the extended
  genre content.
- `ui/adapters/` — mention the shared `SongListInfoBinder` extra line.
- `ui/dialogs/` — mention `SongListInfoDialog`.
- `util/Preferences.kt` — mention `song_list_info_fields`.

## Decisions

- The brief's “albums of an artist grouped by album-artist vs artist” is implemented in artist
  detail as **Albums** vs **Appears on** sections. Album grid/list sub-categorization on the global
  Album tab is not added; the existing album sort by album artist already covers that ordering.
- “Artists by albums” is implemented as the albums-first artist detail with per-album song counts;
  the artist list already shows album and song counts.
- Grouping is always on when the artist has appearances; no new preference is added, and the layout
  is identical to the old single-section list when all albums belong to the artist.
- Composers in genre detail are offered only on API 30+ because the app's composer data comes from
  the MediaStore composer column, matching the existing Composers category.
- The legacy `show_list_date_modified` suffix stays for existing users. When the new picker also
  selects Date modified, the legacy suffix is skipped on that row so the date is not duplicated.
- Play count/last played are read from the in-memory snapshot; `ensureLoaded()` refreshes it on an
  IO coroutine and the first frame may omit those two fields until the snapshot arrives.
