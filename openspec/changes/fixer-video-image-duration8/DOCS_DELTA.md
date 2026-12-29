# DOCS_DELTA

No documentation updates required. This restores the already documented MP4 export behavior
(ADR-080, `docs/FEATURES.md` section 7, `docs/CODE_MAP.md` edits entries) by supplying the
Media3 1.10.1 image duration; it does not add a user-facing feature, setting or architectural
decision.

## Decisions

- Set the duration twice by design: `MediaItem.imageDurationMs` selects `ImageAssetLoader`, and
  `EditedMediaItem.durationUs` is the duration `ImageAssetLoader` uses to emit frames. Both are
  set to the same clamped export duration.
