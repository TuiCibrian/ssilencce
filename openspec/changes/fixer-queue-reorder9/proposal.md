# Fix inactive shown-queue reorder persistence (R9-F1-2)

## Why

With queue A playing and a different saved queue B shown in the same queue screen, dragging a
visible B row only changed the transient preview: normal scrolling restored the old order and
`NamedQueueItemEntity.order` / `NamedQueueEntity.updated_at` stayed unchanged. The drop handler
resolved the insert target from `reorderingQueue[finalIndex]`, which is the dragged row itself, so
the stored target mapped back to the source index and `NamedQueueRepository.moveItem` rejected the
no-op. Playback on A was never involved.

## What Changes

- Resolve the inactive-queue insert anchor from the pre-drag `displayQueue` row that occupied the
  final visual slot, then map that stable row key to its stored queue index. This keeps the
  translation from the displayed order to the persisted order correct even when missing songs make
  the two positions differ, and keeps duplicate media ids addressed by their stable occurrence key.
- Require both stored indices and an actual change before starting exactly one repository move per
  successful drop; keep the search-filter and drag/no-op guards. A non-blank query at drop time
  discards the preview without committing.
- Do not switch playback: the shown saved queue is edited in place and the active queue keeps
  playing. The active-queue reorder branch and all same-screen selector, Resume, row-action, search
  restoration, IME and padding behavior are unchanged.
