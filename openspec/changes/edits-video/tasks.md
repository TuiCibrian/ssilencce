# Tasks - edits-video

- [x] Add `media3-transformer` and `media3-effect` at the existing media3 version.
- [x] Model: export format/source enums and time-based animation values.
- [x] Card renderer: karaoke line/progress, cover-loop ring rotation/zoom and transparent backdrop.
- [x] In-repo GIF89a encoder (LZW, median-cut palettes, 8 MiB cap support, cancel safe).
- [x] Frame renderer shared by MP4 and GIF (base PNG and per-frame overlay).
- [x] Media3 Transformer exporter: animated template, optional song-video background, AudioClipExporter
      audio, AAC 48 kHz, H.264 30 fps, no-audio mode, duration caps, metadata verification.
- [x] GIF exporter: max 10 s, auto-reduce fps/size to the 8 MiB cap.
- [x] Export file store: MediaStore movie/image save, FileProvider share staging, temp cleanup.
- [x] Export panel: Image/Video/GIF, no-audio switch, song-video source, progress and cancel.
- [x] ViewModel/DI wiring and cancel-on-close cleanup.
- [x] English strings next to the existing edit strings.
- [x] Compile gate green.
- [x] DOCS_DELTA and STATUS.
