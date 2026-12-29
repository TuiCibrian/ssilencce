# docs-final-fw3 — final queue loading docs correction

Why: `fixer-queue-artifact-fw3` proved the oversized white ring on queue
switches was the queue loading indicator coerced to full width, superseding
the fw3 stretch-overscroll causal claim (retracted in
`queue-switch-artifact-fw3/DOCS_DELTA.md`). The retained pre-layout reset and
fade-window overscroll suppression stay in place; the docs were not yet
updated for the loading item.

What changes (docs only):
- `docs/CODE_MAP.md`: add a concise responsibility note to the
  `ui/screen/queue/QueueScreen.kt` entry that the Aurora loading item
  centres the bounded loading indicator in its full-width container.
- `docs/FEATURES.md`: adjust the queue-switch clause, in user-facing terms
  only, so the short fade/switch has no oversized loading ring (no sizing
  or root-cause detail).

No source, AGENTS/ADR/MISSING_FEATURES/domain changes.
