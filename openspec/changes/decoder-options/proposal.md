# Decoder options: system/FFmpeg switch and multi-threaded decode

## Why

Musicolet exposes a decoder switch (its native decoder vs the system decoder) and a
multi-threaded decode option. ssilencce always uses the same renderer configuration today:
MediaCodec hardware decoders first, with the bundled Jellyfin FFmpeg extension as a fallback
(Media3 `EXTENSION_RENDERER_MODE_ON`), and synchronous MediaCodec queueing. Users cannot force
the system decoder for troubleshooting or prefer the extension decoder for formats the device
handles poorly.

## What Changes

- New **Playback → Advanced → Decoder** list preference with three values:
  - **Automatic** (default, current behavior): Media3 `EXTENSION_RENDERER_MODE_ON` — system
    MediaCodec decoders first, bundled FFmpeg extension as fallback.
  - **Prefer system decoders**: `EXTENSION_RENDERER_MODE_OFF` — the FFmpeg extension renderer is
    not built at all; only MediaCodec decoders are used.
  - **Prefer FFmpeg extension**: `EXTENSION_RENDERER_MODE_PREFER` — extension decoders are
    offered before MediaCodec decoders.
- New opt-in **Multi-threaded decoding** switch (default off) that forces MediaCodec
  asynchronous queueing (`DefaultRenderersFactory.forceEnableMediaCodecAsynchronousQueueing()`),
  Media3's safe hook for codec worker-thread queueing.
- Both settings are applied to the main player and the crossfade player's renderers factories.
  Renderers are fixed when an `ExoPlayer` is built, so the preference takes effect when the
  playback service creates the players (app restart); a settings note states this.
- The FFmpeg thread count is not exposed by the bundled Jellyfin extension (only
  `setLibraries`/`isAvailable`/`getVersion`/`getInputBufferPaddingSize`/`supportsFormat`), so the
  multi-threaded option is implemented through MediaCodec async queueing instead. See
  `DOCS_DELTA.md`.
