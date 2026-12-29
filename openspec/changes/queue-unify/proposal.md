# Unified named queues

## Why

The app still exposes a separate "Playing queue" next to saved queues, although every playback
already starts from a library source. Musicolet keeps exactly one queue per source and makes the
active queue just the one currently loaded. The requested Musicolet-like behaviour is the new
default; the previous queue must survive a source change with its own song and position.

## What Changes

- Playing a source with no queue creates a named queue titled after the source and makes it
  active. Search queues use `Search: <query>`. The previous queue is saved and left untouched.
- Playing a source that already owns a queue respects the new setting
  "When a queue for the same source exists": Replace (default, always rebuild from the source's
  current content) or Merge (append missing songs). The current song decides whether playback is
  preserved: if it survives in the resulting queue its identity/playhead/state are kept, otherwise
  the requested song starts. The active same-source queue is rebuilt in place.
- Add/Play next edit only the active named queue and never create one. Requested songs, including
  the currently playing item, are de-duplicated and moved as one block to the requested position;
  the current item is moved, never removed and re-added.
- Every MediaSession/AAOS/Auto/external timeline entry binds a source-keyed named queue before it
  can replace the active timeline. If queue creation is refused, the previous queue/timeline/
  playback is left untouched and the existing limit error is surfaced; no unnamed queue starts.
- Deleting the active queue loads the most recently used remaining queue at its saved song and
  position, paused. Deleting the last queue clears playback and closes the notification; every
  queue surface shows the empty state.
- Rename is reachable from the queue screen header overflow and the queues browser row menu, with
  unique names and a clear duplicate error.
- A pre-unification playing queue is migrated once into a named queue matching an existing saved
  queue or a new "Recovered queue", active with the same song/position.
- Queue titles always show the active queue name. No UI label or row says "Playing queue" anymore.
- Named-queue order, per-queue repeat/shuffle, A-B repeat, crossfade, Cast, restore barrier, ghost
  filter and widgets keep their current behaviour. No Room schema change.
