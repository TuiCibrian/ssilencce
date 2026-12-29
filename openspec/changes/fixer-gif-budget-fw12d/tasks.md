# Tasks — fixer-gif-budget-fw12d

- [x] Read `openspec/changes/rereview-fw12d/REVIEW.md` and greet existing partial implementations (`GifPreflight`, `SongVideoActions`, F6 call sites)
- [x] B2: add extension record/sub-block/payload budget to `GifPreflight` (1024 records, 1024 sub-blocks, 1 MiB payload) rejecting as `Check.Unsafe`
- [x] B2: lower per-frame cap to 4,194,304 pixels (16 MiB ARGB_8888; 3-frame API 28+ retention ≤ 48 MiB)
- [x] B2: lower cumulative cap to 33,554,432 pixels (32M px; legacy 32 MiB rasters + ≤32 MiB two N32 bitmaps)
- [x] B2: keep 1920x1080 GIF accepted at full size (up to 16 frames) and reject without downsampling; all decode/import/restore paths unchanged
- [x] F6 residual: global display-mode actions await `configLoaded` via `SongVideoActions.openAdjustIfFullscreenActive`
- [x] F6 residual: Show cover/Show video titles in `SongAdapter`, `TagsFragment` (and shared `prepareSongMenu`) only read config when `isConfigLoaded()`
- [x] Write proposal/tasks/DOCS_DELTA (exact doc wording for ADR-087/ADR-080/CODE_MAP/FEATURES/AGENTS)
- [x] Format every touched Kotlin file with project ktlint
- [x] Three-flavor compile/assemble + lint gate green (`assembleGithubDebug assembleFdroidDebug assemblePlaystoreDebug lintGithubDebug`)
- [x] Focused self-review vs `.orchestra/PATCH_BASE`
- [x] Write STATUS done
