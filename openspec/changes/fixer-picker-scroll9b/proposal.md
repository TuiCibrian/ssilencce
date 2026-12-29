# fixer-picker-scroll9b - Settings picker list scroll

## Why

R9-F1-T1 / R9-F3-4 remain open after the `triage-category-scroll9` integration. The
`isNestedScrollingEnabled = true` flag was present in both pickers on the gated APK
`6F5F4C0EBFD1FED4EDC5E1502B7A4AC0C795ABE9C1535C8C3CB925E66EB845CD`, yet four valid upward
gestures inside each list left the content pixel-identical (`runtime/verify/results/run9/fix-3/picker-retest/`).
Taps reach the rows, dismissal/Back/scrim and Done still work. The flag only turns on the
View-level nested-scrolling child; it cannot arbitrate the gesture against the Compose sheet
drag wrapper above the `AndroidView`, so the native list still loses vertical drags.

## What Changes

- `CategoriesPreferenceDialog`: replace the embedded native `RecyclerView` (and
  `CategoryInfoAdapter`/`ItemTouchHelper`) with the shared Compose `PreferenceReorderRow`
  checklist used by the other settings editors. The sheet contents scroll through
  `PreferenceSheetScaffold`, so offscreen Queues/Composers are reachable. Max-5 and
  at-least-one toasts, reset-to-default, order and Done semantics are preserved; reordering
  uses the shared up/down rows.
- `ExtraInfoPreferenceDialog`: same conversion, preserving the now-playing/widget preference
  key, reset-to-default, labels and Done semantics.
- Save/restore instance state keeps the same `LIBRARY_CATEGORIES` / `SAVED_KEY` parcelable
  keys.

No change to the shared sheet host, `SheetSwipeToDismiss`, the player, lyrics, folders,
preferences, Room, versions, dependencies or test configuration.
