# fixer-review-fw2 — queue review fixes QS-1..QS-4 and docs corrections QS-5/PH-1

## Why

The early `/codecheck` review of the first three run-9 fix-wave-2 patches found one medium
behavior regression (QS-1) and three low queue-swap state-machine/UX limits (QS-2..QS-4), plus
two documentation accuracy limits (QS-5, PH-1). The coordinator accepted QS-1 as a real
regression. All findings were verified against the current integrated tree (which now also
contains the drag and IME patches) before changing anything.

## What Changes

- **QS-1** — `PlaybackService` named-queue switch: with `ShuffleBehavior.BelowCurrent` the
  restored `ImprovedShuffleOrder` keeps the ordered prefix through the mapped restored/tapped
  row (`startIndex`); every other behavior keeps the row-zero anchor. Timeline, saved media order,
  tapped playback index, Play Again counters and same-source Replace/Merge are untouched.
- **QS-2** — `QueueScreen`: the bounded auto-locate guard is driven by a switch/activation epoch,
  so each switch restarts its own 1.2 s suppression window instead of reusing the remainder of an
  earlier one.
- **QS-3** — `QueueScreen`: a `hasSeenShownQueueIdentity` flag separates initialization from the
  nullable shown-queue identity, so selecting the first real saved queue on an empty screen gets
  the same single <=150 ms fade.
- **QS-4** — `QueueScreen`: a synchronously derived identity-change flag disables item placement
  animation on the first composition of the new queue's rows, even while a post-drop hold or a
  pending swipe removal from the previous queue is still active; the stale edit hold is cleared
  when the shown queue changes. Drag invariants, handle release guard, frozen drag
  geometry/padding, no-auto-locate-during-drag and the shared IME pill offset are unchanged.
- **QS-5 / PH-1** — no source/UI change: exact `DOCS_DELTA.md` corrections for the saved-order vs
  shuffled live-view wording and for the false "playlist 36 dp column matches the queue rows"
  claim. The user-requested 36 dp playlist visual column is kept; the focus/target limitations are
  report-only.
