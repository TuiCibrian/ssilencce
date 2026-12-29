# Tasks — rereview-fw12d

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`, `.orchestra/REREVIEW_CHECKS.md`,
      `openspec/changes/review-fw12d/REVIEW.md` and all three fixer + docs-review DOCS_DELTAs.
- [x] Apply code-security, compose-performance-audit, android-accessibility and code-review
      skills directly (no subagents).
- [x] Review exact source delta vs `3601a622b13a825471c62f6e3fc961313ee37ba1` (12 Kotlin files +
      `values/strings.xml`).
- [x] Verify B1 queue binding settlement and true-pending/ordering/shape/repeat regressions.
- [x] Verify B2 GIF preflight placement/callers and decoder retention/allocation safety using
      actual AOSP GIFMovie/dgiflib/SkAnimatedImage behavior.
- [x] Verify B3 accessible zoom/pan controls, state and 48 dp targets.
- [x] Verify F1 Ghost-mode cover identity/privacy, F2 cancelled artist restore notification,
      F3 Done persistence across destruction, F4 config cap atomicity/failure feedback,
      F5 artist suffix normalization, F6 config snapshot/readiness/cold-start consumers.
- [x] Check perf/security/a11y/goal guardrails and changed-callsite implications; no speculative
      broad audit.
- [x] Write `REVIEW.md` (explicit PASS/FAIL + closure table), `DOCS_DELTA.md` and `STATUS`.
