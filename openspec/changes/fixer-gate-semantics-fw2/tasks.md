# Tasks — fixer-gate-semantics-fw2

- [x] Read the residual verification (DR-2 low accessibility/UX residual) and the current queue
  row `combinedClickable` / `queueIndexActionsPending` code.
- [x] One modifier-argument change: `enabled = !queueIndexActionsPending` on the row body's
  `combinedClickable`; keep the existing callback guards, `role`, labels and all
  drag/selection/order/IME behavior.
- [x] Compile gate green (`.orchestra/build-gate.ps1`).
- [x] Touched-file ktlint.
- [x] Focused one-change diff review against `.orchestra/PATCH_BASE`.
- [x] DOCS_DELTA written; STATUS written.
