# Tasks

- [x] Read the original `queue-drag-fw2` brief and DOCS_DELTA and the queue-switch-fw2
  delta; compare the incoming patch against the current seeded `QueueScreen.kt`.
- [x] Apply the incoming patch with `git apply --3way` (new `QueueReorderDrag.kt`, drag
  implementation and the original change record).
- [x] Conflict 1 (LazyColumn modifier): keep the queue-switch 140 ms list fade
  `graphicsLayer` and chain the new Initial-pass drag pointer tracker after it; use the
  frozen `queueContentBottom` content padding.
- [x] Conflict 2 (handle drag): take the fresh-callback/pre-drag-order drop handler and
  re-add the queue-switch `holdQueueRowAnimation()` on drop so edits-only placement
  animation still holds for the commit window.
- [x] Keep the current IME search-pill/shell ownership (`searchPillChromeOffset` /
  `followShellChrome`) and the queue-switch saved-order/tapped-index/switch-fade code
  unchanged.
- [x] Preserve stable per-row keys, pre-drag origin order, release-pointer final index,
  chrome clamp, duplicate-safe preview, frozen content/reorder padding and current-row
  highlight, handle priority over selection/swipe, and skipped auto-locate during drag.
- [x] Fix the incoming handle tracker so the held key is cleared on pointer-up; otherwise
  the row's swipe and long-press stayed gated after a plain handle press.
- [x] ktlint the touched Kotlin; compile gate green.
- [x] One focused self-review of the diff against `.orchestra/PATCH_BASE` (only the two
  queue Kotlin files and the change records differ).
