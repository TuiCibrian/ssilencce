# Queue switch: remove the white curve artifact (fix wave 3)

## Why

User feedback on the POCO (2026-12-10, after fix wave 2): when the shown queue
changes (title selector / Queues manager / Resume selected queue), a white line
moves from top to bottom forming a curve. Root cause: the list keeps its deep
scroll position while the item count is replaced by a shorter queue (or the
loading-only state), so the LazyColumn measure policy treats the position as
beyond-the-end, springs it back (`scrollBackAmount` through
`LazyLayoutScrollDeltaBetweenPasses`) and feeds that delta to the Android 12+
stretch overscroll effect, which draws the curved arc at the edge while the
fw2 fade runs. The fw2 `scrollToItem(0)` reset runs in a `LaunchedEffect`,
after the first measure/draw of the new content, so it comes too late.

Ruled out: the scrollbar thumb (straight segment on the right edge, follows
the position instantly), the drag/auto-scroll edge indicators (no drag active
on a switch), and the manager sheet/dropdown closing edge (the artifact also
fires on Resume, where no sheet closes).

## What Changes

- Reset the queue list scroll to the top in a `SideEffect` keyed on the
  composition-derived shown-queue identity change, so the reset lands before
  the first layout of the new queue and no beyond-the-end correction (and no
  overscroll delta) is ever produced by a switch.
- Pass the platform overscroll effect through `withoutVisualEffect()` while a
  queue swap/activation fade is animating, so no stretch/glow arc can draw
  during a switch (including the Resume activation, whose identity does not
  change). Normal user overscroll outside a switch is unchanged.
- Remove the now-redundant post-frame `scrollToItem(0)` calls from the swap
  effects; keep the fw2 140 ms fade, drag, swipe and scroll behavior intact.

## Out of scope

- Scrollbar, drag/auto-scroll, sheet and dropdown code unchanged. No Room,
  preference, string or version changes.
