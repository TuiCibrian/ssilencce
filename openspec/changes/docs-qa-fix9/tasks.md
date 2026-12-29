# Tasks — docs-qa-fix9

- [x] Read `.orchestra/BRIEF.md`, `.orchestra/AGENT_PROTOCOL.md` and the current fix-plan files.
- [x] Align QA_FIX_2 case 1 with one/few whole-song ML Kit calls and exact alignment; 41/81 calls
      and marker-loss fallback are FAIL/diagnostic only.
- [x] Align QA_FIX_2 notes/finding instructions and remove the stale 81-only acceptance wording.
- [x] Replace QA_COMMON APK-age rejection with coordinator path/SHA-256 + current-integration
      verification; timestamps are metadata.
- [x] Require QA_FIX_1 case 2 shown-queue song tap to start playback at the tapped active row.
- [x] Keep case counts/scopes, NO SOUND, serial/AVD, launcher and evidence rules unchanged.
- [x] Run the compile-only `.orchestra/build-gate.ps1` once.
- [x] One focused self-review against `.orchestra/PATCH_BASE`.
- [x] Write `proposal.md`, this checklist, `DOCS_DELTA.md` and `STATUS`.
- [ ] Run full gate/lint/QA — not started here; no emulator/device or app change.
