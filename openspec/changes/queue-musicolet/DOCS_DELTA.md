# Documentation delta for queue-musicolet

Apply these to the docs after merging. Do not copy this file itself into the docs.

## docs/FEATURES.md

### §1 Playback & Audio — update the **Queue screen** bullet

- Replace `The named-queue manager offers First/Previous/Next over the persisted manual order (new queues append in creation order)` with `The queue-screen title dropdown opens the same dragged saved-queue selector used by the Queues manager; picking a queue shows its songs in place without changing playback, with a "Not playing" header state, a Resume selected queue action, and that queue's own counter and duration. Selecting the active queue returns to the live playing view. The named-queue manager offers First/Previous/Next over the persisted manual order (new queues append in creation order)`.
- Replace `Tapping a non-active queue opens a read-only browser while the current song keeps playing in the old queue; tapping one of its songs switches to that queue at that row through the existing atomic named-queue switch, while tapping the active queue opens the live queue screen.` with `The shown saved queue supports queue-local search, single-row drag reordering, swipe removal with Undo, the row overflow Remove from queue, and the header add-to-playlist, clear and rename actions; those edits write the saved queue through NamedQueueRepository and never touch the active playback timeline. Tapping one of its songs switches to that queue at that row through the existing atomic named-queue switch.`.
- Replace `A configurable **Queues** library category (hidden by default; enable it in Settings > Library) browses all named queues, marks the active queue with its song count, and offers save/rename/delete/browse actions.` with `A configurable **Queues** library category (hidden by default; enable it in Settings > Library) browses all named queues, marks the active queue with its song count, and offers save/rename/delete actions; tapping any row opens the queue screen with that queue shown in place.`.
- Replace `Every scrollable library list/grid, entity detail, Settings screen, queue screen and long sheet reserves one shared bottom inset: the animated mini player + bottom search field + navigation/More row + system navigation bar + 16 dp.` with `Every scrollable library list/grid, entity detail, Settings screen and long sheet reserves one shared bottom inset: the animated mini player + bottom search field + navigation/More row + system navigation bar + 16 dp. The Aurora queue screen reads the same helper but keeps only ~8 dp above that chrome, so its last song row is not followed by an extra empty margin.`.

### §1 Queue screen bullet — padding/last-row addition

- Replace `Aurora hosts the same full screen; other appearances retain the dialog.` with `Aurora hosts the same full screen; other appearances retain the dialog. The Aurora list bottom padding is the shared chrome padding minus 8 dp (about 8 dp of visible gap above the mini player/search pill/navigation row) instead of the shared 16 dp margin plus a second 16 dp list margin.`.

### §9 UI, Themes & System — empty/loading states bullet

- Replace `the queue manager, the queue browser, the setup folder picker` with `the queue manager, the setup folder picker`.

## docs/MISSING_FEATURES.md

### §13 Queue screen — update the ssilencce line

- Replace `a separately drag-reorderable saved-queue list with a persisted manual order, a read-only saved-queue browser that does not interrupt the current queue until a song is tapped,` with `a separately drag-reorderable saved-queue list with a persisted manual order, an in-screen queue selector that shows any saved queue without interrupting playback, in-place editing of the shown saved queue (search, drag, swipe/Undo and row removal), and a Resume selected queue action,`.

## docs/CODE_MAP.md

Delete these entries (the files no longer exist):

- `ui/screen/queue/QueueBrowseFragment.kt`
- `ui/screen/queue/QueueBrowseScreen.kt`

Update existing entries:

- `ui/screen/queue/QueueFragment.kt` — the dialog and the Aurora host read the optional `queueId` navigation argument and pass it to `QueueScreen(initialQueueId = …)`; a queue opened for browsing no longer auto-dismisses when the active playback queue is empty. The `ARG_QUEUE_ID` constant is shared with `QueuesFragment`.
- `ui/screen/queue/QueuesFragment.kt` — every saved-queue row now navigates to `nav_queue` with `queueId`, so the category opens the active queue normally and any other queue shown in the same screen; the old active/browse branch and `switchToNamedQueueWithResult` flow are gone from the row action.
- `ui/screen/queue/QueueScreen.kt` — add that the title dropdown selects the shown queue in place (`viewedQueueId`, `viewingActiveQueue`, `displayQueue`), loads a non-active queue off the main thread through `loadNamedQueueSongs`, shows a "Not playing"/song-count/duration header with a Resume selected queue action and a playing indicator in the selector, and routes row tap to `playNamedQueueSong`. Search, single-row drag, swipe/Undo, row removal and the header add-to-playlist/clear/rename actions edit the shown saved queue through `moveNamedQueueItem`/`removeNamedQueueItem`/`insertNamedQueueItem`/`clearNamedQueueItems`; multi-select block drag stays limited to the active playback queue. Note the Aurora list bottom padding is `bottomPadding - 8 dp` (+ locate-pill lift), and `queueEdgeBottomInset` follows that content edge.
- `data/local/repository/NamedQueueRepository.kt` — add `moveItem`, `removeItem`, `insertItem` and `clearItems`; each rewrites the stored item order in one Room transaction, keeps the stored resume item by media id, updates `updatedAt`, and never changes the active playback queue.
- `ui/screen/player/PlayerViewModel.kt` — expose `moveNamedQueueItem`, `removeNamedQueueItem`, `insertNamedQueueItem` and `clearNamedQueueItems` as `IO`-dispatched suspend calls for the in-place saved-queue view; `loadNamedQueueSongs` now also backs the queue screen (its old `QueueBrowseScreen` consumer is gone).
- `data/model/NamedQueueBrowserEntry.kt` — consumed by `PlayerViewModel.loadNamedQueueSongs` and `QueueScreen.kt` (replace the `QueueBrowseScreen` consumer).
- `res/navigation/graph_main.xml` — `nav_queue_browse` is removed; the `nav_queue` dialog declares the nullable `queueId` argument.
- Search the map for `nav_queue_browse`/`QueueBrowseScreen`/`QueueBrowseFragment` and remove any remaining references.

