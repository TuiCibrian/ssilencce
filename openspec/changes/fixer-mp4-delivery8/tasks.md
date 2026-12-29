# Tasks

- [x] Reproduce the failure from the public QA receipt: completed MP4 deleted, no gallery file/row,
      no chooser, PNG/GIF unaffected.
- [x] Read the captured MP4 boxes: `avc1`/`tkhd` 1920x1080 + 90 degree display matrix; confirm
      `MediaMetadataRetriever` reports coded dimensions plus `METADATA_KEY_VIDEO_ROTATION`.
- [x] Make `EditVideoMetadata` carry the container rotation and log it with the export summary.
- [x] Accept the requested size in either coded orientation in `validateMetadata`; keep exact
      codec/duration/audio validation and the song-video path unchanged.
- [x] Verify the MediaStore `IS_PENDING` publish in `saveToGalleryQ`; keep the existing rollback.
- [x] Apply the two authorized `docs/CODE_MAP.md` responsibility wording updates (only those).
- [x] Preserve Gate4 repairs: image-duration MP4 export, classic asynchronous Create edit menu and
      visible-video -> editor aux-player release.
- [x] Compile gate: `:app:compileGithubDebugKotlin` via `.orchestra/build-gate.ps1` - PASS,
      `BUILD SUCCESSFUL`, exit=0.
- [x] Lint gate: `:app:lintGithubDebug` via `.orchestra/build-gate.ps1` - PASS,
      `BUILD SUCCESSFUL in 4m 46s`, exit=0.
- [x] Focused diff self-review against the Gate4 seed tree: only `EditMediaExporter.kt`,
      `EditExportFiles.kt` and the two authorized `docs/CODE_MAP.md` lines.
- [ ] Runtime retest by QA: gallery video row/file, chooser read, audio and no-audio MP4.

