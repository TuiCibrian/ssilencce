# DOCS_DELTA — queue-order-switch-fw12d

Worker: `queue-order-switch-fw12d` (RUN 12 fix wave 4). No maintained docs files were edited in
this worktree. Room stays v12; no schema, preference, dependency, version or test change. No new
ADR. English string added only in `values/strings.xml`.

## Root causes (measured on ssilencce-mcp, silent rules)

1. **Active preference flips before the timeline is accepted.** `PlaybackService.switchNamedQueue`
   writes `ACTIVE_NAMED_QUEUE_ID` before `setMediaItems` / shuffle. `PlayerViewModel`'s preference
   listener updates `activeNamedQueueIdFlow` synchronously, and `QueueScreen` computes
   `viewingActiveQueue = viewedQueueId == null || viewedQueueId == activeNamedQueueId`, so it
   immediately renders the old `playQueue` rows under the new queue name until `onGenerateQueue`
   publishes the target timeline ~0.5–1.0 s later. Measured before fix: browsed `All songs` ->
   Resume showed `viewingActive=true active=All songs` with departed 3-row queue
   `138,348,337`; browsed `Music` -> Resume showed departed shuffled `All songs` rows
   `138,409,367,...` for ~0.56 s; active `Sub Two` -> `Beta Album` chain switch showed old
   `[138,348,337]` rows for ~0.44 s.
2. **Queue generation could publish intermediate snapshots.** `onGenerateQueue` launches a pass
   per player event, waits on `queueMutex`, captures the timeline, does repository IO and then
   publishes without re-checking that the player timeline, shuffle order/state or named queue
   binding stayed the same during IO. A switch emits several timeline/shuffle events; earlier
   passes could publish unshuffled or partly applied orders before the final shuffled/optimized
   order.
3. **Browsed queue id stayed pinned after activation.** After selecting a saved queue from the
   selector and activating it, `viewedQueueId` kept that id. A later active switch (for example
   chain Next, library play-all or a newly created queue) made `viewingActiveQueue` false and kept
   showing the old browsed snapshot `Not playing` instead of the new active timeline. Measured
   before clearing: after browsed `All songs` Resume then chain Next to `Rock`, the screen showed
   browsed `All songs` with `viewingActive=false`.
4. **In-place special shuffle used two commands.** `applyQueueOrderInPlace` sent
   `SET_SHUFFLE_STATE Off`, awaited it, then sent `MOVE_QUEUE_BLOCK`, which can render the
   unshuffled timeline order between the two emissions before the criterion reorder arrives.
5. **Shuffled saved-queue resume order.** A saved queue with `shuffle_enabled=true` displays its
   stored order while browsed (`Not playing`), but resuming generates a new fixed shuffle order.
   Rendering the stored preview or departed rows until the accepted timeline is what produced the
   visible reorder on Resume.

## What changed

- `ui/screen/player/PlayerViewModel.kt`
  - Added `queueTimelineQueueIdFlow` (id of the named queue whose timeline produced `queueFlow`)
    plus `pendingQueueBinding`: when `ACTIVE_NAMED_QUEUE_ID` changes to an id different from the
    published timeline id, queue generations wait for the matching timeline event instead of
    tagging departing rows with the new id. The flag clears on `EVENT_TIMELINE_CHANGED` (or when
    the preference rolls back to the bound id).
  - `onGenerateQueue` captures the active queue id with the timeline snapshot, skips passes while
    a binding is pending, and before publishing verifies the timeline identity, window count,
    shuffle enabled flag, resolved shuffle state/mode and active queue id; a pass invalidated by
    any of those during IO returns without publishing and the event-queued retry publishes only
    the settled state. Empty timelines also update the bound id.
  - `loadNamedQueueBrowser` now returns the saved queue's `shuffleEnabled` on `NamedQueueBrowser`.
  - `applyQueueOrderInPlace` sends one `MOVE_QUEUE_BLOCK` carrying `EXTRA_SHUFFLE_STATE=Off`
    (moves may be empty when only shuffle is cleared), removing the separate two-step
    `SET_SHUFFLE_STATE` + move sequence.
- `playback/PlaybackService.kt`
  - `MOVE_QUEUE_BLOCK` accepts an optional `Playback.EXTRA_SHUFFLE_STATE`; when present it applies
    `setShuffleState(...)` and the moves in the same service command (allowing an empty move list
    when shuffle state alone is requested). This removes the intermediate unshuffled emission for
    in-place special shuffle while preserving the existing move/stop-after/position remap.
- `ui/screen/queue/QueueScreen.kt`
  - Collects `queueTimelineQueueIdFlow`; computes `activeTimelinePending` when the shown active
    queue id differs from the id that produced `playQueue`.
  - While pending, active rows never fall back to the departed `playQueue`: a shuffled target (or
    a direct active switch/chain with no browsed snapshot) shows the loading state (`Loading
    queue…` in header, existing spinner in the list, empty row list); an unshuffled browsed resume
    bridges the already-shown stored rows key-for-key because they are exactly the accepted
    timeline order, then the active timeline replaces them without changing order/scroll.
  - Row actions, drag, selection, swipe, locate and auto-locate are gated while
    `activeTimelinePending`; header position uses the bridged resume row while pending; activation
    fade waits for the loading state to clear.
  - When a browsed queue becomes the accepted active queue, `viewedQueueId` resets to `null` so
    later active switches follow the active timeline instead of the old browsed snapshot.
  - Legacy header shows `queue_timeline_loading` while loading; Aurora header takes a `loading`
    flag and shows the same label instead of `0 / 0` and `0:00`.
