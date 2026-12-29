# play-from-list-fw12e

## Why
Tapping a song in Playlist detail (or any library song list) can ignore the tapped song, and single taps can
reorder/mix the queue instead of playing the viewed list in the shown order. A shown non-active saved queue in
the queue title selector re-applies its saved shuffle flag on a row tap and reorders the viewed stored order.

## What changes
- Single-song list taps use one explicit activation rule: the viewed list becomes the active queue in the shown
  order, starting at the tapped song, playing from position 0, with shuffle off. They never preserve another
  playing song and never merge into an existing snapshot (Replace semantics for the tap path).
- Tapping a row of a shown non-active saved queue switches to that saved queue in its stored order at the tapped
  stored index with shuffle off; the queue screen bridges the already-shown stored rows key-for-key until the
  accepted timeline arrives (no reorder flash) and highlights the tapped row.
- Tags row taps honor the configured tap-on-song action (`songClickAction`) like `SongAdapter` rows.
- Play-all header / Play / Shuffle entry points keep their existing no-interruption, Merge/Replace and typed
  shuffle-mode behavior.
