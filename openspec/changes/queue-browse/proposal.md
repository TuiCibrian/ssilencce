# Queue browse and manual queue order

## Why

Opening a saved queue in the Queues manager currently starts playback in it, so the user cannot
inspect another queue without interrupting the current song. The saved-queue list also has a fixed
creation order, although Musicolet-style queue managers let the user arrange queues by dragging.
Finally, the Play again counter on queue rows is a small plain circle that does not match the
ssilencce ring mark and can be hard to read.

## What Changes

- Add a read-only queue browser for saved queues that are not active. Opening it never changes
  playback; the first tapped song switches to that queue and starts at that row through the
  existing atomic named-queue switch. The active queue keeps opening the live queue screen.
- Add drag-and-drop reordering to the saved-queue list with one commit on drop, auto-scroll from
  the reorderable library, and a drag handle per row. The order is persisted as a JSON id list in
  Preferences (no Room change), new queues append, deleted/evicted ids are pruned and the queue-end
  chain uses the manual order. Named-queue backups carry an optional order index; older backups
  restore in archive order.
- Replace the queue-row Play again circle with a 26 dp logo-style ring: 3 dp white stroke on a
  72 % black fill, top-end cover corner overlap, tabular digits centred on both axes, `9+` above 9.
  The Now Playing chip is unchanged.
- English strings live in `values/strings.xml`; no version, Room schema or test changes.
