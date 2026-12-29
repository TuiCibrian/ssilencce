# emulator-qa-repeat-fw12c — fresh resume QA (Play again polish)

## Why

The interrupted prior session `ses_d82be708dffepDdURmObH1ijGU` did not restore the
pre-interruption baseline and its results are not accepted. This is a NEW session restarting
the same QA chunk on the sole leased silent AVD `ssilencce-mcp`.

## What Changes

QA only, no source changes or fixes:
- Start the emulator fresh via `scripts/mcp-emulator.ps1 start` (default GPU, `-no-audio`),
  enforce NO SOUND (stream 3 volume 0 + mute) before any app work.
- BEFORE any QA action restore and prove the exact captured pre-interruption baseline from
  `runtime/verify/results/run12-fw12c/repeat/evidence/baseline-*` (Room DB + WAL/SHM / full
  logical dump, prefs, playback state, extra-tags index, MediaStore rows/fixtures).
- Verify the supplied DebugApk from `qa-artifacts/fw12c/apks.json` by host and device SHA256,
  preserve data (no reinstall/clear).
- Rerun all five brief cases fresh with evidence under the NEW subdirectory
  `runtime/verify/results/run12-fw12c/repeat-resume-20261216`.
- Preserve and restore the exact baseline after QA, prove restoration, stop the emulator with
  `stop -KillEmulator`, write `QA_REPORT.md`, `DOCS_DELTA.md`, `tasks.md` and `STATUS`.
