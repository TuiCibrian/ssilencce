# Tasks

- [x] Add `TagSplitField`, `TagSplitSeparator`, `TagSplitSettings` and `TagSplitPolicy`
      (splitting, cache, synthetic ids) under `core/model`.
- [x] Add `TagSplitResolver` song helpers in the repository layer.
- [x] Add preference keys/properties (`tagSplitSettings`, custom separators) to `Preferences`.
- [x] Add strings and separator arrays; insert next to the album-merge strings.
- [x] Add the Multi-value tags settings category (toggles, separators, custom list).
- [x] Add the Compose custom-separator dialog and wire it in the settings fragment.
- [x] Make `RealArtistRepository` split artists, album artists and composers (lists + details).
- [x] Make `RealGenreRepository` split genres (list, detail, search, song lookup) and cache
      resolved split-genre song lists for covers.
- [x] Make the album composer filter split-aware.
- [x] Route "go to artist" from songs/albums to the first split artist.
- [x] Reload the library when split settings change.
- [x] Compile gate green.
- [x] Write `DOCS_DELTA.md` and `STATUS`.
