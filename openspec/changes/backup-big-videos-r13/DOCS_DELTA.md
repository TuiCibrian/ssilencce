# backup-big-videos-r13 DOCS_DELTA

Large song videos in backups (run 13). No Room schema change, no version change, no new dependency,
no new preference key. No new ADR: these are refinements of the existing backup contracts
(ADR-043/047/048) and the song-video store contract (ADR-080/ADR-087).

## Report (for the coordinator / docs-sync)

- Song-video clip entries now use `SongVideoStore.MAX_BYTES` (50 MiB) on backup creation and restore;
  all other file-backed media keep the 20 MiB `MAX_MEDIA_ENTRY_BYTES` limit.
- Song-video entries have their own bounded buckets: `MAX_SONG_VIDEO_ENTRIES = 1000` separate from
  the 1000 regular entries, and `MAX_SONG_VIDEO_UNCOMPRESSED_BYTES = 32 GiB` separate from the
  100 MiB non-video total. Both are enforced against bytes actually read through
  `BoundedEntryInputStream` (unselected entries still drain/count); all other zip-bomb, path and
  signature checks are unchanged.
- Clips are written as uncompressed `ZipEntry.STORED` entries after a streaming CRC32 pre-pass;
  they are never loaded into memory and MP4/WebM/GIF bytes are not deflated again. Restore streams
  to a temp file, validates it and replaces atomically (same-ext replace / rename), so a failure or
  cancellation keeps the previously installed clip; cancellation and failures still delete temps
  and partial backup targets.
- Free-space checks use `util/StorageSpaceGuard.kt` (`InsufficientFreeSpaceException`, 64 KiB
  reserve): before backup creation in app `filesDir`, before a `file://` destination write using
  the estimated archive bytes (SAF document URIs expose no free-space API; their write failures keep
  existing cleanup), before selected restore entries using declared ZIP sizes (known for STORED
  clip entries; streamed deflated entries report -1), during streaming copies every 1 MiB, and in
  share-cache staging. Insufficient space shows new clear messages
  `backup_failed_no_space` / `restore_failed_no_space` instead of the generic failure.
- Unselected `songVideos/*` entries are skipped without writing (drained/counted only).
- Sharing keeps `MAX_SHARE_BYTES = 256 MiB` (not raised: cache staging cannot guarantee free space
  on every provider/device). Staging now enforces the cap while streaming when the SAF document
  length is unknown and checks cache space; `StageResult.TooLarge` shows new
  `backup_saved_too_large_to_share` while the backup remains saved. The share sheet is unchanged.
- Manual backup extra picker (`BackupOptionsDialogFragment`) computes clip count + total bytes off
  the main thread and shows an approximate formatted size for the Song videos row; the extra stays
  off by default (`BackupExtra.SongVideos.includedByDefault = false`).
- Scheduled backups keep their present behavior: `ScheduledBackupWorker` calls
  `BackupHelper.createBackupFile(context, uri)` with the default extras
  (`BackupExtra.entries.filter { it.includedByDefault }`: ProfilePhoto, UiCustomization,
  LyricsTranslations; SongVideos is NOT included), writes directly to the chosen SAF folder,
  never auto-shares, and only logs skipped oversized media.
- Old archives restore as before (deflated entries are inflated transparently; limits are looser
  only for song-video entries). A new archive containing clips over 20 MiB (or more than 100 MiB
  non-video total / more than 1000 entries) fails on an older app version, which still enforces the
  20 MiB media / 100 MiB total / 1000-entry limits; note this in release/upgrade notes.

## Spanish text (values-es) for changed/new strings

All strings are in `app/src/main/res/values/strings.xml` next to the existing backup strings.
Spanish follows the neutral-Spanish contract (`tú`, sentence case, fixed terms: copia de seguridad,
restaurar). `values-es-rES`/`values-es-rUS` were not touched and these keys are currently missing
there, so es-merge-r13 can add them to the new `values-es/strings.xml`.

Changed:

- `backup_song_videos_summary`
  - EN (new): `Include per-song videos and GIFs (up to 50 MiB each).`
  - ES: `Incluye videos y GIF de cada canción (hasta 50 MiB cada uno).`
- `backup_successful_with_skipped`
  - EN (new): `Backup successful, but %1$d media file(s) exceeded the size limit and were skipped.`
  - ES: `Copia de seguridad completada, pero se omitieron %1$d archivo(s) multimedia que superaban el límite de tamaño.`

New:

- `backup_song_videos_summary_sized`
  - EN: `About %1$s in %2$d clip(s), up to 50 MiB each.`
  - ES: `Aprox. %1$s en %2$d video(s), hasta 50 MiB cada uno.`
- `backup_failed_no_space`
  - EN: `Backup failed: not enough free space at the destination.`
  - ES: `No se pudo crear la copia de seguridad: no hay suficiente espacio libre en el destino.`
