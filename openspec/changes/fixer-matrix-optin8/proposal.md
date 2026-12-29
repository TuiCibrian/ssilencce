# Fixer: matrix gate 1 Media3 opt-in errors

## Why

The matrix gate reports five `UnsafeOptInUsageError` findings
(`androidx.media3.common.util.UnstableApi`):

- `EditMediaExporter.kt:891` (`GlUtil.create4x4IdentityMatrix` in a top-level property initializer)
- `ImageEditorViewModel.kt:140` (`EditMediaExporter` constructor field)
- `ImageEditorViewModel.kt:689` and `:756` (`EditMediaExporter.exportVideo`/`exportGif`)
- `MainModule.kt:359` (`EditMediaExporter` construction)

`EditMediaExporter` is a public class annotated with the propagating `@UnstableApi` marker, so the
opt-in requirement leaks to every caller even though its public API only uses app-owned types.

## What Changes

- Replace the propagating `@UnstableApi` on `EditMediaExporter` with the non-propagating
  `@OptIn(UnstableApi::class)` from `androidx.annotation`.
- Move the top-level `FLIP_VERTICALLY_MATRIX` initializer behind a private helper annotated with
  `@OptIn(UnstableApi::class)`, since that property sits outside the class scope.

No behavior, layout, resource, dependency, schema, version or documentation changes.
