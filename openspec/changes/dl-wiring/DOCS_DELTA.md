# DOCS_DELTA — dl-wiring (run 12, bounded wiring pass)

Fixes proven cross-component joins between the integrated revision-2
downloads patches. No redesign; Room stays v12; no credentials anywhere.

## Shared-contract additions (minimal, all flavors updated together)

- `core/model/download/DownloadJob.kt` — new `candidates: List<YtCandidate> = emptyList()`
  (defaulted, serialization-compatible): the match candidates persisted while
  a job waits in `NeedsChoice` now travel in the domain model, so the shared
  UI can show them after a relaunch without re-matching or touching
  src/downloads internals. `DownloadJobEntity.toDomain()` maps them;
  `fromDomain` prefers `job.candidates` when no explicit list is passed.
- `core/model/download/DownloadTrackMetadata.kt` — new `localCoverPath: String? = null`:
  app-internal picked-cover JPEG under `filesDir/download_covers/`, readable
  after restart; takes precedence over `coverUrl` for tagging. Catalog
  metadata always leaves it null.
- New `core/model/download/DownloadOutputPaths.kt` — single sanitizer /
  main-artist / `<artist>/<album>/<title>.mp3` relative-path rule shared by
  `WorkDownloadManager.computeOutputPath` and the YouTube-form preview
  (previously the preview replaced illegal chars with `_` and skipped empty
  segments, so it disagreed with the real output; now both use this).

## Join fixes

- **Sparse search metadata**: `WorkDownloadManager` now takes `MusicCatalog`
  and, before matching (Queued/Matching, catalog-sourced jobs only), resolves
  sparse track metadata (missing label/year/positions/disc totals/album
  artist/contributors — the Deezer search browse shape) through
  `resolve("https://www.deezer.com/track/<id>")`, merges field-wise
  (enriched wins; sparse Spotify cross-links and any local cover survive),
  persists it and recomputes the output path. YouTube-sourced/user-edited
  jobs are never rewritten. Resolution failures keep the sparse metadata.
  Embed-only Spotify tracks without a Deezer id cannot be enriched; that is
  a provider limit, not a silent success (their tags stay partial).
- **Disc totals**: Deezer `playlist()` tracks now carry the authoritative
  disc total (max `disk_number` over the track's own album track list,
  fetched once per distinct album and cached); `fullMetadataForTrackId` no
  longer falls back to the track's own disc *number* as a guessed total
  (null when the album list is unavailable). Embed-only tracks keep null.
- **song.link retirement**: `SongLinkClient` records a confirmed permanent
  retirement (HTTP 401 `PUBLIC_API_ACCESS_DEPRECATED`, probed live, or 410)
  in `songlink_cache.json` (`serviceUnavailable`); afterwards every lookup
  returns null immediately — no 6 s throttle, no network — instead of a
  failed call per album track forever. Successful-cache behavior and the
  throttle for transient errors are unchanged; a valid 200 no-match still
  reads as no cross-links (distinct from the permanent state, which
  `isServiceUnavailable()` exposes).
- **Spotify embed completeness**: probed live 2026-12-10 — a valid album
  embed (`embed/album/6NYyr8iHYfYxCRrvFu0Xfi`, 11 tracks) uses the same
  `entity.trackList` shape (verified supported, `coverArt` absent,
  visualIdentity cover), and a public 200-track playlist renders exactly
  100 tracks with no total anywhere in the payload.
  `SpotifyEmbedParser.ParsedEmbed.possiblyTruncated` flags lists at that
  100 cap; `resolveSpotifyPlaylist` and the embed-only album fallback now
  fail with a clear `MusicCatalogException` limitation instead of silently
  presenting a partial import as complete (fail-safe: a genuine ≥100-track
  playlist is also refused until a supported paging source exists).
- **Picked covers**: the YouTube form now copies a gallery pick at pick time
  into `filesDir/download_covers/cover-<ts>.jpg` (8 MiB source cap; JPEG
  passthrough, otherwise sampled decode ≤1024 px re-encoded JPEG q85) and
  enqueues `localCoverPath` (coverUrl null). The pipeline reads only files
  canonically inside that directory, bounded and JPEG-magic-checked, before
  any HTTP fetch — previously the `content://` URI was sent to
  `URL(...).openConnection()` and every such job failed `cover_fetch_failed`.
  `Id3DownloadTagWriter.verify` now also requires APIC when a local cover is set.
- **Notice gate**: `DownloadsViewModel.withNoticeGate` wraps every NEW
  enqueue (search row, detail row/button, catalog-link track, YouTube form;
  share-intent links flow through the same paths). Unaccepted → action
  stashed, nothing enqueued, notice shown; "I understand" runs it; "Not now"
  drops it. Existing jobs/choices are unaffected (notice reset only flips
  the preference, as before). Downloads still never auto-play; Recent tap
  still plays the scanned output.
- **NeedsChoice**: persisted candidates reach the sheet via
  `DownloadJob.candidates` after relaunch (no re-match); the re-match
  fallback remains for jobs that somehow have none.
- **Storage access**: when a job reports `storage_access_required`, the
  queue screen shows a grant card (title/message/action strings) launching
  `OpenDocumentTree`; the grant is persisted via `SafVolumeAccess.add`
  (read+write attempt) off the main thread, then each affected job is
  retried. The configured library root/path are never changed by the grant.
  The raw error code in queue rows is now localized for this case.
