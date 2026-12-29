# DOCS_DELTA — fixer-queue-review-fw12d

Worker: `fixer-queue-review-fw12d` (RUN 12 fw12d focused source fixer for REVIEW B1).
Only `app/src/main/java/com/ssilencce/ui/screen/player/PlayerViewModel.kt` and this
openspec record were touched. No maintained docs, versions, tests, README, metadata,
contributor info, translated strings or git history were edited. Room stays v12; no new
preference, string, dependency or ADR.

## Root cause (REVIEW B1)

> [Queue order switch] Active-queue preference change without a player timeline event leaves
> `pendingQueueBinding` / `queueTimelineQueueId` permanently stale.

`PlayerViewModel`'s `ACTIVE_NAMED_QUEUE_ID` preference listener sets
`pendingQueueBinding = nextQueueId != _queueTimelineQueueId.value`, and `pendingQueueBinding`
was cleared only on `EVENT_TIMELINE_CHANGED`. Three paths changed the active-queue preference
without changing the player timeline, so no timeline event was emitted:

1. `saveCurrentQueueAs` (new name or replacing an existing saved queue) wrote the new entity id
   into `ACTIVE_NAMED_QUEUE_ID` and `_activeNamedQueueId`, but kept the old
   `_queueTimelineQueueId` and left `pendingQueueBinding = true`. Every later
   `onGenerateQueue` returned early at `if (pendingQueueBinding)`, and `QueueScreen`'s
   `activeTimelinePending = viewingActiveQueue && queueTimelineQueueId != activeNamedQueueId`
   stayed true forever: "Loading queue..." with empty rows and row actions, drag, swipe,
   selection and Locate disabled until an unrelated timeline mutation happened.
2. `renameNamedQueueInternal` with `replaceQueueId == active` removed `ACTIVE_NAMED_QUEUE_ID`
   and set `_activeNamedQueueId = null` without a timeline event. Even if pending were
   cleared, the old `_queueTimelineQueueId` kept `activeTimelinePending` true forever.
3. `openShuffle` called `bindSessionQueue`, which wrote `ACTIVE_NAMED_QUEUE_ID` and
   `_activeNamedQueueId = created.queue.id` before sending `SET_UNSHUFFLED_ORDER`. If the
   command failed, `setMediaItems` was skipped but the preference binding (and the newly
   created queue) stayed changed with pending set, leaving the old timeline bound under the
   new active id with no timeline event.

## What changed (exact B1 closure)

`app/src/main/java/com/ssilencce/ui/screen/player/PlayerViewModel.kt`:

- Added private `settleQueueBindingToLiveTimeline(player, queueId)`. It records
  `needsRefresh = pendingQueueBinding || _queueTimelineQueueId.value != queueId`, immediately
  sets `_queueTimelineQueueId.value = queueId` and `pendingQueueBinding = false`, and when the
  binding or pending state changed launches `onGenerateQueue(player)` so the queue flows are
  refreshed from the same live controller timeline. This settles a preference-only rebind
  without waiting for a nonexistent `EVENT_TIMELINE_CHANGED`; the launched generation reads the
  now-settled active id/prefs and publishes the live snapshot (no timer, polling or policy
  change). Real asynchronous queue switches are untouched: their preference writes still set
  `pendingQueueBinding` via the listener and still gate `onGenerateQueue`/`QueueScreen` until
  the matching timeline event clears it.
- `saveCurrentQueueAs`: after writing `ACTIVE_NAMED_QUEUE_ID` and `_activeNamedQueueId =
  entity.id` (both new-queue and replace-existing paths, after eviction bookkeeping), calls
  `settleQueueBindingToLiveTimeline(controller, entity.id)`. The saved snapshot came from the
  live controller, so the published timeline id now matches immediately and later generations
  run; replacing the already-active queue id is a no-op refresh when nothing was pending.
