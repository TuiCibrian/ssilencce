# DOCS_DELTA — edits-image (run 8 wave 3)

## docs/FEATURES.md — section 7 (Now Playing Screen), add after "Share Now Playing"

- **Image edits (Create edit)** — The Now Playing overflow ("Create edit", classic and Aurora) and the lyric-selection bar overflow open a full-screen Compose editor for the current song. Templates: **Card** (cover footer + centred lyric block), **Karaoke** (highlighted first line with a palette progress bar), **Cover loop** (circular cover with a segmented ring and centre label) and **Minimal** (thin frame, centred lyrics, divider). The live preview is the export canvas: Format switches between 9:16 (1080×1920), 4:5 (1080×1350) and 1:1 (1080×1080). Text controls: song title and artist visibility, caption, small/medium/large size and start/center/end alignment. Lines picks up to six lyric lines. Background: cover blur, palette colour, solid, or a gallery image copied into the app files. Audio stores a start/end range in the draft for the future video export. Export renders the PNG at 1080 px wide through `ShareCardRenderer`, saves it to `Pictures/ssilencce` through MediaStore (API 29+) or shares it through the existing FileProvider cache. The last ten drafts are JSON in `files/edits/recent.json` with their cover/gallery images in `files/edits/images/`; the editor's history panel reopens or deletes them, and a reopened draft keeps the same cover, palette, gallery image, lines, text settings and audio range. No Room schema change and no new dependency.

## docs/CODE_MAP.md — add under the relevant sections

- `core/model/edits/ImageEdit.kt` — Serializable image-edit model.
  - **Purpose:** Single draft model shared by the image editor and the future video editor.
  - **Responsibilities:** `ImageEdit` fields (song id/title/artist/duration, template, format, background, cover/gallery file names, palette, text options, lines, audio range, updatedAt) and `MAX_LINES = 6`; enums `EditTemplate`, `EditFormat` (1080×1920/1350/1080), `EditBackground`, `EditTextSize`, `EditTextAlignment`.
  - **Inputs:** Values built by `ImageEditorViewModel`; deserialized from `files/edits/recent.json`.
  - **Outputs:** Draft state and JSON.
  - **Dependencies:** kotlinx.serialization.
  - **Consumed by:** `ImageEditorViewModel`, `ImageEditStore`, `ImageEditCard`, `ImageEditorScreen`.
  - **Related files:** `data/local/edits/ImageEditStore.kt`, `ui/component/compose/sharecard/ImageEditCard.kt`.
  - **Notes:** Image files are referenced by name only, so a draft reopens after the source artwork/document is gone.

- `data/local/edits/ImageEditStore.kt` — Draft JSON and image files.
  - **Purpose:** Persists the last ten edits and the bitmaps they reference.
  - **Responsibilities:** `loadRecent`, `saveRecent`, `deleteRecent`, `saveCover` (512 px JPEG), `importGalleryImage` (bounded to 1600 px), `loadBitmap`; atomic `recent.json` writes, stale-image pruning.
  - **Inputs:** `Context`, `ImageEdit`, cover `Bitmap`, picked `Uri`.
  - **Outputs:** `List<ImageEdit>`, stored file names, decoded bitmaps.
  - **Dependencies:** kotlinx.serialization, Android bitmap/ImageDecoder.
  - **Consumed by:** `ImageEditorViewModel`.
  - **Related files:** `core/model/edits/ImageEdit.kt`.
  - **Notes:** Files live in `files/edits/recent.json` and `files/edits/images/`; all calls run on IO.

