# Tasks — fixer-launch9

- [x] Read `AGENTS.md`, the worker protocol and R9-01-1 evidence.
- [x] Confirm the script hash (`C0A43A5A…E9187`) and that the start line had no `-no-audio`.
- [x] Add `-no-audio` to the `start` action's `Start-Process` argument list.
- [x] Keep AVD targeting, default GPU, visible window and stop behavior unchanged.
- [x] Static validation: PowerShell parse OK; `-no-audio` present; no `-gpu`/`-no-window`/`swiftshader`/`angle`; `$AvdName` and `-WindowStyle Normal` intact.
- [x] Compile gate `.orchestra/build-gate.ps1` → `BUILD SUCCESSFUL`, exit 0.
- [x] Self-review: one-line diff in `scripts/mcp-emulator.ps1` only.
- [x] Write `proposal.md`, this checklist, `DOCS_DELTA.md` and `STATUS`.

Not run (per assignment): emulator/adb/device commands, QA cases, lint, assemble.
