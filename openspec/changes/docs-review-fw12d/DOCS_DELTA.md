# DOCS_DELTA — docs-review-fw12d

Docs-only reconciliation after `fixer-queue-review-fw12d`, `fixer-art-cover-fw12d` and
`fixer-video-review-fw12d` were integrated and compile green. Per the brief this worker applied
the updates directly to the maintained docs (`docs/CODE_MAP.md`, `docs/FEATURES.md`,
`AGENTS.md`, existing `ADR-080`/`ADR-082`/`ADR-087`) instead of queuing them for a later docs
agent. No source, resource, version, README, metadata, contributor, locale, test or git-history
change was made; no device, emulator or internal subagent was used. Historical
`openspec/changes/review-fw12d/REVIEW.md` (FAIL) and the three fixers' artifacts were left
unchanged.

## Sources reconciled

- `openspec/changes/review-fw12d/REVIEW.md` (B1–B3 blockers, F1–F6 findings; read-only).
- `openspec/changes/fixer-queue-review-fw12d/DOCS_DELTA.md` + integrated
  `ui/screen/player/PlayerViewModel.kt`.
- `openspec/changes/fixer-art-cover-fw12d/DOCS_DELTA.md` + integrated
  `coil/CoverArtworkRequests.kt`, `coil/CoverProvider.kt`,
  `coil/CustomArtistImageManager.kt`, `util/BackupHelper.kt`.
- `openspec/changes/fixer-video-review-fw12d/DOCS_DELTA.md` + integrated
  `data/local/video/GifPreflight.kt`, `data/local/video/SongVideoStore.kt`,
  `ui/component/views/SongVideoView.kt`, `ui/screen/player/video/SongVideoCropActivity.kt`,
  `SongVideoCropScreen.kt`, `SongVideoActions.kt`, `SongVideoPickerActivity.kt`,
  `res/values/strings.xml`.

## Applied to maintained docs

- `docs/CODE_MAP.md`
  - In-place entries updated: `coil/CoverProvider.kt` (shared Ghost generation suffix),
    `coil/CustomArtistImageManager.kt` (identical `.jpeg`-stripped base normalization on
    filename and display keys), `util/BackupHelper.kt` (GIF preflight/symmetric config cap on
    song videos; `NonCancellable` `onArtistImagesRestored()` on cancelled/failed partial artist
    restore), `ui/screen/player/PlayerViewModel.kt` (settlement helper and `openShuffle` queue
    creation/failure cleanup), new `data/local/video/GifPreflight.kt` entry with exact
    budgets/API paths, updated `SongVideoStore.kt`, `SongVideoView.kt`, `SongVideoActions.kt`
    and `SongVideoPickerActivity.kt` entries.
  - fw12d section: updated `PlayerViewModel`, `CoverProvider`, `SongVideoStore`,
    `SongVideoActions`, `SongVideoCropActivity`/`SongVideoCropScreen`, `SongVideoView`,
    `CoverArtworkRequests`, `CustomArtistImageManager`, `BackupHelper`, `strings.xml` entries;
    added a `Review-fw12d closure (source-only)` subsection mapping B1/B2/B3/F1–F6 to the
    implemented source behavior and stating the remaining final-QA limits; added one
    verification bullet pointing to this record while leaving the historical evidence bullets
    untouched.
- `docs/FEATURES.md`
  - Section 1 **Atomic queue presentation**: preference-only Save/Rename-replace binding
    settlement, true async switches unchanged, failed shuffle-command cleanup.
  - Section 4 **Custom artist images**: `.jpeg`-stripped identical filename/display
    normalization; cancelled/failed partial restore still bumps signatures/notifies.
  - Section 7 **Song videos and GIFs**: GIF metadata preflight budgets/rejection/error string
    and unchanged valid full-source GIF behavior; symmetric 512 KiB UTF-8 config
    read/write/restore/backup budget with refusal semantics; lock-free immutable snapshot +
    first-load `revision` and IO loaded helpers; accessible 48 dp zoom/pan controls, preview
    state description/live region/custom actions; application-lifetime Done save with
    saved-state resume and failure feedback; per-song action failure toasts.
  - Section 7 **Sharp covers** and **Cover cache boundary**: Ghost-mode enabled/folder
    generation appended to `songArtworkCacheIdentity` as `:ghost=<generation>` and shared with
    CoverProvider's disk-cache suffix.
  - Section 9 **Backup/restore**: restored GIF preflight; symmetric 512 KiB config payload
    write/parse/merge; cancelled/failed partial artist-image restore notification.
