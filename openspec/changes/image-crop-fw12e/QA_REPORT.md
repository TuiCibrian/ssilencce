# image-crop-fw12e QA report

Off-device verification only. `.orchestra/DEVICE_LEASE.md` is `NOT GRANTED` for this worker; no
emulator/adb/device was started, attached or operated. Final UI/gesture/screenshot checks are
pending the QA lease / final QA worker and are NOT claimed as executed.

## Verification executed

- Formatted every touched Kotlin file with `scripts/ktlint.ps1 format` (exit 0; fresh
  finish-only pass confirmed `ktlint check` and `ktlint format` both exit 0 with 0 files changed).
- Shared build gate:
  `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1 -Tasks ':app:compileGithubDebugKotlin',':app:compileFdroidDebugKotlin',':app:compilePlaystoreDebugKotlin'`
  -> `BUILD SUCCESSFUL`, `[build-gate] exit=0` (github, fdroid and playstore compiled; final
  incremental run 37 s). Earlier attempts hit a Kotlin compiler `OutOfMemoryError` on the existing
  `getFolderChildren`/IR lowering while other worktrees' Gradle daemons held memory; after
  `gradlew --stop` the full three-flavor gate passed. No compile errors remain.
- Fresh finish-only verification against current source: kit log
  `ssilencce-orchestra/logs/image-crop-fw12e.log` (mtime 13:17:02) contains executed
  `:app:compilePlaystoreDebugKotlin`, `:app:compileFdroidDebugKotlin`,
  `:app:compileGithubDebugKotlin` and `BUILD SUCCESSFUL in 37s`, with no `e:`/`FAILED` lines; it is
  newer than the latest touched source file (mtime 13:15:49), so no missing compile was needed.
- `./gradlew --stop` run after the gate (fresh pass stopped 2 daemons).
- Focused self-review of `git diff` vs the staged tree baseline (`.orchestra/PATCH_BASE`) and the
  new `ui/screen/imagecrop/` files: mandatory safety/cancel/output checks pass (non-exported
  full-screen activity, URI only via internal result, bounded sampled EXIF-aware decode off main
  thread, single crop/encode off main thread to consumer presets with avatar 512 px / < 300 KiB,
  Cancel returns `RESULT_CANCELED` and every caller keeps the previous image, stores reused
  unchanged). No unrelated edits, no debug code, no store rewrites, no version/test/docs edits.

## Image entry points found (grep PickVisualMedia / GetContent / OpenDocument image pickers)

| Entry point | Picker | Decision / preset |
| --- | --- | --- |
| `ui/screen/profile/ProfileEditSheet.kt` | PickVisualMedia | Routed -> `ImageCropPresets.Avatar`: 1:1 default, circular preview, square output 512 px JPEG < 300 KiB |
| `ui/screen/setup/SetupWizardScreen.kt` (profile step) | PickVisualMedia | Routed -> `ImageCropPresets.Avatar` |
| `ui/dialogs/playlists/CreatePlaylistDialog.kt` | PickVisualMedia | Routed -> `ImageCropPresets.PlaylistCover`: 1:1 default, 1024 px |
| `ui/dialogs/playlists/EditPlaylistDialog.kt` | PickVisualMedia | Routed -> `ImageCropPresets.PlaylistCover` |
| `ui/component/base/AbsMainActivityFragment.kt` (custom artist image: artist detail, item menus, CAB) | PickVisualMedia + GetContent fallback | Routed -> `ImageCropPresets.ArtistImage`: 1:1 default, 2048 px |
| `ui/screen/tageditor/ArtistTagEditorActivity.kt` (artist image action in tag editor) | inherits `AbsTagEditorActivity` picker | Routed with `ImageCropPresets.ArtistImage` override |
| `ui/component/base/AbsTagEditorActivity.kt` (single song/album tag editor local cover) | PickVisualMedia | Routed -> `ImageCropPresets.TagCover`: 1:1 default, 1200 px |
| `ui/screen/tageditor/BatchTagEditorActivity.kt` (batch multi-select / album / artist tag editor cover) | PickVisualMedia | Routed -> `ImageCropPresets.TagCover` |
| `ui/screen/download/DownloadsReviewEdit.kt` (Downloads Review & edit cover) | GetContent (kept legacy picker) | Routed -> `ImageCropPresets.DownloadCover`: 1:1 default, 1024 px |
| `ui/screen/download/DownloadsYouTubeForm.kt` (YouTube metadata form cover) | GetContent (kept legacy picker) | Routed -> `ImageCropPresets.DownloadCover` |
| `ui/screen/settings/LockScreenPreferencesFragment.kt` (lock-screen custom wallpaper) | OpenDocument `image/*` | Routed -> `ImageCropPresets.LockScreenWallpaper`: Free default, 2048 px; cropped JPEG persisted to `files/lock_screen/wallpaper.jpg`, preference stores its file URI |
| `ui/screen/edits/ImageEditorScreen.kt` (gallery/background import for card edits) | PickVisualMedia | Intentionally NOT routed: this is source material for the existing image-card editor, not an avatar/cover assignment |
| `ui/screen/player/video/SongVideoPickerActivity.kt` (song video clip import) | PickVisualMedia ImageAndVideo | Intentionally NOT routed: clip picker for videos/GIFs with its own `SongVideoCropActivity` transform editor |
| Tag editor online image actions (Deezer/MusicBrainz URL download, web search) | none (URL) | Unchanged; not local image-picker entry points |