- `backup_saved_too_large_to_share`
  - EN: `Backup saved, but it is too large to share from the app.`
  - ES: `Copia de seguridad guardada, pero es demasiado grande para compartirla desde la aplicación.`
- `restore_failed_no_space`
  - EN: `Couldn't restore the backup: not enough free space.`
  - ES: `No se pudo restaurar la copia de seguridad: no hay suficiente espacio libre.`

No `translatable="false"`, arrays or identical strings were added; SKIPPED list is empty.

## docs/FEATURES.md

In **Backup/restore** (§23), replace the final sentence

`Any single file-backed media entry larger than 20 MiB is skipped while writing and reported (manual success message/toast; scheduled backups log it); text entries are not subject to the media cap.`

with:

`Song-video clips use the 50 MiB import limit (SongVideoStore.MAX_BYTES) while other single file-backed media entries over 20 MiB are skipped while writing and reported (manual success message/toast; scheduled backups log it); text entries are not subject to the media cap. Song-video bytes and entries are bounded separately for restore (32 GiB and 1000 song-video entries, not counted toward the 100 MiB total or 1000 regular entries), clips are written as uncompressed streaming STORED ZIP entries (CRC pre-pass, no clip in memory, no MP4/GIF recompression, cancellation deletes partial target/temp), unselected clips are skipped without writing, and restored clips stay atomic (temp + validation + replace; failure keeps the installed clip). Free-space checks run where the destination capacity is knowable (file destination estimate, app internal/cache folders, known declared entry sizes and streaming copies) with clear no-space messages; backups over the unchanged 256 MiB share cap still save and explain that they are too large to share from the app. The manual extra picker shows the approximate song-video size (count + formatted bytes, computed off the main thread); Song videos stays off by default and scheduled backups keep the default extras (song videos not included).`

## docs/MISSING_FEATURES.md

In §18 Backup & restore (lines 325-328), replace

`profile row and optional photo, the UI customization preset and optional song videos are included; manual backup offers four per-extra checkboxes (profile photo, UI customization, lyrics translations on by default; song videos off) and skips/reports single media files over 20 MiB.`

with:

`profile row and optional photo, the UI customization preset and optional song videos are included; manual backup offers four per-extra checkboxes (profile photo, UI customization, lyrics translations on by default; song videos off) and shows an approximate size for song videos; song-video clips are included up to 50 MiB each with separate 32 GiB/1000-entry restore bounds while other single media files over 20 MiB are skipped/reported, clip restore is atomic and free-space failures show clear messages.`

(§14 / Appendix A **Backup** line 109 still says no remaining gap; no change needed.)

## docs/CODE_MAP.md

Add this new entry in `util/ and extensions/`:

- `util/StorageSpaceGuard.kt` - Best-effort free-space checks for backup writes and restores.
  - **Purpose:** Throw a typed, user-mappable no-space error before or during writes when the destination capacity is knowable.
  - **Responsibilities:** `InsufficientFreeSpaceException` (an `IOException`); `StorageSpaceGuard.requireFreeSpace(directory, requiredBytes = 0)` ensures the directory exists and checks `usableSpace >= requiredBytes + 64 KiB` (`CHECK_INTERVAL_BYTES = 1 MiB` is the streaming check cadence); SAF document URIs expose no free space so callers use it only for `file://` destinations and app internal/cache directories.
  - **Inputs:** Target directory `File`, required byte count (0 checks that the volume is not already full).
  - **Outputs:** Throws `InsufficientFreeSpaceException`; otherwise no-op.
  - **Dependencies:** `java.io.File`, `java.io.IOException`.
  - **Consumed by:** `BackupHelper`, `SongVideoStore`, `BackupShareStaging`.
  - **Related files:** `util/BackupHelper.kt`, `data/local/video/SongVideoStore.kt`, `util/backup/BackupShareStaging.kt`.
  - **Notes:** 64 KiB reserve covers filesystem metadata; SAF write failures remain handled by cleanup (`cleanupBackupTarget`/worker).

In `util/BackupHelper.kt` main entry (lines 2890-2898), update the **Responsibilities** song-videos sentence and **Notes** limits/limits wording:

