# dl-contracts

## Why

Run 12 (in-app downloads) needs one shared contract every other brief codes against: the
download models, the data-layer interfaces, and the flavor isolation that keeps the feature
out of the `playstore` build. Wave 0 creates that contract only, with no pipeline logic.

## What Changes

- Add the `com.ssilencce.core.model.download` models (track metadata, collections, search
  page/summaries, YouTube candidates/streams, lyrics status with its TCON mapping, job
  stage/source/job and library presence).
- Add the `com.ssilencce.data.download` interfaces (`SpotifyCatalog`,
  `YouTubeMusicMatcher`, `Mp3Transcoder`, `DownloadTagWriter`, `DownloadLyricsResolver`,
  `DownloadManager`, `DownloadsFeature`) in `src/main`.
- Add the `src/downloads/java` (github + fdroid) and `src/nodownloads/java` (playstore)
  flavor source sets in `app/build.gradle.kts`, each exposing `downloadsKoinModule()`
  with placeholder/no-op bindings, wired once in `MainModule.kt`.
- Add the empty `ui/screen/download/` package marker. No behavior changes.
