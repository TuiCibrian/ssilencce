# Play again (scheduled repeats per queue item)

## Why

Roadmap F1: a queue row (and Now Playing) must be able to schedule extra plays of that item.
Musicolet keeps a per-queue-item repeat counter that is consumed as the song actually ends and
replays the same row right after it, without duplicating rows.

## What Changes

- New `PlayAgainStore`: queue-id + media-id keyed JSON counter in default preferences. It is
  backed up/restored with Settings and survives restarts; queue-local, no Room schema change.
- Queue row menus (Aurora and classic) get "Play again" (+1). Now Playing overflow gets the same
  action for the current item.
- Queue rows show a numeric circle on the top-right of the thumbnail while repeats are pending.
- Now Playing shows a chip under the artist ("Plays N more times"); tapping it offers removing one
  or all scheduled repeats.
- PlaybackService consumes one counter at the real end of the item (auto transition, repeat
  transition and queue end) and replays the same item, so shuffle/randomize keep working and no
  duplicate rows appear.
- Counters are pruned when the named queue content changes, a row/song is removed from the queue,
  the queue is cleared/deleted/evicted, or "Save as" copies the active queue.
