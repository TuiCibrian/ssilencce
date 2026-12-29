# DOCS_DELTA — review-block-anchor-fw12e

Review-only worker; no maintained docs, source, resources, versions, tests or ADRs edited. Only
`openspec/changes/review-block-anchor-fw12e/*` was written.

## Required maintained-doc update from this review

None. The fixer's `openspec/changes/fixer-block-anchor-fw12e/DOCS_DELTA.md` is accurate:
`docs/FEATURES.md` already states the picked compact row stays centered under the contact point
through compaction (single-row and multi-select block drags) and the dropped row stays visible
above the floating chrome; the two fixes make the code honor that existing wording. No
`docs/MISSING_FEATURES.md`, `docs/agents/domain.md` or ADR change (no architectural decision).

Optional implementation-only `docs/CODE_MAP.md` notes (already provided by the fixer's
DOCS_DELTA, not required under the user's finish-only scope):

- `ui/screen/queue/QueueReorderDrag.kt`: `QueueDropReveal` gains optional
  `originOrder: List<Pair<Long, Int>> = emptyList()`.
- `ui/screen/queue/QueueScreen.kt`: block-dragged selected rows skip `animateItem` while
  `blockDraggingThisRow` (anchor `graphicsLayer` owns placement); drop-reveal effect reads latest
  preview/display order, content offset and bottom inset via `rememberUpdatedState`, and block
  drops wait bounded (`QUEUE_DROP_REVEAL_ORDER_WAIT_MS = 1200L`) for the asynchronously published
  order to leave the pre-drop key snapshot.

## Decisions

- Kept this re-review to the two-file source delta; no wave re-audit, no device/Gradle/emulator
  session, no internal agents.
- Retained pre-existing long bottom-edge-hold disposal limitation (dragged lazy item leaving
  composition cancels the drag with selection retained) as honestly reported by the fixer; not a
  new regression and out of this short review scope.