## Behavior summary

- New full-screen Compose `ImageCropActivity` (`Theme.Ssilencce.Dialog.Fullscreen`, not exported,
  excluded from recents) with `ImageCropScreen`, `ImageCropProcessor`, `ImageCropModels` and
  `ImageCropLaunchers` (Compose helper) under `com.ssilencce.ui.screen.imagecrop`.
- Editor: pinch zoom (1x..8x) + pan clamped to the crop frame, rotate 90°, aspect chips
  Free / 1:1 / 4:5 / 16:9, Reset, Done/Cancel, double-tap reset. Accessible 48 dp zoom in/out,
  pan left/right/up/down, rotate and reset buttons; preview semantics expose state description
  and custom actions for zoom/pan/rotate/reset; aspect chips have 48 dp minimum touch height.
- Draft transform (`zoom`, normalized `panX`/`panY`, `rotation`, aspect) and `saving` use
  `rememberSaveable`; source URI/spec live in intent extras. Rotation/process recreation reloads
  the bounded bitmap and resumes an in-flight export (idempotent retry).
- Processing off main thread: `decodeBounded` samples with `inSampleSize` so the longest side is
  bounded to `max(1024, maxDimension)` capped at 2048 px, applies all 8 EXIF orientations, and
  never decodes the full huge bitmap. `export` crops/rotates/scales in one Canvas matrix pass to
  the consumer's max dimension, encodes one JPEG at quality 92 (avatar cap retries lower quality /
  smaller fallback only when needed), writes to a bounded cache directory
  (`cacheDir/image_crops`, pruned > 24 h and to 64 newest files) and returns a `file://` URI.
- Cancel/back returns `RESULT_CANCELED`; callers keep their previous image. Cropped output is
  passed to the existing `UserProfileStore`, `CustomPlaylistImageManager`,
  `CustomArtistImageManager`, tag writers and downloads cover copy unchanged.
- Downloads Review & YouTube previews now prefer the copied internal cover path over the picked
  URI (temporary crop cache file / expiring content grant) while retaining the same flow.
- No Room schema change, no new preferences, no polling/wakelocks; strings only in
  `app/src/main/res/values/strings.xml` (English).

## Pending / limitations

- Device/UI verification (gesture feel, rotation/process-death restore, real photo picker flows,
  output sizes/byte caps on device) awaits the QA lease; not executed here.
- `Free` aspect is defined as the current oriented source aspect (whole image proportions, with
  zoom/pan to sub-crop) rather than draggable free-form crop handles; recorded in Decisions.
- Lock-screen custom wallpaper is stored in internal files and, like the previous custom URI,
  is not part of app backup.
