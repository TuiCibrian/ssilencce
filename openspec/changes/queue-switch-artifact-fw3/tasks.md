# Tasks — queue-switch-artifact-fw3

- [x] Investigate suspects in order (overscroll stretch from programmatic
      scroll/replacement while scrolled; scrollbar; drag edge indicators;
      sheet/dropdown edge) against the fw2 queue code and Compose Foundation
- [x] Pre-layout scroll reset on shown-queue identity change (`SideEffect` +
      `requestScrollToItem(0)`), removing the late post-frame resets
- [x] Suppress the overscroll visual only while a queue swap/activation fade
      animates (`withoutVisualEffect()`); normal overscroll unchanged
- [x] Compile gate green (`build-gate.ps1`, BUILD SUCCESSFUL)
- [x] Self-review diff against `.orchestra/PATCH_BASE` (QueueScreen.kt only, +39/-2)
- [x] DOCS_DELTA.md with root causes and doc updates
