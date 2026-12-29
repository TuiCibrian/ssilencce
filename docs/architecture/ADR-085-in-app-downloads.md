# ADR-085: In-App Downloads (Deezer/song.link Metadata, YouTube Music Audio, Local LAME Encoder)

## Status

Accepted (run 12, explicit user decision, 2026-12). Related decisions: ADR-006
(Koin), ADR-020 (Ktor), ADR-026 (hybrid View/Compose), ADR-070 (local FFmpeg
decoder). This ADR supersedes the wave-0 run-12 contract guidance in
`openspec/changes/dl-contracts/DOCS_DELTA.md` that described a Spotify Web API
catalog with user credentials (`SpotifyCatalog.hasCredentials` /
`setCredentials` / `clearCredentials`): that design was replaced by contract
revision 2 (`dl-contracts2`) before any implementation landed, and no Spotify
Web API client or credential exists anywhere in the resulting code. No
ROADMAP7A document exists in this repository; the obsolete guidance it would
have superseded lived only in that wave-0 delta.

## Context

Run 12 adds in-app song downloads: search a catalog, resolve Spotify/Deezer/
YouTube links, download the audio in the background, transcode it to MP3, tag
it and embed lyrics, and publish it into the configured library folder as
`<Main artist>/<Album>/<Title>.mp3`. After Spotify's Feb-2026 rules (Premium
required for new apps, playlist contents and album label removed), metadata
cannot come from the Spotify Web API. The functional contract is the user's
song-pipeline guide (sections 1–6; section 6 is the per-song output contract):
Whisper/LLM lyric syncing is a later run, so songs without synced lyrics are
stored as Unsynced/None ("No sincronizado"). YouTube audio extraction
(NewPipeExtractor, GPL-3.0 like the app) and a local MP3 encoder (LAME, LGPL)
must never reach the `playstore` flavor, while the shared contract, catalog,
tag writer, lyrics resolver and Compose UI live in `src/main`.

## Decision

- **Metadata is Deezer + song.link, with no key and no credential flow.**
  `MusicCatalog` (revision 2; the wave-0 `SpotifyCatalog` was renamed and every
  credential member removed) is implemented by `DeezerMusicCatalog` over the
  public Deezer API (search, track, album, playlist, ISRC, label, track/disc
  numbers, release date, covers up to 1000x1000; no key required).
  `DownloadTrackMetadata` carries nullable `deezerId`/`deezerUrl`/
  `youtubeMusicUrl` alongside nullable `spotifyId`/`spotifyUrl`. Cross-links
  (Spotify URL for `WOAS`, YouTube Music URL as the preferred audio match)
  come from `SongLinkClient`: serialised, at most ~10 requests/minute (>= 6 s
  spacing), persistently cached in `filesDir/downloads/songlink_cache.json`.
  Keyless song.link access is currently retired upstream (HTTP 401
  `PUBLIC_API_ACCESS_DEPRECATED`, probed live 2026-12-10/11): `SongLinkClient`
  records that (or HTTP 410) as permanently unavailable and short-circuits
  every later lookup to null without network traffic, so cross-link fields
  stay null until Odesli re-enables keyless access or an allowlisted key is
  wired (a `SongLinkClient`-only change; no interface change). Spotify links
  are inputs and cross-links only: track/album links resolve song.link-first
  with a public `open.spotify.com/embed/...` fallback plus Deezer search by
  ISRC/artist+title+duration, and Spotify playlists resolve through the same
  embed pages handled by the isolated `SpotifyEmbedParser`. Public embed
  pages render at most the first 100 tracks with no total anywhere in the
  payload (probed live with a 200-track playlist); a collection at that cap
  fails with a clear `MusicCatalogException` limitation instead of a silent
  partial import (fail-safe: a genuine >= 100-track playlist is refused until
  a supported paging source exists). The album embed shape (`entity.trackList`
  plus the visual-identity cover) was verified live.
- **Audio comes from YouTube Music through NewPipeExtractor 0.27.1**
  (JitPack, `githubImplementation`/`fdroidImplementation` only; GPL-3.0),
  behind the shared `YouTubeMusicMatcher` contract with an OkHttp
  `Downloader` over the app's existing HTTP stack. A song.link YouTube Music
  URL is the preferred match after a ±10 s duration check; otherwise YouTube
  Music Songs/Videos search plus an ISRC search is scored by title, artist and
  duration, and low-confidence matches (or none) return up to three candidates
  for the user to choose from, paste a YouTube link, or skip. Only
  progressive-HTTP, URL-addressable audio streams are used (m4a > opus >
  webm-opus > webma > mp3 > ogg > mp4), so DASH/manifest deliveries are never
  downloaded.
