# Tasks — fixer-sync-layout-r11

- [x] Read QA FINDING-1 report, screenshots and evidence; reproduce layout failure statically
      from `LyricsSyncEditor.kt` / `LyricsEditorScreen.kt` measurements.
- [x] Create openspec proposal and tasks.
- [x] Rework `LyricsSyncEditor` into a bounded `LazyColumn(weight(1f))` with a pinned footer
      (preview, Tap/undo/back-5s, Save) and secondary offset/speed options below the line rows.
- [x] Move portrait Sync-mode header, source selector and mode selector into the scroll as
      leading content (landscape unchanged) so the sync editor always gets a positive viewport.
- [x] Keep target-line following via minimal visibility scrolling instead of scrolling the
      target to the top; keep initial open at the top when the target is already visible.
- [x] Keep the offset field visible above the IME (focus + IME bring-into-view).
- [x] Preserve AI states, review notice, manual stamping, undo, shift, save dialog, and LRC
      building unchanged.
- [x] Format touched Kotlin files and run the shared one-slot compile gate for all three debug
      flavors serially.
- [x] Self-review the diff against `.orchestra/PATCH_BASE`; write FIX_REPORT, DOCS_DELTA, STATUS.
