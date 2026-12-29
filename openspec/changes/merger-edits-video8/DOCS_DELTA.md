# DOCS_DELTA - merger-edits-video8

This merge applies `orchestra/patches/edits-video.patch` on top of checkpoint
`132d10adae6fa6e653cc6e30672bbde1b4d1761a` (11 run-8 features + fixes, compile
and lint green). No production docs are edited here.

## Docs consequence

- The `edits-video` `DOCS_DELTA.md` applies as written, after the `edits-image`,
  `song-video` and `recap` deltas: FEATURES section 7 gains the Image/MP4/GIF
  export bullet; CODE_MAP gains `core/model/edits/EditExport.kt`,
  `data/local/edits/EditMediaExporter.kt`, `data/local/edits/GifEncoder.kt`,
  `data/local/edits/EditExportFiles.kt` and
  `ui/component/compose/sharecard/EditFrameRenderer.kt`; the existing
  `ImageEditCard.kt`, `ImageEditorViewModel.kt`, `ImageEditorScreen.kt`,
  `ImageEditorDialogFragment.kt`, `MainModule.kt`, `gradle/libs.versions.toml`
  and `app/build.gradle.kts` entries are updated.
- Note for the CODE_MAP `EditExport.kt` entry: `animationFrameAt` treats
  `EditTemplate.Recap` as a still template (`EditAnimationFrame()`), so a recap
  draft can be exported as MP4/GIF without losing its recap-page rendering.
- ADR-082 (Media3 Transformer + in-repo GIF encoder) remains owned by the
  `edits-video` delta. `docs/agents/domain.md` becomes 82 ADRs after the other
  run-8 ADRs are applied. No `docs/MISSING_FEATURES.md` change.

## Merge decisions

- **Both API generations preserved in the editor.** The merged
  `ImageEditorViewModel` keeps the recap `initialEdit` prefill, `recapCovers`,
  recap cover loading and `toCardSpec` recap fields, and adds the video/GIF
  state, `EditMediaExporter`, song-video probing, export progress, cancellation
  and temp-file delivery.
- **Parameterised DI kept.** `MainModule.kt` keeps the recap
  `parameters.get()`/`getOrNull()` factory reading `song`, lyric lines, selected
  lines and optional `initialEdit`, and adds `mediaExporter = get()` plus the
  `EditMediaExporter` single.
- **Recap exports stay static.** `ImageEditCardSpec` keeps `recapPage` and
  `recapCovers` alongside the new animation fields; `EditTemplate.Recap` is in
  the no-animation branch, so the Recap template renders the same page for the
  PNG, MP4 still-frame and GIF paths.
- **Existing behavior is the default.** `EditExportFormat.Image` is selected
  until the user picks Video/GIF; draft persistence, the editor-visibility glue,
  the `Image` gallery/share flow and all unrelated checkpoint behavior are
  unchanged.
- **No future share-edits work.** Instagram Stories and the share-edits export
  sheet remain out of scope; only the editor's generic image/MP4/GIF output is
  integrated.

## Verification

- `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1`
  -> BUILD SUCCESSFUL after conflict resolution (github debug Kotlin compile).
- Net diff against the saved checkpoint: the 17-file `edits-video` contribution
  plus this merger delta; no unrelated production files changed.