- `data/model/NamedQueueBrowserEntry.kt`
  - `NamedQueueBrowser` gains `shuffleEnabled: Boolean = false`.
- `res/values/strings.xml`
  - Added `queue_timeline_loading` = `Loading queue…` next to `queue_empty_title`.

## Decisions

- **Loading vs bridge:** Direct active switches and shuffled-target resumes wait behind a short
  loading state (no stale departed rows, no stored-order flash for shuffled targets). An
  unshuffled browsed resume keeps the already-visible stored rows as a bridge while pending,
  because the accepted unshuffled timeline is the same order (same row keys/positions), avoiding
  both a reorder and a scroll reset. This is the one visible difference between shuffle-off and
  shuffle-on resume.
- **Playback order unchanged:** No change to `setMediaItems`, shuffle order construction,
  `startIndex`, special play-all ordering, Replace/Merge logic or persisted queue rows; only
  publication timing and in-place special-shuffle command batching changed.
- **No DB/preferences changes:** All state lives in ViewModel flows/private flag and the existing
  `ACTIVE_NAMED_QUEUE_ID` preference; no new preference key and no Room bump.
- **New string:** `queue_timeline_loading` in `values/strings.xml`; no other locale files edited.
- **Not separately exercised on device:** Replace/Merge toggling and the in-place special-shuffle
  command were not individually re-measured after the baseline restore (lease released on time);
  randomize play-all was traced before the fix and uses the same `onGenerateQueue` stale-publish
  gate. These paths share the fixed publication filter and combined move command.

## Documentation updates for docs-sync (exact suggested bullets)

### docs/CODE_MAP.md

- `data/model/NamedQueueBrowserEntry.kt`: add to purpose/responsibilities that `NamedQueueBrowser`
  now also carries the saved queue's `shuffleEnabled` flag (`NamedQueueBrowser(entries, resumeIndex,
  shuffleEnabled = false)`) so the queue screen can decide whether the stored rows are the exact
  accepted playback order when resuming.
- `ui/screen/player/PlayerViewModel.kt`: add that the ViewModel exposes
  `queueTimelineQueueIdFlow` (the named queue id whose timeline produced `queueFlow`), holds a
  private `pendingQueueBinding` while the active-queue preference leads the controller timeline,
  skips queue generations while pending, rejects any `onGenerateQueue` pass whose timeline,
  shuffle state/mode, item count or active queue id changed during IO before publishing, returns
  `shuffleEnabled` from `loadNamedQueueBrowser`, and sends `MOVE_QUEUE_BLOCK` with
  `EXTRA_SHUFFLE_STATE=Off` as one command in `applyQueueOrderInPlace`.
- `playback/PlaybackService.kt`: note `MOVE_QUEUE_BLOCK` accepts an optional
  `Playback.EXTRA_SHUFFLE_STATE` and applies `setShuffleState` plus the block moves in one service
  command (empty move list allowed when only shuffle state is requested).
- `ui/screen/queue/QueueScreen.kt`: note it consumes `queueTimelineQueueIdFlow`, computes
  `activeTimelinePending` vs `activeNamedQueueId`, shows the loading state instead of departed
  `playQueue` rows, bridges unshuffled browsed rows key-for-key while pending, gates row
  interactions/locate/swipe during pending, renders `queue_timeline_loading` in both headers, and
  clears `viewedQueueId` once a browsed queue is accepted as active.
- `res/values/strings.xml`: no file-level entry needed; mention `queue_timeline_loading` only if
  the file's string catalogue is described.

### docs/FEATURES.md

- In the Queue section (named queues/queue switching), add a bullet: "Switching or resuming a
  saved queue never renders the departed queue's rows or an intermediate order: the list waits
  behind a short Loading queue… state until the accepted timeline arrives, unshuffled browsed
  queues keep their stored rows key-for-key, shuffled targets render the final shuffled order
  directly, and in-place special shuffle applies its criterion order in one step. Browsed queue
  views follow subsequent active switches once activated."

### docs/MISSING_FEATURES.md

- No change (no listed gap implemented by this fix).

### docs/agents/domain.md

- No ADR count change; add no architectural decision (no new ADR). If desired, note the queue
  timeline binding flow is an invariant in the existing queue-unify area, no new ADR.

### AGENTS.md

- In the `core/model/` condensed bullet, extend `NamedQueueBrowserEntry` to
  `NamedQueueBrowserEntry`/`NamedQueueBrowser` (resolved saved-queue rows with original queue index
  and saved `shuffleEnabled`).
- In the `ui/screen/player/` condensed bullet, after the named-queue CRUD description add:
  "queue generation publishes only a settled timeline tagged with its `queueTimelineQueueId`
  (preference changes wait for the matching timeline event), and in-place special shuffle sends
  shuffle-off plus moves in one service command."
- In the `ui/screen/queue/` condensed bullet add that the screen gates active renders on
  `queueTimelineQueueIdFlow` (loading or unshuffled bridge rows instead of stale departed rows).
