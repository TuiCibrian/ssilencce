# ADR-082: Queue Manual Order and Shown Saved Queue

## Status

Accepted (run 9, 2026-12); clarified for run-12 fw12d selection mode and atomic timeline
presentation, and for preference-only active-queue binding settlement and failed
shuffle-command cleanup (factual sync after review-fw12d; no new decision). Clarified in run
12 fw12e: a row tap on a shown saved queue forces stored order with shuffle off and keeps the
shown stored rows bridged key-for-key while the switch is pending (Resume/chain still restore
the saved shuffle flag). Related decisions: ADR-041 (named queues and queue-local search),
ADR-045 (ordered queue snapshots), ADR-046 (await-before-binding switch), ADR-071
(source-named queues and the 20-queue cap) and ADR-076 (unified named queues). This ADR refines
the presentation order and the manager interaction of ADR-076; it does not change queue ids,
content, resume state or the LRU policy. The file name keeps the historical "-and-browse" suffix
for link stability; "browse" now means the in-screen shown queue.

## Context

The named-queue manager and the queue-end chain used one stable creation order
(`createdAt ASC, id`). Users can create up to 20 queues and want to arrange the saved-queue list
in their own order, but Run 9 forbids a Room schema bump, so the order cannot become a new column
or table. The manager also switched the active queue as soon as a non-active row was tapped,
which interrupted the current song just to inspect another saved queue. The user decision
(2026-12-06) is Musicolet's behavior: the same queue screen shows any saved queue in place
instead of opening a separate browser destination.

## Decision

- **Manual order is a preference document.** `NamedQueueOrderStore` keeps one JSON list of queue
  ids in the default preferences. New queues append in creation order, deleted and evicted ids
  are pruned, renamed replacement targets are removed, and `NamedQueueOrderPolicy.applyOrder()`
  overlays the list on `NamedQueueSummary` results: unknown ids are ignored and queues missing
  from the document append in DAO order. Room stays v11 and `NamedQueueDao` keeps
  `created_at ASC, id ASC` as the deterministic base and fallback order.
- **The chain consumes the same list.** `NamedQueueChainPolicy` follows the persisted manual
  order for First/Previous/Next and for the queue-end jump. Queue order is presentation and chain
  metadata only; queue ids, content, resume state and the 20-queue LRU eviction policy are
  unchanged.
- **The manager reorders by drag with one commit.** The Queues manager and the in-player queues
  manager dialog use a leading drag handle, mirror swaps locally while dragging and commit once
  on drop through `reorderNamedQueues`; the saved list keeps its existing edge auto-scroll and
  fallback. The list is not reordered by the act of opening a queue.
- **The queue title selector shows any saved queue in place.** Picking a saved queue in the
  queue-screen title dropdown (or opening the Queues category row) sets a local shown-queue id;
  the screen loads that queue's rows off the main thread through
  `PlayerViewModel.loadNamedQueueBrowser` (rows + stored resume index + saved `shuffleEnabled`),
  keeps playback on the active queue, and shows a "Not playing" state with the shown queue's
  count/duration and a Resume selected queue action. Selecting the active queue returns to the
  live view.
- **A song tap is the only switch.** Tapping a row calls `playNamedQueueSong(queueId,
  queueIndex)`; this performs the existing atomic named-queue switch (await the outgoing
  snapshot, bind the target, preserve or start the requested row) and starts at the tapped saved
  queue index. A row tap on a shown saved queue switches in the saved stored order at the
  tapped stored index with shuffle forced off, regardless of the saved queue's
  `shuffle_enabled` flag; the screen bridges the shown stored rows key-for-key and highlights
  the tapped stored row while the accepted timeline is pending. Resume selected queue, queue
  chain and delete-fallback still restore the saved `shuffleEnabled` flag (run-12 fw12e).
  Selecting the active queue returns to the live queue screen.
- **Edits on the shown saved queue never touch playback.** Search, single-row drag,
  swipe/Undo, row removal and the header add-to-playlist/clear/rename actions run through
  NamedQueueRepository item operations (move/remove/insert/clear); each rewrites the stored
  order and resume item in one Room transaction and updates `updatedAt`. Multi-select block drag
  remains an active-playback-queue feature. Simple selection mode (long-press, tap toggle,
  Select all, Cancel) and the shared rounded selected-row styling are also available on a shown
  saved queue without activating it (the selection bar hides its move hint there); switching
  the shown queue clears the selection. Every queue row uses `AuroraDesign.cornerRadius` and
  the same non-compact outer padding so selection never changes row height, and a selected
  currently playing row keeps the full-accent 2 dp stroke.
- **Queue presentation is atomic (run-12 fw12d).** `PlayerViewModel` exposes
  `queueTimelineQueueIdFlow` (the named queue id whose timeline produced `queueFlow`) and
  holds queue generations while the active-queue preference leads the controller timeline; a
  generation pass whose timeline identity/window count, shuffle enabled flag, resolved shuffle
  state/mode or active queue id changed during IO is discarded and retried from the settled
  event. `QueueScreen` computes `activeTimelinePending` so active views never render the
  departed queue's rows: direct switches and shuffled targets show a short **Loading queue…**
  state, while an unshuffled browsed resume bridges its already-shown stored rows key-for-key
  until the accepted timeline replaces them without changing order/scroll. Once a browsed
  queue is accepted as active, `viewedQueueId` resets to null so later active switches follow
  the active timeline. In-place special shuffle sends shuffle-off plus its block moves in one
  `MOVE_QUEUE_BLOCK` service command (`EXTRA_SHUFFLE_STATE`) instead of two emissions.
  Playback order, shuffle-order construction, `startIndex`, special play-all ordering,
  Replace/Merge semantics and persisted queue rows are unchanged. Preference-only rebinds
  that leave the player timeline untouched (Save current queue as new or replaced, and rename
  replacing and removing the active queue) settle the timeline binding and pending flag
  immediately and regenerate from the same live timeline instead of waiting for a timeline
  event; failed shuffle-order commands leave no changed or pending active binding and remove
  their newly created queue.
- **Backup keeps the order optional.** Named-queue backup entries gain an optional `orderIndex`;
  restore appends restored ids in that order and older archives without the field restore in
  archive order.

## Consequences

- The order document is tiny and read on demand; a settings restore that replaces
  `SharedPreferences` is reflected through the registered listener.
- The selector lives inside the queue screen, so there is no browse back-stack entry and the
  shown queue can be edited and resumed without leaving the screen; the trade-off is that
  `QueueScreen` now owns the shown queue id, loading and item-edit paths.
- A queue whose earlier media ids no longer resolve still switches at the intended saved row
  because `NamedQueueBrowserEntry` carries the original `queueIndex`, not only the resolved list
  position.
- No Room migration, no new table and no playback-persistence change are needed.

## Related

- `openspec/changes/queue-browse/`, `openspec/changes/queue-musicolet/`, `openspec/changes/merger-ux9/`,
  `openspec/changes/merger-feedback9/`, `openspec/changes/queue-select-shape-fw12d/`,
  `openspec/changes/queue-order-switch-fw12d/`, `openspec/changes/merger-queue-fw12d/`,
  `openspec/changes/fixer-queue-review-fw12d/`, `openspec/changes/docs-review-fw12d/`,
  `openspec/changes/play-from-list-fw12e/`, `openspec/changes/queue-drag-start-fw12e/`,
  `openspec/changes/fixer-drag-fw12e1/`.
- `docs/FEATURES.md` sections 1 and 7, `docs/CODE_MAP.md` named-queue entries, ADR-076.
