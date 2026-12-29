# Tasks

- [x] Add `QueueSameSourceBehavior` (Replace default / Merge) and its playback setting.
- [x] Add album-artist/composer queue source kinds.
- [x] Rework source playback to reuse the queue that owns the source (Replace/Merge), not a name.
- [x] Keep the active same-source queue uninterrupted when the tapped song is in it.
- [x] Create automatic queues with the existing 20-queue/oldest-delete setting.
- [x] Make add-to-queue / play-next target the active queue with move-instead-of-duplicate,
      preserving the unrequested current item and the requested block order.
- [x] Keep the saved-only empty-timeline branch on the same dedup/move contract and resume the
      saved current song.
- [x] Keep the previous queue/timeline untouched when automatic creation is refused.
- [x] Bind source queues at PlaybackService.onSetMediaItems for AAOS/Auto, library roots and
      external controllers.
- [x] Preserve the current song/playhead/state when it survives a Replace/Merge target.
- [x] Delete active queue -> most recently used remaining queue, paused; last queue -> empty state.
- [x] Add strict unique rename with clear duplicate error.
- [x] Add rename to the queue screen header overflow (and existing row menu).
- [x] Migrate the legacy playing queue once, idempotently.
- [x] Replace "Playing queue" titles/usages with the active queue name and neutral Queue label.
- [x] Show the active queue name in the queue, lock screen, player overflow and Auto queue node.
- [x] Compile gate and focused self-review.
