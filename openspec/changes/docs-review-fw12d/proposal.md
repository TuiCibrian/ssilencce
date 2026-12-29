# Proposal — docs-review-fw12d

## Why

`review-fw12d` failed the fw12d integration on two safety/accessibility blockers (B1 active
queue binding staleness, B2 unbounded full-source GIF decode, B3 inaccessible crop editor
gestures) and reported six actionable findings (F1–F6). Three focused fixers
(`fixer-queue-review-fw12d`, `fixer-art-cover-fw12d`, `fixer-video-review-fw12d`) are now
integrated and compile green in source, but the maintained docs still describe the pre-fix
behavior and do not record the source-only closure or the remaining final-QA limits.

## What Changes

- Reconcile only the changed behavior in `docs/CODE_MAP.md`, `docs/FEATURES.md`, `AGENTS.md`
  and the existing ADR-080/ADR-082/ADR-087 (no new ADR; no architectural decision changed):
  - preference-only active-queue rebinding and `openShuffle` failure cleanup (B1) without
    changing playback order;
  - Ghost-enabled/folder generation in explicit cover keys and CoverProvider disk cache (F1);
  - cancelled/failed partial artist-image restore invalidation (F2) and identical
    filename/display normalization (F5);
  - bounded full-source GIF preflight/rejection budgets (B2) with actual values and API paths,
    no downsampling/degrade;
  - accessible crop-editor controls/state (B3) and application-lifetime Done persistence (F3);
  - symmetric 512 KiB config write/read/restore/backup budget and failure behavior (F4);
  - lock-free config snapshot, IO loaded helpers and first-load `revision` publication (F6).
- Keep the historical `review-fw12d` FAIL report and fixer artifacts unchanged. Record source
  closure and remaining final-QA limits in this change's `DOCS_DELTA.md`.
- No source, resource, version, README, metadata, locale, test or history edits; no device or
  emulator use.
