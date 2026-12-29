# fixer-launch9 — silent MCP emulator start

## Why

Run-9 QA chunk-01 was blocked before launch (R9-01-1). The only allowed start
path, `scripts/mcp-emulator.ps1 start`, launched `emulator.exe` without
`-no-audio`; AVD `ssilencce-mcp` has `hw.audioOutput=yes`, so starting it would
initialize host audio and violate the run-9 NO SOUND policy. Evidence:
`_integration9/runtime/verify/results/run9/chunk-01/notes.md`.

## What Changes

- `scripts/mcp-emulator.ps1`: append `-no-audio` to the `start` action's
  existing `Start-Process` argument list.
- Keep the AVD (`ssilencce-mcp`), default GPU (no `-gpu`/swiftshader/angle),
  visible window (`-WindowStyle Normal`), `-no-snapshot`/`-no-boot-anim`, port
  forwarding, window centering and `stop`/`status`/`watch` behavior unchanged.

No app source, build configuration, version, strings, tests, maintained docs,
README, metadata or git history changes. No emulator/adb/device command was run
by this worker.
