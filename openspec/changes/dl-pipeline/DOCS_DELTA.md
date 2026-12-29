# DOCS_DELTA — dl-pipeline (run 12, in-app downloads pipeline)

Implements `WorkDownloadManager : DownloadManager` with Room v12 persistence
and the WorkManager foreground host. Codes only against the revision-2 shared
contract (`MusicCatalog` era interfaces; no other worker's implementation
classes). Matcher/transcoder Koin placeholders are preserved untouched for
their own briefs; only the manager binding changed.

## Files

Added:

- `app/src/main/java/com/ssilencce/data/local/room/DownloadJobEntity.kt` —
  `download_job` row: every `DownloadJob` field, metadata (and match
  candidates) as JSON via a shared `Json { ignoreUnknownKeys = true }` codec
  in the entity companion; round-trip `toDomain()`/`fromDomain(...)`.
- `app/src/main/java/com/ssilencce/data/local/room/DownloadLyricsStatusEntity.kt`
  — `lyrics_status` row (song_path PK, song_id nullable, status name, updated_at).
- `app/src/main/java/com/ssilencce/data/local/room/DownloadJobDao.kt` /
  `DownloadLyricsStatusDao.kt` — observe/all/byId/byCollection/collectionIds,
  insert-ignore (idempotent enqueue), upsert, deleteFinished; recent = Done
  ordered by updated_at desc limit 10; lyrics upsert/byPath/bySongId.
- `app/src/downloads/java/com/ssilencce/data/download/WorkDownloadManager.kt`
  — the pipeline (see Decisions).
- `app/src/downloads/java/com/ssilencce/data/download/DownloadWorker.kt` —
  unique WorkManager work `downloads_pipeline`: wakes the manager, posts the
  foreground notification, suspends in `awaitIdle()`. Worker cancellation
  (constraint loss/REPLACE/system stop) calls `WorkDownloadManager.onHostLost()`:
  running jobs pause resumably and claims close until a replacement host
  resumes them; the manager explicitly appends a successor host.
- `app/src/downloads/java/com/ssilencce/data/download/DownloadNotifications.kt`
  — dataSync foreground notification: overall progress, current title,
  waiting-for-Wi-Fi/paused text, Pause/Cancel actions.
- `app/src/downloads/java/com/ssilencce/data/download/DownloadActionReceiver.kt`
  — Pause (`pauseAll`) / Cancel-all (`cancelAllActive`) actions.
- `app/src/downloads/AndroidManifest.xml` — `FOREGROUND_SERVICE_DATA_SYNC`
  permission + the (not exported) action receiver; wired via
  `manifest.srcFile("src/downloads/AndroidManifest.xml")` for github+fdroid
  in `app/build.gradle.kts` (playstore unchanged, no feature).
- `openspec/changes/dl-pipeline/{proposal.md,tasks.md}`.

Changed:

- `core/SsilencceDatabase.kt` — version 11 -> **12**, +2 entities, +2 DAO
  accessors, `MIGRATION_11_12` creating both tables (new tables only; all
  existing data preserved).
- `MainModule.kt` — `MIGRATION_11_12` registered; DAO factories for
  `DownloadJobDao`/`DownloadLyricsStatusDao`.
- `util/Preferences.kt` — `downloadsWifiOnly` (Boolean, **default true**,
  key `downloads_wifi_only`) and `downloadsPaused` (Boolean, key
  `downloads_paused`) next to the lyrics-translation Wi-Fi pref. **Exact
  names for the UI worker's Settings › Downloads screen.**
- `src/downloads/.../DownloadsKoinModule.kt` — `PlaceholderDownloadManager`
  replaced by `single { WorkDownloadManager(...) } bind DownloadManager::class`
  (concrete also bound so worker/receiver can call `awaitIdle()`/`snapshot()`/
  `cancelAllActive()`). Matcher/transcoder placeholders unchanged.
- `res/values/strings.xml` — inserted after `downloading_update`:
  `downloads_notification_channel`, `downloads_notification_title`,
  `downloads_notification_paused`, `downloads_notification_waiting_for_wifi`,
  `downloads_action_pause`, `downloads_action_cancel` (English only).

## Decisions

