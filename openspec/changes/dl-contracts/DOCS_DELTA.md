# DOCS_DELTA — dl-contracts (run 12, wave 0)

Contract-only wave: models + interfaces + flavor source sets + Koin wiring. No logic,
no strings, no preferences, no Room change, no user-visible behavior change.

## Contract decisions (downstream workers code against these)

### Models (`com.ssilencce.core.model.download`, `app/src/main/java/com/ssilencce/core/model/download/`)

- `DownloadTrackMetadata(spotifyId, title, artists, albumArtist, album, trackNumber,
  trackTotal, discNumber, discTotal, year, coverUrl, label, spotifyUrl, isrc,
  durationMs)` — field order as in the shared header. Optional source fields are
  nullable (`spotifyId`/`spotifyUrl` are null for YouTube-sourced tracks);
  `durationMs: Long = 0`. Data classes are `@Serializable` so jobs can be persisted.
- `DownloadCollectionKind {Track, Album, Playlist}` and
  `DownloadCollection(kind, id, name, subtitle, coverUrl, spotifyUrl, tracks)`.
- `SpotifySearchPage<T>(items, offset, total)` plus computed `hasMore`.
- `SpotifyAlbumSummary(id, name, artists, coverUrl, spotifyUrl, totalTracks, releaseYear)`;
  `SpotifyPlaylistSummary(id, name, owner, coverUrl, spotifyUrl, trackCount)` (fields
  inferred for search rows; header named only the types).
- `YtCandidate(videoId, url, title, channel, durationMs, isSong, score, thumbnailUrl)`;
  `score` is a Float confidence; `YtMatch(best, candidates, confident)`.
- `YtUrlResolution(candidate, suggestedMetadata)` — added model backing
  `YouTubeMusicMatcher.resolveUrl` ("candidate + suggested metadata").
- `AudioStreamInfo(url, mimeType, bitrate, contentLength, headers)`; `contentLength`
  nullable (unknown), `headers` defaults to empty.
- `LyricsStatus.tconValue` mapping: `Synced`/`Instrumental` → `""`,
  `Unsynced`/`None` → `"No sincronizado"`, `ToFix` → `"Letra a corregir"`,
  `Error` → `""` (app-side only, no TCON marker; header left Error unspecified).
- `DownloadStage` (12 values as header), `DownloadSource {Spotify, YouTubeUrl}`,
  `DownloadJob(id, metadata, source, ytUrl, stage, progress, error, outputPath,
  lyricsStatus, collectionId, createPlaylist, createdAt)` with defaults
  (`stage = Queued`, `progress = 0f`); `LibraryPresence {Missing, Present, Queued}`.

### Interfaces (`com.ssilencce.data.download`, `app/src/main/java/com/ssilencce/data/download/`)

- `SpotifyCatalog`: `hasCredentials` is a synchronous `val` (cheap prefs read);
  `setCredentials(clientId, clientSecret)`, `clearCredentials()`,
  `testCredentials(): Boolean`, `searchTracks/searchAlbums/searchPlaylists(query,
  offset)`, `resolve(url)`, `album(id)`, `playlist(id)` are all `suspend`.
- `YouTubeMusicMatcher`: `match(metadata): YtMatch`; `resolveUrl(url):
  YtUrlResolution?` (null = cannot resolve); `audioStream(videoId)` /
  `previewStream(videoId): AudioStreamInfo?` (null = unavailable).
- `Mp3Transcoder.transcode(input: File, output: File, onProgress: (Float) -> Unit):
  Boolean` (`false` = failed, no output produced).
- `DownloadTagWriter.write(mp3, metadata, ytUrl, coverJpeg, lyricsStatus)` throws on
  failure; `verify(mp3, metadata): Boolean` re-reads and compares.
- `LyricsResult(lrcText, status)` lives in `data/download/DownloadLyricsResolver.kt`.
  For `Instrumental`, `lrcText` is `"[au: instrumental]"`. `embed(mp3, lrcFile,
  lrcText): Boolean` includes read-back verification (`false` = verification failed).
- `DownloadManager`: `jobs`/`recent` are `Flow<List<DownloadJob>>` properties;
  `enqueue(collection, createPlaylist)`, `enqueueTrack(metadata)`,
  `enqueueYouTube(url, metadata)`, `choose(jobId, candidate)`, `chooseUrl(jobId, url)`,
  `skip(jobId)`, `cancel(jobId)`, `retry(jobId)`, `retryFailed()`, `clearDone()`,
  `pauseAll()`, `resumeAll()` are `suspend`; `presence(metadata): Flow<LibraryPresence>`.
- `DownloadsFeature.isAvailable` is a `val` (same pattern as cast/translation).

### Flavor wiring

- `app/build.gradle.kts`: `github` + `fdroid` add `src/downloads/java`; `playstore`
  adds `src/nodownloads/java`.
- Each source set has one `com.ssilencce.data.download.downloadsKoinModule()`:
  - `src/downloads/java` binds `DownloadsFeature = true` plus private placeholder
    matcher/transcoder/manager objects (empty match, null streams, transcoder
    `false`, empty job flows, `presence = Missing`). The pipeline worker replaces
    these bindings with the real NewPipe/LAME/pipeline implementations.
  - `src/nodownloads/java` binds `DownloadsFeature = false` plus no-op equivalents,
    so playstore injection stays safe while UI entry points hide.
