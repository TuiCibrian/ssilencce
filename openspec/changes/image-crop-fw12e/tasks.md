# image-crop-fw12e tasks

- [x] Add shared `ImageCropModels`/`ImageCropContract`/Compose launcher helper (`ImageCropSpec`, aspect presets, consumer presets)
- [x] Add `ImageCropProcessor` (bounded sampled decode, full EXIF orientation, crop/encode off main, JPEG size cap)
- [x] Add full-screen `ImageCropActivity` + `ImageCropScreen` (pinch zoom/pan, rotate, aspect presets, reset, Done/Cancel, 48 dp accessible controls, saveable state, circular avatar preview)
- [x] Register `ImageCropActivity` in `AndroidManifest.xml` and add English strings in `values/strings.xml`
- [x] Route profile avatar: `ProfileEditSheet`, `SetupWizardScreen`
- [x] Route playlist covers: `CreatePlaylistDialog`, `EditPlaylistDialog`
- [x] Route custom artist image: `AbsMainActivityFragment` (detail/menus/CAB), `ArtistTagEditorActivity`
- [x] Route tag editor covers: `AbsTagEditorActivity`, `BatchTagEditorActivity`
- [x] Route downloads covers: `DownloadsReviewEdit`, `DownloadsYouTubeForm`
- [x] Route lock-screen wallpaper picker
- [x] Compile all three flavors via shared build-gate, format touched Kotlin, `gradlew --stop`, focused self-review
- [x] Write DOCS_DELTA.md, QA_REPORT.md, STATUS
