# Fixer: image-input duration for MP4 edits

## Why

Run 8 runtime QA reproducibly fails ED2 (MP4 with audio) and ED3 (No-audio MP4) with
`ExportException: Asset loader error` / `The asset loader has no audio or video track to
output`. The image edit writes the card as a PNG and sets only
`EditedMediaItem.Builder.setDurationUs`, so Media3 Transformer never receives an image duration
on the `MediaItem`.

Media3 1.10.1 `DefaultAssetLoaderFactory` selects `ImageAssetLoader` only when
`MediaItem.localConfiguration.imageDurationMs` is set; otherwise it falls back to
`ExoPlayerAssetLoader`, which cannot load a still PNG and reports no tracks. `ImageAssetLoader`
then reads `EditedMediaItem.durationUs` to generate the output frames, so both values are
required.

## What Changes

- Set `MediaItem.Builder.setImageDurationMs(durationMs)` on the PNG input used by
  `EditMediaExporter`, alongside the existing `EditedMediaItem.setDurationUs(durationMs * 1000L)`.
- Keep the animated template overlays, song-video input, audio trimming, H.264 30 fps/AAC 48 kHz
  output, 60 s cap, No audio path, GIF cap and cancellation/cleanup behavior unchanged.
- No dependency, resource, schema, version, test or unrelated source changes.
