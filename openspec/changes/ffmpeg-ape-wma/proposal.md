# ffmpeg-ape-wma

## Why

Musicolet plays APE (Monkey's Audio) and WMA v1/v2/Pro files; ssilencce could not. The packaged
Jellyfin Media3 FFmpeg decoder (`org.jellyfin.media3:media3-ffmpeg-decoder:1.9.0+1`) only enables
`flac alac pcm_mulaw pcm_alaw mp3 aac ac3 eac3 dca mlp truehd`, and Media3's FFmpeg JNI bridge
does not pass `bit_rate`/`block_align`/`bits_per_coded_sample`, which the APE and WMA decoders
require. There were also no Media3 extractors for the APE and ASF/WMA containers.

## What Changes

- Vendor a local Media3 FFmpeg decoder extension module (`lib-decoder-ffmpeg`, same Media3 1.10.1
  API) built from FFmpeg 6.0.1 with the Jellyfin decoder set plus `ape`, `wmav1`, `wmav2`,
  `wmapro`, for arm64-v8a/armeabi-v7a/x86/x86_64. LGPL-only build (`--disable-gpl --disable-nonfree`).
- Extend the JNI initialization to pass `bit_rate`, `block_align`, `bits_per_coded_sample` and the
  raw sample rate/channel layout, and add APE/WMA codec mapping plus per-file codec selection
  through `Format.codecs`.
- Add `ApeExtractor` (Monkey's Audio v3.98+ descriptor, seek table, frame demux) and
  `AsfExtractor` (ASF header objects, stream properties/WAVEFORMATEX, packet and payload parsing,
  WMA frame re-chunking and a packet seek table) under `playback/extractor/`.
- Register both extractors in `ExtraExtractorsFactory`, advertise APE/WMA as playable through the
  bundled-FFmpeg probe, and add APE/ASF duration fallbacks to `ExtraFormatFileProbe`.
- All three flavors (`github`, `fdroid`, `playstore`) ship the decoder module.

## Decisions

- APE support targets file version >= 3980 (the Monkey's Audio 3.98+ format used by every encoder
  since 2005); older versions are rejected as unsupported instead of producing noise.
- WMA Lossless (`0x0163`) is not advertised because it was not part of the brief; WMA v1/v2/Pro are.
- Extra decoder parameters travel through `Format.initializationData`: index 0 is codec extradata,
  index 1 is a small little-endian parameter block (APE: one byte bit depth; WMA: 4-byte block
  align + 4-byte bits per coded sample). `Format.codecs` selects `wmav1`/`wmav2`/`wmapro`.
- The prebuilt JNI library is checked in under `lib-decoder-ffmpeg/src/main/jniLibs`; the build
  recipe is documented in `DOCS_DELTA.md`.
