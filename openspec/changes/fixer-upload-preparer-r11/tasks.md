# Tasks — fixer-upload-preparer-r11

- [x] Read QA C3.5 evidence (`case2-results.txt`, `case2-source-ffprobe.json`, latency and
      failure UI) read-only; do not touch the QA worker, device, mock or files.
- [x] Locate root cause with the pinned Media3 1.10.1 classes:
      `ChannelMixingMatrix.createForConstantPower(n, 1)` throws
      `UnsupportedOperationException` for n = 7 and 8; `AudioUploadPreparer` called it eagerly
      for 1..8 before `Transformer.start`.
- [x] Fix `AudioUploadPreparer.createMonoMixingMatrix`: Media3 constant-power matrix for
      1..6 channels; explicit equal-weight power-preserving matrix for 7..8 channels.
- [x] Preserve original-upload path, limits, threading, typed errors, stale cleanup and
      success/failure/cancel temp cleanup; no other source changes.
- [x] After coordinator released build: format touched Kotlin with
      `scripts/ktlint.ps1` (no changes needed).
- [x] Serial shared one-slot build gate: `:app:compileGithubDebugKotlin` (BUILD SUCCESSFUL),
      `:app:compileFdroidDebugKotlin` (BUILD SUCCESSFUL),
      `:app:compilePlaystoreDebugKotlin` (BUILD SUCCESSFUL).
- [x] Write proposal, tasks, FIX_REPORT, DOCS_DELTA and concise PROGRESS.
- [x] Focused self-review of diff vs `.orchestra/PATCH_BASE` (only `AudioUploadPreparer.kt`
      changed, 14 insertions/1 deletion; no debug code, unused imports or unrelated edits),
      finalize FIX_REPORT/tasks and write `DONE` to STATUS.
