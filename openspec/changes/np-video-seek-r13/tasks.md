# np-video-seek-r13 tasks

- [x] Read `.orchestra/AGENT_PROTOCOL.md` and `.orchestra/BRIEF.md`; inspect hidden bar, lyrics
      Navigation bottom bar, seek cancel pill, normal seek bars and chrome auto-hide
- [x] Add shared `VideoThinSeekBar` (2 dp rest / 5 dp while dragging, target time, 48 dp touch
      area clear of play/pause and gesture insets, tap + horizontal drag, seek once on release,
      reuse `SeekCancelableSliderRow` release-to-cancel and `PlayerViewModel.seekTo`, consume
      events so chrome/sheet/navigation/swipe are untouched, TalkBack adjustable + time state,
      unknown duration not seekable)
- [x] Use it in `VideoHiddenBottomBar` and the lyrics Navigation bottom bar
- [x] Lock the Now Playing sheet drag during hidden-bar seeking and hold legacy chrome while a
      finger is down
- [x] Compile-check all three debug flavors serially through the shared build gate (Github,
      Fdroid, Playstore all BUILD SUCCESSFUL) and build own measurement APK via the gate
      (`:app:assembleGithubDebug`)
- [x] Reproduce/check with chrome visible (Aurora + one legacy style), normal seek bar first
      touch, chrome not hiding during drag, thumb-only semantics, hidden/navigation seek, and
      unknown-duration guard on the granted silent lease; restore exact populated baseline and
      release (baseline_restored=true, emulator_stopped=true, actual exit verified)
- [x] Self-review delta vs `.orchestra/PATCH_BASE`; write `DOCS_DELTA.md`, `PROGRESS.md`,
      `QA_REPORT.md` and `STATUS` (DONE)

