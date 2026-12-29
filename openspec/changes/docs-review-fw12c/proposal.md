# docs-review-fw12c — Run 12 fw12c docs follow-up after fixer-review-fw12c

## Why

`fixer-review-fw12c` corrected six review findings but its precise
`DOCS_DELTA.md` updates were not yet applied to the maintained docs, leaving
`docs/CODE_MAP.md` describing the old `TagsViewModel` library load,
timeline-based Play next, shown-queue index mapping, orphaned active download
stages, and tag-write verification/rollback behavior.

## What Changes

- Apply the `fixer-review-fw12c` delta to `docs/CODE_MAP.md` per-file entries
  and stale run-12 summary bullets: `ExtraTagsIndex.refreshWithSongs()`/
  `RefreshResult`, off-main Tags grouping, shuffle-aware Play next, shown-queue
  stored index mapping, orphaned download stage reconciliation, and
  `FileWriteReport.bytesChanged`/`WriteResult.touched`/failed-verify
  auto-rollback with index refresh.
- Add the brief failed-read-back auto-restore/index-refresh note to
  `docs/FEATURES.md` and concise condensed-map updates to `AGENTS.md`.
- No source, ADR, schema, version, metadata, README, contributor or
  `docs/MISSING_FEATURES.md` changes.
