# review-fw12e - final fw12e review

## Why

Run 12 fw12e added durable queue persistence, single-song list activation, queue drag
anchoring, compact video lyrics/light video chrome, current-library profile artist
attribution/images, the shared image crop editor (plus its image-card gallery entry fixer),
window-anchored feedback, and playback interruption diagnostics/resilience. This change records
the final review-only pass on the integrated delta against baseline tree
`5e589e39bcf419a38132f15f02a5143969e9599b`.

## What Changes

- Review-only: no source, resource, build, preference, string or maintained-doc edits.
- `REVIEW.md` records the PASS/FAIL verdict, concrete findings with reproduction and minimal
  fixes, and the per-area checks (queue persistence, single-song activation, drag, video
  readability/lyrics/timer/accessibility/reduce-motion, profile artist attribution/images,
  crop entry coverage and URI/memory/saved-state behavior, feedback placement, flavor
  isolation/Koin/build evidence).
- `DOCS_DELTA.md` records that this review requests no maintained-doc edits of its own.
