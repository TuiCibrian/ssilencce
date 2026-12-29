# DOCS_DELTA - tags-index-fw12c

Apply these edits to the canonical docs (docs agent owns `AGENTS.md` and ADR
numbering; wording below is ready to paste). If the pending
`lyrics-status-fw12b` delta has been applied first, its "Lyrics status"
section bullet is superseded by the Tags bullet below; its
`TXXX:LYRICS_STATUS` / real-genre wording remains valid.

## Contract / model changes (note for merger/docs-sync)

- New `core/model/tag/CustomTagRules.kt`: `CustomTagValue`,
  `CustomTagOperation { Set(value), Clear }`, `CustomTagValidationError`,
  `CustomTagRules` (documented standard/technical denylist,
  `normalizeName`, `canonicalName`, `isCustomTagKey`, `nameError`,
  `valueError`, `MAX_NAME_LENGTH = 64`, `MAX_VALUE_LENGTH = 1024`,
  `DISPLAY_VALUE_SEPARATOR = "; "`).
- New `data/local/tags/ExtraTagsReader.kt`: `SongExtraTags`,
  `ExtraTagsNormalizer`, `ExtraTagsReader` (reads custom tags and
  `TITLESORT`/`ARTISTSORT`/`ALBUMSORT`/`ALBUMARTISTSORT` plus raw
  `TSOT`/`TSOP`/`TSOA`/`TSO2` aliases through TagLib `MetadataReader`).
- New `data/local/tags/ExtraTagsIndex.kt`: shared per-song index +
  bounded in-memory `Snapshot`, persisted JSON cache
  `files/extra_tags_index.json` (`CachedSongExtraTags(songId, dateModified,
  size, sortTitle, sortArtist, sortAlbum, sortAlbumArtist, customTags)`),
  `refresh()`, `invalidateSongs(ids)`, `invalidateAll()`, `matchedSongIds`,
  `matchesSortQuery`, `matchesSortNormalized`.
- `TagEditPlan` and `BatchTagEditPlan` gained `customTags:
  Map<String, CustomTagOperation>`; `hasChanges`/`isValid`/
  `toPropertyOverrides()` include them (`BatchTagEditPlan.changedCustomTags`,
  `planFor` propagates `customTags`).
- `TagWriteVerifier` gained `verifyCustom(operations, after)` returning
  `List<CustomTagWriteResult>` and `fileStatus(results, customResults = ...)`.
  `FieldWriteStatus` is reused for custom verification results.
- `FileWriteReport` gained `customTags: List<CustomTagWriteResult>` (default
  empty); `BatchWriteReport` gained `requestedCustomTags: Set<String>`
  (default empty) and includes them in `isFullSuccess`.
- `MetadataWriter` gained `customTagOperations(...)`; single `write(...)`
  verifies custom operations by read-back and fails the file on mismatch;
  `writeBatch(...)` includes `plan.customTags` in the early-empty check,
  property overrides, `verifyCustom`, file status, cancelled/failed/skipped
  reports and the returned `BatchWriteReport`.
- `TagEditorViewModel.write(context, propertyMap, customTagOperations =
  emptyMap())`; `TagEditorViewModel` and `BatchTagEditorViewModel`
  constructors gained `extraTagsIndex: ExtraTagsIndex`;
  `TagEditorResult` gained `customTags: List<CustomTagValue>`.
  `AbsTagEditorActivity` gained `protected open fun customTagOperations()`.
- `RealSongRepository` constructor gained `extraTagsIndex: ExtraTagsIndex`
  and exposes `songsBySortMatch(query)`; `songs(query)` and
  `ghostSongs(query)` include sort-name matches; `AlbumRepository.albums`,
  `ArtistRepository.artists`/`albumArtists`, and `RealSearchRepository`'s
  basic-filter song searches add sort-name matches from the same index.
- `Preferences` gained `tagPlayAllMode(tagName, value)` /
  `setTagPlayAllMode(tagName, value, mode)` (hashed
  `play_all_mode_tag_<hex>` keys).
- `NavigationCustomization`: Discover catalog key `tags` (`R.string.tags_label`,
  `ic_tag_24dp`), `migrateLegacyNavigationKey` maps saved `lyrics_status`
  tokens (including hidden `-lyrics_status`) to `tags`.
- Removed: `data/local/lyrics/LyricsStatusIndexStore.kt`,
  `ui/screen/lyricsstatus/*`, `PlayAllScreenType.LyricsStatusToFix` /
  `LyricsStatusNotSynced`, `nav_lyrics_status`, and the `lyrics_status_*`
  English strings (no other locale contained them). Room remains v12.

