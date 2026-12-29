# dl-lame-encoder — LAME MP3 encoder module + transcoder

## Why
Run 12 downloads must produce MP3 128 kbps CBR 44.1 kHz files. The existing
`lib-decoder-ffmpeg` only decodes, so encoding needs a dedicated native
encoder: LAME 3.100 (LGPL) via a new local module, wrapped by a streaming
`Mp3Transcoder` that decodes m4a/opus/webm with MediaExtractor/MediaCodec.

## What Changes
- New local Android library module `:lib-encoder-lame` (like
  `:lib-decoder-ffmpeg`): vendored LAME 3.100 `libmp3lame` sources + `lame.h`
  + LGPL `COPYING`, CMake `externalNativeBuild` pinned to NDK
  `26.1.10909125`, ABIs arm64-v8a/armeabi-v7a/x86/x86_64, 16 KB page alignment.
- JNI encoder API (`LameEncoder`): init(sampleRate, channels, bitrateKbps=128,
  CBR, quality=2), encode PCM16 interleaved, flush, close. LAME resamples
  internally to the 44.1 kHz output rate.
- `LameMp3Transcoder` in `app/src/downloads/java` (github/fdroid only)
  implements the shared `Mp3Transcoder` contract: MediaExtractor +
  MediaCodec decode to PCM16, chunked encode, progress callback,
  cancellation, no full-file buffering, partial output removed on failure.
- The module is a `githubImplementation`/`fdroidImplementation` dependency
  only; playstore keeps the no-op transcoder and ships no native encoder.
- Koin: the downloads module binds `LameMp3Transcoder` in place of the
  wave-0 placeholder.

No Room/schema, version, string, or shared-contract (`MusicCatalog`
revision 2, Deezer + song.link, no credentials) changes.
