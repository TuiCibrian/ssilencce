# Tasks — merger-docs9d

- [x] Apply `docs-translation9d.patch` with
      `--exclude=runtime/verify/results/run9/fix-2/final-verdict.md`.
- [x] Verify the current `translation-final` 1-call / strict-40/40 verdict and raw proof are
      byte-identical to the worktree seed; no FAIL introduced.
- [x] Verify paired-id wording in `AGENTS.md`, `docs/FEATURES.md`, `docs/CODE_MAP.md` and the
      fixture-specific max-3-call wording in `QA_FIX_2.md`.
- [x] Correct the docs-translation9d change record to describe the omitted stale hunk.
- [x] Run the shared compile-only gate once (`BUILD SUCCESSFUL`, exit 0).
- [x] Focused diff review against `.orchestra/PATCH_BASE`; no app/source, device, integration or
      history change, and no final export.
