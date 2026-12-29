# Proposal — merger-docs9d

## Why

The `docs-translation9d` patch documents fixer-translate9d's paired start/end id translation and
tightens the FIX-2 fixture acceptance to at most 3 ML Kit calls with strict 40/40 alignment. Its
only stale hunk edits `runtime/verify/results/run9/fix-2/final-verdict.md` with an 8-call FAIL
correction, but this merger worktree already carries the newer `translation-final` verdict:
1 ML Kit call, 40 lines / 391 characters, strict 40/40 identity.

## What changes

- Apply `patches/docs-translation9d.patch` to this worktree, excluding only
  `runtime/verify/results/run9/fix-2/final-verdict.md`.
- Keep the paired-id wording in `AGENTS.md`, `docs/FEATURES.md` and `docs/CODE_MAP.md`, plus the
  fixture-specific max-3-call wording in `QA_FIX_2.md`.
- Preserve the current 1-call PASS verdict, raw proof and archived history untouched; do not
  introduce a FAIL for the new result.
- Record the docs-translation9d change (corrected to state the omitted hunk) and this merge.
- Docs-only: no app/source, device, other-agent, integration or export work, and no final export.
