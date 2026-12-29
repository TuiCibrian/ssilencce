# fixer-queue-scroll9 - queue search clear restores the pre-search scroll

## Why

Run-9 QA finding R9-F1-1 (`_integration9/runtime/verify/results/run9/fix-1/finding-R9-F1-1.md`):
with queue A playing and saved queue B shown in place, scrolling B, filtering with `Track 2`
and clearing the query with the field's X action or with Back #2 returned B to index 0
instead of the pre-search anchor (`Q5 Track 19` region). Focus alone preserved the anchor, so
the reset happened on the filter/clear transition.

Root cause: `QueueScreen.updateQueueQuery()` launched `listState.scrollToItem(origin)` right
after publishing the empty query, while the LazyColumn still held the short filtered rows.
The scroll was clamped/anchored back to the top of the filtered list, and the origin was
already consumed; when the unfiltered rows arrived there was nothing left to restore.

## What Changes

- `ui/screen/queue/QueueScreen.kt` (only source file):
  - The captured origin is moved to `pendingSearchRestore` when the query is cleared.
  - A `LaunchedEffect` waits until `listState.layoutInfo.totalItemsCount` covers the
    unfiltered rows (`displayQueue.size + queueContentOffset`), then applies
    `scrollToItem(index, offset)` once. A short filtered list can no longer clamp the restore
    to the top.
  - A new search supersedes a still-pending restore.
  - The saved origin and pending restore are dropped when the shown queue identity changes
    (active queue id or the saved queue shown in place), and on the selector path that already
    scrolls the newly shown queue to the top.
- No playback, queue editing, padding, IME/mini-player motion, sheet gesture, preference,
  Room, version, string or test changes. No `QueueBrowse` work.

## Impact

- Active queue search and saved-queue-shown-in-place search both restore the pre-search
  position after clear (X or Back #2); playback of the other queue is untouched.
