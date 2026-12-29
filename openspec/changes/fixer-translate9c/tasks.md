# Tasks - fixer-translate9c

- [x] Read the retest verdict/log/JSON and confirm the 9b order realignment is the failure.
- [x] Replace `[n]` + order fallback with an opaque id frame chosen against source collisions.
- [x] Parse by identity only; missing/duplicate/out-of-range/empty ids are ambiguity.
- [x] Check prefix/suffix marker readings; complete readings that disagree are ambiguity.
- [x] Re-request only ambiguous originals plus a small merge window with a fresh frame.
- [x] Add generic structural checks for merged sentences and duplicated adjacent translations.
- [x] Keep bounded grouped repair and plain per-line fallback for the remaining subset only.
- [x] Count frame/terminator overhead in the 4000-character line-boundary budget.
- [x] Preserve blank lines, manual precedence, cache shape, engine contract and fdroid no-op.
- [x] Debug logs: marker counts/repair summaries/request count only, no lyric content.
- [x] Compile gates: `:app:compileGithubDebugKotlin` and `:app:compileFdroidDebugKotlin`.
- [x] Self-review the diff; write `DOCS_DELTA.md` and `STATUS`.