- **Staging then publish.** Tagging/lyrics-embed/verify take `java.io.File`, so
  steps run on `cacheDir/downloads/<sanitized jobId>/` (`audio.bin`,
  `track.mp3`, `track.lrc`, `cover.jpg`) and the verified MP3+LRC pair is
  published to the library at the end under a mutex, no-clobber (direct:
  job-owned `.part-` sibling moved into place; SAF: job-owned temporary
  document via `findSAFDocumentFile` + `createDirectory`/`createFile` +
  `DocumentsContract.renameDocument`, mirroring `FolderFileOperations`).
  The guide §6 output contract is identical; temp dir is deleted on
  Done/Skipped/Cancelled.
- **Library root** = `Preferences.startDirectory` (the setup-wizard main
  folder; default is the external Music directory). Output path is computed
  once at enqueue and persisted: `<root>/<main artist>/<album>/<title>.mp3`,
  main artist = first artist's first segment before `/` or `,` (album-artist
  fallback), illegal filename chars replaced with `-`, segments capped at
  100 chars.
- **Steps** (persisted after every step; resume re-enters at the persisted
  stage, heavy steps are idempotent): duplicate check -> match
  (`NeedsChoice` + persisted candidates when not confident; no candidates at
  all = retryable failure) -> Range-resumable download (416/complete-length
  shortcuts; unknown length re-downloads from Encoding rank onward when the
  raw file exists) -> transcode -> tags -> lyrics -> verify -> publish ->
  `MediaScannerConnection` targeted rescan (awaited) -> Done. **Output
  contract (guide §6): a job reaches Done only when required tags verified,
  a supplied cover was fetched and embedded, the sibling `.lrc` was written
  and USLT/SYLT embed+readback succeeded; any failure retries (3 tries,
  backoff) then Failed — never a degraded completion.** Lyrics: resolve
  first, **re-write tags when the status changed so TCON is correct**, write
  the exact staged `.lrc`, then embed (embed false/exception = failure). The
  verified outcome is upserted into `lyrics_status` (song_id filled after
  rescan via `songByFilePath`). Canonical sidecar/embed text per outcome:
  Instrumental = `[au: instrumental]`; Synced/ToFix require resolved text;
  Unsynced/None keep resolved text or the empty text (written, embedded and
  verified as empty); resolver `Error` status is a job failure.
- **Optional sibling bindings.** `DownloadTagWriter`/`DownloadLyricsResolver`
  are resolved optionally (`runCatching { get<...>() }`) in the downloads
  module: their briefs must bind them somewhere in the Koin graph available
  to `src/downloads`. Absent tag writer -> jobs fail with code
  `tag_writer_unavailable` after retries; absent lyrics resolver -> jobs fail
  with `lyrics_unavailable` after retries (no valid §6 result is possible
  without verified lyrics embedding). No contract change.
- **Duplicates** (`Skipped`, no download): target path present via MediaStore
  `DATA`, direct file, or SAF tree; a Done/Skipped history row with the same
  Deezer/Spotify id, ISRC, or path whose file still exists; or a bounded,
  TTL-cached (5 min, lazily refreshed, invalidated after each publish)
  library-wide check (`hasLibraryDuplicate`): a MediaStore index
  (`SongRepository.songs()`, normalized title/main-artist precomputed once
  per build) narrows candidates at any path — including files this manager
  did not download — and only candidates get cached WOAS (Spotify track id
  scanned from all tag values) / ISRC tag reads (`MetadataReader`); Deezer
  identity additionally accepts the strong title+artist+album+duration key
  (duration within 2 s when both are known), since Deezer ids have no tag
  frame. All of this runs off the main thread under a mutex; `presence()`
  reuses the same caches instead of rescanning per row.
- **Retries:** 3 attempts, backoff 10s/20s (cap 60s) persisted in
  `next_attempt_at`, stage kept so resume is in place; then `Failed`.
  `retry`/`retryFailed` reset attempts. `clearDone` deletes
  Done/Skipped/Cancelled rows (Failed kept for `retryFailed`).
- **Errors** stored in `DownloadJob.error` are stable codes, never URLs,
  headers, or exception messages: `match_failed`, `invalid_youtube_url`,
  `no_audio_stream`, `download_failed` (+ safe detail such as `HTTP 404`),
  `transcode_failed`, `tag_writer_unavailable`, `tagging_failed`,
  `cover_fetch_failed`, `lyrics_unavailable`, `lyrics_failed`,
  `lyrics_embed_failed`, `verify_failed`, `storage_access_required`,
  `library_write_failed`, `pipeline_failed`. The pipeline cannot launch a SAF
  picker (no Activity); `storage_access_required` means grant the tree
  (setup wizard already persists grants) and retry.