- `ui/component/compose/sharecard/ImageEditCard.kt` — Image-edit renderer.
  - **Purpose:** Draws every editor template at any canvas size with density 1.
  - **Responsibilities:** `ImageEditCardSpec`; `drawImageEditCard` with Card, Karaoke, Cover loop and Minimal layouts, four backgrounds, title/artist/caption/size/alignment and lyric auto-shrink.
  - **Inputs:** Preloaded cover, blurred cover, gallery image, palette, app mark/name.
  - **Outputs:** DrawScope output used by the preview and `ShareCardRenderer`.
  - **Dependencies:** Compose draw/text APIs; `core/model/edits`.
  - **Consumed by:** `ImageEditorScreen`, `ImageEditorViewModel.render`.
  - **Related files:** `sharecard/LyricShareCard.kt`, `sharecard/ShareCardRenderer.kt`.
  - **Notes:** The same code renders the scaled preview and the 1080 px PNG.

- `ui/screen/edits/ImageEditorViewModel.kt` — Editor state and export.
  - **Purpose:** Owns the draft, artwork/palette/gallery bitmaps, recent list and export.
  - **Responsibilities:** Draft load, all edit actions, line picking, audio range, gallery import, recent open/delete, non-cancellable close persistence, PNG render, gallery save/share events.
  - **Inputs:** `Context`, `ImageEditStore`, `Song`, all lyric lines, initial selected lines.
  - **Outputs:** `ImageEditorUiState`, `ImageEditorEvent` (`Close`, `Share(uri)`, `Message`).
  - **Dependencies:** `ArtworkStore`, `PaletteProcessor`, `ShareCardRenderer`, `ShareCardStore`, `ImageEditStore`.
  - **Consumed by:** `ImageEditorScreen`, `ImageEditorDialogFragment` (Koin `parametersOf(song, allLines, selectedLines)`).
  - **Related files:** `ui/screen/edits/ImageEditorScreen.kt`.
  - **Notes:** Rendering/file work is off the main thread; no polling.

- `ui/screen/edits/ImageEditorScreen.kt` — Full-screen Compose editor.
  - **Purpose:** Preview, template carousel, Text/Lines/Background/Audio/Format panels, Export and Recent panels.
  - **Responsibilities:** Live preview, template selection, tool panels, gallery picker, export actions, share intent, recent reopen/delete.
  - **Inputs:** `ImageEditorViewModel`, close callback.
  - **Outputs:** Compose UI.
  - **Dependencies:** `AuroraDesign`, `ImageEditCard`, `ShareCardStore`, Material3.
  - **Consumed by:** `ImageEditorDialogFragment`.
  - **Related files:** `ImageEditorViewModel.kt`, `ImageEditCard.kt`.
  - **Notes:** Uses `AuroraDesign.floatingCircleSize` for the top glass circles; strings are in `values/strings.xml`.

- `ui/screen/edits/ImageEditorDialogFragment.kt` — Full-screen host.
  - **Purpose:** Shows the editor over Now Playing or the lyrics selection.
  - **Responsibilities:** Song/lines args, Koin ViewModel, dark full-screen theme, back/pause persistence.
  - **Inputs:** `FragmentManager`, `Song`, all lines, selected lines.
  - **Outputs:** Dialog; dismiss after `ImageEditorEvent.Close`.
  - **Dependencies:** `ImageEditorScreen`, Koin.
  - **Consumed by:** `AbsPlayerFragment` (`R.id.action_create_edit`), `InlineLyrics` (selection bar overflow).
  - **Related files:** `menu_now_playing.xml`, `LyricsSelectionBar.kt`.
  - **Notes:** `onPause`/`onCancel` persist the draft non-cancellably.

- Updated entries: `MainModule.kt` registers `ImageEditStore` and the parameterised `ImageEditorViewModel`; `AbsPlayerFragment.kt` handles `action_create_edit` and hides it without a song; `LyricsSelectionBar.kt` adds `onCreateEdit` and moves Copy/Share into an overflow; `InlineLyrics.kt` opens the editor with the selected lines; `AuroraPlayerScreen.kt` lists Create edit; `menu_now_playing.xml` and `values/strings.xml` gain the new item/strings.

## docs/MISSING_FEATURES.md