- `AGENTS.md` (condensed Repository Code Map only): data/local video entries
  (`GifPreflight` + updated `SongVideoStore`), coil bullets (Ghost generation, CoverProvider
  shared suffix, CustomArtistImageManager normalization), `BackupHelper` (GIF preflight, config
  cap, cancellation notification), `ui/component/views` `SongVideoView` GIF preflight, `player/`
  binding settlement/`openShuffle` cleanup and crop-editor accessibility/Done persistence,
  `values/strings.xml` new review-fw12d strings.
- `docs/architecture/ADR-082-queue-manual-order-and-browse.md` (Status factual sync, atomic
  presentation bullet appendix for preference-only rebinds and failed shuffle-command cleanup,
  Related openspec entries).
- `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` (Status factual sync, no
  new architectural decision: symmetric 512 KiB UTF-8 config budget/failure preservation +
  immutable `@Volatile` snapshot/lock-free `config()`/first-load revision/IO loaded helpers and
  Boolean mutation results; GIF preflight budgets across import/restore/decode without
  downsampling; accessible crop-editor controls/state and application-lifetime Done save +
  saved-state resume + failure feedback; consequences/measured-evidence limits note that the
  review closure is source/compile only and the earlier measurements predate it; Related
  openspec entries).
- `docs/architecture/ADR-080-song-videos-and-edits-export.md` (factual sync of the same GIF
  preflight, config bound and restore behavior in the storage, muted-player and backup
  decisions; Related openspec entries).

## Source closure recorded (source-verified, no runtime claims)

- **B1 (queue binding)** — `settleQueueBindingToLiveTimeline` publishes
  `queueTimelineQueueId`/clears `pendingQueueBinding` for preference-only rebinds (Save current
  queue new/replaced via `saveCurrentQueueAs`; rename replacing/removing the active queue binds
  `null`) and refreshes from the live controller timeline; `openShuffle` creates its queue
  through `createSessionQueueForShuffle` without binding it, writes the preference only after
  `SET_UNSHUFFLED_ORDER` succeeds, and on failure restores `shuffleModeEnabled`, deletes the
  new queue on IO and emits `false`. Playback order/Replace/Merge/special shuffle unchanged.
- **B2 (GIF)** — `GifPreflight` streaming parse on IO: 16 KiB buffer, 32-entry path/length/mtime
  LRU; `MAX_SIDE_PX = 4096`, `MAX_FRAME_PIXELS = 8_388_608` (32 MiB ARGB_8888),
  `MAX_FRAMES = 600`, `MAX_TOTAL_FRAME_PIXELS = 134_217_728` (512 MiB ARGB_8888, conservative
  `max(logical, frame)` per frame); rejects malformed/truncated frames, frames outside the
  logical screen and invalid LZW code size. Used on `SongVideoStore.import` (`UnsafeGif` ->
  `song_video_unsafe_gif`), `restore` (entry failure), and `SongVideoView` before API 28+
  `ImageDecoder` (plus `OnHeaderDecodedListener` side/pixel guard) and API 26–27 `Movie`;
  rejected clips hidden without downsampling.
- **B3 (editor a11y)** — `SongVideoCropScreen` adds six 48 dp zoom/pan `IconButton`s with
  localized descriptions and bounds enabling, preview `contentDescription`/`stateDescription`
  (zoom + normalized pan percentages), `LiveRegionMode.Polite` and custom actions (zoom ×1.25,
  pan 0.2 normalized, reset) on the same `rememberSaveable` draft state.
- **F1 (Ghost cover keys)** — shared `ghostArtworkCacheGeneration()` = `g` + 12-hex SHA-256
  prefix of enabled bit + sorted `GhostMode.folderPaths`; appended to `songArtworkCacheIdentity`
  as `:ghost=<generation>` and reused for CoverProvider's disk-cache ghost suffix.
- **F2 (artist restore cancel)** — `BackupHelper.restoreBackup` runs
  `onArtistImagesRestored()` under `NonCancellable` when `artistImagesRestored` is true on the
  cancellation and non-cancellation failure paths, before rethrowing/reporting.
- **F3 (Done save)** — `SongVideoCropActivity` uses application-lifetime
  `CoroutineScope(SupervisorJob() + Dispatchers.IO)`, awaits Boolean `setTransform`, finishes
  only on success, shows `song_video_save_failed` and stays open on failure, single-flight
  `saving`, ignores Cancel while saving, saves pending flag/transform in `onSaveInstanceState`
  and resumes the idempotent write after recreation; cold start awaits `transformForLoaded`.
