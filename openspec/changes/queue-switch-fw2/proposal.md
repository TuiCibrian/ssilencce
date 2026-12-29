# Queue switch: one subtle fade and a stored order that never rotates

## Why

User feedback on the POCO (2026-12-09) for the run-9 queue screen:

1. Changing the shown queue (title dropdown, Queues manager row, Resume selected queue)
   plays a very exaggerated animation: per-row `animateItem` placement, a 180/220 ms whole-list
   swap, per-row colour/alpha/corner animations and scripted scroll jumps all fire together.
2. Tapping a song in a shown non-active queue appears to reorder that queue with the tapped
   song as the first row. The saved queue must keep its stored order; the tap only activates
   the queue at that stored index.

## What Changes

- Replace every animation fired by a shown-queue change with ONE short list fade
  (`AURORA_CONTENT_SWAP_ANIMATION_MS` = 140 ms in `AuroraMotion`), no slide, no scroll fling.
- Keep `animateItem` only for in-queue edits (drag, swipe removal, the commit window after a
  drag) so a queue swap never slides rows around.
- Snap the per-row appearance animations (colour, dim, corner radius) during the swap instead
  of animating them for 400 ms.
- Anchor the restored shuffle order at the start of the stored queue on a named-queue switch,
  so a tap at row 6 no longer rotates the effective order with row 6 first. The stored timeline
  (and therefore the persisted named-queue rows) stays in its saved order; playback starts at
  the tapped stored index.
- Keep the search restore / auto-locate effects from scrolling during a switch.

## Out of scope

- The saved-queue browse model, the manager sheet and the atomic service switch are reused
  unchanged. No Room schema change.
