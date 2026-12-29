# DOCS_DELTA - qa-queue-fw12e

Report-only final QA session. No app source, resources, build files, docs, versions, tests, metadata or
translated strings were edited. No documentation changes are needed for this QA record.

## Findings to route to a separate fixer (if accepted)

- Multi-select block drag (2 selected rows, active long queue `Music` 53 songs, top): first compact frame
  is anchored under the pointer (title center y=496 vs pointer y=496, 0.0 px), but frames 39-57 of
  `c1-block2-top.mp4` show the selected block moving downward up to +54 px (y=496 -> 504 -> 535 -> 550 ->
  526 -> 509 -> 504 -> 502 -> 501 -> 500 -> 496) during the 180 ms compaction/anchor animation while the
  finger is stationary, before settling back. Single-row drag pickups (active and shown non-active,
  top/middle/bottom, handle and 700 ms hold) stayed anchored within 0.0-1.0 px with no missing compact
  frames. Evidence: `runtime/verify/results/run12-fw12e/qa-queue-fw12e/evidence/analysis-c1-block2-top.json`,
  `sheet-c1-block2-top.png`, `c1-block2-top.mp4`.

## QA coverage limits (not documentation gaps)

- True multi-select block pickup at middle/bottom and block-drag drop/reveal were not separately verified
  (bounded attempt: one long-press selection injection did not enter selection; earlier so-called block
  captures were single-row because selection was not active). Single-row drop with bottom-edge autoscroll,
  mid-hold DB unchanged, single remove+insert commit (index 0 -> 52), and drop reveal were verified.
- Only silent Android 16 AVD `ssilencce-mcp` was used; visual feel and real-finger timing remain POCO user
  checks. A first Case 3 attempt was contaminated by slow MCP state sampling (18 s Q5 Track 01 auto-advanced
  and Next hit queue-end NextQueue chain to Long Album); reset fixtures and clean c3r rerun passed.
