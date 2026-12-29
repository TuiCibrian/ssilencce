# Documentation delta for queue-browse

Apply these to the docs after merging. Do not copy this file itself into the docs.

## docs/FEATURES.md

### §1 Playback & Audio — update the **Queue screen** bullet

- Replace `The named-queue manager offers First/Previous/Next over one stable creation order (`createdAt ASC, id`)` with `The named-queue manager offers First/Previous/Next over the persisted manual order (new queues append in creation order)`.
- Replace `One active named queue, plus the remaining named queues; every queue can be saved, renamed, merged, deleted and switched with its own resume position.` with `One active named queue, plus the remaining named queues; every queue can be saved, renamed, merged, deleted and switched with its own resume position. Tapping a non-active queue opens a read-only browser while the current song keeps playing in the old queue; tapping one of its songs switches to that queue at that row through the existing atomic named-queue switch, while tapping the active queue opens the live queue screen.`
- Replace `A configurable **Queues** library category (hidden by default; enable it in Settings > Library) browses all named queues, marks the active queue with its song count, and offers save/rename/delete/switch actions.` with `A configurable **Queues** library category (hidden by default; enable it in Settings > Library) browses all named queues, marks the active queue with its song count, and offers save/rename/delete/browse actions. Its saved-queue list reorders by dragging a row handle with one commit on drop and reorderable edge auto-scroll, persists the manual queue-id order as a JSON preference (no Room change), appends newly created queues, prunes deleted/evicted ids and drives the First/Previous/Next chain; the in-player queues manager dialog shares the same order and row drag, and the 20-queue LRU eviction policy is unchanged. Named-queue backups carry an optional order index and older backups restore in archive order.`
- Add after the queue screen bullet: `Queue rows show scheduled "Play again" counts in a 26 dp logo-style ring at the cover's top-end corner (3 dp white stroke on a 72 % black translucent fill, overlapping outward), with tabular digits centred on both axes and `9+` above nine; the Now Playing chip is unchanged.`

## docs/MISSING_FEATURES.md

### §13 Queue screen — update the ssilencce line

- Replace `a 36 dp left drag handle for immediate reordering and key-based multi-select block drag` with `a 36 dp left drag handle for immediate reordering and key-based multi-select block drag, a separately drag-reorderable saved-queue list with a persisted manual order, and a read-only saved-queue browser that does not interrupt the current queue until a song is tapped`.

No queue gap is removed: the section already records the implemented unified named queues.

## docs/CODE_MAP.md

Add entries in the matching package sections:

- `data/local/repository/NamedQueueOrderStore.kt`
  - **Purpose:** Persist the user's manual saved-queue order outside Room.
  - **Responsibilities:** One JSON list of queue ids in the default preferences, a `StateFlow` of that order, append/appendAll/remove/retainAll/replace, and `NamedQueueOrderPolicy.applyOrder()` to overlay the order on `NamedQueueSummary` lists (unknown ids ignored, missing queues appended in DAO order).
  - **Inputs:** Queue ids from `NamedQueueRepository`, drag commits and backup restore.
  - **Outputs:** Ordered ids and ordered summaries.
  - **Dependencies:** `SharedPreferences`, kotlinx.serialization, `NamedQueueSummary`.
  - **Consumed by:** `NamedQueueRepository`, `PlayerViewModel`, `BackupHelper`.
  - **Related files:** `NamedQueueRepository.kt`, `NamedQueueDao.kt`, `BackupEntryModels.kt`, ADR-076.
  - **Notes:** No Room schema change; the document is decoded on demand and a preferences restore is reflected through the registered listener.

