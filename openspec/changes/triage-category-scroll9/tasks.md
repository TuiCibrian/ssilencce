# Tasks - triage-category-scroll9

- [x] Read R9-F1-T1, the legacy-r3 notes and the 08/09 captures; validate the swipe bounds against
      the dialog screenshot.
- [x] Compare the pre-migration AlertDialog picker evidence (`255..257`) with the current sheet.
- [x] Rule out invalid coordinates and the five-tab selection cap as the cause.
- [x] Confirm `ExtraInfoPreferenceDialog` uses the same `AuroraSheetDialogFragment` +
      `SheetSwipeToDismiss` + `PreferenceSheetScaffold(scrollable = false)` + AndroidView
      RecyclerView path, so the same root cause applies.
- [x] Fix both pickers: enable nested scrolling on the embedded RecyclerView so the shared sheet
      bridge scrolls the list before drag-to-dismiss.
- [x] Compile gate green after the final two-file patch (`.orchestra/build-gate.ps1`, exit 0).
- [x] Diff self-review: two files, 6 insertions / 2 deletions, no unrelated edits.
