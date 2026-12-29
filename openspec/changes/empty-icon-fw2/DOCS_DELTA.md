# DOCS_DELTA — empty-icon-fw2

## Root cause

`AuroraEmptyStateView` added its 32 dp glyph to the tonal circle `FrameLayout` with a bare
`LayoutParams(...)`. Those were the enclosing `LinearLayout.LayoutParams`, so the `gravity = CENTER`
assignment was ignored by `FrameLayout`; the child fell back to the frame's default `TOP|START`
gravity. Every View/XML empty state (Search "No results", library lists, Home, playlist detail and
the empty playlist row) therefore painted the icon at the top-left of the circle.

## docs/FEATURES.md

No change required: the shared empty-state language is already documented and this is a visual
bug fix, not a new user-facing feature.

## docs/CODE_MAP.md

No change required: `ui/component/compose/EmptyView.kt` and
`ui/component/views/AuroraEmptyStateView.kt` already have entries; their purpose and
responsibilities are unchanged.

## docs/MISSING_FEATURES.md

No change required.

## docs/agents/domain.md / ADRs

No change required (no architectural decision; bug fix inside the shared state primitives).

## Decisions

- Kept the existing View dimensions (72 dp tonal circle, 32 dp glyph) and Compose dimensions
  (icon size + 32 dp padding per side); only the placement mechanism changed, so there is no
  intended visual difference beyond the glyph being centred.
- Compose `EmptyView` now sizes the circle as an explicit square `Box` with
  `contentAlignment = Center` instead of relying on padding order; the composable was already
  centred in practice, this makes the invariant explicit for both shared components.
- Sweep result: no other empty state draws its own circle. Profile recap/queue/dialog empties are
  cards or plain text, and Ghost/Setup/About icon rows already use `Box(contentAlignment = Center)`
  inside their circles.
- Runtime acceptance screenshots (Search "No results" plus two other empty states) require the
  emulator and are left to the assigned QA worker per the run-9 NO SOUND/no-device rule for
  workers; this worker only ran the compile gate.

## Verification

- `.orchestra/build-gate.ps1`: BUILD SUCCESSFUL (exit 0), no `e:` errors.