- **MP3 encoding uses a new local LAME module.** `:lib-encoder-lame` vendors
  unmodified LAME 3.100 (LGPL-2.1; tarball SHA-256 and inclusion/exclusion list
  in the module README, `COPYING` kept verbatim) built by CMake
  `externalNativeBuild` with NDK 26.1.10909125 for arm64-v8a/armeabi-v7a/x86/
  x86_64 as the 16 KB-aligned `libssilencce-lame.so`, with `/.cxx/` and
  `/build/` git-ignored so generated intermediates are never committed.
  `LameMp3Transcoder` decodes with MediaExtractor/MediaCodec and feeds LAME at
  the decoded rate; LAME resamples internally to the MP3 128 kbps CBR 44.1 kHz
  output and writes no ID3 tag (tagging belongs to `DownloadTagWriter`). The
  existing FFmpeg build stays decode-only and GPL-free (ADR-070). Stripped
  per-ABI `.so` sizes are ~0.33–0.46 MiB; an early apparent +16–17 MB APK
  growth was diagnosed as in-place-rebuild ZIP padding in the measured
  artifacts, not encoder content (the content delta is the `.so` plus a small
  dex delta). No exact fresh-build APK delta is claimed here.
- **Flavor isolation is structural.** Shared models (`core/model/download`),
  interfaces and src/main implementations (`data/download`: catalog, hand-
  written ID3v2.3 tag writer, lyrics resolver) and the Compose UI
  (`ui/screen/download`) compile in every flavor. Real implementations of the
  matcher, transcoder and pipeline live in `src/downloads/java` (github +
  fdroid); `src/nodownloads/java` (playstore) binds no-ops with
  `DownloadsFeature.isAvailable = false`, and playstore carries no
  NewPipeExtractor or LAME dependency, no share alias, no navigation entry, no
  Settings screen. Each flavor source set exposes one
  `downloadsKoinModule()`, wired once in `MainModule.kt`; `MusicCatalog`,
  `DownloadTagWriter` and `DownloadLyricsResolver` are bound in `MainModule`
  and resolved directly by the pipeline (a missing binding fails fast instead
  of failing every job). AGP merges one manifest file per flavor in this DSL:
  fdroid merges `src/downloads/AndroidManifest.xml`, github merges
  `src/github/AndroidManifest.xml` (cast meta-data plus the same downloads
  alias, the `FOREGROUND_SERVICE_DATA_SYNC` permission, the action receiver
  and the `dataSync`-typed `SystemForegroundService` declaration), and
  playstore keeps `src/cast/AndroidManifest.xml` only.
- **Persistence is Room v12.** `MIGRATION_11_12` adds `download_job` (every
  `DownloadJob` field, metadata and match candidates as in-row JSON, plus the
  internal `collection_name`/`candidates_json`/`attempts`/`next_attempt_at`/
  `updated_at` columns) and `lyrics_status` (per-song lyrics outcome by path,
  with the song id filled after the targeted rescan): 16 entities, 14 DAOs in
  `SsilencceDatabase` v12. The wave-0 "no Room change, JSON in preferences"
  note applied only to the contract-only wave.
- **The pipeline is a persistent, resumable WorkManager host.**
  `WorkDownloadManager` (singleton, github/fdroid) runs at most 2 jobs at a
  time under the unique `downloads_pipeline` work with a `dataSync` foreground
  notification (overall progress, Pause/Cancel actions). State is persisted
  after every step and heavy steps are idempotent, so a job resumes at its
  persisted stage (including Range-resumable audio download) after process
  death, WorkManager constraint loss or host cancellation; a lost host closes
  claims and explicitly appends a successor host. Failures retry 3 times with
  10 s/20 s backoff (cap 60 s) and then stay `Failed` for manual retry; errors
  are stable codes, never URLs, headers or exception text. "Wi-Fi only"
  (default on) gates claims and actively pauses running jobs resumably when
  the network becomes metered/absent (connectivity callbacks, no polling), and
  the worker requests an `UNMETERED` constraint. Pause-all persists
  `downloadsPaused` and keeps partial files for resume.
