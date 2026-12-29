# fixer-review-fw12c — focused review fixes

## Why

The focused wave review (`REVIEW-initial.md`) found five actionable issues in changed
run-12 fw12c code: Tags off-main loading, Play next under shuffle, shown non-active
saved-queue Play next/index mapping, stale active download stages in backoff while work
cannot run, and custom-tag verification failure leaving modified bytes un-restored and
the shared tags index stale. Findings 1-2 are release blockers.

## What Changes

1. Tags screen: `ExtraTagsIndex.refreshWithSongs()` returns the refreshed snapshot together
   with the song list it already loaded; `TagsViewModel` runs refresh/grouping/sorting off
   the main thread (one library query), publishes state on Main and honours cancellation.
2. `PlayerViewModel.playItemAfterCurrent` and `playAfterCurrentSong` resolve above/below
   and move targets from displayed/effective positions via `QueuePosition`, so Play next
   puts the row directly after current under fixed shuffle as well as normal/Randomize
   while preserving every other row's shuffled order and existing timeline persistence.
3. Shown non-active saved queue: Play next, row tap and swipe removal/undo resolve stored
   indices strictly through `NamedQueueBrowserEntry.queueIndex` / key maps; resume-row
   comparison stays in the same stored index domain, so missing/filtered songs never move
   or remove the wrong stored row.
4. `WorkDownloadManager.reconcileActiveStages` resets every orphaned active stage to
   `Queued` when paused/Wi-Fi-blocked/host-lost, including rows inside retry backoff,
   under the claim lock so genuinely running claims are untouched.
5. Custom-tag write failures: batch writes that change bytes and fail read-back restore
   the journal backup automatically (rollback failure keeps the file undoable);
   `FileWriteReport` carries `bytesChanged`; failed/rolled-back batch files and single
   write attempts that touched bytes invalidate/refresh `ExtraTagsIndex`.
