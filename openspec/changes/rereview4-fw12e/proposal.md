# Proposal — rereview4-fw12e

## Why

`rereview3-fw12e` FAILed on B1 (stale `playbackIntentActive` after a transient
focus pause could keep the foreground service indefinitely once a pause/permanent
loss landed while the player was already paused) and B2 (the timeline-switch
foreground hold was only cleared by its 15 s safety timeout on pause/stop/close/
empty-timeline/Cast-start). `fixer-rereview3-fw12e` changed only
`AudioFocusController.kt` and `PlaybackService.kt` to fix both, and the parent's
full5gate5 passed. This is a focused, read-only report-only re-review of that fix
delta and the original B1/B2, not a broad re-audit.

## What Changes

- Inspect the exact `fixer-rereview3-fw12e` delta from its original PATCH_BASE
  `f31adbb9` to final fix tree `16ffff7a` (source-identical to this worktree's
  inherited `3668980a` tree).
- Verify against source: B1 stale-intent foreground retention and explicit
  pause/permanent-loss revocation; genuine transient focus pause/auto-resume;
  B2 hold clears on pause/stop/close/terminal empty/Cast departure/error/destroy
  including a no-op pause with no `onPlayWhenReadyChanged` callback; internal
  queue-switch/Cast-handback bridging and accepted background NextQueue Case 1;
  no new polling, timers, wakelocks or background-start retries; main-looper
  state confinement.
- Read the fixer's `QA_REPORT.md` and retained Cases A–E / baseline-restore
  evidence, and report measured proof versus static/injection limits honestly.
- Write `REVIEW.md` with explicit PASS/FAIL, `DOCS_DELTA.md`, `tasks.md`,
  `STATUS`. No source, maintained docs, build/lint, device, emulator, git
  history or subagent work.
