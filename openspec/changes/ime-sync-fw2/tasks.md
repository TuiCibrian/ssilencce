# ime-sync-fw2 tasks

- [x] Add `ui/component/base/ImeChromeAnimation.kt`: one window `WindowInsetsAnimationCompat`
  callback → per-frame IME height, plus `View.bindImeChromeFrames` with automatic detach cleanup.
- [x] `AbsSlidingMusicPanelActivity`: publish `imeChromeBottomInset` (snapshot) and
  `addImeChromeFrameListener`/`removeImeChromeFrameListener`; defer the settled inset apply one
  animation frame; cancel the peek animator when the keyboard animation starts.
- [x] Mini-player peek: single `max(navigation height, frame IME) + mini player + accessory`
  formula written per frame (no `animatePeekHeight` for IME changes).
- [x] `AbsRecyclerViewFragment` quick search: field margin from the frame listener (direct writes,
  navigation tween cancelled); keep the 260 ms glide for keyboard-hidden nav/More changes.
- [x] `QuickSearchHost` (detail lists): same frame-driven field margin and legacy stacking rule.
- [x] `QueueScreen`: `Modifier.searchPillChromeOffset` reads the frame IME in the layout phase;
  dialog-hosted legacy queue keeps its own window inset path.
- [x] `View.setBottomMarginNow` helper to replace a running margin tween with the frame value.
- [x] Compile gate green (`:app:compileGithubDebugKotlin`).
- [x] Focused self-review against `.orchestra/PATCH_BASE`.
- [x] `DOCS_DELTA.md` lists the per-screen audit result and the root causes.
