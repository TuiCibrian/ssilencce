# Docs delta — fixer-drawer-drag (run 7 B2 runtime fix)

## Root cause (B2 drawer reorder)

- In `AuroraNavigation.kt`, `AuroraDrawerGroup` computed `fromIndex` from the composition where
  `draggedKey` was still null (the first composition of edit mode), then captured it in the local
  `updateDrag`/`finishDrag` functions used by the row's `detectDragGesturesAfterLongPress` and the
  handle's `detectDragGestures`.
- A Compose pointer-input block keeps the closure it was created with until its keys change; the
  keys (`entry.key`, `index`, the visible-key list) do not change when a drag starts. `onDragStart`
  set `draggedKey`, but the running gesture kept calling `updateDrag` with the stale
  `fromIndex == -1`, so it returned on its first guard: `dragOffset` stayed 0 (no raised/moving row),
  `dragTarget` stayed at the origin (no neighbour displacement, nothing to commit) and the pref was
  never written. This matches the gate-2 evidence: handle swipe, long-press drag, mouse drag and
  `sendevent` streams all produced no displacement while remove buttons and drawer scrolling — which
  do not depend on that derived value — kept working.

## Change (only `ui/component/compose/aurora/AuroraNavigation.kt`)

- The gesture callbacks now resolve the dragged row from live state:
  `rememberUpdatedState(entries)`, `rememberUpdatedState(state)` and
  `rememberUpdatedState(onReorder)`.
- `startDrag(key)` resolves its initial index from the live entries; `updateDrag` recomputes the
  dragged index on every move and clamps `dragTarget` to `0..liveEntries.lastIndex` (one drawer
  category per group); `finishDrag` resolves `from`/`to` from live entries and commits once via
  `state.movedTo(key, targetKey)`.
- Existing visuals/commit path are unchanged: finger-following `translationY` with category-edge
  clamp, raised `zIndex`, 160 ms neighbour displacement, commit only on drop, immediate persistence
  through the existing drawer customization preferences, same state shared with the Settings
  navigation editor.

## Preserved behaviors

- Long-press-to-enter edit mode, Done/back/scrim exits, normal taps outside edit mode, remove
  buttons, add-section restore, empty-category hiding, drawer scrolling and open/close all
  untouched. Scrolling is still disabled only while `dragging` is true, so the drag owns the finger.
- B1/B3/B4/B5 evidence paths are not affected; no strings, preferences, schema or version changes.

## Documentation delta

- `docs/CODE_MAP.md` — append to the `AuroraNavigation.kt` notes: "drawer drag reorder resolves the
  dragged row from live composition state inside the gesture callbacks (`rememberUpdatedState`), so
  handle and long-press drags move/commit instead of capturing the pre-drag `fromIndex == -1`."
- `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, ADRs, `AGENTS.md`, `docs/agents/domain.md`: no
  change (runtime correction of the already documented drawer inline editing; no new setting,
  screen, schema or decision).
