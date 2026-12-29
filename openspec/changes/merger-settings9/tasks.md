# Tasks - merger-settings9

- [x] Read `AGENTS.md`, `AGENT_PROTOCOL.md`, the wave-3 backlog section and the imported
  `ui-dialogs-settings` records.
- [x] Apply `patches/ui-dialogs-settings.patch` with `git apply --3way`.
- [x] Resolve the eight conflicted files, keeping the shared Aurora containers and the inherited
  padding/IME helpers.
- [x] Reconcile long settings lists/inputs with `floatingChromeBottomPadding`,
  `modalBottomPadding` and `imePadding`; keep `AuroraSheetDialogFragment`'s adjust-resize window.
- [x] Preserve the update release-ignore action when the new modal is dismissed without download.
- [x] Verify the net diff against `.orchestra/PATCH_BASE` touches only the 43 patch files.
- [x] Compile gate green via `.orchestra/build-gate.ps1`.
- [x] One focused diff self-review (no debug code, no library-owned migration expansion).
- [x] Record proposal/tasks/DOCS_DELTA/STATUS for this slug.