- `data/model/NamedQueueBrowserEntry.kt`
  - **Purpose:** One resolvable row of a saved queue shown without switching playback.
  - **Responsibilities:** Pair the `Song` with its original `queueIndex` so a later switch starts at the tapped saved-queue position even when earlier media ids no longer resolve.
  - **Inputs:** `Song` and saved queue index.
  - **Outputs:** Plain data consumed by the queue browser.
  - **Dependencies:** `Song`.
  - **Consumed by:** `PlayerViewModel.loadNamedQueueSongs`, `QueueBrowseScreen`.
  - **Related files:** `QueueBrowseScreen.kt`, `PlayerViewModel.kt`, `NamedQueueRepository.kt`.
  - **Notes:** Not persisted.

- `ui/screen/queue/QueueBrowseFragment.kt`
  - **Purpose:** Navigation host for the read-only saved-queue browser.
  - **Responsibilities:** Read the `queueId` argument, host `QueueBrowseScreen` in the shared theme, apply status-bar/bottom-navigation insets and margins, and navigate up on Back.
  - **Inputs:** `queueId` navigation argument, activity-scoped `PlayerViewModel`.
  - **Outputs:** Compose host.
  - **Dependencies:** AbsMainActivityFragment, ComposeView, SsilencceTheme.
  - **Consumed by:** `graph_main` `nav_queue_browse`.
  - **Related files:** `QueueBrowseScreen.kt`, `QueuesFragment.kt`, `res/navigation/graph_main.xml`.
  - **Notes:** The destination is only reached from the Queues manager.

- `ui/screen/queue/QueueBrowseScreen.kt`
  - **Purpose:** Show a saved queue's songs without changing the active queue.
  - **Responsibilities:** Load rows off the main thread through `PlayerViewModel.loadNamedQueueSongs`, show name/count, hint that playback stays on the current queue, highlight the current row when this queue is active, show Play again badges, and start the queue at the tapped row.
  - **Inputs:** Queue id, named-queue summaries, active queue id, current song/playback state, per-queue Play again counters, `NamedQueueMessage`.
  - **Outputs:** `playNamedQueueSong(queueId, queueIndex)` calls, toast feedback, back navigation.
  - **Dependencies:** Compose Material 3, `AuroraDesign`, `MediaImage`, `AnimatedEqBars`, `ScheduledRepeatBadge`, `PlayerViewModel`.
  - **Consumed by:** `QueueBrowseFragment`.
  - **Related files:** `PlayerViewModel.kt`, `QueuesFragment.kt`, `NamedQueueBrowserEntry.kt`, `ScheduledRepeatIndicators.kt`.
  - **Notes:** Opening the screen performs no playback command; the first row tap uses the same `SWITCH_NAMED_QUEUE` path and `startIndex` override as the rest of the queue code.

Update existing entries:

