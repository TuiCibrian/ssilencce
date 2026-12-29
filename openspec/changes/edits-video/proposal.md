# Video and GIF exports for edits (F9, run 8 wave 4)

## Why

The image editor already exports 1080 px PNGs and stores an audio range "for the future video
export". Users need the same template as a short moving clip for stories and chats, with the
selected audio range, or as a small silent GIF.

## What Changes

- The editor's Export panel gains three formats: **Image** (current PNG), **Video** (MP4) and
  **GIF**. Image stays the default so users who touch nothing see no change.
- Video composes the animated template with Media3 Transformer/effect at the same media3 version:
  Karaoke highlights each selected line with its palette progress bar, Cover loop rotates the
  segmented ring and gently zooms the circular cover, and the other templates export as a still
  frame. When the song has an MP4/WebM clip, an optional **Song video** source uses the clip as the
  moving background with the card text overlaid.
- The audio range is cut by the existing `AudioClipExporter` (AAC/MP3/OGG copied losslessly) and
  muxed as AAC 48 kHz; ranges over 60 s are truncated. **No audio** produces a video without an
  audio track. Unsupported source formats fall back to Transformer clipping so every playable song
  can be exported.
- Output: chosen edit format (1080x1920, 1080x1350 or 1080x1080), H.264, 30 fps, high bitrate,
  AAC 48 kHz. The file is saved through MediaStore (API 29+) or shared through the FileProvider
  cache.
- GIF uses an in-repo GIF89a encoder (LZW + median-cut 256-colour local palettes), no audio, at
  most 10 s and an 8 MiB cap; the exporter automatically lowers the frame rate and size when an
  attempt exceeds the cap.
- The export runs only while the editor is open, with frame-based progress and a Cancel action.
  Cancelling deletes every temporary file.

## Constraints

- No Room schema change (stays v11); no new dependencies except `media3-transformer` and
  `media3-effect` at the existing media3 version.
- All rendering, encoding, file work and metadata verification run off the main thread.
- English strings only in `values/strings.xml`; no version, test, history or docs changes.