- **Library writes are staged, no-clobber and verified.** Tagging, lyrics
  embed and verification run on staged files under
  `cacheDir/downloads/<jobId>/`; only the verified MP3 + `.lrc` pair is
  published, under a mutex, into `<destination root>/[<artist>/][<album>/]<title>.mp3`
  (one shared `DownloadOutputPaths` rule: the destination root is the job's
  frozen review-chosen root or the last-chosen downloads root or the configured
  library root; independent Artist folder / Album folder switches default both
  on; main artist segment prefers the album artist and falls back to the first
  segment of the first track artist before `/` or `,`; illegal filename
  characters replaced, segments capped, canonical containment inside the chosen
  root re-validated before use). Direct writes go through a job-owned `.part-`
  sibling moved into place, falling back to the SAF tree publication when the
  direct path fails (e.g. a FUSE `canWrite()` probe passes while create returns
  EACCES); SAF writes go through a job-owned temporary document renamed into
  place on both paths without clobbering. An existing destination with
  different content makes the job `Skipped`, never overwritten; a mid-pair
  failure deletes only files that attempt created. Owned-library matching
  detects songs already in the library (normalized title + primary artist,
  both durations known and within 3 s) and lets the user skip them by default
  or tick **Download anyway** per row; owned jobs early-persist as `Skipped`
  against the existing library path so created playlists use the existing
  library songs for skipped rows. Other duplicates are skipped before
  downloading (same path, same Deezer/Spotify id, ISRC, `WOAS`, or the strong
  title+artist+album+duration key, via a bounded TTL-cached library index).
  After publish, the folder is rescanned with `MediaScannerConnection`
  (awaited) so the song appears at once, including in Recently added. When
  every job of a collection is terminal and the create-playlist toggle is on
  (default on), the app playlist of the same name is found-or-created and
  rebuilt in collection (Spotify/Deezer link) order, idempotently.
- **Tags and lyrics are verified to the guide's output contract.** ID3v2.3
  frames are written by the hand-written `Id3v23TagCodec` because the kyant
  TagLib wrapper exposes no raw `USLT`/`SYLT` frame API and Jaudiotagger's
  SYLT payload is opaque: text frames UTF-16 with BOM, `USLT`/`SYLT` UTF-8
  with language `XXX`, `WOAS` only when `spotifyUrl` is non-null, `COMM` with
  the YouTube Music URL, `TENC`/`TSSE Lavf58.76.100`; `TPE1`, `TPE2`, `TCOM`
  and `TCON` are joined with the configured multi-value separator (default
  `; `). `TCON` carries the real genre (English Deezer album genres unless the
  genre was edited in the review step; omitted when empty or when a legacy
  marker applies) and the lyrics status lives only in `TXXX:LYRICS_STATUS`
  ("No sincronizado" for Unsynced/None, "Letra a corregir" for ToFix; no
  frame for Synced/Instrumental/Error/null). `TCOM` is written when the
  editable composer is non-blank. Legacy files whose whole `TCON` is one of
  the two markers still count as that status in the app and are excluded from
  genre lists/grouping. Lyrics resolve LRCLIB get (artist/track/album/
  duration), then LRCLIB search (closest duration within ±2 s), then NetEase;
  Deezer lyrics are not used because the public API exposes no lyrics endpoint
  usable without a user login. Instrumental (LRCLIB flag) writes exactly
  `[au: instrumental]`. The sibling `.lrc` is UTF-8 and `USLT == SYLT == .lrc`
  exactly, verified by reading the tags back. A lyrics resolver `Error`
  outcome completes the job per guide §5 (status `Error` persisted with no TCON
  frame, an empty sidecar embedded/verified like Unsynced/None, and the
  `lyrics_status` row recorded) instead of failing/retrying; a resolver
  exception or embed failure still fails retryably. A job reaches `Done` only
  when required tags verify, a supplied cover was fetched and embedded, the
  `.lrc` was written and the embed read-back succeeded, the staged MP3 duration
  is readable and not grossly truncated (< 75 % of catalog duration), and the
  outcome is mirrored into `lyrics_status` (guide section 5).
- **Wiring joins:** sparse search metadata is enriched through
  `MusicCatalog.resolve` inside the pipeline before matching
  (`DownloadTrackMetadata.withCatalogEnrichment` completes missing fields but
  never overwrites fields the user edited/cleared in Review & edit; persisted
  review edits, destination root, folder switches and owned-library path ride
  in the serialized metadata JSON, Room stays v12); persisted
  `DownloadJob.candidates` carry the choose-version list across relaunch
  without re-matching; gallery-picked and library-picked covers are copied at
  pick time to a bounded internal JPEG under `filesDir/download_covers/`
  (`localCoverPath`) and the pipeline reads local covers only from there; the
  one-time responsibility notice gates every new enqueue in the ViewModel
  (existing jobs are unaffected); if the library folder is not writable, the
  queue offers a one-time SAF folder-access grant and retries the affected jobs
  without changing the configured library root.
