# fixer-grid-scroll9 documentation delta

## docs/CODE_MAP.md

Update the `ui/component/base/QuickSearchScrollMemory.kt` entry:

- **Responsibilities:** capture the first visible adapter position plus the item's decorated
  start **including its top margin**, measured from the RecyclerView's padded content start (the
  `scrollToPositionWithOffset` anchor coordinate), so neither the fixed Aurora header padding nor
  the per-item layout margin (grid cards use a 4 dp root margin) is added a second time on
  restore.
- **Notes:** the saved offset is the layout manager's anchor coordinate: `getDecoratedTop` minus
  the item's `topMargin` minus `paddingTop`. Zero-margin rows (Songs list rows, Folders) keep the
  previous value; grid list/detail cards restore at the recorded row and pixel offset with no
  per-cycle drift.

Also extend the `ui/component/base/QuickSearchSupport.kt` responsibility sentence the same way
(the host reuses `QuickSearchScrollMemory`).

## docs/FEATURES.md

No change: this corrects the existing quick-search scroll memory (section 7), not a new feature.

## docs/MISSING_FEATURES.md

No change.

## Decisions

- The fix stays in the shared `QuickSearchScrollMemory`; no fixture-specific values or added
  pixel constants. The top margin is read from the anchor view's `RecyclerView.LayoutParams`, so
  any item layout margin (including zero) is handled generically.
- Only the vertical top margin participates: every host uses a vertical
  `LinearLayoutManager`/`GridLayoutManager` and `scrollToPositionWithOffset` resolves its start
  from the top.
- The anchor position, post-restore timing and adapter/play-all-header handling are unchanged;
  the IME/mini-player/pill stack and the Compose queue search are untouched.
