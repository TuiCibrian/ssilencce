# image-crop-fw12e — shared full-screen image crop/adjust editor

## Why

Every image entry point (profile avatar and setup wizard, playlist covers, custom artist
image, single and batch tag editor covers, downloads review/YouTube covers, lock-screen
wallpaper) passed the raw picked URI straight to its consumer. Users could not zoom, pan,
rotate, or crop before saving, and each consumer had to guess the crop and size.

## What Changes

- New full-screen Compose `ImageCropActivity` + `ImageCropScreen` under
  `com.ssilencce.ui.screen.imagecrop` with a shared `ImageCropContract`/launcher helpers:
  pinch zoom + pan, rotate 90°, aspect presets Free / 1:1 / 4:5 / 16:9, reset, Done/Cancel,
  48 dp accessible zoom/pan/rotate/reset buttons and preview custom actions, saveable state
  across rotation/process recreation, circular preview for avatars, and off-main bounded
  sampling decode (EXIF orientation applied) with a single crop/encode to the consumer's
  existing max size (avatar 512 px JPEG < 300 KiB; covers at 1024/1200/2048/1024).
- Every existing image picker routes through the editor before reaching the existing store:
  `ProfileEditSheet`, `SetupWizardScreen`, `CreatePlaylistDialog`, `EditPlaylistDialog`,
  `AbsMainActivityFragment` (custom artist image detail/menus/CAB), `AbsTagEditorActivity`
  (song/album tag editor; `ArtistTagEditorActivity` uses the artist spec),
  `BatchTagEditorActivity` (multi-select/album/artist batch), `DownloadsReviewEdit`,
  `DownloadsYouTubeForm`, and `LockScreenPreferencesFragment` wallpaper.
- Existing stores (`UserProfileStore`, `CustomPlaylistImageManager`,
  `CustomArtistImageManager`, tag writers) are reused unchanged; they receive the cropped
  image URI. Cancel keeps the previous image.
- New English strings in `values/strings.xml`; manifest registers the full-screen activity.
