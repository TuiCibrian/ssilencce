# dl-stuck-fw12 DOCS_DELTA

## Root cause (evidence: this folder)

On the POCO release build, enqueued downloads stayed forever in an
analyzing-like stage (`Matching audio…`, possibly Queued/Downloading at 0)
and never progressed or failed. Emulator reproduction (debug github APK,
ssilencce-mcp, logcat + `download_job` stage polling + jobscheduler dumps):

- The debug pipeline itself completes match/download/encode quickly when
  YouTube is reachable (match cleared in seconds; full run to publish in
  ~2-4 min on the throttled emulator link). No stage was internally bounded:
  1. `NewPipeYouTubeMusicMatcher` ran blocking extractor calls via
     `withContext(Dispatchers.IO)`. Coroutine cancellation cannot interrupt
     a thread stuck in the extractor — socket reads had **no OkHttp
     `callTimeout`** (only connect/read/write timeouts, which a slow-drip
     response resets forever), and NewPipeExtractor 0.27's Rhino-based
     JavaScript-challenge solver is pure CPU work that never observes
     cancellation. One hung call pinned the job in `Matching`/`Downloading`
     at progress 0 indefinitely, consuming no attempts and never failing.
  2. The manager applied no deadlines around transcode/tags/verify/lyrics/
     catalog-enrich, and the audio copy loop had no stall bound beyond the
     per-read socket timeout.
  3. Host-loss recovery had holes: a failed `DownloadWorker` host (any
     non-cancellation exception, e.g. from the foreground-notification
     refresh) returned FAILED without scheduling a successor, and a wedged
     in-memory `hostLost` gate (successor enqueued but never run) closed the
     pump forever even though persisted stages were claimable.
  4. Publish picked the direct-filesystem path whenever
     `parent.canWrite()` was true; on FUSE shared storage that probe can
     pass while the actual create fails with EACCES, so the SAF tree the
     setup wizard granted was never tried (observed on the emulator:
     `library_write_failed` after 3 attempts).
- Exceptions that did surface already terminated correctly
  (`failAttempt`: 3 attempts, backoff, terminal `Failed` with a localized
  message), so the observed forever-stuck state required a call that never
  returned (1-3), not a swallowed exception.

## Code changes (docs agent: apply the bullets below)

Files changed (all in `app/src/downloads`, github/fdroid only; playstore
unchanged):

- `NewPipeYouTubeMusicMatcher.kt`: every extractor call
  (`match`/`resolveUrl`/`audioStream`/`previewStream`) now runs on a daemon
  cached pool behind `boundedCall` (whole-match 180 s, resolve/stream
  120 s). On deadline the caller is released with the new
  `YouTubeMatchTimeoutException` (plain `Exception`, same package) while the
  rogue thread is interrupted/abandoned; sliced waits keep caller
  cancellation responsive. The manager maps timeouts to
  `match_failed`/`no_audio_stream` with detail `timeout`, i.e. the existing
  localized error texts. `MATCH_EXECUTOR` is a top-level property (a
  companion-object property crashed `lintVitalAnalyze`'s FIR symbol pass on
  this file — keep it top-level).
- `OkHttpDownloader.kt`: overall `callTimeout(60 s)` on the derived client.
- `WorkDownloadManager.kt`:
  - Stage deadlines: transcode 600 s, tagging write 180 s, verify 120 s,
    lyrics resolve/embed 180 s, catalog enrich 60 s (best-effort, keeps
    sparse metadata). `TimeoutCancellationException` in `processJob` is
    caught before generic cancellation and routed to `failAttempt` with the
    stage's code + `timeout` detail (retryable, terminal after 3 attempts).
  - Audio copy loop: 120 s no-byte stall bound -> `download_failed: timeout`.
  - `chooseUrl`: matcher timeouts fall back to the pasted URL (no hang).
  - Recovery: manager init now calls `recoverHostIfMissing()` (bounded
    WorkManager unique-work probe; no enqueued/blocked/running host ->
    clear `hostLost`, append host) and `resumeAll()` clears `hostLost`.
  - Publish: direct-path failure falls back to the SAF publish (no-clobber
    preserved on both paths); publish failures are logged by class name.
