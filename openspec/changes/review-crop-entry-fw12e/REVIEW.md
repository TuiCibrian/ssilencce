# review-crop-entry-fw12e — bounded two-picker requirement preflight (READ-ONLY)

**Worker/model confirmation:** running as **DeepSeek V4.1 Flash** (provider `opencode-go`, model ID
`deepseek-v4.1-flash`), **effort MAX** (template/default MAX). Model kept unchanged.

Scope: bounded read-only review of the two image-entry paths explicitly bypassed by
`image-crop-fw12e` (inherited tree, `.orchestra/PATCH_BASE` `492e96e9`): (1) the edit-card
gallery/background import in `ImageEditorScreen`, and (2) the video/GIF clip picker in
`SongVideoPickerActivity`. No source/build/device/test/config/history/maintained-doc changes were
made; this preflight does not replace the later full-wave focused review.

## Requirement baseline

- Original fw12e brief (`image-crop-fw12e`): add a shared full-screen Compose image crop/adjust
  editor and "use it EVERYWHERE the user can add an image ... and any other image entry point you
  find (grep PickVisualMedia/GetContent/image pickers; list them in QA_REPORT)". Required editor
  features: pinch zoom + pan, rotate 90°, aspect presets Free / 1:1 / 4:5 / 16:9 (default per
  entry point), reset, Done/Cancel, accessible 48 dp zoom/pan/rotate controls (no gesture-only
  actions), saved state across rotation/process recreation; output decoded with bounded sampling
  and EXIF orientation, cropped/encoded once to the consumer's existing size off the main thread;
  cancel keeps the previous image; existing stores reused unchanged apart from receiving the
  cropped image.
- `image-crop-fw12e/QA_REPORT.md:45-46` lists `ImageEditorScreen` and `SongVideoPickerActivity`
  as "Intentionally NOT routed"; `image-crop-fw12e/DOCS_DELTA.md:105-107` records the same as a
  "Entry points not routed" decision. A documentation exception by itself does not satisfy the
  explicit "EVERYWHERE / any other image entry point" requirement; each path must either route
  static images through the shared pipeline or actually have justified special-media semantics.

## Shared pipeline reference (what routing must provide)

- `app/src/main/java/com/ssilencce/ui/screen/imagecrop/ImageCropActivity.kt:36-70,73-83`: full-screen
  host, Done returns cropped cache-file URI as `RESULT_OK`, Cancel returns `RESULT_CANCELED`;
  source URI/spec extras reconstructed at `:39-55,98-108`.
- `app/src/main/java/com/ssilencce/ui/screen/imagecrop/ImageCropScreen.kt:135-140`: `rememberSaveable`
  for zoom/panX/panY/rotation/aspectName/saving; `:179-185` aspect labels; `:231-252`
  rotate/aspect/reset; `:254-281` export on `Dispatchers.IO`; `:356-394` preview state description,
  live region, and custom actions (zoom/pan/rotate/reset); `:518-542` aspect chips min 48 dp;
  `:548-608` control rows; `:630-655` 48 dp `AdjustControlButton`.
- `app/src/main/java/com/ssilencce/ui/screen/imagecrop/ImageCropProcessing.kt:95-128` bounded sampled
  decode with full EXIF orientation (`:300-367`); `:130-202` single matrix crop/rotate/scale export
  to `spec.maxDimension`, JPEG quality 92 (`:87`, `:204-241`), cache pruning (`:90-92`, `:283-297`).
- `app/src/main/java/com/ssilencce/ui/screen/imagecrop/ImageCropModels.kt:31-39` aspect enum
  (Free/1:1/4:5/16:9), `:66-111` specs/presets, `:118-127` contract (`parseResult` returns null on
  cancel).
- `app/src/main/java/com/ssilencce/ui/screen/imagecrop/ImageCropLaunchers.kt:32-64`
  `rememberImageCropPickerLauncher` chains picker -> `ImageCropActivity` and only forwards non-null
  crop results.

## Path 1 — `ImageEditorScreen` edit-source (gallery background) import: FAIL