## docs/FEATURES.md

- Section **4. Library & Organization**: add this bullet (and replace any
  applied "Lyrics status" bullet from `lyrics-status-fw12b` with it):

  - **Tags** - A Compose section (Aurora drawer Discover -> Tags; hideable,
    reorderable and promotable via the navigation editor; all flavors;
    saved `lyrics_status` drawer tokens migrate in place to `tags`) that lists
    every custom user text tag found in the library grouped by tag name ->
    distinct values with song counts -> songs. Custom tags are read through
    TagLib from ID3 `TXXX` descriptions, Vorbis/FLAC custom fields and the
    MP4 freeform atoms TagLib exposes in its property map; a documented
    denylist ignores standard schema keys and technical junk (`major_brand`,
    `minor_version`, `compatible_brands`, encoder/encoding settings,
    iTunes normalization/SMPB, ReplayGain/R128, MusicBrainz, AcoustID,
    MusicIP, pictures and user comment/lyrics/link variants). Tag names show
    value and distinct-song counts; each value shows its song count and a
    song list with the shared play-all header (saved play order per
    tag/value) and the normal song menu (tap plays the value's song list,
    long-press/overflow opens `menu_item_song`). Data comes from the shared
    per-song extra-tags index: one off-main TagLib read per changed file,
    compact JSON cache in `files/extra_tags_index.json` keyed by song id +
    date modified + size, incremental refresh on MediaStore changes and tag
    saves, bounded per-song caps, no Room change. The Downloads pipeline
    still writes `TXXX:LYRICS_STATUS`, which appears here as the
    `LYRICS_STATUS` tag.

- Section **6. Search**: add this bullet:

  - **Sort-name search** - Library search also matches the sort-name tags
    `TITLESORT`/`TSOT`, `ARTISTSORT`/`TSOP`, `ALBUMSORT`/`TSOA` and
    `ALBUMARTISTSORT`/`TSO2` (ID3, Vorbis/FLAC and MP4 mappings), so a song
    titled "無能" with title sort "Munou" is found by typing "munou".
    Matching is case- and accent-insensitive (NFD, combining marks stripped,
    root lowercase, whitespace-collapsed) and reads only the shared
    in-memory extra-tags index snapshot, never audio files per query. It
    applies to song search (including ghost and supplementary extra-format
    songs), album search, artist and album-artist search, and the basic
    filter searches within genre, playlist, year and folder results (matched
    songs are appended to the existing results).

- Section **10. Metadata & Info**: add this bullet:

  - **Custom tags in tag editors** - The single-song tag editor and the
    batch tag editor include a **Custom tags** section listing editable
    name=value rows with Add tag, edit name/value and Remove (existing rows
    can be restored before saving; new rows are discarded on Remove). Names
    are validated (required, max 64 ASCII printable characters, no `=` or
    `:`, not a standard/technical tag name, unique among active rows;
    uppercase is suggested with an Uppercase action and
    character-capitalization keyboard) and values are validated (required,
    max 1024 characters); existing untouched rows are preserved as-is,
    including multi-value tags and files with unusual legacy custom keys.
    Saving writes through the existing TagLib `MetadataWriter` and verifies
    each custom Set/Clear with `TagWriteVerifier` read-back; the single-song
    editor blocks save on validation errors and reports verification failure
    as a save failure. In the batch editor rows are the union of custom tags
    across readable files with common values prefilled and "Varies across
    files" rows requiring a value to apply to all; batch changes share the
    existing journal backup, per-file rollback and session undo, and the
    report lists each custom tag's Written/Cleared/Unsupported/Mismatch
    status.

- Section **12. Downloads (github/fdroid only)** "Tags & lyrics": keep the
  `lyrics-status-fw12b` update (`TCON` real genre + `TXXX:LYRICS_STATUS`
  status) — this brief does not change the pipeline contract.

## docs/CODE_MAP.md

