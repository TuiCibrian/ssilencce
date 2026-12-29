# Tasks — fixer-review-fw12e

- [x] H1: anchor Aurora video gradients to measured root/control-column bounds for
  Peek, portrait with extra info/quick access and landscape; keep centre transparent.
- [x] H1: extend legacy `SongVideoBackgroundHost` scrim (stronger top/bottom ramps,
  compact Peek gradient, landscape side band for non-FullCover styles).
- [x] M1: move `PlaybackDiagnostics` marker/log reads off main; memory-only record/clear
  until executor/readEntries load; async one-shot death flag with MainActivity listener.
- [x] L1: replace raw Toasts in `PlaybackDiagnosticsDialog` with `AuroraFeedback.show`.
- [x] L2: route crop load failure to caller via `ImageCropResult.LoadFailed` and report
  through each caller's feedback host.
- [x] Format every touched Kotlin file with `scripts/ktlint.ps1`.
- [x] Run shared build gate for `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` and
  `:app:lintGithubDebug`.
- [x] Focused self-review against REVIEW.md; write proposal/tasks/DOCS_DELTA/STATUS.
