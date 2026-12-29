# Tasks - fixer-translate9d

- [x] Read the saved final-retest verdict, translation log and performance review.
- [x] Replace the single-marker frame with a start/end opaque id pair per line.
- [x] Accept an adjacent pair whose leading id was relocated after the translated text.
- [x] Keep strict identity: one start + one end per line, in range, non-empty; no order/count map.
- [x] Reject text on both sides of a pair and propagate unresolved before-side mappings.
- [x] Keep bounded grouped repair with a rotated frame family per attempt and plain fallback.
- [x] Keep the 4000-character line-boundary budget including both ids and terminator.
- [x] Preserve blank lines, manual precedence, cache shape, engine contract and fdroid no-op.
- [x] Debug logs: marker/ambiguity/repair counts and total calls only, no lyric content.
- [x] Compile gates: `:app:compileGithubDebugKotlin` and `:app:compileFdroidDebugKotlin`.
- [x] Focused review of the changed file; write `DOCS_DELTA.md` and `STATUS`.
