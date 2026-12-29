# Documentation delta for docs-fw3

Already applied by this worker (tiny sync). Do not copy this file into the docs.
Source of truth: `openspec/changes/queue-switch-artifact-fw3/DOCS_DELTA.md`
(root cause and full fix rationale stay there, not in user-facing docs).

## Applied

- `docs/CODE_MAP.md` — `ui/screen/queue/QueueScreen.kt` Responsibilities: the
  top reset is now described as a guarded pre-layout `requestScrollToItem(0)`
  in `SideEffect` (before the new queue's first measure, so no beyond-the-end
  scroll-back delta reaches the overscroll effect), with the platform
  overscroll effect passed through `withoutVisualEffect()` while
  `queueSwapAnimating` (covering browsed-queue activation whose identity does
  not change).
- `docs/FEATURES.md` — Queue screen bullet: switching queues never shows the
  platform stretch/glow arc; your own overscroll outside a switch still works.
  Concise visible-behavior wording only.

## Deliberately not applied (out of this brief's scope)

- `AGENTS.md` Repository Code Map queue bullet — skipped per brief
  ("Edit ONLY the relevant CODE_MAP/FEATURES lines"; no AGENTS sweep).
- ADR-082 amendment — skipped per brief (no ADR changes); the fw3 change
  metadata already records the root cause.
- `docs/MISSING_FEATURES.md` — no change (per fw3 delta).

## Decisions

- FEATURES wording simplified from the fw3 suggested sentence to visible
  behavior, per the docs-fw3 brief; CODE_MAP keeps the mechanism names.
- Verified against current `QueueScreen.kt` before editing
  (`SideEffect` + `requestScrollToItem(0)`; `withoutVisualEffect()` while
  `queueSwapAnimating`).
