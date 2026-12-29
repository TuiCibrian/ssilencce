# Tasks — fixer-review-fw12c

- [x] (1) `ExtraTagsIndex.refreshWithSongs()` returns snapshot + songs; `TagsViewModel`
  refreshes/builds groups off Main, updates state on Main, cancellation-safe.
- [x] (2) `PlayerViewModel.playItemAfterCurrent` / `playAfterCurrentSong` use displayed
  positions + `QueuePosition` target mapping for real shuffle without breaking
  normal/Randomize.
- [x] (3) `QueueScreen` shown non-active queue Play next / row actions resolve stored
  indices via key -> `NamedQueueBrowserEntry.queueIndex`; resume comparison consistent.
- [x] (4) `WorkDownloadManager.reconcileActiveStages` drops `nextAttemptAt <= now` filter
  when work cannot run and protects running claims under `claimMutex`.
- [x] (5) Batch custom-tag verification failure auto-restores journal backup (or stays
  undoable), `FileWriteReport.bytesChanged`, index invalidation/refresh for touched files
  in batch and single writes.
- [x] Format touched Kotlin/KTS files.
- [x] Run shared two-slot build gate with github/fdroid/playstore Kotlin compile tasks.
- [x] Self-review diff against `.orchestra/PATCH_BASE`, write DOCS_DELTA and STATUS.
