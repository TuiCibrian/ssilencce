# Tasks - fixer-translate9b

- [x] Read finding R9-F2-1 and the exact ML Kit output logged in the run9 fix-2 evidence.
- [x] Keep the numeric `[n]` framing and the 4000-character line-boundary chunk budget.
- [x] Add a sentence terminator to marked lines that do not already end a sentence, and strip it from the translated segment.
- [x] Accept a missing opening/closing square bracket, full-width/CJK square brackets, whitespace and localised digits; ignore numbers in parentheses.
- [x] Map unique marker sets by marker number; repair one adjacent repeated segment with a duplicated marker and map by order with at most one slot of drift.
- [x] Fall back to plain per-line translation only for a chunk whose marker stream is still ambiguous.
- [x] Keep blank/instrumental lines unsent; confirm manual precedence, saved JSON and fdroid `src/nomlkit` are unchanged.
- [x] Keep the debug whole-song attempt, marker-loss fallback and exact total call-count logs; add a count-only realignment log.
- [x] Compile gate: `:app:compileGithubDebugKotlin` and `:app:compileFdroidDebugKotlin`.
- [x] Self-review diff, write `DOCS_DELTA.md` and `STATUS`.
