# Tasks — review-fw12f

- [x] Read `.orchestra/BRIEF.md`, `AGENT_PROTOCOL.md` and `FW12F_REVIEW_CONTEXT.md`; baseline
      delta `71e96c681b9aaf018f0b67edbae105a8e56e43c2` identified (38 files).
- [x] Review crop delta (`ImageCropActivity.kt`, `ImageCropProcessing.kt`): URI data/ClipData/
      flag grant, data-first read, ImageDecoder API 28+ software/sampled decode, BitmapFactory
      API 26-27 fallback and bounds-null fix, EXIF once per path, bounded/off-main/exceptions/
      invalid-image errors; verify avatar/playlist create+edit/artist picker logcat evidence.
- [x] Review NP delta (Aurora + legacy auto-hide, `VideoOverlayLyrics` rewrite, inline and
      fullscreen video lyrics surfaces, host blur/scrim, top controls, strings): 4 s timer and
      interaction reset, overlay/seek/navigation/TalkBack holds, consumed reveal tap, 200 ms vs
      scale-0, light gradients/no global scrim, typography/karaoke/navigation/vignette/blur,
      Back/close/pill/seek, non-video/InCover unchanged, lifecycle/observers/no polling.
- [x] Verify full five-task gate receipt/log, all three flavor assemblies, six screenshot hashes,
      raw/logical baseline restoration hashes, and absence of permissions/deps/schema/version
      changes.
- [x] Write `REVIEW.md` (VERDICT, HIGH_COUNT, exact locations/repro/minimum fix), `QA_REPORT.md`,
      `DOCS_DELTA.md`, `STATUS`.