- `data/local/repository/NamedQueueRepository.kt` — constructor now takes `NamedQueueOrderStore`; `summariesFlow()` combines the DAO summaries with the manual order; `orderedQueueIds()` prunes the order document and returns the manual order; new `reorder(orderedIds)` commits one drag result; `create`/`createOrReplaceByName` append the new id and remove an evicted id; `rename` removes a replaced target; `delete`/`deleteOthers` prune ids. The LRU eviction and naming rules are unchanged.
- `playback/NamedQueueChainPolicy.kt` — `orderedIds` is the persisted manual order (new queues append in creation order), not `createdAt ASC, id`.
- `data/local/room/NamedQueueDao.kt` — `summariesFlow()`/`summaries()` keep `created_at ASC, id ASC` as the deterministic base and fallback order; `NamedQueueRepository` applies the manual order on top. No query/schema change.
- `ui/screen/queue/QueuesFragment.kt` — manager rows open the active live queue or the non-active `nav_queue_browse` browser; the list uses `rememberReorderableLazyListState` + `ReorderableItem` with a leading drag handle, mirrors swaps locally, commits once on drop through `reorderNamedQueues`, and keeps the reorderable fallback. The old direct `switchToNamedQueueWithResult` row flow and per-row switching spinner are gone.
- `ui/screen/queue/QueueScreen.kt` — the in-player queues manager dialog gets the same drag handle, local mirror, one-commit-on-drop `reorderNamedQueues` and browse redirect (active row just dismisses the manager); the cover wrapper no longer clips the badge and `ScheduledRepeatBadge` is aligned to the cover's top-end and offset outward in both Aurora and classic rows.
- `ui/screen/queue/QueueFragment.kt` — supplies the `nav_queue_browse` navigation callback to `QueueScreen`.
- `ui/component/compose/playagain/ScheduledRepeatIndicators.kt` — `ScheduledRepeatBadge` is now a 26 dp ring with a 3 dp white border on a 72 % black fill, `9+` above nine, tabular digits, `includeFontPadding = false` and both-axis line-height trimming for perfect centring; `ScheduledRepeatChip` is unchanged.
- `ui/screen/player/PlayerViewModel.kt` — exposes `allPlayAgainCountsFlow`, `loadNamedQueueSongs(queueId)` and `playNamedQueueSong(queueId, queueIndex)`; `switchToNamedQueueInternal` accepts a start-index/position override and can suppress the success toast for a row tap. `reorderNamedQueues` persists the manager order.
- `util/BackupHelper.kt` — named-queue backup items include `orderIndex` from `NamedQueueOrderStore`; restore appends restored ids in `orderIndex` order (missing/older indices append in archive order).
- `util/backup/BackupEntryModels.kt` — `NamedQueueBackupEntry` gains optional `orderIndex: Int? = null`.
- `MainModule.kt` — registers `NamedQueueOrderStore` and passes it to `NamedQueueRepository`.
- `res/navigation/graph_main.xml` — new `nav_queue_browse` fragment with a `queueId` string argument.

## AGENTS.md

Repository Code Map updates:

- In the `data/` bullet, add: `NamedQueueOrderStore` (JSON manual saved-queue order in Preferences, combined by `NamedQueueRepository`; new queues append, deleted/evicted ids prune) and `NamedQueueBrowserEntry`.
- In the `playback/` Queue/persistence bullet, note that the named-queue chain follows the persisted manual order; new queues append.
- In the `ui/` bullet, note the `ui/screen/queue/QueueBrowseFragment`/`QueueBrowseScreen` read-only saved-queue browser and the drag-reorderable Queues manager list; mention the 26 dp Play again logo ring.
- In the `util/` bullet, note that named-queue backups carry an optional manual order index; older backups restore in archive order.

## docs/architecture/ADR-076 (clarification, no new ADR)

Append to ADR-076:

```
The visible order of saved queues is user-controlled without a Room change: a JSON list of queue
ids lives in the default preferences (`NamedQueueOrderStore`), new queues append, deleted/evicted
ids are pruned, and the queue-end chain consumes the same list. Queue order is presentation and
chain metadata only; queue ids, content, resume state and the 20-queue LRU policy stay unchanged.
Opening a non-active saved queue is a read-only browse and never binds it as the active timeline;
only a song tap performs the existing atomic switch.
```

## Decisions

- **The active queue keeps opening the live queue screen.** The brief says "tapping the active queue
  opens it as today"; routing it through the browser would add an unnecessary extra tap and hide the
  live playing-state controls.
- **The queue browser is a separate navigation destination.** It keeps the Queues manager list in the
  back stack, so hardware/gesture Back returns to the saved-queue list, and it avoids growing
  `QueueScreen` or `QueuesFragment` with a second mode.
- **Manual order is a Preference, not a Room column.** Room stays v11; the order document is tiny and
  is read on demand, so it also survives a settings restore that replaces `SharedPreferences`.
- **Backup order is optional.** `orderIndex` is nullable; older archives have no field and restore
  their entries in archive order, while new archives preserve the user's manual list.
- **The Play again badge uses the explicit 3 dp stroke.** The brief specifies "about 26 dp, white
  stroke ~3 dp" on a 72 % black fill; the logo's proportional stroke is therefore expressed as the
  requested fixed 3 dp so the digits stay readable at this size.
