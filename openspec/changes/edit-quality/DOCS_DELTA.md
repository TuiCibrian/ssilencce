# DOCS_DELTA — edit-quality

Apply these after integration. No ADR is needed (no architectural decision, no schema, no
dependency, no user-facing preference or string).

## `docs/FEATURES.md`

### 1. Replace the last sentence of the **Image edits (Create edit)** bullet (section 7)

Old (exact, one sentence):

> The last ten drafts are JSON in `files/edits/recent.json` with their cover/gallery images in
> `files/edits/images/`; the editor's history panel reopens or deletes them, and a reopened draft
> keeps the same cover, palette, gallery image, lines, text settings and audio range. No Room schema
> change and no new dependency.

New:

> The last ten drafts are JSON in `files/edits/recent.json` with their cover/gallery images in
> `files/edits/images/`; the editor's history panel reopens or deletes them, and a reopened draft
> keeps the same cover, palette, gallery image, lines, text settings and audio range. The 512 px
> cover is only the preview/thumbnail: every PNG, MP4, GIF and Instagram story render reloads the
> song artwork at its native resolution (bounded to 2048 px, no upscaling) so a high-resolution cover
> reaches the 1080 px canvas sharp, and each draft keeps a full-quality cover copy (capped at 2048 px)
> that is used when the source is no longer reachable. No Room schema change and no new dependency.

### 2. Add one sentence to the **Video and GIF edit exports** bullet

Insert before "Exports only run while the editor is on screen":

> PNG, MP4 and GIF exports share the same full-quality cover spec (`ShareCardCovers`), including
> every frame of the animated templates and song-video overlays.

### 3. Add one sentence to the **Lyric share card** bullet (section 6)

Insert after "...a small cover thumbnail and the ssilencce mark;" / before "a selection beyond six":

> Exports reload the artwork at native resolution (bounded to 2048 px) while the live preview keeps
> the 512 px copy.

### 4. Add a new bullet after the **Cover-art quality** bullet (section 7)

> - **Export cover-art quality** - The image editor's PNG/MP4/GIF/Instagram renders and the lyric
>   share card PNG reload the song artwork from the original embedded tag, folder image or MediaStore
>   art through `ShareCardCovers` at native resolution (bounded to 2048 px, no upscaling) instead of
>   drawing the 512 px preview copy; the preview/thumbnail stays at 512 px and edit drafts store a
>   full-quality copy (capped at 2048 px) for sources that disappear. Recap row covers render at
>   about 97 px on a 1080-wide page and the profile card avatar at about 178 px, so their 320/512 px
>   sources were already supersampled and need no change.

## `docs/CODE_MAP.md`

### 5. Update the `data/local/edits/ImageEditStore.kt` entry

Replace the Responsibilities line:

Old:

> - **Responsibilities:** `loadRecent`, `saveRecent`, `deleteRecent`, `saveCover` (512 px JPEG),
>   `importGalleryImage` (max 1600 px), `loadBitmap`, atomic `recent.json`, stale-image pruning.

New:

> - **Responsibilities:** `loadRecent`, `saveRecent`, `deleteRecent`, `saveCover` (512 px JPEG
>   preview/thumbnail), `saveFullCover` (full-quality <=2048 px JPEG 95 used by exports when the
>   source is gone), `importGalleryImage` (max 1600 px), `loadBitmap`, atomic `recent.json`,
>   stale-image pruning, per-draft asset merge when concurrent saves overwrite a document, and
>   auto-attach of an existing full-quality copy.

### 6. Update the `ui/screen/edits/ImageEditorViewModel.kt` entry

Replace the Dependencies line:

Old:

> - **Dependencies:** `ArtworkStore`, `PaletteProcessor`, `ShareCardRenderer`, `ShareCardStore`,
>   `ImageEditStore`, `EditMediaExporter`, `InstagramStoryPreset`, `InstagramStoryShare`.

New:

