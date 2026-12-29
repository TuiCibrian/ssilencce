# docs-sync-fw12e - Run 12 fw12e final documentation pass

## Why

Run 12 fix wave 5 integrated seven source briefs plus their fixers after the fw12d docs pass:
durable coalesced queue persistence (`queue-persist-fw12e`), single-song tap activation
(`play-from-list-fw12e`), compact drag pickup geometry (`queue-drag-start-fw12e` +
`fixer-drag-fw12e1`), light/compact video lyrics (`np-video-lyrics-fw12e`), current-library
profile artist attribution and artist images (`profile-artists-fw12e`), the shared image
crop/adjust editor and entry points (`image-crop-fw12e` + `fixer-crop-entry-fw12e`) and
window-anchored feedback placement (`feedback-placement-fw12e` via `merger-feedback-fw12e`).
The maintained docs still describe the pre-fw12e persistence, tap, drag, video-lyrics, profile,
crop-picker and feedback behavior.

## What Changes

- Apply the reconciled fw12e behavior/architecture deltas to `docs/CODE_MAP.md` (new per-file
  entries, updated existing entries, stale-claim corrections), `docs/FEATURES.md`, `AGENTS.md`
  and `docs/agents/domain.md`.
- Add `docs/architecture/ADR-088-durable-coalesced-queue-persistence.md`; amend ADR-012,
  ADR-038, ADR-045, ADR-046 (persistence), ADR-076 and ADR-082 (row-tap activation), ADR-080 and
  ADR-087 (light video lyrics UI) and ADR-084 (anchored feedback placement); clarify ADR-077
  (current-library profile attribution).
- Record the applied changes, source-review corrections and verification in
  `openspec/changes/docs-sync-fw12e/DOCS_DELTA.md`.
- No source, resource, configuration, version, README, metadata, contributor, locale or test
  edits; Room stays v12.
