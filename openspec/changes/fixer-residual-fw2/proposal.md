# fixer-residual-fw2 — final residual functional corrections

## Why

The Wave-2 review at `b2bf629e` left four concrete interaction defects in the queue drag
preview and the playlist reorder path (DR-1, DR-2, DR-3, PH-2) plus the low QS-2 epoch-reset
race. The overall PASS-with-limits does not close them: adjacent duplicate rows still stall a
drag, the committed preview can act on stale indices, a preview can survive a shown-queue switch,
and a playlist reorder is lost when ghost filtering hides no songs.

## What Changes

- **DR-1** — the visual preview order is held in a small list wrapper whose equality is identity,
  so `remember` invalidates on every preview revision. A swap between two identical songs no
  longer collapses into the previous `IndexedValue` list (the reorderable library's layout wait
  is removed). Other derived maps were audited: the player index map is already key-order based,
  the key set and the duration are order-insensitive.
- **DR-2** — while a committed preview is still ahead of the published queue, row taps, the
  index-based row menu actions, a new handle drag, a block drag and selection long-press are
  gated until the published rows carry the preview's song sequence (or the existing 2 s fallback
  releases it). Swipe keeps its existing gate. Song-keyed menu actions stay available.
- **DR-3** — the preview is scoped to the shown-queue identity it was started on, synchronously
  hidden in `visibleQueue`, and cleared by the shown-queue identity effect, so a new queue header
  never renders the previous queue's preview rows.
- **QS-2** — the auto-locate guard reset clears the flag only when it still owns the epoch it
  captured.
- **PH-2** — the playlist adapter keeps the full `allSongs` instance when ghost filtering hides
  no song, and the lock toggle also stays locked while ghost mode hides songs.

Preserve all prior queue-switch, drag, IME and shuffle fixes; no playback/order rewrite.
