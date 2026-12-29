# Tasks

- [x] Reproduce the stale-order commit in source: `draggableHandle` callbacks run from the
  pointerInput coroutine of the composition that attached them, so `displayQueue`, the key maps
  and `viewingActiveQueue` could be older than the current queue.
- [x] Capture the pre-drag order (`reorderOrigin`) and shown-queue identity; commit from/to by
  stable row key through `rememberUpdatedState` values, aborting when the queue/identity changed.
- [x] Resolve the drop index from the release pointer over the stationary layout rows, using the
  target row's index in the pre-drag order, and the current preview index when the finger is over
  the dragged row; clamp releases behind the floating chrome to the last visible row above it.
- [x] Freeze the content bottom padding, locate-pill lift and reorderable scroll padding from the
  first touch until the gesture/scroll ends.
- [x] Remove the drag-state padding change and freeze the highlighted current row for the drag.
- [x] Suppress the row long-press when the press starts on the handle; gate swipe on the held
  handle; keep the handle drag detector owning the gesture.
- [x] Use `neverEqualPolicy` for the preview and key-based player-index maps so duplicate songs
  still relay out and address the right row.
- [x] Keep auto-locate and scroll-to-current from scrolling during a drag.
- [x] Preserve active-queue and shown-saved-queue commit semantics, swipe/Undo, selection and row
  actions; no schema/preference/string changes.
- [x] Compile through `.orchestra/build-gate.ps1`.
- [x] One focused diff self-review.
