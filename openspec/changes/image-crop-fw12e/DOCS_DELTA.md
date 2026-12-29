# image-crop-fw12e DOCS_DELTA

## docs/CODE_MAP.md

Add new per-file entries:

- `ui/screen/imagecrop/ImageCropActivity.kt` — Full-screen Compose host for the shared image
  crop/adjust editor (`Theme.Ssilencce.Dialog.Fullscreen`, not exported, excluded from recents);
  reads source URI/spec extras, returns the cropped JPEG cache-file URI on Done or
  `RESULT_CANCELED` on Cancel/back; shows load/save errors via Toast.
- `ui/screen/imagecrop/ImageCropScreen.kt` — Shared editor UI: pinch zoom/pan, rotate 90°,
  aspect chips Free/1:1/4:5/16:9, reset, Done/Cancel, 48 dp zoom/pan/rotate/reset buttons and
  preview accessibility custom actions/state description; circular avatar preview; saveable
  transform/saving state restored across rotation/process recreation with export retry.
- `ui/screen/imagecrop/ImageCropProcessing.kt` — `ImageCropGeometry` normalized pan bounds and
  `ImageCropProcessor` blocking decode/export helpers: bounded sampled decode with full EXIF
  orientation, single matrix crop/rotate/scale to the consumer's max dimension, JPEG quality cap
  fallback (avatar < 300 KiB), bounded `cacheDir/image_crops` pruning.
- `ui/screen/imagecrop/ImageCropModels.kt` — `ImageCropAspect`, `ImageCropSpec`,
  `ImageCropPresets` (Avatar 1:1/512/<300 KiB/circular preview, PlaylistCover 1:1/1024,
  ArtistImage 1:1/2048, TagCover 1:1/1200, DownloadCover 1:1/1024, LockScreenWallpaper
  Free/2048), `ImageCropRequest` and `ImageCropContract`.
- `ui/screen/imagecrop/ImageCropLaunchers.kt` — `rememberImageCropPickerLauncher` Compose helper
  chaining PickVisualMedia (or legacy GetContent) into `ImageCropActivity`.

Update existing entries:

- `ui/screen/profile/ProfileEditSheet.kt`, `ui/screen/setup/SetupWizardScreen.kt` — avatar
  picks route through the shared crop editor with the Avatar preset.
- `ui/dialogs/playlists/CreatePlaylistDialog.kt`, `EditPlaylistDialog.kt` — custom playlist
  cover picks route through the shared crop editor (PlaylistCover preset).
- `ui/component/base/AbsMainActivityFragment.kt`, `ui/screen/tageditor/ArtistTagEditorActivity.kt`
  — custom artist image picks (detail/menus/CAB and artist tag editor) route through the shared
  crop editor (ArtistImage preset) before `CustomArtistImageManager`.
- `ui/component/base/AbsTagEditorActivity.kt`, `ui/screen/tageditor/BatchTagEditorActivity.kt` —
  local cover picks route through the shared crop editor (TagCover preset) before tag writers.
- `ui/screen/download/DownloadsReviewEdit.kt`, `DownloadsYouTubeForm.kt` — cover picks route
  through the shared crop editor (DownloadCover preset); preview prefers the copied local cover
  path over the picked URI.
- `ui/screen/settings/LockScreenPreferencesFragment.kt` — custom wallpaper picks route through
  the shared crop editor (LockScreenWallpaper Free preset) and persist the cropped JPEG to
  `files/lock_screen/wallpaper.jpg` (file URI in preferences).
- `app/src/main/AndroidManifest.xml` — registers non-exported full-screen `ImageCropActivity`.

## docs/FEATURES.md

Add under the relevant image/profile/tag-editor/downloads/lock-screen sections:

