# Tasks — fixer-h1-legacy-fw12e

- [x] Read `rereview-fw12e/REVIEW.md` "Remaining blocker" and the legacy scrim/control
  layouts (portrait + landscape, all legacy styles).
- [x] Anchor the legacy bottom scrim band in `SongVideoBackgroundHost` to the measured top
  of the visible playback controls block via layout listeners/location in window, with a
  40 dp fade above and 0.88–0.94 alpha below; fallback fixed ramp; keep centre transparent,
  top strip, compact Peek and Aurora unchanged.
- [x] Format touched Kotlin with `scripts/ktlint.ps1`.
- [x] Run shared build gate for `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` and
  `:app:lintGithubDebug`.
- [x] Focused self-review; write proposal/tasks/DOCS_DELTA/STATUS.
