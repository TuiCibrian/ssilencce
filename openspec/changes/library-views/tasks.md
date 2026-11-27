# Tasks: Library sub-categorization and configurable song-row info

## 1. Artist detail sub-categorization

- [x] 1.1 Add a pure `ArtistAlbumGrouping` policy that separates album-artist albums from track-artist appearances.
- [x] 1.2 Show an **Appears on** album section (grid and horizontal) in artist detail; keep a single **Albums** section when there are no appearances.
- [x] 1.3 Show song counts in artist-detail album rows.

## 2. Genre subcategories

- [x] 2.1 Extend `GenreSubcategory` with `AlbumArtists` and `Composers`.
- [x] 2.2 Extend `GenreContent` and `Repository.genreContent()` with album-artist and composer groups derived from the genre songs.
- [x] 2.3 Wire the new options into the genre detail View selector, adapters, sorting, quick search, playback and empty states.

## 3. Configurable song-row extra info

- [x] 3.1 Add `SongListInfoField` and `SongListInfoPolicy` (encoding, field formatting, max two fields, play-stat dependency).
- [x] 3.2 Add the `song_list_info_fields` preference and a non-blocking play-statistics read path.
- [x] 3.3 Bind the extra line in `SongAdapter`, `SearchAdapter` and `FileAdapter`; add `text_extra` to the four song row layouts.
- [x] 3.4 Add the Compose multi-select dialog with a two-field limit and the Settings > Library entry with a live summary.
- [x] 3.5 Skip the legacy date-modified suffix when the extra line already shows date modified.

## 4. Documentation and verification

- [x] 4.1 Write `DOCS_DELTA.md` with the exact doc updates and decisions.
- [x] 4.2 Run the orchestra compile gate until green.
- [x] 4.3 Self-review the diff for debug code and unrelated edits.
