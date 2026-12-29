# review-crop-entry-fw12e tasks

Read-only preflight; no source/build/device edits. Worker/model: DeepSeek V4.1 Flash, effort MAX.

- [x] Read original image-crop-fw12e QA_REPORT.md and DOCS_DELTA.md and confirm the user brief wording
- [x] Inspect `ImageEditorScreen` edit-source import path and its `ImageEditStore` consumer behavior
- [x] Inspect `SongVideoPickerActivity` picker path, `SongVideoStore` input validation and `SongVideoCropScreen`/`SongVideoCropActivity` capabilities
- [x] Compare both paths with the shared `imagecrop` pipeline (aspects, rotate, accessible controls, saved state, bounded decode/EXIF, cancel)
- [x] Report PASS/FAIL per path with exact file/line references and minimal Path 1 fix suggestion in `REVIEW.md`
- [x] Write `DOCS_DELTA.md`, `proposal.md`, `tasks.md` and `STATUS` (`DONE review-crop-entry-fw12e`)
