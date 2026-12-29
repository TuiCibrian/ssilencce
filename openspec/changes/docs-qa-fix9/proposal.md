# Proposal — docs-qa-fix9

## Why

The run-9 fix-wave QA plan contained three acceptance inaccuracies that could pass a regression
or reject a valid build:

- FIX-2 case 1 accepted a 41-call marker-loss fallback for the primary 40-line fixture, while the
  user acceptance is one or a few whole-song calls with aligned output (41 or 81 calls is a
  performance failure).
- QA_COMMON rejected an APK solely because its `LastWriteTime` predated gate completion, even when
  the successful gate produced or confirmed that same APK.
- FIX-1 case 2 allowed a song tap on a shown queue to leave playback paused, while the user brief
  requires the tap to start playback.

## What changes

- `QA_FIX_2.md` case 1: the primary fixture passes only at one or a few whole-song/chunk ML Kit
  calls with exact 40-line alignment; marker-loss/41-call behavior is diagnostic only and 41/81
  calls are FAIL. The findings and notes instructions are aligned with that acceptance.
- `QA_COMMON.md` APK section: require the coordinator-supplied exact gated APK path + SHA-256 that
  matches the current integration build; `LastWriteTime` is metadata, not a rejection criterion.
- `QA_FIX_1.md` case 2: the shown-queue song tap must start playing at the tapped row and bind
  that queue as active.

No case count, case scope, NO SOUND, serial/AVD, launcher, evidence-root or app change.
