# QA session `qa-queue-fw12e` (RUN 12 fw12e final QA)

## Why

Final on-device QA of the supplied fw12e final DebugApk for queue drag-start anchoring, play-from-list,
shown saved-queue taps, smart-playlist/list taps and playback/queue/playlist/stats smoke, using the sole
silent `ssilencce-mcp` lease. Report-only: no source fixes, no builds, no maintained docs, no commits;
exact populated baseline restored and verified before releasing the lease.

## What changes

- Report/evidence only under `openspec/changes/qa-queue-fw12e/` and
  `runtime/verify/results/run12-fw12e/qa-queue-fw12e/` (excluded from patches).
- Five cases executed (Case 1 partial with one genuine block-drag anchoring defect; Cases 2-5 pass).
- Complete raw/logical baseline captured pre-mutation and restored byte-exact; owned fixtures/artifacts
  removed; guest sync; graceful stop with actual emulator/qemu exit; `.orchestra/DEVICE_RELEASED` written.
