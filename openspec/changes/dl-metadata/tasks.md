# Tasks

- [x] `DeezerMusicCatalog`: search tracks/albums/playlists (offset paging),
      album/playlist fetch (all tracks paged), track detail mapping
      (contributors main-first, ISRC, positions, label via album detail,
      disc total = max disk_number, year from release_date, cover_xl)
- [x] `resolve()`: Spotify track/album via song.link (embed/Deezer fallback
      search), Spotify playlist via embed parser → per-track Deezer search,
      Deezer links (incl. short links) directly
- [x] `SongLinkClient`: ≤10 req/min throttle + persistent cache keyed by
      Deezer id; failures leave cross-link fields null (live probe: keyless
      song.link now 401s — see DOCS_DELTA evidence)
- [x] Graceful errors: Deezer quota (code 4) retry after 5 s, not-found,
      embed format-changed message
- [x] Koin binding for `MusicCatalog` in MainModule (src/main)
- [x] Compile gate green (github/playstore/fdroid), one self-review,
      DOCS_DELTA written with exact provider evidence
