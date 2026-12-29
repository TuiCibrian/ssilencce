# fixer-crop-entry-fw12e DOCS_DELTA

This delta supersedes the `image-crop-fw12e` "Entry points not routed" exception for
`ImageEditorScreen` (the static-image-card gallery/background picker). `SongVideoPickerActivity`
remains the justified clip-only exception (video/GIF with its own transform editor; static
images rejected before mutation).

## docs/CODE_MAP.md

Update existing entries:

- `data/local/edits/ImageEditStore.kt` — Responsibilities: `importGalleryImage` accepts the
  shared crop editor's final JPEG from `cacheDir/image_crops`: after validating the file
  location, JPEG SOI/EOI markers and dimensions <= 1600 px it is copied directly (no second
  encode) into `files/edits/images/<id>_gallery.jpg` through a temp-file atomic replace; any
  other URI keeps the bounded 1600 px decode + JPEG 92 re-encode path, also written atomically.
  `MAX_IMAGE_SIZE` (1600) and `CROP_CACHE_SUBDIR` (`image_crops`) are public companion
  constants. Notes: a failed/invalid crop import leaves the previous gallery file untouched;
  load/delete/prune behavior is unchanged.
- `ui/screen/edits/ImageEditorScreen.kt` — Responsibilities: Background -> Gallery choose and
  Choose image / Replace launch `rememberImageCropPickerLauncher(spec =
  ImageCropPresets.EditBackground)` (shared Free default crop editor) and pass the cropped URI
  to `ImageEditorViewModel.importGalleryImage`; Dependencies add `ImageCropPresets` and
  `rememberImageCropPickerLauncher` (`ui/screen/imagecrop`).
- `ui/screen/imagecrop/ImageCropModels.kt` — presets list adds `EditBackground`
  (Free default aspect, `maxDimension = ImageEditStore.MAX_IMAGE_SIZE` = 1600 px, no byte cap;
  JPEG quality 92 is the shared processor default).
- `ui/screen/imagecrop/ImageCropProcessing.kt` — cache directory uses
  `ImageEditStore.CROP_CACHE_SUBDIR` (`image_crops`) so the crop output location and the
  `ImageEditStore` validated handoff share one constant.

## docs/FEATURES.md

Replace the "Shared image crop/adjust editor" bullet wording from `image-crop-fw12e` with:

- **Shared image crop/adjust editor**: every user static-image picker (profile avatar and setup
  wizard avatar, custom playlist cover, custom artist image from artist detail/menus/CAB and the
  artist tag editor, single and batch/album/artist tag editor covers, Downloads Review & edit and
  YouTube-form covers, lock-screen wallpaper, and the image-card editor's Background -> Gallery
  choose/replace) opens a full-screen editor with pinch zoom + pan, rotate 90°, Free / 1:1 / 4:5
  / 16:9 aspect presets (1:1 default for avatar/playlist/artist/covers; Free default for
  wallpaper and image-card background), reset, Done/Cancel, accessible 48 dp zoom/pan/rotate/
  reset controls and preview custom actions, circular avatar preview, saved state across
  rotation and process recreation, EXIF-aware bounded-sampling decode off the main thread, and a
  single crop/encode to each consumer's existing size (avatar 512 px JPEG under 300 KiB; covers
  at 1024/1200/2048/1024; image-card background at 1600 px JPEG 92, copied into
  `files/edits/images/<id>_gallery.jpg` without a second encode). Cancel keeps the previous
  image; stores are reused (the image-card store adds the validated final-crop copy handoff).
  The video/GIF clip picker keeps its separate clip transform editor.

Also update the "Image edits (Create edit)" bullet: the Background gallery image is picked
through the shared crop editor (Free default, 1600 px JPEG 92) and stored under
`files/edits/images/` as before.

## docs/MISSING_FEATURES.md

No change.

## docs/agents/domain.md

No change (no new ADR).

## AGENTS.md

Update the Repository Code Map entries:

- `data/local/` edits: `ImageEditStore` (last ten drafts in `files/edits/` with 512 px
  covers/1600 px gallery images, validated direct-copy handoff of the shared crop editor's
  final 1600 px JPEG 92 without a second encode, atomic gallery replace, generic bounded
  decode/JPEG 92 fallback).
- `ui/screen/` edits: `ImageEditorScreen` Background -> Gallery choose/replace routes through
  the shared `rememberImageCropPickerLauncher` with the `EditBackground` preset (Free default,
  1600 px, JPEG 92).
- `imagecrop/` additions (when applying the `image-crop-fw12e` delta): presets include
  `EditBackground` (Free/1600) and the image-card editor background picker is among the routed
  static-image entry points; `SongVideoPickerActivity` remains the clip-only exception.

## docs/architecture/ADR-*.md

No new ADR.

## Decisions

- **Root cause**: `ImageEditorScreen` registered `PickVisualMedia` directly and passed the raw
  picked URI to `ImageEditStore.importGalleryImage`; the original crop wave documented it as
  "not routed" without a special-media justification. Fixed by routing both gallery launch sites
  through the existing shared launcher/contract and leaving `SongVideoPickerActivity` unchanged.
- **EditBackground preset**: Free default aspect preserves the existing whole-image framing;
  max dimension 1600 matches `ImageEditStore.MAX_IMAGE_SIZE`; JPEG quality 92 matches the
  shared processor default and the previous store re-encode quality; all four presets remain
  selectable in the editor.
- **Single encode**: `ImageEditStore.importGalleryImage` validates and copies the final crop
  JPEG from `cacheDir/image_crops` into `files/edits/images/<id>_gallery.jpg` atomically without
  decoding or re-encoding it, instead of the review's optional "acceptable double 92 encode".
  The copy validates app-cache crop-directory containment, JPEG SOI/EOI markers and dimensions
  <= 1600 px; invalid crop files fail without touching the previous image. Non-crop URIs keep
  the existing bounded decode + JPEG 92 path. Both paths use a temp file + replace and keep the
  saved-draft reference and edit-id guard unchanged.
- **Restoration/cancel**: the Compose `rememberLauncherForActivityResult` inside
  `rememberImageCropPickerLauncher` preserves pending results across rotation/process
  recreation; the shared crop editor restores its draft with `rememberSaveable` and intent
  extras; Cancel/load error/save failure never invoke `onResult` or replace the old image.
