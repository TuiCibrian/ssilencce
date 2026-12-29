# dl-edit-fw12 (run 12 fix wave 1) — Review & edit before enqueue

## Why

Enqueueing a download currently uses the catalog/search metadata as-is: a wrong
title, artist, album, year, track number, genre, cover, or destination folder
can only be fixed by re-tagging the file afterwards. The user decided (2C+3A)
that every new download first passes a "Review & edit" step, and that the
output folder and the Artist/Album folder structure are choosable per download.

## What Changes

- A Compose Aurora sheet (`DownloadsReviewEdit.kt`) shown before enqueueing any
  catalog download: search-track rows, album/playlist detail (whole collection
  and per-track rows) and Spotify/Deezer share links. Prefilled from the
  catalog; title, artist, album, album artist, year, track number, genre and
  cover (gallery pick copied to the bounded internal JPEG, or catalog cover)
  are editable. Albums/playlists show shared fields once (album, album artist,
  year, genre, cover, destination, album-folder checkbox, create-playlist
  switch) applied to every track, plus per-track title/artist/track-number
  fields. The YouTube manual form gains the same fields (album artist, track
  number, genre, destination, album-folder checkbox).
- Destination folder: defaults to the last chosen folder, else the configured
  library root. The picker is the existing SAF tree flow (`OpenDocumentTree`
  seeded from an already-granted volume, `SafVolumeAccess.add` persists the
  grant) with a "use library folder" reset; the last choice persists as the new
  default (`Preferences.downloadsOutputRoot`). A "Create album folder"
  checkbox (default ON, persisted as the default in
  `Preferences.downloadsCreateAlbumFolder`) toggles the Artist/Album structure.
- `DownloadOutputPaths` accepts the chosen root + album-folder flag
  (`relativePath(metadata, createAlbumFolder)`, `absolutePath(root, metadata,
  createAlbumFolder)`); sanitization and canonical root containment are
  unchanged, so the live preview matches the real output exactly.
- Edited values persist in the job through the existing serialized metadata
  JSON (Room stays v12): `genre`, `outputRootPath`, `createAlbumFolder` and
  `editedFields` on `DownloadTrackMetadata`. The pipeline catalog-enrichment
  merge keeps user-edited fields (including cleared ones) over enriched values;
  the tag writer writes the edited fields (genre to `TCON` only when no
  lyrics-status marker applies — guide §3/§5); duplicate detection and the
  output path already operate on the job metadata, so they use the edits.
- The one-time notice gate, Wi-Fi-only, max-2 concurrency and no-clobber
  publish are untouched. Pipeline edits are minimal and localized (the
  stuck-stage fix runs in parallel in dl-stuck-fw12).
