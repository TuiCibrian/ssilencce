# fixer-crop-entry-fw12e

## Why

The shared full-screen image crop editor (run-12 `image-crop-fw12e`) was not wired into the
image-card editor's Background -> Gallery choose/replace picker. `ImageEditorScreen` still
opened the system photo picker directly and passed the raw URI to `ImageEditorViewModel` /
`ImageEditStore.importGalleryImage`, so a static-image entry point bypassed the Free / 1:1 /
4:5 / 16:9 crop, rotate, accessible controls and restorable crop state required "everywhere".
The preflight (`REVIEW-CROP-ENTRY.md`) confirmed the video/GIF clip picker
(`SongVideoPickerActivity`) has justified separate clip semantics and must stay unchanged.

## What Changes

- Route both `ImageEditorScreen` gallery/background launch sites (Background -> Gallery when no
  image exists and Choose image / Replace) through the existing
  `rememberImageCropPickerLauncher` with a new `ImageCropPresets.EditBackground` spec:
  Free default aspect (whole-image framing), all four presets selectable, 1600 px max
  dimension and JPEG quality 92 matching `ImageEditStore` (no 1024 cover cap).
- Keep the internal `files/edits/images/<id>_gallery.jpg` ownership, saved-draft
  `backgroundImage` reference, `ImageEditorViewModel` edit-id guard, pending-result
  restoration, and Cancel/load/save failure semantics (old image untouched).
- In `ImageEditStore.importGalleryImage`, detect the crop editor's final JPEG in
  `cacheDir/image_crops` (validated location, JPEG SOI/EOI markers and dimensions <= 1600 px)
  and copy it atomically into `files/edits/images/<id>_gallery.jpg` without decoding or
  re-encoding it. Other URIs keep the bounded decode + JPEG 92 generic path, also written
  atomically. Cancel/error never replaces the previous image.
- `SongVideoPickerActivity` is unchanged (video/GIF clip-only semantics).
- No Room, version, preference, string, test or maintained-doc changes; docs delta recorded in
  `DOCS_DELTA.md`.
