# docs-final-fw2 — final docs follow-up for residual fix-wave 2

## Why

`fixer-residual-fw2` is integrated and compile-green. Its `DOCS_DELTA.md` proposes notes for
DR-1 (duplicate-row preview invalidation), DR-2 (bounded pending-commit action gate), DR-3
(shown-queue-scoped preview/reset), PH-2 (full playlist order when Ghost hides nothing) and the
epoch-checked auto-locate guard reset. The first docs-fw2 pass and its QS-1..4 corrections are
already in the tree; only these precise responsibility changes remain.

## What Changes

- `docs/CODE_MAP.md`: replace the stale `neverEqualPolicy` duplicate-row claim with the identity-equal
  `ReorderPreview`, the shown-queue-scoped preview and its reset, the bounded pending-commit gate,
  the epoch-captured guard reset, and the playlist-detail Ghost-empty `allSongs` retention/lock.
- Append the residual summary to the existing run-9 `QueueScreen` update bullet.
- No `docs/FEATURES.md` edit: the visible contract (drag follows the finger, the order persists,
  a shown-queue switch shows the new queue, actions resolve the intended rows) is unchanged; the
  gate/identity details are implementation safeguards, not new user-facing behavior.
- No ADR, `AGENTS.md`, `docs/MISSING_FEATURES.md`, `docs/agents/domain.md` or app/source change.