- **Run-12 fw2/fw3 download hardening (amends the sections above):**
  - Review & edit (`DownloadsReviewEdit`) is the single pre-enqueue step for
    catalog tracks, collections and links; the YouTube form is upgraded in
    place (album artist, track number, composer, genre, destination, folder
    switches). A shared `DownloadsPickTarget`/`LibraryPickContract` opens the
    library lists in pick mode for Artists/Album artists/Genres (multi) and
    Albums (single, also filling album artist/year/genre/cover); picks join
    with the configured tag-split separator.
  - `OwnedLibrary` detects already-owned songs (normalized title + primary
    artist, both durations known within ±3 s), badges them, skips them by
    default with per-row **Download anyway**, offers a side-by-side cover
    choice when an owned song's embedded cover differs from the catalog cover
    (applies to new downloads only; library files are never modified), and
    feeds owned paths to playlist rebuilds.
  - One shared `YouTubeUrlParser` accepts every YouTube URL shape (youtu.be,
    youtube.com/www./m./music./youtube-nocookie, watch with list/start_radio,
    shorts, embed, live, v, scheme-less, shared text, bare ids incl. leading
    `_`/`-`); manifests register those VIEW hosts. Extraction calls run on a
    daemon pool behind bounded deadlines; `OkHttpDownloader` strips inherited
    app interceptors/cache, adds `callTimeout(60 s)`, and extraction retries
    once after `clearExtractionCache()` (stream cache + NewPipe player/
    throttling caches); `audioStream` always extracts fresh. YouTube jobs are
    keyed `yt-v-<videoId>`; terminal same-id jobs revive on re-enqueue.
  - Every pipeline stage is deadline-bounded (match/resolve/stream, download
    no-byte stall, encode, tags, lyrics, catalog enrich); timeouts fail the
    attempt with the existing code + `timeout` detail (retryable, terminal
    after 3 attempts). `DownloadWorker` turns host failures into a resumable
    successor; `WorkDownloadManager.recoverHostIfMissing()` heals a missing
    host, and `DownloadManager.reconcileActiveStages()` normalizes orphaned
    active stages on app start/resume. Audio downloads are size-bounded
    (`maxAudioBytes`: duration × 512 kbps × 4 headroom, extractor size × 1.5 +
    1 MiB, bitrate bound, 32 MiB floor / 512 MiB ceiling), completeness-
    verified against Content-Length/extractor size and stream duration before
    encoding, and redirects refuse https -> http downgrades; cancel/skip
    persist the terminal stage under the claim mutex so nothing truncated or
    cancelled can reach Done. `DownloadManager.presenceByKey` /
    `trackPresenceQueries` share one coarse-signal presence recompute instead
    of per-track collectors (`DownloadTrackMetadata.downloadsPresenceKey()`).
  - Failures expose UI-derived category reasons (network, no match, extraction,
    encode, storage permission, tag write) with a Copy details action (never
    stream URLs/headers); root exceptions are logged with tags
    (`YouTubeMatcher`, `WorkDownloadManager`, `DownloadWorker`, `LameMp3Transcoder`,
    `DownloadTagWriter`, `DownloadLyrics`). Draft/form snapshots persist
    through an ordered IO channel outside the ViewModel scope so cancel/back
    clears them reliably.
  - Downloaded tags follow the library conventions (TPE1/TPE2/TCOM/TCON joined
    with the configured separator, default `; `; English Deezer genres via
    `Accept-Language: en` with `Cache-Control: no-cache` album detail; composer
    from contributor roles and editable in review/YouTube form; lyrics status
    only in `TXXX:LYRICS_STATUS` under ID3v2.3, verified on read-back).
    `proguard-rules.pro` keeps the full `org.schabi.newpipe.extractor.**` tree
    plus the Rhino/NewPipe keep/dontwarn block for release builds.
