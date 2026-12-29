# dl-youtube — YouTube Music matcher (run 12)

## Why
Downloads need an audio match for Deezer/song.link metadata: the preferred YouTube Music
URL when available, otherwise scored YouTube Music search results a user can confirm.

## What Changes
- NewPipeExtractor `v0.27.1` (latest stable, JitPack) as a `github`/`fdroid`-only
  dependency; `playstore` keeps the no-op downloads module and gains nothing.
- `OkHttpDownloader`: NewPipe `Downloader` over the app's `provideOkHttp` client
  (same cache/interceptors), with longer timeouts and a desktop Firefox UA fallback.
- `NewPipeYouTubeMusicMatcher : YouTubeMusicMatcher` in `src/downloads`:
  song.link fast path with ±10 s duration verification, YouTube Music Songs-then-Videos
  search plus ISRC search, weighted scoring, `resolveUrl` for pasted YouTube links, and
  best-audio-stream selection. Bound in `downloadsKoinModule()`; shared revision-2
  contract signatures unchanged.
