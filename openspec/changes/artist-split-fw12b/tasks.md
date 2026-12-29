# Tasks — artist-split-fw12b

- [x] Audit existing split wiring (TagSplitPolicy/Resolver, Artist/Genre
  repositories, NavigationExt, Auto/LibraryProvider, Home suggestions, search)
- [x] Default-on: `Preferences.tagSplitSettings` treats absent field keys as
  enabled; settings XML switches default true; semicolon stays the default
  separator; explicit choices preserved
- [x] `TagSplitPolicy`: display-join (`, `) and write-join (configured
  separator, default `; `) helpers
- [x] Split-aware play statistics: `SmartRepository` expands period
  (PlayEventDao) and all-time (PlayCountDao) artist counts in Kotlin on IO,
  resolving split artists; distinct-artist count and discoveries expanded in
  `ListeningInsightsStore`
- [x] `PlayEventDao`: raw artist-name/first-play queries for Kotlin expansion
- [x] `ProfileStatistics`: settings-aware ranked artists/genres/albums
  (covers, genre credits, display label)
- [x] Display: `String.displayArtistName()` joins split values with `, `;
  `Song.toMediaItem` artist/album-artist metadata (notifications, Auto, Cast)
  display-joined; widget current artist display-joined
- [x] Downloads: `Id3DownloadTagWriter` joins artists with the configured
  separator (write + verify)
- [x] Compile gate (`build-gate.ps1`) green; one focused diff self-review
- [x] `DOCS_DELTA.md` + `STATUS`
