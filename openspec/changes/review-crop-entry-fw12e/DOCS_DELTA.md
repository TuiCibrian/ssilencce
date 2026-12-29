# review-crop-entry-fw12e DOCS_DELTA

Read-only review; no maintained docs were edited.

## docs/CODE_MAP.md

No change from this review. If a fixer routes the `ImageEditorScreen` gallery background picker
through the shared crop editor, update the existing `ui/screen/edits/ImageEditorScreen.kt` entry
to note that Background -> Gallery choose/replace picks go through `ImageCropPresets.EditBackground`
(shared crop editor; 1600 px / JPEG 92 consumer limits) before `ImageEditStore.importGalleryImage`.
No new source files exist for this review.

## docs/FEATURES.md

No change from this review. After the fixer lands the Path 1 routing, extend the shared image
crop/adjust editor bullet to include the edit-card gallery/background picker (edit/share card
editor) among routed entry points.

## docs/MISSING_FEATURES.md

No change.

## docs/agents/domain.md

No change (no new ADR; ADR count unchanged).

## AGENTS.md

No change from this review. After the fixer lands the Path 1 routing, update the `imagecrop/`
Repository Code Map bullet's used-by list to include the edit-card gallery/background import in
`ImageEditorScreen.kt`.

## docs/architecture/ADR-*.md

No new ADR.

## Decisions

- **Path 1 FAIL**: `ImageEditorScreen`'s gallery background picker is a static-image entry point
  (`PickVisualMedia.ImageOnly`) and must use the shared crop pipeline; the crop worker's
  documentation exception is not sufficient. Suggested preset: `maxDimension = 1600` (existing
  `ImageEditStore.MAX_IMAGE_SIZE`), `maxBytes = null`, JPEG 92, default aspect `Free` to preserve
  the whole-image framing (or `Square` if the team classifies the card background as a cover).
- **Path 2 PASS**: `SongVideoPickerActivity` accepts only mp4/webm/GIF clip media (static images
  rejected as `Unsupported` before any store mutation) and has its own accessible, state-restorable
  clip transform editor; justified special-media semantics, no fix needed.
- **Worker/model confirmation**: report/progress confirm DeepSeek V4.1 Flash
  (`opencode-go/deepseek-v4.1-flash`), effort MAX (template/default MAX), model kept.
- No blocked items.
