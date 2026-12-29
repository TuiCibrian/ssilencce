# Tasks — fixer-queue-review-fw12d

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`, `AGENTS.md` and
      `openspec/changes/review-fw12d/REVIEW.md` (B1 only).
- [x] Audit every `ACTIVE_NAMED_QUEUE_ID` write and pending/timeline binding path in
      `PlayerViewModel` and its consumers.
- [x] Add immediate live-timeline binding settle + regeneration for preference-only
      Save current queue new/replace paths.
- [x] Reconcile rename replacing the active queue (active id removal) by settling the
      timeline binding to null and regenerating the same live timeline.
- [x] Defer `openShuffle` active preference binding until `SET_UNSHUFFLED_ORDER` succeeds
      and clean up (restore shuffle mode, delete new queue, no binding change) on failure.
- [x] Format `PlayerViewModel.kt` with `scripts/ktlint.ps1` and verify ktlint check.
- [x] Run the shared three-flavor compile gate
      (`:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
      `:app:compilePlaystoreDebugKotlin`) to green.
- [x] Focused self-review of the diff vs `.orchestra/PATCH_BASE`.
- [x] Write proposal, tasks, `DOCS_DELTA.md` (root cause, closure, docs, QA scenarios) and
      `STATUS`; no maintained docs, version, test, metadata, README, contributor, translated
      string or git history changes.
