# review-crop-entry-fw12e — bounded two-picker requirement preflight

Worker/model: DeepSeek V4.1 Flash (`opencode-go/deepseek-v4.1-flash`), effort MAX.

## Why

The user's image-crop-fw12e decision requires the shared full-screen Compose crop/adjust editor
everywhere the user can add an image, including any other image entry point found by grepping
image pickers. The crop source worker bypassed `ImageEditorScreen`'s edit-card gallery/background
import and `SongVideoPickerActivity`'s video/GIF picker, claiming dedicated editors. This
read-only preflight checks those two paths against the actual inherited source before the final
wave review.

## What Changes

- No source, build, device, test/config, history or maintained-doc changes.
- Adds only this change's `proposal.md`, `tasks.md`, `REVIEW.md`, `DOCS_DELTA.md` and `STATUS`.
- Finding: `ImageEditorScreen` gallery/background import takes static images through
  `PickVisualMedia.ImageOnly` straight into `ImageEditStore` with no shared crop editor -> FAIL,
  with a minimal routing/fix/state/cancel/limits suggestion in `REVIEW.md`.
- Finding: `SongVideoPickerActivity` stores only mp4/webm/GIF clip media (static images rejected
  as unsupported before mutation) and has a dedicated accessible, state-restorable clip transform
  editor -> PASS as justified special-media semantics.
