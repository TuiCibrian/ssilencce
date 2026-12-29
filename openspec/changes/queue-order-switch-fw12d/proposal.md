# queue-order-switch-fw12d

## Why

Switching the active saved queue (A -> B) or resuming a browsed queue makes the Queue list
show B in one order and then quickly reorganize into another order. The UI list is driven by
more than one source: the browsed stored rows, the preference-driven active queue id, and
timeline/shuffle emissions published before the service finishes applying the switch.

## What Changes

- Reproduce and measure the switch paths on `ssilencce-mcp` (silent, full baseline capture and
  exact restore): shuffle off, shuffle on, randomize/special, Replace/Merge, browsed queue then
  Resume.
- Make the Queue screen and `PlayerViewModel` consume one accepted timeline source for a shown
  queue: no stale rows from the previous active queue, no unshuffled/intermediate timeline
  emission, and no post-activation shuffle reorder.
- Preserve playback order, compact drag, repeat badges, Locate, swipe/undo and all inherited
  run-12 behavior.
