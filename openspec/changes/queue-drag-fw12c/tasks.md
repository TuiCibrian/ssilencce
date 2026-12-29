# Tasks

- [x] Add `QueueEdgeAutoScrollPolicy` / `QueueEdgeHoldTracker` and drop-reveal request model in
  `ui/screen/queue/QueueReorderDrag.kt`.
- [x] Compact queue rows while `reorderInfo != null || blockDragActive` (Aurora and classic),
  animate row height (~180 ms) with clip during the transition, keep drag handle nodes stable.
- [x] Add edge auto-scroll proximity/hold-time acceleration for single-row (custom reorderable
  scroller) and block drag (frame-rate-independent loop).
- [x] Reveal the dropped row after rows expand so it remains fully visible above the chrome.
- [x] Keep shown non-active saved-queue reorder persistence and once-on-drop commit intact; avoid
  per-swap indexed-list wrappers during drag for long queues.
- [x] Add `Modifier.floatingChromeStackOffset` in `FloatingChrome.kt` (frame-synchronised IME,
  navigation tween, mini player/search pill stack) and use it for the Locate pill.
- [x] Compile gate green on github/fdroid/playstore debug Kotlin tasks.
- [x] Focused self-review against `.orchestra/PATCH_BASE`, DOCS_DELTA and STATUS.
