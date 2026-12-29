# Tasks — fixer-translate9

- [x] Read the R9-R4-2 evidence and the existing `WholeSongLyricsTranslator` / ML Kit engine.
- [x] Replace newline-joined batching with numbered per-line markers and index-based splitting.
- [x] Budget the 4000-character chunk on the marked request (marker overhead included).
- [x] Tolerate whitespace, extra/full-width/CJK/curly brackets and localised digits around markers.
- [x] Fall back to plain per-line translation only for the chunk whose markers are lost; remove the per-line context round trip.
- [x] Keep blank/instrumental lines blank and unsent; keep one output per input line.
- [x] Log the whole-song attempt, fallback and total ML Kit call count in debug builds.
- [x] Confirm manual precedence, saved JSON shape and fdroid `src/nomlkit` are unchanged.
- [x] Host probe: 40 lines, 439 chars → 1 call with markers (newlines collapsed, spacing/full-width variants) and exact alignment; marker loss → 41 calls, no context.
- [x] Compile gate passes for `github` and `fdroid`.
- [x] Self-review diff, write `DOCS_DELTA.md` and `STATUS`.
