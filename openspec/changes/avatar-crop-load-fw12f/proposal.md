# avatar-crop-load-fw12f — fix system photo picker -> shared crop editor load failure

## Why

On a POCO (HyperOS, Android 14+), Profile > Edit profile > Change photo > system photo picker
(PickVisualMedia) > any normal gallery photo made the shared crop editor (`ImageCropActivity`) close
immediately with `R.string.image_crop_load_failed`: `ImageCropScreen` called
`ImageCropProcessor.decodeBounded`, which returned null. Reproduced on the silent emulator with the same
picker path; the root cause was the `inJustDecodeBounds` stream expression in `decodeBounded`:
`resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(input, null, bounds) } ?: return null`.
`BitmapFactory.decodeStream` returns null by contract in bounds-only mode, so `use` returned null and the
elvis treated every successful bounds probe as a failed open, returning null silently for every image and
every shared crop entry point. The picker URI read grant worked on the emulator; the launch path was also
hardened for OEM pickers.

## What Changes

- Fix `ImageCropProcessor.decodeBounded` (shared by every crop entry point): API 28+ bounded `ImageDecoder`
  decode (software allocator, target sample size, platform EXIF orientation, HEIC/AVIF/large images) with
  the repaired sampled `BitmapFactory` + EXIF fallback (API 26-27 or incompatible streams). The bounds pass
  no longer uses `BitmapFactory.decodeStream`'s null return as an open failure; null streams, invalid bounds,
  null decodes and exceptions are logged under the `ImageCropProcessor` tag while genuinely undecodable files
  still return null and keep the existing `image_crop_load_failed` message.
- Harden `ImageCropActivity`'s launch contract: `intent()` puts the source URI in `Intent.data` + `ClipData`
  (`newRawUri`) with `FLAG_GRANT_READ_URI_PERMISSION` (legacy String extra retained as fallback), so Photo
  Picker, `GetContent` and file-manager/`OpenDocument` URI grants reach the crop activity; `onCreate` reads
  `intent.data` first.
- No changes to crop presets/UI/stores, strings, preferences or Room schema.

## Decisions

- Fixed the single shared launch/decode path instead of adding entry-point-specific retries; all crop entry
  points (avatar, playlist cover create/edit, artist image, single/batch tag covers, downloads covers,
  lock-screen wallpaper, image-card background) benefit.
- Kept the existing `ImageCropContract` result semantics and the user-visible error message.
- Root cause and docs update bullets recorded in `DOCS_DELTA.md`; emulator proof and restoration details in
  `QA_REPORT.md` and `.orchestra/DEVICE_RELEASED`.
