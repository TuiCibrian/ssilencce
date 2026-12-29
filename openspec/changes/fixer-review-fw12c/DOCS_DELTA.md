# DOCS_DELTA — fixer-review-fw12c

## Root causes (review findings)

1. **Tags screen main-thread library load (High).** `TagsViewModel.refresh()` ran on
   `viewModelScope` (Main); after `ExtraTagsIndex.refresh()` (which already queried
   `repository.allSongs()` on IO), it called `repository.allSongs()` again on Main
   (MediaStore query + sort) and built/sorted every tag group on Main. Fix:
   `ExtraTagsIndex.refreshWithSongs()` returns the snapshot with the songs list already
   loaded by the refresh (one library query); `TagsViewModel` runs refresh +
   `buildGroups()` in `withContext(Dispatchers.Default)` with cancellation checks, then
   publishes `_state` on Main.
2. **Play next under fixed shuffle used timeline comparisons (High).** `playItemAfterCurrent`
   compared `fromIndex` (timeline index) with `currentMediaItemIndex` to decide
   above/below, and `playAfterCurrentSong` compared `existingIndex < currentIndex`; under
   shuffle the displayed order (`QueuePosition`) differs from timeline order, so rows took
   the wrong branch and moved to the wrong target. Fix: both derive above/below from
   displayed positions (`itemPosition > position.current`,
   `displayExisting > displayCurrent`) and compute the timeline target as
   `position.getIndexForPosition(insertionPosition)` (current display position when the
   row is above current, next display position when below), including a fallback to the
   old timeline logic only if the position mapping is stale/unavailable. This makes
   `ImprovedShuffleOrder.cloneAndMove` place the moved row immediately after current in
   the shuffled order while keeping every other row's relative order; current playback
   and the timeline-change named-queue persistence are unchanged. Randomize/normal have
   an identity position mapping, so the same formula reproduces the previous behavior.
   Play next remains enabled under shuffle.
3. **Shown non-active saved queue index domains (Medium).** Displayed/effective indices
   diverge from persisted `order` indices when missing songs are skipped (and filtering
   changes list indices). `QueueScreen` now resolves non-active Play next, row tap
   (`playNamedQueueSong`), menu Remove from queue and swipe remove/undo strictly through
   the displayed row key -> `viewedQueueRows.indexByKey[key]` =
   `NamedQueueBrowserEntry.queueIndex` (no fallback to a displayed index); the menu's
   item index and `queueRowCurrentIndex` (stored `resumeIndex`) stay in the same stored
   index domain. Active queue behavior keeps `effectiveIndex`/`position.current`.
4. **Backoff-orphaned active download stages (Medium).** `reconcileActiveStages()`
   filtered orphaned active rows by `nextAttemptAt <= now`, so when paused, Wi-Fi
   blocked or host lost, a persisted active stage left in retry backoff was never
   normalized to `Queued` and kept rendering as an active download. The filter is
   dropped for the `!canRunNow` path; all non-running active stages reset to `Queued`
   with `nextAttemptAt = 0`, progress/error cleared, re-read and persisted under
   `claimMutex` so running claims are never overwritten. Retry attempts/backoff for
   jobs that can run are untouched, and existing retry semantics are preserved.
5. **Custom-tag verification failure backup/index (Medium).** In batch mode a
   custom-only write that saved bytes but failed read-back produced `FAILED`, which
   `holdsChanges` excluded from undo and from `extraTagsIndex.invalidateSongs/refresh`;
   the single write path also invalidated only on `isSuccess`. Fix: `FileWriteReport`
   gains `bytesChanged` (copied from `WroteFile.bytesChanged`); when the text/custom
   read-back status is `FAILED` after bytes were written, `MetadataWriter.writeOneFile`
   restores the journal backup automatically (`detail = "rolled_back"`, retaining the
   per-field/custom verification results; rollback failure reports `"rollback_failed"`
   and keeps the journal entry); `holdsChanges` includes `FAILED && bytesChanged`, so a
   failed-restore file stays undoable while a successfully restored/discarded backup is
   not offered for undo. `BatchTagEditorViewModel` invalidates/refreshes every file with
   `holdsChanges || bytesChanged` and likewise invalidates all readable selection ids
   on write cancellation/error. `MetadataWriter.WriteResult` exposes `touched` contents
   (files whose descriptor was opened for a write, including exception paths) and
   `TagEditorViewModel` invalidates/refreshes those ids on any attempt, not only on
   `isSuccess`.

