# fixer-list-scroll9

## Why

Finding R9-F2-2: Songs Back #2 cleared the query and kept the anchor row, but every row landed
142 px below its pre-search bounds. The fixed Aurora header reserves its height as RecyclerView
top padding. `QuickSearchScrollMemory` saved the child's absolute `View.top` and passed it to
`scrollToPositionWithOffset`, whose offset is measured from the padded content start, so the
header padding was counted twice on restore.

## What Changes

- Capture the quick-search origin offset relative to the RecyclerView's padded content start
  (decorated top minus `paddingTop`) and restore it with that offset, so the fixed Aurora header
  reservation is not double-counted.
- Keep the existing anchor position, post-restore, adapter/play-all-header handling and
  `LinearLayoutManager` contract (Songs/Albums/Folders use its `GridLayoutManager` subclass)
  unchanged.