- Single wiring in `MainModule.kt`: `downloadsKoinModule()` appended to `appModules`.
- `SpotifyCatalog`, `DownloadTagWriter` and `DownloadLyricsResolver` are intentionally
  unbound in wave 0 (interfaces only, in `src/main`); their implementation workers wire
  the bindings.
- `ui/screen/download/DownloadPackage.kt` is a package-only marker so the empty
  package survives patch extraction.

## Verification

Green via `.orchestra/build-gate.ps1` (protocol forbids worker assemble/lint runs; the
brief's per-flavor assemble gate is represented by the Kotlin compile tasks):
`:app:compileGithubDebugKotlin`, `:app:compilePlaystoreDebugKotlin`,
`:app:compileFdroidDebugKotlin` — all `BUILD SUCCESSFUL` (pre-existing deprecation
warnings only, none from new files).

## Docs bullets for docs-sync

### `docs/CODE_MAP.md` — add entries

- `core/model/download/DownloadTrackMetadata.kt` — Download track metadata shared by
  the run-12 downloads contract (Spotify-sourced or YouTube-suggested); nullable
  optional fields; `@Serializable` for persisted jobs.
- `core/model/download/DownloadCollection.kt` — `DownloadCollectionKind`,
  `DownloadCollection`, `SpotifySearchPage<T>`, `SpotifyAlbumSummary`,
  `SpotifyPlaylistSummary` for Spotify search/resolve results.
- `core/model/download/YtModels.kt` — `YtCandidate`, `YtMatch`, `YtUrlResolution`,
  `AudioStreamInfo` for YouTube Music matching and stream resolution.
- `core/model/download/LyricsStatus.kt` — lyrics status enum with verbatim `TCON`
  marker mapping (guide §5).
- `core/model/download/DownloadJob.kt` — `DownloadStage`, `DownloadSource`,
  `DownloadJob`, `LibraryPresence` persisted queue state.
- `data/download/SpotifyCatalog.kt` — Spotify Web API catalog interface
  (client-credentials, search/resolve/album/playlist).
- `data/download/YouTubeMusicMatcher.kt` — YouTube Music match/resolve/stream
  interface (github/fdroid implementations in `src/downloads`).
- `data/download/Mp3Transcoder.kt` — MP3 128 kbps CBR transcoding interface
  (LAME module behind it in `src/downloads`).
- `data/download/DownloadTagWriter.kt` — spotDL-style ID3v2.3 tag write/verify
  interface.
- `data/download/DownloadLyricsResolver.kt` — `LyricsResult` + lyrics resolve/embed
  interface (LRCLIB/NetEase, USLT/SYLT verification).
- `data/download/DownloadManager.kt` — download queue/pipeline interface (jobs/recent
  flows, enqueue/choose/skip/cancel/retry/pause/resume, presence).
- `data/download/DownloadsFeature.kt` — feature-availability flag; false on playstore.
- `app/src/downloads/java/com/ssilencce/data/download/DownloadsKoinModule.kt` —
  github/fdroid `downloadsKoinModule()` (wave-0 placeholders, replaced by pipeline
  implementations).
- `app/src/nodownloads/java/com/ssilencce/data/download/DownloadsKoinModule.kt` —
  playstore no-op `downloadsKoinModule()` (`DownloadsFeature` unavailable).
- `ui/screen/download/DownloadPackage.kt` — package marker for the Downloads screens.

### `AGENTS.md` — Repository Code Map additions

- Under `core/`: add `download/` model package mention (track metadata, collections,
  YouTube candidates, lyrics status/TCON, job/stage/source/presence).
- Under `data/`: add `data/download/` interfaces (`SpotifyCatalog`,
  `YouTubeMusicMatcher`, `Mp3Transcoder`, `DownloadTagWriter`,
  `DownloadLyricsResolver`, `DownloadManager`, `DownloadsFeature`).
- Under Root & Build Configuration / flavor notes: `src/downloads/java` (github +
  fdroid) and `src/nodownloads/java` (playstore) source sets for the run-12 downloads
  feature; `downloadsKoinModule()` wired once in `MainModule.kt`.
- Under `ui/screen/`: `download/` package (Compose screens land in later run-12 waves).

### `docs/FEATURES.md` / `docs/MISSING_FEATURES.md`

- No change in wave 0 (contract only, no user-facing feature yet). Add the downloads
  feature bullets when the UI/pipeline waves land; do not remove any missing-feature
  bullet yet.

### ADR (docs-sync assigns the next free number)

Suggested text — Status: Accepted. Context: run 12 adds in-app downloads whose audio
source (YouTube via NewPipeExtractor) and MP3 encoder (LAME) must never reach the
`playstore` flavor, while Spotify metadata, tagging, lyrics and UI are shared.
Decision: shared models/interfaces/Compose UI live in `src/main`
(`core/model/download`, `data/download`); flavor-only implementations live in custom
source sets `src/downloads/java` (github + fdroid) and `src/nodownloads/java`
(playstore no-ops with `DownloadsFeature.isAvailable = false`), wired through one
`downloadsKoinModule()` in `MainModule.kt`. Consequences: playstore compiles the
contract with the feature hidden; later waves replace placeholder bindings in
`src/downloads` without touching other flavors; no Room schema change (job state is
persisted by the manager in Preferences/JSON files).
