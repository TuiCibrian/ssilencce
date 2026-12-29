# DOCS_DELTA — merger-pipeline12

Merge-only change: no new features, files (beyond the pipeline's own), settings
or behaviors are introduced by this worker. All documentation content for the
pipeline itself is already carried verbatim in
`openspec/changes/dl-pipeline/DOCS_DELTA.md` (applied with the patch) and must
be applied by the docs agent exactly as written there:

- `docs/CODE_MAP.md`: entries for `WorkDownloadManager`, `DownloadWorker`,
  `DownloadActionReceiver`, `DownloadNotifications`, `DownloadJobEntity`,
  `DownloadJobDao`, `DownloadLyricsStatusEntity`, `DownloadLyricsStatusDao`,
  the `SsilencceDatabase` v12/`MIGRATION_11_12` update, the two new
  `Preferences` keys and the `src/downloads/AndroidManifest.xml` entry —
  as specified in `dl-pipeline/DOCS_DELTA.md`.
- `docs/FEATURES.md` / `docs/MISSING_FEATURES.md` / ADR (pipeline) bullets:
  as specified in `dl-pipeline/DOCS_DELTA.md`.
- `AGENTS.md` repository map: v12 database (14→16 entities) per
  `dl-pipeline/DOCS_DELTA.md`.

No additional doc edits are needed for this merger itself.

## Decisions

- Downloads Koin wiring (the only conflict): the github/fdroid module keeps
  the checkpoint's real `NewPipeYouTubeMusicMatcher` + `LameMp3Transcoder`
  and installs the pipeline's real `WorkDownloadManager`, bound both as the
  concrete type and as `DownloadManager`, because `DownloadWorker` and
  `DownloadActionReceiver` resolve the concrete type first (falling back to a
  cast). The checkpoint's `PlaceholderDownloadManager` and the patch's
  matcher/transcoder placeholders are removed. No interface changes.
- The original `dl-pipeline` OpenSpec metadata is kept as-is; this merger's
  own metadata lives in `openspec/changes/merger-pipeline12/`.
