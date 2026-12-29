# DOCS_DELTA

No documentation updates required. This is an annotation-only lint fix with no user-facing
behavior, API or architectural impact; production docs stay unchanged.

## Decisions

- Opt-in scope: class-level non-propagating `@OptIn(UnstableApi::class)` on `EditMediaExporter`
  because all unstable Media3 usage is internal and the public API exposes only app-owned types.
  The single top-level `FLIP_VERTICALLY_MATRIX` initializer is placed behind a private helper with
  the same `@OptIn`, so the opt-in does not propagate to `ImageEditorViewModel` or `MainModule`.