## docs/CODE_MAP.md

- `data/local/tags/ExtraTagsIndex.kt` — **Outputs:** add `refreshWithSongs(): RefreshResult(snapshot, songs)` returning the snapshot and the song list already loaded on IO; `refresh(): Snapshot` delegates to it (one `repository.allSongs()` query per refresh, cancellation checked every 32 songs).
- `ui/screen/tags/TagsViewModel.kt` — **Responsibilities:** call `extraTagsIndex.refreshWithSongs()` and `buildGroups()` inside `withContext(Dispatchers.Default)` with cancellation checks; publish `_state` on Main; no `repository.allSongs()` call on Main.
- `ui/screen/player/PlayerViewModel.kt` — **Responsibilities:** `playItemAfterCurrent`/`playAfterCurrentSong` decide above/below from displayed positions (`position.current`, `position.getPositionForIndex`) and compute the move target with `position.getIndexForPosition(insertionDisplayPosition)` so Play next lands directly after current under fixed shuffle, normal and Randomize; timeline fallback only when position mapping is stale; rows keep relative shuffled order.
- `ui/screen/queue/QueueScreen.kt` — **Responsibilities:** `playNextQueueSong(songKey)` resolves active display index via `queueIndexByKey` and shown non-active stored index strictly via `viewedQueueRows.indexByKey[songKey]`; non-active row tap, menu Remove from queue and swipe remove/undo resolve stored index from the same key map; menu item index and `queueRowCurrentIndex` stay in one index domain (effective/display for active, stored `NamedQueueBrowserEntry.queueIndex`/stored resume index for shown saved queue).
- `src/downloads/.../WorkDownloadManager.kt` — **Responsibilities:** `reconcileActiveStages` when paused/Wi-Fi-blocked/host-lost resets all orphaned active stages (including rows with future `nextAttemptAt` retry backoff) to `Queued` with `progress=0`, `error=null`, `nextAttemptAt=0`; re-checks and persists each under `claimMutex` skipping ids in `runningJobs`.
- `core/model/tag/TagEditReport.kt` — **Responsibilities:** `FileWriteReport` gains `bytesChanged: Boolean` (default false); `holdsChanges` also true for `FAILED && bytesChanged` so files that changed bytes but failed read-back are undoable when the journal backup remains.
- `data/local/MetadataWriter.kt` — **Responsibilities:** batch `writeOneFile` on a `FAILED` text/custom read-back restores the journal backup (`rolled_back`; `rollback_failed` keeps the backup/undo entry; verification results retained; cover status reset after restore); `writeBatch` copies `WroteFile.bytesChanged` into each `FileWriteReport`; single `write` `WriteResult` exposes `touched: List<EditTarget.Content>` for files whose descriptor was opened.
- `ui/screen/tageditor/BatchTagEditorViewModel.kt` — **Responsibilities:** after `writeBatch` invalidate/refresh `ExtraTagsIndex` for every report with `holdsChanges || bytesChanged`; on cancellation/unexpected error invalidate the readable selection ids before publishing error/rethrow.
- `ui/screen/tageditor/TagEditorViewModel.kt` — **Responsibilities:** after `MetadataWriter.write` invalidate/refresh `ExtraTagsIndex` for `writeResult.touched` song ids regardless of `isSuccess`.
- `MainModule.kt` — **Responsibilities:** `TagsViewModel` Koin registration drops the now-unused `repository` argument (`ExtraTagsIndex.refreshWithSongs()` supplies songs).

## docs/FEATURES.md

- No user-facing feature changes; behavioral corrections only (Tags screen remains incremental/off-main, Play next under shuffle, saved-queue Play next mapping, download stage reconciliation, tag-editor failure rollback/index refresh). No bullet update required beyond existing wording if desired: batch tag editor failed read-back now also auto-restores the journal backup and refreshes the shared tags index even for failed/rolled-back files.

## docs/MISSING_FEATURES.md

- No changes required.

## AGENTS.md / docs/agents/domain.md

- No changes required beyond existing summaries; optionally note `ExtraTagsIndex.refreshWithSongs()` returning the loaded songs for the Tags screen and `FileWriteReport.bytesChanged`/failed-write auto-rollback in the condensed code map.

## ADR

- No new ADR required (no architectural decision change; follows ADR-051 / ADR-086 intent).
