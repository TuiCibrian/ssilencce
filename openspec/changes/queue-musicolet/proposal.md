# Queue screen queue selector and Musicolet-style padding

## Why

The run-9 queue browser is a separate screen, but Musicolet shows any saved queue inside the
same queue screen. The current title dropdown also only manages queues instead of showing a
queue in place, and the queue list keeps an extra bottom margin that leaves a gap between the
last song and the mini player.

## What Changes

- The queue title dropdown opens the drag-reorderable queue selector (with a playing indicator
  on the active queue). Picking a queue shows its songs in the same queue screen without
  changing playback; the header shows a "Not playing" state and a Resume action, and the
  counter/duration describe the shown queue.
- Tapping a song of a shown non-active queue starts that queue at the row through the existing
  `playNamedQueueSong` named-queue switch. Selecting the active queue returns to the normal
  playing view.
- Search, single-row drag reorder, swipe removal, the row overflow removal and the header
  add-to-playlist/clear/rename actions operate on the shown queue (saved-queue rows are edited
  through `NamedQueueRepository`, not the playback timeline).
- Remove `QueueBrowseFragment`/`QueueBrowseScreen` and the `nav_queue_browse` destination. The
  Queues category rows and the in-player queue selector open `nav_queue` with an optional
  `queueId` argument instead.
- Reduce the Aurora queue list bottom content padding to ~8 dp above the mini player/bottom
  chrome; keep the locate-current pill clearance dynamic.
- English strings in `values/strings.xml`; no Room schema, version, test or background work
  changes.
