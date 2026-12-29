# Proposal — docs-path-fix9

## Why

Run 9 `QA_PLAN.md` and all 26 chunk briefs pointed the emulator start/stop script at
`C:\Users\geode\Documents\Repos\ssilencce-wt\scripts\mcp-emulator.ps1`. The user-approved
invocation path is the main repo copy:
`C:\Users\geode\Documents\Repos\ssilencce\scripts\mcp-emulator.ps1`. A future QA worker following
the plan would otherwise look for the script in the wrong repository.

## What changes

- Replace the wrong worktree path in `QA_PLAN.md` and the relative `scripts/mcp-emulator.ps1`
  references in `qa/chunk-01.md` … `chunk-26.md` with the exact approved absolute path.
- Keep every case, screen, number, mute/default-GPU rule and evidence root unchanged.
- Record the correction here; no main-repo file is read, edited or executed, and no app source,
  test, version, maintained doc, README, metadata, config or git history is touched.
