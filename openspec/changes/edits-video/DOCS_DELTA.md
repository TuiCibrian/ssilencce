# DOCS_DELTA - edits-video (run 8 wave 4, F9 video/GIF export)

Apply after the `edits-image` and `song-video` deltas are applied (this worker inherited both).

## docs/FEATURES.md - section 7 (Now Playing Screen)

After the **Image edits (Create edit)** bullet from the `edits-image` delta, add:

- **Video and GIF edit exports** - The Create edit **Export** panel adds three formats: **Image** (the existing 1080 px PNG), **Video** (MP4) and **GIF**; Image stays selected by default so the old flow is unchanged. Video renders the chosen template through Media3 Transformer: **Karaoke** advances the highlighted line and fills its palette progress bar, **Cover loop** rotates the segmented ring around a gently zooming circular cover, and Card/Minimal export as a still frame. When the song has an MP4/WebM clip, a **Background** switch can use the clip as the moving background (the card title, lyrics and header stay overlaid) instead of the template animation. The range picked in **Audio** is cut by `AudioClipExporter` (AAC/MP3/OGG lossless; other playable formats are clipped by Transformer) and re-encoded to AAC 48 kHz, with H.264 video at 30 fps and a high bitrate in the chosen 1080-wide format; ranges over 60 s are truncated and **No audio** writes a video without an audio track. GIF is silent, at most 10 s and kept under 8 MiB by automatically lowering the frame rate and size (in-repo GIF89a/LZW encoder). Both formats save to `Movies/ssilencce` (Video) or `Pictures/ssilencce` (GIF) through MediaStore on Android 10+ or share through the existing FileProvider cache, show frame-based progress with **Cancel export**, and delete their temporary files on success, failure or cancel. Exports only run while the editor is on screen; leaving it cancels an in-flight export. Media3 Transformer/effect at the existing media3 version are the only new dependencies; Room stays v11.

## docs/CODE_MAP.md

Add entries (paths relative to `app/src/main/java/com/ssilencce/`):

- `core/model/edits/EditExport.kt` - Export options and animation values.
  - **Purpose:** Defines the editor's export choices and the per-frame animation contract shared by the MP4 and GIF renderers.
  - **Responsibilities:** `EditExportFormat` (`Image`, `Video`, `Gif`), `EditVideoSource` (`Template`, `SongVideo`), `EditExportLimits` (60 s video, 10 s/8 MiB GIF, 30 fps, AAC 48 kHz/192 kbps, output bitrate, loop timings), `EditAnimationFrame` and `animationFrameAt` (karaoke line/progress, cover-loop ring rotation and smooth zoom).
  - **Inputs:** Template, elapsed time, clip duration and line count.
  - **Outputs:** Animation values consumed by `ImageEditCardSpec` copies.
  - **Dependencies:** `EditTemplate` and Kotlin math.
  - **Consumed by:** `ImageEditorViewModel`, `EditMediaExporter` callers, `ImageEditCard`.
  - **Related files:** `ui/component/compose/sharecard/ImageEditCard.kt`.
  - **Notes:** Defaults reproduce the static preview/PNG exactly.

- `data/local/edits/EditMediaExporter.kt` - MP4 and GIF export pipeline.
  - **Purpose:** Encodes one edit as an MP4 with Media3 Transformer or as a GIF with the in-repo encoder.
  - **Responsibilities:** Writes the opaque card PNG as the image input; builds the composition (image or song-video background, looping/clipped song video, optional audio sequence); cuts audio with `AudioClipExporter` and falls back to Transformer clipping; forces H.264 and AAC 48 kHz (`SonicAudioProcessor`, `DefaultEncoderFactory` bitrate); adds `Presentation` crop for song-video backgrounds; animates the card through a full-frame `TextureOverlay` (explicit per-frame GL upload) and reports frame-based progress through a transparent counting overlay; removes audio in **No audio** mode; enforces 60 s/10 s caps; reads back MP4 metadata with `MediaMetadataRetriever` + `MediaExtractor` (video/audio codecs, sample rate, dimensions, duration) and rejects wrong output; runs GIF attempts with decreasing width/fps until the 8 MiB cap is met; deletes temp/base/audio/output files on failure, cancel and completion of the temporary inputs.
  - **Inputs:** `EditVideoRequest`/`EditGifRequest`, rendered base/overlay bitmaps, song URI and range, optional song-video file, progress callback.
  - **Outputs:** `EditVideoExportResult`/`EditGifExportResult` with the temporary output file and metadata.
  - **Dependencies:** Media3 transformer/effect (same media3 version), `AudioClipExporter`, `EditExportLimits`, `GifEncoder`, `EditExportFiles`.
  - **Consumed by:** `ImageEditorViewModel`.
  - **Related files:** `ui/component/compose/sharecard/EditFrameRenderer.kt`, `data/local/edits/GifEncoder.kt`.
  - **Notes:** Transformer runs on the main looper because Media3 requires it; progress comes from rendered frames (no polling loop). A GIF song clip is not used as the video background.

