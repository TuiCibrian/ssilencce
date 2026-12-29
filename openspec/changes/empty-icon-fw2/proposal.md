# empty-icon-fw2 — centre the empty-state glyph inside its tonal circle

## Why

The Search "No results" empty state (and every other list using the same shared View) painted the
magnifier icon against the top-left edge of its circular container instead of in the centre. The
defect lived in `AuroraEmptyStateView`, where the 32 dp icon was added to the circle `FrameLayout`
with a generic `LayoutParams`. A generic `ViewGroup.LayoutParams` carries no gravity, so
`FrameLayout` fell back to `TOP|START` (the `gravity = CENTER` assignment was written on a
`LinearLayout.LayoutParams`, which `FrameLayout` ignores and converts).

## What Changes

- `ui/component/views/AuroraEmptyStateView.kt`: add the glyph with an explicit
  `FrameLayout.LayoutParams(size, size, Gravity.CENTER)` so every View/XML empty state centres the
  icon exactly on both axes (Search "No results", library lists, Home, playlist detail, empty
  playlist row).
- `ui/component/compose/EmptyView.kt` (base of `AuroraEmptyState`): make the tonal circle an
  explicit square `Box` sized from the icon plus its padding, keeping `contentAlignment = Center`,
  so the Compose path cannot drift either.
- No behavioural change beyond the glyph position; no new preferences, strings, Room changes or
  background work.
