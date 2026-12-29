# DOCS_DELTA — queue-persist-fw12e

Change: durable, timer-free coalesced queue persistence and active-named-queue restore (no Room schema bump; prefs file
`playback_state` gains `queue_id`). Files touched: `playback/PersistentStorage.kt`,
`playback/PlaybackStateWriter.kt`, `playback/PlaybackService.kt`, `ui/screen/player/PlayerViewModel.kt`.

## Root causes (observed and fixed)

- `PersistentStorage.saveState` delayed every save by 500 ms (`delay(500)`) and cancelled/restarted the pending job on
  each event; force-stop within that window left Room/prefs at the previous order (measured: reorder persisted after a
  900 ms wait, but was lost after fast force-stop + cold relaunch). Playback prefs used async `apply`, and Room writes
  were queued behind the debounce without a completion barrier.
- Cold restore read the legacy `QueueEntity` table and globally unscoped shuffle prefs instead of the authoritative
  active named-queue snapshot (rows, resume index/position, repeat, shuffle), so the restored order/current row could
  differ from what was visible before closing.
- `PlaybackStateWriter` was serial only per snapshot, wrote named-queue rows and the legacy mirror as separate DAO calls,
  and had no completion signal. Direct `PlayerViewModel` named-queue replaces/updates could race a queued playback
  snapshot. `MOVE_QUEUE_BLOCK`/special shuffle and named-queue switches replied success before persistence finished.

## Actual behavior after fix

- `saveState` coalesces all player events produced in one main-loop turn into one immediate snapshot (no debounce timer,
  no per-drag-frame write). Snapshot capture stays on Main; the application-owned `PlaybackStateWriter` commits on IO:
  one Room transaction for active named-queue rows/resume/repeat/shuffle plus the legacy `QueueEntity` mirror, followed by
  a synchronous `SharedPreferences.commit` of playback state (including `queue_id` scoping the shuffle state/order).
- Direct replaces/updates of the active named queue and the outgoing named-queue save run through
  `PlaybackStateWriter.runOrdered`, preserving the same serial writer order as snapshots.
