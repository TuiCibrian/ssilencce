# Tasks

- [x] Apply `np-cover-seek-fw12c.patch` with `git apply --3way` (all np source edits, new files, strings and original np openspec docs).
- [x] Resolve the only conflict in `AuroraPlayerScreen.kt` imports, keeping both inherited Play-again imports and the new seek-cancel imports.
- [x] Verify merged `AuroraPlayerScreen.kt` preserves Play-again long-press/count-modal/chip and applies `SeekCancelableSliderRow`/`SeekCancelState` in `PlayerProgress`.
- [x] Verify `strings.xml` contains both inherited keys and the two new seek-cancel keys.
- [x] Format every touched Kotlin/KTS file with project ktlint and run ktlint check.
- [x] Run shared two-slot build gate with `:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` (first parallel run OOM'd playstore while github/fdroid compiled; rerun of the same three tasks green, 1 executed / 68 up-to-date).
- [x] Focused self-review of diff against `.orchestra/PATCH_BASE` and write DOCS_DELTA/STATUS.
