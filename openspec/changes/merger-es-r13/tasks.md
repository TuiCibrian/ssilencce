# Tasks — merger-es-r13

- [x] Read `AGENT_PROTOCOL.md`, `BRIEF.md`, run-13 overrides, parent tree and patch files.
- [x] Apply `es-merge-r13.patch` with `git apply --3way`; preserve queue block-drag
      (`QueueBlockDragOverlay.kt`, `QueueReorderDrag.kt`, `QueueScreen.kt`) and all inherited
      `backup-big-videos-r13` / `np-nav-contrast-r13` changes.
- [x] Preserve Spanish `values-es/strings.xml`, removed `strings_part1..4.xml`, 11
      hardcoded-English fixes, picker entries and unchanged regional files.
- [x] Run `python openspec/changes/es-merge-r13/validate.py`: `RESULT: OK` (2150 values-es
      resources; 3212 base; 3065 covered; 147 justified skips; regional hashes unchanged).
- [x] ktlint check on the 11 es-merge Kotlin files passed (exit 0).
- [x] Receive coordinator-supplied `np-video-seek-r13.patch` after device restore and build
      release; apply with `git apply --3way` cleanly.
- [x] Preserve NP contrast, hidden/Navigation seeking, visible Aurora/legacy seek/thumb
      semantics and all queue/Spanish code; no Spanish additions needed (seek reused existing
      strings).
- [x] Re-run `openspec/changes/es-merge-r13/validate.py` on the combined merge: `RESULT: OK`.
- [x] Format touched Kotlin with ktlint CLI 1.8.0 (exit 0, no residual changes).
- [x] Run separate serial one-slot compile gates for `:app:compileGithubDebugKotlin`,
      `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin`: all BUILD SUCCESSFUL
      (exit 0).
- [x] Focused self-review; finalize `DOCS_DELTA.md`, `MERGE_REPORT.md`, `PROGRESS.md`, `STATUS`.