- **Playlist create/update:** when every job of a collection is terminal and
  the toggle is on, find-or-create the app playlist by collection name
  (first match), remove that collection's songs, and re-insert Done+Skipped
  songs in enqueue order; unrelated existing songs are kept ahead of the
  rebuilt block. Rebuild is idempotent and also runs on manager init.
- **Scheduling/pause semantics (owned here):** at most 2 concurrent jobs;
  `pauseAll` persists `downloadsPaused`, cancels running coroutines but keeps
  partial files/stage for resume; `resumeAll` clears it and re-schedules.
  Wi-Fi-only gates claims **and actively pauses running jobs resumably**
  when the network becomes metered/absent (ConnectivityManager callbacks and
  the pref listener call `evaluateNetworkGate`; Range download/state resume
  in place, attempts are not consumed; no polling), and sets the worker
  constraint `UNMETERED` (Ethernet counts as unmetered); toggling the pref
  replaces the unique work. If the WorkManager foreground host is cancelled
  without a live replacement taking over that run, `onHostLost()` closes
  claims, pauses running jobs resumably and explicitly appends a successor
  host (`APPEND_OR_REPLACE`); the next host's `resumePending()` reopens
  claims. When Wi-Fi returns after the worker had exited idle,
  `evaluateNetworkGate(restoreHost = true)` explicitly re-schedules the
  host. A `NetworkCallback` + prefs listener are registered once by the
  singleton. Progress persists at most every 500 ms; stage transitions
  always persist.
- **`recent`** = last 10 `Done` jobs by `updated_at` desc (Skipped excluded).
- **Deterministic job ids:** `dz-<deezerId>` / `sp-<spotifyId>` /
  `isrc-<isrc>` / slug fallback, prefixed with `<collectionId>#` for
  album/playlist jobs and `yt-` for YouTube-URL jobs; enqueue inserts are
  idempotent (conflict-ignore).
- Internal entity-only columns (not in the contract model):
  `collection_name`, `candidates_json`, `attempts`, `next_attempt_at`,
  `updated_at`.
- Cover art for tagging is fetched by the pipeline from `metadata.coverUrl`
  (bounded 8 MiB, cached in the job dir). A supplied cover URL is required:
  fetch failure/empty/oversized throws `cover_fetch_failed` (retry, then
  Failed) instead of publishing without APIC; tag verification afterwards
  re-reads the file tags. No cover URL means no APIC is required.
- **Library publication safety:** output paths are built from sanitized
  segments (illegal chars replaced, `.`/`..`/empty fall back — never
  traversal segments) and canonically verified inside the library root at
  compute time; persisted paths are re-validated (clean segments + canonical
  containment under the current root) before use and recomputed when stale.
  Job cache dirs use a sanitized, discriminated name (untrusted collection
  ids cannot traverse). The MP3+LRC pair publishes under a mutex with
  no-clobber semantics: direct writes go through a job-owned `.part-`
  sibling moved into place, SAF writes through a job-owned temporary
  document renamed into place; an existing destination with different
  content makes the job `Skipped` (never overwritten), byte-identical
  content is the job's own earlier attempt and completes idempotently, and
  a mid-pair failure/cancellation deletes only files created by that
  attempt.

## Verification

Green via `.orchestra/build-gate.ps1` (and a combined
`:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin
:app:compilePlaystoreDebugKotlin` run), exit 0, no warnings from new files.
Per protocol no lint/assemble/device runs: the new downloads manifest merger
and Room runtime schema check are **not** exercised by the Kotlin compile
gate and remain for the integration assemble / emulator-qa pass. Focused
diff self-review done for the narrow-scope continuation below.

## Narrow-scope continuation (output/foreground/library safety)

Only `WorkDownloadManager.kt` and `DownloadWorker.kt` changed; Room v12,
contract interfaces and sibling bindings are untouched.

1. **Output contract:** cover fetch failure for a supplied cover, absent
   lyrics resolver, resolve exceptions, resolver `Error` status, and embed
   returning false are now job failures (existing 3-try backoff, then
   `Failed`) instead of degraded completions. `Done` requires tag
   verification, supplied-cover fetch, the exact staged `.lrc`, and embed
   readback success. Instrumental canonicalizes to `[au: instrumental]`;
   None/Unsynced without resolved text write/embed/verify the empty text
   with their existing status/TCON.
