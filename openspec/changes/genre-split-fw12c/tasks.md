# Tasks — genre-split-fw12c

- [x] Audit existing split wiring (TagSplitPolicy/Resolver, GenreRepository, ArtistRepository,
      Auto `LibraryProvider`, SearchRepository/Smart filters, genre shuffle groups,
      GenreDetail subcategories, playback queue source names)
- [x] One-time migration making tag splitting actually default-on for upgraded installs
- [x] Single cached split-genre snapshot (`GenreSplitIndex.kt`) with deterministic synthetic
      ids, duplicates across genres, sorted per-genre songs, off-main IO build
- [x] Cache invalidation on MediaStore change (`PlaybackService` observer) and genre reload /
      detail media change / settings reload paths
- [x] Split genre name resolution for Auto/queue sources (`Repository.genreNameById` +
      `PlaybackService`) and bounded split name caches
- [x] Split-aware entity search filters for artist / album artist / composer details
- [x] Split-aware album-pick genre for downloads metadata
- [x] Compile gate green for all three flavors; focused self-review; DOCS_DELTA + STATUS
