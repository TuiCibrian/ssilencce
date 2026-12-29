# fixer-list-scroll9 documentation delta

## docs/CODE_MAP.md

Update the `ui/component/base/QuickSearchScrollMemory.kt` entry: it stores the origin as the
first visible adapter position plus the decorated top offset measured from the RecyclerView's
padded content start (`scrollToPositionWithOffset`'s coordinate space), so the fixed Aurora header
height reserved as top padding is not added a second time when the unfiltered list is restored.

## docs/FEATURES.md

No change: this fixes the existing quick-search scroll memory (section 7), not a new feature.

## docs/MISSING_FEATURES.md

No change.

## Decisions

- The origin keeps the first visible adapter position (including the play-all header position on
  Songs/Albums and the in-adapter header on Folders) and is applied after the owner publishes the
  unfiltered rows; only the pixel offset coordinate space changes.
- The save uses `LayoutManager.getDecoratedTop` so any item decoration shares the layout manager's
  anchor contract. `GridLayoutManager` (Songs/Albums/Folders) inherits the same
  `LinearLayoutManager` behavior.
