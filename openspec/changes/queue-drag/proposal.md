# Queue drag-and-drop stabilization

## Why

Dragging a queue row between two other rows makes the list jump and flicker. The reorder callback
resolves `from`/`to` indices against the player queue while it mutates a separate visual reorder
list. After the first swap those indices are stale, so the visual list and the reorderable list
diverge and the dragged row snaps around. The drop also commits the last crossed target's original
index instead of the row's final position, so a drag that returns near its origin can move the song
one slot too far. While a drag is in progress the "current song" highlight is computed from the
visual index, so it can jump to an unrelated row.

## What Changes

- Resolve the reorder callback's `from`/`to` items by key against the list currently displayed,
  so each swap is applied to the real visual order.
- Track the dragged row by key and commit exactly one `moveSong(from, finalPosition)` on drop,
  using the row's final visual position (not the last target's original index).
- Keep the current-song highlight/dimming based on the song's player-queue index, so it survives
  visual reordering during the drag and the move.
- Give the lifted row a raised z-index, a slight shadow elevation and an opaque background while it
  follows the finger; keep `Modifier.animateItem()` on the neighbours.
- Lift selected rows visually during multi-row (block) drags, add smooth frame-driven edge
  auto-scroll with scroll compensation, and keep the existing single block move on drop without
  changing the drop-target computation.
- Leave swipe-to-remove, search filtering and the queue lock behavior unchanged.
