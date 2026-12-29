# Tasks — song-video-fw12c

- [x] Root-cause and fix `SongVideoView` TextureView center-crop transform (no shrink/offset).
- [x] Match in-cover clip shape to the cover's actual Shapeable shape and update on layout.
- [x] Add `SongVideoDisplayMode` enum + preference (`song_video_display_mode`, default InCover).
- [x] Add Settings › Appearance › Song videos list preference (`In cover` / `Fullscreen background`).
- [x] Add Now Playing overflow quick toggle (Aurora Compose menu + legacy menu + menu title sync).
- [x] Implement fullscreen background host behind Aurora and legacy players with readable scrims
      and hidden cover, preserving layout bounds and run-8 lifecycle rules.
- [x] Keep Aurora Compose backdrop transparent in fullscreen background mode; hide cover pager.
- [x] Sync clips within ±3 s of song duration (seek, pause/resume, resync on resume/screen-on,
      never sync GIFs).
- [x] Compile gate for github, fdroid and playstore debug Kotlin targets.
- [x] Write DOCS_DELTA.md and STATUS.
