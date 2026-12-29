# merger-yt12

## Why

The parent apply of `dl-youtube.patch` onto the integrated run-12 tree
(LAME encoder + Deezer metadata + tags/lyrics + API-26/module-ignore fixes)
fails only in `DownloadsKoinModule.kt`: the patch replaces the placeholder
matcher with the real NewPipe matcher, while the integrated tree already
binds the real `LameMp3Transcoder` there. A blind apply would lose one of
the two real bindings.

## What Changes

- Apply `dl-youtube.patch` (NewPipe matcher, OkHttp downloader, version
  catalog, github/fdroid build wiring, dl-youtube docs) verbatim except
  the Koin module file.
- Manually merge `DownloadsKoinModule.kt`: real
  `NewPipeYouTubeMusicMatcher(OkHttpDownloader(get()))` binding AND real
  `LameMp3Transcoder()` binding; `DownloadManager` stays the placeholder
  until the pipeline integration. Existing tag/lyrics/catalog bindings in
  `MainModule.kt` are untouched. Revision-2 shared interfaces unchanged.
