# Fix queue drag-and-drop reliability (RUN 9 fix wave 2)

## Why

On the POCO (2026-12-09) queue drag-and-drop sometimes failed or landed one slot away,
especially for repeated reorders, long/fast drags, edge auto-scroll, queues with duplicate
songs, and the shown but non-active saved queue. The same gesture could also be cancelled or
taken over before it started, and a held handle could switch the queue into selection mode.

## What Changes

- Resolve a drop from the **release finger over the stationary layout rows**. The row under the
  finger names the slot; its index in the pre-drag order is the final position (before a row
  above, after a row below). Fast drags, edge auto-scroll and releases behind the floating chrome
  now commit the slot under the finger; first<->last drags are exact.
- Commit against a **single captured order plus stable row keys** (media id + occurrence). The
  from/to indices are resolved from that order and the packages' live key/index maps at the drop,
  never from a composition-time snapshot, so the second and later reorders cannot use a stale
  order.
- Read every callback value through `rememberUpdatedState`: `Modifier.draggableHandle` callbacks
  live in a pointerInput coroutine that Compose does not restart on recomposition, so captured
  plain values were old queue orders.
- Freeze the layout inputs for the whole touch (content bottom padding, locate-pill lift and the
  reorderable `scrollThresholdPadding`). A margin/locate animation no longer recreates the
  reorderable state or shifts rows under the finger mid-gesture.
- Do not change a row's measured height when the drag starts: the lift inset no longer applies to
  the dragging row, and the current-song highlight is frozen for the gesture, so a track
  transition cannot move every drag target.
- Suppress the row long-press while a press starts on the handle and disable the row swipe while
  the handle is held: holding the handle to drag no longer enters selection or triggers removal.
- Use a never-equal snapshot policy for the in-progress order so swapping identical duplicates
  still relays out (previously the reorderable state waited up to 1 s per equal-list move).
- Keep auto-locate/scroll-to-current requests from scrolling the list while a drag is active.

## Out of scope

No schema, preference, string or version changes. Block-drag selection and the queue actions are
unchanged apart from the shared layout-freeze and height-stability guards.
