# DOCS_DELTA — dl-youtube (run 12)

Contract revision 2 preserved unchanged: codes only against `MusicCatalog` /
`DownloadTrackMetadata` (nullable `spotifyId`/`deezerId`/`spotifyUrl`/`deezerUrl`/
`youtubeMusicUrl`), `YouTubeMusicMatcher`, `YtCandidate`/`YtMatch`/`YtUrlResolution`/
`AudioStreamInfo`. No credentials anywhere. No Room, strings, preferences or UI changes.
Only this worker's own binding changed in the downloads Koin module (transcoder/manager
placeholders untouched for the pipeline worker).

## What was implemented

- Dependency: `com.github.teamnewpipe:newpipeextractor:v0.27.1` (latest stable at
  implementation time) via JitPack (repo already in `settings.gradle.kts`), declared as
  `githubImplementation` + `fdroidImplementation` only (`libs.newpipe.extractor`).
  `playstore` gets no dependency and keeps the no-op module. Transitive runtime deps
  (nanojson, jsoup, protobuf-javalite, rhino, jsr305) come from the library metadata.
- `app/src/downloads/java/com/ssilencce/data/download/OkHttpDownloader.kt` —
  NewPipe `Downloader` over the `provideOkHttp` OkHttpClient from Koin, so the existing
  KtorClient cache/interceptor rules apply unchanged. A derived client raises
  connect/read/write timeouts to 15/20/20 s (app-wide 5 s is too tight for YouTube
  page/JSON), interceptors and cache are inherited. Extractor headers are forwarded
  as-is; a desktop Firefox UA is added only when the extractor set none (its Innertube
  client UAs must not be clobbered).
- `app/src/downloads/java/com/ssilencce/data/download/NewPipeYouTubeMusicMatcher.kt` —
  `YouTubeMusicMatcher` on `ServiceList.YouTube` (YouTube Music search is the
  `music_songs`/`music_videos` content-filter path of that service; there is no separate
  YouTube Music service). All calls run on `Dispatchers.IO`; `NewPipe.init` is guarded
  once per process with the device locale; last 4 `StreamInfo` results are cached by
  videoId so preview + download share one extraction. Failures degrade to empty
  `YtMatch` / null (cancellation rethrown), never throw into the pipeline.

## Matching behaviour (for pipeline/UI/QA consumers)

- Fast path: `meta.youtubeMusicUrl` (song.link) is fetched first. If its duration is
  within ±10 s of `meta.durationMs`, it is returned as the confident best (score floored
  at 0.9 — the link is an authoritative cross-link once duration verifies). It then skips
  search entirely.
- Search path: `"<artists> - <title>"` on the YTM Songs filter; if not confident, the
  Videos filter; plus an ISRC Songs search when `meta.isrc` is present; title-only Songs
  search only when nothing was found. Score = 0.45·title similarity + 0.25·artist match +
  0.30·duration closeness (±10 s window, unknown = 0.5 neutral) + 0.03 Song bonus,
  clamped 0..1 (3-decimal rounding). Confidence requires score ≥ 0.75, title similarity
  ≥ 0.55 and |duration diff| ≤ 10 s (when both durations are known).
- `YtMatch.candidates` = top 3 by descending score (deduped by videoId, Song variant
  wins ties), and `candidates.first()` is also `best`. Search-derived `isSong` comes from
  the filter used (Songs = true, Videos = false).
- `resolveUrl` accepts `youtube.com`/`m.youtube.com` watch, `music.youtube.com` watch,
  `youtu.be`, `/shorts/`, `/live/`, `/embed/` links (and bare ids leniently). Suggested
  metadata: title parsed from the video title (bracketed/official suffixes stripped,
  `Artist - Title` split into artists, split on `&`/`,` only — not `/`), channel with
  ` - Topic` suffix stripped as artist/albumArtist, year from upload date, duration from
  the stream, `youtubeMusicUrl` = canonical music URL. Candidate score is 1.0 (explicit
  user URL). Cover: the largest thumbnail, with googleusercontent URLs rewritten to
  square `=w720-h720`; `i.ytimg.com` watch thumbnails have no server-side square variant
  and are passed through full-frame (display/embedders center-crop).
- `audioStream`/`previewStream`: best **progressive-HTTP, URL-addressable** audio stream
  only (manifest/DASH deliveries excluded), format preference m4a → opus → webm-opus →
  webma → mp3 → ogg → mp4, then highest bitrate. `previewStream` returns the same pick;
  the 15 s preview cutoff is the caller's job (progressive googlevideo URLs support
  range playback).
