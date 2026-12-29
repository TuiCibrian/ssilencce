# Reconcile queue drag-and-drop with queue-switch-fw2 and ime-sync-fw2

## Why

The `queue-drag-fw2` patch was compiled green in its own worker, but applying its
incremental diff after `queue-switch-fw2`, `empty-icon-fw2`, `playlist-handle-fw2` and
`ime-sync-fw2` conflicted in `QueueScreen.kt` (the drag patch and the queue-switch patch
both rewrote the LazyColumn modifier and the drop handler). The coordinator rolled the
application back without reading the code, so the two changes had never been reconciled.

## What Changes

- Apply `queue-drag-fw2.patch` in the current seeded worktree with a three-way merge.
- Resolve the two `QueueScreen.kt` conflicts coherently instead of replacing the file
  with the stale worker version:
  - keep the queue-switch list fade (`graphicsLayer { alpha = queueSwapAlpha.value }`)
    and append the drag pointer tracker to the same LazyColumn modifier;
  - keep the drag release-pointer commit, and restore the queue-switch post-drop
    `holdQueueRowAnimation()` so edits-only placement animation still settles after a
    drag.
- Keep the current frame-synchronised IME search-pill/shell ownership
  (`searchPillChromeOffset` / `followShellChrome`) untouched.
- Fix a defect found while reconciling the incoming handle tracker: the held-handle key
  was only cleared when the row left composition, so after a plain handle press the row
  kept its swipe-to-remove and long-press selection disabled. The key is now released
  with the finger.
- Preserve the original `queue-drag-fw2` change record (proposal, tasks, DOCS_DELTA,
  STATUS) so docs-fw2 can consume it together with the other four fix-wave features.

## Out of Scope

No shell redesign, new feature, dependency, schema, version, locale, test or history
change. The diff stays inside the queue drag code, its required QueueScreen integration
points and change metadata.
