# merger-ime9 — integrate ime-chrome into the seeded queue-musicolet tree

## Why

This seeded worktree already contains the integrated prerequisites (including `queue-musicolet`:
the queue screen shows any saved queue in place, owns the reduced queue bottom padding, and has
no separate browse destination). The parent `ime-chrome` patch was cut against a queue screen that
still used the active `playQueue` only, so its `QueueScreen.kt` hunk does not apply as-is even
though every other file does.

Both requirements must survive: `queue-musicolet` owns the shown-queue behavior and queue padding,
while `ime-chrome` owns the mini-player + search-pill IME motion, the root-inset IME source, and
the Back-x2 scroll restoration. The queue search is the place where the two changes meet.

## What Changes

- Apply `patches/ime-chrome.patch` to this worktree; every file applies cleanly except
  `QueueScreen.kt`.
- Reconcile `QueueScreen.kt` by hand: keep the `queue-musicolet` Back enablement over
  `displayQueue` (not the active `playQueue`), and adopt `ime-chrome`'s `updateQueueQuery()`
  scroll-origin capture/restore for the queue search field, Back #2 and the field's clear action.
- Clear the saved queue-search origin when the shown queue changes, since that path already
  resets the list to the top.
- Retain the parent `ime-chrome` records (`proposal.md`, `tasks.md`, `DOCS_DELTA.md`, `STATUS`)
  as the authoritative description of the imported IME behavior.
- Preserve every inherited feature: translation, folders-title-fixed, player-repeat-width,
  queue-musicolet (in-screen saved-queue selector, edits, queue padding, no QueueBrowse) and the
  rest of the seeded run-9 integration.

No Room schema change (stays v11), no version, metadata, README, contributor, test, lint or git
history change, and no separate queue browse screen is reintroduced.
