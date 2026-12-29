# DOCS_DELTA — merger-yt12 (run 12)

Integration only: applied `dl-youtube.patch` onto the integrated checkpoint
(`4ed08fa6`) tree and manually resolved the single conflict in
`app/src/downloads/java/com/ssilencce/data/download/DownloadsKoinModule.kt`.
No new feature code, no contract changes.

## Root cause of the conflict

The dl-youtube patch was based on the wave-0 module where both matcher and
transcoder were placeholders (`PlaceholderMp3Transcoder`). The integrated
tree had already replaced the transcoder placeholder with the real
`LameMp3Transcoder()` (dl-lame-encoder) in the same module block, so the
patch hunk context no longer matched. `app/build.gradle.kts` and
`gradle/libs.versions.toml` applied cleanly.

## Resolution (exact resulting bindings in `downloadsKoinModule()`)

- `DownloadsFeature` → `AvailableDownloadsFeature` (unchanged)
- `YouTubeMusicMatcher` → `NewPipeYouTubeMusicMatcher(OkHttpDownloader(get()))` (real, from dl-youtube)
- `Mp3Transcoder` → `LameMp3Transcoder()` (real, preserved from integrated tree)
- `DownloadManager` → `PlaceholderDownloadManager` (unchanged; pipeline worker replaces it later)
- `PlaceholderYouTubeMusicMatcher` removed; its now-unused imports removed.
- Existing `MusicCatalog` / `DownloadTagWriter` / `DownloadLyricsResolver`
  bindings in `MainModule.kt` untouched (not in this delta).

## Docs-sync instructions

- Adopt `openspec/changes/dl-youtube/DOCS_DELTA.md` bullets as written, with
  ONE correction: its sentence "transcoder/manager placeholders untouched"
  now reads "the manager placeholder is untouched; the transcoder binding is
  the real `LameMp3Transcoder()` from dl-lame-encoder".
- No additional FEATURES / MISSING_FEATURES / CODE_MAP / ADR changes from
  this merger beyond dl-youtube's own delta. No ADR: pure patch integration,
  no architectural decision.
- Flavor isolation verified by compilation: NewPipeExtractor is
  `githubImplementation`/`fdroidImplementation` only; playstore keeps the
  no-op module and compiles without it.

## Decisions

- Manager placeholder intentionally kept (brief: "manager placeholder remains
  until pipeline integration"). Nothing else was ambiguous.

## Verification

- `scripts/ktlint.ps1 format` on the three downloads Kotlin files: no
  changes beyond the manual merge (new files were already formatted).
- Build gate (shared 2-slot): `:app:compileGithubDebugKotlin` green;
  `:app:compileFdroidDebugKotlin` + `:app:compilePlaystoreDebugKotlin` green.
- Own delta vs PATCH_BASE: 11 files (build.gradle.kts, version catalog,
  DownloadsKoinModule.kt, NewPipeYouTubeMusicMatcher.kt, OkHttpDownloader.kt,
  dl-youtube docs, merger-yt12 docs). No strings, Room, version, settings,
  test, metadata or locale changes.
