# review-fw12f — focused FW12f review

## Why

Both fw12f features (shared crop decode/grant fix and Now Playing video auto-hide/lyrics
restyle) and their docs are integrated, and a single short review-only role is required before
the wave can be accepted. The review checks the incremental wave delta against baseline tree
`71e96c681b9aaf018f0b67edbae105a8e56e43c2` only.

## What Changes

- Review-only: no source, resource, build or maintained-doc edits, no builds, no device use,
  no internal agents.
- Read-only verification of the crop decode/grant/lifecycle safety, the Now Playing
  auto-hide/lyrics/navigation/legacy behavior, build evidence, evidence hashes/restoration and
  the no-broad-changes constraints.
- Findings recorded in `REVIEW.md` (HIGH_COUNT and VERDICT), evidence checks in `QA_REPORT.md`,
  no maintained-doc delta in `DOCS_DELTA.md`.
