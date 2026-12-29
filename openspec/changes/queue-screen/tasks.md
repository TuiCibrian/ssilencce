# Tasks: Aurora queue refinements

## 1. Row reordering without a handle

- [x] 1.1 Remove the 48 dp drag-handle box and glyph from Aurora rows.
- [x] 1.2 Add a long-press row drag detector: long press + move starts library drag reordering; long
  press + release without movement runs the previous long-press selection action.
- [x] 1.3 Keep multi-select, block drag, swipe removal, queue lock and search gating working.

## 2. Remove queue action

- [x] 2.1 Replace the header X action with a confirmation dialog (`Remove queue <name>?`).
- [x] 2.2 Delete the active named queue and load the next remaining queue without auto-playing.
- [x] 2.3 With no remaining queue, stop playback, clear the player queue and close the notification.
- [x] 2.4 Keep the X as a plain close when no named queue is active.

## 3. Status strip

- [x] 3.1 Remove the state chip and "In queue · N · Next" row.
- [x] 3.2 Delete the three now-unused strings.

## 4. Locate pill

- [x] 4.1 Replace the wide text button with a compact glass pill (my-location icon + short label) at
  bottom end above the search field, same visibility rules.

## 5. Queue tab re-selection

- [x] 5.1 Implement `IScrollHelper` in `AuroraQueueFragment` and pass a scroll request flow to
  `QueueScreen`.
- [x] 5.2 Animate to the current song on re-selection, matching the locate action offset.

## 6. Verification

- [x] 6.1 `build-gate.ps1` passes.
- [x] 6.2 Self-review diff (imports, dead code, no unrelated edits).
