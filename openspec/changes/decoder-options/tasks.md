# Tasks: decoder-options

- [x] Inspect Media3 1.10.1 `DefaultRenderersFactory` and the bundled Jellyfin FFmpeg extension
      for available decoder controls.
- [x] Add `DecoderMode` model (Automatic / System / Extensions).
- [x] Add `Preferences.decoderMode` and `Preferences.mediaCodecAsynchronousQueueing` keys with
      defaults that preserve current behavior.
- [x] Add `DecoderRendererConfig` mapping the mode to `EXTENSION_RENDERER_MODE_*` and forcing
      asynchronous MediaCodec queueing when enabled.
- [x] Apply the configuration in the main player and crossfade player.
- [x] Add the Decoder list preference and Multi-threaded decoding switch to Playback → Advanced,
      with notes about when they apply.
- [x] Add the preference arrays and English strings.
- [x] Record docs deltas, decisions and the FFmpeg thread-count investigation in DOCS_DELTA.md.
- [x] Compile gate passes.