- `renameNamedQueueInternal`: the replace-active branch now compares `replaceQueueId` with
  `activeNamedQueueIdOrNull()` (covers the flow/preference fallback), removes
  `ACTIVE_NAMED_QUEUE_ID`, sets `_activeNamedQueueId = null`, and calls
  `settleQueueBindingToLiveTimeline(mediaController, null)`. That clears pending, binds the
  timeline id to `null` and regenerates from the live timeline so `activeTimelinePending`
  cannot stay stuck. The rename/remove-active semantics (active becomes null; no source queue
  adoption) are preserved.
- `openShuffle` / replaced `bindSessionQueue` with `createSessionQueueForShuffle`: the helper
  saves the outgoing active queue and creates the shuffle queue as before (including eviction
  cleanup/limit message) but returns the created queue id without touching
  `ACTIVE_NAMED_QUEUE_ID` or `_activeNamedQueueId`. `openShuffle` remembers the previous
  `shuffleModeEnabled`, enables shuffle, and awaits `SET_UNSHUFFLED_ORDER`. Only on
  `RESULT_SUCCESS` does it write the preference and `_activeNamedQueueId`, then call
  `setMediaItems`/`prepare`/`play`; that real asynchronous switch still gates behind
  `pendingQueueBinding` until the accepted timeline event. On failure it restores the previous
  `shuffleModeEnabled`, deletes the newly created queue off the main thread and emits `false`,
  so the active binding is neither changed nor pending and no orphan queue remains. Creation
  refusal still returns early with the existing limit message and no player/binding change.

## Decisions

- **Regeneration on settle:** `settleQueueBindingToLiveTimeline` triggers one
  `onGenerateQueue(player)` pass only when the timeline id or pending state changed, rather
  than relying solely on the old `queueFlow`. This also recovers an in-flight pre-rebind pass
  that is discarded by the existing `orderInputsChanged` check after the preference change,
  while a true async switch remains gated until its timeline event.
- **Rename replacing active:** kept the existing policy that the replaced active queue is
  removed from `ACTIVE_NAMED_QUEUE_ID` (active becomes null) instead of adopting the renamed
  source queue; only the binding/pending/regeneration state is reconciled, as REVIEW B1
  allows.
- **Shuffle command failure:** treated as failure (`emit(false)`) with shuffle mode restored
  and the just-created queue deleted. `SET_UNSHUFFLED_ORDER` is a service-read success command
  in normal play, so this path is defensive; eviction already committed inside the repository
  create transaction is not rolled back (same repository contract).
- **No QueueScreen edits:** `QueueScreen` already consumes `queueTimelineQueueIdFlow` and
  `activeNamedQueueIdFlow`; keeping the ViewModel binding coherent fixes loading/actions without
  changing selection, drag, repeat, Locate or swipe gating.

## Needed QA scenarios

1. **Save current queue — new name:** with an active queue loaded, open the Queues manager /
   Queue screen, Save current queue with a new name. Verify the new queue is active, the header
   shows its name, the row list stays populated (no persistent "Loading queue..."), and drag,
   block drag, selection, swipe removal/Undo, Locate and row actions remain enabled immediately.
   Then trigger a timeline change (play next queue, add/remove a row, play from library) and
   verify the Queue screen updates without remounting the screen.
2. **Save current queue — replace existing:** replace an existing saved queue (both a non-active
   target and the already-active target) from the manager. Verify the replaced queue content
   matches the live rows, the active binding settles immediately (no stuck loading), and
   source/play-again/summary bookkeeping matches the new active queue.
3. **Rename replacing active queue:** with queue A active, rename another queue B to A's name
   choosing Replace existing. Verify active becomes null per existing semantics, the queue screen
   is not stuck in "Loading queue..." (timeline id is null, rows remain visible/interactive
   according to the no-active-queue UI), and the renamed source queue is not inadvertently bound
   to A's old timeline. Verify a later timeline mutation updates the queue flow.
4. **openShuffle:** if exercised, verify success creates the shuffle queue, binds it active only
   after `SET_UNSHUFFLED_ORDER` success, and shows the shuffled timeline after the accepted
   event. For failure injection (e.g. command rejection/unavailable controller), verify
   `ACTIVE_NAMED_QUEUE_ID`/active flow remain on the old queue with no pending binding, shuffle
   mode is restored, the new queue is removed from the saved list, and the result is `false`.
