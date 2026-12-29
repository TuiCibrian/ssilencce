# Tasks

- [x] Read the lyrics-select proposal/tasks/DOCS_DELTA and inspect the inherited worktree diff against `.orchestra/PATCH_BASE`.
- [x] Apply `patches/lyrics-select.patch` with 3-way application.
- [x] Resolve `LyricsView.kt`: keep the accent-derived current-line tint and add the selection color.
- [x] Keep the accent-derived `MaterialTheme` primary for the selection highlight in Aurora; keep the patch fallback outside Aurora.
- [x] Verify the selection sheet, repeat page, Sync editor entry, top-edge controls, strings and icon.
- [x] Confirm no inherited accent-aurora/edit-quality/home-profile-bar changes are included in the exported diff.
- [x] Run `.orchestra/build-gate.ps1` until compile-green.
- [x] One focused diff self-review; write DOCS_DELTA and STATUS.
