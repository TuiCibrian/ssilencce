# DOCS_DELTA — fixer-gate-semantics-fw2

No documentation change is required.

The existing gated-action documentation remains correct:

- `docs/CODE_MAP.md` (`ui/screen/queue/QueueScreen.kt` entry, fix-wave 2 pass: "gates row taps
  and index-based row actions until the published order catches up") still describes the same
  gate. The row body is now also disabled for accessibility during that bounded pending window,
  which matches the already documented behavior that its row taps do nothing there.
- `docs/FEATURES.md` queue bullet remains accurate: no user-visible feature, default, string or
  preference changes.
- `docs/MISSING_FEATURES.md`, `AGENTS.md`, `docs/agents/domain.md` and the ADRs need no edit (no
  architectural decision, no new class/state/API/schema).

## Decisions

- Used the reviewer's primary suggestion (`enabled = !queueIndexActionsPending` on the existing
  `combinedClickable`) instead of adding a second `semantics { disabled() }`; this is the minimal
  change and leaves `role`, labels, callback guards and gesture handling untouched.