5. **True async switch regression:** browsed unshuffled queue Resume, browsed shuffled queue
   Resume, chain First/Previous/Next, library play-all/Replace/Merge, delete-active-queue switch
   and in-place special shuffle must still gate behind the accepted timeline (Loading queue...
   or key-for-key unshuffled bridge) and preserve playback/shuffle order, drag, repeat badges,
   selection, Locate, swipe/Undo and no unnamed active queue.

## Documentation updates for docs-sync (exact suggested text)

### docs/CODE_MAP.md

Replace the `ui/screen/player/PlayerViewModel.kt` fw12d bullet with the same text plus:

> Preference-only active-queue rebinds settle immediately instead of waiting for a timeline
> event: `settleQueueBindingToLiveTimeline` publishes the new `queueTimelineQueueId` and clears
> `pendingQueueBinding`, then regenerates from the same live controller timeline; it is called
> after `saveCurrentQueueAs` binds the new/replaced queue and after a rename that replaces and
> removes the active queue (binding `null`). `openShuffle` creates its shuffle queue through
> `createSessionQueueForShuffle` without binding it active, binds
> `ACTIVE_NAMED_QUEUE_ID`/`activeNamedQueueIdFlow` only after `SET_UNSHUFFLED_ORDER` succeeds
> (true async switches still wait for the accepted timeline event), and on failure restores
> the previous shuffle mode, deletes the new queue off the main thread and emits `false`.

### docs/architecture/ADR-082-queue-manual-order-and-browse.md

Append to the **Queue presentation is atomic (run-12 fw12d)** bullet:

> Preference-only rebinds that leave the player timeline untouched (Save current queue as new
> or replaced, and rename replacing and removing the active queue) settle the timeline binding
> and pending flag immediately and regenerate from the same live timeline instead of waiting
> for a timeline event; failed shuffle-order commands leave no changed or pending active
> binding and remove their newly created queue.

### docs/FEATURES.md

Append to the Section 1 **Atomic queue presentation** bullet:

> Saving the current queue (new or replaced) or renaming a queue while replacing the active one
> settles the live timeline binding immediately, so the queue screen stays interactive and
> never remains on Loading queue...; true asynchronous queue switches still wait for the
> accepted timeline, and a failed shuffle-order command keeps the previous active queue and
> restores shuffle mode.

### docs/MISSING_FEATURES.md

- No change (no listed gap implemented; bug fix only).

### docs/agents/domain.md

- No change (ADR count unchanged; no new ADR).

### AGENTS.md

- No change required; the condensed `ui/screen/player/` bullet describes named-queue CRUD and
  the queue binding is covered in `docs/CODE_MAP.md` and ADR-082. If desired, append to the
  `ui/screen/player/` bullet after the named-queue CRUD wording: "preference-only active-queue
  rebinds (Save current queue, rename replacing the active queue) settle the timeline binding
  immediately, while `openShuffle` binds its new queue only after `SET_UNSHUFFLED_ORDER`
  succeeds."

## Verification

- Format: `scripts/ktlint.ps1 format` and `scripts/ktlint.ps1 check` on `PlayerViewModel.kt`
  passed (`git diff --check` clean).
- Compile gate: shared gate with `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin`. First invocation hit a
  transient Kotlin compiler `OutOfMemoryError: Java heap space` on github/playstore (fdroid
  compiled); retry passed with **BUILD SUCCESSFUL, exit 0** (`compilePlaystoreDebugKotlin` and
  `compileGithubDebugKotlin` executed, `compileFdroidDebugKotlin` UP-TO-DATE; log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\fixer-queue-review-fw12d.log`).
- Focused self-review vs `.orchestra/PATCH_BASE`
  (`3601a622b13a825471c62f6e3fc961313ee37ba1`): only `PlayerViewModel.kt` (+45/-11) and the
  new `openspec/changes/fixer-queue-review-fw12d/` files differ; no debug code, unused
  imports or unrelated edits.
- Source-only; no device/adb/emulator used (no lease granted to this worker), no internal
  subagents.
