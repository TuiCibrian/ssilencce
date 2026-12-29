# Tasks — fixer-fgs-queueswitch-fw12e

- [x] Read `AGENT_PROTOCOL.md`, `BRIEF.md`, `qa-playback-fw12e.md` Case 1 and Media3 1.10.1
      `MediaSessionService`/`MediaNotificationManager` behavior.
- [x] Root-cause the Case 1 FGS loss (`refreshNotificationActions` passing
      `startInForegroundRequired = false` -> `stopForeground(DETACH)`; favorite-change refresh
      triggered during the NextQueue switch; no IDLE gap).
- [x] Fix `refreshNotificationActions()` foreground requirement computation.
- [x] Guard `onUpdateNotification()` against transient non-engaged snapshots while playback is
      active (engaged, transient focus pause, active playback intent, timeline-switch hold).
- [x] Add bounded timeline-switch foreground hold for NextQueue chain, `switchNamedQueue` and
      Cast handback; clear on READY/playing/IDLE/ENDED/error/timeout/destroy.
- [x] Keep play intent continuous across `switchNamedQueue` (`playWhenReady` set right after
      `setMediaItems`, `prepare()` in the same looper turn).
- [x] Audit crossfade queue transitions and Play again/session recovery paths for the same gap.
- [x] Format touched Kotlin (`scripts/ktlint.ps1 format`).
- [x] Three-flavor compile (`:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
      `:app:compilePlaystoreDebugKotlin`) through the shared build gate.
- [x] `:app:lintGithubDebug` through the shared build gate.
- [x] Build measurement DebugApk through the shared build gate (`:app:assembleGithubDebug`).
- [x] Silent emulator Case 1 retest with sole lease: baseline capture, install `-r`, reproduce
      natural queue-end NextQueue switch in background/screen-off/force-idle, confirm
      `FOREGROUND_SERVICE` flag kept and service alive >= 5 min after (6m08s), no FGS denial or
      teardown.
- [x] Exact baseline restore, sync, raw/logical verification, MediaStore check, graceful
      `-KillEmulator` stop and process-exit confirmation.
- [x] Write `proposal.md`, `DOCS_DELTA.md`, `QA_REPORT.md`, `STATUS`.