## AGENTS.md

Repository Code Map updates:

- In the `ui/` bullet (`queue/`), replace `read-only QueueBrowseFragment/QueueBrowseScreen saved-queue browser that switches only on a song tap` with `in-screen saved-queue selector (title dropdown, active playing indicator, "Not playing" header state, Resume selected queue) that shows and edits any saved queue in place, with search, drag, swipe/Undo and row removal; no separate browse destination`.
- In the `res/` bullet, replace `and nav_queue_browse destinations` with `(the queue destination supports an optional shown-queue id)`.
- In the `ui/screen/queue` description, note the Aurora queue list keeps ~8 dp above the floating chrome instead of the shared 16 dp margin.

## docs/architecture/ADR-082-queue-manual-order-and-browse.md (amendment, no new ADR)

- In **Context**, replace the last two sentences (`The manager also switched…active timeline.`) with: `The manager also switched the active queue as soon as a non-active row was tapped, which interrupted the current song just to inspect another saved queue. The user decision (2026-12-06) is Musicolet's behavior: the same queue screen shows any saved queue in place instead of opening a separate browser destination.`
- Replace the **Opening a non-active queue never switches playback** bullet with: `**The queue title selector shows any saved queue in place.** Picking a saved queue in the queue-screen title dropdown (or opening the Queues category row) sets a local shown-queue id; the screen loads that queue's rows off the main thread through PlayerViewModel.loadNamedQueueSongs, keeps playback on the active queue, and shows a "Not playing" state with the shown queue's count/duration and a Resume selected queue action. Selecting the active queue returns to the live view.`
- Replace the **A song tap is the only switch** bullet's `Tapping the active queue in the manager opens the live queue screen instead.` with `Selecting the active queue returns to the live queue screen.`
- Add after it: `**Edits on the shown saved queue never touch playback.** Search, single-row drag, swipe/Undo, row removal and the header add-to-playlist/clear/rename actions run through NamedQueueRepository item operations (move/remove/insert/clear); each rewrites the stored order and resume item in one Room transaction and updates updatedAt. Multi-select block drag remains an active-playback-queue feature.`
- In **Consequences**, replace `The browser is a separate destination, so hardware/gesture Back returns to the saved-queue list and QueueScreen/QueuesFragment do not grow a second mode.` with `The selector lives inside the queue screen, so there is no browse back-stack entry and the shown queue can be edited and resumed without leaving the screen; the trade-off is that QueueScreen now owns the shown queue id, loading and item-edit paths.`
- In **Related**, replace `openspec/changes/queue-browse/, openspec/changes/merger-ux9/,` with `openspec/changes/queue-browse/, openspec/changes/queue-musicolet/, openspec/changes/merger-ux9/,`.

## Decisions

- **In-place selector, not a second screen.** The queue title row remains the single entry point; its saved-queue sheet doubles as the drag-reorderable selector and the management surface. Row taps select, never switch playback.
- **Saved-queue edits are repository writes.** A non-active queue is not the live timeline, so edits use four new `NamedQueueRepository` item operations (move/remove/insert/clear) under the existing mutex and Room transaction; `updatedAt` refreshes drive the shown list. The active named queue continues to follow the playback service.
- **Multi-select block drag stays active-only.** The brief asks for drag reorder on the shown queue; saved-queue drag is single-row. Long-press selection would require a saved-queue block-move contract and is intentionally not enabled in the shown non-active view.
- **Padding keeps ~8 dp.** `floatingChromeBottomPadding()` already includes the shared 16 dp tap margin, so the queue subtracts 8 dp and drops its second 16 dp list margin; the animated locate-pill lift is added only while the pill is visible. No shared padding helper is changed, so IME and other screens keep their contract.
- **No Room bump.** All new state is UI state; saved-queue edits reuse the existing NamedQueueItemEntity rows.
- **Removed obsolete label.** `named_queue_browse_hint` existed only in `values/strings.xml` and is deleted; no other locale referenced it.
