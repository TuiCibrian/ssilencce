# DOCS_DELTA — docs-qa-fix9 (applied)

Status: applied; QA-plan acceptance wording only. No emulator, device, APK, screenshot, assemble or
full gate/lint/QA was performed by this worker.

## Files changed

- `runtime/verify/results/run9/fix-plan/QA_FIX_2.md` — case 1 now requires one or a few
  whole-song/chunk ML Kit calls with exact 40-line alignment. The 41-call marker-loss fallback is
  recorded separately as diagnostic behavior and is not a pass condition; 41/81 calls, per-line
  context round-trips and misaligned output are FAIL. The retry/notes instruction now records the
  case-1 call count with the one/few-call acceptance.
- `runtime/verify/results/run9/fix-plan/QA_COMMON.md` — the APK rule now requires the
  coordinator-supplied exact gated APK path and SHA-256 that match the current `_integration9`
  build. `LastWriteTime` is metadata only: an APK produced during the gate, or confirmed up to
  date by the successful gate, is valid even when the timestamp precedes gate completion. A stale
  or unverified artifact still stops QA.
- `runtime/verify/results/run9/fix-plan/QA_FIX_1.md` — case 2 now requires a shown-queue song tap
  to start playing at the tapped row and bind that queue as active; the saved-paused-state
  allowance was removed.
- `openspec/changes/docs-qa-fix9/` — this proposal, `tasks.md`, this record and `STATUS`.

## Decisions

- **Primary translation fixture:** one ML Kit call is the normal pass; a few whole-song/chunk calls
  are acceptable only if the fixture cannot be sent as one request. A 41-call marker-loss fallback
  is diagnostic history, not an acceptable primary result. Case count and all other cases are
  unchanged.
- **APK acceptance:** the coordinator names the exact gated APK and SHA-256; QA verifies it against
  the current integration build. Timestamps are retained as metadata and are not used alone to
  reject an artifact.
- **Shown-queue tap:** a song tap is a playback switch, not a selection. Playing state and the
  tapped current row are required; Resume remains the separate case-3 path for a paused saved
  state.

## Preserved unchanged

- Five cases per chunk, case IDs and evidence folders (`fix-1`/`fix-2`/`fix-3`).
- NO SOUND commands and stream-3 mute verification; never unmute or change PC audio.
- Single `ssilencce-mcp` AVD target, serial checks and the integration launcher rules.
- No app/source/config/test/version, maintained-doc, README, metadata or git-history change.

## Verification

- Compile-only `.orchestra/build-gate.ps1` → `BUILD SUCCESSFUL` in 35 s, exit 0
  (`:app:compileGithubDebugKotlin`, compile only). No full gate, lint, assemble, emulator or device
  run.
- Focused diff self-review against `.orchestra/PATCH_BASE`: only the three fix-plan files above
  and this `docs-qa-fix9` folder are added/edited.
- Search confirms no remaining 41-call pass allowance or timestamp-only APK rejection in the
  edited fix-plan files.
