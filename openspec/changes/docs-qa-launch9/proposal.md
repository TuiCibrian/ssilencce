# Proposal — docs-qa-launch9

## Why

R9-01-1 blocked run-9 QA chunk 01 before any device launch. `QA_PLAN.md` and every chunk
required start/stop through the main repo launcher
`C:\Users\geode\Documents\Repos\ssilencce\scripts\mcp-emulator.ps1`, but its start arguments omit
`-no-audio`. Starting it would initialize host audio and violate the mandatory NO SOUND rule, so
QA correctly stopped and reported instead of editing the script.

A separate fixer adds `-no-audio` (keeping the default GPU) **only** to the integration/worktree
copy of `scripts/mcp-emulator.ps1` under `_integration9`. The main repo is not modified.

## What changes

- `openspec/changes/docs-sync9/QA_PLAN.md`: the launch rule names the isolated integrated
  launcher and records once that the main repo remains untouched and the integrated copy
  enforces the required silent/default-GPU launch.
- `openspec/changes/docs-sync9/qa/chunk-01.md` … `chunk-26.md`: the start/stop path and
  instruction wording point at the same isolated launcher; no other rule changes.
- Case numbering/scope, evidence roots, `-no-audio`/NO SOUND, guest mute commands, the
  single-AVD target (no physical device), fresh sessions and the ≤5-cases limit stay unchanged.

No app/source, launcher, evidence/`QA_STATE`, maintained-doc, version, test, README, metadata,
config or git-history change.
