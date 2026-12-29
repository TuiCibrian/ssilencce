# Tasks — merger-uikit9

- [x] Read the ui-kit records and inventory; record scope.
- [x] Apply `patches/ui-kit.patch` with `git apply --3way`.
- [x] Create `ui/component/compose/container/` shared pair and View bridges.
- [x] Migrate RepeatOptions, ShuffleModeDialog/Chooser, SeekTo, Screencast, BackgroundColor,
      share-now-playing options.
- [x] Migrate lyrics source/editor/sync/translation dialogs, lyric card and lyrics selection sheet.
- [x] Migrate queue sheet host, queue screen pickers/confirmations, queues manager and merge dialog.
- [x] Migrate profile edit/share/favorites, image editor confirmations/export, song notes,
      sleep timer, shuffle-mode sheet, Aurora drawer add-section modal.
- [x] Resolve `ShuffleModeChooser.kt`: shared containers + icon-semantics glyphs.
- [x] Resolve `QueueFragment.kt`: `AuroraSheetDialogFragment` + ux-ime9a resize + queue-browse.
- [x] Resolve `LyricsEditorScreen.kt`: shared modal/confirm/choice helpers, IME preserved.
- [x] Compile gate green (`.orchestra/build-gate.ps1`).
- [x] Focused diff self-review against `.orchestra/PATCH_BASE`; only ui-kit files differ.
- [x] Preserve `openspec/changes/ui-kit/{proposal,tasks,DOCS_DELTA,STATUS}`.
- [x] Write this checklist, `DOCS_DELTA.md` and `STATUS`.
