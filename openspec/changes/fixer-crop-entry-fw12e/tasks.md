# fixer-crop-entry-fw12e tasks

- [x] Read baseline `ImageEditorScreen`/`ImageEditorViewModel`/`ImageEditStore` and shared `imagecrop` pipeline.
- [x] Add `ImageCropPresets.EditBackground` (Free default, 1600 px = `ImageEditStore.MAX_IMAGE_SIZE`, JPEG 92 shared default).
- [x] Route both `ImageEditorScreen` background/gallery launch sites through `rememberImageCropPickerLauncher`.
- [x] Preserve internal gallery file ownership, saved-draft reference, edit-id guard, pending-result restore and cancel/error behavior.
- [x] Add validated single-encode handoff/copy of the final crop JPEG in `ImageEditStore.importGalleryImage` (atomic replace; generic imports keep bounded decode + JPEG 92).
- [x] Keep `SongVideoPickerActivity` unchanged (justified clip-only exception).
- [x] Format touched Kotlin files; shared one-slot three-flavor compile gate green; focused self-review vs `.orchestra/PATCH_BASE`.
- [x] Write proposal.md, DOCS_DELTA.md, QA_REPORT.md and STATUS.
