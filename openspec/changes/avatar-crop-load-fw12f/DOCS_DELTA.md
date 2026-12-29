# avatar-crop-load-fw12f DOCS_DELTA

Bug fix in the shared image crop launch/decode path. No new ADR (implementation correction inside ADR-087's
shared crop editor; no architectural change). No Room/preferences/strings changes.

## Root cause (for docs / review notes)

`ImageCropProcessor.decodeBounded` used `resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(input,
null, bounds) } ?: return null` for the `inJustDecodeBounds` pass. `BitmapFactory.decodeStream` returns `null`
by contract when only bounds are requested, so Kotlin's `use` returned `null` and the outer elvis treated every
successful bounds probe as an open failure: `decodeBounded` returned `null` silently (no exception/log), the crop
screen hit `onLoadFailed`, the activity returned `RESULT_CANCELED` + `EXTRA_LOAD_FAILED`, and every entry point
showed `image_crop_load_failed` ("Couldn't open the selected image."). Reproduced on the silent emulator with the
system photo picker path Profile > Edit profile > Change photo > first photo; logcat (diagnostic build, tag
`ImageCropProcessor`) printed `bounds open returned null uri=content://media/picker/0/com.android.providers.media.photopicker/media/417`.
The picker URI read grant itself worked on the emulator, but the launch path was also hardened for OEM pickers.

## docs/CODE_MAP.md

Replace the `ui/screen/imagecrop/ImageCropActivity.kt` entry with:

- `ui/screen/imagecrop/ImageCropActivity.kt` - Full-screen Compose host for the shared image crop/adjust editor.
  - **Purpose:** Run the shared crop editor for any static-image picker and return a cache-file JPEG URI.
  - **Responsibilities:** Registered as `Theme.Ssilencce.Dialog.Fullscreen`, not exported, excluded from recents; receives the source URI as `Intent.data` + `ClipData` with `FLAG_GRANT_READ_URI_PERMISSION` (with the `image_crop_source_uri` String extra kept as fallback) so Photo Picker, `GetContent` and file-manager/`OpenDocument` grants reach the crop activity; reads default aspect, max dimension 16..4096, max bytes and circular preview extras; returns the cropped cache-file URI (`RESULT_OK` with `Intent.data`) on Done or `RESULT_CANCELED` on Cancel/back (plus `EXTRA_LOAD_FAILED` for load failures); shows load/save errors through the shared feedback `showToast` entry point (`image_crop_load_failed`/`image_crop_save_failed`) not raw Toast; logs a warning if started without a source URI.
  - **Inputs:** `Intent.data`/`ClipData` source URI (or legacy `image_crop_source_uri` extra), `image_crop_default_aspect`, `image_crop_max_dimension`, `image_crop_max_bytes`, `image_crop_circular_preview`; `ImageCropSpec`.
  - **Outputs:** `RESULT_OK` cache-file URI or `RESULT_CANCELED` (with `image_crop_load_failed=true` on load failure).
  - **Consumed by:** `ImageCropContract`, `ImageCropLaunchers`, `ImageCropRequest` callers, `AndroidManifest.xml`.
  - **Related files:** `ImageCropScreen.kt`, `ImageCropModels.kt`, `ImageCropProcessing.kt`, `ImageCropLaunchers.kt`.

Replace the `ui/screen/imagecrop/ImageCropProcessing.kt` responsibilities/dependencies with:

- `ui/screen/imagecrop/ImageCropProcessing.kt` - Blocking bounded decode/export helpers and geometry.
  - **Purpose:** Decode picked images safely off the main thread and produce one final JPEG per consumer preset.
  - **Responsibilities:** `ImageCropGeometry` (MIN_ZOOM 1, MAX_ZOOM 8, oriented size by quarter turns, normalized max pan/clamp); `ImageCropProcessor.decodeBounded(context, uri, maxDimension)`: on API 28+ decodes through a bounded software `ImageDecoder` source (`ALLOCATOR_SOFTWARE`, target sample size derived from `ImageInfo.size` so the longest side is bounded to the limit, platform EXIF orientation, HEIC/AVIF/large images supported) and falls back to the sampled `BitmapFactory` path on API 26-27 or when `ImageDecoder` cannot open/decode the URI; the fallback reads EXIF orientation, uses `decodeStream` only to fill bounds (its `null` return in `inJustDecodeBounds` mode is not treated as an open failure), doubles `inSampleSize` up to 1<<20 until `maxSide / sampleSize <= limit`, decodes ARGB_8888 and applies full EXIF orientation (all flips/transposes/rotations), logs null streams/invalid bounds/null decodes/exceptions and still returns null for genuinely undecodable/unreadable files so callers keep `image_crop_load_failed`; `export(...)`: single `Matrix` rotate/scale/crop/draw onto an ARGB_8888 output sized to `maxDimension` on the longer side, draws black behind, encodes JPEG quality 92 (for `maxBytes` falls back through qualities 84/76/68/60/50/40 then up to three 3/4 downscales with qualities 80/65/50 until under the cap; avatar cap under 300 KiB), writes temp `crop_*.jpg` under `cacheDir/image_crops` (`ImageEditStore.CROP_CACHE_SUBDIR`) and prunes entries older than 24 h / beyond 64 files; all blocking methods must run off Main.
  - **Inputs:** Context, source `Uri`, bitmap + rotation/zoom/pan/aspect, maxDimension/maxBytes.
  - **Outputs:** bounded oriented `Bitmap?`, exported cache JPEG `File?`.
  - **Dependencies:** Android `ImageDecoder` (`RequiresApi(P)`)/`Build`/`BitmapFactory`/`ExifInterface`/`Matrix`, `ImageEditStore` cache constants.
  - **Consumed by:** `ImageCropScreen`, `ImageCropModels`.

