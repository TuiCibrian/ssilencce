# Docs delta — queue-drag

## docs/FEATURES.md

No changes required. The existing **Queue screen** bullet already covers drag reordering; this is a
correctness fix for the existing gesture and adds no new setting or screen.

## docs/CODE_MAP.md

Update the `ui/screen/queue/QueueScreen.kt` entry (currently "Compose real-queue UI with
named-queue manager, merge/eviction actions, queue-local search, two-axis repeat options, left
drag-handle reordering, multi-select block drag, bidirectional swipe removal and the standard bottom
search pill.") to:

- `ui/screen/queue/QueueScreen.kt` - Compose real-queue UI with named-queue manager, merge/eviction actions, queue-local search, two-axis repeat options, stable left drag-handle reordering (key-resolved swaps, final visual slot committed once on drop, lifted row with shadow, current-song highlight by player queue index), multi-select block drag, bidirectional swipe removal and the standard bottom search pill.

Update the `ui/screen/queue/QueueScreen.kt` notes bullet (the one beginning "block drag with two or
more selected rows uses a block-only `detectDragGestures` path") by appending:

- Single-row reorder uses `rememberReorderableLazyListState`: the `onMove` callback resolves both
  ends by `QueueSong.key` against `reorderingQueue` (never the player-queue indices), so every swap
  is applied to the list actually rendered; the drop commits exactly one
  `moveSong(from, finalVisualIndex)`. The current-song highlight, the played/unplayed dimming, the
  row menus and swipe removal use `queueIndexByKey` (player-queue index by key), never the temporary
  visual index. A 2 s fallback releases the visual order if the player never publishes the moved
  queue. Selected rows are lifted with `graphicsLayer` translation, z-index and shadow during block
  drag; near either edge a frame-driven auto-scroll moves the list while the selected rows
  compensate the scrolled distance to stay under the finger. The drop target is still resolved from
  the live layout bounds under the pointer and the block is committed once.

## docs/MISSING_FEATURES.md

No changes (not a missing feature).

## docs/agents/domain.md

No changes (no new ADR; ADR count unchanged).

## AGENTS.md

No changes.

## Decisions

- Kept `sh.calvin.reorderable` for single-row drag instead of replacing it with another custom
  detector: it already provides the finger-following `graphicsLayer` translation, raised z-index,
  neighbour `Modifier.animateItem()` placement, neighbour-midpoint swap threshold, per-swap offset
  rebase and smooth edge auto-scroll. The reported flicker came from the app callback resolving
  `from`/`to` against the pre-swap player queue while mutating a different visual list.
- The drop uses the dragged row's final visual position, not the last crossed target's original
  index; this fixes the one-slot jump when a drag returns toward its origin.
- Block drag keeps its existing single `moveQueueBlock` command; touch scrolling stays disabled
  during the gesture, but a frame-driven edge auto-scroll was added, with the selected rows
  compensating the scrolled distance so they stay under the finger. Target semantics are unchanged
  (the block goes after the target when moving down and before it when moving up).
