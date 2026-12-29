# Tasks: Queue screen queue selector and Musicolet-style padding

- [x] Add `NamedQueueRepository` item edit operations (move/remove/insert/clear) preserving the
  stored resume item by media id.
- [x] Expose the saved-queue edits through `PlayerViewModel`.
- [x] Add a `queueId` argument to `nav_queue`; pass it from the Queues category.
- [x] Make the queue title dropdown select the shown queue in place, with active-queue playing
  indicator, "Not playing" header state and Resume action.
- [x] Show the shown queue's songs/counter/duration; row tap resumes playback in that queue;
  search, drag, swipe and row removal edit that saved queue.
- [x] Remove `QueueBrowseFragment`, `QueueBrowseScreen` and `nav_queue_browse`.
- [x] Reduce the Aurora queue list bottom padding to ~8 dp above the floating chrome.
- [x] Add English strings, run the compile gate and self-review the diff.