- Add entries (under the existing matching trees):

  - `core/model/tag/CustomTagRules.kt` - Custom tag rules and validation.
    Purpose: one shared classifier/validator for custom user text tags.
    Responsibilities: documented denylist (standard schema keys, brand/encoder
    junk, iTunes normalization/SMPB, ReplayGain/R128, MusicBrainz, AcoustID,
    MusicIP, picture/complex keys, `COMMENT:`/`LYRICS:`/`URL:`/`PERFORMER:`
    variants); `normalizeName`, `canonicalName` (strips `TXXX:` / MP4
    freeform `----:...:` prefixes), `isCustomTagKey`, `nameError` (required,
    max 64, ASCII 0x20-0x7D except `=`/`:`, reserved) and `valueError`
    (required, max 1024); models `CustomTagValue`, `CustomTagOperation`
    (`Set`/`Clear`), `CustomTagValidationError`. Consumed by:
    `ExtraTagsReader`, tag editors, `TagEditPlan`, `TagWriteVerifier`,
    `MetadataWriter`. Related: `TagEditField.kt`.
  - `data/local/tags/ExtraTagsReader.kt` - Per-file extra-tags reader.
    Responsibilities: `SongExtraTags` (four sort-name fields + custom tags
    map), `ExtraTagsNormalizer` (case/accent-insensitive NFD matching), and
    `ExtraTagsReader.read/fromPropertyMap/customTags` over `MetadataReader`
    (TagLib property map), canonicalizing keys and sorting names; aliases
    `TITLESORT`/`TSOT`, `ARTISTSORT`/`TSOP`, `ALBUMSORT`/`TSOA`,
    `ALBUMARTISTSORT`/`TSO2`. Consumed by: `ExtraTagsIndex`,
    `TagEditorViewModel`, `BatchTagEditorViewModel`.
  - `data/local/tags/ExtraTagsIndex.kt` - Shared per-song extra-tags index
    for the Tags section and sort-name search. Responsibilities: single
    Koin `single`; `refresh()` loads once and incrementally re-reads only
    songs whose `dateModified`/`size` changed or were force-invalidated via
    `invalidateSongs`; persists compact JSON cache
    `files/extra_tags_index.json` (versioned `ExtraTagsCacheFile`/`CachedSongExtraTags`);
    keeps bounded in-memory `Snapshot` (max 64 tags/song, 16 values/tag,
    1024-char values, 256-char sort fields; pre-normalized sort names) with
    `matchedSongIds`/`matchesSortQuery` for search; never reads files on
    query paths. Consumed by `App` (startup + MediaStore observer),
    `MainActivity` (first create refresh), `RealSongRepository`, tag editor
    ViewModels, `TagsViewModel`, `MainModule`. Related:
    `ExtraTagsReader.kt`, `MetadataReader.kt`, `Repository.kt`.
  - `ui/screen/tageditor/CustomTagEditorUi.kt` - Shared Compose custom-tag
    editor section for both tag editors. Responsibilities:
    `SingleCustomTagRow` model/initialization/validation/operations
    (`validateSingleCustomTagRows`, `singleCustomTagOperations`),
    `CustomTagsHeader` (title, Add tag, empty text) and
    `CustomTagEditorCard` (name/value fields, error supporting text, remove/
    restore icon buttons, "will be removed" state, "Varies across files"
    support text, uppercase hint + Uppercase action). Consumed by
    `SongTagEditorActivity`, `BatchTagEditorScreen`,
    `BatchTagEditorViewModel`. Related: `CustomTagRules.kt`.
  - `ui/screen/tags/TagsFragment.kt` - Fragment host for the Tags section.
    Responsibilities: ComposeView/route, refreshes on resume and
    `onMediaContentChanged`, `navigateBack` (internal level then nav up),
    row-click play through `PlayerViewModel.openSongs`, play-all through
    `playAllFromHeader`, normal session song menu anchored at row, queue
    source `Tags_<tag>_<valueHash>`.
  - `ui/screen/tags/TagsScreen.kt` - Compose UI for the three Tags levels:
    tag names (value/song counts), distinct values with song counts, songs
    with shared `LibraryPlayAllHeader` and `TagSongRow` (cover, title,
    artist/album, long-press/overflow menu); `BackHandler` steps internal
    levels; shared loading/empty states; `CollapsibleAppBarScaffold`.
  - `ui/screen/tags/TagsViewModel.kt` - Loads `ExtraTagsIndex.refresh()` and
    `Repository.allSongs()`, builds sorted `TagNameSongs`/`TagValueSongs`
    (distinct values, counts per value, distinct song count per tag, songs
    `SongSortMode.AllSongs` sorted), owns internal selection/back stack and
    per-tag/value `PlayAllMode` via `Preferences.tagPlayAllMode`.