- Replace `song videos restore through `SongVideoStore.restore` with name/magic-byte validation, GIF metadata preflight (unsafe/oversized GIF entries count as failures without replacing the old clip)` with `song videos restore through suspend `SongVideoStore.restore` with name/magic-byte validation, declared-size/streaming free-space checks, GIF metadata preflight (unsafe/oversized GIF entries count as failures without replacing the old clip), and atomic replacement`.
- In **Notes**, replace `ZIP entries are written as direct bytes (no writer, so the archive is never closed early) with `closeEntry()` per entry and per-entry cancellation checks; restore streams through `BoundedEntryInputStream`, which counts actual bytes (10 MB for lyrics and AA-09 JSON entries, 100 MB per other entry, 100 MB total, 1000-entry cap)` with `ZIP entries are written as direct bytes (no writer, so the archive is never closed early) with `closeEntry()` per entry and per-entry cancellation checks; song-video clips are written as STORED entries after a streaming CRC32 pass (no clip in memory, no recompression) and other media over 20 MiB are skipped/reported, while clips use `SongVideoStore.MAX_BYTES` (50 MiB); restore streams through `BoundedEntryInputStream`, which counts actual bytes (10 MB for lyrics and AA-09 JSON entries, 100 MB per other entry, 100 MB non-video total, 1000 regular entries; song-video entries have separate 32 GiB total / 1000-entry bounds and 50 MiB per-entry limit)`. Append: `Free-space checks use `StorageSpaceGuard.requireFreeSpace` (app `filesDir` preflight, selected entry declared sizes, `file://` destination estimate, streaming every 1 MiB) and map `InsufficientFreeSpaceException` to `backup_failed_no_space`/`restore_failed_no_space`; unselected song-video entries are drained without writing.`
- Replace the Run 8 sentence `ZipItem.media` applies the 20 MiB per-file skip/report guard to the avatar, artist images, clips and other media` with `ZipItem.media` applies the 20 MiB per-file skip/report guard to the avatar, artist images and other media, while `ZipItem.songVideo` clips use the 50 MiB import limit and separate restore buckets`.
- In `util/BackupHelper.kt` updated existing entry (line 9549), replace `ZipItem.media` enforces the 20 MiB per-file guard and reports skips` with `ZipItem.media` enforces the 20 MiB per-file guard for other media and `ZipItem.songVideo` uses `SongVideoStore.MAX_BYTES` (50 MiB), reports skips and writes STORED clips; restore applies separate song-video / non-video limits and free-space checks`.
- In `util/BackupHelper.kt` run-12 song-video entry (line 10408), replace `20 MiB media guard applies only to clips, not config` with `the 50 MiB clip limit (SongVideoStore.MAX_BYTES) applies only to clips, not config; clips are STORED/uncompressed, clipped restore is atomic and free-space guarded`.

Update `data/local/video/SongVideoStore.kt` notes (line 10387 or main entry): append `backup restore is `suspend`, takes the declared entry size, checks free space before/during streaming, validates in a temp file and atomically replaces the target clip (keeping any existing clip on failure/cancellation)`.

Update `util/backup/BackupShareStaging.kt` entry: add `StageResult` (`Staged`/`TooLarge`/`Failed`), streaming `MAX_SHARE_BYTES` (256 MiB unchanged) enforcement when SAF length is unknown, cache free-space checks via `StorageSpaceGuard`/`InsufficientFreeSpaceException`, and temp cleanup on early return/cancel. Add `util/StorageSpaceGuard.kt` to related files.

Update `ui/screen/settings/backup/BackupOptionsDialogFragment.kt` entry (lines 9460-9467): responsibilities include loading `SongVideoStore.videoFiles` off the main thread (`produceState` + `Dispatchers.IO`) and showing `backup_song_videos_summary_sized` (`Formatter.formatShortFileSize` + clip count) when clips exist, falling back to the base summary; Song videos stays off. Dependencies add `SongVideoStore`, `Formatter`, `produceState`/`Dispatchers.IO`.

Update `ui/screen/settings/PreferencesScreenFragment.kt` notes (line 5845): manual backup `StageResult.TooLarge` shows `backup_saved_too_large_to_share`, `Failed` keeps `backup_saved_share_unavailable`, and `InsufficientFreeSpaceException` from `createBackupFile` shows `backup_failed_no_space` instead of `backup_failed`; add `util/StorageSpaceGuard.kt` to related files.

Update `res/values/strings.xml` note: adds `backup_song_videos_summary` (50 MiB wording), `backup_song_videos_summary_sized`, `backup_failed_no_space`, `backup_saved_too_large_to_share`, `restore_failed_no_space`, and rewords `backup_successful_with_skipped` (no "20 MiB").

## AGENTS.md

In the `util/` bullet, inside the `BackupHelper` parenthesis:

- replace `any single media entry over 20 MiB is skipped and reported` with `other single media entries over 20 MiB are skipped and reported, while song-video clips use the 50 MiB import limit (streamed STORED entries, separate 32 GiB/1000-entry restore bounds, atomic replace, free-space checks via util/StorageSpaceGuard, no-space/skipped messages)`
- after `four optional manual-backup extras are ... (off by default)` add `, the extra picker shows the approximate song-video size off-main, and sharing keeps its 256 MiB cap with a too-large-to-share explanation (backups still save)`.
- add `StorageSpaceGuard` next to the `util/backup/` list or in the same bullet (`util/StorageSpaceGuard.kt`).

In the `data/local/` bullet's `video/SongVideoStore` parenthesis, replace `backup/restore` with `atomic suspend backup restore with declared-size/streaming free-space checks`.

## docs/agents/domain.md

No change (no new ADR; ADR count unchanged; existing ADR-043/047/048 and ADR-080/ADR-087 remain).
