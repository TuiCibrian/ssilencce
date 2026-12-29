# Fixer: multi-select block drag anchor bounce during compaction (fw12e)

## Why

Final QA `qa-queue-fw12e` Case 1 (true multi-select block drag, active `Music`, `2 selected`, picked
`Sub Two B` handle (50,482), pointer moved +14 px to y496 and held) showed a first compact frame
anchored at 0.0 px, then a genuine downward bounce of up to +54 px while the finger was stationary
(y 496 -> 504 -> 535 -> 550 -> 526 -> 509 -> 504 -> 502 -> 501 -> 500 -> 496 over the 180 ms
compaction), before settling back under the finger. Single-row pickups (active and shown non-active,
top/middle/bottom, handle and long-press) measured 0.0-1.0 px with no missing frames. All data
restoration, sync and graceful shutdown requirements passed.

## Root cause 1 (the reported bounce)

`QueueScreen` gives block-dragged selected rows an explicit `graphicsLayer` translation that reads
`listState.layoutInfo` at draw time and cancels the anchor row's layout offset change
(`blockDragAnchorInitialTop - anchorTop`), pinning the grabbed row to its pre-compaction viewport
slot. During a block drag `queueRowsAnimatePlacement` is also true (it includes `blockDragActive`),
so every row, including those selected rows, receives `Modifier.animateItem(placementSpec =
tween(220))`. Compose's lazy item animator turns any placement-offset change into a `placementDelta`
lag animation. During the compaction/anchor-scroll handoff the anchor row's layout offset changes
between frames; the graphicsLayer cancels that change against the target layout while `animateItem`
adds its own lagging offset on top, double-compensating and drawing the selected block up to ~54 px
away (then the interrupted-tween spring decays back). Single-row dragged items did not bounce because
the reorderable library's dragging branch replaces `animateItem` with its own translation layer for
the grabbed item only.

## Root cause 2 (block-drop reveal, found in the blocked true-block variant measurement)

While measuring the blocked true-block drop/reveal/autoscroll group, a short bottom-edge hold +
release on a rendered compact row committed exactly once, but the dropped block stayed off-screen:
the reveal `LaunchedEffect(dropRevealRequest)` had captured the pre-drop `displayQueue` and
`queueContentOffset` from the drop composition. A block drag has no `reorderingQueue` preview, so
while the player/Room move is published asynchronously (+220 ms later) the effect resolved the
anchor key in the old order (index 0) and scrolled to item 1 (the new row 0) instead of the dropped
block's new slot. Single-row drops worked because their preview order was available immediately.

## What Changes

- `app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt`:
  - Do not attach the `animateItem` placement modifier to a row while `blockDraggingThisRow` is true
    (`blockDragActive && isSelected`). Selected block rows are positioned solely by their existing
    anchor-compensation `graphicsLayer`, so the grabbed row's visual top is exactly
    `anchorInitialTop + blockDragGrabExtraPx + blockDragDelta.y` on every frame of the compaction,
    independent of layout/animation phase. Non-selected rows keep their existing placement animation,
    single-row reorderable drags are untouched, and `animateItem` returns for all rows on drop (with
    `holdQueueRowAnimation()`/commit/reveal preserved).
  - Fix the blocked block-drop reveal: the reveal effect reads the latest preview/display order,
    queue content offset and bottom inset via `rememberUpdatedState`, and for block drops
    (`QueueDropReveal.originOrder`) waits a bounded 1200 ms for the published order to leave the
    pre-drop key snapshot before resolving the dropped anchor's new index and scrolling to it.
    Single-row reveal (preview order) is unchanged; no-op/failed moves fall back after the bound.
- `app/src/main/java/com/ssilencce/ui/screen/queue/QueueReorderDrag.kt`: `QueueDropReveal` carries the
  optional `originOrder` snapshot (default empty) with KDoc.
- No preferences, strings, Room schema, versions, tests, dependencies or maintained docs edits.
