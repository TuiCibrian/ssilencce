# DOCS_DELTA — fixer-block-anchor-fw12e

Worker: `fixer-block-anchor-fw12e` (fw12e focused source fixer). No maintained docs, versions,
tests, README/metadata/contributor files, translated strings, Room schema or preferences edited.
Room stays v12; no new string, preference, dependency or ADR. Source delta vs seeded tree:
`ui/screen/queue/QueueScreen.kt` and `ui/screen/queue/QueueReorderDrag.kt`.

## Contract wording: no required change

Existing `docs/FEATURES.md` Queue-screen bullet already states the picked compact row stays
visible and centered under the touch point from the first compact frame through the hold (single-row
handle and multi-select block drags) and that the dropped row is kept fully visible above the
floating chrome after the 220 ms reveal delay. The anchor fix makes block drags honor that sentence
throughout compaction; the reveal fix makes block drops honor the existing dropped-row-visible
sentence. No wording change is required. Optional implementation clarifications only if docs-sync
wants them:

- In the **Queue screen** bullet (section 5), after the sentence ending "...picked compact row
  stays visible and centered under the touch point from the first compact frame through the hold
  (single-row handle and multi-select block drags)...":
  > Block-dragged selected rows are positioned only by the anchor-compensation layer and skip the
  > per-row `animateItem` placement animation while the block drag is active, so compaction cannot
  > double-apply the item placement lag. A block drop waits (bounded) for the asynchronously
  > published queue order before scrolling the dropped block into view, so the reveal uses the
  > dropped block's new slot.

## docs/CODE_MAP.md

Update the existing queue drag entries:

- `ui/screen/queue/QueueReorderDrag.kt` — Responsibilities: `QueueDropReveal` gains optional
  `originOrder: List<Pair<Long, Int>> = emptyList()` (pre-drop displayed key order for block drops;
  reveal waits bounded for the published order to differ before resolving the dropped key's slot).
- `ui/screen/queue/QueueScreen.kt` — Responsibilities/Notes: while `blockDraggingThisRow`
  (`blockDragActive && isSelected`) the row's `animateItemModifier` is `Modifier` (selected block
  rows are positioned only by their anchor-compensation `graphicsLayer`; skipping the per-row
  placement animation prevents compaction layout deltas from being double-applied as a transient
  bounce); non-selected rows and single-row reorderable drags keep the existing placement
  animation and `animateItem` returns on drop. The drop-reveal `LaunchedEffect(dropRevealRequest)`
  reads latest preview/display order, queue content offset and bottom inset via
  `rememberUpdatedState`; block `onDragEnd` passes the pre-drop `displayQueue` key order and the
  effect waits up to `QUEUE_DROP_REVEAL_ORDER_WAIT_MS = 1200 ms` for the published order to change
  before resolving the dropped anchor's index and scrolling.

## docs/MISSING_FEATURES.md

No change: defect fixes for existing queue drag/drop behavior, not a missing Musicolet feature.

## docs/FEATURES.md

No required change (see above optional clarification). No new user-facing setting or screen.

## AGENTS.md / docs/agents/domain.md

No ADR count change. If the condensed queue area is refreshed, mention that block-dragged selected
rows skip `animateItem` during the drag because their anchor `graphicsLayer` owns their placement,
and that block-drop reveal reads the latest order with a bounded wait for the async queue move.

## Decisions (defaults chosen)

- Root-cause fix kept local to queue drag/compaction: selected block rows keep the shared anchor
  compensation layer only; all other rows keep the existing 220 ms placement animation; single-row
  drags unchanged.
- Bounded drop-reveal fix kept local to the existing reveal effect: single-row drops keep their
  preview-order path; block drops carry the pre-drop key order and wait at most 1200 ms for the
  published order to differ, then fall back to the current order if the move is a no-op or fails.
- Known measured limitation (not changed, documented in QA_REPORT): holding a block drag at the
  bottom edge long enough for autoscroll to move the anchor row's layout slot out of composition
  disposes its drag-handle pointer input and cancels the drag with selection retained; a bounded
  hold that releases while the anchor row is composed drops, reveals and commits exactly once.
