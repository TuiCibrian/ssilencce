# tags-index-fw12c

## Why

Run-12 fw3 user decisions 5B and 7A:

- The temporary "Lyrics status" section should become a general **Tags**
  section that lists every custom user text tag found in the library
  (`TXXX` descriptions, Vorbis/FLAC custom fields, MP4 freeform atoms),
  grouped by tag name -> distinct values with song counts -> songs.
- Custom tags must be editable on any song from both the single-song and
  batch tag editors, with validation, verification and preserved batch
  undo/backup.
- Library search must match sort-name tags (`TITLESORT`/`TSOT`,
  `ARTISTSORT`/`TSOP`, `ALBUMSORT`/`TSOA`, `ALBUMARTISTSORT`/`TSO2`)
  case/accent-insensitively (e.g. "無能" with title sort "Munou" found by
  "munou").

Both (A) and (C) need one shared per-song extra-tags index so search never
reads files per query and MediaStore changes only re-read changed files.

## What Changes

- **Shared extra-tags index** (`data/local/tags/`): reads custom tags and
  the four sort-name fields through TagLib off the main thread; persists a
  compact JSON cache keyed by song id + date modified + size; refreshes
  incrementally on library/MediaStore changes; bounded memory; no per-search
  file reads; Room stays v12.
- **Custom tag classifier/rules** (`core/model/tag/`): documented
  denylist for standard/technical keys (brand fields, encoder settings,
  iTunes normalization/SMPB, ReplayGain, MusicBrainz, ACOUSTID, etc.),
  name validation and uppercase suggestion.
- **Tags section** replacing Lyrics status: new Compose screen
  (tag names -> values with counts -> songs with shared play-all header and
  normal song menu), new `nav_tags` destination, drawer entry key `tags`,
  in-place migration of saved `lyrics_status` navigation tokens to `tags`.
  Downloads still write `TXXX:LYRICS_STATUS`.
- **Custom tags in tag editors**: single-song and batch editors gain a
  "Custom tags" section (add/edit/remove name=value rows) written through
  the existing TagLib `MetadataWriter` and verified with
  `TagWriteVerifier`; batch journal backup/undo/rollback preserved.
- **Sort-name search**: `RealSongRepository.songs(query)` (and ghost/extra
  song paths) also match normalized sort-name values from the shared index,
  case/accent-insensitively, without file reads.
