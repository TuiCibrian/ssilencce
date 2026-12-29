# Tasks — fixer-rereview3-fw12e

- [x] Read `rereview3-fw12e.md`, `fixer-fgs-queueswitch-fw12e` notes, accepted Case 1 retest and
      `.orchestra` protocol/brief.
- [x] B1: tighten `isPlaybackForegroundExpected()` (non-empty timeline; intent only with
      `playWhenReady` or armed transient resume; hold unchanged) and `isPlaybackActive()`.
- [x] B1: add the minimal AudioFocusController explicit no-op pause / permanent-loss seam and
      revoke stale `playbackIntentActive`, diagnostics session marker and persisted `wasPlaying`,
      then refresh notification so normal paused demotion follows immediately.
- [x] B2: clear `timelineSwitchForegroundHold` on real pause, wrapper pause intent, close, stop,
      sleep-timer quit, terminal empty timeline/clear queue, Cast start and destruction; preserve
      NextQueue/switchNamedQueue/Cast handback bridging.
- [x] Format touched Kotlin with `scripts/ktlint.ps1 format`.
- [x] Shared 1-slot gate: `:app:assembleGithubDebug` (measurement APK), then final
      `:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
      `:app:compilePlaystoreDebugKotlin` all green (gate stops daemon under lock).
- [x] Silent `ssilencce-mcp` measurements with own measurement APK and own focus-helper APK:
      Case A transient loss then explicit pause, Case B transient loss then permanent loss,
      Case C genuine transient pause/resume (old Case 2 focus path), Case D normal pause/stop,
      Case E previous Case 1 background/screen-off/force-idle NextQueue switch preservation.
- [x] Exact populated baseline capture before install, exact baseline restore after tests, raw tar
     /tree/logical/prefs/MediaStore/Music/settings verification, own helper uninstalled, own `/sdcard`
      files removed, graceful `-KillEmulator` stop with actual qemu exit (21.2 s) and
      `.orchestra/DEVICE_RELEASED`.
- [x] One focused diff self-review; write `proposal.md`, `DOCS_DELTA.md`, `QA_REPORT.md`,
      `PROGRESS.md`, `STATUS`.
