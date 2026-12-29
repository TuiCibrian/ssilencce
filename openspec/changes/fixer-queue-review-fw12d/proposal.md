# Proposal: Fix preference-only active-queue rebinding coherence (RUN 12 fw12d REVIEW B1)

## Why

`PlayerViewModel` keeps `pendingQueueBinding` true and leaves `_queueTimelineQueueId` on
the old id until an `EVENT_TIMELINE_CHANGED` arrives. Three preference-only paths change
`ACTIVE_NAMED_QUEUE_ID` without changing the player timeline, so no event ever arrives:
Save current queue (new or replaced), rename replacing the active queue, and `openShuffle`
binding the preference before `SET_UNSHUFFLED_ORDER` succeeds. The pending flag then blocks
every later `onGenerateQueue` pass and `QueueScreen` stays on "Loading queue..." with row
actions disabled; the rename path also leaves the timeline id mismatched against a null
active id. A rejected shuffle command could leave a changed/pending active binding and an
orphan queue.

## What Changes

- Add a `PlayerViewModel` helper that settles a preference-only rebind to the live timeline
  immediately (`_queueTimelineQueueId = queueId`, `pendingQueueBinding = false`) and
  launches a bounded regeneration from that same controller timeline when the binding or
  pending state changed, so no nonexistent timeline event is awaited.
- Call it after `saveCurrentQueueAs` binds the new/replaced queue and after the
  rename-replaces-active branch removes the active id (binding settles to `null` and the
  timeline refreshes with the null active id).
- Split shuffle queue preparation from preference binding: `openShuffle` creates the
  session queue without changing the active binding, binds `ACTIVE_NAMED_QUEUE_ID` and
  `_activeNamedQueueId` only after `SET_UNSHUFFLED_ORDER` succeeds (keeping the real
  asynchronous pending gate until the accepted timeline event), and on failure restores
  the previous shuffle mode, deletes the newly created queue and emits `false` without a
  changed or pending active binding.
- Only `PlayerViewModel.kt` and this openspec record change. Playback order, shuffle
  construction, Replace/Merge policy, rename/remove-active semantics, drag/repeat/
  selection/Locate/swipe behavior, Room schema and preferences are unchanged. No timers,
  polling, new strings or tests.