- **Run-12 fw12c offline wait fix (amends the sections above):** the download
  pump gates claims, backoff wakes and idle state on the pause gate and the same
  network policy as the WorkManager constraint (`NET_CAPABILITY_INTERNET` for
  CONNECTED, Wi-Fi/Ethernet transport for Wi-Fi-only); connectivity callbacks
  wake/re-host event-driven and cancel in-flight jobs resumably without
  consuming attempts; backoff delay is read from authoritative Room rows; the
  live jobs flow carries a non-persisted `DownloadWaitReason` (`waitingReason`)
  so queue/home rows show Waiting for network/Wi-Fi, Waiting to retry (+ the
  localized reason) or Paused instead of stale Downloading. Room stays v12.
- **UI:** one nav destination (`nav_downloads`) with internal pages (home with
  link card/search entry/progress strip/Recent 10 whose tap plays, catalog
  search with Songs/Albums/Playlists tabs, album/playlist detail with
  "Download N new", choose-version sheet with candidates and a 15 s focus-free
  preview, the separate queue screen with badge/progress sections, the
  Review & edit sheet for catalog/link downloads and the editable-metadata
  YouTube form with a Browse library picker for artist/album-artist/album/
  genre). Every new catalog enqueue passes through Review & edit (shared
  collection fields plus per-track title/artists/track number, composer, cover,
  destination folder via SAF tree, independent Artist folder / Album folder
  switches, create-playlist toggle) behind the one-time notice gate; edits,
  destination and owned-skip decisions persist in the job's serialized
  metadata and survive process recreation (`downloads` draft snapshot), and
  the Review & edit/YouTube forms keep their editable state in a separate
  ordered IO snapshot file so Cancel/Back clears it reliably. Downloads lives
  in the drawer and More by default (`downloadsOnly` navigation items; the
  ribbon `downloads` entry is opt-in and promotable through the navigation
  editor, which keeps More within the six visible ribbon slots) and in
  Settings > Downloads (Wi-Fi only, fixed "2 songs at a time" row, album-folder
  default, notice reset); all entry points hide when `DownloadsFeature` is
  unavailable.

## Consequences

- Playstore compiles the shared contract with the feature completely hidden:
  no entry point, no NewPipeExtractor dependency, no LAME native library.
- Per-ABI APK growth is the stripped LAME `.so` size plus a small dex delta;
  an exact fresh-build delta still needs a parent assembly (feature workers
  do not assemble). On-device extraction and a real m4a/opus transcode remain
  parent-QA items; this ADR claims no runtime PASS for them.
- Keyless song.link retirement means Deezer-sourced tracks currently get no
  `spotifyUrl`/`youtubeMusicUrl` cross-links (Spotify-sourced resolves still
  fill `spotifyId`/`spotifyUrl` from the embed); matching then relies on
  scored YouTube Music search. Re-enabling cross-links needs an allowlisted
  song.link key wired into `SongLinkClient` only — no credential type exists
  in the shared contract.
- Spotify playlists/albums beyond the public embed's 100-track SSR rendering
  report a clear limitation instead of importing partially.
- LGPL source availability is satisfied by the vendored sources plus the
  module README provenance; no legal review of a specific distribution has
  been done (same caveat style as the FFmpeg decoder README).
- Superseded guidance: the dl-contracts wave-0 Spotify Web API / credential
  design and its "no Room change" note (both replaced above). The
  `SpotifySearchPage`/`SpotifyAlbumSummary`/`SpotifyPlaylistSummary` type
  names and `DownloadSource.Spotify` keep their names because a resolved
  Spotify link remains a valid input; only the credential-bearing catalog
  interface was removed.

## Related

- `openspec/changes/dl-contracts2/`, `dl-metadata/`, `dl-youtube/`,
  `dl-lame-encoder/`, `dl-tags-lyrics/`, `dl-pipeline/`, `dl-ui/`, `dl-wiring/`,
  `merger-pipeline12/`, `merger-ui12/`, `merger-yt12/`,
  `fixer-lame-size12/`, `fixer-lint12-encoder/`, `fixer-review12/`,
  `fixer-r8-12/`, `dl-edit-fw12/`, `dl-owned-fw12b/`, `dl-pick-fw12b/`,
  `dl-stuck-fw12/`, `artist-split-fw12b/`, `lyrics-status-fw12b/`,
  `merger-lyrics12b/`, `nav-fw12/`, `dl-fixes-fw12c/`, `fixer-offline-fw12c/`,
  `docs-sync12/`, `docs-sync-fw12c/`, `docs-offline-fw12c/`.
- `docs/FEATURES.md` section 12, `docs/CODE_MAP.md` run-12 and run-12 fw2/fw3
  sections, ADR-070, ADR-072.
