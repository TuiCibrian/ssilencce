# dl-pipeline

## Why

Run 12 (in-app downloads) needs the background pipeline that turns enqueued
Deezer/song.link tracks into finished MP3 files in the user's library
(guide section 6 output contract), resumable after the app is killed,
without losing finished songs. The shared contract (revision 2:
`MusicCatalog`, `DownloadManager`, matcher/transcoder/tag/lyrics
interfaces) already exists; this brief implements the manager, its Room
persistence (v12) and the WorkManager foreground host in
`src/downloads` (github + fdroid only; playstore keeps the no-op).

## What Changes

- Room v11 -> v12: `download_job` (all `DownloadJob` fields, metadata as
  JSON, plus internal attempts/backoff/candidates/collection-name
  columns) and `lyrics_status` (song path/id, status, updatedAt) tables
  with `MIGRATION_11_12`; DAO factories + migration wiring.
- `WorkDownloadManager : DownloadManager` in `src/downloads`: enqueue
  (collection/track/YouTube URL), at most 2 concurrent jobs, persisted
  stage after every step, resume from the last completed step on
  restart, 3-try retry with backoff, Wi-Fi-only gate (new
  `Preferences.downloadsWifiOnly`, default on), duplicate detection
  (WOAS/ISRC/Deezer/Spotify ids + target path) -> Skipped, Range-resumable
  audio download, transcode/tag/lyrics/verify via the shared interfaces,
  copy to `<root>/<main artist>/<album>/<title>.mp3` (+ `.lrc`) via the
  direct-file/SAF path used by folder operations, targeted MediaStore
  rescan, app playlist create/update in collection order.
- `DownloadWorker` (unique WorkManager work, dataSync foreground
  notification with overall progress and Pause/Cancel actions +
  `DownloadActionReceiver`) so downloads keep running after the UI is
  gone and resume after process death; Wi-Fi constraint from the pref.
- Preferences: `downloadsWifiOnly` (default true), `downloadsPaused`.
- Koin: `src/downloads` `downloadsKoinModule()` binds the real manager
  (matcher/transcoder placeholders belong to sibling briefs and stay).