- No change; image edits were not listed as a missing feature.

## docs/agents/domain.md

- No ADR count change.

## ADR

- No new ADR required: this is a feature layer over the existing `ShareCardRenderer`, FileProvider cache and MediaStore save path, with drafts as JSON under `files/edits/` (no Room schema, no new dependency, no playback/navigation change).

## Decisions

- The lyric-selection bar keeps "Share as card" as a direct icon and moves Copy/Share into a new overflow together with "Create edit", so the top bar does not overflow.
- Now Playing preselects the first six lyric lines; the lyric-selection entry preselects the user's selected lines.
- The editor always uses the Aurora dark/glass palette (even with a light app theme) so the preview and export share the monochrome design.
- Drafts persist on close/pause/export, not on every keystroke; the final write is non-cancellable so a back gesture cannot drop it.
- Covers are stored at 512 px and gallery images at up to 1600 px (JPEG); `ImageEdit` stores file names so a draft reopens identically.

## Shared API for dependent workers

- `com.ssilencce.core.model.edits.ImageEdit` (`@Serializable`): `id, songId, title, artist, durationMs, template, format, background, backgroundImage, coverImage, paletteColor, showTitle, showArtist, caption, textSize, textAlignment, lines, audioStartMs, audioEndMs, updatedAt`; `MAX_LINES = 6`. Enums: `EditTemplate { Card, Karaoke, CoverLoop, Minimal }`, `EditFormat { Story(1080×1920), Portrait(1080×1350), Square(1080×1080) }`, `EditBackground { CoverBlur, Palette, Solid, Gallery }`, `EditTextSize`, `EditTextAlignment`.
- `com.ssilencce.data.local.edits.ImageEditStore(context)`: `suspend loadRecent(): List<ImageEdit>`, `suspend saveRecent(edit): List<ImageEdit>`, `suspend deleteRecent(id): List<ImageEdit>`, `suspend saveCover(editId, bitmap): String?`, `suspend importGalleryImage(editId, uri): String?`, `suspend loadBitmap(name): Bitmap?`. Files: `files/edits/recent.json`, `files/edits/images/<id>_cover.jpg`, `<id>_gallery.jpg`.
- `com.ssilencce.ui.component.compose.sharecard.ImageEditCardSpec` + `DrawScope.drawImageEditCard(spec, textMeasurer)` (density 1; same code as `ShareCardRenderer.render(context, width, height)`).
- `com.ssilencce.ui.screen.edits.ImageEditorViewModel(context, store, song, allLyricLines, initialSelectedLines)` — Koin `viewModel` with `parametersOf(song, allLines, selectedLines)`; state `ImageEditorUiState(edit, availableLines, cover, blurredCover, gallery, appMark, recent, loading, exporting, importing, dirty, revision)`; events `ImageEditorEvent { Close, Share(uri), Message(res) }`; actions `setTemplate/Format/Background/ShowTitle/ShowArtist/Caption/TextSize/TextAlignment`, `toggleLine`, `clearLines`, `setAudioRange`, `importGalleryImage`, `openRecent`, `deleteRecent`, `exportToGallery`, `shareEdit`, `requestClose`, `persistDraft`.
- `com.ssilencce.ui.screen.edits.ImageEditorDialogFragment.show(fragmentManager, song, allLines, selectedLines)`; `ImageEditorScreen(viewModel, onClose)`.
- Entry points: `R.id.action_create_edit` in `menu_now_playing.xml`, handled by `AbsPlayerFragment.onMenuItemClick` and listed by `AuroraPlayerScreen`; `LyricsSelectionBar.onCreateEdit`.
- `ShareCardRenderer`/`ShareCardStore` are reused unchanged (PNG cache `cache/share/`, gallery `Pictures/ssilencce`).

## Verification

- `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1` → BUILD SUCCESSFUL.
- No new dependencies; Room stays v11; English strings only in `values/strings.xml`.
