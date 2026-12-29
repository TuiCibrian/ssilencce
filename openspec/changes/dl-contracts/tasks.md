# Tasks

- [x] Core download models in `core/model/download` (`DownloadTrackMetadata`,
      `DownloadCollection`/`DownloadCollectionKind`, `SpotifySearchPage`, summaries,
      `YtCandidate`/`YtMatch`/`YtUrlResolution`, `AudioStreamInfo`, `LyricsStatus` + TCON
      mapping, `DownloadStage`, `DownloadSource`, `DownloadJob`, `LibraryPresence`)
- [x] Data interfaces in `data/download` (`SpotifyCatalog`, `YouTubeMusicMatcher`,
      `Mp3Transcoder`, `DownloadTagWriter`, `DownloadLyricsResolver` + `LyricsResult`,
      `DownloadManager`, `DownloadsFeature`)
- [x] Flavor source sets `src/downloads/java` (github, fdroid) and
      `src/nodownloads/java` (playstore) in `app/build.gradle.kts`
- [x] `downloadsKoinModule()` placeholders in both flavor source sets; single wiring in
      `MainModule.kt`
- [x] Empty `ui/screen/download/` package marker
- [x] Compile gate green for github, playstore and fdroid debug
- [x] `DOCS_DELTA.md` written; no logic, strings, preferences or schema changes
