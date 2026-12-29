# Tasks

- [x] Read protocol/brief and locate the existing block-drag implementation and its documented
      edge-hold limitation.
- [x] Create openspec change proposal/tasks.
- [x] Add pure block-drag preview geometry helpers in `QueueReorderDrag.kt`.
- [x] Add bounded floating block-drag overlay in `QueueBlockDragOverlay.kt`.
- [x] Hoist block-drag pointer gesture to the stable queue `LazyColumn` with handle bounds
      hit-testing; handle release/cancel only.
- [x] Hide in-list selected rows while the overlay preview owns the block visuals.
- [x] Format touched Kotlin and compile github/fdroid/playstore through the one-slot gate (all green)
      plus own measurement APK (`:app:assembleGithubDebug`).
- [x] One focused diff self-review, DOCS_DELTA, PROGRESS.
- [x] Device lease: pre-fix repro on RUN11 APK (120-row fixture, edge hold cancels with selection
      retained and order unchanged), own measurement APK 120-row block drag bottom direction
      (0->64, overlay visible, selection clear), top direction (19->1, overlay visible, selection
      clear), and regression smoke checks: single-row drag, compaction/anchor, swipe removal +
      Undo, queue search, current-song remap, stop-after remap, saved-queue view, idle CPU/no
      polling.
- [x] Exact baseline restore (raw+logical+APK+settings+library), guest sync, graceful helper stop,
      actual emulator/qemu exit, DEVICE_RELEASED with baseline_restored=true emulator_stopped=true,
      QA_REPORT and STATUS DONE.
