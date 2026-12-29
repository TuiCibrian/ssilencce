# R9-F1-T1 / R9-F3-4 diagnosis (picker list scroll)

Sources (read-only, unchanged): `runtime/verify/results/run9/fix-3/picker-retest/notes.md`,
`finding-R9-F3-4.md`, `10-categories-open.jpg`, `11*`, `12-genres-tap.jpg`, `34-*`, `35-*`,
`10-categories-ui.xml`, `10-categories-activity-top.txt`, and
`runtime/verify/results/run9/fix-1/legacy-r3/` (`finding-R9-F1-triage-category-picker.md`,
`08/09*`).

## 1. Viewport and scroll range are not the failure

- The Categories sheet is the platform `design_bottom_sheet` with the Compose surface from
  `[0,390]` to `[540,1168]` (`10-categories-ui.xml`). The Reset row is at y=501-564 and the
  Done button at y=1105-1168; the checklist is the region between them. The UI dump exposes
  only the Compose drag handle/title/Reset/Done, not the embedded rows, so the native list
  bounds are not in the accessibility tree. `dumpsys activity top` only dumps the activity
  window (`View Hierarchy` for the launcher and `MainActivity`); the dialog is a separate
  window, so its native bounds are not in `10-categories-activity-top.txt` either.
- The screenshot nevertheless shows the list's own vertical scrollbar on the right edge with
  a thumb shorter than the track, i.e. `computeVerticalScrollRange() > extent`. The list is
  clipped at the sheet content area, with Queues/Composers below the fold. The list has a
  real scroll range; it is not a "content fits, nothing to scroll" case.
- `12-genres-tap.jpg` proves the row receives input: tapping Genres produced the app's
  "You can't select more than five categories." message and did not change the selection. A
  tap is below the drag slop, so it still reaches the row. A vertical drag is the failing
  part.

## 2. The vertical drag is lost in the Compose/View interop, not to the flag

- `AuroraSheetDialogFragment` wraps every sheet in `SheetSwipeToDismiss`. That Box carries
  `Modifier.nestedScroll(rememberNestedScrollInteropConnection()).draggable(...)`.
- The embedded list is hosted by `AndroidView` in the same Compose pointer pipeline
  (`AndroidViewHolder` is a `PointerInteropFilter` node and a `NestedScrollingParent3`). The
  upward gesture is claimed by the Compose sheet drag detector; its driver only accepts
  downward offsets (`coerceIn(0f, heightPx)`), so an upward swipe moves neither the list nor
  the sheet. The native list's nested pre-scroll is routed into the Compose/View interop
  (and toward the platform sheet behavior), not used to scroll the list.
- `isNestedScrollingEnabled = true` only enables the View-level nested-scrolling child. It
  cannot stop the Compose pointer arbitration above the `AndroidView`, which is why the
  integrated flag changed nothing on the gated APK (all four gestures pixel-identical).
- The same pattern failed identically for ExtraInfo (`34-*` vs `35-*`), while the other
  settings editors use `PreferenceSheetScaffold`'s Compose `verticalScroll` content instead
  of the native interop.

## 3. Fix

Both pickers now build their checklist with the shared Compose `PreferenceReorderRow` rows
inside `PreferenceSheetScaffold` (scrollable content), like `QuickAccessPreferenceDialog`,
`MenuCustomizationDialog`, `NaturalSortFieldsDialog` and `HeadsetDeviceFilterDialog`. A
Compose scrollable child consumes the drag in the same pointer system and scrolls; the sheet
drag wrapper is left untouched. Max-5/at-least-one, reset, labels, order, Done and saved
instance state are preserved. Reordering uses the shared up/down rows instead of the removed
`ItemTouchHelper` drag handle.

Runtime status: not verified here (no device/emulator access in this worker). The original
R9-F3-4a/R9-F3-4b scroll cases and the dismissal/confirm subchecks must be retested on the
next gated APK.
