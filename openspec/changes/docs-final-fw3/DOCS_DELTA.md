# Documentation delta for docs-final-fw3

Applied directly in this change (docs-only, after `fixer-queue-artifact-fw3`
and the fw3 retraction in `queue-switch-artifact-fw3/DOCS_DELTA.md`); no
further docs-sync application is needed for these two lines.

## docs/CODE_MAP.md

- `ui/screen/queue/QueueScreen.kt` Responsibilities: after `one scrolling
  Aurora surface for header, songs, empty state and footer.` added:
  `The Aurora loading item centers the bounded AuroraLoadingIndicator in its
  full-width container.`

## docs/FEATURES.md

- Queue screen bullet, queue-switch clause: appended `or an oversized
  loading ring while the saved queue loads` to the existing `switching
  queues never shows the platform stretch/glow arc ...` clause.

## No change

- AGENTS.md, ADRs, docs/MISSING_FEATURES.md, docs/agents/domain.md: no change.
- Source code: no change. The pre-layout top reset, fade-window overscroll
  suppression and all queue/drag/IME contracts are retained as documented.

## Decisions

- FEATURES wording is user-facing only: no dp sizing, modifier or root-cause
  history (that detail stays in the fixer/fw3 deltas and, concisely, in
  CODE_MAP).
