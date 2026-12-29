# Docs Delta (merger-drag-fw2)

This change applies the `queue-drag-fw2` feature to the current integrated queue screen.
The authoritative feature documentation delta is
`openspec/changes/queue-drag-fw2/DOCS_DELTA.md` (kept intact in this worktree); apply it
as written. The notes below are the reconciliation-specific additions. No ADR is needed:
no architecture, schema, dependency or preference decision changed.

## Root causes found during reconciliation

1. **Queue-switch list fade was replaced by the drag modifier rewrite.** `queue-switch-fw2`
   owns the 140 ms shown-queue fade on the LazyColumn (`graphicsLayer { alpha =
   queueSwapAlpha.value }`). The incoming drag patch replaces that modifier chain with its
   Initial-pass pointer tracker, so a naive application would silently remove the fade.
   Both are now chained on the same LazyColumn; the fade remains list-only and the drag
   tracker only observes, never consumes, pointer events.

2. **Post-drop placement hold was dropped from `onDragStopped`.** `queue-switch-fw2` holds
   `animateItem` placement for 500 ms after an in-queue edit (`holdQueueRowAnimation()`).
   The incoming drop handler predates that and replaced the old callback wholesale. The
   hold is restored on drop, so the dragged order still settles with placement animation
   while a shown-queue swap stays fade-only.

3. **Held-handle state leaked after the finger lifted.** The incoming `handlePressTracker`
   set `pressedHandleKey` on the Initial pass and cleared it only in the `finally` of the
   long-lived pointer coroutine (which runs when the row leaves composition). The row then
   kept `swipeEnabled = false` and its long-press selection gated forever after a plain
   handle press. The key is now cleared when the pointer is released, before waiting for
   the next press; the drag still owns gesture priority while the finger is down.

## docs/CODE_MAP.md

Apply the `queue-drag-fw2/DOCS_DELTA.md` additions. In the `QueueScreen.kt` update, append
to the added responsibilities:

```
The queue-switch list fade (`queueSwapAlpha` in `graphicsLayer`) and the shared
frame-synchronised IME search-pill placement (`searchPillChromeOffset` /
`followShellChrome`) stay on the same LazyColumn; only the content bottom padding,
locate-pill lift and reorderable scroll padding are frozen for the duration of a touch.
```

## docs/FEATURES.md

Apply the `queue-drag-fw2/DOCS_DELTA.md` queue drag bullet. No user-facing behaviour is
added by the reconciliation beyond that bullet: the shown-queue fade and the IME pill
behaviour are unchanged.

## docs/MISSING_FEATURES.md

No change (no missing-feature gap is implemented or removed by this fix).

## docs/agents/domain.md / AGENTS.md

Apply the `queue-drag-fw2/DOCS_DELTA.md` queue code-map sentence. Add no ADR and no count
change.

## Decisions

- **Chained, not replaced.** The LazyColumn keeps `fillMaxWidth()` → the queue-switch
  `graphicsLayer` fade → the drag pointer tracker. Modifier order does not change layout
  or pointer coordinates: `graphicsLayer` is draw-only and the tracker measures in the
  list's local coordinate space.
- **One frozen layout window.** The drag pointer tracker reports finger-down/up so the
  content bottom padding and the reorderable `scrollThresholdPadding` freeze for the same
  whole-touch window that already freezes the drag; the queue-switch fade and IME shell
  placement are not affected.
- **Release-pointer drop wins.** The drop still resolves the final slot from the release
  position over the stationary layout rows and commits once by stable row key for both the
  active queue and a shown non-active saved queue; queue-switch's tapped stored index and
  saved-order activation paths are untouched.
- **Handle release clears the guard.** Suppressing the row long-press/swipe is required
  only while the handle is held; releasing the key immediately restores normal swipe and
  selection for that row.
