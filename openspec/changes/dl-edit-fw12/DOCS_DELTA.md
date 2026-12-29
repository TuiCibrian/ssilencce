# DOCS_DELTA — dl-edit-fw12 (run 12 fix wave 1, Review & edit)

Adds the pre-enqueue "Review & edit" step (user decisions 2C+3A) to the
integrated run-12 downloads flow. Room stays v12 (no schema change); pipeline
edits are minimal/localized (dl-stuck-fw12 owns the stuck-stage fix in
parallel). No credentials anywhere; playstore unchanged (no-op provider, UI
gated on `DownloadsFeature.isAvailable` as before).

## Shared-contract additions (minimal, all flavors updated together)

- `core/model/download/DownloadTrackMetadata.kt` — four new defaulted,
  serialization-compatible fields (persisted via the existing `metadata_json`
  column, no Room change; old rows decode with the defaults):
  - `genre: String? = null` — user-editable genre.
  - `outputRootPath: String? = null` — review-chosen absolute output root;
    null = configured library root. Frozen per job at confirm time, so a
    restart/resume (or a later default change) keeps the previewed path.
  - `createAlbumFolder: Boolean = true` — false saves `<title>.mp3` directly
    in the root instead of `<artist>/<album>/<title>.mp3`.
  - `editedFields: List<String> = emptyList()` — names (see new
    `DownloadEditedField` object) of editable fields the user changed,
    including fields cleared to null/blank.
  - New `DownloadTrackMetadata.withCatalogEnrichment(enriched)` — the merge
    rule: enriched catalog values complete missing fields, but edited fields
    keep this track's value (even when cleared), and the user destination
    always survives. `WorkDownloadManager.mergeCatalogMetadata` now delegates
    to it (one-line pipeline change; sparse-identity/cross-link fallbacks are
    inside the rule).
- `core/model/download/DownloadOutputPaths.kt` — `relativePath(metadata,
  createAlbumFolder = metadata.createAlbumFolder)` (flat layout when off) and
  new `absolutePath(rootPath, metadata, createAlbumFolder = …)` (canonical
  root containment with unknown-segment fallback). Sanitization unchanged;
  the old `relativePath(metadata)` call shape still compiles. The YouTube
  preview now shows the absolute path (previously relative).
- `util/Preferences.kt` — `downloadsOutputRoot: String?` (last chosen folder;
  null = library root) and `downloadsCreateAlbumFolder: Boolean` (default
  true), keys `downloads_output_root` / `downloads_create_album_folder` next
  to the other downloads keys. The album-folder default is also a
  Settings › Downloads switch (`preferences_screen_downloads.xml`).

## Behavior

- **Review step before every catalog enqueue**: search-track rows, album/
  playlist detail rows and the detail "download new" button, and
  Spotify/Deezer share-link tracks now open `DownloadsReviewSheet`
  (new `ui/screen/download/DownloadsReviewEdit.kt`, Aurora sheet) instead of
  enqueueing directly. Album/playlist links still open the detail page; the
  enqueue itself only happens from the review confirm. The detail
  create-playlist switch moved into the review sheet (default ON, as before).
- **Editable fields**: title, artists (comma/slash separated), album, album
  artist, year, track number, genre, cover. Cover: gallery pick copied at
  pick time to the bounded internal JPEG (`filesDir/download_covers/`, the
  existing run-12 copy) or "Use catalog cover" to revert. Confirm is disabled
  while any track title is blank.
- **Collections**: shared section (album, album artist, year, genre, cover,
  destination, album-folder checkbox, create-playlist switch) is applied to
  every track; per-track rows edit title/artist/track number individually.
  Shared fields prefill with the value common to all tracks (blank when they
  differ). On confirm, a blank shared album/album-artist/year/genre keeps
  each track's own value (a non-blank shared value overrides all tracks);
  for a single track, blank clears the field. A picked shared cover applies
  to every track; without a pick each track keeps its own cover.
- **Destination**: default is the last chosen folder (`downloadsOutputRoot`),
  else the library root (`startDirectory`). "Choose folder" launches
  `OpenDocumentTree` seeded with the first already-granted SAF volume, grants
  via the existing `SafVolumeAccess.add` flow (off the main thread), converts
  the tree URI to an absolute path (`downloadDestinationPathFromTreeUri`:
  `primary:` -> external-storage root, other volumes -> `/storage/<volume>`,
  dot segments rejected), and persists it as the new default; "Use library
  folder" resets. The last choice is persisted as the default on confirm
  (also for the YouTube form); the per-job root is frozen into the metadata.
- **YouTube manual form**: gains album artist, track number, genre, the same
  destination section and album-folder checkbox; its preview is the absolute
  shared-rule path. It remains the review step for YouTube links (no double
  step), behind the same notice gate.
- **Persistence/precedence**: edited values (incl. destination) are written
  into the job's serialized metadata at confirm, so they survive restart and
  are exactly what the pipeline tags (`Id3DownloadTagWriter` receives the job
  metadata), what duplicate detection compares (ids are preserved by the
  edits; title/artist/album normalization uses the edited values), and what
  the output path is computed from. `WorkDownloadManager.computeOutputPath`
  delegates to `DownloadOutputPaths.absolutePath` under the job root;
  stored-path validation and the no-clobber publish containment now accept
  the library root, the job's chosen root, or the last-chosen downloads root
  (containment inside a root is unchanged; the chosen root is user-granted
  via SAF, and SAF publishes walk the persisted tree as before).
