# Tasks

- [x] Inventory every bottom sheet host (Compose `AuroraSheet`, platform
      `AuroraSheetDialogFragment`, Dialog-hosted sheets).
- [x] Add the shared `SheetSwipeToDismiss` platform-sheet wrapper (drag, flick, threshold,
      nested-scroll first, reset on dispose).
- [x] Install the wrapper in `AuroraSheetDialogFragment` and keep the platform behavior expanded,
      hideable and draggable.
- [x] Remove duplicate `rememberNestedScrollInteropConnection` usages from platform sheet contents
      (queue, sound, song details, add-to-playlist, scrobbling, shuffle modes, settings scaffold).
- [x] Replace the fake library play-all special-mode Dialog sheet with `AuroraSheet`.
- [x] Compile gate green.
- [x] Self-review diff.
- [x] Sheet inventory + docs delta written (`DOCS_DELTA.md`).