- `DownloadWorker.kt`: foreground-notification refresh failures are
  swallowed per tick; any non-cancellation host exception logs, calls
  `onHostLost()` (resumable successor) and returns `Result.retry()`.

No UI, strings, schema, contract or flavor changes. Error codes reused
(`match_failed`, `no_audio_stream`, `download_failed`, `transcode_failed`,
`tagging_failed`, `verify_failed`, `lyrics_failed`,
`lyrics_embed_failed`) so existing localized mappings apply unchanged.

## Verification (evidence in this folder)

- Debug github: "Bohemian Rhapsody" (Queen) enqueued from Downloads search
  on ssilencce-mcp reached `Done`; MP3 (5,787,987 B) + synced `.lrc` in
  `/sdcard/Music/Queen/A Night At The Opera/`; ID3v2.3 frames verified on
  host (TIT2/TPE1/TPE2/TALB/TRCK/TPOS/TDRC/APIC COMM with music.youtube.com
  URL/TENC/TSSE/TCON/USLT/SYLT). `evidence-debug-db.txt`,
  `evidence-debug-logcat-excerpt.txt`.
- Debug-signed release (`assembleGithubRelease
  -PallowDebugSigning=true`, R8 on): "Shape of You" reached `Done` in the
  release package; MP3 (3,888,748 B) + synced `.lrc` in
  `/sdcard/Music/Ed Sheeran/Shape of You/` with the same verified ID3v2.3
  frame set. `evidence-release-db.txt`, `evidence-release-queue-done.png`.
  One earlier release attempt ("Hello") failed fast with
  `download_failed: HTTP 403` on all 3 attempts within ~40 s (stale
  throttling-parameter deciphering against a rotated player JS; the same
  video succeeded minutes later in both builds after a process restart).
  With the fix this is a retryable terminal failure with a localized
  message instead of a hang; release class mapping confirmed R8 keeps the
  NewPipe JS pipeline (only normal class merging, no stripping).

## Suggested doc bullets

- `docs/FEATURES.md` (downloads section): append bullet — "Every pipeline
  stage is deadline-bounded (match/stream, download stall, encode, tags,
  lyrics); a stage that exceeds its deadline fails the attempt with a
  localized, retryable error instead of waiting forever, and jobs left in
  an active stage by a dead worker host are re-hosted on app start/resume."
- `docs/CODE_MAP.md`: update entries for `NewPipeYouTubeMusicMatcher.kt`
  (bounded daemon-thread calls, `YouTubeMatchTimeoutException`, top-level
  `MATCH_EXECUTOR`), `OkHttpDownloader.kt` (60 s callTimeout),
  `WorkDownloadManager.kt` (stage deadlines, stall bound,
  `recoverHostIfMissing`, publish SAF fallback), `DownloadWorker.kt`
  (retry-on-host-failure).
- `AGENTS.md` repository map: no structural change needed (same files);
  optionally note deadlines in the `data/download/` pipeline sentence.
- ADR: none (no decision change; hardening of ADR-085's pipeline).

## Decisions

- Timeouts reuse existing error codes with a `timeout` detail rather than
  new cause strings: the queue UI already maps codes to localized,
  user-readable messages, so behavior stays identical for other failures.
- Matcher deadlines run on a dedicated daemon pool instead of
  `withTimeout` because coroutine cancellation cannot stop a blocking
  extractor/Rhino thread; a timed-out rogue thread is abandoned
  (interrupted) rather than awaited.
- Publish fallback tries SAF after any direct-path `DownloadFailure`
  (both paths are no-clobber, so a dest that appeared meanwhile still fails
  cleanly instead of being overwritten).
- The emulator publish failure before the fallback
  (`library_write_failed`) is an environment/grant artifact (no
  all-files permission by design; `canWrite()` probe passes on FUSE while
  create fails) — the fallback makes the wizard SAF grant the effective
  path on shared storage.
