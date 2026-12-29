# Proposal: queue block drag survives long edge auto-scroll (r13)

## Why

Dragging a selected multi-row block in the active queue for a long distance can cancel at the
bottom edge while the list auto-scrolls. The block drag detector is a `pointerInput` attached to
each selected row's drag handle. Edge auto-scroll moves the grabbed (anchor) row's layout slot out
of the `LazyColumn` viewport, so Compose disposes that row, cancels its pointer input coroutine and
invokes `onDragCancel`; the drag ends with selection retained. Even when the pointer input is
hoisted, the selected rows are drawn through a `graphicsLayer` translation inside the lazy list,
so their rows disappear once their layout slots leave composition.

## What Changes

- Hoist the multi-select block-drag pointer gesture from the per-row handle to a stable
  `pointerInput` on the queue `LazyColumn` itself. A non-composing handle-bounds registry
  (window-coordinate `Rect`s updated by `onGloballyPositioned`, removed when the row leaves
  composition) hit-tests pointer-down on the drag handle of a selected row. The drag loop keeps
  running for the whole gesture regardless of item disposal and ends only on pointer release, a
  consumed/cancelled pointer, or node disposal.
- Render the dragged selected block in a floating overlay above the list while `blockDragActive`,
  positioned from the grab anchor, drag delta and compact row pitch. Selected in-list rows become
  invisible layout placeholders (they still occupy their compact slots for compaction, target
  hit-testing and anchor geometry) so the block remains visible under the finger for arbitrarily
  long auto-scroll in both directions. The overlay composition is bounded to the visible row
  window around the anchor and ignores pointer input and accessibility semantics.
- Drop resolution uses the release pointer position (`blockDragPointerY` updated on release) and
  the existing fresh `updateBlockDropTarget` / `moveQueueBlock` path, preserving single-row drag,
  compaction anchor scroll, swipe removal, search, current-song and stop-after remap and saved
  queue views.
- No new preferences, strings, Room schema, dependencies, polling loops or background work.

## Impact

- Modified: `app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt`,
  `app/src/main/java/com/ssilencce/ui/screen/queue/QueueReorderDrag.kt`.
- New: `app/src/main/java/com/ssilencce/ui/screen/queue/QueueBlockDragOverlay.kt`.
- Openspec change folder only; maintained docs updated later through `DOCS_DELTA.md`.
