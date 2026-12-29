# Proposal — rereview-fw12e

## Why

The fw12e final review (`review-fw12e`) failed on H1 (video chrome contrast across
supported layouts/styles), M1 (main-thread diagnostics file reads at startup), L1 (raw
Toast in `PlaybackDiagnosticsDialog`) and L2 (dropped crop load-failure feedback).
`fixer-review-fw12e` produced a focused 17-file source fix (plus its 4 openspec records).
This worker performs one read-only re-review of that delta only, with no source edits,
no device and no build.

## What Changes

- Inspect the exact fixer delta vs the `review-fw12e` tree
  (`15d41fab2eea5c4fab6ceb93a07f487c0855d771`; final tree `880ff218...`).
- Verify H1 for Aurora and legacy styles/Peek/orientations against the WCAG-AA
  white-frame requirement and decision 3A (no global uniform scrim).
- Verify M1 (all diagnostics reads off main, async death flag), L1 (no raw Toast in the
  diagnostics modal) and L2 (crop load failure surfaced by every routed entry point).
- Check the 17-file source delta for regressions, missed callers or scope creep and list
  each file's role.
- Write `REVIEW.md` with explicit PASS/FAIL and concrete blockers, plus
  `DOCS_DELTA.md`, `tasks.md` and `STATUS`. No source/resource/docs/build changes.
