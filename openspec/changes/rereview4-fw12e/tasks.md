# Tasks — rereview4-fw12e

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`, original
      `openspec/changes/rereview3-fw12e/REVIEW.md` (B1/B2) and
      `openspec/changes/fixer-rereview3-fw12e/{proposal,tasks,DOCS_DELTA,QA_REPORT,PROGRESS,STATUS}`.
- [x] Extract the exact fixer delta `f31adbb9..16ffff7a` for
      `AudioFocusController.kt` (+20/-5) and `PlaybackService.kt` (+83/-16);
      confirm source is identical in this inherited tree and no other app source
      is in the fix delta.
- [x] Verify B1: tightened `isPlaybackForegroundExpected()`/`isPlaybackActive()`,
      explicit no-op pause and permanent-loss revocation seam, cleared intent/
      diagnostics session/persisted `wasPlaying`, immediate normal paused
      demotion; confirm wrapper ordering does not revoke on a real pause from
      playing.
- [x] Verify genuine transient focus pause/resume still keeps foreground and
      auto-resumes on gain (Case C path).
- [x] Verify B2 hold clears on real pause, no-op pause without PWR callback,
      close/stop/sleep-timer quit, terminal empty timeline/empty events/clear
      media items, Cast departure, error and destroy; confirm timer callback
      cleanup.
- [x] Verify internal NextQueue/`switchNamedQueue`/Cast-handback bridging and
      accepted Case 1 background switch preservation; check no new polling,
      wakelock, timer leak or background-start retry; check main-looper confinement.
- [x] Read fixer Cases A–E results and exact baseline-capture/restore evidence;
      assess measured proof versus injection/static limits honestly.
- [x] Confirm parent gate receipt `qa-artifacts/fw12e/gate5.json` PASS (exit 0).
- [x] Write `REVIEW.md` (VERDICT: PASS), `DOCS_DELTA.md`, `STATUS`.
