# dl-wiring (run 12) — bounded end-to-end wiring pass

## Why

All six revision-2 download feature patches are integrated, but code-join defects remain between them: sparse search metadata reaches tagging un-enriched, picked gallery covers are sent to the HTTP cover fetch as `content://` URIs, the YouTube path preview sanitizes differently from the pipeline, persisted match candidates never reach the shared UI (the sheet re-matches), the one-time notice does not gate enqueue paths after "Not now", background jobs that hit `storage_access_required` offer no way to grant the library tree, song.link's permanent 401 costs a throttled 6 s failure per track forever, Spotify embed playlists are presented as complete when the public page capped them, Deezer playlist tracks carry no disc total, and the merged github/fdroid manifests lack the WorkManager `SystemForegroundService` dataSync type declaration.

## What Changes

- Pipeline enrichment: `WorkDownloadManager` resolves sparse catalog metadata through `MusicCatalog.resolve` before matching (YouTube-sourced jobs untouched); Deezer playlist tracks get authoritative per-album disc totals.
- Shared contract additions (minimal, documented): `DownloadJob.candidates`, `DownloadTrackMetadata.localCoverPath`, shared `DownloadOutputPaths` sanitizer used by both the pipeline and the form preview.
- Picked covers are copied at pick time to a bounded internal JPEG (`filesDir/download_covers/`) and reach tagging as bytes instead of an invalid HTTP URL.
- Notice gate in the ViewModel wraps every new-enqueue path; "Not now" drops the pending enqueue.
- Queue screen offers the SAF library-tree grant when a job reports `storage_access_required`, persists it, and retries those jobs without changing the configured library root.
- song.link permanently-unavailable state (401 `PUBLIC_API_ACCESS_DEPRECATED` / 410) is persisted and short-circuits further calls; embed playlists/albums at the probed SSR cap fail with a clear limitation instead of a silent partial import (valid album embed shape probed live).
- Manifests: `SystemForegroundService` dataSync type declared for github+fdroid; merged manifests verified per flavor.
- Koin: downloads module resolves tag writer/lyrics resolver/catalog directly (no optional placeholders).
