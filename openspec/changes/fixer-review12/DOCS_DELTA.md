# DOCS_DELTA — fixer-review12 (run-12 codecheck fixes)

Finding -> fix -> file:

- **SEC-1 (MUST)** Bounded, completeness-verified audio download:
  `NewPipeYouTubeMusicMatcher.pickBestAudioStream` now propagates the real
  extractor size (`ItagItem.contentLength`) and stream duration into
  `AudioStreamInfo` (`contentLength`, new `durationMs` field in
  `core/model/download/YtModels.kt`). `WorkDownloadManager.downloadAudio`
  enforces a hard byte cap (`maxAudioBytes`: duration-derived bound at a
  512 kbps ceiling x4 headroom, extractor size x1.5 + 1 MiB, stream-bitrate
  bound, 32 MiB floor, 512 MiB ceiling), checks `downloaded == expected`
  (response Content-Length wins, extractor size fallback; 206 appends add
  the resume offset), and rejects a raw-duration mismatch vs the stream
  duration (tolerance max(10 s, 5%)) before encoding. Oversize/incomplete
  throws a retryable `download_failed`; nothing truncated can reach Done.
  Range resume (200/206/416) unchanged. The Verifying stage additionally
  requires a readable staged-MP3 duration and rejects gross truncation
  (< 75% of the catalog duration). Files:
  `app/src/downloads/.../NewPipeYouTubeMusicMatcher.kt`,
  `WorkDownloadManager.kt`, `core/model/download/YtModels.kt`.
- **SPEC-1 (MUST)** Cancel/skip race fixed: `stopJob` persists the terminal
  stage under `claimMutex` (same mutex `tryClaim` reads stages under);
  `processJob` bails when the entry stage is not claimable and re-checks
  `isStopped()` before each stage and before publish; `transition()` and
  `persistProgress()` never overwrite a terminal stage. Files:
  `WorkDownloadManager.kt`.
- **PERF-1 (MUST)** Presence storm fixed: the manager owns one shared
  computation (`presenceRecomputeLoop` + `computePresenceMap` in
  `WorkDownloadManager.kt`) over coarse signals only (job id/stage/path
  set, library generation bumped by `invalidateLibraryIndex`, tracked-key
  set); progress-only persists never trigger MediaStore queries or JSON
  decodes. Job metadata is decoded once per pass. New contract members on
  `DownloadManager` (src/main): `presenceByKey` flow and
  `trackPresenceQueries(metadatas)` (replaces the tracked set; implemented
  in `WorkDownloadManager` and the playstore no-op in
  `src/nodownloads/.../DownloadsKoinModule.kt`). `presence(metadata)`
  remains as a thin distinct map over the shared state.
  `DownloadsViewModel.trackPresence` registers the page and collects the
  shared map once (no per-track collectors). The presence key moved to a
  shared core extension `DownloadTrackMetadata.downloadsPresenceKey()`
  (`core/model/download/DownloadTrackMetadata.kt`); the UI helper delegates.
- **A11Y-1 (MUST)** Per-track download button announces
  `downloads_download_action` ("Download %1$s") with the track title
  (`DownloadsComponents.kt`, `values/strings.xml` next to
  `downloads_cancel_action`).
- **A11Y-2 (MUST)** YouTube form fields use the field `label` slot
  (`DownloadsYouTubeForm.kt`).
- **SPEC-3** Zero-result search shows `AuroraEmptyState` with the existing
  `downloads_search_empty_title/summary` strings (`DownloadsSearch.kt`).
- **SPEC-4** Shared links while already on Downloads: `DownloadShareLinks`
  now also emits on a conflated `links` SharedFlow; `DownloadsFragment`
  collects it live plus the pending-slot consume in `onCreate`/`onResume`,
  each offer handled exactly once via `consumeOffer`
  (`DownloadShareLinks.kt`, `DownloadsFragment.kt`).
- **SPEC-5** Raw error codes mapped to localized strings in the queue
  (`downloadsErrorText`, new `downloads_error_*` strings next to
  `downloads_error_storage_access`): match/download/encode/tagging/lyrics/
  library-write/verify/generic (`DownloadsQueue.kt`, `strings.xml`).
