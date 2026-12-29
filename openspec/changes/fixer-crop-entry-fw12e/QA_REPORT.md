# fixer-crop-entry-fw12e QA report

Off-device verification only; no device, adb, emulator or runtime UI was used (the wave's sole
device lease belongs to dragfixer). No lint/assemble was run per the brief.

## Scope verified

- Static-image-card background picker (`ImageEditorScreen`) both launch sites (Background ->
  Gallery choose when no image and Choose image / Replace) now use
  `rememberImageCropPickerLauncher(spec = ImageCropPresets.EditBackground)`.
- `EditBackground` preset: `defaultAspect = Free`, `maxDimension =
  ImageEditStore.MAX_IMAGE_SIZE` (1600), `maxBytes = null`, shared processor default JPEG
  quality 92; all four aspect presets remain offered by `ImageCropScreen`.
- `ImageEditStore.importGalleryImage` validated handoff: a file URI inside
  `cacheDir/image_crops` is checked for JPEG SOI/EOI markers and dimensions <= 1600 px, then
  copied byte-for-byte to `files/edits/images/<id>_gallery.jpg` via temp+replace (no second
  JPEG encode); invalid crop file fails and leaves the old image; non-crop URIs keep the
  existing bounded decode (1600 px) + JPEG 92 encode path, now also atomic via temp+replace.
- `ImageEditStore.CROP_CACHE_SUBDIR` is shared with `ImageCropProcessor` so the output cache
  directory and handoff validation cannot drift.
- `ImageEditorViewModel.importGalleryImage` edit-id guard, state update only on success,
  `edit_gallery_image_failed` on failure, saved-draft `backgroundImage` reference and
  `files/edits/images/` ownership remain unchanged.
- Pending crop results survive rotation/process recreation through the existing Compose
  `rememberLauncherForActivityResult` chain; Cancel/load error/save failure return null/no
  result and leave the previous image untouched.
- `SongVideoPickerActivity` unchanged (video/GIF clip-only semantic exception).

## Verification executed

- Formatted every touched Kotlin file:
  `scripts/ktlint.ps1 format` on `ImageEditStore.kt`, `ImageEditorScreen.kt`,
  `ImageCropModels.kt`, `ImageCropProcessing.kt` (exit 0).
- Shared one-slot build gate with all three flavors:
  `& .\.orchestra\build-gate.ps1 -Tasks ':app:compileGithubDebugKotlin',':app:compileFdroidDebugKotlin',':app:compilePlaystoreDebugKotlin'`
  - First attempt: `compileFdroidDebugKotlin` and `compileGithubDebugKotlin` passed;
    `compilePlaystoreDebugKotlin` failed with Kotlin backend `OutOfMemoryError: Java heap
    space` (environment memory contention, no source `e:` errors).
  - Second attempt: `BUILD SUCCESSFUL in 1m 41s`, `[build-gate] exit=0` (log
    `ssilencce-orchestra/logs/fixer-crop-entry-fw12e.log`), all three flavors compiled. The
    gate ran `gradlew --stop` internally while holding its slot; no manual stop was run.
- Focused self-review of the diff against baseline tree
  `492e96e9d053a4df10eecd493d8b582e5253b589` (`.orchestra/PATCH_BASE`): only the four focused
  source files changed, no debug code, no unused imports after formatting, no unrelated edits,
  no version/strings/Room/preference/maintained-doc changes.

## Limitations

- On-device behavior (photo picker -> crop editor -> background preview/draft save, rotation/
  process recreation, cancel/error paths and final JPEG bytes) is left to final QA (`crop-b`)
  per the off-device brief; not executed here.
