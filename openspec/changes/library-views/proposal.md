# Proposal: Library sub-categorization and configurable song-row info

## Why

Two library residuals remain after the earlier sub-categorization and list-display passes:

- Artist detail does not distinguish albums where the artist is the album artist from albums where
  the artist only appears as a track artist, and album rows do not show how many of the artist's
  songs each album contains.
- Genre detail only offers Songs, Albums and Artists, while album-artist and composer groupings are
  already available elsewhere in the library.
- Song rows only expose the legacy date-modified suffix. There is no configurable multi-field extra
  line for song lists, compact album/artist rows or Home song suggestions.

## What Changes

- Split regular artist detail albums into **Albums** (artist is the album artist) and **Appears on**
  (album artist is somebody else), for both grid and horizontal album modes. Album rows in artist
  detail show song counts. The sections are omitted when one group is empty, so existing libraries
  keep the current single-section layout.
- Add **Album artists** and **Composers** options to the genre detail View selector, derived from
  the same genre song snapshot used by the existing Songs/Albums/Artists options.
- Add a configurable **Song row extra info** picker with up to two fields: date modified, date
  added, duration, bitrate and format, play count, last played, year, track number and file name.
  The selected fields render on a dedicated third line in `item_list`, `item_song`,
  `item_song_detailed` and the Home `item_image` song row.
- Keep the legacy date-modified suffix, but skip it on a row when the new picker already renders
  date modified, avoiding a duplicate value.
- Add the picker to Settings > Library. Default is no extra fields, which preserves current rows.
- No Room schema, dependency or version change.

## Impact

- New: `ArtistAlbumGrouping`, `SongListInfoField`/`SongListInfoPolicy`, `SongListInfoDialog`,
  OpenSpec change.
- Modified: artist detail, simple album adapter, genre subcategory/detail, genre repository
  grouping, preferences, settings library screen, song adapters, layouts, English strings.
- Existing default behavior is unchanged when the new preference is empty.
