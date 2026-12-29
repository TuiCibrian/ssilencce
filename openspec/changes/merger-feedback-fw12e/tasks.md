# Tasks - merger-feedback-fw12e

- [x] Verify worktree matches inherited tree `99d26d14` and apply the full feedback patch except the conflicting files.
- [x] Resolve `AbsPlayerFragment.kt` conflict: preserve fullscreen-video visibility/backdrop hiding and add feedback anchor + balance hint migration.
- [x] Resolve `InlineLyricsFullscreen.kt` conflict: preserve fullscreen video soft gradients/transparent overlay/chrome hiding and anchor the transport.
- [x] Resolve `ProfileShareCardSheet.kt` conflict: preserve current-song split artists/shared artist image pipeline and anchor the bottom action row.
- [x] Resolve `ProfileRecapStory.kt` conflict: preserve profile artist images and add the dialog feedback window host.
- [x] Keep original `openspec/changes/feedback-placement-fw12e/` proposal, tasks, DOCS_DELTA, QA_REPORT and STATUS intact.
- [x] Format all 37 touched Kotlin files with project ktlint 1.8.0.
- [x] Run shared single-slot build gate with `:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` (first parallel attempt OOM'd playstore after github/fdroid compiled; rerun of the same three tasks succeeded 1 executed / 68 up-to-date).
- [x] Focused self-review of diff vs `.orchestra/PATCH_BASE` (43 files expected == actual) and write DOCS_DELTA/STATUS.
