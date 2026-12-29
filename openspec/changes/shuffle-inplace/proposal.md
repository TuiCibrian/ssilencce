# Special shuffle reorders the active queue in place

## Why

The special shuffle modes still replaced playback with a fresh full-library "Shuffle all" queue.
The run 7b queue model has no separate playing queue: the active queue is always one of the named
queues, and a special shuffle must only reorder what is already playing.

## What Changes

- Now Playing > Shuffle mode > **More shuffle modes** reorders the current active queue in place.
  No queue is created, switched, replaced or re-sourced, and only songs already in the queue are
  used.
- The song that is playing stays the current item, keeps its playhead and play/pause intent, and
  becomes the first row. The remaining songs follow the selected criterion.
- The queue order becomes the playback order: the live shuffle/randomize order is turned off
  before the reorder so the criterion is not immediately overridden by a random order.
- Reordering uses the existing queue block-move session command, so the current MediaItem identity
  is preserved, stop-after is remapped, and the active named queue is persisted with its new order.
- The run 7 S3 floating shuffle card stays the entry point; the existing special-shuffle sheet
  gains a short hint that it applies to the current queue and stays disabled when no active queue
  can be reordered.
