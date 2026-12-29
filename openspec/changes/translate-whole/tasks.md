# Tasks — translate-whole

- [x] Read the current ML Kit engine, interface and `LyricsViewModel` caller; confirm the per-line loop is the only translation call site.
- [x] Add `WholeSongLyricsTranslator` (mlkit source set): join non-blank lines, pack into per-request chunks on line boundaries, split results, map back to original indices.
- [x] Fall back to per-line translation with previous/next non-blank context when a chunk's line count does not match; keep exactly one result per original line.
- [x] Keep blank lines unchanged and preserve the returned list size for every input.
- [x] Switch `MlKitLyricsTranslationEngine.translate` to the whole-song translator and log the call count in debug builds.
- [x] Document the alignment guarantee on the `LyricsTranslationEngine.translate` contract.
- [x] Confirm `src/nomlkit` (fdroid) needs no change.
- [x] Compile gate passes (`:app:compileGithubDebugKotlin`).
- [x] Self-review diff, write `DOCS_DELTA.md` and `STATUS`.
