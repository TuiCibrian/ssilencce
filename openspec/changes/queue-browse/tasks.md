# Tasks: Queue browse and manual queue order

- [x] Add `NamedQueueOrderStore` (JSON id list in Preferences) and `NamedQueueOrderPolicy`.
- [x] Apply manual order to `namedQueueFlow`, `orderedQueueIds()` and the queue-end chain; append
  new queues and prune deleted/evicted ids without changing LRU eviction.
- [x] Add the queue-browser destination, screen and tap-to-play switch override.
- [x] Make non-active queue rows open the browser and keep active rows on the live queue screen,
  in both the Queues category and the in-player queues manager dialog.
- [x] Add drag-and-drop reordering to both saved-queue manager lists with a committed drop.
- [x] Redesign `ScheduledRepeatBadge` as a 26 dp ring with centred tabular digits and `9+`.
- [x] Include the optional queue order in named-queue backups and restore it when present.
- [x] Add English strings and navigation destination.
- [x] Compile gate green.
