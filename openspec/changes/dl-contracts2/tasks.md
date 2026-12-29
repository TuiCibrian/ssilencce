# Tasks

- [x] Rename `data/download/SpotifyCatalog.kt` → `MusicCatalog.kt`; interface
      `SpotifyCatalog` → `MusicCatalog` with all credential members removed
- [x] Update `MusicCatalog` KDoc (public Deezer API + song.link cross-links,
      no key required; Spotify/Deezer links accepted by `resolve`)
- [x] Add `deezerId`, `deezerUrl`, `youtubeMusicUrl` (nullable, default null)
      to `DownloadTrackMetadata`; confirm `spotifyId`/`spotifyUrl` nullable;
      update its KDoc
- [x] Verify no Koin placeholder references the old interface name (wave-0
      placeholders bind matcher/transcoder/manager only) and no "credential"
      or `Spotify*` interface names remain
- [x] Compile gate green for github, playstore and fdroid debug
- [x] `DOCS_DELTA.md` written (exact doc bullets + decisions); self-review
