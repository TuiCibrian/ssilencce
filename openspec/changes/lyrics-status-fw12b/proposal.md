# Lyrics status fw12b

## Why
The library used the genre frame (`TCON`) as a lyrics-status marker
("Letra a corregir" / "No sincronizado"), so real genres could not live in
`TCON` and the markers polluted genre lists. The status moves to a dedicated
ID3v2.3 `TXXX:LYRICS_STATUS` frame (absent = OK), `TCON` carries the real
genre again, and the app gains a "Lyrics status" section listing the flagged
songs so they can be fixed in the lyrics editor/sync screen.

## What Changes
- Downloads tag writer: `TCON` = real genre (catalog album genres joined with
  the configured multi-value separator, default "; ", or the user-edited
  genre; omitted when empty or a legacy marker). Lyrics status goes to
  `TXXX:LYRICS_STATUS` (only `ToFix`/`Unsynced`/`None` write a frame).
  Read-back verification checks the genre `TCON` and the status frame.
  Room `lyrics_status` behavior unchanged.
- `LyricsStatus` model: `tconValue` renamed to `tagValue` (same verbatim
  strings) plus marker helpers (`fromTagValue`, `isLyricsStatusMarker`).
- New "Lyrics status" Compose section (all flavors): grouped lists
  "Lyrics to review" and "Not synced / missing" with counts and the shared
  play-all header per group. Status read from `TXXX:LYRICS_STATUS` via
  TagLib (`MetadataReader`), legacy `TCON` markers still count, and Room
  `lyrics_status` rows for downloads are included. Index built off the main
  thread only while the screen is open, cached in process, invalidated on
  library (MediaStore) change. Row tap opens the lyrics editor (to-review)
  or sync editor (not-synced); long-press shows the normal song menu.
- Legacy markers are excluded from genre lists/grouping (split resolver and
  the MediaStore genre list/per-song genre resolution).
- Reachable from the Aurora drawer Discover group (default entry, editable
  via the navigation editor / drawer edit mode).
