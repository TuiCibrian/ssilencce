# DOCS_DELTA — fixer-drag-fw12e1 (supersedes geometry text in queue-drag-start-fw12e DOCS_DELTA)

Worker: `fixer-drag-fw12e1` (fw12e failed-case fixer). No maintained docs, versions, tests,
README/metadata/contributor files, translated strings, Room schema or preferences edited.
Room stays v12; no new string, preference, dependency or ADR. Source delta vs `PATCH_BASE`
(492e96e9): only `ui/screen/queue/QueueScreen.kt` and `ui/screen/queue/QueueReorderDrag.kt`
(the full merged original queue-drag-start patch incl. this fix).

## Exact root causes (final)

1. **Picked compact row clipped out of existence.** The single-row drag compensation
   (`Modifier.graphicsLayer { translationY = singleRowCompensationPx }`) was appended INSIDE
   `Modifier.clipToBounds().animateContentSize(...)` on the row `Column`. While the compact
   transition ran, the clip followed the shrinking Column; once it settled to the 28 dp compact
   row, the compensated content sat below the clip and was not drawn. Measured AFTER failure:
   `Sub Two C` rendered at y=310 for analysis frames 38..56 and was absent from frames 57..84
   (held drag) with the compact list starting at `Sub Two B`.
2. **Viewport coordinate mismatch (+8 dp).** `LazyListItemInfo.offset` is relative to the list
   content start and omits the LazyColumn top content padding (8 dp = 10.5 px at density 210),
   while `dragPointerViewportY` is in LazyColumn viewport coordinates. `compactDragGrabCompensationPx`
   used raw item offsets against the pointer, shifting the compact row 10.5 px too low (also
   affected block drag anchor/target and drop-slot resolution ordering).
3. **Double-counted first slop movement.** `detectDragGestures` reports only the over-slop
   movement as the first drag amount (`14 px move - 10.5 px touch slop = 3.5 px` in the failing
   case). The reorderable library (single-row) and the block `onDrag` apply that amount on top of
   the compensation computed from the post-move pointer, adding the remaining 3.5 px: total
   measured first compact frame error +14.0 px (BEFORE was -49.0 px constant).

## What changed (final behavior)

- `ui/screen/queue/QueueScreen.kt`:
  - Compensation `graphicsLayer` wraps `clipToBounds()` + `animateContentSize(...)` so the clip
    box moves with the lifted compact row; the picked row stays visible from the first compact
    frame through the hold. 28 dp compact height is unchanged (measured 38 px = 29 dp Aurora pitch
    incl. the existing 1 dp border/token).
  - `QueueListTopPadding` (8 dp) is shared by `contentPadding` and geometry; item offsets for
    single-row/block grab compensation, block drop rows/target, single-row drop rows and block
    anchor layout compensation are converted to viewport coordinates.
  - `dragPressViewportY` is captured at pointer DOWN; `dragAnchorPointerY()` = press viewport Y +
    `LocalViewConfiguration.current.touchSlop` (fallback live pointer) names the pre-slop anchor
    the compact row must follow. Single-row `dragGrabCompensationPx` and block
    `blockDragGrabExtraPx` both use it; resets on stop/cancel/clear/queue switch.
  - Existing anchor scroll (`animateScrollBy` 180 ms FastOutSlowInEasing), compact 28 dp rows,
    edge auto-scroll hold acceleration, single commit-once drop, 220 ms reveal, live pointer
    tracking, zero-movement release guard and active/non-active queue rules preserved.
- `ui/screen/queue/QueueReorderDrag.kt`: only the `compactDragGrabCompensationPx` KDoc now states
  viewport coordinates and that `pointerY` is the pre-slop anchor before the detector's first
  offset. Helpers `compactDragAnchorShiftPx` and `QueueEdgeAutoScrollPolicy` unchanged.

## Decisions (defaults chosen)

- Fix kept local to queue drag: the pointer-to-row mapping uses the LazyColumn's top
  content padding (8 dp) because the queue list's `contentPadding` top is that constant; the same
  `QueueListTopPadding` value feeds `contentPadding` so they cannot drift.
- Single-row/block anchoring targets the compact handle center under the live finger using press
  Y + touch slop as the library/block-drag anchor; no new gesture or preference.
- Drop mapping in viewport coordinates now tracks the same coordinate space as the rows; the
  slop-anchor term shifts compact drop boundaries by at most the touch-slop remainder, and the
  zero-movement release guard is unchanged. Only the single `nonactive-top` pickup case was
  device-retested (other modes remain pending final queue QA; see QA_REPORT).

## docs/FEATURES.md

In the **Queue screen** bullet (section 5), replace/augment the compact-drag sentence with:

- `Starting a drag anchor-scrolls the list over the same 180 ms compaction curve so rows above
  the picked row compact around the finger; the picked compact row stays visible and centered
  under the touch point from the first compact frame through the hold (single-row handle and
  multi-select block drags), using the list viewport including its top content padding and the
  pre-slop press anchor (press position + touch slop) so the drag detector's first offset does
  not double-count. Block drag tracks the live pointer and refreshes its drop target as rows
  compact or edge-scroll; drops resolve in the post-compaction viewport slot frame with a
  zero-movement release guard.`

## docs/CODE_MAP.md

Update the existing queue drag entries:

- `ui/screen/queue/QueueReorderDrag.kt` — Responsibilities: `compactDragGrabCompensationPx`
  (viewport-coordinate, pre-slop anchor offset; rowTop/rowBottom include the query list top
  content padding) and `compactDragAnchorShiftPx` (height reduction of visible queue rows above
  the anchor). Notes: helper only; no signature change from fw12e patch.
- `ui/screen/queue/QueueScreen.kt` — Responsibilities/Notes: `QueueListTopPadding` (8 dp) shared
  with `contentPadding` for LazyListItemInfo→viewport conversion; `dragPressViewportY` captured
  at pointer DOWN + `LocalViewConfiguration.touchSlop` anchor (`dragAnchorPointerY`) used by
  `compactDragGrabCompensationPx` for single-row and block drags; single-row compensation
  `graphicsLayer` wraps `clipToBounds()`/`animateContentSize` (fixes picked row vanishing during
  compact hold) while block rows use the shared selected-row dynamic graphicsLayer; drag-start
  anchor scroll, live pointer tracking, layout-pass block target refresh, compact drop rows in
  viewport coordinates and zero-movement release guard unchanged.

## docs/MISSING_FEATURES.md

No change: defect fix, not a missing Musicolet feature.

## AGENTS.md / docs/agents/domain.md

No ADR count change. If the condensed queue area is refreshed, mention that compact drag
compensation is applied outside the transition clip in LazyColumn viewport coordinates (items
offsets omit the top content padding) with a press + touch-slop pre-drag anchor.