- **F4 (config cap)** — `SongVideoStore.MAX_CONFIG_BYTES = 512 KiB` enforced as UTF-8 bytes on
  write before temp creation and on read/restore/backup payload; refused mutation preserves the
  previous file and snapshot; mutation APIs return `Boolean` and callers show
  `song_video_settings_failed`/`song_video_remove_failed`/`song_video_save_failed`; import
  aborts before replacing the clip if config reset cannot persist.
- **F5 (artist suffix normalization)** — `displaySuffixKey` and `fileNameSuffixKey` both strip
  `.jpeg` (filename side case-insensitively), apply trim/collapse/lowercase normalization and
  re-append `.jpeg`; no file renames/backup layout change.
- **F6 (config snapshot)** — `@Volatile` immutable `configCache`; lock-free `config()` returns
  `SongVideoConfig.Default` until loaded; `warmUp` loads once under the monitor on IO and bumps
  `revision`; `configLoaded`/`transformForLoaded` load on IO; mutations load before mutating on
  IO; `configBackupJson` loads/publishes first-load revision and returns null when over cap.

## Decisions

- **No new ADR.** The behavior changes fit existing ADR-082 (queue binding cleanup), ADR-087
  (song-video config/editor/GIF/crop architecture) and ADR-080 (song-video storage/backup), so
  those ADRs were factually synced only; no new decision was needed.
- **No changes to `docs/MISSING_FEATURES.md` or `docs/agents/domain.md`.** No listed gap was
  implemented or removed; ADR count/range and high-level summaries remain accurate, and the
  brief scoped maintained updates to CODE_MAP/FEATURES/AGENTS and ADR-080/082/087.
- **Historical artifacts untouched.** `review-fw12d/REVIEW.md` stays FAIL as the original
  review record; fixer directories are not edited. This delta plus the CODE_MAP
  `Review-fw12d closure (source-only)` section record closure and limits.
- **No runtime pass invented.** Docs state only what the integrated source does and explicitly
  say the fixers and this pass performed no device measurements.

## Remaining final-QA limits

- All three fixers are source/compile only; no post-fix device/emulator measurement exists.
  Existing numeric evidence in `docs/CODE_MAP.md` and ADR-087 predates the review fixes and was
  left intact as historical measurement, not re-labeled as post-fix validation.
- Final QA on the integrated APKs still needs to verify: (1) Save current queue new/replace and
  rename-replace-active settling (no stuck `Loading queue…`, actions/drag/swipe/Locate
  enabled) plus true async switch regression and shuffle-command failure rollback; (2) Ghost
  toggle/folder change invalidating explicit cover keys and CoverProvider cache; (3) cancelled
  partial artist-image restore still refreshing signatures/surfaces and whitespace/case artist
  lookup; (4) safe GIF rejection (import 20000x20000/huge-frame/>600-frame/over-cumulative,
  legacy hidden clip, restore entry failure) with valid 1920x1080 GIF unchanged; (5) accessible
  editor buttons/state description/custom actions and Reset/Cancel/Done; (6) Done during
  rotation/write failure; (7) over-cap config write refusal, backup payload cap and over-cap
  merge preserving prior settings; (8) cold-start saved visibility/display override/transform
  after snapshot load with no main-thread disk wait.

## Verification

- Shared two-slot three-flavor compile gate:
  `powershell -NoProfile -ExecutionPolicy Bypass -Command "& '.\.orchestra\build-gate.ps1' -Tasks ':app:compileGithubDebugKotlin',':app:compileFdroidDebugKotlin',':app:compilePlaystoreDebugKotlin'"`
  — **BUILD SUCCESSFUL**, exit 0 (log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\docs-review-fw12d.log`; all three
  compile tasks reported). Docs-only pass; no Kotlin/KTS files touched, so no formatter run;
  no lint/assemble/device/emulator/subagents.
- Focused self-review vs `.orchestra/PATCH_BASE`
  (`7681d8f4c9ae71a2fa604107d606fc96eb870cf4`): changed paths are only `AGENTS.md`,
  `docs/CODE_MAP.md`, `docs/FEATURES.md`,
  `docs/architecture/ADR-080-song-videos-and-edits-export.md`,
  `docs/architecture/ADR-082-queue-manual-order-and-browse.md`,
  `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` and the new
  `openspec/changes/docs-review-fw12d/` record; `git diff --check` clean; no unrelated edits.
