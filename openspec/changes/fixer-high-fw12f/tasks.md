# Tasks — fixer-high-fw12f

- [x] Read `.orchestra/BRIEF.md`, `.orchestra/AGENT_PROTOCOL.md`, `openspec/changes/review-fw12f/REVIEW.md`;
      confirm H1 is the only HIGH/blocker and the fix is limited to `VideoNavigationLayout`.
- [x] Replace `BoxWithConstraints(` with `Box(` in `VideoNavigationLayout`
      (`app/src/main/java/com/ssilencce/ui/screen/lyrics/VideoOverlayLyrics.kt`); keep the
      `BoxWithConstraints` import for `SyncedNavigationLyrics`; no other source changes.
- [x] Format touched Kotlin with `scripts/ktlint.ps1 format` (ktlint 1.8.0); `check` clean.
- [x] Shared one-slot build gate, serial single-task calls after the combined attempt stalled
      in three-flavor Kotlin compiler memory pressure (own build tree cancelled, lock released):
      - `:app:compileGithubDebugKotlin` — BUILD SUCCESSFUL 2m11s, exit 0.
      - `:app:compileFdroidDebugKotlin` — BUILD SUCCESSFUL 2m09s, exit 0.
      - `:app:compilePlaystoreDebugKotlin` — BUILD SUCCESSFUL 2m10s, exit 0.
      - `:app:assembleGithubDebug` — BUILD SUCCESSFUL 54s, exit 0.
      - `:app:lintGithubDebug` — BUILD SUCCESSFUL 5m04s, exit 0, 0 errors (proves H1 cleared).
- [x] Focused self-review of the diff (one-line container swap, no debug code, no unused
      imports, no unrelated edits).
- [x] Write `proposal.md`, `tasks.md`, `DOCS_DELTA.md`, `QA_REPORT.md`, `STATUS`.
