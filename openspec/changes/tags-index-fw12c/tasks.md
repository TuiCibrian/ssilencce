# Tasks

- [x] `CustomTagRules` (denylist, validation, normalization) + `SongExtraTags` / `ExtraTagsReader`
- [x] `ExtraTagsIndex` shared per-song index with JSON file cache, incremental refresh, bounded memory, sort search matching
- [x] Koin wiring, App startup refresh + MediaStore observer, tag-save invalidation
- [x] `Preferences` tag play-all mode keys
- [x] Search: `RealSongRepository` matches sort-name tags case/accent-insensitively (plus album/artist/basic-filter searches)
- [x] Tag model: custom tag operations in `TagEditPlan`/`BatchTagEditPlan`, `TagWriteVerifier` custom verification, `FileWriteReport`/`BatchWriteReport` custom results, `MetadataWriter` single + batch custom write/verify
- [x] Single-song tag editor: custom tags section (Compose), load existing, validate, write + verify
- [x] Batch tag editor: custom tags section (Compose), state/validation/operations, reports, undo/backup preserved
- [x] Tags section UI replacing Lyrics status (Fragment/ViewModel/Screen), nav graph, drawer/editor entry, migration, strings
- [x] Remove obsolete Lyrics status section files/registrations; keep downloads `TXXX:LYRICS_STATUS` pipeline
- [x] Compile gate all three flavors, focused self-review, DOCS_DELTA, STATUS