**Actual picker / input type:** static images. `ImageEditorScreen.kt:141-146` registers
`rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia())` and passes the
picked URI straight to `viewModel.importGalleryImage(uri)` at `:144`. Both launch sites
(`:294-300`) use `PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)`
(system photo picker, image-only): selecting the Background -> Gallery chip when no image exists
(`:292-296`) and the "Choose image"/"Replace" button (`:298-300`, `:816-841`). No `ImageCrop*`
class/contract/launcher is imported or used anywhere in `ui/screen/edits`.

**Consumer pipeline currently applied:** `ImageEditorViewModel.kt:282-310` calls
`ImageEditStore.importGalleryImage(editId, uri)` (`ImageEditStore.kt:126-149`), which decodes the
original picked document on `Dispatchers.IO` bounded to `MAX_IMAGE_SIZE = 1600` px
(`:132-137`, `:263-303`, constants `:319`), writes JPEG quality 92 (`:250-260`, `:320`) to
`files/edits/images/<editId>_gallery.jpg` (`:139-141`), and the editor loads/uses it as the card
background, drawn with `drawImageFill` (`ImageEditCard.kt:167-177`) and saved in the draft's
`backgroundImage` field (`ImageEdit.kt:75`). There is no crop frame, zoom, pan, rotate, aspect
preset, reset-transform, accessible transform controls/custom actions, or restorable crop
transform anywhere in this editor's tool set (`ImageEditorScreen.kt:102-110` only Text/Lines/
Background/Audio/Format; `BackgroundPanel` `:790-843` only background chips + picker button;
`FormatPanel` `:901-922` chooses card export format, not image crop). On API 26-27 the consumer's
`BitmapFactory` fallback (`ImageEditStore.kt:279-303`) also does not apply EXIF orientation.

**Verdict: FAIL.** This is a static-image entry point (user-facing "add an image" action) and it
bypasses the shared editor. Neither bounded decode in the store nor the card editor's unrelated
tools are equivalent to the requested shared Free/1:1/4:5/16:9 + rotate + accessible +
state-restorable pipeline, and this is not special video/GIF media.

**Minimal fix suggestion:**

1. Route both launch sites through the shared pipeline:
   `rememberImageCropPickerLauncher(spec = ImageCropPresets.EditBackground, onResult = { uri -> viewModel.importGalleryImage(uri) })`
   in `ImageEditorScreen.kt` (replace the direct picker at `:141-146` and call the returned lambda
   at `:295` and `:299`), or use `ImageCropContract`/`ImageCropRequest` as other routed entry
   points do. Add `ImageCropPresets.EditBackground` to `ImageCropModels.kt` (or an equivalent
   local `ImageCropSpec`).
2. Correct consumer limits/quality: `maxDimension = 1600` (matches
   `ImageEditStore.MAX_IMAGE_SIZE`, `:319`), `maxBytes = null`, JPEG quality 92 (shared processor
   default already matches `ImageEditStore.JPEG_QUALITY = 92`, `:320`). Default aspect: recommend
   `ImageCropAspect.Free` so the existing whole-image framing is preserved (like the wallpaper
   entry point); if the team classifies the card background as a cover, use `Square` per the
   brief's cover default. All four presets must remain selectable in the editor. Keep
   `ImageEditStore` unchanged and pass the cropped URI to `importGalleryImage`, which copies it
   into internal `files/edits/images/..._gallery.jpg` (so saved drafts never reference the prunable
   `cacheDir/image_crops` file); note the existing store re-encodes at JPEG 92 (acceptable double
   92-quality encode; optionally avoid it only if the store is extended while preserving the
   internal copy and limits).
3. Preserve state restoration: use the Compose launcher registration so the pending crop result
   survives rotation/process recreation; shared `ImageCropScreen` `rememberSaveable` state plus
   intent-extras source URI/spec restore the crop draft and resume an in-flight export. Existing
   `ImageEditorDialogFragment` persists the draft on pause/dismiss (`:84-87,100-103`) and the
   saved draft keeps `backgroundImage` in `files/edits/recent.json` (`ImageEditStore.kt:48-60`),
   so the cropped background survives editor recreation; keep `ImageEditorViewModel`'s edit-id
   guard (`:285-301`) so a late result cannot overwrite another draft.
