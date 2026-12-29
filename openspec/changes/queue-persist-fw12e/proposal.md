# queue-persist-fw12e — queue order/current song survive every close path

## Why

Closing the app soon after reordering the queue loses the visible order. All queue/playback persistence goes
through a 500 ms debounced `saveState`, async SharedPreferences `apply` and queued Room writes, so
force-stop/process death within that window restores stale rows. Cold restore also reads the legacy `QueueEntity`
table plus globally unscoped shuffle prefs instead of the authoritative active named queue snapshot, and direct
named-queue writes can race the async writer.

## What Changes

- Persist playback/queue state immediately on commit/player event (coalesced per main-loop turn, no timer and no
  per-drag-frame writes): timeline/order changes, Play next, swipe remove/undo, shuffle state/order, repeat,
  current-song transition, pause/play and close paths.
- Serialize durable persistence through `PlaybackStateWriter` on IO: one Room transaction for named queue rows +
  legacy queue mirror, SharedPreferences committed on IO, ordered barrier for direct active-queue writes.
- Store the shuffle state/order with its owning active named queue id and restore the authoritative active named
  queue snapshot (rows, resume index/position, repeat, shuffle flag/order) with legacy `QueueEntity` only as a
  fallback; repair stale/missing bindings.
- Complete explicit queue-command futures (block move/special shuffle/switch) after the durable commit.
- Keep existing behavior/defaults for everything else; no Room schema change.