- `AudioStreamInfo.bitrate` passes through the extractor-reported value (YouTube itags
  report kbps; unknown → 0). `contentLength` is null and `headers` empty: the extractor
  provides neither for audio streams.

## Decisions

- v0.27.1 targets Java 17 bytecode (module metadata `org.gradle.jvm.version=17`); the
  app toolchain (JDK 21, AGP 9.3 D8) accepts it. Integration QA should confirm the
  assemble/dex step and on-device extraction — compile gates here cover Kotlin compile
  only, per protocol.
- `isSong` for StreamInfo-derived candidates (fast path / pasted URL) is heuristic —
  StreamInfo has no Song flag: description contains "Provided to YouTube by", uploader
  ends with ` - Topic`, or the source URL was a `music.youtube.com` URL. Search results
  are tagged by filter instead and are authoritative.
- No speculative extras: no in-memory cross-song cache beyond the 4-entry StreamInfo
  cache, no extra title-only search when Songs search already found candidates.

## Verification

Green via `.orchestra/build-gate.ps1`, exit 0, for each of:
`:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
`:app:compilePlaystoreDebugKotlin` (playstore proves no NewPipe dependency leaks there).
First github attempt failed with 4 errors (Request accessor methods are not bean
getters; `AudioStream.url` nullable) — fixed and re-gated green. Runtime acceptance from
the brief (10 known songs match confidently with |diff| ≤ 3 s; ambiguous case returns
`confident=false` with 3 candidates) was **not** run: feature workers do not operate
devices/network fixtures; needs integration/emulator QA.

## Docs bullets for docs-sync

### `docs/CODE_MAP.md` — add under the run-12 downloads files

- `app/src/downloads/java/com/ssilencce/data/download/NewPipeYouTubeMusicMatcher.kt` —
  NewPipeExtractor-backed `YouTubeMusicMatcher` (github/fdroid only): song.link
  `youtubeMusicUrl` fast path with ±10 s verification, YouTube Music Songs/Videos + ISRC
  search with weighted scoring and confidence gating, pasted-URL resolution with
  suggested metadata, best progressive audio-stream selection. Inputs: `Downloader`,
  catalog `DownloadTrackMetadata`. Outputs: `YtMatch`/`YtUrlResolution`/`AudioStreamInfo`.
  Consumed by: downloads pipeline via Koin `downloadsKoinModule()`.
- `app/src/downloads/java/com/ssilencce/data/download/OkHttpDownloader.kt` —
  NewPipeExtractor `Downloader` over the app `provideOkHttp` OkHttpClient (existing
  cache/interceptors, raised timeouts, desktop Firefox UA fallback).
- Update the `app/src/downloads/.../DownloadsKoinModule.kt` entry: matcher binding is the
  real `NewPipeYouTubeMusicMatcher(OkHttpDownloader(get()))`; transcoder/manager remain
  placeholders until the pipeline worker replaces them.

### `docs/FEATURES.md`

- Under the run-12 downloads feature (added by dl-contracts/docs-sync), add: "YouTube
  Music audio matching uses NewPipeExtractor (JitPack, github/fdroid only): a song.link
  YouTube Music link is preferred after a ±10 s duration check, otherwise Songs/Videos
  search plus ISRC are scored by title, artist and duration; low-confidence matches
  return up to three candidates for the user to choose from."

### `docs/MISSING_FEATURES.md`

- No change (matcher alone is not user-visible until pipeline/UI land).

### `AGENTS.md` — Repository Code Map

- In the `data/download/` (src/main interfaces) + `src/downloads` description, add:
  "NewPipeExtractor 0.27.1 (JitPack) powers `NewPipeYouTubeMusicMatcher` via
  `OkHttpDownloader` over the app OkHttp stack; github/fdroid only, playstore no-op."
- Note the new flavor dependencies in the build bullet: NewPipeExtractor is
  GPL-3.0 like the app, matching the brief's licensing decision.

### ADR (docs-sync assigns the number; amends the run-12 downloads ADR)

- Add: "Audio matching uses NewPipeExtractor v0.27.1 from JitPack (GPL-3.0, github/fdroid
  only) behind the shared `YouTubeMusicMatcher` contract, with an OkHttp `Downloader`
  over the app's existing HTTP stack; song.link YouTube Music URLs are the preferred
  match after ±10 s duration verification, otherwise scored YTM Songs/Videos/ISRC search
  with user choice on low confidence. No Spotify/YouTube credentials exist anywhere."
