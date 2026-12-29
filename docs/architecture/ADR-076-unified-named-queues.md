# ADR-076: Unified Named Queues

## Status

Accepted (run 7b). Supersedes the separate "playing queue plus saved queues" model in
ADR-041 and the same-name replacement/in-place seek behavior in ADR-071. The named-queue
storage, switch, chain, playlist-sync, source-map, 20-queue cap and persistence decisions in
those ADRs remain in force where this ADR does not restate them. Clarified in run 12 fw12e
(single-song row taps replace the source queue in shown order with shuffle off; no new
decision). Related decisions: ADR-012
(queue persistence/restore), ADR-038 (position identity), ADR-045 (ordered snapshots and
session commands), ADR-046 (outgoing save before switch), ADR-056 (three-state shuffle) and
ADR-071 (automatic source queues).

## Context

Run 5 introduced automatic source-named queues but kept `QueueEntity` as a separate "playing
queue" plus named-queue snapshots. The run-7b user contract (Musicolet-like queues) removes
that distinction: the active playback timeline is always one of the named queues, there is no
"Playing queue" surface or fallback, and same-source playback must be predictable. The queue
must also survive the wave-2 library header, special shuffle, scheduled repeats and the
profile change without a second schema migration.

## Decision

- There is exactly one playback queue and it is always a named queue. `QueueEntity` remains
  the live timeline used by Media3 and `PersistentStorage`, but it is an implementation
  snapshot of the active named queue, not a user-visible second queue. The active binding
  stays in `active_named_queue_id`; the id→source map stays in the `named_queue_sources` JSON
  preference. No Room schema change is made for queue unification. The binding is authoritative
  and observed: `PlayerViewModel` mirrors writes to `ACTIVE_NAMED_QUEUE_ID` through its existing
  lifecycle-bound preference listener, so a service-driven queue-end chain and a ViewModel
  action publish the same active id to the queue title, queues browser, rename/remove actions
  and scheduled-repeat counters without recreating the activity.
- A source playback owns a stable `QueueSource.key` (type plus entity id/identifier), never
  a display name. Starting from a source reuses the queue whose source key matches; a null
  source creates a generic `Queue N` queue with no same-source semantics. A search queue is
  titled `Search: <query>`.
- Same-source updates are controlled by Settings > Playback > **When a queue for the same
  source exists**. `Replace` is the default and always rebuilds the target from the source's
  current content in the requested order, including when that source is already active.
  `Merge` keeps the existing target order and appends only source songs it lacks.
- The no-interruption rule is decided solely by the media id that is currently playing. If it
  is present in the resulting queue, its MediaItem identity, playhead and play/pause intent
  are preserved through the rebuild/switch (in-place timeline edits for the active queue, or
  a named-queue switch with the current index/position for another queue). If it is absent,
  the requested song is activated/started. A tapped song that is already in an edited active
  queue is not a preserve signal. This no-interruption rule applies to bulk source starts
  (play-all header, menu Play/Shuffle actions, external/Auto entries). An explicit single-song
  row tap is always a requested-song start: it replaces the source queue with the viewed list
  in shown order (Merge is not applied), ignores the currently playing song for preservation,
  turns shuffle off and plays from the tapped song at position 0 (run-12 fw12e; for the
  Play-only-this-song tap action the single song replaces the source queue the same way).
  Tapping a row of a shown non-active saved queue is covered by ADR-082.
- Every MediaSession timeline entry must have a named binding before it replaces the active
  timeline. `PlaybackService.onSetMediaItems` binds AAOS/Auto source paths, library-root
  intents and unrecognized external-controller requests to a source-keyed named queue;
  `CURRENT_QUEUE` requests keep the existing binding, and app-UID concrete-song requests that
  already match the bound queue are left alone. A refused automatic creation (20-queue limit
  with auto-delete-oldest off) aborts the request, surfaces the existing limit error and
  leaves the previous active queue, timeline and playback intent untouched. No unnamed
  playing queue is ever created as a fallback.
