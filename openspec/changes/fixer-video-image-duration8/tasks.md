# Tasks

- [x] Confirm Media3 1.10.1 image-input contract in the cached AAR: image loader requires
  `MediaItem.imageDurationMs`; frame generation uses `EditedMediaItem.durationUs`.
- [x] Add `setImageDurationMs(durationMs)` to the PNG `MediaItem` in `EditMediaExporter`.
- [x] Keep the existing `EditedMediaItem.setDurationUs`/frame-rate and all export behavior.
- [x] Compile gate: `:app:compileGithubDebugKotlin` via `.orchestra/build-gate.ps1`.
- [x] Lint gate: `:app:lintGithubDebug` via `.orchestra/build-gate.ps1`.
- [x] Focused diff self-review against `.orchestra/PATCH_BASE`.
