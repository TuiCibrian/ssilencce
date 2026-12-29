# Tasks

- [x] Reproduce the R9-F1-2 mapping in source: inactive drop built `targetKey` from
  `reorderingQueue[finalIndex]`, which is the dragged row, so `fromStored == toStored`.
- [x] Resolve the stored insert anchor from the pre-drag `displayQueue` row at the final visual
  slot and commit through `moveNamedQueueItem(fromStored, toStored)`.
- [x] Keep duplicate row keys stable, require both stored indices and a real move, and guard the
  drop with a blank search query; commit once per successful drop.
- [x] Check the directly related inactive swipe/remove routing; it already uses the stored
  `effectiveIndex` and needs no change.
- [x] Preserve active-queue reorder and the existing same-screen view/Resume/row-action/search/IME
  behavior.
- [x] Compile through `.orchestra/build-gate.ps1`.
- [x] One focused diff self-review.
