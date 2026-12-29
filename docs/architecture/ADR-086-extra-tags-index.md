# ADR-086: Shared Per-Song Extra-Tags Index (Tags Section, Sort-Name Search, Custom-Tag Editing)

## Status

Accepted (run 12 fix wave 3). Related decisions: ADR-007 (MediaStore source of truth), ADR-024 (Metadata TagLib), ADR-051 (batch tag-write integrity), ADR-063 (entity menu customization), ADR-085 (in-app downloads still write `TXXX:LYRICS_STATUS`). Room stays v12.

## Context

The Tags section and library sort-name search both need per-song custom tags and the four sort-name tags without reading audio files per query or rescanning the whole library on every MediaStore change. TagLib's property map flattens ID3 `TXXX` descriptions, Vorbis/FLAC comments and MP4 freeform atoms into uppercase keys, so custom tags must be separated from standard and technical keys by a documented denylist. The temporary run-12 fw2 "Lyrics status" section was a single-purpose screen reading `TXXX:LYRICS_STATUS`; the final run-12 fw3 requirement is one general Tags section plus custom-tag editing in both tag editors.

## Decision

- **One shared index.** One `ExtraTagsIndex` (Koin single) reads both custom tags and `TITLESORT`/`ARTISTSORT`/`ALBUMSORT`/`ALBUMARTISTSORT` (plus raw `TSOT`/`TSOP`/`TSOA`/`TSO2` aliases) via TagLib `ExtraTagsReader` off the main thread. It persists a compact versioned JSON cache (`files/extra_tags_index.json`) keyed by song id + date modified + size; refresh is incremental and triggered at app start, on MediaStore changes, on tag-editor save invalidation (`invalidateSongs`) and when the Tags screen opens. The in-memory snapshot stores only bounded compact entries (max 64 custom tags/song, 16 values/tag, 1024-character values, 256-character sort fields) with pre-normalized sort names. Search and the Tags screen query only that snapshot; they never open audio files per query. To keep the Koin singleton graph acyclic with `RealSongRepository` (which depends on the shared index), its `Repository` dependency is a `Lazy<Repository>` resolved only inside the off-main `refreshWithSongs()` refresh (after the persisted cache load, under the refresh mutex); `MainModule` wires `repository = lazy { get<Repository>() }` so construction never resolves `Repository`.
- **Documented classifier.** `CustomTagRules` is the single classifier/validator: a documented denylist rejects standard schema keys (title/artist/album/sort/genre/date/track/disc/credits/URLs/podcast), brand/encoder technical keys, iTunes normalization/SMPB, ReplayGain/R128, MusicBrainz/AcoustID/MusicIP, picture/complex keys and `COMMENT:`/`LYRICS:`/`URL:`/`PERFORMER:` variants. Raw `TXXX:` and MP4 freeform `----:...:` prefixes are stripped to the canonical name first; `LYRICS_STATUS` is intentionally allowed. Only MP4 freeform atoms TagLib exposes in its property map are listed.
- **Tags section replaces Lyrics status.** A Compose Tags section (Aurora drawer Discover -> Tags; hideable/reorderable/promotable via the navigation editor; all flavors) lists custom tags grouped tag name -> distinct values with song counts -> songs, with the shared play-all header (saved per-tag/value play order under hashed `play_all_mode_tag_<hex>` keys) and the normal song menu. Saved `lyrics_status` drawer tokens (including hidden `-lyrics_status`) migrate at read time to `tags`; the old `LyricsStatusIndexStore`, `ui/screen/lyricsstatus` package, `nav_lyrics_status` destination and its unused `PlayAllScreenType` entries/strings are removed. Downloads still write `TXXX:LYRICS_STATUS`, which appears as the `LYRICS_STATUS` custom tag.
- **Sort-name search.** Library search also matches the sort-name tags case- and accent-insensitively (NFD, combining marks stripped, root lowercase, whitespace collapsed) by reading only the in-memory snapshot: song search (including ghost and supplementary extra-format songs), album search, artist and album-artist search, and basic-filter searches within genre, playlist, year and folder results (sort-only matches are appended to existing MediaStore LIKE results).
- **Custom-tag editing.** The single-song tag editor and batch tag editor add a **Custom tags** section (shared `CustomTagEditorUi`): name/value validation (required, max 64 ASCII printable characters excluding `=`/`:`, not a reserved/technical name, unique; values max 1024 characters), existing untouched rows preserved as-is, edit/remove/restore semantics (Clear old + Set new, Clear/restore, Set for new), batch union with common values prefilled and "Varies across files" rows requiring a value. Writes go through the existing TagLib `MetadataWriter` and `TagWriteVerifier` read-back (`verifyCustom`, `CustomTagWriteResult`); single-song save fails on validation or verification mismatch, and batch changes keep the existing journal backup/rollback/session undo and report per-custom-tag status.

## Consequences

- No Room migration; the cache is app-private and rebuildable if lost or corrupt.
- First run after install/update reads each file once on IO; external tag edits are picked up after a MediaStore change; tag-editor saves force a re-read even when date/size are unchanged.
- Custom tag names are normalized uppercase and restricted to cross-format-safe characters; multiple values for one custom tag are displayed/aggregated with `"; "`.
- Non-iTunes MP4 freeform atoms that TagLib does not expose in property maps are not listed; custom-key writes map to `TXXX` on ID3, Vorbis comments on FLAC/OGG and `----:com.apple.iTunes:<name>` on MP4 through TagLib.
- `TXXX:LYRICS_STATUS` and legacy whole-`TCON` marker handling in tag/status parsing remain compatible, while genre lists and genre splitting exclude the two legacy marker strings.

## Related

- `openspec/changes/tags-index-fw12c/`, `openspec/changes/lyrics-status-fw12b/`, `openspec/changes/genre-split-fw12c/`.
- `docs/FEATURES.md` section 4 (Tags), section 6 (Sort-name search), section 10 (Custom tags in tag editors); `docs/CODE_MAP.md` run-12 fw2/fw3 section.