- **Koin**: `src/downloads` module resolves `DownloadTagWriter`,
  `DownloadLyricsResolver` and `MusicCatalog` directly (all bound in
  MainModule) instead of optional `runCatching` lookups that degraded to
  per-job `*_unavailable` failures.
- **Manifests**: `androidx.work.impl.foreground.SystemForegroundService`
  with `android:foregroundServiceType="dataSync"` declared in both
  `src/downloads/AndroidManifest.xml` (fdroid) and `src/github/AndroidManifest.xml`
  (github, alongside cast meta-data). Merged manifests verified:
  github = dataSync permission + typed service + action receiver + share
  alias + cast; fdroid = same minus cast; playstore = cast only, no
  downloads receiver/alias/permission (WorkManager's own untyped service
  declaration remains, unused by any foreground downloads work there).

## Checked and left unchanged

- All github/fdroid bindings resolve real implementations (catalog in
  MainModule, NewPipe matcher, LAME transcoder, tag writer, lyrics
  resolver, WorkDownloadManager + worker/receiver); `DownloadsViewModel`
  registration matches its (now context-taking) constructor.
- Playstore: no-op downloads module, no NewPipe/LAME dependencies, no
  navigation/settings/share entry (`downloadsOnly` gating + unavailable
  feature verified), compiles without the pipeline.
- Foreground/Wi-Fi pause, bounded duplicate index, no-clobber rooted
  publication, playback/queues/profile/backup behavior untouched.

## Decisions

- Enrichment lives in the pipeline (not the ViewModel) so every entry path
  (search, detail, link, share) is covered exactly once, before matching.
- Embed truncation uses a fail-safe cap check (>= 100 rendered tracks)
  because the payload exposes no total; the alternative (silent partial
  import) was the defect being fixed.
- Picked-cover intake copies bytes through a sampled decode for non-JPEG
  picks instead of trusting the grant to survive, and the pipeline refuses
  local paths outside `filesDir/download_covers/`.

## Verification

- `.orchestra/build-gate.ps1` exit 0: `:app:compileGithubDebugKotlin`
  (one intervening daemon-OOM retry, then green),
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin`
  (latter two UP-TO-DATE from the combined run on identical sources),
  plus `:app:processGithubDebugMainManifest`,
  `:app:processFdroidDebugMainManifest`,
  `:app:processPlaystoreDebugMainManifest`; merged manifests inspected
  per flavor (see above).
- Live probes (read-only): song.link 401 shape, Spotify embed album with a
  valid id, 200-track playlist embed rendering 100 tracks.
- No lint/assemble/device runs (parent owns the full gate/QA).

## Docs bullets for docs-sync

### `docs/CODE_MAP.md` — add/update entries

- `core/model/download/DownloadOutputPaths.kt` — shared output-path rule
  (sanitize/main-artist/relative path) for downloads; consumed by
  `WorkDownloadManager` and `DownloadsViewModel` preview.
- Update `DownloadJob.kt`: carries persisted `candidates` for NeedsChoice.
- Update `DownloadTrackMetadata.kt`: optional `localCoverPath` picked-cover file.
- `data/download/SongLinkClient.kt`: note the persisted permanent-unavailable
  short-circuit (401 PUBLIC_API_ACCESS_DEPRECATED / 410).
- `data/download/SpotifyEmbedParser.kt`: note `possiblyTruncated` at the
  probed 100-track SSR cap and the verified album embed shape.
- `data/download/DeezerMusicCatalog.kt`: playlist disc totals from album
  track lists; embed truncation limitation failures.
- `app/src/downloads/.../WorkDownloadManager.kt`: catalog enrichment of
  sparse metadata before matching; local picked-cover fetch restricted to
  `filesDir/download_covers/`.
- `app/src/downloads/AndroidManifest.xml` / `app/src/github/AndroidManifest.xml`:
  SystemForegroundService dataSync declaration.
- `ui/screen/download/DownloadsViewModel.kt`: notice gate on all new
  enqueues; picked-cover copy to bounded internal JPEG; shared path preview.
- `ui/screen/download/DownloadsQueue.kt`: storage-access grant card.

### `docs/FEATURES.md` — downloads section

- Add: "Search-result downloads are completed with full catalog metadata
  (label, year, track/disc positions) before matching and tagging."
- Add: "If downloads cannot write to the library folder, the queue offers a
  one-time folder-access grant and retries the affected songs."
- Note: "Long Spotify playlists/albums beyond what the public Spotify page
  exposes report a clear limitation instead of importing partially."

### `docs/MISSING_FEATURES.md`

- No change from this worker.

### `AGENTS.md` — Repository Code Map

- `data/download/`: mention the song.link permanent-unavailable cache and
  the embed SSR-cap limitation; `core/model/download/`: add
  `DownloadOutputPaths`, `DownloadJob.candidates`, `localCoverPath`.

### ADR (docs-sync assigns the number; amends the run-12 downloads ADR)

- Add: "Wiring pass decisions: sparse catalog metadata is enriched through
  MusicCatalog.resolve inside the pipeline before matching (YouTube-sourced
  metadata is never rewritten); song.link's confirmed keyless retirement is
  cached permanently and short-circuits; Spotify embed collections at the
  probed 100-track SSR cap fail with a clear limitation rather than a
  partial import (album embed shape verified live); gallery-picked covers
  are copied to a bounded internal JPEG and read only from there; the
  one-time notice gates every new enqueue in the ViewModel; shared
  contract additions are `DownloadJob.candidates`, `localCoverPath` and the
  shared `DownloadOutputPaths` rule."
