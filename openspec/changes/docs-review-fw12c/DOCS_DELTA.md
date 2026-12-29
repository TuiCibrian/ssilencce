# DOCS_DELTA — docs-review-fw12c

Applied the `fixer-review-fw12c` DOCS_DELTA to the maintained docs only. The
root causes are documented in `openspec/changes/fixer-review-fw12c/DOCS_DELTA.md`.

## Applied

- `docs/CODE_MAP.md` per-file entries updated:
  - `core/model/tag/TagEditReport.kt` — `FileWriteReport.bytesChanged`,
    `FAILED && bytesChanged` in `holdsChanges`, file-status list.
  - `data/local/MetadataWriter.kt` — failed text/custom read-back auto-restore
    (`rolled_back`/`rollback_failed`, verification retained, cover status
    reset), `WroteFile.bytesChanged` propagation, single-write
    `WriteResult.touched`.
  - `MainModule.kt` — `TagsViewModel` registration takes only `ExtraTagsIndex`.
  - `ui/screen/player/PlayerViewModel.kt` — displayed-position Play next for
    fixed shuffle/normal/Randomize with stale-mapping timeline fallback.
  - `ui/screen/queue/QueueScreen.kt` — active `queueIndexByKey` vs shown
    non-active stored `viewedQueueRows.indexByKey[key]` for Play next, row tap,
    menu remove and swipe remove/undo; one stored index domain.
  - `data/local/tags/ExtraTagsIndex.kt` —
    `refreshWithSongs(): RefreshResult(snapshot, songs)` and delegating
    `refresh()`.
  - `ui/screen/tags/TagsViewModel.kt` — `refreshWithSongs()` + `buildGroups()`
    on `Dispatchers.Default`, main-thread `_state` publication.
  - `ui/screen/tageditor/BatchTagEditorViewModel.kt` — invalidate/refresh for
    `holdsChanges || bytesChanged` and readable selection ids on cancel/error.
  - `ui/screen/tageditor/TagEditorViewModel.kt` — invalidate/refresh
    `writeResult.touched` ids regardless of `isSuccess`.
  - `src/downloads/.../WorkDownloadManager.kt` — `reconcileActiveStages` resets
    all orphaned active stages including future `nextAttemptAt` backoff under
    `claimMutex`, skipping running ids.
- `docs/CODE_MAP.md` stale run-12 summary bullets corrected to match the same
  fixes (TagEditPlan/TagEditReport, MetadataWriter/TagWriteVerifier,
  MainModule, tag editors, QueueScreen, PlayerViewModel, WorkDownloadManager).
- `docs/FEATURES.md` — batch tag editor and custom-tags bullets note that a
  failed read-back after bytes were written auto-restores the journal backup
  and refreshes the shared tags index.
- `AGENTS.md` — condensed `data/local/` summary notes
  `FileWriteReport.bytesChanged`/failed-verify auto-rollback and
  `refreshWithSongs()`.

## Not changed

- `docs/MISSING_FEATURES.md` — no user-facing gap changes.
- `docs/agents/domain.md`, ADRs — no new architectural decision; ADR count,
  Room v12 schema and version unchanged.
- No feature source, Kotlin/KTS files, README, metadata, contributor info,
  unrelated docs, locale files or tests edited.

## Decisions

- Kept the delta's existing direct wording and updated only contradictions in
  the run-12 section so the per-file and summary entries stay consistent.
- Docs-only change; no build artifact or device verification was needed beyond
  the protocol compile gate.