- `data/local/edits/GifEncoder.kt` - In-repo GIF89a encoder.
  - **Purpose:** Small, dependency-free animated GIF writer for the edit exporter.
  - **Responsibilities:** GIF header/logical screen/Netscape loop; per-frame local 256-colour palettes from a 5-bit-median-cut quantizer; LZW compression with the GIF code-size schedule and dictionary reset; full-frame delays; sub-block framing; `GifTooLargeException` when the byte limit is crossed.
  - **Inputs:** ARGB frame pixels, delay in centiseconds, width/height, byte cap.
  - **Outputs:** GIF89a bytes in the supplied stream and `framesWritten`/`bytesWritten` metadata.
  - **Dependencies:** `java.io` only.
  - **Consumed by:** `EditMediaExporter.exportGif`.
  - **Related files:** `EditMediaExporter.kt`.
  - **Notes:** Validated with independent GIF decoders (Java ImageIO and Pillow) for single- and multi-frame output, including dictionary resets; runs on a background dispatcher with cancel checks per frame.

- `data/local/edits/EditExportFiles.kt` - Media export file plumbing.
  - **Purpose:** Temporary staging, gallery saving and FileProvider sharing for MP4/GIF exports.
  - **Responsibilities:** `createTempFile` under `cache/edit_export/` with stale-file cleanup; MediaStore inserts into `Movies/ssilencce` or `Pictures/ssilencce` (API 29+, pending flag, rollback on failure); copy into the existing `cache/share/` FileProvider directory; share `Intent` with the correct MIME and clip data; delete the temp output and empty directory; stale share/temp pruning.
  - **Inputs:** `Context`, output `File`, MIME type, base name.
  - **Outputs:** `File`, `Uri`, save success.
  - **Dependencies:** MediaStore, FileProvider, coroutines IO.
  - **Consumed by:** `EditMediaExporter`, `ImageEditorViewModel`.
  - **Related files:** `ui/component/compose/sharecard/ShareCardStore.kt` (PNG counterpart).
  - **Notes:** The caller owns and deletes the temporary output after saving/sharing; GIFs use the Images collection, MP4 uses Videos.

- `ui/component/compose/sharecard/EditFrameRenderer.kt` - Reusable edit frame renderer.
  - **Purpose:** Draws `drawImageEditCard` into existing bitmaps for the MP4 overlay and every GIF frame.
  - **Responsibilities:** One `TextMeasurer` (density 1, LTR) per export; `createBitmap`; `render(bitmap, spec, clear)` with size validation and optional transparent clear.
  - **Inputs:** `Context`, width/height, `ImageEditCardSpec`, target bitmap.
  - **Outputs:** Updated bitmap pixels.
  - **Dependencies:** Compose `CanvasDrawScope`, `ImageEditCard`.
  - **Consumed by:** `ImageEditorViewModel` (MP4 overlay, GIF painter, song-video static overlay).
  - **Related files:** `ImageEditCard.kt`, `ShareCardRenderer.kt`.
  - **Notes:** Safe off the main thread; one renderer is used by one thread at a time.

Update these existing entries:

- `ui/component/compose/sharecard/ImageEditCard.kt` - `ImageEditCardSpec` gains `transparentBackdrop`, `karaokeLine`, `karaokeProgress`, `coverLoopRotation` and `coverLoopZoom` (defaults preserve the PNG/preview); `drawImageEditCard` skips the backdrop for the song-video overlay, Karaoke highlights the selected line and scales its palette bar, Cover loop rotates the ring and zooms the circular cover inside the fixed clip.
- `ui/screen/edits/ImageEditorViewModel.kt` - adds export format/video-audio/song-video-source/progress state; `setExportFormat`, `setVideoWithAudio`, `setVideoSource`, `cancelExport`; renders the base/static overlay and per-frame animations through `EditFrameRenderer`; calls `EditMediaExporter` for MP4/GIF; delivers results through `EditExportFiles`; reports progress without polling; cancels on close/clear; probes the song clip with `SongVideoStore`; constructor now takes `EditMediaExporter`.
- `ui/screen/edits/ImageEditorScreen.kt` - Export panel gains the Image/Video/GIF chips, **No audio** switch, **Background** Template/Song video chips, determinate progress and **Cancel export**; share events use the event MIME (`video/mp4`, `image/gif`, `image/png`).
- `ui/screen/edits/ImageEditorDialogFragment.kt` - cancels an in-flight media export in `onStop` so encoding only runs while the editor is visible.
- `MainModule.kt` - registers the `EditMediaExporter` single (context + `AudioClipExporter`) and passes it to the `ImageEditorViewModel` factory.
- `gradle/libs.versions.toml` and `app/build.gradle.kts` - add `media3-transformer` and `media3-effect` at the existing `media3` version.

