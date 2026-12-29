# DOCS_DELTA — lyrics-status-fw12b

Apply these edits to the canonical docs (docs agent owns ADR-085/`AGENTS.md`
sync; wording below is ready to paste).

## Contract changes (note for merger/docs-sync)

- `LyricsStatus.tconValue` is renamed `LyricsStatus.tagValue` (same verbatim
  strings). New helpers: `LyricsStatus.writesTagFrame`,
  `LyricsStatus.fromTagValue(...)`, `LyricsStatus.isLyricsStatusMarker(...)`,
  constants `LYRICS_STATUS_DESCRIPTION` (`"LYRICS_STATUS"`), `MARKER_TO_FIX`
  (`"Letra a corregir"`), `MARKER_NOT_SYNCED` (`"No sincronizado"`).
- `DownloadTagWriter.verify(mp3, metadata, lyricsStatus = null)` gained an
  optional third parameter; the only caller (`WorkDownloadManager`) passes
  the job's persisted lyrics status.
- `DownloadTrackMetadata` gained `genres: List<String>` (catalog album
  genres, serialized with a default so older job JSON still decodes).

## docs/FEATURES.md

- Replace the run-12 "Tags & lyrics" bullet's TCON sentence ("with `TCON` as
  the lyrics-status marker (`No sincronizado` / `Letra a corregir`; empty
  when synced or instrumental)") with: "with `TCON` carrying the real genre
  (catalog album genres joined with the configured multi-value separator,
  default `; `, or the genre edited in the review step) and the lyrics
  status in a `TXXX:LYRICS_STATUS` frame (`No sincronizado` /
  `Letra a corregir`; absent when synced or instrumental)".
- In the matching numbered library/screens section, add a bullet:
  "**Lyrics status** — A Compose section (Aurora drawer › Discover › Lyrics
  status, hideable/reorderable in the navigation editor; all flavors)
  listing library songs grouped as *Lyrics to review* (`Letra a corregir`)
  and *Not synced / missing* (`No sincronizado`), each with its count and
  the shared play-all header (per-group saved play order). The status is
  read from `TXXX:LYRICS_STATUS` via TagLib, with backward compatibility
  for legacy files whose whole `TCON` genre is one of the two markers, and
  downloads also match their Room `lyrics_status` row. The index is built
  off the main thread only while the screen is open, cached in process,
  and invalidated on library change. Tapping a row opens the lyrics
  editor (to-review) or the sync editor (not-synced); long-press (or the
  overflow button) shows the normal song menu. The two legacy marker
  values are excluded from genre lists and genre grouping everywhere they
  are derived."
- In the Multi-value tags bullet, append: "The legacy lyrics-status
  markers `Letra a corregir` / `No sincronizado` are never treated as
  genres: split genre names filter them out, and the MediaStore genre list
  and per-song genre resolution exclude them."

## docs/CODE_MAP.md

- `core/model/download/LyricsStatus.kt` — update Responsibilities: "`tagValue`
  (`Synced`/`Instrumental`/`Error` -> `""` with no frame written,
  `Unsynced`/`None` -> `"No sincronizado"`, `ToFix` -> `"Letra a corregir"`,
  written to `TXXX:LYRICS_STATUS` since run-12 fw2) plus `writesTagFrame`,
  `fromTagValue` (trimmed, case-insensitive; the not-synced marker resolves
  to `None`) and `isLyricsStatusMarker` for legacy `TCON` markers."
- `core/model/download/DownloadTrackMetadata.kt` — add to Responsibilities:
  "`genres` carries the catalog album genres; `genre` is the editable
  preset (catalog genres joined with `; `); `withCatalogEnrichment` keeps
  each list/string when the genre field was user-edited."
- `data/download/DownloadTagWriter.kt` — update: "`TCON` is the real genre
  and the status goes to `TXXX:LYRICS_STATUS`; `verify` optionally takes the
  expected `LyricsStatus`."
- `data/download/Id3DownloadTagWriter.kt` — update Responsibilities: "`TCON`
  from `expectedGenre` (catalog genres joined with the first configured
  multi-value separator token, `;`/` ,` spaced, default `; `, unless the
  genre was user-edited; blank for empty/marker values) and
  `TXXX:LYRICS_STATUS` only for statuses with a non-empty `tagValue`;
  `verify` re-reads and requires the exact genre `TCON` (never a marker)
  and the exact status frame (or its absence for healthy/Error)".
- `data/download/Id3v23TagCodec.kt` — add: "`TXXX` body builder/parser
  (`txxxBody`/`parseTxxx`, UTF-16 with BOM) for `TXXX:LYRICS_STATUS`."
- `data/download/DeezerDtos.kt` / `DeezerMusicCatalog.kt` — note: the album
  detail DTO keeps `genres` as raw `JsonElement`; `genreNames()` tolerantly
  parses `{"data":[{"name":…}]}` (bare arrays/strings too) and
  `metaFromListTrack` fills `genres` + the `; `-joined `genre` preset for
  album, playlist and full-track flows (browse/search tracks stay empty).
- `data/local/MetadataReader.kt` — add constant `LYRICS_STATUS`
  (`"LYRICS_STATUS"` property key for the `TXXX` description).
- `data/local/lyrics/LyricsStatusIndexStore.kt` (new) — "Process-cached
  lyrics-status index: builds `LyricsStatusIndex(toFix, notSynced)` on IO
  from `Repository.allSongs()` by scanning each file once through
  `MetadataReader` (TXXX, then legacy TCON marker), falling back to Room
  `lyrics_status` rows matched by song id/path; sorted with
  `SongSortMode.AllSongs`; generation-guarded cache invalidated by
  `invalidate()` on library change; only flagged `Song` refs are retained."
