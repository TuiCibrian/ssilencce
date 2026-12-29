# fixer-art-cover-fw12d

## Why

Review `review-fw12d` found three remaining issues in the cover/artist-image area:

- **F1:** Explicit cover memory-cache identities included artwork-source preferences but not the
  Ghost-mode generation, so a cached cover of a song whose folder later became a ghost folder
  could be served from Coil's memory cache without reaching `CoverProvider`'s privacy checks.
- **F2:** A cancelled partial custom-artist backup restore rethrew `CancellationException`
  before calling `CustomArtistImageManager.onArtistImagesRestored()`, leaving restored files or
  preferences live without signature invalidation, change notification or revision bump.
- **F5:** `CustomArtistImageManager.fileNameSuffixKey` normalized the whole filename suffix
  including `.jpeg`, so raw names with trailing/leading whitespace produced a different key from
  `displaySuffixKey`, missing cross-ID artist lookups.

## What Changes

- Share one deterministic Ghost-mode generation helper (`enabled` + sorted hidden folders hash)
  between `CoverProvider`'s cache-file names and `songArtworkCacheIdentity()`, so toggling Ghost
  mode or changing hidden folders invalidates explicit cover memory keys while preserving the
  disable-art, embedded-size, ARGB and surface/size isolation policies.
- Notify `CustomArtistImageManager.onArtistImagesRestored()` under `NonCancellable` on the
  cancellation path whenever at least one artist image/preference entry was already restored,
  then rethrow cancellation unchanged.
- Split the filename suffix into raw base + `.jpeg` before whitespace/case normalization so
  legacy filenames/backups match `displaySuffixKey` exactly without renaming files.

Owned files only: `coil/CoverArtworkRequests.kt`, `coil/CoverProvider.kt`,
`coil/CustomArtistImageManager.kt`, `util/BackupHelper.kt`. No maintained docs, strings,
versions, tests or device work.
