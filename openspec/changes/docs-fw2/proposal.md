# docs-fw2 — final run-9 fix-wave-2 documentation sync

## Why

The five run-9 fix-wave-2 patches (`queue-switch-fw2`, `queue-drag-fw2`, `ime-sync-fw2`,
`empty-icon-fw2`, `playlist-handle-fw2`) are integrated and compile-green. Their DOCS_DELTA files
describe changed responsibilities and user-facing behavior that the main project docs do not yet
reflect.

## What Changes

- Apply the accurate `docs/CODE_MAP.md` entries/bullets for the queue swap fade, queue drag drop
  resolution, frame-synchronised IME chrome, empty-state glyph centring and playlist row handle.
- Apply the accurate `docs/FEATURES.md` queue, search-keyboard and playlist-management bullets.
- Fold in the integrated `fixer-review-fw2` corrections: AllSongs row-zero vs BelowCurrent
  ordered-prefix anchoring, saved order vs shuffled live view, epoch/null-init/synchronous
  placement guards, the real 36 dp playlist column, the dim spring, and the KDoc-only
  `PlayerViewModel` touch.
- Keep the fix-wave scope: no ADR, `AGENTS.md`, `docs/MISSING_FEATURES.md`,
  `docs/agents/domain.md` or global doc sweep; the pending ADR-082/ADR-083 amendments from the
  feature deltas stay recorded in this change's `DOCS_DELTA.md` for the ADR owner.
- No app code, Room schema, strings, version or test changes.
