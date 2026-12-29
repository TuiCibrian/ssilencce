# DOCS_DELTA — queue-block-drag-r13

Worker: `queue-block-drag-r13` (RUN 13 small fix). No maintained docs, versions, tests, README,
metadata, contributor files, translated strings, Room schema or preferences were edited. Room stays
v12. Source delta vs seeded tree: `ui/screen/queue/QueueScreen.kt`,
`ui/screen/queue/QueueReorderDrag.kt` and new `ui/screen/queue/QueueBlockDragOverlay.kt`.

## Root causes

1. **Per-row pointer input was disposed with the grabbed row.** The multi-select block drag used a
   `Modifier.pointerInput(song.key, displayQueue, selectedKeys)` attached to each selected row's
   drag handle. Holding a block drag at the bottom (or top) edge auto-scrolls the `LazyColumn`,
   which moves the grabbed anchor row's layout slot out of the viewport; the lazy list then disposes
   that row, cancelling the pointer input coroutine and calling `onDragCancel`. The drag ended with
   the selection still active. (The same detector also restarted if `displayQueue`/`selectedKeys`
   changed during the gesture.)
2. **In-list translated rows disappeared once disposed.** Selected rows were drawn only inside the
   lazy list through a `graphicsLayer` `translationY` while their layout slots kept scrolling; when
   their slots left composition the dragged block vanished even though the gesture state remained.
3. **Anchor compensation kept a stale fallback path** (`blockDragLayoutCompensationPx`) whose only
   purpose was the disposed-anchor case.

## Fix

- Hoist the block-drag detector to a stable `pointerInput(Unit)` on the queue `LazyColumn`
  (`QueueScreen.kt`). It hit-tests pointer-down against a non-composing window-coordinate handle
  bounds map (`HashMap<Pair<Long, Int>, Rect>`, updated by `onGloballyPositioned` on each handle,
  removed in a `DisposableEffect(song.key)` when a row leaves composition). The gesture consumes
  movement past touch slop and runs until pointer release, a consumed/cancelled pointer, or node
  disposal; it never depends on the selected row staying composed. Callbacks are read through
  `rememberUpdatedState(QueueBlockDragHost(...))`.
- Render the dragged selected block in a new floating `QueueBlockDragOverlay` composable above the
  list, positioned from `blockDragAnchorVisualTopPx(blockDragAnchorInitialTop, blockDragDelta.y,
  blockDragGrabExtraPx)` plus `blockDragPreviewOffsetPx(indexDelta, compactRowHeightPx)`. The
  overlay is clipped to the list viewport, clears its semantics and takes no pointer input, and
  composes only selected rows within `blockDragPreviewRowDistance(viewportHeightPx,
  compactRowHeightPx)` of the anchor. Selected in-list rows stay in layout as invisible
  (`graphicsLayer { alpha = 0f }`) compact placeholders so compaction, anchor scroll and drop-target
  geometry keep using the real list layout.
- Release updates `blockDragPointerY` from the release event position before
  `updateBlockDropTarget` / `moveQueueBlock`, so the block drops where the finger is. Single-row
  drag, compaction, anchor scroll, swipe removal, search, current-song/stop-after remap and saved
  queue views are unchanged.

## docs/CODE_MAP.md

- Add new entry:
  - `ui/screen/queue/QueueBlockDragOverlay.kt` - Floating multi-select block-drag preview.
    - **Purpose:** Keep the dragged selected queue block visible under the finger while the lazy
      list scrolls/disposes the rows' layout slots during long edge auto-scroll.
    - **Responsibilities:** `QueueBlockDragOverlayRow(key, song, offsetFromAnchorPx,
      isCurrentSong, alpha)`, `QueueBlockDragOverlay(rows, anchorTopPx, aurora, modifier)` drawing
      compact Aurora/classic selected-row surfaces (lifted colour, shadow, primary border, handle
      and title, dim alpha) at viewport offsets read in `Modifier.offset { }` placement; clears
      semantics and takes no pointer input. Composed only for rows bounded by the preview row
      distance.
    - **Inputs:** Overlay rows from `QueueScreen`, anchor visual top lambda reading drag state.
    - **Dependencies:** `AuroraDesign`, `QueueSong`, display-title extensions, Compose foundation/M3.
    - **Consumed by:** `QueueScreen.kt` while `blockDragActive`.
    - **Related files:** `QueueScreen.kt`, `QueueReorderDrag.kt`.
- Update `ui/screen/queue/QueueReorderDrag.kt` entry: add `blockDragAnchorVisualTopPx`,
  `blockDragPreviewOffsetPx` and `blockDragPreviewRowDistance` pure helpers for the floating
  block preview (anchor top, compact-pitch relative offsets, bounded row distance).
- Update `ui/screen/queue/QueueScreen.kt` entry: the multi-select block drag is detected by a stable
  `pointerInput(Unit)` on the `LazyColumn`, hit-testing pointer-down against the window-coordinate
  drag-handle bounds registry (`blockDragHandleBounds`, cleaned up by `DisposableEffect(song.key)`);
  callbacks are supplied through `rememberUpdatedState(QueueBlockDragHost(...))`. Selected rows stay
  in layout as invisible compact placeholders (`graphicsLayer { alpha = 0f }`) while
  `QueueBlockDragOverlay` draws the dragged block; release uses the release pointer position for the
  fresh drop target. Removed the per-row `blockDragPointer` and `blockDragLayoutCompensationPx`
  fallback. Single-row reorderable drag, compaction anchor scroll and drop reveal unchanged.

## docs/FEATURES.md

- In the **Queue screen** bullet (section 5), append:
  > Multi-select block drags keep the dragged block under the finger as a floating compact preview
  > while edge auto-scroll runs, in both directions and for any queue length (the selected rows stay
  > in layout as invisible placeholders); the gesture is owned by the list, so disposing a scrolled-off
  > row never cancels it, and the drag ends only on release or a real cancel, dropping at the release
  > pointer position.

## docs/MISSING_FEATURES.md

No change: defect fix for existing queue drag behavior, not a missing Musicolet feature.

## AGENTS.md / docs/agents/domain.md

No ADR count change. If the condensed queue area is refreshed, mention the stable list-level block
drag detector with handle-bounds hit test and the floating `QueueBlockDragOverlay` preview that keeps
selected rows visible across long auto-scroll.

## Decisions

- Keep in-list selected rows as layout placeholders (invisible) instead of removing them, so existing
  compaction anchor scroll, drop-target hit testing against real row slots, and post-drop reveal
  logic remain intact.
- Bounded the overlay row composition to selected rows within `ceil(viewportHeight /
  compactRowHeight) + 2` displayed rows of the anchor; rows outside that range can never become
  visible while the block follows the finger.
- No new preferences, strings, Room schema, dependencies, ADR or polling loop; the gesture loop and
  auto-scroll loop only run while a drag is active.
- Device verification completed on the 120-row disposable fixture queue (own measurement APK
  `c27fadd0…`): bottom-edge long block drag moved the block 0->64 with overlay visible and selection
  cleared; top-edge long block drag moved it 19->1 with overlay visible and selection cleared;
  pre-fix RUN11 APK edge-hold cancelled the drag with selection retained; current-song and
  stop-after remaps, single-row drag, swipe removal+Undo, queue search and saved-queue view passed;
  idle app CPU 0%. Exact baseline restore, APK and settings/library equality verified and emulator
  stopped; full evidence in `QA_REPORT.md` and `PROGRESS.md`.