- Update existing entries:

  - `core/model/tag/TagEditPlan.kt` - add: includes `customTags`
    (`Map<String, CustomTagOperation>`); `hasChanges`, `isValid` (Set names/
    values validated; Clear allowed), `toPropertyOverrides()` (Set trimmed,
    Clear null; names uppercased); `BatchTagEditPlan` propagates
    `customTags` in `planFor` and exposes `changedCustomTags`.
  - `core/model/tag/TagEditReport.kt` - add `CustomTagWriteResult(name,
    operation, status)`, `FileWriteReport.customTags`, and
    `BatchWriteReport.requestedCustomTags` in `isFullSuccess`.
  - `data/local/TagWriteVerifier.kt` - add `verifyCustom(operations, after)`
    read-back checks (Set written/unsupported/mismatch, Clear cleared/
    mismatch) and include custom results in `fileStatus`.
  - `data/local/MetadataWriter.kt` - add `customTagOperations(...)` for the
    single write path (verified by read-back, file fails on mismatch) and
    custom-tag handling in `writeBatch` reports/overrides/verification;
    custom tags preserve batch journal backup/rollback/undo.
  - `data/local/repository/SongRepository.kt` - add `ExtraTagsIndex`
    dependency, `songsBySortMatch(query)` and sort-name ID matching in
    `songs(query)`/`ghostSongs(query)` using only the in-memory snapshot.
  - `data/local/repository/AlbumRepository.kt`,
    `ArtistRepository.kt`, `SearchRepository.kt` - `albums(query)`,
    `artists(query)`, `albumArtists(query)` and basic-filter
    genre/playlist/year/folder song searches append
    `songRepository.songsBySortMatch(query)` (deduplicated; artist/
    album-artist name filtering keeps artists with sort-matched songs).
  - `core/model/navigation/NavigationCustomization.kt` - replace the
    Discover `lyrics_status` item with `tags`/`tags_label`/`ic_tag_24dp`;
    `migrateLegacyNavigationKey` maps saved `lyrics_status` (and hidden
    `-lyrics_status`) tokens to `tags` in `fromPreference`.
  - `ui/component/compose/aurora/AuroraNavigation.kt` - Discover drawer key
    `tags` routes to `R.id.nav_tags` (replaces `lyrics_status`).
  - `util/Preferences.kt` - add `tagPlayAllMode`/`setTagPlayAllMode`
    hashed per tag/value keys.
  - `MainModule.kt` - replace `LyricsStatusIndexStore` single with
    `ExtraTagsIndex(context, repository)`; inject it into
    `RealSongRepository`, `TagEditorViewModel`, `BatchTagEditorViewModel`;
    replace `LyricsStatusViewModel` with `TagsViewModel`.
  - `App.kt` - starts an IO refresh of `ExtraTagsIndex` at app startup and
    registers a process `MediaStoreObserver` that launches incremental
    refreshes on audio MediaStore changes.
  - `ui/screen/MainActivity.kt` - on fresh create (after permissions/setup
    flow) launches an incremental `ExtraTagsIndex.refresh()`.
  - `ui/screen/tageditor/SongTagEditorActivity.kt` - ComposeView custom-tags
    section appended after song fields (`SingleCustomTagRow` state from
    `TagEditorResult.customTags`), validation on save, custom operations
    merged into `propertyMap` and returned from `customTagOperations()`.
  - `ui/screen/tageditor/TagEditorResult.kt` / `TagEditorViewModel.kt` -
    custom tags included in `TagEditorResult` (via `ExtraTagsReader`),
    `write(...)` passes custom operations to `MetadataWriter` and after a
    successful save force-invalidates/refreshes those song ids in
    `ExtraTagsIndex`.
  - `ui/component/base/AbsTagEditorActivity.kt` - `writeTags` passes
    `customTagOperations()` to `TagEditorViewModel.write`.
  - `ui/screen/tageditor/BatchTagEditorViewModel.kt` - `BatchCustomTagRow`,
    `validateBatchCustomTagRows`, `batchCustomTagOperations`; `Ready` exposes
    `customTags`, `customTagErrors`, `changedCustomTagCount`, gates
    `canSave` and includes custom ops in `BatchTagEditPlan`; prepare reads
    per-file custom tags through `ExtraTagsReader`, aggregates common vs
    varies rows, add/edit/remove/restore actions, invalidates/refreshes
    written ids after save; skipped reports carry custom NOT_ATTEMPTED.
  - `ui/screen/tageditor/BatchTagEditorScreen.kt` / `BatchTagEditorActivity.kt` -
    Custom tags section in Ready list, save-bar summaries/errors and
    report rows for custom tag verification statuses; callbacks wired.
  - Deleted entries to remove if present: `data/local/lyrics/LyricsStatusIndexStore.kt`
    and `ui/screen/lyricsstatus/{LyricsStatusFragment,LyricsStatusScreen,LyricsStatusViewModel}.kt`.
  - `res/navigation/graph_main.xml` - `nav_lyrics_status` replaced by
    `nav_tags` (`com.ssilencce.ui.screen.tags.TagsFragment`,
    `@string/tags_label`).
  - `res/values/strings.xml` + `res/drawable/ic_tag_24dp.xml` - replace the
    `lyrics_status_*` strings with `tags_*` strings and add `custom_tags_*`
    plus `batch_tag_editor_custom_changes` (English only; other locales fall
    back); new tag glyph used by the drawer/editor/empty state.

