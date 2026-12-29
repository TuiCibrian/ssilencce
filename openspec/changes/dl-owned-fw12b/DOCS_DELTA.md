# dl-owned-fw12b — DOCS_DELTA (apply later; do not edit docs here)

## docs/FEATURES.md (downloads section)
- Replace the single "Create album folder" wording with: downloads can save to
  `<artist>/`, `<album>/` or `<artist>/<album>/` (independent Artist folder /
  Album folder switches in Review & edit, the YouTube form and Settings >
  Downloads; artist folder = album artist, track artist fallback; default
  both on; legacy single switch migrated on->both on, off->both off).
- Add: album/playlist imports and single catalog tracks detect songs already
  in the library (normalized title + primary artist, durations within 3 s).
  Owned rows are badged "Already in your library", skipped by default, with a
  per-row "Download anyway" checkbox; created playlists use the existing
  library songs for skipped rows and downloaded files for the rest, in
  collection order.
- Add: when an owned song's embedded cover differs from the catalog cover,
  Review & edit shows both side by side; the choice applies only to new
  downloads (existing library files are never modified).

## docs/CODE_MAP.md
- `DownloadTrackMetadata.kt`: add `createArtistFolder: Boolean? = null`
  (null = legacy mirror of `createAlbumFolder`, exposed as
  `effectiveCreateArtistFolder`) and `ownedLibraryPath: String? = null`
  (existing library path for owned-skip jobs). Enrichment preserves both.
- `DownloadOutputPaths.kt`: independent artist/album folder segments;
  `mainArtistSegment` now prefers album artist over track artist (3A);
  signatures `relativePath/absolutePath(metadata, createArtistFolder =
  metadata.effectiveCreateArtistFolder, createAlbumFolder =
  metadata.createAlbumFolder)`.
- `util/Preferences.kt`: keep `downloads_create_album_folder` as the Album
  folder default; add `downloadsCreateArtistFolder`
  (`downloads_create_artist_folder`) mirroring the legacy key until set, plus
  `migrateDownloadsFolderPreferences()` (writes the artist key once from the
  legacy value; called by `DownloadsPreferencesFragment` before inflation).
- New `ui/screen/download/OwnedLibrary.kt`: 4A normalization/matching over a
  `(title|artist)` index, bounded sampled decode, 8x8 average-hash cover
  comparison (`compareOwnedCover` returns an internal `download_covers/` JPEG
  copy only when covers differ; library files read-only).
- `DownloadsViewModel.kt`: `ownedByKey` UI state; TTL (60 s) cached library
  index off IO (`songRepository.songs()` = MediaStore + extra-format);
  review draft `createArtistFolder`, `ownedIndices`,
  `downloadAnywayIndices`, `ownedCoverPath`, `useOwnedCover`; single owned
  confirm enqueues nothing and shows the owned badge message.
- `DownloadsReviewEdit.kt`: `DownloadsFolderRow` (two folder checkboxes),
  per-row owned badge + Download-anyway checkbox, `DownloadsOwnedCoverChooser`
  side-by-side radio covers.
- `WorkDownloadManager.kt`: `computeOutputPath` returns `ownedLibraryPath`
  when present; `processJob` early-persists owned jobs as `Skipped` against
  the existing path before path revalidation/enrichment so
  `maybeRebuildPlaylist` resolves the library song (`songByFilePath` covers
  extra-format songs too) in collection order. Room stays v12 (serialized
  metadata JSON only).

## docs/MISSING_FEATURES.md
- No change (no previously-missing item completed by this brief).

## AGENTS.md / docs/agents/domain.md / ADR
- No ADR: this is a behavior refinement of ADR-085 downloads, not a new
  architectural decision. Suggested AGENTS.md code-map touch-ups: destination
  section now has two folder checkboxes; `OwnedLibrary.kt` listed under
  `ui/screen/download/`; `DownloadOutputPaths` "two independent folder
  segments, album-artist priority".

## Decisions
- Defaults preserve current behavior: previews/paths unchanged for
  both-folders-on (previous default ON structure); catalog cover stays the
  default when covers differ (library cover only on explicit choice).
- Owned match requires BOTH durations known and within ±3 s (4A wording);
  unknown duration never matches. Existing pipeline duplicate guards
  (path/id/tag, ±2 s key) are unchanged and may still skip a
  "Download anyway" re-download of a tag-identical file.
- Cover-hash threshold: >10 of 64 average-hash bits differ; comparison runs
  once per review open for the first owned track, bounded decodes
  (256 px hash / 1024 px copy, 8-10 MiB byte caps), off the main thread.
- Legacy string keys `downloads_create_album_folder(_summary)` are kept
  (still translated) but no longer used by the two-switch UI.
