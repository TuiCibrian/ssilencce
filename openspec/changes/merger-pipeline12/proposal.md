# merger-pipeline12 — merge final dl-pipeline into seeded checkpoint

## Why

Run 12 checkpoint (compile/lint-green: LAME + metadata + tags/lyrics + YouTube
matcher + integration fixes) lacks the download pipeline. The final corrected
pipeline patch (`dl-pipeline.patch`) must land on top of it without losing
either side's work.

## What Changes

- Apply `dl-pipeline.patch` (19 paths) onto this seeded worktree.
- Resolve the sole conflict, `DownloadsKoinModule.kt` (github/fdroid): keep the
  checkpoint's real `NewPipeYouTubeMusicMatcher(OkHttpDownloader(...))` and
  `LameMp3Transcoder()` bindings, install the patch's real
  `WorkDownloadManager` bound as both concrete type (for `DownloadWorker` /
  `DownloadActionReceiver` Koin lookups) and `DownloadManager`; drop both
  placeholders. Tag writer / lyrics resolver stay optional-resolved from
  src/main (already bound in `MainModule`).
- Everything else from the patch applies unchanged: Room v12 +
  `MIGRATION_11_12` + download DAOs registered in `MainModule`, exact keys
  `downloads_wifi_only` / `downloads_paused`, downloads manifest permission +
  receiver, foreground WORKER/notifications, rooted no-clobber + duplicate
  safety, original `dl-pipeline` OpenSpec metadata.
- No pipeline behavior changes, no UI, no shared-interface changes.

## Verification

- Shared 2-slot gate: `compileGithubDebugKotlin`,
  `compileFdroidDebugKotlin`, `compilePlaystoreDebugKotlin` all pass
  (first combined run hit a transient Kotlin-daemon OOM on github; each
  flavor then compiled green individually).
- ktlint format on new pipeline files, check on touched shared files: clean.