## docs/MISSING_FEATURES.md

No change: video/GIF export was not listed as a missing feature.

## docs/agents/domain.md

After the other run-8 ADRs (078 UI customizer, 079 share cards/Instagram Stories, 080 song videos, 081 lyrics translation) are applied, update the count from 77 to **82 ADRs, ADR-001 through ADR-082**, and append: "ADR-082 adds Media3 Transformer MP4 and an in-repo GIF encoder for image-edit exports (60 s/10 s caps, AAC 48 kHz, H.264 30 fps, 8 MiB GIF cap, frame-based progress, cancel cleanup)."

## ADR

Create `docs/architecture/ADR-082-edit-video-gif-export.md`:

```
# ADR-082: Image edits export MP4 and GIF through Media3 Transformer and an in-repo GIF encoder

Status: Accepted

Context: The image editor stores an audio range and must turn an edit into a short story video with
that audio or a small silent GIF. The app supports many audio and video containers, must not add a
Room schema in run 8, and must not add large, GPL or network dependencies. Encoding is user-facing
and must show progress, be cancellable and leave no temporary files.

Decision: Add androidx.media3:media3-transformer and androidx.media3:media3-effect at the existing
media3 version. The opaque card PNG rendered by ShareCardRenderer is the Transformer image input;
Karaoke and Cover loop animate through a per-frame TextureOverlay (explicit GL upload), and an
optional song MP4/WebM background is cropped with Presentation while the card is overlaid. The
audio range is cut by AudioClipExporter when its lossless formats apply and otherwise passed to
Transformer with a clipping configuration; Audio is always re-encoded to AAC 48 kHz (Sonic) and
video to H.264 30 fps (DefaultEncoderFactory, no transmuxing), so the output codecs are stable.
"No audio" omits the audio sequence and is verified to have no audio track. MP4 metadata is read
back with MediaMetadataRetriever/MediaExtractor and rejected when the codec, dimensions or duration
differ. GIF uses a small in-repo GIF89a encoder (median-cut local palettes + LZW), capped at 10 s
and 8 MiB with automatic width/fps reduction. Exports run only while the editor is visible, report
progress from rendered frames instead of polling, and cancel/delete every temporary file.

Consequences: The APK grows with the Transformer/effect and Guava artifacts; exports are compute
heavy but user-initiated and bounded. Songs whose audio neither AudioClipExporter nor the default
Media3 decoders can read report an audio error. A GIF song clip remains a Now Playing feature and
is not used as the video background. No Room change; the image format stays the default.
```

## Decisions

- **Image stays the default export.** The new Video/GIF chips and the No-audio/source switches do not
  change the PNG flow for users who touch nothing.
- **Duration follows the Audio range.** The video uses the selected range truncated to 60 s; the GIF
  uses it truncated to 10 s; a missing/invalid range falls back to the whole song (or 15 s for an
  unknown duration), keeping the old "range is stored for the video" intent.
- **Audio strategy:** try `AudioClipExporter` first (lossless for AAC/MP3/OGG); if the format is not
  supported, let Transformer clip the original file. If neither path can read the audio, the export
  fails with an explicit message instead of silently dropping the audio.
- **Song-video source:** only `SongVideoStore` MP4/WebM clips are offered as the moving background;
  GIF clips remain Now Playing-only. The template animation is the default even when a clip exists.
- **Progress without polling:** the per-frame overlay and a transparent frame-count overlay drive
  the progress bar; there is no timer loop. GIF retries keep the bar monotonic.
- **Cancellation:** the editor cancels an in-flight media export when it leaves the screen; the
  exporter's cleanup runs non-cancellably, so cancel/failure leaves no temp files.
- **GIF size cap:** attempts start at a duration-aware width and lower width/fps on overflow; the
  final attempt (120 px, 6 fps) is expected to fit 10 s under 8 MiB.
- **No foreground service:** Transformer does not require one; the work is short-lived in the app
  process and tied to the visible editor.

## Verification

- `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1` -> BUILD SUCCESSFUL.
- GIF encoder validated in a scratch JVM harness with Java ImageIO and Pillow: multi-frame output,
  correct size/loop/delays, gradients and random-pixel data that forces a dictionary reset.
- No new tests, no Room schema change, no version changes.
