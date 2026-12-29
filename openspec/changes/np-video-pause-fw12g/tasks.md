# Tasks — np-video-pause-fw12g

- [x] Read brief, protocol, fw12g execution notes, prior lyrics-v2 QA report/DOCS_DELTA.
- [x] Confirm clipped one-line shadow root cause (`clipToBounds()` on the lyric block) and
      navigation header collision (list viewport under controls, no top fade).
- [x] Remove one-line block clipping; skip alpha layer for opaque lyric lines.
- [x] Keep navigation list below top controls with a top fade mask; compensate active-line anchor.
- [x] Extract shared `VideoPlaybackToggleButton` (same component/icon/size/shadow) and reuse in
      navigation bottom bar and hidden fullscreen-video bottom bar.
- [x] Render hidden bottom bar once in the topmost over-video overlay (Aurora + all legacy players),
      respecting safe insets/nav ribbon, with 200 ms fade / instant at animator scale 0.
- [x] Title hidden when lyrics shown; button + progress line only in that case.
- [x] Button toggles playback without revealing chrome or opening lyrics navigation; above tap
      catcher and lyric area; TalkBack labels from existing strings; icon follows playback state.
- [x] Remove duplicate hidden title/progress rendering from Aurora player screen and legacy hidden
      overlay; hidden-state only (no duplicate when chrome visible).
- [x] Format touched Kotlin files; run shared one-slot JDK21 gate for github, fdroid, playstore
      compiles and own `assembleGithubDebug` (never while emulator runs).
- [x] Silent emulator proof on ssilencce-mcp: Aurora + legacy Default screenshots (hidden interface:
      lyrics visible, lyrics off, paused, playing), tap toggle while hidden, outside tap reveal,
      new shadow screenshots with full fade, navigation header collision/pixel proof, landscape
      hidden-bar checks.
- [x] Exact own baseline capture before mutation; remove owned fixtures; restore exact raw+logical
      baseline; verify hashes; guest sync; graceful stop and actual qemu exit; DEVICE_RELEASED.
- [x] Proposal/tasks/DOCS_DELTA/QA_REPORT/PROGRESS; STATUS exactly DONE.
