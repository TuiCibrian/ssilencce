# fixer-grid-scroll9

## Why

Finding R9-F2-3: after an Albums quick search, Back #2 returned the same first visible row but
every row sat 5 px below the recorded pre-search bounds, and each repeated cycle added another
5 px. The shared list memory saved the anchor row's decorated top, while
`scrollToPositionWithOffset` anchors the row's bounding-box start, which includes the item's
layout margins. Grid cards carry a 4 dp root margin (5 px at the QA density), so the margin was
reapplied on every restore. Songs passed because its list rows have no root margin.

## What Changes

- Capture the quick-search origin as the anchor row's decorated start including its top margin,
  matching the coordinate space that `scrollToPositionWithOffset` applies, while keeping the
  existing padded-content-start conversion that avoids counting the Aurora header padding twice.
- Keep the saved adapter position, the posted restore and the play-all-header/adapter handling
  unchanged, so grid span behavior and the already-fixed Songs/Folders header offset are
  preserved.
- Zero-margin lists keep the previous offset exactly; grid cards restore the recorded row and
  pixel offset with no accumulated drift.
