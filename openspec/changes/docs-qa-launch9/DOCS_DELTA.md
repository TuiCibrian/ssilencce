# DOCS_DELTA — docs-qa-launch9 (applied)

Status: applied; QA documentation only. No emulator, device, APK, screenshot or app run.

## Why

R9-01-1 blocked chunk 01 because the QA plan pointed at the main repo launcher, whose start mode
omitted `-no-audio`. The isolated run-9 launcher now carries the fixer's `-no-audio` addition and
keeps the default GPU (visible window, no `-gpu`/swiftshader/angle/`-no-window`).

## Files changed

- `openspec/changes/docs-sync9/QA_PLAN.md` — launch rule now uses
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` and
  explains once that the main repo remains untouched and the integrated copy enforces the
  silent/default-GPU launch.
- `openspec/changes/docs-sync9/qa/chunk-01.md` … `chunk-26.md` — the mandatory-environment
  start/stop path and wording point at the same isolated launcher.
- `openspec/changes/docs-qa-launch9/` — proposal, tasks, this record and `STATUS`.

## Decisions

- **Single launch source:** run-9 QA starts/stops only through the isolated `_integration9`
  copy. The main repo script is never run or edited; the launcher change itself belongs to the
  separate fixer, not to this docs worker.
- **Main repo untouched:** the main launcher still has no `-no-audio` (SHA-256
  `C0A43A5A…E9187`, unchanged `2026-10-16` timestamp). The integrated copy has the added
  `-no-audio` argument (SHA-256 `7F429058…847E` at the time of this record).
- **No new flow:** the existing stop-and-report safety rule is retained for any launch that
  does not use `-no-audio` with the default GPU; no approval gate was added.

## Preserved unchanged

- 26 chunks with the same numbering, scope and ≤5 cases/screens each.
- Evidence root stays `_integration9\runtime\verify\results\run9\chunk-XX\`.
- `-no-audio`, NO SOUND, the two guest mute commands and stream-3 verification by UI/dumps.
- Single `ssilencce-mcp` AVD target; physical devices remain out of scope.
- Fresh opencode session per chunk, one chunk at a time, retest-only after a finding.

## Not changed

- Evidence history and `runtime/verify/results/run9/QA_STATE.md` (read-only).
- App/source, either launcher script, maintained docs, versions, tests, README, metadata,
  config or git history.

## Verification

- `.orchestra/build-gate.ps1` → `BUILD SUCCESSFUL`, exit 0 (`:app:compileGithubDebugKotlin`,
  compile only; no lint/assemble/emulator/device run).
- `QA_PLAN.md` + 26 chunk files contain 27 references to the integrated launcher and 0 to the
  main repo launcher.
- Focused self-review against `.orchestra/PATCH_BASE`: diff is limited to the two QA-doc areas
  plus the new `docs-qa-launch9` folder.