- **Notice gate**: confirm enqueues behind the existing one-time notice gate;
  the draft stays open behind the notice modal, so "Not now" loses no edits
  and nothing is enqueued. Wi-Fi-only, max-2 concurrency and no-clobber
  publish untouched.

## Decisions

- **Genre vs lyrics TCON**: guide §3/§5 reserves `TCON` for the lyrics-status
  marker ("solo como marcador"), so a non-empty lyrics marker
  (`No sincronizado` / `Letra a corregir`) always wins; the edited genre is
  written to `TCON` only while no marker applies (unknown status at first
  tagging pass, Synced, Instrumental, Error). The genre is always persisted
  in the job metadata regardless. This keeps the run-12 §5/§6 acceptance
  behavior intact while still writing the genre in the healthy cases.
- **Shared-blank semantics**: in a collection a blank shared field means
  "keep each track's own" (common-value prefill above); clearing is only
  possible per-field for a single track. This avoids wiping playlist track
  albums/years when the user only meant to review.
- **Edited-fields tracking**: confirm diffs each built track against its
  source and records changed fields, so enrichment cannot resurrect a field
  the user explicitly cleared (the plain "sparse wins when present" merge
  could not distinguish cleared from absent).
- **Catalog genre source**: Deezer DTOs expose no genre name in the shapes
  used, so the field prefills empty (or from an existing metadata value) and
  is user-edited; no catalog DTO changes (pipeline-minimal constraint).
- Destination folders outside the library root are the user's explicit
  choice: files land there (direct-file or SAF publish as before) and are
  rescanned; they appear in library lists only if covered by the configured
  library roots — same rule as any folder outside the start directory.

## Verification

- `.orchestra/build-gate.ps1` exit 0 for all three flavors
  (`:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
  `:app:compilePlaystoreDebugKotlin`; one experimental-API opt-in fix on the
  Aurora sheet call site in between). Touched `.kt` files went through the
  repo ktlint hook on edit. No lint/assemble/device runs (parent owns the
  full gate/QA); no new test configurations.
- One focused self-review of the unstaged diff (`git diff` vs the inherited
  tree): 12 modified files + new `DownloadsReviewEdit.kt`; redundant cover
  branch in the review builder simplified after review; no debug code, no
  unrelated edits.

## Docs bullets for docs-sync

### `docs/CODE_MAP.md` — add/update entries

- New `ui/screen/download/DownloadsReviewEdit.kt` — Review & edit Aurora
  sheet, shared `DownloadsDestinationSection`/`DownloadsAlbumFolderRow`,
  `downloadDestinationPathFromTreeUri` SAF tree-URI -> absolute path.
- Update `core/model/download/DownloadTrackMetadata.kt`: `genre`,
  `outputRootPath`, `createAlbumFolder`, `editedFields` (+
  `DownloadEditedField`, `withCatalogEnrichment`).
- Update `core/model/download/DownloadOutputPaths.kt`: root + album-folder
  aware `relativePath`/`absolutePath` (preview == real output).
- Update `data/download/Id3DownloadTagWriter.kt`: genre fills `TCON` only
  when no lyrics marker applies.
- Update `app/src/downloads/.../WorkDownloadManager.kt`: output root per job
  (chosen/last-chosen/library), containment accepts the chosen roots,
  enrichment delegates to `withCatalogEnrichment`.
- Update `ui/screen/download/DownloadsViewModel.kt`: review draft state,
  cover copy reuse, destination defaults, notice-gated confirm; YouTube form
  fields (album artist/track number/genre/destination/album folder).
- Update `util/Preferences.kt`: `downloadsOutputRoot`,
  `downloadsCreateAlbumFolder`.

### `docs/FEATURES.md` — downloads section

- Add: "Before any download starts, a Review & edit step shows the catalog
  metadata (title, artist, album, album artist, year, track number, genre,
  cover) for correction; albums/playlists get shared fields plus per-song
  title/artist/track-number edits."
- Add: "The destination folder can be changed per download (SAF folder
  picker, remembered as the default), and an 'Create album folder' option
  (default on) controls the Artist/Album folder structure."

### `docs/MISSING_FEATURES.md`

- No change from this worker.

### `AGENTS.md` — Repository Code Map

- `core/model/download/`: mention the review-step fields on
  `DownloadTrackMetadata` (`genre`, `outputRootPath`, `createAlbumFolder`,
  `editedFields`) and `DownloadOutputPaths.absolutePath`.
- `ui/screen/download/`: add `DownloadsReviewEdit.kt` (review sheet +
  destination section); note every catalog enqueue passes through it behind
  the notice gate.
- `util/Preferences.kt`: mention `downloadsOutputRoot` /
  `downloadsCreateAlbumFolder` defaults.

### ADR (docs-sync assigns the number; amends ADR-085)

- Add: "Run-12 fw1 review step: every new download is reviewed/edited before
  enqueue (single-track and per-collection shared+per-track fields, YouTube
  form upgraded in place); edits persist in the job's serialized metadata
  (Room stays v12) with an edited-fields record that catalog enrichment must
  not overwrite; the destination folder is a per-job frozen root chosen via
  the SAF tree flow (last choice persisted as default) with an album-folder
  on/off layout, all through the single shared `DownloadOutputPaths` rule;
  genre writes to TCON only when no lyrics-status marker applies (guide
  §3/§5)."
