# DOCS_DELTA — docs-path-fix9 (applied)

Status: applied; QA-plan path correction only. This record does not change maintained docs.

## Files changed

- `openspec/changes/docs-sync9/QA_PLAN.md` — the emulator script path now points at
  `C:\Users\geode\Documents\Repos\ssilencce\scripts\mcp-emulator.ps1` instead of the
  `ssilencce-wt` worktree copy.
- `openspec/changes/docs-sync9/qa/chunk-01.md` … `chunk-26.md` — the relative
  `scripts/mcp-emulator.ps1` reference in each mandatory-environment block now names the same
  approved absolute path.
- `openspec/changes/docs-path-fix9/` — this proposal, `tasks.md`, this record and `STATUS`.

## Decisions

- Applied the correction to every script reference (27 total: QA plan + 26 chunks), not only the
  one already-absolute wrong path, so no QA chunk can resolve a worktree-relative script.
- Left all case content, case numbering, chunk scopes, `-no-audio`/default-GPU rules, NO SOUND
  commands, PC-audio prohibition and evidence paths under
  `_integration9/runtime/verify/results/run9/` unchanged.
- The main repo script was neither read nor invoked by this worker; only the eventual QA worker
  may invoke it. No main-repo or other-worktree file was edited.

## Verification

- `git diff -- openspec/changes/docs-sync9` → 27 files, 27 insertions, 27 deletions; one
  path-only line per file.
- Search confirms 27 occurrences of the approved path and no remaining
  `ssilencce-wt\scripts\mcp-emulator.ps1` or relative chunk reference.
- `.orchestra/build-gate.ps1` → `BUILD SUCCESSFUL` in 1m, exit 0 (compile only; no lint,
  assemble, emulator or device run).
- No app source, test, version, maintained doc, README, metadata, config or history change.
