# Docs delta — queue-screen

Apply these exact edits; no other doc changes are needed. No ADR: the change adds one
session-command extra and a UI gesture detector without altering layering, persistence or the
playback engine design.

## docs/FEATURES.md

In the **Queue screen** bullet (Part 1 §1, the one that starts `- **Queue screen** - Compose UI with
highlighted current song`), append to the existing paragraph:

> Aurora rows reorder by long-pressing the row and dragging; the former drag-handle glyph is gone
> and the whole row is the handle, while a long press released without movement keeps the previous
> action (enter or toggle selection) and a multi-row selection still drags as one block. Releasing a
> long press mid-queue is therefore both the selection and the drag entry point. The Aurora header X
> is no longer a plain close: it confirms with `Remove queue <name>?`, deletes the active saved queue
> and loads the next saved queue in creation order (wrapping to the first when the last one was
> removed) paused, so it never starts playback by itself. When the removed queue was the only saved
> queue, playback stops, the player timeline is cleared and the media notification is dismissed,
> leaving the queue screen's empty state. A compact glass `Locate` pill (my-location glyph, hairline
> border) sits at the bottom end above the queue search field instead of the wide text button, with
> the same visibility rules, and re-tapping the Queue bottom-navigation entry scrolls smoothly back
> to the current song (the existing `IScrollHelper` re-selection hook, ignored while the queue search
> filter is active).

Also change the same bullet's phrase `single-item drag reordering and key-based multi-select block
drag` (if present in the reader's copy) to `row long-press drag reordering (no handle glyph) and
key-based multi-select block drag`.

## docs/MISSING_FEATURES.md

In Part 2 §13 **Queue screen**, replace the ssilencce paragraph:

> - ssilencce: named queues, queue-local search, highlighted current song, position/total
>   counter, scroll-to-current, swipe-right-to-remove with Undo, single-item drag reordering and
>   key-based multi-select block drag (ADR-041); queue filtering keeps original indices for actions.
>   Selection/drag are disabled during search or lock, and the full queue/current/stop positions are
>   persisted after a block move.

with:

> - ssilencce: named queues, queue-local search, highlighted current song, position/total
>   counter, scroll-to-current (also on Queue-tab re-tap), swipe-right-to-remove with Undo,
>   whole-row long-press drag reordering with no handle glyph, and key-based multi-select block
>   drag (ADR-041); the header X removes the active saved queue after confirmation, opens the next
>   saved queue paused, or stops/clears playback and dismisses the notification when it was the only
>   queue. Queue filtering keeps original indices for actions. Selection/drag are disabled during
>   search or lock, and the full queue/current/stop positions are persisted after a block move.

## docs/CODE_MAP.md

1. `ui/screen/queue/QueueScreen.kt` (existing entry): update the summary line to
   `Compose real-queue UI with named-queue manager, merge/eviction actions, queue-local search, fourth repeat state, whole-row long-press reordering and key-based multi-select block drag.`
   In **Responsibilities**, replace `Reorderable drag list` with `Reorderable drag list with a
   whole-row long-press drag modifier (no handle glyph)`; replace `locate-current button` with
   `compact Aurora locate pill`; replace `Aurora header with queue selector, play/pause state,
   in-queue badge, save control, named-queue rename/delete/remove-others` with `Aurora header with
   queue selector, remove-active-queue confirmation, save control, named-queue
   rename/delete/remove-others`; add `IScrollHelper request collection that animates to the current
   song on Queue-tab re-tap`.
   In **Outputs**, add `removeActiveNamedQueue`.
   In **Dependencies**, add `LongPressRowDragDetector / detectLongPressRowDrag` and `ic_my_location_24dp`.
   In **Notes**, replace the multi-select sentence `Selected effective positions and the drop target
   are mapped through QueuePosition; the selection bar is a LazyColumn item included in
   queueContentOffset, selected rows alone get enabled handles` with `Selected effective positions
   and the drop target are mapped through QueuePosition; the selection bar is a LazyColumn item
   included in queueContentOffset, selected rows alone accept the multi-row block drag`; append
   `Aurora rows use LongPressRowDragDetector: a long press released without movement runs the old
   long-press selection action, movement past touch slop starts reorderable drag, and the block path
   uses the same detector. The X deletes the active saved queue through
   PlayerViewModel.removeActiveNamedQueue and falls back to closing the screen when no saved queue
   is active.`
2. Add a new entry (alphabetically near the other queue entries):
   - `ui/screen/queue/QueueRowDragGesture.kt` - Long-press row drag detector for the Aurora queue.
     - **Purpose:** Distinguish "long press then drag" from "long press released without movement".
     - **Responsibilities:** Await the long-press timeout, consume the press so the row click does
       not fire, start the reorderable drag only after the touch slop is exceeded, run the caller's
       long-press action on release without movement, and forward start/drag/end/cancel callbacks.
     - **Inputs:** Pointer events, touch slop, the row's `onLongPressRelease` callback.
     - **Outputs:** `DragGestureDetector` used by `Modifier.draggableHandle`, plus the shared
       `detectLongPressRowDrag` pointer-input helper used by the block-drag path.
     - **Dependencies:** Compose foundation pointer/gesture APIs, sh.calvin.reorderable
       `DragGestureDetector`.
     - **Consumed by:** `QueueScreen.kt`.
     - **Related files:** QueueScreen.kt.
     - **Notes:** No handle view is rendered; the gesture modifier is attached to the row surface.
3. `ui/screen/queue/QueueFragment.kt` entry: add `AuroraQueueFragment implements IScrollHelper and
   forwards Queue-tab re-selection to QueueScreen through a bounded MutableSharedFlow; the shared
   createQueueView accepts an optional scroll-request flow.`
4. `ui/screen/player/PlayerViewModel.kt` entry: add `switchToNamedQueue` accepts a `playOnLoad`
   flag, `removeActiveNamedQueue` deletes the active saved queue and switches to the next saved
   queue paused, `stopPlaybackAndClearQueue` pauses, clears the timeline and sends
   `Playback.CLOSE_NOTIFICATION`.
5. `playback/PlaybackService.kt` entry: add `SWITCH_NAMED_QUEUE` honors the optional `playOnLoad`
   extra (default true); false pauses the new timeline instead of calling play.
6. `res/values/strings.xml` entry: add `queue_locate_current`,
   `aurora_queue_remove_current_title`, `aurora_queue_remove_current_message`,
   `named_queue_removed`; remove `aurora_queue_playing_state`, `aurora_queue_paused_state`,
   `aurora_queue_badge_sub`.
7. `res/drawable/` entry: add `ic_my_location_24dp.xml` (Material my-location glyph used by the
   Aurora locate pill).

## docs/agents/domain.md

No change (no ADR added or superseded).

## Decisions

- When no named queue is active the header X keeps its previous close behavior; there is no saved
  queue to delete or next queue to load in that state.
- "Next remaining queue" means the next queue in the stable `created_at ASC, id ASC` order; removing
  the last queue loads the first remaining one. If the switch fails (for example the target's songs
  are no longer available, or casting does not support queue switching), the current playback is
  left untouched and the existing unavailable toast is shown; only the no-remaining-queue case
  stops and clears playback.
- The Queue-tab re-tap scroll is ignored while the queue search filter is non-blank because visible
  item indices no longer match timeline positions; the locate pill has the same filter condition.
- `switchToNamedQueueInternal`'s new `playOnLoad` defaults to true so every existing switch entry
  point keeps auto-playing.
- Dragging a row while a multi-selection exists but the row is not part of it clears the selection
  and reorders that row, rather than being disabled as before; dragging any selected row of a 2+
  selection still moves the block.
