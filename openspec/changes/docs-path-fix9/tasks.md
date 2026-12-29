# Tasks — docs-path-fix9

- [x] Read `AGENTS.md` and `AGENT_PROTOCOL.md`; stay inside the docs-only brief.
- [x] Replace the wrong emulator script path in `openspec/changes/docs-sync9/QA_PLAN.md`.
- [x] Replace the relative script reference in `qa/chunk-01.md` … `chunk-26.md`.
- [x] Verify 27 references use the approved absolute path and none use the old path; diff is
      path-only (1 line per file).
- [x] Run the compile-only `.orchestra/build-gate.ps1` once → `BUILD SUCCESSFUL`, exit 0.
- [x] One focused self-review against `.orchestra/PATCH_BASE`.
- [x] Write `DOCS_DELTA.md`, this checklist, `proposal.md` and `STATUS` (`DONE`).
- [ ] QA execution — unchanged and still owned by the future QA worker (not started here).
