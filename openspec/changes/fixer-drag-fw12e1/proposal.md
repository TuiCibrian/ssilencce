# Fixer: queue-drag-start-fw12e failed `nonactive-top` pickup (fw12e1)

## Why

The integrated fw12e queue-drag-start patch compiled green but the sole registered device case
failed (`qa-artifacts/fw12e/SOURCE-DRAG-FAIL.md`): on the shown non-active Music queue top row
`Sub Two C`, the first compact frame put the picked title at y=310 vs pointer y=296 (+14 px), and
from analysis frame 57 through cancel (`i=84`) the picked row was not rendered at all while the
compact list started at `Sub Two B`. BEFORE baseline error was -49 px constant. The original
feature notes are preserved under `openspec/changes/queue-drag-start-fw12e/`.

## What Changes

- `app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt`:
  - Move the single-row compact grab compensation `graphicsLayer` OUTSIDE `clipToBounds()` and
    `animateContentSize` so the 180 ms transition clip travels with the lifted row instead of
    clipping it out after the height settles to 28 dp.
  - Convert `LazyListItemInfo.offset` geometry to LazyColumn viewport coordinates (`+ 8.dp`
    top content padding, shared `QueueListTopPadding`) for single-row and block grab
    compensation, block drop rows/target, single-row drop rows and block anchor layout
    compensation.
  - Track `dragPressViewportY` at pointer DOWN and add `LocalViewConfiguration.touchSlop` to the
    anchor position so the compact row follows the finger despite the drag detector consuming
    the first slop movement (`overSlop`) that the reorderable library / first `onDrag` applies.
- `app/src/main/java/com/ssilencce/ui/screen/queue/QueueReorderDrag.kt`: document the viewport
  coordinate and pre-slop anchor contract of `compactDragGrabCompensationPx` (no signature or
  behavior change; original helper/anchor-scroll/edge policy untouched).
- Preserve the original 28 dp compact rows, anchor scroll, edge auto-scroll hold acceleration,
  commit-once drop, 220 ms reveal, active/non-active queue identity and queue persistence/play
  behavior. No schema, preference, string, version, test or dependency changes.