## docs/MISSING_FEATURES.md

- No change required: no currently listed missing feature is closed or
  altered by this brief (the batch-editor runtime format-matrix note stays;
  custom tags are implemented, and the `lyrics-status-fw12b` "Lyrics status"
  entry, if applied, should be removed with that superseded feature).

## docs/agents/domain.md

- Update ADR count from 85 to 86 (next free number) and append to the ADR
  summary sentence: "ADR-086 adds one shared per-song extra-tags index
  (`ExtraTagsIndex`, off-main TagLib reads, compact `files/extra_tags_index.json`
  cache keyed by song id/date modified/size, incremental MediaStore/tag-save
  refresh, bounded memory) used by the Tags section (custom TXXX/Vorbis/MP4
  freeform tags under a documented standard/technical denylist, replacing the
  temporary Lyrics status section with saved navigation-token migration) and
  by case/accent-insensitive sort-name library search (`TITLESORT`/
  `ARTISTSORT`/`ALBUMSORT`/`ALBUMARTISTSORT`), with custom-tag editing added
  to the single-song and batch tag editors through the existing TagLib
  writer and read-back verifier; Room stays v12."

## AGENTS.md (Repository Code Map)

- `core/model/`: add `tag/CustomTagRules.kt` (custom-tag denylist/validation/
  operations).
- `data/local/`: add `tags/ExtraTagsIndex` + `tags/ExtraTagsReader` (shared
  cached per-song custom-tag and sort-name index; incremental JSON cache).
- `data/local/repository/`: note `SongRepository.songs(query)`/`ghostSongs`
  and album/artist/search repositories also match sort-name tags from the
  shared index.
- `ui/screen/`: replace `lyricsstatus/` with `tags/` (Compose Tags section:
  tag names -> values/counts -> songs with play-all header and song menu);
  add `tageditor/CustomTagEditorUi` (shared custom-tags section in both tag
  editors).
- `res/`: navigation graph list uses `nav_tags` (replaces
  `nav_lyrics_status`); drawables include `ic_tag_24dp`; strings include
  `tags_*`/`custom_tags_*`.
- `util/Preferences.kt`: mention per-tag/value play-all keys
  (`play_all_mode_tag_<hex>`).

## docs/architecture/ADR-086-extra-tags-index.md (new; allocate next free number)

Status: Accepted

Context: The Tags section and library sort-name search both need per-song
custom tags and the four sort-name tags without reading audio files per
query or rescanning the whole library on every MediaStore change. TagLib's
property map flattens ID3 `TXXX` descriptions, Vorbis/FLAC comments and
MP4 freeform atoms into uppercase keys, so custom tags must be separated
from standard and technical keys by a documented denylist. Room stays v12.

Decision: One shared `ExtraTagsIndex` (Koin single) reads both custom tags
and `TITLESORT`/`ARTISTSORT`/`ALBUMSORT`/`ALBUMARTISTSORT` (plus raw
`TSOT`/`TSOP`/`TSOA`/`TSO2` aliases) via TagLib off the main thread. It
persists a compact versioned JSON cache (`files/extra_tags_index.json`)
keyed by song id + date modified + size; refresh is incremental and
triggered at app start, on MediaStore changes, on tag-editor save
invalidation and when the Tags screen opens. The in-memory snapshot stores
only bounded compact entries (max 64 custom tags/song, 16 values/tag,
1024-char values, 256-char sort fields) with pre-normalized sort names.
Search and the Tags screen query only that snapshot. Custom tag writes go
through the existing TagLib `MetadataWriter` and `TagWriteVerifier`
read-back (batch journal backup/rollback/undo preserved). The former
Lyrics status section/navigation entry is replaced by Tags, migrating saved
drawer tokens (`lyrics_status` -> `tags`), while downloads continue to
write `TXXX:LYRICS_STATUS`.

