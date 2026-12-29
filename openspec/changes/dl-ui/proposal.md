# dl-ui — Downloads Compose screens (run 12)

Why: run 12 adds in-app downloads (Deezer + song.link metadata, YouTube Music audio). This brief is the
user interface: six Aurora Compose screens per the user canvas, plus Settings › Downloads, the one-time
responsibility notice, navigation entries, and the Spotify/Deezer share intent.

What changes:
- New Compose UI in `ui/screen/download/` (home, search, album/playlist detail, queue, choose-version
  sheet, from-YouTube form) coding only against the revision-2 shared contract (`MusicCatalog`,
  `DownloadManager`, `YouTubeMusicMatcher`, `DownloadsFeature`); no credential code anywhere.
- New `DownloadsViewModel` registered in `MainModule.kt`; `MusicCatalog` is resolved lazily (null-safe)
  until the catalog worker binds it.
- New preferences: `downloads_wifi_only` (default on) and `downloads_notice_shown`.
- New strings in `values/strings.xml` only; new Settings › Downloads preference screen (hidden when the
  feature is unavailable); navigation-catalog entries in ribbon/More/drawer (hidden when unavailable).
- Share/View intent alias for open.spotify.com and Deezer links in github/fdroid manifests only
  (new `src/downloads/AndroidManifest.xml` wired via `manifest.srcFiles`); playstore unchanged.
