# backup-big-videos-r13 — large song videos in backups

## Why

Song videos can be imported up to `SongVideoStore.MAX_BYTES` (50 MiB), but backup creation
skipped every media entry above 20 MiB and restore rejected archives over 100 MiB total or more
than 1000 entries. A library with several ~48 MiB clips therefore backed up without its clips
and a complete archive could not be restored.

## What Changes

- Song-video clip entries use the import limit (`SongVideoStore.MAX_BYTES`) on creation and
  restore; other media keep the 20 MiB limit.
- Song-video bytes and entries are accounted for in their own bounded bucket (not counted toward
  the 100 MiB non-video total or the 1000 non-video entry limit). All other zip-bomb, path,
  signature, cancellation and actual-bytes-read checks stay in place.
- Backup writing streams clips directly from disk as uncompressed `STORED` ZIP entries (CRC
  pre-pass, no clip loaded into memory, no MP4/GIF recompression). Cancellation still removes the
  partial target/temp file.
- Free-space checks before writing where the destination space is knowable (file destination,
  share cache staging, internal storage) and during/restore of clips when the ZIP entry size is
  known, failing with a clear no-space message. Clip restore remains atomic: the previous clip
  stays installed unless the validated replacement is moved into place.
- Unselected song-video entries are still drained without being written to the store.
- Sharing keeps `MAX_SHARE_BYTES` at 256 MiB; larger backups save normally and explain that they
  are too large to share from the app. The cache staging copy is bounded while streaming and
  checks free space.
- The manual backup extra picker shows the approximate song-video size (count and formatted
  bytes) off the main thread; the song-video extra stays off by default. Scheduled backups keep
  their current default content selection (song videos not included).
- Updated the 20 MiB strings and skipped-files message in `values/strings.xml`; neutral Spanish
  text for changed/new strings is listed in `DOCS_DELTA.md` for es-merge-r13.

## Impact

- Modified: `util/BackupHelper.kt`, `data/local/video/SongVideoStore.kt`,
  `util/backup/BackupShareStaging.kt`, `ui/screen/settings/PreferencesScreenFragment.kt`,
  `ui/screen/settings/backup/BackupOptionsDialogFragment.kt`, `res/values/strings.xml`.
- New: `util/StorageSpaceGuard.kt`, this OpenSpec change.
- Unchanged: Room schema, dependencies, version, scheduled-backup defaults/worker behavior,
  non-English string files except es-merge-r13's later values-es addition.
