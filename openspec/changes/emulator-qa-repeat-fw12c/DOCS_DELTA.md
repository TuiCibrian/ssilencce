# DOCS_DELTA — emulator-qa-repeat-fw12c

## Summary

QA-only fresh resume verification of the five Play again repeat cases on the supplied final
integration DebugApk (`apks.json` Tree `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`, SHA256
`36787BD4AFEF303557A33351C1465787E757AB7EE4F67BF3FCC93488C18CDE8A`). No source files, docs or
metadata were modified. Results: Case 1 PASS (with POCO visual check note), Case 2 PASS,
Case 3 PASS, Case 4 PASS, Case 5 PASS.

## Decisions / notes

- Exceptional pre-QA restoration: the interrupted prior session left stale fixtures, DB rows,
  non-baseline prefs/playback state and a fixture-derived Glance widget cache. All captured
  `baseline-*` files were restored byte-for-byte and verified by a full logical DB dump,
  queue/table rows, prefs, playback state and MediaStore rows before QA. The widget cache
  `files/datastore/playback_state_v1.json` contained fixture text and was not part of the
  captured `baseline-*` set; it was removed as a derived cache (the layout-only
  `files/datastore/appWidgetLayout-*` caches are likewise derived and were not baseline-captured).
- The old QA directory `runtime/verify/results/run12-fw12c/repeat/` was preserved untouched;
  all new evidence lives in `runtime/verify/results/run12-fw12c/repeat-resume-20261216/`.
- Case 1 centering/unclipped passed with pixel and accessibility-bounds measurements; zoom
  screenshot shows the badge ring extending slightly over the leading title glyph, so the
  screenshot/zoom is supplied for USER CHECKS ON POCO.
- Case 2 long-press modal was exercised on queue rows and Now Playing chip/overflow. An MCP
  server session-limit interruption occurred mid-run because the old helper opened a session
  per call; only the MCP server service was restarted (emulator stayed running), the new helper
  reuses one session per process, and the clean modal evidence was recaptured.
- Case 4 observed two natural ends consuming 2->1 and 1->0 with the same item restarting; after
  the counter was exhausted, normal progression resumed (QA Repeat Four, then the saved-queue
  chain jump to Long Album per baseline `repeat_queue_end=jump_to_next_queue`).
- Case 5 explicit stop was tested with the player overflow "Pause after this song" request
  (paused at end at 16073 ms, pending count unchanged). Crossfade is off in the restored
  baseline, so the manual crossfade-skip path was not exercised.
- Cleanup restored the exact baseline again and removed own fixtures/thumbnails; emulator
  stopped with `-KillEmulator`.

## docs/FEATURES.md

No change (QA verification only; behavior already documented by feature workers).

## docs/MISSING_FEATURES.md

No change.

## docs/CODE_MAP.md

No change.

## docs/agents/domain.md

No change; no ADR.

## AGENTS.md

No change.