2. **Foreground/network lifecycle:** `evaluateNetworkGate()` (network
   callbacks + Wi-Fi-only pref) cancels running jobs resumably when metered
   under Wi-Fi-only (claims were already gated); `DownloadWorker` catches
   cancellation and calls `onHostLost()` under `NonCancellable`, which
   closes claims, pauses resumably and appends a successor host; Wi-Fi
   return explicitly re-schedules the host. Max-2, progress/resume/backoff
   unchanged; still event-driven, no polling.
3. **Library safety+duplicates:** canonical root containment at path
   compute/re-validation/publish, dot-segment-safe sanitization,
   sanitized job cache dirs, mutex-serialized no-clobber pair publication
   with owned-file-only cleanup, and library-wide WOAS/ISRC/Deezer
   duplicate detection via the bounded TTL-cached index above (also used
   by `presence()`).

## Docs bullets for docs-sync

### `docs/CODE_MAP.md` — add entries

- `data/local/room/DownloadJobEntity.kt` — persisted run-12 download queue row
  (`download_job`, Room v12): all `DownloadJob` fields, metadata/candidates as
  JSON, internal collection-name/retry columns; domain round-trip.
- `data/local/room/DownloadLyricsStatusEntity.kt` — per-song lyrics outcome
  (`lyrics_status`): song path/id, status name, updatedAt.
- `data/local/room/DownloadJobDao.kt` / `DownloadLyricsStatusDao.kt` — queue
  flows (all/recent-10), idempotent insert, history queries; lyrics-status
  upserts.
- `app/src/downloads/java/com/ssilencce/data/download/WorkDownloadManager.kt`
  (github/fdroid only) — download pipeline:≤2 concurrent, persisted stages,
  resumable Range download, duplicate skip, tag/lyrics/verify on staged
  files, library copy via direct/SAF paths, targeted rescan, playlist
  create/update, Wi-Fi-only + pause gating, 3-try backoff.
- `app/src/downloads/java/com/ssilencce/data/download/DownloadWorker.kt` —
  unique WorkManager host (`downloads_pipeline`, dataSync foreground) that
  wakes the manager and mirrors its progress notification.
- `app/src/downloads/java/com/ssilencce/data/download/DownloadNotifications.kt`
  / `DownloadActionReceiver.kt` — foreground notification builder (overall
  progress, Pause/Cancel) and its broadcast actions.
- `app/src/downloads/AndroidManifest.xml` — dataSync FGS permission + action
  receiver (merged for github/fdroid only).
- Update `SsilencceDatabase.kt`: Room **v12**, 16 entities / 14 DAOs,
  `MIGRATION_11_12` (download tables; dl-pipeline owns the bump).

### `docs/FEATURES.md`

- Add under the downloads feature (wording/docs-sync section): background
  song downloads with a persisted, resumable queue (≤2 at a time), Wi-Fi-only
  default, per-song lyrics status, duplicate skipping, targeted library
  rescan, and playlist creation in collection order. (UI bullets land with
  the UI brief.)

### `docs/MISSING_FEATURES.md`

- No removal in this wave (feature is not user-reachable until UI + matcher/
  transcoder/tag/lyrics briefs land).

### `AGENTS.md` — Repository Code Map

- `core/SsilencceDatabase.kt`: Room **v12**, 16 entities, 14 DAOs,
  migrations through 11->12 (download_job + lyrics_status).
- `data/local/room/`: add `DownloadJobEntity`/`DownloadJobDao`,
  `DownloadLyricsStatusEntity`/`DownloadLyricsStatusDao`.
- `data/download/` (src/downloads): `WorkDownloadManager` (pipeline),
  `DownloadWorker`, `DownloadNotifications`, `DownloadActionReceiver`;
  `downloadsKoinModule()` binds the real manager (matcher/transcoder
  placeholders pending their briefs; tag writer/lyrics resolver bound by
  their briefs and resolved optionally).
- `util/Preferences.kt`: `downloadsWifiOnly` (default true, key
  `downloads_wifi_only`), `downloadsPaused` (key `downloads_paused`).

### ADR (docs-sync assigns the number; part of the run-12 downloads ADR)

- Room bumps v11 -> v12 for run 12 (`download_job` + `lyrics_status`,
  `MIGRATION_11_12`); job metadata/candidates persist as JSON in-row, retry
  attempts/backoff are internal columns. Pipeline runs ≤2 jobs in a
  singleton scope, hosted by a unique WorkManager worker with a dataSync
  foreground notification; tagging/lyrics operate on staged cache files and
  finish with a direct/SAF library copy. No credentials anywhere (contract
  revision 2 preserved).
