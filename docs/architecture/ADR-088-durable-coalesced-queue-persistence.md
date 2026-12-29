# ADR-088: Durable Coalesced Queue Persistence

## Status

Accepted (run 12 fw12e, 2026-12). Related decisions: ADR-012 (queue persistence and restore),
ADR-038 (queue identity by position), ADR-041/ADR-045 (named queues and ordered state),
ADR-046 (outgoing save before switch), ADR-076 (unified named queues) and ADR-082 (queue manual
order and browse). Supersedes the 500 ms debounce timing in ADR-012/ADR-038/ADR-045; Room stays
**v12** and the playback preferences file (`playback_state`) gains the `queue_id` scope key.

## Context

Queue edits were persisted through `PersistentStorage.saveState` with a 500 ms debounce timer
that cancelled and restarted on every player event, async SharedPreferences `apply`, and Room
writes queued without a completion barrier. A fast close or force-stop inside the debounce
window left Room/preferences at the previous order (measured: a reorder survived after a 900 ms
wait but was lost after a fast force-stop and cold relaunch). Cold restore read the legacy
`QueueEntity` table and globally unscoped shuffle preferences instead of the authoritative
active named-queue snapshot (rows, resume index/position, repeat and shuffle), so the restored
order or current row could differ from what was visible before closing. `PlaybackStateWriter`
was serial only per snapshot, wrote named-queue rows and the legacy mirror as separate DAO
calls, and had no completion signal; direct `PlayerViewModel` named-queue replacements/updates
could race a queued playback snapshot, and queue commands replied before persistence finished.

## Decision

- **Coalesce per main-loop turn, with no timer.** `saveState` coalesces all player events
  produced in one main-loop turn into one immediate snapshot on the next main-loop turn and
  never writes per drag frame. Snapshot capture stays on Main.
- **One serialized IO writer.** The application-owned `PlaybackStateWriter` commits on IO:
  one Room transaction writes the active named-queue rows/resume state (a full playlist save
  replaces items/resume/repeat/shuffle; otherwise resume metadata only) plus the legacy
  `QueueEntity` mirror, followed by a synchronous `SharedPreferences.commit` of the playback
  state (`repeat_mode`, `shuffle_mode`, `shuffle_state`, `shuffle_order`, `last_index`,
  `position_in_track`, `was_playing` and `queue_id`). Missing named queues are ignored on late
  snapshots so a deleted queue is not recreated; write failures complete exceptionally and log.
- **Ordered direct mutations.** Direct replaces/updates of the active named queue and the
  outgoing named-queue save run through `PlaybackStateWriter.runOrdered`, preserving the same
  serial order as snapshots.
- **Restore prefers the authoritative active named queue.** Restore drains pending writes
  before legacy migration/reading, clears a stale active binding whose queue row is gone,
  reads the active named-queue rows/resume index/position/repeat first, and applies the
  serialized shuffle order only when `queue_id` is absent or matches the active queue;
  otherwise shuffle state falls back to that queue's saved `shuffleEnabled` flag and no
  foreign shuffle order is applied. Legacy `QueueEntity` rows and global preferences are used
  only when no named queue is bound (or for an archive/install without `queue_id`).
- **Explicit queue commands await durability.** `MOVE_QUEUE_BLOCK` (including special shuffle)
  completes its command future after the durable Room+prefs writer finishes. The named-queue
  switch awaits the outgoing snapshot (aborting before binding on failure per ADR-046), then
  awaits the incoming queue's durable snapshot commit before reporting success. Write failures
  are logged; the in-memory order/binding is not rolled back. Pending IO inside the tiny
  in-flight write remains inherently unguaranteed on an immediate whole-process kill.

## Consequences

- Reordered active queue, current song, shuffle state/order and pause state survive fast close
  and cold relaunch without main-thread disk IO or per-frame write amplification.
- Playback preferences are scoped to the owning active queue id, so another queue's shuffle
  order is never restored over the current queue.
- Duplicate/legacy queue data remains mirror-only fallback; named queues stay authoritative.
- The writer has no new persistence store and no schema migration; `PersistentStorage` remains
  the single capture point and `PlaybackStateWriter` the single IO writer.
