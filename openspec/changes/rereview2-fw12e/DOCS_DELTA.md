# DOCS_DELTA — rereview2-fw12e

Review-only worker: no source, resource, maintained-docs, build, schema, version or test
files were modified. This record adds no doc edits of its own.

## Maintained docs

- No change from this re-review. `fixer-h1-legacy-fw12e/DOCS_DELTA.md` is the pending docs
  input for the fixer delta: its `docs/CODE_MAP.md` bullet for
  `ui/screen/player/video/SongVideoBackgroundHost.kt` describes the layout-listener
  control-block measurement, the anchored 40 dp fade + 0.88→0.94 bottom band, the fixed
  ramp fallback, and the unchanged compact Peek/top strip/side band/Aurora paths.

## docs/FEATURES.md / docs/MISSING_FEATURES.md / docs/agents/domain.md / AGENTS.md

- No change from this review worker. The docs-playback-fw12e updates present in the
  seeded tree are inherited from that worker, not part of the fixer-h1-legacy delta.
  No new ADR is required (the anchored band follows decision 3A and ADR-080/ADR-087).

## Decisions

- Read-only review role: reported the closure of the remaining H1 blocker in `REVIEW.md`
  with VERDICT **PASS**; no source edits, no device, no build, no subagents.
- Landscape side-column legacy styles (Default, Plain, Gradient, M3, Expressive with
  `w > h`) intentionally keep the right-side band and fixed bottom ramp rather than the
  anchored bottom band: their controls container starts at the top of the root, so
  anchoring the bottom band to it would create a full-screen 0.88 scrim and violate 3A;
  all their controls already sit in the side band at ≥0.90 alpha.
- `STATUS` is `DONE rereview2-fw12e` per the read-only re-review brief.
