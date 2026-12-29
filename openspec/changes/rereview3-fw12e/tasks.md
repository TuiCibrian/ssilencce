# Tasks — rereview3-fw12e

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`,
      `openspec/changes/fixer-fgs-queueswitch-fw12e/*` and
      `qa-artifacts/fw12e/qa-playback-fw12e.md` Case 1.
- [x] Extract and inspect the exact fixer delta in `PlaybackService.kt` against its
      pre-fixer blob (`git diff` in the fixer worktree; same post-fixer blob
      `9a3cf6893d2f26472b772b065f12e02096709941` is present in this worktree).
- [x] Verify Media3 1.10.1 `MediaSessionService.onUpdateNotification`,
      `MediaNotificationManager.updateNotification(Internal)`/`shouldRunInForeground`,
      `startForeground` and `ExoPlayerImpl.updatePlayWhenReady` behavior from local
      bytecode.
- [x] Check foreground preservation across NextQueue chain, named-queue switch, Play
      again, session recovery, crossfade and Cast handback.
- [x] Check switching-guard clearing on READY/playing, error, stop, pause, queue empty,
      Cast handoff and onDestroy, including real pause/stop foreground demotion.
- [x] Check background FGS-attempt behavior, timeout/timer/wakelock hygiene, main-looper
      thread safety, notification-only fallback and close-from-notification X.
- [x] Write `REVIEW.md` (VERDICT: FAIL with concrete blocking finding and minimal fix),
      `DOCS_DELTA.md` and `STATUS`.