- Restore drains pending writes before legacy migration/read, prioritizes the active named-queue snapshot, clears a stale
  active binding, applies serialized shuffle order only when `queue_id` matches the active queue (otherwise falls back to
  that queue's shuffle flag), and uses legacy `QueueEntity`/global prefs only when no named queue is bound.
- `MOVE_QUEUE_BLOCK`/special shuffle and named-queue switch complete their command futures after the durable writer
  finishes; write failures are logged (in-memory order is not rolled back).
- No Room schema change, no main-thread disk IO, no per-frame writes. A kill during the tiny in-flight write remains
  inherently unguaranteed.

## docs/FEATURES.md

In the **State persistence** bullet, replace the sentences:

> Queue, position and shuffle order are persisted in Room/SharedPreferences and restored on app start (`PersistentStorage`); queue rows are keyed by position (Room v9), preserving repeated songs. Pending queue edits are retained through pause, and an ordered application-owned writer flushes the final service snapshot without blocking Main. There is no separate playing queue: the active timeline is always one of the named queues, and every queue has its own resume position (ADR-041, ADR-045, ADR-076). Switching named queues first awaits the outgoing snapshot (ADR-046); a persistence failure or an unstable departing timeline after bounded retries aborts the switch instead of silently losing the edits. Pending IO cannot be guaranteed after an immediate whole-process kill.

with:

> Queue, position and shuffle order are persisted in Room/SharedPreferences and restored on app start (`PersistentStorage`); queue rows are keyed by position (Room v9), preserving repeated songs. Player changes coalesce into one immediate commit on the next main-loop turn (no debounce timer and no per-drag-frame writes), and an ordered application-owned writer commits the active named-queue rows plus legacy mirror in one Room transaction and then commits playback preferences on IO, scoped to the owning active queue id; direct active-queue replacements/updates are serialized through the same writer. Restore drains pending writes, prioritizes the authoritative active named queue snapshot (rows, resume index/position, repeat and shuffle flag/order when the queue-scoped shuffle order belongs to that queue), clears stale bindings, and uses legacy `QueueEntity` rows/global prefs only as fallback. There is no separate playing queue: the active timeline is always one of the named queues, and every queue has its own resume position (ADR-041, ADR-045, ADR-076, ADR-088). Switching named queues first awaits the outgoing snapshot (ADR-046) and reports the target switch only after the incoming snapshot is durable; `MOVE_QUEUE_BLOCK`/special shuffle report success only after their committed order is durable. Pending IO inside the tiny write itself cannot be guaranteed after an immediate whole-process kill.

## docs/CODE_MAP.md

- `playback/PersistentStorage.kt`:
  - Summary: append `Restores the authoritative active named-queue snapshot first (legacy QueueEntity fallback), scopes shuffle state/order by active queue id, and clears stale active bindings.`
  - **Responsibilities:** replace `debounced saveState` with `next-main-loop-turn coalesced saveState (no timer/per-frame writes)` and add `active named-queue snapshot restore with queue-scoped shuffle prefs, stale-binding cleanup and pending-write drain before migration/read`.
  - **Notes:** replace `500 ms debounce; skips saves while Restoring.` with `No debounce timer: saveState coalesces all player changes produced in one main-loop turn into one immediate snapshot; skips saves while Restoring. Writes Room+prefs commit through PlaybackStateWriter on IO. Restore drains pending writes before legacy migration and reads the active named queue rows/resume state first; queue_id scopes shuffle_state/shuffle_order so another queue's order is never applied. Explicit commands await the writer.` Retain the remaining notes.
- `playback/PlaybackStateWriter.kt`:
  - Summary: `Serial application-owned persistence of immutable queue snapshots, playback preferences and ordered direct queue mutations.`
  - **Responsibilities:** add `one Room transaction per snapshot (active named-queue rows/resume state + legacy QueueEntity mirror), synchronous SharedPreferences.commit for playback state (repeat/shuffle state/order/index/position/was_playing/queue_id), awaitable Deferred completion, and runOrdered/awaitPendingWrites barriers; failed writes complete exceptionally and log.`
  - **Inputs:** add `Main-captured QueueStateSnapshot + PlaybackStatePreferences + SsilencceDatabase/Koin DAOs/SharedPreferences`.
  - **Outputs:** add `committed SharedPreferences playback state and Deferred completion`.
  - **Dependencies:** add `SsilencceDatabase, Room withTransaction, SharedPreferences`.
  - **Notes:** add `Queue rows and legacy mirror are one transaction; prefs commit follows on IO before completion. Missing named queues are ignored on late snapshots so deleted queues are not recreated.`
- `playback/PlaybackService.kt`: in its Notes/Responsibilities add `MOVE_QUEUE_BLOCK and SWITCH_NAMED_QUEUE return success only after PersistentStorage.persistStateNowAsync has completed the durable Room+prefs commit; the switch also saves the outgoing queue first.`
- `ui/screen/player/PlayerViewModel.kt`: in its Notes add `Direct replaces/updates of the active named queue and the outgoing-snapshot save in createSessionQueueForShuffle run through PlaybackStateWriter.runOrdered so they share the serialized snapshot order.`

## docs/MISSING_FEATURES.md

No feature was listed as missing; no edit.

## docs/agents/domain.md

- Update ADR count sentence from `87 ADRs, ADR-001 through ADR-087` to `88 ADRs, ADR-001 through ADR-088`.
- Append: `ADR-088 makes queue playback persistence timer-free and coalesced per main-loop turn through a serialized IO writer: one Room transaction commits active named-queue rows/resume state plus the legacy mirror, playback preferences commit synchronously on IO scoped by owning queue id, restore prioritizes the authoritative active named-queue snapshot with queue-scoped shuffle state/order and legacy fallback, and explicit queue commands report success only after the durable commit. Room stays v12.`

## AGENTS.md (condensed map bullets for docs-sync)

- `playback/PlaybackStateWriter.kt`: replace with `serial, application-owned persistence of immutable queue snapshots, playback prefs commit (`queue_id`-scoped shuffle state/order) and ordered direct active-queue mutations; one Room transaction for named queue rows + legacy mirror, Deferred completion, runOrdered/awaitPendingWrites barrier.`
- `playback/PersistentStorage.kt`: replace 500 ms debounce mention with `immediate next-main-loop-turn coalesced commits (no timer/per-frame writes), active named-queue restore first with queue-scoped shuffle state/order, stale-binding cleanup and legacy QueueEntity fallback, pending-write drain before migration/restore; explicit command barriers`.
- `playback/PlaybackService.kt`: add `MOVE_QUEUE_BLOCK/special shuffle and named-queue switch reply success only after durable persistence`.
- `ui/screen/player/PlayerViewModel.kt`: add `direct active named-queue replaces/updates ordered through PlaybackStateWriter.runOrdered`.

## ADR text (new `docs/architecture/ADR-088-durable-coalesced-queue-persistence.md`)

Status: Accepted.
Context: Queue edits were lost on fast close/process death because `PersistentStorage.saveState` used a 500 ms debounce
with async SharedPreferences and queued Room writes; cold restore read legacy `QueueEntity` and globally unscoped shuffle
state instead of the active named queue snapshot.
Decision: Coalesce player changes into one immediate commit on the next main-loop turn (no timer, no per-drag-frame write)
and serialize all queue/playback writes through the application-owned `PlaybackStateWriter` on IO. Each snapshot commits
active named-queue rows/resume state and the legacy mirror in one Room transaction, then synchronously commits playback
preferences on IO with shuffle state/order scoped by the owning active queue id. Direct active-queue mutations run through
the same ordered writer (`runOrdered`). Restore drains pending writes, prioritizes the authoritative active named-queue
snapshot (clearing stale bindings), and only falls back to legacy `QueueEntity`/global prefs. `MOVE_QUEUE_BLOCK`, special
shuffle and named-queue switch complete only after the durable writer finishes. No Room schema change (v12).
Consequences: Reordered active queue, current song, shuffle state/order and pause state survive fast close and cold relaunch
without main-thread disk IO or per-frame write amplification; pending IO inside the write itself remains
kill-uncertain; duplicate/legacy queue data stays mirror-only fallback.