- **Add to queue** and **Play next** edit only the active named queue and never create one;
  without an active named queue they report the existing `queue_action_unavailable` message.
  Requested songs are deduplicated once in request order and form one block. Copies already
  in the queue are removed from their old positions (except the current occurrence, which
  stays in the timeline) and placed once in the block, reusing their MediaItem, so requested
  songs move instead of duplicating. Unrequested songs, including the current item, stay once
  in their existing relative order. Add appends the block at the end; Play next inserts it
  immediately after the current item, or starts at the current item's position and moves the
  current occurrence with `moveMediaItem` when the request includes it. The current item is
  never removed or re-added. With a saved-only empty timeline the same contract updates the
  saved queue and resume index, activates it paused and leaves shuffle/randomize mode alone.
- Deleting the active queue switches to the remaining queue with the greatest `updated_at`
  (most recently used), paused at its stored resume index/position. Deleting the last queue
  clears the timeline and closes the notification. Header/queues-browser rename rejects an
  existing name with `named_queue_name_duplicate`; the queue-manager row keeps its
  Keep both/Replace dialog through the suffixing path.
- The legacy separate playing queue is migrated once and idempotently: an active binding
  that still resolves wins; otherwise legacy `QueueEntity` rows are matched against an
  existing named queue by exact ordered media ids, and a `Recovered queue` is created when
  there is no match. The resume index/position are preserved and
  `legacy_playing_queue_migrated` is committed with the binding.
- Special shuffle modes reorder only the active named queue in place. The playing item keeps
  its identity, playhead and play/pause intent and becomes the first row; the remaining queue
  songs follow the selected criterion. The live shuffle/randomize order is turned off so the
  criterion order is the actual play order, and the reordered queue is persisted to the
  active named queue. No queue is created, replaced or switched, and only songs already in
  the queue are used.
- The H3 library play-all header applies its saved Off/Shuffle/Randomize mode through the
  unified queue path. A typed shuffle state is applied only after `openQueue` reports that
  this request actually accepted the source queue and that queue is still active; a refused,
  stale, superseded or cancelled request never changes the previous queue's mode.
- Scheduled "Play again" repeats are queue-local counters keyed by named queue id plus media
  id in a JSON preference. They survive restarts, are included in named-queue backups and
  the Settings backup, and are consumed once at the real end of the row (auto transition,
  repeat transition or queue end) so the same row restarts without adding timeline rows.
  Explicit stop requests (sleep timer, stop-after-this-song, stop position,
  load-next-and-pause) keep priority; Cast playback does not consume counters. This adds no
  Room schema change.
- Named-chain, repeat, A-B repeat, crossfade, Cast fallback, restore barrier, ghost
  filtering, widgets and manual creation-order queue listing keep their existing behavior.
  The 20-queue cap, 80-character names, LRU eviction policy and playlist-queue live sync are
  unchanged.

## Consequences

- The queue screen, queues browser, player overflow, lock screen and Android Auto queue node
  show the active queue name; there is no separate "Playing queue" row or label.
- Replace can rebuild the active timeline without interrupting playback because the current
  item is preserved by media id whenever it is present in the resulting queue. The requested
  song starts only when the currently playing item is absent from that queue; a different
  tapped song does not decide preservation. Merge never reorders existing rows.
- A failed automatic queue creation is now an explicit refusal rather than an unnamed
  fallback, so callers must treat the existing queue as authoritative.
- Add/Play next are deterministic and duplicate-free, but a request that includes the current
  item moves that occurrence rather than cloning it.
- Special shuffle no longer rebuilds a library-wide queue or restarts at position 0; users
  keep the queue they are already in.
- Play-again counters are local to a named queue and are pruned when the row/queue is
  removed, replaced or evicted. The same media id appearing twice in one queue shares one
  counter; no duplicate row is created.
- The profile change alone owns Room v11; queue unification and scheduled repeats remain
  schema-neutral.

## Related

- ADR-041 (named queues and queue-local search; separate playing-queue model superseded),
  ADR-045 (ordered snapshots), ADR-046 (await-before-binding switch), ADR-056 (shuffle),
  ADR-071 (automatic source queues; same-name replacement/in-place seek superseded),
  ADR-072 (System notification default).
- `openspec/changes/queue-unify/`, `openspec/changes/play-all-header/`,
  `openspec/changes/shuffle-inplace/`, `openspec/changes/play-again/`,
  `openspec/changes/play-from-list-fw12e/`, `openspec/changes/queue-persist-fw12e/`.
