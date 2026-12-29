# DOCS_DELTA - triage-category-scroll9

## Decisions

- **CODE_FIX, not NO_CODE_FIX.** R9-F1-T1 is a real product regression. The recorded swipes were
  inside the list (x=250/300, y=620-1000), the old AlertDialog version of the same picker scrolled
  and reached Queues (`255-library-categories.xml` -> `256` -> `257`), and only the current
  platform-sheet host fails. The five-category cap limits visible tabs, not the picker's scroll
  range, so it does not explain the obstacle.
- Both `CategoriesPreferenceDialog` and `ExtraInfoPreferenceDialog` extend
  `AuroraSheetDialogFragment` (the `SheetSwipeToDismiss` host), use
  `PreferenceSheetScaffold(scrollable = false)` and embed the same draggable AndroidView
  RecyclerView with nested scrolling disabled. The identical root cause and fix apply to both.
- The embedded RecyclerViews now have nested scrolling enabled. The shared
  `SheetSwipeToDismiss` nested-scroll interop needs that dispatch to mark the ComposeView as a
  nested-scrolling child; the list then scrolls before the sheet's drag-to-dismiss gesture takes
  over. The legacy `false` value predates the platform sheet host.

## docs/CODE_MAP.md

Under `ui/component/preferences/dialog/`, update these entries:

- `CategoriesPreferenceDialog.kt` - the embedded RecyclerView keeps nested scrolling enabled so
  the shared platform-sheet nested-scroll bridge scrolls the category list before the sheet
  drag-to-dismiss gesture.
- `ExtraInfoPreferenceDialog.kt` - same nested-scroll requirement for its draggable extra-info
  RecyclerView in the shared platform sheet.

## docs/FEATURES.md, docs/MISSING_FEATURES.md, ADRs

No changes: this restores the pickers' existing scroll behavior and adds no feature or
architectural decision.
