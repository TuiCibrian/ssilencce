# Compact drag and lower Locate pill (RUN 12 fix wave 3)

## Why

User feedback on the POCO (2026-12-15): dragging a row in a long queue only shows the
normal-height rows, so reaching far rows is slow; and the queue's Locate pill floats too high
above the floating chrome (inconsistent with or without the mini player) and does not travel
with the keyboard like the pinned search pill and mini player do.

## What Changes

- Queue drag compaction: when a queue drag starts (single-row handle drag or long-press selection
  block drag), every row animates (about 180 ms) to a compact one-line row (title only, 30 dp,
  no cover/artist/album/duration/menu). Row drag handles stay attached to the same nodes so the
  gesture is not cancelled. On drop rows animate back to full height and the dropped row is kept
  visible above the floating chrome. Reorder still commits once on drop for the active queue and
  the shown non-active saved queue.
- Edge auto-scroll accelerates with edge proximity and continuous edge hold time for both the
  reorderable single-row scroller and the block-drag frame loop; frame-rate independent for the
  block drag. Long queues keep using the lazy list and avoid per-swap wrappers.
- Locate / go-to-current-track pill is anchored by a new shared
  `Modifier.floatingChromeStackOffset(gap = 8.dp)`: 8 dp above the topmost visible floating
  chrome (mini player when shown, search pill otherwise), using the same navigation tween and
  frame-synchronised IME height as `Modifier.searchPillChromeOffset()`, so it rises in the same
  frame as the search pill and mini player when the IME opens. The dialog-hosted queue places it
  8 dp above its own search pill.