- `data/local/room/DownloadLyricsStatusDao.kt` — add `all()` query
  (schema unchanged, Room stays v12).
- `data/local/repository/TagSplitResolver.kt` — `genreNames` filters out
  lyrics-status markers so split genre grouping never lists them.
- `data/local/repository/GenreRepository.kt` — the MediaStore genre list
  (`getGenresFromCursor`) and per-song `genre(song)` exclude/empty
  lyrics-status markers (both split and non-split paths).
- `core/model/navigation/NavigationCustomization.kt` — `AuroraDrawerDiscover`
  gains the default `lyrics_status` entry (`R.string.lyrics_status_label`,
  `ic_lyrics_outline_24dp`), editable via the navigation editor.
- `ui/component/compose/aurora/AuroraNavigation.kt` — routes the
  `lyrics_status` drawer entry to `R.id.nav_lyrics_status`.
- `core/model/library/PlayAllMode.kt` — new screen types
  `LyricsStatusToFix` / `LyricsStatusNotSynced` with their own preference
  keys for the two group play-all headers.
- `ui/screen/lyricsstatus/LyricsStatusFragment.kt` /
  `LyricsStatusScreen.kt` / `LyricsStatusViewModel.kt` (new) — Compose
  Lyrics status section: `CollapsibleAppBarScaffold` title/back, per-group
  `AuroraSectionHeader` + shared `LibraryPlayAllHeader`, cover/title/artist
  rows (tap = lyrics editor or sync editor, long-press/overflow = the
  normal `menu_item_song` popup anchored at the row), shared
  loading/empty states; fragment extends `AbsMainActivityFragment` so
  `MediaEvent.MediaContentChanged` invalidates the index.
- `res/navigation/graph_main.xml` — `nav_lyrics_status`
  (`LyricsStatusFragment`).
- `MainModule.kt` — registers the `LyricsStatusIndexStore` single
  (dataModule) and the `LyricsStatusViewModel` (viewModule).

## AGENTS.md (Repository Code Map)

- `core/model/download/`: replace "`LyricsStatus` with its TCON mapping"
  with "`LyricsStatus` with its `TXXX:LYRICS_STATUS` tag mapping and legacy
  `TCON` marker helpers".
- `data/local/`: add `lyrics/LyricsStatusIndexStore` (process-cached
  TXXX/legacy-TCON/Room lyrics-status index) next to the lyrics entries.
- `ui/screen/`: add `lyricsstatus/` (Compose Lyrics status section) next to
  `lyrics/`; mention the Discover drawer entry in the Aurora drawer text if
  space allows.
- `res/`: navigation graphs list gains `nav_lyrics_status`.

## docs/architecture/ADR-085-in-app-downloads.md

Amend (do not supersede wholesale): replace the "`TCON` as the lyrics-status
marker (empty for Synced/Instrumental, "No sincronizado" for Unsynced/None,
"Letra a corregir" for ToFix; no frame for Error/null)" text with: "`TCON`
carries the real genre (catalog album genres joined with the configured
multi-value separator, default `; `; omitted when empty), and the lyrics
status lives in `TXXX:LYRICS_STATUS` ("No sincronizado" for Unsynced/None,
"Letra a corregir" for ToFix; no frame for Synced/Instrumental/Error/null).
The Room `lyrics_status` table is unchanged. Legacy files whose whole
`TCON` is one of the two markers still count as that status in the app and
are excluded from genre lists/grouping. (Run-12 fw2.)"

## Decisions

- Separator: the first token of `Preferences.tagSplitSettings.separators`
  joined the genres; `;` becomes `; ` and `,` becomes `, ` for readability,
  no configured separator falls back to `; `. Catalog `genre` preset stays
  `; `-joined for the review UI; a user-edited genre (tracked via
  `editedFields`) always wins over the catalog list at tag-write time.
- Catalog genres come only from Deezer album detail (album, playlist
  tracks' albums, full-track lookup). Browse/search results keep empty
  genres; enrichment fills them on resolve. The Deezer `genres` payload is
  parsed tolerantly from raw JSON so an unexpected shape yields no genres
  instead of failing album loads.
- Status precedence in the index: `TXXX:LYRICS_STATUS` (TagLib, key matched
  case-insensitively, optional `TXXX:` prefix tolerated) > legacy whole-
  `TCON` marker (TagLib genre, then MediaStore genre) > Room
  `lyrics_status` (by song id, then path). Room rows with no library song
  yet are ignored until a rescan surfaces them. The not-synced marker maps
  to `LyricsStatus.None` (it cannot distinguish Unsynced); both group
  together regardless.
- Genre exclusion scope: genre lists/grouping and per-song genre
  resolution (split resolver, MediaStore genre list, `genre(song)`).
  The raw MediaStore `genreName` on song rows/details and in the tag
  editor is left untouched until files are retagged.
- Row tap: ToFix opens the lyrics editor (`startInSync=false`), NotSynced
  opens the sync editor (`startInSync=true`). Long-press/overflow shows
  the normal song menu anchored at the row (invisible 1px anchor view),
  with Play operating on the row's group list and its `QueueSource`.
- Play-all headers are per group, each with its own persisted
  `PlayAllScreenType` mode, played through `playAllFromHeader` with a
  `QueueSource.smartList("LyricsStatus<Group>", …)`.
- Cache: in-process only, built lazily on IO while the screen is open
  (sequential TagLib reads, cancellation-checked), invalidated by the
  shared `MediaEvent.MediaContentChanged` path and refreshed on resume.
  No polling, no background scan.
- The screen is reachable from the Aurora Discover drawer group by
  default and through the navigation editor / drawer edit mode; it is not
  added to the ribbon/More catalogs or to bottom-search destinations.