4. Preserve cancel semantics: `ImageCropContract.parseResult` returns null on `RESULT_CANCELED`
   and `rememberImageCropPickerLauncher` only invokes `onResult` for non-null (`:38-55`), so
   cancelling the picker or crop leaves the previous `background`/`backgroundImage`, `gallery`
   bitmap and stored gallery file untouched. A crop load failure toasts and cancels
   (`ImageCropScreen.kt:128-133`, `ImageCropActivity.kt:79-89`); `importGalleryImage` updates state
   only on success and shows `edit_gallery_image_failed` otherwise (`ImageEditorViewModel.kt:290-305`).
   Keep that behavior and do not clear the old image before a new crop completes.

## Path 2 — `SongVideoPickerActivity` video/GIF clip picker: PASS

**Actual picker / input type:** `SongVideoPickerActivity.kt:26-27` registers
`ActivityResultContracts.PickVisualMedia()`, launched at `:51-55` with
`PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)` (photo picker for
images and videos). The result at `:32-41` is passed directly to
`SongVideoStore.import(this, songId, uri)` (`:33`); cancelling returns null and finishes without
mutation (`:28-30`).

**Actual accepted inputs (clip-only, static images rejected):** `SongVideoStore.kt:35` supports
only `mp4`, `webm`, `gif` (`supportedExtensions`; `namePattern` `:37` only
`<songId>.<mp4|webm|gif>`). `extensionFor` (`:560-571`) accepts only MIME `video/mp4`,
`video/x-m4v`, `application/mp4`, `video/webm`, `image/gif`, or a display-name suffix in those
three formats; `import` returns `SongVideoImportResult.Unsupported` at `:235` for static JPEG/PNG/
WebP/HEIC/etc. before any config reset or file removal (`:253-262`), so a selected static image is
rejected with the `song_video_unsupported` toast (`SongVideoPickerActivity.kt:34-38`,
`strings.xml:377` "Choose an MP4, WebM or GIF file.") and the previous clip/config remain intact.
Accepted bytes are additionally limited to 50 MiB (`:31`, `:236`, `:247`), signature-verified
for ftyp/EBML/GIF8 (`:248`, `:597-646`), GIF-preflighted (`:249-251`, `GifPreflight.isSafe`) and
stored verbatim without transcoding/downscaling (`:265-266`) under `files/song_media/`.
Therefore static images never enter a still-image assignment flow here; only video/GIF clip media
does. (GIF acceptance is by `GIF8` signature + preflight, not frame count; a single-frame GIF
follows the same clip path, which is the brief's GIF exception, not a static-image picker.)

**Editor capabilities for that special media:** `SongVideoCropActivity.kt:29-102` opens the
full-screen Compose `SongVideoCropScreen` for the stored clip, previewing the clip at the target
display-mode aspect (`InCover` cover bounds or `FullscreenBackground` player bounds, passed at
`SongVideoActions.kt:104-121,223-254`). `SongVideoCropScreen.kt:63-172` provides pinch zoom
1x..4x (`SongVideoTransform.kt:31-32`), clamped pan, double-tap reset, reset/Done/Cancel;
`:81-83` stores scale/offsets in `rememberSaveable`; `:255-293` exposes preview state description,
live region and custom actions; `:368-441,446-470` provides 48 dp zoom/pan buttons with content
descriptions. Done persists only per-song/per-mode transform
(`SongVideoStore.setTransform`, `SongVideoCropActivity.kt:104-129`) with pending-save restoration
across recreation (`:59-80,132-140`); Cancel discards. Rotate-90°/aspect presets are absent
because the media is an animated clip whose crop frame is fixed by its display target, which is
justified separate clip semantics rather than a still-image crop.

**Verdict: PASS.** The bypassed path is video/animated-GIF clip semantics with its own full-screen
transform editor, accessible controls and restorable state; it does not accept static-image input,
so it does not miss the shared static-image crop pipeline. Minor UX note only (not a compliance
defect): the `ImageAndVideo` picker can let a user choose a still image, which is then safely
rejected with the unsupported toast.

## Overall result

- Path 1 (`ImageEditorScreen.kt` edit-card gallery/background import): **FAIL** (static image
  bypasses shared full-screen crop editor).
- Path 2 (`SongVideoPickerActivity.kt` video/GIF clip picker): **PASS** (justified special-media
  clip semantics; static images rejected before any mutation).
- Overall preflight: **FAIL** pending a fixer routing Path 1 through the shared crop editor.