> - **Dependencies:** `ShareCardCovers`, `PaletteProcessor`, `ShareCardRenderer`, `ShareCardStore`,
>   `ImageEditStore`, `EditMediaExporter`, `InstagramStoryPreset`, `InstagramStoryShare`.

Add to the end of the Responsibilities line (or as a new sentence):

> Full-quality export cover loading (`ShareCardCovers.loadExport`) shared by PNG/MP4/GIF/Story
> renders, a draft full-cover prefetch while the editor is open, and the stored full-cover fallback
> for drafts whose source is gone.

Add to Notes:

> The preview keeps the 512 px cover; exports use the native/bounded 2048 px cover. No polling.

### 7. Update the `ui/screen/lyrics/card/LyricCardSheet.kt` entry

Replace the Dependencies line:

Old:

> - **Dependencies:** `ShareCardRenderer`, `ShareCardStore`, `drawLyricShareCard`, `ArtworkStore`,
>   `PaletteProcessor`, `AuroraDesign`, `Preferences`.

New:

> - **Dependencies:** `ShareCardRenderer`, `ShareCardStore`, `ShareCardCovers`, `drawLyricShareCard`,
>   `PaletteProcessor`, `AuroraDesign`, `Preferences`.

Add to the Responsibilities line:

> PNG exports reload the artwork at native resolution (<=2048 px) through `ShareCardCovers`; the
> live preview keeps the 512 px cover.

### 8. Add a new entry in the "Share cards and reusable components" section

> - `ui/component/compose/sharecard/ShareCardCovers.kt` - Full-quality cover loader for renders.
>   - **Purpose:** Load the artwork used by image-edit and share-card exports at its native
>     resolution (bounded to 2048 px) while keeping the 512 px preview path.
>   - **Responsibilities:** `loadPreview` (512 px, memory-cached), `loadExport` (<=2048 px,
>     `Precision.INEXACT`, no upscaling, memory cache disabled, software bitmaps), Coil request on
>     the `Song` model with the `CoverProvider` cached-art fallback, Disable album art enforcement.
>   - **Inputs:** Context, `Song`.
>   - **Outputs:** `Bitmap?`; export results are owned and recycled by the caller.
>   - **Dependencies:** Coil 3, `CoverProvider`, `Preferences`.
>   - **Consumed by:** `ImageEditorViewModel`, `LyricCardSheet`.
>   - **Related files:** `ui/screen/edits/ImageEditorViewModel.kt`,
>     `ui/screen/lyrics/card/LyricCardSheet.kt`.
>   - **Notes:** Exports decode once (inSampleSize/density) and the card renderer scales the bitmap
>     once into the 1080 px canvas; no 2048 -> 512 intermediate pass.

## `docs/MISSING_FEATURES.md`

Nothing to remove or reword: the blurry export was a defect, not a listed Musicolet gap.

## Decisions

- Covers are bounded to 2048 px on the longest side (the brief's memory limit). `Precision.INEXACT`
  keeps a source smaller than 2048 px at its native size instead of upscaling it into an
  intermediate 2048 px copy and then downscaling again.
- The 512 px copy stays the live preview/thumbnail; only exports reload the source. Export bitmaps
  are decoded without the Coil memory cache so the exporter can recycle them safely.
- New `ImageEdit.fullCoverImage` JSON field (backward-compatible default `null`) references
  `<sanitized edit id>_cover_full.jpg` under `files/edits/images/`; it is written when a draft is
  opened for its song (background prefetch) and again on export when missing. Drafts of other songs
  fall back to that copy; legacy drafts that never saw a source keep the 512 px fallback.
- Recap row covers (320 px sources drawn at about 97 px) and the profile share-card avatar (the
  stored 512 px avatar drawn at about 178 px) were already supersampled, so no loader change there;
  the lyric card's exported footer cover also reloads the source for consistency.
- No Room schema change, no new string, no preference, no dependency.