Optionally update `ui/screen/imagecrop/ImageCropModels.kt` `ImageCropContract` note: `createIntent` now puts the source URI in `Intent.data` + `ClipData` + read grant (models unchanged semantically).

## docs/FEATURES.md

Replace the **Shared image crop/adjust editor** bullet with (only the decode/launch wording changes; rest of the
existing bullet stays):

- **Shared image crop/adjust editor** - Every user static-image picker (profile avatar and setup wizard avatar, custom playlist cover, custom artist image from artist detail/menus/CAB and the artist tag editor, single and batch/album/artist tag editor covers, Downloads Review & edit and YouTube-form covers, lock-screen wallpaper, and the image-card editor's Background -> Gallery choose/replace) opens a full-screen editor with pinch zoom (1x-8x) + pan, rotate 90°, Free / 1:1 / 4:5 / 16:9 aspect presets (1:1 default for avatar/playlist/artist/covers; Free default for wallpaper and image-card background), reset, Done/Cancel, accessible 48 dp zoom/pan/rotate/reset buttons and preview custom actions/state description, circular avatar preview, saved state across rotation and process recreation, EXIF-aware bounded decode off the main thread (API 28+ uses `ImageDecoder` with a target sample size for HEIC/AVIF/large images; API 26-27 and fallback use sampled `BitmapFactory` + EXIF; the source URI is forwarded to the crop activity as `Intent.data` + `ClipData` with `FLAG_GRANT_READ_URI_PERMISSION`, so system Photo Picker, `GetContent` and file-manager/`OpenDocument` grants all work), and a single crop/encode to each consumer's existing size (avatar 512 px JPEG under 300 KiB; covers at 1024/1200/2048/1024; image-card background at 1600 px JPEG 92, copied into `files/edits/images/<id>_gallery.jpg` without a second encode). Free keeps the current oriented source aspect at 1x zoom (pan/zoom allow sub-cropping); Cancel or a load/save failure keeps the previous image and does not invoke the result; genuinely undecodable/unreadable files still close with "Couldn't open the selected image." (`image_crop_load_failed`) and an export failure reports `image_crop_save_failed`; stores are reused unchanged (the image-card store adds the validated final-crop copy handoff, rejecting files outside `cacheDir/image_crops`, without JPEG SOI/EOI or over 1600 px). The video/GIF clip picker (`SongVideoPickerActivity`) keeps its separate clip transform editor.

## docs/MISSING_FEATURES.md

No change.

## docs/agents/domain.md

No change (no new ADR; ADR count unchanged).

## AGENTS.md

In the `ui/screen/` bullet, update the `imagecrop/` parenthesis to:

`imagecrop/` (shared full-screen Compose image crop/adjust editor: `ImageCropActivity`
not exported/excluded from recents, source URI forwarded as `Intent.data` + `ClipData` +
`FLAG_GRANT_READ_URI_PERMISSION` with String-extra fallback, `ImageCropScreen` pinch zoom
1x-8x/pan/rotate 90°/Free-1:1-4:5-16:9/reset/Done/Cancel, 48 dp controls + accessible custom
actions/state description, circular avatar preview, saveable draft restored across
rotation/process recreation, `ImageCropProcessing` bounded EXIF-aware decode (working side
`max(maxDimension, 1024)` capped 2048; API 28+ `ImageDecoder` software sampling with HEIC/AVIF
support and `BitmapFactory` + EXIF fallback; `inJustDecodeBounds` null no longer treated as
open failure) and single matrix crop/encode to each preset size with avatar quality fallback,
`ImageCropModels` presets ... unchanged)

## Decisions

- Root cause is fixed in the single shared `ImageCropProcessor.decodeBounded` path so every crop entry point
  (avatar, playlist cover create/edit, artist image, single/batch tag covers, downloads covers, lock-screen
  wallpaper, image-card background) works for Photo Picker, `GetContent` and file-manager/`OpenDocument` URIs;
  no entry-point-specific workaround was added.
- `ImageDecoder` is preferred on API 28+ (software allocator, bounded target sample size, platform EXIF
  orientation so no double rotation) with the sampled `BitmapFactory` path kept for API 26-27 and as fallback
  for non-seekable/unsupported sources; both paths share the same power-of-two sample bound.
- `ImageCropActivity.intent` now sets `Intent.data`, `ClipData` and `FLAG_GRANT_READ_URI_PERMISSION` while
  retaining the legacy `image_crop_source_uri` String extra fallback; `onCreate` reads `intent.data` first.
- Genuinely undecodable or unreadable files still return `null` from `decodeBounded` and keep the existing
  `image_crop_load_failed` ("Couldn't open the selected image.") feedback; failures are logged under the
  existing `ImageCropProcessor` tag. No new strings, preferences or Room changes.