- **Shared image crop/adjust editor**: every user image picker (profile avatar and setup wizard
  avatar, custom playlist cover, custom artist image from artist detail/menus/CAB and the artist
  tag editor, single and batch/album/artist tag editor covers, Downloads Review & edit and
  YouTube-form covers, lock-screen wallpaper) opens a full-screen editor with pinch zoom + pan,
  rotate 90°, Free / 1:1 / 4:5 / 16:9 aspect presets (1:1 default for avatar/playlist/artist/
  covers; Free default for wallpaper), reset, Done/Cancel, accessible 48 dp zoom/pan/rotate/reset
  controls and preview custom actions, circular avatar preview, saved state across rotation and
  process recreation, EXIF-aware bounded-sampling decode off the main thread, and a single
  crop/encode to each consumer's existing size (avatar 512 px JPEG under 300 KiB; covers at
  1024/1200/2048/1024). Cancel keeps the previous image; stores are reused unchanged.

## docs/MISSING_FEATURES.md

No change (no listed missing feature is fully or partially resolved by this change; no bullets to
remove/reword).

## docs/agents/domain.md

No change (no new ADR; ADR count unchanged).

## AGENTS.md

Add in the Repository Code Map under `ui/screen/` (or the compose UI section):

- `imagecrop/` — shared full-screen Compose image crop/adjust editor (`ImageCropActivity`,
  `ImageCropScreen`, `ImageCropProcessing`, `ImageCropModels`, `ImageCropLaunchers`): bounded
  sampled EXIF-aware decode, single crop/encode to consumer sizes (Avatar 1:1/512/<300 KiB
  circular preview, PlaylistCover 1:1/1024, ArtistImage 1:1/2048, TagCover 1:1/1200,
  DownloadCover 1:1/1024, LockScreenWallpaper Free/2048), saveable draft state, accessible
  zoom/pan/rotate/reset controls; used by profile edit + setup wizard avatar, playlist create/
  edit covers, artist image (detail/menus/CAB + artist tag editor), single/batch tag editor
  covers, downloads review/YouTube covers and lock-screen wallpaper (persisted to
  `files/lock_screen/wallpaper.jpg`).

## docs/architecture/ADR-*.md

No new ADR. The shared full-screen Compose activity + `ActivityResultContract` helper and the
existing-store reuse follow established UI/navigation patterns (Compose first, ActivityResult
launchers, no new storage for avatar/covers); decisions are recorded below.

## Decisions

- **Free aspect**: ambiguous between "draggable free-form crop box" and "unconstrained/original
  aspect". Chosen: `Free` keeps the current oriented source aspect ratio as the crop frame
  (whole image proportions at zoom 1x; zoom/pan allow sub-cropping), preserving current behavior
  for the wallpaper entry point while avoiding a gesture-only crop-handle UI.
- **Circular avatar preview**: the avatar preset masks the crop frame as a circle while the
  exported JPEG stays square (the existing `UserProfileStore` expects a square avatar).
- **Lock-screen wallpaper persistence**: the cropped output replaces the raw picked URI with a
  private `files/lock_screen/wallpaper.jpg` file URI so the temporary crop cache file is never
  referenced after cleanup; cancel keeps the previous wallpaper.
- **Downloads preview source order**: `coverLocalPath` / `ytLocalCoverPath` now take precedence
  over the picked URI in the preview models so a pruned crop-cache file or expired content grant
  cannot break the preview after the internal copy exists.
- **Reuse existing stores**: `UserProfileStore`, `CustomPlaylistImageManager`,
  `CustomArtistImageManager` and tag writers remain unchanged and receive the cropped file URI.
- **Entry points not routed**: `ImageEditorScreen` (source import for the existing image-card
  editor) and `SongVideoPickerActivity` (video/GIF clip picker with its own crop/transform
  editor) are not avatar/cover assignment pickers.
- **Max dimensions**: Avatar 512 (cap 300 KiB), PlaylistCover 1024 (`PLAYLIST_COVER_SIZE`),
  ArtistImage 2048 (existing Coil size), TagCover 1200 (existing batch max cover dimension),
  DownloadCover 1024 (existing max cover dimension), LockScreenWallpaper 2048.
