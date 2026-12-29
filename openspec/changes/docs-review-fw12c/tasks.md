# Tasks — docs-review-fw12c

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`,
      `openspec/changes/fixer-review-fw12c/DOCS_DELTA.md` and `AGENTS.md`.
- [x] Verify the delta claims against the current source (ExtraTagsIndex,
      TagsViewModel, MainModule, TagEditReport, MetadataWriter,
      TagEditorViewModel, BatchTagEditorViewModel, PlayerViewModel,
      QueueScreen, WorkDownloadManager).
- [x] `docs/CODE_MAP.md`: apply precise per-file updates and correct stale
      run-12 summary bullets for all six fixer findings.
- [x] `docs/FEATURES.md`: add the brief failed-read-back auto-restore and
      shared tags-index refresh note; `AGENTS.md`: concise condensed-map note
      for `bytesChanged`/failed-verify auto-rollback and `refreshWithSongs()`.
- [x] One focused reference check (symbols exist; no stale old wording; no
      ADR/schema/version changes).
- [x] Run the two-slot three-flavor compile gate (docs-only; no Kotlin/KTS
      files touched).
- [x] Write `DOCS_DELTA.md` and `STATUS` (`DONE`).
