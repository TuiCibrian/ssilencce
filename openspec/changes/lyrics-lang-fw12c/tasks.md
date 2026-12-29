# Tasks

- [x] Store per-song selected translation language in `LyricsTranslationStore` (JSON by song id,
      backup/restore with translations)
- [x] Use per-song effective language in `LyricsViewModel` (manual save, auto translation, display),
      falling back to the global target only when the song has no choice
- [x] Add favorite translation languages preference and picker star toggles/pinned section
- [x] Add Settings > Lyrics "Favorite translation languages" management sheet (add/remove/reorder)
- [x] Add English strings next to related translation strings
- [x] Verify all three flavors compile via the shared build gate
- [x] Write DOCS_DELTA.md and STATUS
