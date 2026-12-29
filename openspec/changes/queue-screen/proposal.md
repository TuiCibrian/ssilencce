# Proposal: Aurora queue refinements

## Why

The Aurora queue still carries the old drag-handle column, a status strip that only restates the
selector, a wide "Go to current track" button and a close X that leaves the queue intact. Musicolet's
queue relies on long-press drag reordering, puts the remove-current-queue action on the X, and keeps a
compact locate affordance. Re-tapping the Queue tab should also return to the playing song.

## What Changes

- Remove the drag-handle glyph from the start of Aurora queue rows; long-press a row and drag to
  reorder. A long press released without movement keeps the existing long-press action (enter or
  toggle selection). Multi-select and block drag stay available.
- Turn the header X into "remove this queue": confirm with `Remove queue <name>?`, delete the active
  named queue and load the next remaining saved queue paused. When no saved queue remains, stop
  playback, clear the player queue and close the media notification (empty queue state).
- Delete the status strip under the queue selector (state chip + "In queue · N · Next: —") and its
  strings.
- Replace the wide locate button with a compact Aurora glass pill at the bottom end above the queue
  search field, keeping the existing show/hide logic.
- Honor queue-tab re-selection: implement `IScrollHelper` in `AuroraQueueFragment` and animate the
  list to the current song.

## Impact

- Modified: `ui/screen/queue/QueueScreen.kt`, `ui/screen/queue/QueueFragment.kt`,
  `ui/screen/player/PlayerViewModel.kt`, `playback/PlaybackService.kt`, main English strings.
- New: `ui/screen/queue/QueueRowDragGesture.kt`, `res/drawable/ic_my_location_24dp.xml`.
- Unchanged: Room schema, dependencies, non-Aurora queue behavior, translated resources.
