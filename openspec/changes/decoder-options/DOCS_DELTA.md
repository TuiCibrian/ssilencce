# Docs delta: decoder-options

The docs agent applies these to the project docs. Do not regenerate whole files.

## docs/FEATURES.md

§1 Playback & Audio — add this bullet after the `**Software decoding fallback**` bullet:

- **Decoder selection** — Playback → Advanced → Decoder offers **Automatic** (default; system
  MediaCodec decoders first, bundled FFmpeg extension as fallback), **Prefer system decoders**
  (extension renderers disabled, `EXTENSION_RENDERER_MODE_OFF`) and **Prefer FFmpeg extension**
  (extension decoders offered first, `EXTENSION_RENDERER_MODE_PREFER`). An opt-in
  **Multi-threaded decoding** switch forces MediaCodec asynchronous queueing for codec
  worker-thread processing. Both options are baked into the player renderers when the playback
  service builds its players, so a restart is needed to change an active session; defaults
  preserve the previous decoder behavior and Media3's own MediaCodec queueing policy.

§1 Playback & Audio — replace the final sentence of the `**Advanced**` bullet with:

- **Advanced** — Decoder backend and multi-threaded decoding, MP3 index seeking, stop when closed
  from recents, play option always visible / whole list, play all songs when searching.

## docs/MISSING_FEATURES.md

Part 1 §1 — in the `**Extra format playback (APE, WMA)**` bullet, remove the final sentence
`Still missing vs Musicolet: system-decoder switch and multi-threaded decode.` The decoder switch
and multi-threaded decode are now implemented; APE/WMA playability remains the only gap in that
bullet.

## docs/CODE_MAP.md

Add:

- `core/model/player/DecoderMode.kt` — Purpose: user-facing decoder backend enum. Responsibilities:
  `Automatic` / `System` / `Extensions` values, persisted by name (labels live in the settings
  arrays). Inputs: none (pure enum). Outputs: persisted names read by `Preferences` and
  `DecoderRendererConfig`. Dependencies: none. Consumed by: `Preferences.decoderMode`,
  `DecoderRendererConfig`. Related: `DecoderRendererConfig.kt`, `util/Preferences.kt`.
- `playback/renderer/DecoderRendererConfig.kt` — Purpose: translate decoder preferences into
  Media3 renderers-factory options. Responsibilities: map `DecoderMode` to
  `DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON/OFF/PREFER`; call
  `forceEnableMediaCodecAsynchronousQueueing()` when multi-threaded decoding is enabled. Inputs:
  a `DefaultRenderersFactory`, `DecoderMode` and the force-async boolean (read from
  `Preferences` by the callers). Outputs: configured `DefaultRenderersFactory`. Dependencies:
  Media3 `DefaultRenderersFactory` (`UnstableApi`), `DecoderMode`. Consumed by:
  `PlaybackService` and `CrossfadePlayer` player builders. Related:
  `SsilencceRenderersFactory.kt`, `AlacWorkaroundCodecSelector.kt`.

Update:

- `playback/PlaybackService.kt` — add to Responsibilities/Notes: both decoder options are applied
  with `DecoderRendererConfig.apply(...)` around its `SsilencceRenderersFactory`; renderers are
  fixed per `ExoPlayer`, so a change takes effect at the next playback-service start. Add
  `DecoderRendererConfig` to Related files.
- `playback/crossfade/CrossfadePlayer.kt` — add to Responsibilities: the secondary player mirrors
  the main player's decoder mode and MediaCodec async-queueing setting through
  `DecoderRendererConfig.apply(...)`. Add `DecoderRendererConfig.kt` to Related files.
- `playback/renderer/SsilencceRenderersFactory.kt` — note it is wrapped by
  `DecoderRendererConfig.apply(...)` before being passed to `ExoPlayer.Builder`; add
  `DecoderRendererConfig.kt` to Related files.
- `util/Preferences.kt` — add `decoderMode` (enum, default `Automatic`) and
  `mediaCodecAsynchronousQueueing` (boolean, default false), plus the `DECODER_MODE` and
  `MEDIA_CODEC_ASYNC_QUEUEING` keys; mention them in the responsibilities/settings list.
- `res/xml/preferences_screen_playback.xml` — new Playback → Advanced rows: `decoder_mode`
  list preference, its explanatory note, and the `media_codec_async_queueing` switch. Strings
  live in `res/values/strings.xml`, arrays in `res/values/arrays.xml`.

## AGENTS.md

- `core/model/` condensed map line — add `DecoderMode` to the trailing model list.
- `playback/processor/` + `playback/renderer/` line — append:
  `; decoder mode (system decoders / FFmpeg preference) and opt-in MediaCodec asynchronous queueing`.
- `util/Preferences.kt` parenthesized settings list — append:
  `, decoder mode and multi-threaded decoding`.

## docs/agents/domain.md

No change: no new ADR. The change only exposes existing Media3 `DefaultRenderersFactory`
configuration behind user preferences; it does not alter the playback architecture, persistence,
service topology or dependencies.

## Decisions

- **Mapping preserves today's behavior by default.** `Automatic` = `EXTENSION_RENDERER_MODE_ON`
  (the previous hard-coded value); `Prefer system decoders` = `EXTENSION_RENDERER_MODE_OFF`;
  `Prefer FFmpeg extension` = `EXTENSION_RENDERER_MODE_PREFER`. Stored values are the enum names
  (`Automatic`/`System`/`Extensions`) for `Preferences.enumValue` compatibility.
- **Apply on player construction, documented in the UI.** `ExoPlayer` renderers cannot be swapped
  after build, and rebuilding the player would also require rebuilding the MediaSession,
  controllers, notification providers and crossfade wiring; doing that from a settings toggle
  risks losing the active session. The preference is therefore read when the playback service
  creates the main and crossfade players, and the settings note says a restart is required. This
  follows the brief's "on next playback, with a note" fallback.
- **Multi-threaded decoding uses MediaCodec async queueing.**
  `DefaultRenderersFactory.forceEnableMediaCodecAsynchronousQueueing()` is the supported
  Media3/MediaCodec worker-thread queueing hook in the bundled Media3 1.10.1. It is opt-in and
  off by default, which leaves Media3's own policy untouched (async by default on API 31+, sync
  below; some devices force sync). Enabling it forces async queueing on every API level; because
  some hardware codecs mishandle async mode, the switch is off by default and the settings text
  says to disable it if playback breaks up.
- **`experimentalSetMediaCodecAsyncCryptoFlagEnabled(boolean)` was not used.** It only controls
  the MediaCodec async-crypto flag for DRM/crypto playback, which is unrelated to local audio
  decoding.
- **No FFmpeg thread-count option.** The bundled Jellyfin `media3-ffmpeg-decoder` 1.9.0+1 exposes
  only `FfmpegLibrary.setLibraries`/`isAvailable`/`getVersion`/`getInputBufferPaddingSize`/
  `supportsFormat` and `FfmpegAudioRenderer` constructors; it has no thread-count setter, and
  Media3 has no public API to pass `avcodec` thread options. The safe, available option is the
  MediaCodec async queueing toggle above. This is recorded as the investigation outcome rather
  than a missing implementation.
