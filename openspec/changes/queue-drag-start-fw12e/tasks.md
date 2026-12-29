# Tasks

- [x] Add compact-anchor geometry helpers in `QueueReorderDrag.kt`.
- [x] Anchor-scroll compacted rows around dragged row during drag start (single and block).
- [x] Center compact picked row under the finger (single inner compensation, block shared layer).
- [x] Fix block pointer tracking, live drop target and fresh drop resolution; fix single-row drop coordinate mapping.
- [x] Cancel/reset anchor state on drop, cancel, selection clear and queue switch.
- [x] Format touched Kotlin files and compile github/fdroid/playstore through shared gate (earlier off-device gate green; source unchanged since).
- [x] Focused self-review, DOCS_DELTA, QA_REPORT.
- [x] Device measurement (single registered case): nonactive-top single-row pickup BEFORE/AFTER numeric frame proof — **APP FAIL** (first compact frame +14 px vs pointer; picked row not rendered during hold from analysis frame 57 through cancel). Reported in QA_REPORT.md for separate fixer.
- [x] Exact original baseline restore + full raw/logical/settings verification + own fixture removal + guest sync + graceful helper stop/qemu exit + `DEVICE_RELEASED`.
- [ ] Separate fixer: compact picked row offset/disappearance during single-row pickup; remaining unexecuted modes/variants pending final queue QA / known POCO injection checks (listed in QA_REPORT.md).