- **SPEC-6** Lyrics resolver `Error` now completes the song: status `Error`
  is persisted (TCON absent), an empty sidecar is embedded/verified like
  Unsynced/None, and the lyrics row is recorded — per guide §5 — instead of
  failing the job after retries (`WorkDownloadManager.runLyricsStep` /
  `canonicalLyricsText`). A resolver *exception* or embed failure still
  fails retryably.
- **PERF-6** Detail LazyColumn keys are `"<index>-<presenceKey>"`
  (`itemsIndexed`) so a playlist repeating a track cannot crash
  (`DownloadsDetail.kt`).
- **SEC-3** https->http redirect downgrades refused: audio and cover
  fetches share `openStreamConnection` (manual redirect walk, max 5 hops,
  non-http(s) targets refused) in `WorkDownloadManager.kt`.

## Decisions

- SEC-1 Verifying-stage duration check uses a gross-truncation threshold
  (< 75% of catalog duration) rather than ±2 s: byte completeness and the
  pre-encoding stream-duration check are the precise guards, while a
  user-chosen alternate version may legitimately differ in length from the
  catalog entry and must not be rejected repeatedly.
- SEC-1 cap derivation combines duration, extractor-size and bitrate
  bounds with a 32 MiB floor / 512 MiB ceiling so short unknown-duration
  tracks are never capped below a plausible stream while hostile streams
  stay bounded; `too_large` discards oversize staged bytes once and
  restarts, then fails retryably.
- PERF-1 `trackPresenceQueries` replaces (rather than accumulates) the
  tracked set: the UI tracks one page at a time, keeping every shared
  recompute bounded; single-track `presence()` registers additively.
- SPEC-6 changes user-visible semantics per guide §5 (see FEATURES delta).

## Left unchanged (judgement-only / out of brief)

- GR-1 (R8/NewPipe-Rhino keeps): owned by fixer-r8-12; untouched here.
- `WorkDownloadManager` god class, lazy `GlobalContext` DI in VM/nav/
  MainActivity, stringly-typed error codes (now mapped at the UI edge).
- SPEC-8 preview volume (plays at full volume; confirmed focus-safe),
  SPEC-2 "Finished today" keyed to `createdAt`, SPEC-7 partial playlist on
  failures.
- SEC-2 host allowlists / unbounded tag-writer cover fallback, SEC-4
  song.link encoding, SEC-5 resolver throwable logging.
- PERF-2..5 minors (per-row scans, unmemoized queue filters, whole-file
  tag rewrites, FGS cadence) and A11Y-3..7 minors (badge semantics, tiny
  texts, headings, 36 dp pills, queued-ring spoken state).

## Doc bullets for the docs agent

- `docs/FEATURES.md` (downloads section): amend the lyrics bullet — a
  lyrics lookup error now completes the song with lyrics status Error
  (guide §5) instead of failing/retrying the job; add that audio downloads
  are size-bounded and completeness-verified (truncated streams are
  retried, never published), and that cancel/skip can never publish.
- `docs/CODE_MAP.md`: `AudioStreamInfo` gains `durationMs`;
  `DownloadManager` gains `presenceByKey` + `trackPresenceQueries`;
  `DownloadTrackMetadata.kt` gains the `downloadsPresenceKey()` extension;
  `DownloadShareLinks` gains the `links` flow + `consumeOffer`;
  `WorkDownloadManager` gains `openStreamConnection`/`maxAudioBytes`/
  `mediaDurationMs`/`isStopped` and the shared presence recompute loop.
- `AGENTS.md` Repository Code Map: no structural change beyond the above
  (same files); optionally note the shared presence flow in the
  `WorkDownloadManager`/`DownloadsViewModel` entries and the
  `DownloadManager` presence contract revision.
- `docs/agents/domain.md`: contract revision note (not a new ADR): run-12
  contract adds `DownloadManager.presenceByKey/trackPresenceQueries`,
  `AudioStreamInfo.durationMs`, and the core `downloadsPresenceKey`
  extension; lyrics `Error` completes downloads (guide §5). No new ADR —
  no architectural decision beyond this contract addition.