Consequences: No Room migration; cache is app-private and rebuildable if
lost or corrupt; first run after install/update reads each file once on IO;
external tag edits are picked up after MediaStore change; custom tag names
are normalized uppercase and restricted to cross-format-safe characters;
non-iTunes MP4 freeform atoms that TagLib does not expose in property maps
are not listed; search results for sort-only matches are appended to
existing MediaStore LIKE results for basic filter searches.

## Decisions

- **Classifier:** TagLib upper-cases and flattens keys, so the denylist is
  the only reliable discriminator; it covers standard schema keys (including
  sort names, `TCON`/genre, comments/lyrics, URLs, podcast/TV keys), brand/
  encoder technical keys, iTunes normalization/SMPB keys, ReplayGain/R128
  (by prefix too), MusicBrainz/AcoustID/MusicIP (by prefix/contains), and
  `COMMENT:`/`LYRICS:`/`URL:`/`PERFORMER:` description variants. A raw
  `TXXX:` or `----:...:` prefix is stripped to its canonical name before the
  denylist check. `LYRICS_STATUS` is intentionally allowed.
- **MP4 freeform:** TagLib only exposes iTunes-mean freeform atoms in
  `propertyMap`; other freeform atoms stay in `unsupportedData()` and are
  therefore not listed ("that TagLib exposes as properties"). Writing a
  custom key maps to `TXXX` on ID3, Vorbis comments on FLAC/OGG and
  `----:com.apple.iTunes:<name>` on MP4 through TagLib's own key mapping.
- **Cache/incremental:** JSON file `files/extra_tags_index.json`, version 1,
  atomic temp-write + rename fallback; entries sorted by song id; corrupt/
  wrong-version files are ignored and rebuilt. `dateModified` =
  `Song.rawDateModified`, `size` = `Song.size`; tag-editor saves additionally
  call `invalidateSongs(ids)` to re-read even when date/size are unchanged.
  Only changed/new files are read sequentially; removed songs are dropped
  from the snapshot/cache. Cancellation is checked every 32 songs. Caps keep
  memory bounded.
- **Search:** query and stored sort fields are normalized with NFD,
  combining-mark stripping, root lowercase, whitespace collapse and trim;
  `contains` matching makes it case/accent-insensitive. MediaStore queries
  add `_ID IN (<matched ids>)` (ids are internal Longs, inline numeric, no
  bind args) so existing ordering/filters stay; extra-format songs are
  filtered with `Snapshot.matchesSortQuery`. Album/artist searches include
  sort-matched songs; artist/album-artist name filtering keeps groups that
  contain a sort-matched song. Basic-filter genre/playlist/year/folder
  searches append sort-only matches to the existing result list.
- **Custom tag editor semantics:** existing untouched rows are not rewritten
  (preserving multi-values/quirky legacy keys); edits/renames emit Clear old
  + Set new; remove emits Clear and restore cancels it; new rows emit Set;
  uppercase is suggested (hint + Uppercase action + caps keyboard) but save
  normalizes names to uppercase (TagLib does too). Name validation restricts
  to ASCII 0x20..0x7D excluding `=` and `:` (cross-format Vorbis/TagLib
  validity) and rejects standard/technical names; values max 1024 chars.
  Batch rows are the union across readable files; a row is "common" only
  when every readable file has the same joined value, otherwise "Varies"
  and untouched blank means Keep.
- **Batch aggregation separator:** multiple values for one custom tag in a
  file are displayed/aggregated with `"; "` (same convention as existing
  tag-editor aggregation); editing a multi-value row writes the entered
  string as one value.
- **Tags screen play-all:** each tag/value has its own saved play-all mode
  under `play_all_mode_tag_<hex hash of tag\0value>`; no fixed enum entries
  are added. Drawer migration is read-time in
  `NavigationCustomizationState.fromPreference`; saved raw preferences are
  rewritten as `tags` on the next navigation customization edit.
- **Old files/strings:** the Lyrics status package/store/navigation
  destination and its unused `PlayAllScreenType` entries/strings are removed
  (no non-English locale contained those strings, so no ExtraTranslation
  risk). Downloads `TXXX:LYRICS_STATUS` writing and legacy marker filtering
  remain untouched.
- **Verification:** compile gate only, as required by the fw12c protocol, on
  all three tasks `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin`
  (green, exit 0), plus ktlint format/check on every touched Kotlin file.
  No device/emulator, lint, assemble or test configuration was run.
