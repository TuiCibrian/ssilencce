# Docs Delta

## Root causes found

1. **Stale callback captures (wrong from/to after a previous move).**
   `Modifier.draggableHandle` implements its gesture inside a `pointerInput` coroutine whose
   keys are the reorderable state and `enabled`. Compose updates the modifier but the running
   coroutine keeps the callbacks from the composition that launched it. The old drop handler
   therefore read `displayQueue`, `displayQueueIndexByKey`, `viewingActiveQueue` and
   `viewedQueueId` from an older composition: the first reorder of a queue worked, later ones
   could commit the index of a previous order (and the shown active/saved queue could be read
   stale). Fixed by routing every drop value through `rememberUpdatedState` and by resolving the
   move by stable row key at drop time.

2. **Drop index taken from the mirrored preview, not from the release position.**
   The old handler committed `reorderingQueue.indexOf(draggedKey)`, i.e. how many swaps the
   reorderable library had applied. On a fast drag crossing many rows the library serialises
   swaps (one layout round-trip each), so the preview lags and the drop landed short. Near the
   list edges the same lag plus auto-scroll produced wrong targets. The drop now uses the release
   pointer over the stationary layout rows: the row under the finger names the slot, and its index
   in the pre-drag order is the final position (list-move semantics: before a row above, after a
   row below). When the finger is over the dragged row's own (translated) layout slot, the current
   preview index is used. Behind the floating chrome the pointer is clamped to the last visible
   row above it.

3. **Layout changed under the finger.**
   - The Aurora row applied its 6/4 dp card inset also when `isDragging`/`blockDragging`, so the
     dragged row grew by 10 dp exactly at drag start and shrank on release.
   - The current-song inset moved when a track transition happened mid-drag and changed every
     row height.
   - `locatePillLift`, the keyboard padding and the floating-chrome content padding animated, and
     `rememberReorderableLazyListState` re-creates its state whenever `scrollThresholdPadding`
     changes. A margin/peek/locate animation during a gesture cancelled the drag and changed the
     auto-scroll trigger.
   The content bottom padding and the reorder scroll padding are now frozen from the first touch
   until the gesture ends, the current highlight is frozen for the drag, and dragging no longer
   changes the item inset.

4. **Handle hold cancelled the drag.**
   A press held on the handle for 500 ms fired the row's `combinedClickable` long-press
   (selection). Selection makes the handle `enabled = false`, which restarts/cancels the
   reorderable pointerInput mid-gesture, and leaves the row stuck in the old preview state. A
   handle press is now tracked on the Initial pass and suppresses that long-press; the row body
   long-press still enters selection.

5. **Swipe-to-remove competed with the handle.**
   The row stayed swipe-armed until the first recomposition after the drag started. Pressing the
   handle also armed the horizontal `anchoredDraggable`. The handle-held state now disables the
   row swipe before movement, and the handle detector keeps gesture priority.

6. **Duplicate songs made the drag stop responding.**
   `QueueSong` inherits `Song` equality (which excludes the row key), so swapping two identical
   songs produced an `equals`-equal list. The preview state did not invalidate, the LazyColumn did
   not relay out, and the reorderable library waited its 1 s layout timeout before the next swap.
   The in-progress order now uses `neverEqualPolicy`, and the player index map is rebuilt from
   the key order rather than the song list.

7. **Auto-locate scrolled during a drag.** The current-track locate effect and external
   scroll-to-current requests now skip while a drag is active.

## docs/CODE_MAP.md

Add after the `ui/screen/queue/QueueScreen.kt` entry:

```
- `ui/screen/queue/QueueReorderDrag.kt` — Pure queue drag geometry: `QueueDragRow` viewport row
  bounds, the block-drag target resolver, and `resolveQueueDropIndex`, which maps the release
  pointer to the final row index from the stationary layout row under the finger and its index in
  the pre-drag order (current preview index when the finger is over the dragged row), rather than
  the last mirrored swap. Consumed by `QueueScreen`.
```

Update the `QueueScreen.kt` entry (add to its responsibilities): single-row drops resolve the
final slot from the release pointer over the stationary layout rows and commit by stable
`QueueSong.key` against a pre-drag order; content bottom padding, locate-pill lift and the
reorderable scroll padding are frozen for the whole touch; handle presses suppress the row
long-press and row swipe; the in-progress order uses a never-equal state so duplicate swaps still
relay out.

## docs/FEATURES.md

In the queue section, replace/augment the drag bullet with:

```
- Queue rows reorder by dragging the left handle. The drop lands on the row under the finger at
  release (including long, fast and auto-scrolled drags and drops near the floating chrome) and
  commits once; holding the handle never enters selection, and swipe-to-remove stays disabled
  while dragging.
```

## docs/MISSING_FEATURES.md

No change (no missing-feature gap is implemented by this fix).

## docs/agents/domain.md / AGENTS.md

In the queue code-map sentence, note `QueueReorderDrag.kt` as the owner of the drag geometry and
that `QueueScreen` resolves drops from the release pointer over live row bounds with a frozen
layout during the gesture. No ADR count change.

## Decisions

- Kept the `sh.calvin.reorderable` dependency and its preview/auto-scroll; only the drop
  resolution and the gesture/layout guards changed. No new dependency, schema, preference or
  string.
- The release pointer is authoritative for the final slot; the preview order remains the visual
  truth during the drag. A drop behind the floating chrome is clamped to the last row above the
  chrome, matching what the user can see.
- Completion is gated on the queue order still matching the captured order by media ids (not row
  keys, so identical duplicates can swap keys without aborting); an order change mid-gesture
  aborts the commit instead of applying stale indices.
